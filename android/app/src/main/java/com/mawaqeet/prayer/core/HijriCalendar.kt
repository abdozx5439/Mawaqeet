package com.mawaqeet.prayer.core

import java.util.Calendar
import kotlin.math.floor

data class HijriDate(
    val day: Int,
    val month: Int, // 1..12
    val year: Int
) {
    val monthNameAr: String
        get() = HIJRI_MONTHS.getOrElse(month - 1) { "" }

    fun formatted(): String = "$day $monthNameAr $year هـ"
    fun formattedShort(): String = "$day $monthNameAr $year"

    companion object {
        val HIJRI_MONTHS = listOf(
            "محرم",
            "صفر",
            "ربيع الأول",
            "ربيع الآخر",
            "جمادى الأولى",
            "جمادى الآخرة",
            "رجب",
            "شعبان",
            "رمضان",
            "شوال",
            "ذو القعدة",
            "ذو الحجة"
        )
    }
}

object HijriCalendar {

    private val GREGORIAN_MONTHS_AR = listOf(
        "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
        "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
    )

    /**
     * Converts a Gregorian date to Hijri using the Kuwaiti tabular algorithm
     * with an optional day offset (-2..+2) to align with local moon sighting.
     */
    fun fromGregorian(calendar: Calendar, offsetDays: Int = 0): HijriDate {
        val adjusted = (calendar.clone() as Calendar).apply {
            add(Calendar.DAY_OF_MONTH, offsetDays)
        }
        val day = adjusted.get(Calendar.DAY_OF_MONTH)
        var month = adjusted.get(Calendar.MONTH) + 1
        var year = adjusted.get(Calendar.YEAR)

        var m = month.toDouble()
        var y = year.toDouble()
        if (m < 3) {
            y -= 1.0
            m += 12.0
        }

        val a = floor(y / 100.0)
        var b = 2.0 - a + floor(a / 4.0)
        if (y < 1583) b = 0.0
        if (y == 1582.0) {
            if (m > 10) b = -10.0
            if (m == 10.0) {
                b = 0.0
                if (day > 4) b = -10.0
            }
        }

        val jd = floor(365.25 * (y + 4716.0)) + floor(30.6001 * (m + 1.0)) + day + b - 1524.0

        val z = jd + 1.0 - 1948084.0
        val iyear = 10631.0 / 30.0
        val shift1 = 8.01 / 60.0
        val cyc = floor(z / 10631.0)
        var rem = z - 10631.0 * cyc
        val j = floor((rem - shift1) / iyear)
        val iy = 30.0 * cyc + j
        rem -= floor(j * iyear + shift1)
        var im = floor((rem + 28.5001) / 29.5)
        if (im == 13.0) im = 12.0
        val id = rem - floor(29.5001 * im - 29.0)

        return HijriDate(
            day = id.toInt().coerceIn(1, 30),
            month = im.toInt().coerceIn(1, 12),
            year = iy.toInt()
        )
    }

    fun formatGregorianArabic(calendar: Calendar): String {
        val dayName = dayOfWeekArabicFull(calendar.get(Calendar.DAY_OF_WEEK))
        val day = calendar.get(Calendar.DAY_OF_MONTH)
        val monthName = GREGORIAN_MONTHS_AR.getOrElse(calendar.get(Calendar.MONTH)) { "" }
        val year = calendar.get(Calendar.YEAR)
        return "$dayName، $day $monthName $year"
    }
}
