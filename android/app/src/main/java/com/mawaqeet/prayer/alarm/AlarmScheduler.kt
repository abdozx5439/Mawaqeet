package com.mawaqeet.prayer.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.mawaqeet.prayer.MainActivity
import com.mawaqeet.prayer.core.AppSettings
import com.mawaqeet.prayer.core.PrayerAlarm
import com.mawaqeet.prayer.core.PrayerTimeCalculator
import com.mawaqeet.prayer.core.PrayerType
import com.mawaqeet.prayer.data.SettingsRepository
import java.util.Calendar

object AlarmScheduler {

    const val EXTRA_ALARM_ID = "extra_alarm_id"
    const val EXTRA_ALARM_LABEL = "extra_alarm_label"
    const val EXTRA_PRAYER_NAME = "extra_prayer_name"
    const val EXTRA_TIMING_DESC = "extra_timing_desc"
    const val EXTRA_TONE_TYPE = "extra_tone_type"
    const val EXTRA_CUSTOM_URI = "extra_custom_uri"
    const val EXTRA_SNOOZE_MINUTES = "extra_snooze_minutes"
    const val EXTRA_VIBRATE = "extra_vibrate"
    const val EXTRA_TRIGGER_MILLIS = "extra_trigger_millis"
    const val EXTRA_IS_SNOOZE = "extra_is_snooze"
    const val EXTRA_SILENT_ACTION = "extra_silent_action"

    const val ACTION_FIRE_ALARM = "com.mawaqeet.prayer.ACTION_FIRE_ALARM"
    const val ACTION_DAILY_REFRESH = "com.mawaqeet.prayer.ACTION_DAILY_REFRESH"
    const val ACTION_SILENT_MODE = "com.mawaqeet.prayer.ACTION_SILENT_MODE"

    const val SILENT_START = "START"
    const val SILENT_END = "END"

    fun rescheduleAll(context: Context) {
        val repo = SettingsRepository(context)
        val settings = repo.loadSettings()
        val alarms = repo.loadAlarms()

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        // Cancel existing alarm intents by ID range
        for (alarm in alarms) {
            cancelAlarmIntent(context, alarmManager, alarm.id.hashCode())
        }

        val now = System.currentTimeMillis()
        for (alarm in alarms) {
            if (!alarm.enabled || alarm.repeatDays.isEmpty()) continue
            val nextTrigger = computeNextTriggerMillis(alarm, settings, now) ?: continue
            scheduleExactAlarm(context, alarmManager, alarm, nextTrigger)
        }

        scheduleAutoSilentWindows(context, alarmManager, settings, now)
        scheduleDailyMidnightRefresh(context, alarmManager)
    }

    /**
     * Computes the next future trigger timestamp for a flexible prayer alarm
     * (before, at, or after the specified prayer, respecting repeat days).
     */
    fun computeNextTriggerMillis(
        alarm: PrayerAlarm,
        settings: AppSettings,
        nowMillis: Long
    ): Long? {
        if (alarm.repeatDays.isEmpty()) return null
        val baseCal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val offsetMs = alarm.signedOffsetMinutes * 60_000L

        // Look up to 8 days ahead to find the next valid repeat day in the future
        for (dayShift in 0..8) {
            val cal = (baseCal.clone() as Calendar).apply {
                add(Calendar.DAY_OF_MONTH, dayShift)
            }
            val dow = cal.get(Calendar.DAY_OF_WEEK)
            if (dow !in alarm.repeatDays) continue

            val dailyTimes = PrayerTimeCalculator.calculateForCalendar(cal, settings)
            val trigger = dailyTimes.timeOf(alarm.prayer) + offsetMs
            if (trigger > nowMillis + 5_000L) {
                return trigger
            }
        }
        return null
    }

    fun scheduleSnooze(context: Context, alarmIntent: Intent, snoozeMinutes: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val triggerAt = System.currentTimeMillis() + snoozeMinutes.coerceAtLeast(1) * 60_000L
        val id = alarmIntent.getStringExtra(EXTRA_ALARM_ID) ?: "snooze"
        val reqCode = ("snooze_$id").hashCode()

        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = ACTION_FIRE_ALARM
            putExtra(EXTRA_ALARM_ID, id)
            putExtra(EXTRA_ALARM_LABEL, alarmIntent.getStringExtra(EXTRA_ALARM_LABEL) ?: "منبه الصلاة")
            putExtra(EXTRA_PRAYER_NAME, alarmIntent.getStringExtra(EXTRA_PRAYER_NAME) ?: "")
            putExtra(EXTRA_TIMING_DESC, "غفوة • ${alarmIntent.getStringExtra(EXTRA_TIMING_DESC) ?: ""}")
            putExtra(EXTRA_TONE_TYPE, alarmIntent.getStringExtra(EXTRA_TONE_TYPE))
            putExtra(EXTRA_CUSTOM_URI, alarmIntent.getStringExtra(EXTRA_CUSTOM_URI))
            putExtra(EXTRA_SNOOZE_MINUTES, snoozeMinutes)
            putExtra(EXTRA_VIBRATE, alarmIntent.getBooleanExtra(EXTRA_VIBRATE, true))
            putExtra(EXTRA_TRIGGER_MILLIS, triggerAt)
            putExtra(EXTRA_IS_SNOOZE, true)
        }

        val pi = PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        setExactWakeAlarm(context, alarmManager, triggerAt, pi)
    }

    private fun scheduleExactAlarm(
        context: Context,
        alarmManager: AlarmManager,
        alarm: PrayerAlarm,
        triggerMillis: Long
    ) {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = ACTION_FIRE_ALARM
            putExtra(EXTRA_ALARM_ID, alarm.id)
            putExtra(EXTRA_ALARM_LABEL, alarm.label)
            putExtra(EXTRA_PRAYER_NAME, alarm.prayer.arabicName)
            putExtra(EXTRA_TIMING_DESC, alarm.timingDescription())
            putExtra(EXTRA_TONE_TYPE, alarm.toneType.name)
            putExtra(EXTRA_CUSTOM_URI, alarm.customToneUri)
            putExtra(EXTRA_SNOOZE_MINUTES, alarm.snoozeMinutes)
            putExtra(EXTRA_VIBRATE, alarm.vibrate)
            putExtra(EXTRA_TRIGGER_MILLIS, triggerMillis)
            putExtra(EXTRA_IS_SNOOZE, false)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            alarm.id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        setExactWakeAlarm(context, alarmManager, triggerMillis, pi)
    }

    private fun scheduleAutoSilentWindows(
        context: Context,
        alarmManager: AlarmManager,
        settings: AppSettings,
        nowMillis: Long
    ) {
        // Cancel existing auto-silent pending intents first
        for (prayer in PrayerType.entries) {
            cancelSilentIntent(context, alarmManager, 9100 + prayer.ordinal)
            cancelSilentIntent(context, alarmManager, 9200 + prayer.ordinal)
        }
        if (!settings.autoSilent.enabled || settings.autoSilent.prayers.isEmpty()) return

        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val today = PrayerTimeCalculator.calculateForCalendar(cal, settings)
        val tomorrow = PrayerTimeCalculator.calculateForCalendar(
            (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, 1) },
            settings
        )

        val delayMs = settings.autoSilent.startDelayMinutes * 60_000L
        val durationMs = settings.autoSilent.durationMinutes * 60_000L

        for (prayer in settings.autoSilent.prayers) {
            val startCandidate = today.timeOf(prayer) + delayMs
            val startMillis = if (startCandidate > nowMillis + 3_000L) {
                startCandidate
            } else {
                tomorrow.timeOf(prayer) + delayMs
            }
            val endMillis = startMillis + durationMs

            val startIntent = Intent(context, SilentModeReceiver::class.java).apply {
                action = ACTION_SILENT_MODE
                putExtra(EXTRA_SILENT_ACTION, SILENT_START)
                putExtra(EXTRA_PRAYER_NAME, prayer.arabicName)
            }
            val startPi = PendingIntent.getBroadcast(
                context,
                9100 + prayer.ordinal,
                startIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            setExactSafe(alarmManager, startMillis, startPi)

            val endIntent = Intent(context, SilentModeReceiver::class.java).apply {
                action = ACTION_SILENT_MODE
                putExtra(EXTRA_SILENT_ACTION, SILENT_END)
                putExtra(EXTRA_PRAYER_NAME, prayer.arabicName)
            }
            val endPi = PendingIntent.getBroadcast(
                context,
                9200 + prayer.ordinal,
                endIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            setExactSafe(alarmManager, endMillis, endPi)
        }
    }

    private fun scheduleDailyMidnightRefresh(context: Context, alarmManager: AlarmManager) {
        val cal = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 5)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = ACTION_DAILY_REFRESH
        }
        val pi = PendingIntent.getBroadcast(
            context,
            8800,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        setExactSafe(alarmManager, cal.timeInMillis, pi)
    }

    private fun setExactWakeAlarm(
        context: Context,
        alarmManager: AlarmManager,
        triggerAtMillis: Long,
        operation: PendingIntent
    ) {
        val showIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else true

        if (canExact) {
            runCatching {
                val info = AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent)
                alarmManager.setAlarmClock(info, operation)
            }.onFailure {
                setExactSafe(alarmManager, triggerAtMillis, operation)
            }
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, operation)
        }
    }

    private fun setExactSafe(
        alarmManager: AlarmManager,
        triggerAtMillis: Long,
        operation: PendingIntent
    ) {
        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else true

        if (canExact) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, operation)
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, operation)
        }
    }

    private fun cancelAlarmIntent(context: Context, alarmManager: AlarmManager, reqCode: Int) {
        val intent = Intent(context, AlarmReceiver::class.java).apply { action = ACTION_FIRE_ALARM }
        val pi = PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) alarmManager.cancel(pi)
    }

    private fun cancelSilentIntent(context: Context, alarmManager: AlarmManager, reqCode: Int) {
        val intent = Intent(context, SilentModeReceiver::class.java).apply { action = ACTION_SILENT_MODE }
        val pi = PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) alarmManager.cancel(pi)
    }
}
