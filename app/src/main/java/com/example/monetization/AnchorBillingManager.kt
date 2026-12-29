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
import kotlinx.coroutines.flow.update
import java.util.Currency
import java.util.Locale

data class ProPlanOption(
    val productId: String,
    val title: String,
    val formattedPrice: String,
    val weeklyEquivalent: String?,
    val subtitle: String,
    val badge: String?,
    val ctaLabel: String,
    val offerToken: String?,
)

data class BillingUiState(
    val isQuerying: Boolean = false,
    val plans: List<ProPlanOption> = AnchorBillingManager.placeholderPlans(),
    val statusMessage: String? = null,
) {
    val hasLivePricing: Boolean get() = plans.any { it.offerToken != null }
}

/**
 * Google Play Billing for the three Anchor Pro subscriptions. The last verified
 * entitlement is cached in SharedPreferences so Pro keeps working offline.
 */
class AnchorBillingManager(
    context: Context,
    private val prefsRepository: AnchorPrefsRepository,
) : PurchasesUpdatedListener {

    private val _uiState = MutableStateFlow(BillingUiState())
    val uiState: StateFlow<BillingUiState> = _uiState.asStateFlow()

    private var details: Map<String, ProductDetails> = emptyMap()
    private var isConnecting = false

    private val billingClient: BillingClient = BillingClient.newBuilder(context.applicationContext)
        .setListener(this)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .enablePrepaidPlans()
                .build(),
        )
        .enableAutoServiceReconnection()
        .build()

    /** Safe to call on every launch and resume. */
    fun startConnection() {
        if (billingClient.isReady) {
            queryProducts()
            queryPurchases(userInitiated = false)
            return
        }
        if (isConnecting) return
        isConnecting = true
        billingClient.startConnection(
            object : BillingClientStateListener {
                override fun onBillingSetupFinished(billingResult: BillingResult) {
                    isConnecting = false
                    if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                        queryProducts()
                        queryPurchases(userInitiated = false)
                    } else {
                        Log.d(TAG, "Billing setup: ${billingResult.responseCode} ${billingResult.debugMessage}")
                    }
                }

                override fun onBillingServiceDisconnected() {
                    isConnecting = false
                }
            },
        )
    }

    private fun queryProducts() {
        _uiState.update { it.copy(isQuerying = true) }
        val products = PRODUCT_IDS.map { id ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(id)
                .setProductType(BillingClient.ProductType.SUBS)
                .build()
        }
        val params = QueryProductDetailsParams.newBuilder().setProductList(products).build()
        billingClient.queryProductDetailsAsync(params) { billingResult, result ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                details = result.productDetailsList.associateBy { it.productId }
                _uiState.update { it.copy(isQuerying = false, plans = buildPlans()) }
            } else {
                _uiState.update { it.copy(isQuerying = false) }
            }
        }
    }

    fun launchPurchaseFlow(activity: Activity?, productId: String) {
        val product = details[productId]
        val offerToken = _uiState.value.plans.firstOrNull { it.productId == productId }?.offerToken
        if (activity == null || product == null || offerToken == null || !billingClient.isReady) {
            showMessage(NO_PRICING_MESSAGE)
            startConnection()
            return
        }
        val params = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(
                listOf(
                    BillingFlowParams.ProductDetailsParams.newBuilder()
                        .setProductDetails(product)
                        .setOfferToken(offerToken)
                        .build(),
                ),
            )
            .build()
        val result = billingClient.launchBillingFlow(activity, params)
        if (result.responseCode != BillingClient.BillingResponseCode.OK) {
            showMessage(result.debugMessage.ifBlank { "Unable to open Google Play checkout." })
        }
    }

    override fun onPurchasesUpdated(billingResult: BillingResult, purchases: MutableList<Purchase>?) {
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                val list = purchases.orEmpty()
                if (grantIfPurchased(list)) {
                    showMessage("Anchor Pro active. Thank you!")
                } else if (list.any { it.purchaseState == Purchase.PurchaseState.PENDING }) {
                    showMessage("Payment pending. Pro unlocks once Google Play confirms it.")
                }
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> showMessage("Purchase canceled")
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> queryPurchases(userInitiated = true)
            else -> showMessage(billingResult.debugMessage.ifBlank { "Google Play purchase failed." })
        }
    }

    fun restorePurchases() {
        if (!billingClient.isReady) {
            showMessage("Connect to Google Play Store to restore purchases.")
            startConnection()
            return
        }
        queryPurchases(userInitiated = true)
    }

    private fun queryPurchases(userInitiated: Boolean) {
        val params = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.SUBS)
            .build()
        billingClient.queryPurchasesAsync(params) { billingResult, purchases ->
            if (billingResult.responseCode != BillingClient.BillingResponseCode.OK) {
                // Keep the cached entitlement when Play cannot be reached.
                if (userInitiated) showMessage("Could not query purchases from Google Play.")
                return@queryPurchasesAsync
            }
            val active = grantIfPurchased(purchases)
            if (!active) setPro(false)
            if (userInitiated) {
                showMessage(if (active) "Anchor Pro restored." else "No active Anchor Pro subscription found.")
            }
        }
    }

    private fun grantIfPurchased(purchases: List<Purchase>): Boolean {
        val owned = purchases.filter { purchase ->
            purchase.purchaseState == Purchase.PurchaseState.PURCHASED &&
                purchase.products.any { it in PRODUCT_IDS }
        }
        owned.filterNot { it.isAcknowledged }.forEach { purchase ->
            val params = AcknowledgePurchaseParams.newBuilder()
                .setPurchaseToken(purchase.purchaseToken)
                .build()
            billingClient.acknowledgePurchase(params) { result ->
                Log.d(TAG, "Acknowledge result: ${result.responseCode}")
            }
        }
        if (owned.isNotEmpty()) setPro(true)
        return owned.isNotEmpty()
    }

    private fun setPro(unlocked: Boolean) {
        // Services write through their own repository instances, so reload first.
        prefsRepository.reloadFromPrefs()
        if (prefsRepository.state.value.isProUnlocked != unlocked) {
            prefsRepository.setProUnlocked(unlocked)
        }
    }

    private fun showMessage(message: String) {
        _uiState.update { it.copy(statusMessage = message) }
    }

    private fun buildPlans(): List<ProPlanOption> = placeholderPlans().map { base ->
        val offers = details[base.productId]?.subscriptionOfferDetails.orEmpty()
        // Play only returns offers this user is eligible for.
        val offer = offers.firstOrNull { o ->
            o.pricingPhases.pricingPhaseList.any { it.priceAmountMicros == 0L }
        } ?: offers.firstOrNull { it.offerId == null } ?: offers.firstOrNull()
        val phases = offer?.pricingPhases?.pricingPhaseList.orEmpty()
        val price = phases.lastOrNull { it.priceAmountMicros > 0L }
        if (offer == null || price == null) return@map base

        val trial = phases.firstOrNull { it.priceAmountMicros == 0L }
        val trialDays = when (trial?.billingPeriod) {
            "P3D" -> 3
            "P1W", "P7D" -> 7
            "P2W", "P14D" -> 14
            "P1M" -> 30
            else -> null
        }
        val (suffix, weeksPerPeriod) = when (base.productId) {
            PRODUCT_YEARLY -> "year" to 52.0
            PRODUCT_MONTHLY -> "month" to 52.0 / 12.0
            else -> "week" to 1.0
        }
        val weekly = if (base.productId == PRODUCT_WEEKLY) null else {
            val format = java.text.NumberFormat.getCurrencyInstance(Locale.getDefault())
            format.currency = Currency.getInstance(price.priceCurrencyCode)
            "${format.format(price.priceAmountMicros / 1_000_000.0 / weeksPerPeriod)} / wk"
        }
        base.copy(
            formattedPrice = "${price.formattedPrice} / $suffix",
            weeklyEquivalent = weekly,
            subtitle = if (trial != null) {
                "${trialDays?.let { "$it-day " } ?: ""}free trial, then ${price.formattedPrice}/$suffix"
            } else {
                "Billed every $suffix. Cancel anytime."
            },
            ctaLabel = when {
                trial == null -> "Subscribe"
                trialDays != null -> "Start $trialDays-Day Free Trial"
                else -> "Start Free Trial"
            },
            offerToken = offer.offerToken,
        )
    }

    companion object {
        private const val TAG = "AnchorBilling"
        const val PRODUCT_YEARLY = "anchor_pro_yearly"
        const val PRODUCT_MONTHLY = "anchor_pro_monthly"
        const val PRODUCT_WEEKLY = "anchor_pro_weekly"
        val PRODUCT_IDS = listOf(PRODUCT_YEARLY, PRODUCT_MONTHLY, PRODUCT_WEEKLY)
        const val NO_PRICING_MESSAGE = "Connect to Google Play Store to load live pricing."

        fun placeholderPlans(): List<ProPlanOption> = listOf(
            PRODUCT_YEARLY to "Yearly Plan",
            PRODUCT_MONTHLY to "Monthly Plan",
            PRODUCT_WEEKLY to "Weekly Plan",
        ).map { (id, title) ->
            ProPlanOption(
                productId = id,
                title = title,
                formattedPrice = title,
                weeklyEquivalent = null,
                subtitle = "Price loads from Google Play",
                badge = null,
                ctaLabel = "Subscribe",
                offerToken = null,
            )
        }
    }
}

object MonetizationLocator {
    @Volatile
    var billingManager: AnchorBillingManager? = null

    @Volatile
    var adManager: AnchorAdManager? = null
}
