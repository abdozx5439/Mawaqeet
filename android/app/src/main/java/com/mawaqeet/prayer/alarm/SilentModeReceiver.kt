package com.mawaqeet.prayer.alarm

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import androidx.core.app.NotificationCompat
import com.mawaqeet.prayer.R
import com.mawaqeet.prayer.data.SettingsRepository

class SilentModeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.getStringExtra(AlarmScheduler.EXTRA_SILENT_ACTION) ?: return
        val prayerName = intent.getStringExtra(AlarmScheduler.EXTRA_PRAYER_NAME) ?: "الصلاة"

        val repo = SettingsRepository(context)
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val hasDndPolicy = nm.isNotificationPolicyAccessGranted

        if (action == AlarmScheduler.SILENT_START) {
            if (!repo.isSilentActive()) {
                val prevRinger = audioManager.ringerMode
                val prevFilter = nm.currentInterruptionFilter
                repo.savePreviousRingerMode(prevRinger, prevFilter)
            }
            runCatching {
                if (hasDndPolicy) {
                    audioManager.ringerMode = AudioManager.RINGER_MODE_SILENT
                    nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALARMS)
                } else {
                    audioManager.ringerMode = AudioManager.RINGER_MODE_VIBRATE
                }
            }
            postStatusNotification(
                nm,
                context,
                "تم تفعيل الوضع الصامت لصلاة $prayerName",
                "سيعود الهاتف لوضعه الطبيعي تلقائياً بعد انتهاء الوقت المحدد"
            )
        } else if (action == AlarmScheduler.SILENT_END && repo.isSilentActive()) {
            val prevRinger = repo.getPreviousRingerMode()
            val prevFilter = repo.getPreviousDndFilter()
            runCatching {
                if (hasDndPolicy && prevFilter > 0) {
                    nm.setInterruptionFilter(prevFilter)
                }
                if (prevRinger >= 0) {
                    audioManager.ringerMode = prevRinger
                }
            }
            repo.clearSilentActive()
            postStatusNotification(
                nm,
                context,
                "تم إنهاء الوضع الصامت",
                "عاد الهاتف لوضعه الطبيعي بعد صلاة $prayerName"
            )
        }
    }

    private fun postStatusNotification(
        nm: NotificationManager,
        context: Context,
        title: String,
        body: String
    ) {
        val notif = NotificationCompat.Builder(context, AlarmPlaybackService.CHANNEL_SILENT)
            .setSmallIcon(R.drawable.ic_notif_crescent)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setAutoCancel(true)
            .build()
        runCatching { nm.notify(5002, notif) }
    }
}
