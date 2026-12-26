package com.example.monetization

import android.app.Activity
import android.content.Context
import android.util.Log
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.example.data.local.AnchorPrefsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ProPlanOption(
    val basePlanId: String,
    val title: String,
    val formattedPrice: String,
    val weeklyEquivalent: String?,
    val subtitle: String,
    val badge: String?,
    val ctaLabel: String,
    val offerToken: String?,
)

data class BillingUiState(
    val isConnected: Boolean = false,
    val isQuerying: Boolean = false,
    val plans: List<ProPlanOption> = BillingManager.defaultPlans(),
    val statusMessage: String? = null,
)

/**
 * Wraps Google Play Billing Library 9.2.1 with PendingPurchasesParams enabled.
 * Connects on launch, queries "anchor_pro" subscription ProductDetails
 * ("yearly-base", "monthly-base", "weekly-base"), and persists verified active
 * entitlements in SharedPreferences via [AnchorPrefsRepository].
 */
class BillingManager(
    context: Context,
    private val prefsRepository: AnchorPrefsRepository,
    private val onProEntitlementChanged: (Boolean) -> Unit = {},
) {

    private val appContext = context.applicationContext
    private var productDetails: ProductDetails? = null

    private val _uiState = MutableStateFlow(BillingUiState())
    val uiState: StateFlow<BillingUiState> = _uiState.asStateFlow()

    private val purchasesUpdatedListener = PurchasesUpdatedListener { billingResult, purchases ->
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                if (!purchases.isNullOrEmpty()) {
                    handlePurchases(purchases, notifyIfNone = false)
                }
            }

            BillingClient.BillingResponseCode.USER_CANCELED -> {
                _uiState.value = _uiState.value.copy(statusMessage = "Purchase canceled")
            }

            else -> {
                _uiState.value = _uiState.value.copy(
                    statusMessage = billingResult.debugMessage.ifBlank {
                        "Play Store billing unavailable right now"
                    },
                )
            }
        }
    }

    private val billingClient: BillingClient = BillingClient.newBuilder(appContext)
        .setListener(purchasesUpdatedListener)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .build(),
        )
        .build()

    fun startConnection() {
        if (billingClient.isReady) {
            querySubscriptionDetails()
            queryActivePurchases(notifyIfNone = false)
            return
        }

        runCatching {
            billingClient.startConnection(
                object : BillingClientStateListener {
                    override fun onBillingSetupFinished(billingResult: BillingResult) {
                        if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                            _uiState.value = _uiState.value.copy(isConnected = true)
                            querySubscriptionDetails()
                            queryActivePurchases(notifyIfNone = false)
                        } else {
                            _uiState.value = _uiState.value.copy(isConnected = false)
                            Log.d(TAG, "Billing setup returned ${billingResult.responseCode}: ${billingResult.debugMessage}")
                        }
                    }

                    override fun onBillingServiceDisconnected() {
                        _uiState.value = _uiState.value.copy(isConnected = false)
                    }
                },
            )
        }.onFailure { err ->
            Log.w(TAG, "Billing connection unavailable: ${err.message}")
        }
    }

    private fun querySubscriptionDetails() {
        _uiState.value = _uiState.value.copy(isQuerying = true)
        val product = QueryProductDetailsParams.Product.newBuilder()
            .setProductId(PRODUCT_ID_ANCHOR_PRO)
            .setProductType(BillingClient.ProductType.SUBS)
            .build()

        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(listOf(product))
            .build()

        billingClient.queryProductDetailsAsync(params) { billingResult, result ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                val details = result.productDetailsList.firstOrNull()
                productDetails = details
                if (details != null) {
                    _uiState.value = _uiState.value.copy(
                        isQuerying = false,
                        plans = mapProductDetailsToPlans(details),
                    )
                } else {
                    _uiState.value = _uiState.value.copy(isQuerying = false)
                }
            } else {
                _uiState.value = _uiState.value.copy(isQuerying = false)
            }
        }
    }

    fun restorePurchases() {
        if (!billingClient.isReady) {
            _uiState.value = _uiState.value.copy(
                statusMessage = "Play Store billing isn't connected in this preview. Use Profile > Preview Pro toggle to test.",
            )
            return
        }
        queryActivePurchases(notifyIfNone = true)
    }

    private fun queryActivePurchases(notifyIfNone: Boolean) {
        val params = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.SUBS)
            .build()

        billingClient.queryPurchasesAsync(params) { billingResult, purchases ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                handlePurchases(purchases, notifyIfNone = notifyIfNone)
            } else if (notifyIfNone) {
                _uiState.value = _uiState.value.copy(
                    statusMessage = "Could not query purchases from Google Play.",
                )
            }
        }
    }

    private fun handlePurchases(purchases: List<Purchase>, notifyIfNone: Boolean) {
        val activeProPurchase = purchases.firstOrNull { purchase ->
            purchase.purchaseState == Purchase.PurchaseState.PURCHASED &&
                purchase.products.contains(PRODUCT_ID_ANCHOR_PRO)
        }

        if (activeProPurchase != null) {
            if (!activeProPurchase.isAcknowledged) {
                val ackParams = AcknowledgePurchaseParams.newBuilder()
                    .setPurchaseToken(activeProPurchase.purchaseToken)
                    .build()
                billingClient.acknowledgePurchase(ackParams) { result ->
                    Log.d(TAG, "Purchase acknowledge code: ${result.responseCode}")
                }
            }
            prefsRepository.setProUnlocked(true)
            onProEntitlementChanged(true)
            _uiState.value = _uiState.value.copy(statusMessage = "Anchor Pro active — thank you!")
        } else if (notifyIfNone) {
            _uiState.value = _uiState.value.copy(
                statusMessage = "No active Anchor Pro subscription found for this account.",
            )
        }
    }

    fun launchPurchaseFlow(activity: Activity?, basePlanId: String) {
        val details = productDetails
        val selectedPlan = _uiState.value.plans.firstOrNull { it.basePlanId == basePlanId }
        val offerToken = selectedPlan?.offerToken

        if (!billingClient.isReady || details == null || offerToken.isNullOrBlank() || activity == null) {
            _uiState.value = _uiState.value.copy(
                statusMessage = "Google Play checkout is unavailable in this preview. Toggle Pro in Profile settings to test.",
            )
            return
        }

        val productParams = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(details)
            .setOfferToken(offerToken)
            .build()

        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productParams))
            .build()

        val result = billingClient.launchBillingFlow(activity, flowParams)
        if (result.responseCode != BillingClient.BillingResponseCode.OK) {
            _uiState.value = _uiState.value.copy(
                statusMessage = result.debugMessage.ifBlank { "Unable to launch Google Play checkout." },
            )
        }
    }

    fun clearStatusMessage() {
        _uiState.value = _uiState.value.copy(statusMessage = null)
    }

    fun endConnection() {
        runCatching { billingClient.endConnection() }
    }

    private fun mapProductDetailsToPlans(details: ProductDetails): List<ProPlanOption> {
        val offers = details.subscriptionOfferDetails.orEmpty()

        fun findOffer(basePlanId: String) =
            offers.firstOrNull { it.basePlanId == basePlanId && it.offerId != null }
                ?: offers.firstOrNull { it.basePlanId == basePlanId }

        fun recurringPrice(basePlanId: String, fallback: String): String {
            val phases = findOffer(basePlanId)?.pricingPhases?.pricingPhaseList.orEmpty()
            return phases.lastOrNull { it.priceAmountMicros > 0L }?.formattedPrice ?: fallback
        }

        val yearlyOffer = findOffer(BASE_PLAN_YEARLY)
        val monthlyOffer = findOffer(BASE_PLAN_MONTHLY)
        val weeklyOffer = findOffer(BASE_PLAN_WEEKLY)

        val yearlyPrice = recurringPrice(BASE_PLAN_YEARLY, "$59.99")
        val monthlyPrice = recurringPrice(BASE_PLAN_MONTHLY, "$7.99")
        val weeklyPrice = recurringPrice(BASE_PLAN_WEEKLY, "$3.99")

        return listOf(
            ProPlanOption(
                basePlanId = BASE_PLAN_YEARLY,
                title = "Yearly Plan",
                formattedPrice = "$yearlyPrice / year",
                weeklyEquivalent = "$1.15 / wk",
                subtitle = "7-Day Free Trial, then $yearlyPrice/yr",
                badge = "SAVE 71%",
                ctaLabel = "Start 7-Day Free Trial",
                offerToken = yearlyOffer?.offerToken,
            ),
            ProPlanOption(
                basePlanId = BASE_PLAN_MONTHLY,
                title = "Monthly Plan",
                formattedPrice = "$monthlyPrice / month",
                weeklyEquivalent = "$1.99 / wk",
                subtitle = "Billed monthly • Save 50% vs. weekly",
                badge = null,
                ctaLabel = "Continue",
                offerToken = monthlyOffer?.offerToken,
            ),
            ProPlanOption(
                basePlanId = BASE_PLAN_WEEKLY,
                title = "Weekly Plan",
                formattedPrice = "$weeklyPrice / week",
                weeklyEquivalent = null,
                subtitle = "Flexible short-term focus pass • Cancel anytime",
                badge = null,
                ctaLabel = "Continue",
                offerToken = weeklyOffer?.offerToken,
            ),
        )
    }

    companion object {
        private const val TAG = "AnchorBilling"
        const val PRODUCT_ID_ANCHOR_PRO = "anchor_pro"
        const val BASE_PLAN_YEARLY = "yearly-base"
        const val BASE_PLAN_MONTHLY = "monthly-base"
        const val BASE_PLAN_WEEKLY = "weekly-base"

        fun defaultPlans(): List<ProPlanOption> = listOf(
            ProPlanOption(
                basePlanId = BASE_PLAN_YEARLY,
                title = "Yearly Plan",
                formattedPrice = "$59.99 / year",
                weeklyEquivalent = "$1.15 / wk",
                subtitle = "7-Day Free Trial, then $59.99/yr",
                badge = "SAVE 71%",
                ctaLabel = "Start 7-Day Free Trial",
                offerToken = null,
            ),
            ProPlanOption(
                basePlanId = BASE_PLAN_MONTHLY,
                title = "Monthly Plan",
                formattedPrice = "$7.99 / month",
                weeklyEquivalent = "$1.99 / wk",
                subtitle = "Billed monthly • Save 50% vs. weekly",
                badge = null,
                ctaLabel = "Continue",
                offerToken = null,
            ),
            ProPlanOption(
                basePlanId = BASE_PLAN_WEEKLY,
                title = "Weekly Plan",
                formattedPrice = "$3.99 / week",
                weeklyEquivalent = null,
                subtitle = "Flexible short-term focus pass • Cancel anytime",
                badge = null,
                ctaLabel = "Continue",
                offerToken = null,
            ),
        )
    }
}

/**
 * Lightweight process-scoped holder so reusable Compose dialogs (Soundscape,
 * Streak Shield, Emergency Break, Paywall) can access monetization managers cleanly.
 */
object MonetizationLocator {
    @Volatile
    var billingManager: BillingManager? = null

    @Volatile
    var rewardedAdManager: RewardedAdManager? = null
}
