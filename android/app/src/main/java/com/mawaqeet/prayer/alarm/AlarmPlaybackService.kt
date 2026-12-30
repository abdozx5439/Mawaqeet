package com.mawaqeet.prayer.alarm

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import com.mawaqeet.prayer.R
import com.mawaqeet.prayer.core.ToneType

class AlarmPlaybackService : Service() {

    private var audioPlayer: AdhanAudioPlayer? = null
    private var vibrator: Vibrator? = null
    private var lastAlarmIntent: Intent? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent == null) return START_NOT_STICKY

        when (intent.action) {
            ACTION_STOP -> {
                stopPlayback()
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_SNOOZE -> {
                val base = lastAlarmIntent ?: intent
                val snoozeMin = base.getIntExtra(AlarmScheduler.EXTRA_SNOOZE_MINUTES, 10)
                AlarmScheduler.scheduleSnooze(this, base, snoozeMin)
                stopPlayback()
                stopSelf()
                return START_NOT_STICKY
            }
        }

        lastAlarmIntent = Intent(intent)
        val label = intent.getStringExtra(AlarmScheduler.EXTRA_ALARM_LABEL) ?: "منبه الصلاة"
        val prayerName = intent.getStringExtra(AlarmScheduler.EXTRA_PRAYER_NAME) ?: ""
        val timingDesc = intent.getStringExtra(AlarmScheduler.EXTRA_TIMING_DESC) ?: ""
        val toneType = runCatching {
            ToneType.valueOf(intent.getStringExtra(AlarmScheduler.EXTRA_TONE_TYPE) ?: ToneType.ADHAN_MELODY.name)
        }.getOrDefault(ToneType.ADHAN_MELODY)
        val customUri = intent.getStringExtra(AlarmScheduler.EXTRA_CUSTOM_URI)
        val vibrate = intent.getBooleanExtra(AlarmScheduler.EXTRA_VIBRATE, true)
        val snoozeMin = intent.getIntExtra(AlarmScheduler.EXTRA_SNOOZE_MINUTES, 10)

        val notification = buildAlarmNotification(intent, label, prayerName, timingDesc, snoozeMin)
        startForeground(NOTIF_ID, notification)

        // Start audio
        audioPlayer = AdhanAudioPlayer(this).also {
            it.play(toneType, customUri, loop = true)
        }

        // Start vibration
        if (vibrate) {
            startVibration()
        }

        // Launch full screen activity (best effort for lockscreen)
        runCatching {
            val activityIntent = Intent(this, AlarmActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                putExtras(intent)
            }
            startActivity(activityIntent)
        }

        return START_NOT_STICKY
    }

    private fun buildAlarmNotification(
        sourceIntent: Intent,
        label: String,
        prayerName: String,
        timingDesc: String,
        snoozeMin: Int
    ): Notification {
        val fullScreenIntent = Intent(this, AlarmActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtras(sourceIntent)
        }
        val fullScreenPi = PendingIntent.getActivity(
            this,
            301,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, AlarmPlaybackService::class.java).apply { action = ACTION_STOP }
        val stopPi = PendingIntent.getService(
            this,
            302,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = Intent(this, AlarmPlaybackService::class.java).apply {
            action = ACTION_SNOOZE
            putExtras(sourceIntent)
        }
        val snoozePi = PendingIntent.getService(
            this,
            303,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (prayerName.isNotBlank()) "$label • $prayerName" else label
        return NotificationCompat.Builder(this, CHANNEL_ALARMS)
            .setSmallIcon(R.drawable.ic_notif_crescent)
            .setContentTitle(title)
            .setContentText(timingDesc.ifBlank { "حان الآن وقت التنبيه" })
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setOngoing(true)
            .setAutoCancel(false)
            .setFullScreenIntent(fullScreenPi, true)
            .setContentIntent(fullScreenPi)
            .addAction(0, "إيقاف", stopPi)
            .addAction(0, "غفوة $snoozeMin د", snoozePi)
            .build()
    }

    private fun startVibration() {
        vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
        val pattern = longArrayOf(0L, 600L, 450L, 600L, 1000L)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator?.vibrate(VibrationEffect.createWaveform(pattern, 0))
        } else {
            @Suppress("DEPRECATION")
            vibrator?.vibrate(pattern, 0)
        }
    }

    private fun stopPlayback() {
        audioPlayer?.stop()
        audioPlayer = null
        vibrator?.cancel()
        vibrator = null
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.cancel(NOTIF_ID)
    }

    override fun onDestroy() {
        stopPlayback()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val CHANNEL_ALARMS = "mawaqeet_alarms"
        const val CHANNEL_REMINDERS = "mawaqeet_reminders"
        const val CHANNEL_SILENT = "mawaqeet_silent"
        const val NOTIF_ID = 4001

        const val ACTION_STOP = "com.mawaqeet.prayer.ACTION_ALARM_STOP"
        const val ACTION_SNOOZE = "com.mawaqeet.prayer.ACTION_ALARM_SNOOZE"
    }
}
