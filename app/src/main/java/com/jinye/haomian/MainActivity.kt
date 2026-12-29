package com.jinye.haomian

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jinye.haomian.reminders.ReminderScheduler
import com.jinye.haomian.reminders.ReminderType
import com.jinye.haomian.ui.AppRoot
import com.jinye.haomian.ui.AppViewModel
import com.jinye.haomian.ui.splash.PoemSplashScreen
import com.jinye.haomian.ui.theme.GoodnightTheme

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels { AppViewModel.Factory }

    private val timeChangeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            vm.refreshNow()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Launches from a reminder notification go straight to the screen; the poem splash is
        // only for regular cold starts.
        val skipSplash = intent?.getBooleanExtra(EXTRA_OPEN_HOME, false) == true ||
            intent?.getBooleanExtra(EXTRA_REMINDER_TAP, false) == true
        handleIntent(intent)
        enableEdgeToEdge()
        setContent {
            val settings by vm.settings.collectAsStateWithLifecycle()
            val launchPoem by vm.launchPoem.collectAsStateWithLifecycle()
            GoodnightTheme(themeMode = settings.themeMode) {
                var showSplash by rememberSaveable { mutableStateOf(!skipSplash) }
                Box(Modifier.fillMaxSize()) {
                    AppRoot(vm)
                    if (showSplash) {
                        PoemSplashScreen(
                            poem = launchPoem,
                            onFinished = { showSplash = false },
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    // Tapping a reminder notification or the island card opens the Home page and closes that
    // reminder (its audio stops); tapping the alarm icon only opens Home. The extras are consumed
    // so that a later resume of the same intent does not jump back to Home again.
    private fun handleIntent(intent: Intent?) {
        if (intent == null) return
        if (intent.getBooleanExtra(EXTRA_OPEN_HOME, false)) {
            intent.removeExtra(EXTRA_OPEN_HOME)
            vm.requestHome()
        }
        if (intent.getBooleanExtra(EXTRA_REMINDER_TAP, false)) {
            intent.removeExtra(EXTRA_REMINDER_TAP)
            val type = ReminderType.fromExtra(intent.getStringExtra(ReminderScheduler.EXTRA_TYPE))
            if (type != null) {
                if (intent.getBooleanExtra(EXTRA_PREVIEW, false)) {
                    vm.stopReminderPreview(type)
                } else {
                    vm.closeReminder(type)
                }
            }
            intent.removeExtra(EXTRA_PREVIEW)
        }
    }

    override fun onResume() {
        super.onResume()
        vm.rescheduleReminders()
    }

    override fun onStart() {
        super.onStart()
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
            addAction(Intent.ACTION_DATE_CHANGED)
        }
        ContextCompat.registerReceiver(this, timeChangeReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
    }

    override fun onStop() {
        unregisterReceiver(timeChangeReceiver)
        super.onStop()
    }

    companion object {
        const val EXTRA_OPEN_HOME = "open_home"
        const val EXTRA_REMINDER_TAP = "reminder_tap"
        const val EXTRA_PREVIEW = "preview"

        /** Brings the task to the front on the Home page. */
        fun homeIntent(context: Context): Intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_HOME, true)
        }

        /** Content intent of a reminder notification: opens Home and closes that reminder. */
        fun reminderIntent(context: Context, type: ReminderType, preview: Boolean): Intent =
            homeIntent(context).apply {
                putExtra(ReminderScheduler.EXTRA_TYPE, type.extraValue)
                putExtra(EXTRA_REMINDER_TAP, true)
                if (preview) putExtra(EXTRA_PREVIEW, true)
            }
    }
}
