package com.jinye.haomian.reminders

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.lifecycleScope
import com.jinye.haomian.GoodnightApp
import com.jinye.haomian.data.prefs.ReminderContent
import com.jinye.haomian.data.prefs.ThemeMode
import com.jinye.haomian.data.prefs.UserSettings
import com.jinye.haomian.ui.reminder.ReminderIsland
import com.jinye.haomian.ui.theme.GoodnightTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Translucent host for the reminder island when the overlay window cannot be used: launched as a
 * full-screen intent over the lock screen, or opened from Settings to preview draft content.
 */
class ReminderIslandActivity : ComponentActivity() {

    private var currentIntent by mutableStateOf<Intent?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val launchIntent = intent
        val launchType = ReminderType.fromExtra(launchIntent.getStringExtra(EXTRA_TYPE))
        val launchPreview = launchIntent.getBooleanExtra(EXTRA_PREVIEW, false)
        if (launchType == null || (!launchPreview && ReminderOverlayService.activeType == launchType)) {
            finish()
            return
        }
        currentIntent = launchIntent
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON,
            )
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        enableEdgeToEdge()
        val app = application as GoodnightApp
        setContent {
            val intentState = currentIntent
            val type = ReminderType.fromExtra(intentState?.getStringExtra(EXTRA_TYPE))
            val preview = intentState?.getBooleanExtra(EXTRA_PREVIEW, false) == true
            val startExpanded = intentState?.getBooleanExtra(EXTRA_EXPAND, false) == true
            val settings by produceState<UserSettings?>(initialValue = null) {
                value = app.container.settingsRepository.settings.first()
            }
            val currentSettings = settings
            if (type == null || currentSettings == null) return@setContent
            GoodnightTheme(themeMode = ThemeMode.DARK) {
                val content = if (preview) {
                    remember(intentState) {
                        ReminderContent(
                            text = intentState?.getStringExtra(EXTRA_TEXT) ?: "",
                            audioPath = intentState?.getStringExtra(EXTRA_AUDIO),
                        )
                    }
                } else {
                    type.content(currentSettings)
                }
                // Previewing from Settings only shows the draft; it must never touch real
                // reminder state (dismiss, snooze, check-in or the fired mark).
                fun closeWith(block: suspend () -> Unit) {
                    if (preview) {
                        finish()
                        return
                    }
                    lifecycleScope.launch {
                        runCatching { block() }
                        finish()
                    }
                }
                BackHandler {
                    closeWith { ReminderActions.dismiss(app, type) }
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.55f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) {
                            closeWith { ReminderActions.dismiss(app, type) }
                        },
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Box(
                        modifier = Modifier
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) { }
                            .statusBarsPadding(),
                    ) {
                        ReminderIsland(
                            type = type,
                            text = type.resolveText(this@ReminderIslandActivity, content),
                            content = content,
                            timeLabel = type.timeLabel(currentSettings),
                            isPreview = preview,
                            onCheckIn = { closeWith { ReminderActions.checkIn(app, type) } },
                            onSnooze = { closeWith { ReminderActions.snooze(app, type) } },
                            onDismiss = { closeWith { ReminderActions.dismiss(app, type) } },
                            startExpanded = startExpanded,
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        currentIntent = intent
    }

    companion object {
        private const val EXTRA_TYPE = "island_type"
        private const val EXTRA_PREVIEW = "island_preview"
        private const val EXTRA_EXPAND = "island_expand"
        private const val EXTRA_TEXT = "island_text"
        private const val EXTRA_AUDIO = "island_audio"

        fun alarmPendingIntent(context: Context, type: ReminderType): PendingIntent {
            val intent = Intent(context, ReminderIslandActivity::class.java).apply {
                putExtra(EXTRA_TYPE, type.extraValue)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }
            return PendingIntent.getActivity(
                context,
                type.requestCode + 5000,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }

        // Tapping the system island chip (or the live update card) opens the island already
        // expanded: the system chip already played the role of the collapsed pill.
        fun expandedReminderIntent(context: Context, type: ReminderType): Intent =
            Intent(context, ReminderIslandActivity::class.java).apply {
                putExtra(EXTRA_TYPE, type.extraValue)
                putExtra(EXTRA_EXPAND, true)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }

        fun previewIntent(context: Context, type: ReminderType, content: ReminderContent): Intent =
            Intent(context, ReminderIslandActivity::class.java).apply {
                putExtra(EXTRA_TYPE, type.extraValue)
                putExtra(EXTRA_PREVIEW, true)
                putExtra(EXTRA_TEXT, content.text)
                content.audioPath?.let { putExtra(EXTRA_AUDIO, it) }
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP,
                )
            }
    }
}
