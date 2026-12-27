package com.jinye.haomian.reminders

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.Gravity
import android.view.WindowInsets
import android.view.WindowManager
import androidx.compose.ui.platform.ComposeView
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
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
import com.jinye.haomian.GoodnightApp
import com.jinye.haomian.data.prefs.ReminderContent
import com.jinye.haomian.data.prefs.ThemeMode
import com.jinye.haomian.data.prefs.UserSettings
import com.jinye.haomian.ui.reminder.ReminderIsland
import com.jinye.haomian.ui.theme.GoodnightTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Shows the reminder as a Dynamic-Island style overlay window on top of other apps while the
 * phone is unlocked. Runs as a short-lived mediaPlayback foreground service so the window and
 * its looping audio/video keep playing even if the user leaves the app.
 */
class ReminderOverlayService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val mainHandler = Handler(Looper.getMainLooper())
    private var showJob: Job? = null
    private var composeView: ComposeView? = null
    private var hostOwner: IslandHostOwner? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val type = ReminderType.fromExtra(intent?.getStringExtra(EXTRA_TYPE))
        if (type == null) {
            stopSelf()
            return START_NOT_STICKY
        }
        val app = application as GoodnightApp
        showJob?.cancel()
        showJob = scope.launch {
            val settings = app.container.settingsRepository.settings.first()
            val content = type.content(settings)
            val text = type.resolveText(app, content)
            val notification = NotificationHelper.buildReminderNotification(
                context = app,
                type = type,
                text = text,
                silent = true,
                ongoing = true,
                fullScreen = false,
            )
            val started = try {
                ServiceCompat.startForeground(
                    this@ReminderOverlayService,
                    type.notificationId,
                    notification,
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                    } else {
                        0
                    },
                )
                true
            } catch (_: Exception) {
                false
            }
            if (!started) {
                fallbackToNotification(app, type, text)
                return@launch
            }
            showIsland(type, content, settings)
        }
        return START_NOT_STICKY
    }

    private fun showIsland(type: ReminderType, content: ReminderContent, settings: UserSettings) {
        removeIsland()
        val app = application as GoodnightApp
        val owner = IslandHostOwner().also { it.onCreate() }
        val serviceContext = this
        val view = ComposeView(this).apply {
            setViewTreeLifecycleOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
            setViewTreeViewModelStoreOwner(owner)
            setContent {
                GoodnightTheme(themeMode = ThemeMode.DARK) {
                    ReminderIsland(
                        type = type,
                        text = type.resolveText(serviceContext, content),
                        content = content,
                        timeLabel = type.timeLabel(settings),
                        isPreview = false,
                        onCheckIn = { handleAction(type) { ReminderActions.checkIn(app, type) } },
                        onSnooze = { handleAction(type) { ReminderActions.snooze(app, type) } },
                        onDismiss = { handleAction(type) { ReminderActions.dismiss(app, type) } },
                    )
                }
            }
        }
        try {
            getSystemService(WindowManager::class.java).addView(view, buildWindowParams())
        } catch (_: Exception) {
            owner.onDestroy()
            fallbackToNotification(app, type, type.resolveText(app, content))
            return
        }
        hostOwner = owner
        composeView = view
        activeType = type
    }

    // If the floating window cannot be shown, fall back to a regular high-priority notification
    // instead of silently dropping the reminder.
    private fun fallbackToNotification(app: GoodnightApp, type: ReminderType, text: String) {
        runCatching { ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE) }
        NotificationHelper.showReminder(app, type, text)
        stopSelf()
    }

    private fun buildWindowParams(): WindowManager.LayoutParams {
        val flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            flags,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            x = 0
            // Keep the island below the status bar: the status bar sits above app-overlay windows
            // and swallows touches, which made the pill at y=0 hard to tap.
            y = statusBarInsetPx()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                fitInsetsTypes = 0
            }
        }
        return params
    }

    private fun statusBarInsetPx(): Int {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching {
                val insets = getSystemService(WindowManager::class.java).currentWindowMetrics.windowInsets
                val bars = insets.getInsetsIgnoringVisibility(WindowInsets.Type.statusBars()).top
                val cutout = insets.displayCutout?.safeInsetTop ?: 0
                val top = maxOf(bars, cutout)
                if (top > 0) return top
            }
        }
        val res = resources
        val id = res.getIdentifier("status_bar_height", "dimen", "android")
        if (id > 0) {
            val height = res.getDimensionPixelSize(id)
            if (height > 0) return height
        }
        return (24f * res.displayMetrics.density).toInt()
    }

    private fun handleAction(type: ReminderType, block: suspend () -> Unit) {
        scope.launch {
            runCatching { block() }
            stopSelf()
        }
    }

    private fun removeIsland() {
        composeView?.let { view ->
            runCatching { getSystemService(WindowManager::class.java).removeViewImmediate(view) }
        }
        composeView = null
        hostOwner?.onDestroy()
        hostOwner = null
        activeType = null
    }

    override fun onDestroy() {
        showJob?.cancel()
        removeIsland()
        scope.cancel()
        instance = null
        super.onDestroy()
    }

    override fun onCreate() {
        super.onCreate()
        instance = this
    }

    private class IslandHostOwner : LifecycleOwner, SavedStateRegistryOwner, ViewModelStoreOwner {
        private val lifecycleRegistry = LifecycleRegistry(this)
        private val savedStateController = SavedStateRegistryController.create(this)
        private val store = ViewModelStore()

        override val lifecycle: Lifecycle get() = lifecycleRegistry
        override val savedStateRegistry: SavedStateRegistry get() = savedStateController.savedStateRegistry
        override val viewModelStore: ViewModelStore get() = store

        fun onCreate() {
            savedStateController.performAttach()
            savedStateController.performRestore(null)
            lifecycleRegistry.currentState = Lifecycle.State.CREATED
            lifecycleRegistry.currentState = Lifecycle.State.RESUMED
        }

        fun onDestroy() {
            lifecycleRegistry.currentState = Lifecycle.State.DESTROYED
            store.clear()
        }
    }

    companion object {
        private const val EXTRA_TYPE = "reminder_type"

        @Volatile
        private var instance: ReminderOverlayService? = null

        @Volatile
        var activeType: ReminderType? = null
            private set

        fun start(context: Context, type: ReminderType): Boolean {
            val intent = Intent(context, ReminderOverlayService::class.java).apply {
                putExtra(EXTRA_TYPE, type.extraValue)
            }
            return try {
                ContextCompat.startForegroundService(context, intent)
                true
            } catch (_: Exception) {
                false
            }
        }

        fun dismissIfShowing(type: ReminderType) {
            if (activeType != type) return
            dismissActive()
        }

        fun dismissActive() {
            val service = instance ?: return
            service.mainHandler.post { service.stopSelf() }
        }
    }
}
