package com.mawaqeet.prayer.alarm

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import com.mawaqeet.prayer.R
import com.mawaqeet.prayer.core.ToneType
import com.mawaqeet.prayer.data.SettingsRepository

class AlarmPlaybackService : Service(), SensorEventListener {

    private var audioPlayer: AdhanAudioPlayer? = null
    private var vibrator: Vibrator? = null
    private var lastAlarmIntent: Intent? = null
    private var sensorManager: SensorManager? = null
    private var accelerometer: Sensor? = null
    private var vibrateEnabled: Boolean = true

    // Flip-to-stop state machine (guards against false trigger if phone starts face-down)
    private var alarmStartedElapsedMs: Long = 0L
    private var sawFaceUpOrTilted: Boolean = false
    private var faceDownSinceMs: Long = 0L
    private var stoppedByUserOrAuto: Boolean = false

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent == null) return START_NOT_STICKY

        when (intent.action) {
            ACTION_STOP -> {
                finishAlarm(confirmHaptic = false)
                return START_NOT_STICKY
            }
            ACTION_SNOOZE -> {
                val base = lastAlarmIntent ?: intent
                val snoozeMin = base.getIntExtra(AlarmScheduler.EXTRA_SNOOZE_MINUTES, 10)
                AlarmScheduler.scheduleSnooze(this, base, snoozeMin)
                finishAlarm(confirmHaptic = false)
                return START_NOT_STICKY
            }
        }

        // Clean up any previous session before starting a fresh alarm
        stopPlayback()
        stoppedByUserOrAuto = false

        lastAlarmIntent = Intent(intent)
        val label = intent.getStringExtra(AlarmScheduler.EXTRA_ALARM_LABEL) ?: "منبه الصلاة"
        val prayerName = intent.getStringExtra(AlarmScheduler.EXTRA_PRAYER_NAME) ?: ""
        val timingDesc = intent.getStringExtra(AlarmScheduler.EXTRA_TIMING_DESC) ?: ""
        val toneType = runCatching {
            ToneType.valueOf(intent.getStringExtra(AlarmScheduler.EXTRA_TONE_TYPE) ?: ToneType.ADHAN_MELODY.name)
        }.getOrDefault(ToneType.ADHAN_MELODY)
        val customUri = intent.getStringExtra(AlarmScheduler.EXTRA_CUSTOM_URI)
        val vibrate = intent.getBooleanExtra(AlarmScheduler.EXTRA_VIBRATE, true)
        vibrateEnabled = vibrate
        val snoozeMin = intent.getIntExtra(AlarmScheduler.EXTRA_SNOOZE_MINUTES, 10)
        val flipToStopEnabled = runCatching {
            SettingsRepository(this).loadSettings().flipToStopAdhan
        }.getOrDefault(true)

        val notification = buildAlarmNotification(intent, label, prayerName, timingDesc, snoozeMin)
        startForeground(NOTIF_ID, notification)

        // Start audio WITHOUT looping so the alarm closes automatically once the audio finishes
        audioPlayer = AdhanAudioPlayer(this).also {
            it.play(
                toneType = toneType,
                customUri = customUri,
                loop = false,
                onComplete = {
                    if (!stoppedByUserOrAuto) {
                        finishAlarm(confirmHaptic = false)
                    }
                }
            )
        }

        // Start vibration
        if (vibrate) {
            startVibration()
        }

        // Register flip-to-stop accelerometer listener
        if (flipToStopEnabled) {
            registerFlipSensor()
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

    private fun registerFlipSensor() {
        alarmStartedElapsedMs = SystemClock.elapsedRealtime()
        sawFaceUpOrTilted = false
        faceDownSinceMs = 0L

        sensorManager = getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        accelerometer?.let { sensor ->
            sensorManager?.registerListener(this, sensor, SensorManager.SENSOR_DELAY_UI)
        }
    }

    private fun unregisterFlipSensor() {
        runCatching { sensorManager?.unregisterListener(this) }
        accelerometer = null
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null || stoppedByUserOrAuto) return
        if (event.sensor.type != Sensor.TYPE_ACCELEROMETER) return

        val x = event.values[0]
        val y = event.values[1]
        val z = event.values[2]
        val now = SystemClock.elapsedRealtime()

        // First mark when phone has been seen face-up, upright, or tilted (not resting face-down at start)
        if (!sawFaceUpOrTilted) {
            if (z > 1.5f || kotlin.math.abs(x) > 5.0f || kotlin.math.abs(y) > 5.0f) {
                sawFaceUpOrTilted = true
            }
            return
        }

        // Ignore brief initial window right after alarm triggers
        if (now - alarmStartedElapsedMs < FLIP_GRACE_MS) return

        // Detect steady face-down orientation (gravity pointing along -Z)
        if (z < FACE_DOWN_Z_THRESHOLD) {
            if (faceDownSinceMs == 0L) {
                faceDownSinceMs = now
            } else if (now - faceDownSinceMs >= FACE_DOWN_HOLD_MS) {
                finishAlarm(confirmHaptic = vibrateEnabled)
            }
        } else {
            faceDownSinceMs = 0L
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    private fun finishAlarm(confirmHaptic: Boolean) {
        if (stoppedByUserOrAuto) return
        stoppedByUserOrAuto = true
        stopPlayback()
        if (confirmHaptic) {
            playFlipConfirmVibration()
        }
        sendBroadcast(
            Intent(ACTION_ALARM_CLOSED).apply {
                setPackage(packageName)
            }
        )
        stopSelf()
    }

    private fun playFlipConfirmVibration() {
        runCatching {
            val vib = getSystemVibrator()
            val pattern = longArrayOf(0L, 90L, 70L, 90L)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib.vibrate(VibrationEffect.createWaveform(pattern, -1))
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(pattern, -1)
            }
        }
    }

    private fun getSystemVibrator(): Vibrator {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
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
        vibrator = getSystemVibrator()
        val pattern = longArrayOf(0L, 600L, 450L, 600L, 1000L)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator?.vibrate(VibrationEffect.createWaveform(pattern, 0))
        } else {
            @Suppress("DEPRECATION")
            vibrator?.vibrate(pattern, 0)
        }
    }

    private fun stopPlayback() {
        unregisterFlipSensor()
        audioPlayer?.stop()
        audioPlayer = null
        vibrator?.cancel()
        vibrator = null
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.cancel(NOTIF_ID)
    }

    override fun onDestroy() {
        stoppedByUserOrAuto = true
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
        const val ACTION_ALARM_CLOSED = "com.mawaqeet.prayer.ACTION_ALARM_CLOSED"

        private const val FLIP_GRACE_MS = 800L
        private const val FACE_DOWN_HOLD_MS = 450L
        private const val FACE_DOWN_Z_THRESHOLD = -7.0f
    }
}
