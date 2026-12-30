package com.mawaqeet.prayer.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.mawaqeet.prayer.widget.WidgetUpdater

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            AlarmScheduler.ACTION_FIRE_ALARM -> {
                val serviceIntent = Intent(context, AlarmPlaybackService::class.java).apply {
                    putExtras(intent)
                }
                runCatching {
                    ContextCompat.startForegroundService(context, serviceIntent)
                }
                // Schedule next occurrences and refresh widgets immediately
                AlarmScheduler.rescheduleAll(context)
                WidgetUpdater.refreshAll(context)
            }
            AlarmScheduler.ACTION_DAILY_REFRESH -> {
                AlarmScheduler.rescheduleAll(context)
                WidgetUpdater.refreshAll(context)
            }
        }
    }
}
