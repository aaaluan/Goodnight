package com.jinye.haomian.reminders

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.util.Log
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import java.io.File

/**
 * Plays a reminder's custom audio the moment it fires: a short-lived mediaPlayback foreground
 * service whose notification is the reminder itself, so the island/notification and the audio
 * appear together without any user interaction. Playback loops through the alarm stream and
 * stops on its own after [PLAY_DURATION_MS], leaving the notification in place, or immediately
 * when the user acts on the reminder. When headphones are connected the player explicitly
 * prefers that output so the reminder is heard in the headphones instead of the speaker.
 */
class ReminderAudioService : Service() {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var player: MediaPlayer? = null

    // Whether the reminder notification is still owned by this service as its foreground one.
    private var holdsForeground = false

    @Volatile
    private var activeType: ReminderType? = null

    @Volatile
    private var previewPlayback = false

    private val stopRunnable = Runnable { finishPlayback(detachNotification = true) }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        instance = this
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val type = ReminderType.fromExtra(intent?.getStringExtra(EXTRA_TYPE))
        val text = intent?.getStringExtra(EXTRA_TEXT)
        val audioPath = intent?.getStringExtra(EXTRA_AUDIO_PATH)
        if (type == null || text == null || audioPath == null) {
            stopSelf()
            return START_NOT_STICKY
        }
        val live = intent.getBooleanExtra(EXTRA_LIVE, false)
        val preview = intent.getBooleanExtra(EXTRA_PREVIEW, false)
        activeType = type
        previewPlayback = preview
        mainHandler.removeCallbacks(stopRunnable)
        releasePlayer()

        val notification = NotificationHelper.buildReminderNotification(
            context = this,
            type = type,
            text = text,
            live = live,
            silent = true,
            preview = preview,
        )
        val notificationId = if (preview) type.previewNotificationId else type.notificationId
        val started = try {
            ServiceCompat.startForeground(
                this,
                notificationId,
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
            // No foreground slot: fall back to the plain notification with the channel's own alert.
            NotificationHelper.postReminder(this, type, text, live = live, preview = preview)
            stopSelf()
            return START_NOT_STICKY
        }
        holdsForeground = true

        val mediaPlayer = startPlayback(audioPath)
        if (mediaPlayer == null) {
            // Unreadable audio: keep the reminder visible as a regular alerting notification.
            if (holdsForeground) {
                holdsForeground = false
                runCatching { ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE) }
            }
            NotificationHelper.postReminder(this, type, text, live = live, preview = preview)
            stopSelf()
            return START_NOT_STICKY
        }
        player = mediaPlayer
        mainHandler.postDelayed(stopRunnable, PLAY_DURATION_MS)
        return START_NOT_STICKY
    }

    private fun startPlayback(path: String): MediaPlayer? {
        val file = File(path)
        if (!file.isFile || file.length() <= 0L) return null
        return try {
            MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build(),
                )
                setWakeMode(applicationContext, PowerManager.PARTIAL_WAKE_LOCK)
                setDataSource(file.absolutePath)
                // Explicit routing must be set once the data source exists and before prepare()
                // creates the underlying audio track; alarm audio otherwise stays on the speaker.
                val headphone = preferredHeadphone()
                if (headphone != null) {
                    val accepted = runCatching { setPreferredDevice(headphone) }.getOrDefault(false)
                    Log.i(TAG, "prefer output type=${headphone.type} id=${headphone.id} accepted=$accepted")
                } else {
                    Log.i(TAG, "no headphone output; default routing")
                }
                isLooping = true
                prepare()
                start()
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun preferredHeadphone(): AudioDeviceInfo? {
        val audioManager = getSystemService(AudioManager::class.java) ?: return null
        val outputs = runCatching {
            audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS).toList()
        }.getOrNull() ?: return null
        return HeadphoneRouting.pickDevice(outputs)
    }

    private fun releasePlayer() {
        val current = player ?: return
        player = null
        runCatching { current.stop() }
        runCatching { current.release() }
    }

    private fun finishPlayback(detachNotification: Boolean) {
        mainHandler.removeCallbacks(stopRunnable)
        releasePlayer()
        if (holdsForeground) {
            holdsForeground = false
            runCatching {
                ServiceCompat.stopForeground(
                    this,
                    if (detachNotification) ServiceCompat.STOP_FOREGROUND_DETACH else ServiceCompat.STOP_FOREGROUND_REMOVE,
                )
            }
        }
        stopSelf()
    }

    override fun onDestroy() {
        mainHandler.removeCallbacks(stopRunnable)
        releasePlayer()
        if (holdsForeground) {
            holdsForeground = false
            runCatching { ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE) }
        }
        activeType = null
        previewPlayback = false
        instance = null
        super.onDestroy()
    }

    companion object {
        private const val TAG = "ReminderAudio"
        private const val EXTRA_TYPE = "reminder_type"
        private const val EXTRA_TEXT = "reminder_text"
        private const val EXTRA_AUDIO_PATH = "reminder_audio_path"
        private const val EXTRA_LIVE = "reminder_live"
        private const val EXTRA_PREVIEW = "reminder_preview"
        private const val PLAY_DURATION_MS = 180_000L

        @Volatile
        private var instance: ReminderAudioService? = null

        fun start(
            context: Context,
            type: ReminderType,
            text: String,
            audioPath: String,
            live: Boolean,
            preview: Boolean,
        ): Boolean {
            val intent = Intent(context, ReminderAudioService::class.java).apply {
                putExtra(EXTRA_TYPE, type.extraValue)
                putExtra(EXTRA_TEXT, text)
                putExtra(EXTRA_AUDIO_PATH, audioPath)
                putExtra(EXTRA_LIVE, live)
                putExtra(EXTRA_PREVIEW, preview)
            }
            return try {
                ContextCompat.startForegroundService(context, intent)
                true
            } catch (_: Exception) {
                false
            }
        }

        /** Stops playback for [type] (or any reminder when null) together with its service. */
        fun stop(context: Context, type: ReminderType? = null) {
            val current = instance ?: return
            if (type != null && current.activeType != type) return
            runCatching { context.stopService(Intent(context, ReminderAudioService::class.java)) }
        }

        /** Stops a running preview playback; a real reminder playing at the same time is kept. */
        fun stopPreview(context: Context) {
            val current = instance ?: return
            if (!current.previewPlayback) return
            runCatching { context.stopService(Intent(context, ReminderAudioService::class.java)) }
        }
    }
}
