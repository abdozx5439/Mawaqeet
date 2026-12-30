package com.mawaqeet.prayer.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.mawaqeet.prayer.widget.WidgetUpdater

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val validActions = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_DATE_CHANGED
        )
        if (intent.action in validActions) {
            AlarmScheduler.rescheduleAll(context)
            WidgetUpdater.refreshAll(context)
        }
    }
}
