package com.mawaqeet.prayer.alarm

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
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
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import com.mawaqeet.prayer.R
import com.mawaqeet.prayer.core.ToneType
import com.mawaqeet.prayer.core.formatClockTime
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
        val triggerMillis = intent.getLongExtra(AlarmScheduler.EXTRA_TRIGGER_MILLIS, System.currentTimeMillis())
        val isSnooze = intent.getBooleanExtra(AlarmScheduler.EXTRA_IS_SNOOZE, false)
        val settings = runCatching { SettingsRepository(this).loadSettings() }.getOrNull()
        val flipToStopEnabled = settings?.flipToStopAdhan ?: true
        val use24Hour = settings?.use24Hour ?: false

        val notification = buildAlarmNotification(
            sourceIntent = intent,
            label = label,
            prayerName = prayerName,
            timingDesc = timingDesc,
            snoozeMin = snoozeMin,
            triggerMillis = triggerMillis,
            use24Hour = use24Hour,
            isSnooze = isSnooze,
            flipToStopEnabled = flipToStopEnabled
        )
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
        snoozeMin: Int,
        triggerMillis: Long,
        use24Hour: Boolean,
        isSnooze: Boolean,
        flipToStopEnabled: Boolean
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

        val fallbackTitle = if (prayerName.isNotBlank() && !label.contains(prayerName)) {
            "$label • $prayerName"
        } else {
            label
        }
        val subtitleText = listOf(prayerName, timingDesc)
            .filter { it.isNotBlank() }
            .distinct()
            .joinToString(" • ")
            .ifBlank { "حان الآن وقت التنبيه" }
        val timeText = formatClockTime(triggerMillis, use24Hour)
        val kickerText = if (isSnooze) "مواقيت • تنبيه الغفوة" else "مواقيت • حان الآن وقت الصلاة"
        val hintText = if (flipToStopEnabled) {
            "يُغلق تلقائياً بعد انتهاء الأذان أو عند قلب الهاتف"
        } else {
            "يُغلق تلقائياً فور انتهاء الملف الصوتي"
        }
        val logoBitmap = createRoundedLogoBitmap()

        val collapsedView = RemoteViews(packageName, R.layout.notification_alarm_collapsed).apply {
            setTextViewText(R.id.notif_collapsed_title, fallbackTitle)
            setTextViewText(R.id.notif_collapsed_subtitle, subtitleText)
            setTextViewText(R.id.notif_collapsed_time, timeText)
            logoBitmap?.let { setImageViewBitmap(R.id.notif_collapsed_logo, it) }
            setOnClickPendingIntent(R.id.notif_collapsed_btn_stop, stopPi)
        }

        val expandedView = RemoteViews(packageName, R.layout.notification_alarm_expanded).apply {
            setTextViewText(R.id.notif_expanded_kicker, kickerText)
            setTextViewText(R.id.notif_expanded_title, label)
            setTextViewText(R.id.notif_expanded_subtitle, subtitleText)
            setTextViewText(R.id.notif_expanded_time, timeText)
            setTextViewText(R.id.notif_expanded_hint, hintText)
            setTextViewText(R.id.notif_btn_snooze_text, "غفوة $snoozeMin د")
            logoBitmap?.let { setImageViewBitmap(R.id.notif_expanded_logo, it) }
            setOnClickPendingIntent(R.id.notif_btn_stop, stopPi)
            setOnClickPendingIntent(R.id.notif_btn_snooze, snoozePi)
        }

        return NotificationCompat.Builder(this, CHANNEL_ALARMS)
            .setSmallIcon(R.drawable.ic_notif_crescent)
            .setColor(0xFF0E4D3B.toInt())
            .setContentTitle(fallbackTitle)
            .setContentText(subtitleText)
            .apply { logoBitmap?.let { setLargeIcon(it) } }
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setCustomContentView(collapsedView)
            .setCustomBigContentView(expandedView)
            .setCustomHeadsUpContentView(expandedView)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setOnlyAlertOnce(false)
            .setFullScreenIntent(fullScreenPi, true)
            .setContentIntent(fullScreenPi)
            .build()
    }

    private fun createRoundedLogoBitmap(): Bitmap? {
        return runCatching {
            val sizePx = (resources.displayMetrics.density * 48f).toInt().coerceIn(96, 192)
            val raw = BitmapFactory.decodeResource(resources, R.drawable.app_logo) ?: return null
            val scaled = if (raw.width != sizePx || raw.height != sizePx) {
                Bitmap.createScaledBitmap(raw, sizePx, sizePx, true).also {
                    if (it !== raw) raw.recycle()
                }
            } else {
                raw
            }

            val output = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(output)
            val rect = Rect(0, 0, sizePx, sizePx)
            val rectF = RectF(rect)
            val radius = sizePx * 0.24f

            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
            canvas.drawRoundRect(rectF, radius, radius, paint)
            paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
            canvas.drawBitmap(scaled, rect, rect, paint)
            if (scaled !== output) scaled.recycle()

            val strokeWidth = (sizePx * 0.03f).coerceAtLeast(2f)
            val borderRect = RectF(
                strokeWidth / 2f,
                strokeWidth / 2f,
                sizePx - strokeWidth / 2f,
                sizePx - strokeWidth / 2f
            )
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                this.strokeWidth = strokeWidth
                color = 0xAAF0C96D.toInt()
            }
            canvas.drawRoundRect(borderRect, radius, radius, borderPaint)
            output
        }.getOrNull()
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
