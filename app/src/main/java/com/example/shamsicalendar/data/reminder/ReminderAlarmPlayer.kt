package com.example.shamsicalendar.data.reminder

import android.content.Context
import android.media.AudioAttributes
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager

/**
 * Plays the device's default alarm sound completely offline.
 *
 * No bundled/custom audio asset is used and the user cannot pick a sound:
 * the tone always comes from the system default alarm ringtone. Playback keeps
 * looping (where the platform supports looping ringtones) until explicitly
 * stopped from the alarm screen/notification, with a safety timeout so a
 * missed dismissal can never ring forever.
 */
object ReminderAlarmPlayer {

    private const val AUTO_STOP_TIMEOUT_MS = 5 * 60 * 1000L

    private val mainHandler = Handler(Looper.getMainLooper())

    @Volatile
    private var ringtone: Ringtone? = null

    private var wakeLock: PowerManager.WakeLock? = null

    @Volatile
    var isPlaying: Boolean = false
        private set

    private val autoStopRunnable = Runnable { stopInternal() }

    /** Starts (or restarts) the default alarm sound. */
    fun play(context: Context) {
        val appContext = context.applicationContext
        runOnMain {
            stopInternal()
            startInternal(appContext)
        }
    }

    /** Starts the default alarm sound only if it is not already playing. */
    fun ensurePlaying(context: Context) {
        val appContext = context.applicationContext
        runOnMain {
            if (!isPlaying) {
                startInternal(appContext)
            }
        }
    }

    /** Stops the alarm sound and releases its wake lock. */
    fun stop() {
        runOnMain { stopInternal() }
    }

    private fun runOnMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block()
        } else {
            mainHandler.post(block)
        }
    }

    private fun startInternal(context: Context) {
        val alarmUri = try {
            RingtoneManager.getActualDefaultRingtoneUri(context, RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
        } catch (_: Exception) {
            null
        } ?: return

        val systemRingtone = try {
            RingtoneManager.getRingtone(context, alarmUri)
        } catch (_: Exception) {
            null
        } ?: return

        systemRingtone.audioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            systemRingtone.isLooping = true
        }

        try {
            systemRingtone.play()
        } catch (_: Exception) {
            return
        }

        ringtone = systemRingtone
        isPlaying = true
        acquireWakeLock(context)

        mainHandler.removeCallbacks(autoStopRunnable)
        mainHandler.postDelayed(autoStopRunnable, AUTO_STOP_TIMEOUT_MS)
    }

    private fun stopInternal() {
        mainHandler.removeCallbacks(autoStopRunnable)
        try {
            ringtone?.stop()
        } catch (_: Exception) {
            // The ringtone may already have finished on its own.
        }
        ringtone = null
        isPlaying = false
        try {
            wakeLock?.let { if (it.isHeld) it.release() }
        } catch (_: Exception) {
            // Wake lock was already released or timed out.
        }
        wakeLock = null
    }

    private fun acquireWakeLock(context: Context) {
        try {
            val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
                ?: return
            val lock = powerManager.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK,
                "ShamsiCalendar:ReminderAlarm"
            )
            lock.setReferenceCounted(false)
            lock.acquire(AUTO_STOP_TIMEOUT_MS)
            wakeLock = lock
        } catch (_: Exception) {
            // Missing permission or power manager failure: sound still plays while allowed.
        }
    }
}
