package com.example.service

import android.content.Context
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.KeyEvent
import android.view.WindowManager
import android.widget.FrameLayout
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
import com.example.ui.overlays.ActiveInterceptionOverlay
import com.example.ui.overlays.InterceptionOverlayHost
import com.example.ui.theme.AnchorAppTheme
import kotlinx.coroutines.delay

/**
 * Crash-safe WindowManager overlay host for rendering full-screen Jetpack Compose
 * interception screens above other apps using TYPE_APPLICATION_OVERLAY.
 */
class OverlayManager(private val context: Context) {

    private val appContext = context.applicationContext
    private val windowManager = appContext.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val mainHandler = Handler(Looper.getMainLooper())

    private var rootContainer: FrameLayout? = null
    private var lifecycleOwner: OverlayLifecycleOwner? = null
    private var currentPackageName: String? = null
    private var currentOverlay: ActiveInterceptionOverlay? = null

    val isShowing: Boolean
        get() = rootContainer != null

    val activePackageName: String?
        get() = currentPackageName

    fun show(
        targetPackageName: String,
        overlay: ActiveInterceptionOverlay,
        initialRemainingSeconds: Int,
        remainingSecondsProvider: () -> Int,
        focusIntegrityStreak: Int,
        isProIroncladActive: Boolean,
        initialTrigger: String,
        isDarkTheme: Boolean,
        onReturnToFocusHome: () -> Unit,
        onEmergencyBreakConfirmed: () -> Unit,
        onStepBackWithXp: (triggerTag: String, gatewayId: String) -> Unit,
        onGrantFiveMinPass: (triggerTag: String, gatewayId: String) -> Unit,
        onDismissRequested: () -> Unit,
    ) {
        mainHandler.post {
            if (!BlockerPermissionHelper.isOverlayPermissionGranted(appContext)) return@post

            // Avoid tearing down and recreating the exact same overlay for duplicate window events
            if (isShowing && currentPackageName == targetPackageName && currentOverlay == overlay) {
                return@post
            }

            dismissInternal()

            val owner = OverlayLifecycleOwner()
            owner.onCreate()
            owner.onStart()
            owner.onResume()
            lifecycleOwner = owner
            currentPackageName = targetPackageName
            currentOverlay = overlay

            val container = object : FrameLayout(appContext) {
                override fun dispatchKeyEvent(event: KeyEvent): Boolean {
                    if (event.keyCode == KeyEvent.KEYCODE_BACK && event.action == KeyEvent.ACTION_UP) {
                        onReturnToFocusHome()
                        dismiss()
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
            }

            val resolvedDark = isDarkTheme ||
                (appContext.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                Configuration.UI_MODE_NIGHT_YES

            val composeView = ComposeView(appContext).apply {
                setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
                setViewTreeLifecycleOwner(owner)
                setViewTreeViewModelStoreOwner(owner)
                setViewTreeSavedStateRegistryOwner(owner)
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
                            isProIroncladActive = isProIroncladActive,
                            initialTrigger = initialTrigger,
                            enableBackHandler = false,
                            isSystemOverlay = true,
                            onReturnToFocusHome = {
                                dismiss()
                                onReturnToFocusHome()
                            },
                            onEmergencyBreakConfirmed = {
                                onEmergencyBreakConfirmed()
                                dismiss()
                            },
                            onStepBackWithXp = { trigger, gatewayId ->
                                onStepBackWithXp(trigger, gatewayId)
                                dismiss()
                            },
                            onGrantFiveMinPass = { trigger, gatewayId ->
                                onGrantFiveMinPass(trigger, gatewayId)
                                dismiss()
                            },
                            onDismiss = {
                                dismiss()
                                onDismissRequested()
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
            }

            val attached = runCatching {
                windowManager.addView(container, params)
                rootContainer = container
                true
            }.getOrDefault(false)

            if (!attached) {
                owner.onDestroy()
                lifecycleOwner = null
                currentPackageName = null
                currentOverlay = null
            }
        }
    }

    fun dismiss() {
        mainHandler.post { dismissInternal() }
    }

    private fun dismissInternal() {
        val view = rootContainer
        val owner = lifecycleOwner
        rootContainer = null
        lifecycleOwner = null
        currentPackageName = null
        currentOverlay = null

        if (view != null) {
            runCatching { windowManager.removeViewImmediate(view) }
                .onFailure { runCatching { windowManager.removeView(view) } }
        }
        owner?.onDestroy()
    }
}

private class OverlayLifecycleOwner :
    LifecycleOwner,
    ViewModelStoreOwner,
    SavedStateRegistryOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val store = ViewModelStore()
    private val savedStateRegistryController = SavedStateRegistryController.create(this)

    override val lifecycle: Lifecycle
        get() = lifecycleRegistry

    override val viewModelStore: ViewModelStore
        get() = store

    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateRegistryController.savedStateRegistry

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
