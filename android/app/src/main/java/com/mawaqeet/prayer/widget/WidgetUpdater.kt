package com.mawaqeet.prayer.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import com.mawaqeet.prayer.MainActivity
import com.mawaqeet.prayer.R
import com.mawaqeet.prayer.core.HijriCalendar
import com.mawaqeet.prayer.core.PrayerTimeCalculator
import com.mawaqeet.prayer.core.PrayerType
import com.mawaqeet.prayer.core.WidgetSettings
import com.mawaqeet.prayer.core.WidgetTheme
import com.mawaqeet.prayer.core.formatClockTime
import com.mawaqeet.prayer.data.SettingsRepository
import java.util.Calendar

object WidgetUpdater {

    const val ACTION_REFRESH_WIDGETS = "com.mawaqeet.prayer.ACTION_REFRESH_WIDGETS"

    private data class Palette(
        val bgColor: Int,
        val bgAlpha: Int,
        val primaryText: Int,
        val secondaryText: Int,
        val accentText: Int,
        val dividerColor: Int,
        val pillColor: Int,
        val pillAlpha: Int
    )

    private fun resolvePalette(ws: WidgetSettings): Palette {
        val accent = runCatching { Color.parseColor(ws.accentHex) }.getOrDefault(Color.parseColor("#F0C96D"))
        val alphaInt = (ws.opacity.coerceIn(0f, 1f) * 255f).toInt()
        return when (ws.theme) {
            WidgetTheme.EMERALD -> Palette(
                bgColor = Color.parseColor("#0D4A39"),
                bgAlpha = alphaInt,
                primaryText = Color.WHITE,
                secondaryText = Color.parseColor("#C7DDD4"),
                accentText = accent,
                dividerColor = Color.parseColor("#33FFFFFF"),
                pillColor = accent,
                pillAlpha = 64
            )
            WidgetTheme.DARK -> Palette(
                bgColor = Color.parseColor("#12171A"),
                bgAlpha = alphaInt,
                primaryText = Color.WHITE,
                secondaryText = Color.parseColor("#B5C2C8"),
                accentText = accent,
                dividerColor = Color.parseColor("#2BFFFFFF"),
                pillColor = accent,
                pillAlpha = 58
            )
            WidgetTheme.LIGHT -> Palette(
                bgColor = Color.parseColor("#FAF8F2"),
                bgAlpha = alphaInt,
                primaryText = Color.parseColor("#10382C"),
                secondaryText = Color.parseColor("#4D655C"),
                accentText = Color.parseColor("#0D6249"),
                dividerColor = Color.parseColor("#2210382C"),
                pillColor = Color.parseColor("#0E5C45"),
                pillAlpha = 36
            )
            WidgetTheme.TRANSPARENT -> Palette(
                bgColor = Color.parseColor("#071D17"),
                bgAlpha = (ws.opacity.coerceIn(0f, 0.5f) * 255f).toInt(),
                primaryText = Color.WHITE,
                secondaryText = Color.parseColor("#E8F2EE"),
                accentText = accent,
                dividerColor = Color.parseColor("#44FFFFFF"),
                pillColor = accent,
                pillAlpha = 80
            )
        }
    }

    fun refreshAll(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val smallIds = manager.getAppWidgetIds(ComponentName(context, SmallPrayerWidgetProvider::class.java))
        for (id in smallIds) {
            updateSmallWidget(context, manager, id)
        }
        val largeIds = manager.getAppWidgetIds(ComponentName(context, LargePrayerWidgetProvider::class.java))
        for (id in largeIds) {
            updateLargeWidget(context, manager, id)
        }
    }

    fun updateSmallWidget(context: Context, manager: AppWidgetManager, widgetId: Int) {
        val settings = SettingsRepository(context).loadSettings()
        val ws = settings.widgetSettings
        val palette = resolvePalette(ws)
        val now = System.currentTimeMillis()
        val next = PrayerTimeCalculator.findNextPrayer(now, settings)
        val hijri = HijriCalendar.fromGregorian(Calendar.getInstance(), settings.hijriOffsetDays)

        val views = RemoteViews(context.packageName, R.layout.widget_small)

        views.setInt(R.id.widget_bg, "setColorFilter", palette.bgColor)
        views.setInt(R.id.widget_bg, "setImageAlpha", palette.bgAlpha)

        views.setTextViewText(R.id.widget_small_city, settings.cityName)
        views.setTextColor(R.id.widget_small_city, palette.secondaryText)
        views.setViewVisibility(R.id.widget_small_city, if (ws.showCity) View.VISIBLE else View.GONE)

        views.setTextViewText(R.id.widget_small_prayer_name, next.prayer.arabicName)
        views.setTextColor(R.id.widget_small_prayer_name, palette.primaryText)

        views.setTextViewText(R.id.widget_small_hijri, hijri.formatted())
        views.setTextColor(R.id.widget_small_hijri, palette.secondaryText)
        views.setViewVisibility(R.id.widget_small_hijri, if (ws.showHijri) View.VISIBLE else View.GONE)

        views.setTextViewText(R.id.widget_small_prayer_time, formatClockTime(next.timeMillis, ws.use24Hour))
        views.setTextColor(R.id.widget_small_prayer_time, palette.accentText)

        views.setTextColor(R.id.widget_small_countdown_prefix, palette.secondaryText)
        views.setTextColor(R.id.widget_small_countdown, palette.primaryText)

        val remainingMs = (next.timeMillis - now).coerceAtLeast(1000L)
        val baseTime = SystemClock.elapsedRealtime() + remainingMs
        views.setChronometer(R.id.widget_small_countdown, baseTime, null, true)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            views.setChronometerCountDown(R.id.widget_small_countdown, true)
        }

        views.setOnClickPendingIntent(R.id.widget_root, openAppPendingIntent(context))
        manager.updateAppWidget(widgetId, views)
    }

    fun updateLargeWidget(context: Context, manager: AppWidgetManager, widgetId: Int) {
        val settings = SettingsRepository(context).loadSettings()
        val ws = settings.widgetSettings
        val palette = resolvePalette(ws)
        val now = System.currentTimeMillis()
        val cal = Calendar.getInstance()
        val today = PrayerTimeCalculator.calculateForCalendar(cal, settings)
        val next = PrayerTimeCalculator.findNextPrayer(now, settings)
        val hijri = HijriCalendar.fromGregorian(cal, settings.hijriOffsetDays)

        val views = RemoteViews(context.packageName, R.layout.widget_large)

        views.setInt(R.id.widget_large_bg, "setColorFilter", palette.bgColor)
        views.setInt(R.id.widget_large_bg, "setImageAlpha", palette.bgAlpha)

        views.setTextViewText(R.id.widget_large_city, settings.cityName)
        views.setTextColor(R.id.widget_large_city, palette.accentText)
        views.setViewVisibility(R.id.widget_large_city, if (ws.showCity) View.VISIBLE else View.GONE)

        views.setTextViewText(R.id.widget_large_hijri, hijri.formatted())
        views.setTextColor(R.id.widget_large_hijri, palette.secondaryText)
        views.setViewVisibility(R.id.widget_large_hijri, if (ws.showHijri) View.VISIBLE else View.GONE)

        views.setTextViewText(R.id.widget_large_next_label, "القادمة: ${next.prayer.arabicName}")
        views.setTextColor(R.id.widget_large_next_label, palette.primaryText)

        views.setTextColor(R.id.widget_large_countdown, palette.accentText)
        val remainingMs = (next.timeMillis - now).coerceAtLeast(1000L)
        views.setChronometer(R.id.widget_large_countdown, SystemClock.elapsedRealtime() + remainingMs, null, true)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            views.setChronometerCountDown(R.id.widget_large_countdown, true)
        }

        views.setInt(R.id.widget_large_divider, "setBackgroundColor", palette.dividerColor)
        views.setViewVisibility(R.id.col_sunrise, if (ws.showSunrise) View.VISIBLE else View.GONE)

        val cells = listOf(
            Triple(PrayerType.FAJR, R.id.bg_fajr, R.id.lbl_fajr to R.id.time_fajr),
            Triple(PrayerType.SUNRISE, R.id.bg_sunrise, R.id.lbl_sunrise to R.id.time_sunrise),
            Triple(PrayerType.DHUHR, R.id.bg_dhuhr, R.id.lbl_dhuhr to R.id.time_dhuhr),
            Triple(PrayerType.ASR, R.id.bg_asr, R.id.lbl_asr to R.id.time_asr),
            Triple(PrayerType.MAGHRIB, R.id.bg_maghrib, R.id.lbl_maghrib to R.id.time_maghrib),
            Triple(PrayerType.ISHA, R.id.bg_isha, R.id.lbl_isha to R.id.time_isha)
        )

        for ((prayer, bgId, textPair) in cells) {
            val (lblId, timeId) = textPair
            val isHighlighted = !next.isTomorrow && next.prayer == prayer
            val formattedShort = formatClockTime(today.timeOf(prayer), ws.use24Hour)
                .replace(" ص", "")
                .replace(" م", "")

            views.setTextViewText(timeId, formattedShort)
            if (isHighlighted) {
                views.setViewVisibility(bgId, View.VISIBLE)
                views.setInt(bgId, "setColorFilter", palette.pillColor)
                views.setInt(bgId, "setImageAlpha", palette.pillAlpha)
                views.setTextColor(lblId, palette.accentText)
                views.setTextColor(timeId, palette.primaryText)
            } else {
                views.setViewVisibility(bgId, View.INVISIBLE)
                views.setTextColor(lblId, palette.secondaryText)
                views.setTextColor(timeId, palette.primaryText)
            }
        }

        views.setOnClickPendingIntent(R.id.widget_large_root, openAppPendingIntent(context))
        manager.updateAppWidget(widgetId, views)
    }

    private fun openAppPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            700,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
