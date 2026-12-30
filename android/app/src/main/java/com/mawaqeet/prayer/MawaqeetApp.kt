package com.mawaqeet.prayer

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.mawaqeet.prayer.alarm.AlarmPlaybackService
import com.mawaqeet.prayer.alarm.AlarmScheduler

class MawaqeetApp : Application() {
    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
        AlarmScheduler.rescheduleAll(this)
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = getSystemService(NotificationManager::class.java) ?: return

        val alarmChannel = NotificationChannel(
            AlarmPlaybackService.CHANNEL_ALARMS,
            getString(R.string.channel_alarms),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "تنبيهات الأذان ومنبهات قبل وبعد الصلاة"
            setSound(null, null) // Audio handled by AdhanAudioPlayer / AlarmPlaybackService
            enableVibration(true)
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
        }

        val reminderChannel = NotificationChannel(
            AlarmPlaybackService.CHANNEL_REMINDERS,
            getString(R.string.channel_reminders),
            NotificationManager.IMPORTANCE_DEFAULT
        )

        val silentChannel = NotificationChannel(
            AlarmPlaybackService.CHANNEL_SILENT,
            getString(R.string.channel_silent),
            NotificationManager.IMPORTANCE_LOW
        )

        nm.createNotificationChannels(listOf(alarmChannel, reminderChannel, silentChannel))
    }
}
