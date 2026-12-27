package com.example.service

import android.content.Context
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.Gravity
import android.view.KeyEvent
import android.view.WindowManager
import android.widget.FrameLayout
import android.window.OnBackInvokedCallback
import android.window.OnBackInvokedDispatcher
import androidx.activity.OnBackPressedDispatcher
import androidx.activity.OnBackPressedDispatcherOwner
import androidx.activity.setViewTreeOnBackPressedDispatcherOwner
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.data.local.UlyssesFrictionLevel
import com.example.ui.overlays.ActiveInterceptionOverlay
import com.example.ui.overlays.InterceptionOverlayHost
import com.example.ui.theme.AnchorAppTheme
import kotlinx.coroutines.delay
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Crash-safe WindowManager overlay host for rendering full-screen Jetpack Compose
 * interception screens above other apps using TYPE_APPLICATION_OVERLAY.
 *
 * Uses an atomic [isOverlayShowing] flag and a 600ms per-package debounce so
 * internal activity transitions inside restricted apps never flicker or loop.
 */
class OverlayManager(private val context: Context) {

    private val appContext = context.applicationContext
    private val windowManager = appContext.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val mainHandler = Handler(Looper.getMainLooper())

    private val isOverlayShowing = AtomicBoolean(false)
    private val isExitingToHome = AtomicBoolean(false)
    private val lastShowTimestamps = ConcurrentHashMap<String, Long>()

    private var rootContainer: FrameLayout? = null
    private var lifecycleOwner: OverlayLifecycleOwner? = null
    @Volatile
    private var currentPackageName: String? = null
    private var currentOverlay: ActiveInterceptionOverlay? = null

    val isShowing: Boolean
        get() = isOverlayShowing.get() && rootContainer != null

    val activePackageName: String?
        get() = currentPackageName

    fun canAcceptNewOverlay(targetPackageName: String): Boolean {
        if (!BlockerPermissionHelper.isOverlayPermissionGranted(appContext)) return false
        if (isExitingToHome.get()) return false
        if (isOverlayShowing.get() && currentPackageName == targetPackageName) return false
        val nowElapsed = SystemClock.elapsedRealtime()
        val lastShownAt = lastShowTimestamps[targetPackageName] ?: 0L
        return (nowElapsed - lastShownAt) >= PACKAGE_DEBOUNCE_MS
    }

    fun show(
        targetPackageName: String,
        overlay: ActiveInterceptionOverlay,
        initialRemainingSeconds: Int,
        remainingSecondsProvider: () -> Int,
        focusIntegrityStreak: Int,
        ulyssesFrictionLevel: UlyssesFrictionLevel,
        initialTrigger: String,
        isDarkTheme: Boolean,
        onReturnToFocusHome: () -> Unit,
        onEmergencyBreakConfirmed: () -> Unit,
        onStepBackWithXp: (triggerTag: String, gatewayId: String) -> Unit,
        onGrantFiveMinPass: (triggerTag: String, gatewayId: String, intention: String) -> Unit,
        onDismissRequested: () -> Unit,
    ) {
        val showBlock = {
            showInternal(
                targetPackageName = targetPackageName,
                overlay = overlay,
                initialRemainingSeconds = initialRemainingSeconds,
                remainingSecondsProvider = remainingSecondsProvider,
                focusIntegrityStreak = focusIntegrityStreak,
                ulyssesFrictionLevel = ulyssesFrictionLevel,
                initialTrigger = initialTrigger,
                isDarkTheme = isDarkTheme,
                onReturnToFocusHome = onReturnToFocusHome,
                onEmergencyBreakConfirmed = onEmergencyBreakConfirmed,
                onStepBackWithXp = onStepBackWithXp,
                onGrantFiveMinPass = onGrantFiveMinPass,
                onDismissRequested = onDismissRequested,
            )
        }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            showBlock()
        } else {
            mainHandler.post(showBlock)
        }
    }

    private fun showInternal(
        targetPackageName: String,
        overlay: ActiveInterceptionOverlay,
        initialRemainingSeconds: Int,
        remainingSecondsProvider: () -> Int,
        focusIntegrityStreak: Int,
        ulyssesFrictionLevel: UlyssesFrictionLevel,
        initialTrigger: String,
        isDarkTheme: Boolean,
        onReturnToFocusHome: () -> Unit,
        onEmergencyBreakConfirmed: () -> Unit,
        onStepBackWithXp: (triggerTag: String, gatewayId: String) -> Unit,
        onGrantFiveMinPass: (triggerTag: String, gatewayId: String, intention: String) -> Unit,
        onDismissRequested: () -> Unit,
    ) {
        if (!BlockerPermissionHelper.isOverlayPermissionGranted(appContext)) return
        if (isExitingToHome.get()) return

        // Never tear down and re-add when the overlay is already visible for this package
        // (e.g. YouTube transitioning between internal activities).
        if (isOverlayShowing.get() && currentPackageName == targetPackageName) {
            return
        }

        // 600ms timestamp debounce per package name
        val nowElapsed = SystemClock.elapsedRealtime()
        val lastShownAt = lastShowTimestamps[targetPackageName] ?: 0L
        if (nowElapsed - lastShownAt < PACKAGE_DEBOUNCE_MS) {
            return
        }
        lastShowTimestamps[targetPackageName] = nowElapsed

        dismissInternal()

        val exitToHomeCleanly: (() -> Unit) -> Unit = { performActionAndGoHome ->
            if (!isExitingToHome.getAndSet(true)) {
                performActionAndGoHome()
                mainHandler.postDelayed({ dismissInternal() }, HOME_EXIT_REMOVE_DELAY_MS)
            }
        }

        val owner = OverlayLifecycleOwner {
            exitToHomeCleanly { onReturnToFocusHome() }
        }
        owner.onCreate()
        owner.onStart()
        owner.onResume()
        lifecycleOwner = owner
        currentPackageName = targetPackageName
        currentOverlay = overlay
        isOverlayShowing.set(true)

        val container = object : FrameLayout(appContext) {
            private var backInvokedCallback: Any? = null

            override fun onAttachedToWindow() {
                super.onAttachedToWindow()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val callback = OnBackInvokedCallback {
                        owner.onBackPressedDispatcher.onBackPressed()
                    }
                    backInvokedCallback = callback
                    findOnBackInvokedDispatcher()?.registerOnBackInvokedCallback(
                        OnBackInvokedDispatcher.PRIORITY_OVERLAY,
                        callback,
                    )
                }
            }

            override fun onDetachedFromWindow() {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val callback = backInvokedCallback as? OnBackInvokedCallback
                    if (callback != null) {
                        findOnBackInvokedDispatcher()?.unregisterOnBackInvokedCallback(callback)
                    }
                    backInvokedCallback = null
                }
                super.onDetachedFromWindow()
            }

            override fun dispatchKeyEvent(event: KeyEvent): Boolean {
                if (event.keyCode == KeyEvent.KEYCODE_BACK) {
                    if (event.action == KeyEvent.ACTION_UP && !event.isCanceled) {
                        exitToHomeCleanly { onReturnToFocusHome() }
                    }
                    return true
                }
                return super.dispatchKeyEvent(event)
            }
        }.apply {
            isFocusable = true
            isFocusableInTouchMode = true
            setViewTreeLifecycleOwner(owner)
            setViewTreeViewModelStoreOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
            setViewTreeOnBackPressedDispatcherOwner(owner)
            setOnKeyListener { _, keyCode, event ->
                if (keyCode == KeyEvent.KEYCODE_BACK) {
                    if (event.action == KeyEvent.ACTION_UP && !event.isCanceled) {
                        exitToHomeCleanly { onReturnToFocusHome() }
                    }
                    true
                } else {
                    false
                }
            }
        }

        val resolvedDark = isDarkTheme ||
            (appContext.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES

        val composeView = ComposeView(appContext).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setViewTreeLifecycleOwner(owner)
            setViewTreeViewModelStoreOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
            setViewTreeOnBackPressedDispatcherOwner(owner)
            setContent {
                var liveRemaining by remember(overlay) { mutableIntStateOf(initialRemainingSeconds) }

                LaunchedEffect(overlay) {
                    while (true) {
                        delay(1_000L)
                        liveRemaining = remainingSecondsProvider().coerceAtLeast(0)
                    }
                }

                AnchorAppTheme(darkTheme = resolvedDark) {
                    InterceptionOverlayHost(
                        overlay = overlay,
                        remainingTimerSeconds = liveRemaining,
                        focusIntegrityStreak = focusIntegrityStreak,
                        ulyssesFrictionLevel = ulyssesFrictionLevel,
                        initialTrigger = initialTrigger,
                        enableBackHandler = true,
                        isSystemOverlay = true,
                        onReturnToFocusHome = {
                            exitToHomeCleanly { onReturnToFocusHome() }
                        },
                        onEmergencyBreakConfirmed = {
                            onEmergencyBreakConfirmed()
                            dismissInternal()
                        },
                        onStepBackWithXp = { trigger, gatewayId ->
                            exitToHomeCleanly { onStepBackWithXp(trigger, gatewayId) }
                        },
                        onGrantFiveMinPass = { trigger, gatewayId, intention ->
                            onGrantFiveMinPass(trigger, gatewayId, intention)
                            dismissInternal()
                        },
                        onDismiss = {
                            exitToHomeCleanly { onDismissRequested() }
                        },
                    )
                }
            }
        }

        container.addView(
            composeView,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT,
            ),
        )

        val windowType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        // Do NOT set FLAG_NOT_FOCUSABLE so the overlay intercepts hardware Back & system gestures
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            windowType,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }

        val attached = runCatching {
            windowManager.addView(container, params)
            container.requestFocus()
            rootContainer = container
            true
        }.getOrDefault(false)

        if (!attached) {
            isOverlayShowing.set(false)
            isExitingToHome.set(false)
            owner.onDestroy()
            lifecycleOwner = null
            currentPackageName = null
            currentOverlay = null
        }
    }

    fun dismiss() {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            if (!isExitingToHome.get()) {
                dismissInternal()
            }
        } else {
            mainHandler.post {
                if (!isExitingToHome.get()) {
                    dismissInternal()
                }
            }
        }
    }

    private fun dismissInternal() {
        val view = rootContainer
        val owner = lifecycleOwner
        rootContainer = null
        lifecycleOwner = null
        currentPackageName = null
        currentOverlay = null
        isOverlayShowing.set(false)
        isExitingToHome.set(false)

        if (view != null) {
            runCatching { windowManager.removeViewImmediate(view) }
                .onFailure { runCatching { windowManager.removeView(view) } }
        }
        owner?.onDestroy()
    }

    companion object {
        private const val PACKAGE_DEBOUNCE_MS = 600L
        private const val HOME_EXIT_REMOVE_DELAY_MS = 150L
    }
}

private class OverlayLifecycleOwner(
    onFallbackBackPressed: () -> Unit,
) : LifecycleOwner,
    ViewModelStoreOwner,
    SavedStateRegistryOwner,
    OnBackPressedDispatcherOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val store = ViewModelStore()
    private val savedStateRegistryController = SavedStateRegistryController.create(this)
    private val backPressedDispatcher = OnBackPressedDispatcher { onFallbackBackPressed() }

    override val lifecycle: Lifecycle
        get() = lifecycleRegistry

    override val viewModelStore: ViewModelStore
        get() = store

    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateRegistryController.savedStateRegistry

    override val onBackPressedDispatcher: OnBackPressedDispatcher
        get() = backPressedDispatcher

    fun onCreate() {
        savedStateRegistryController.performAttach()
        savedStateRegistryController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
    }

    fun onStart() {
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
    }

    fun onResume() {
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
    }

    fun onDestroy() {
        if (lifecycleRegistry.currentState != Lifecycle.State.DESTROYED) {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        }
        store.clear()
    }
}
