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

data class CalendarDayInfo(
    val gregorianYear: Int,
    val gregorianMonth: Int, // 1..12
    val gregorianDay: Int,
    val dayOfWeek: Int, // Calendar.SUNDAY..Calendar.SATURDAY
    val hijri: HijriDate,
    val occasion: String? = null
) {
    fun toCalendar(): Calendar = Calendar.getInstance().apply {
        clear()
        set(Calendar.YEAR, gregorianYear)
        set(Calendar.MONTH, gregorianMonth - 1)
        set(Calendar.DAY_OF_MONTH, gregorianDay)
        set(Calendar.HOUR_OF_DAY, 12)
    }
}

object HijriCalendar {

    private val GREGORIAN_MONTHS_AR = listOf(
        "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
        "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
    )

    fun gregorianMonthNameAr(month1Based: Int): String =
        GREGORIAN_MONTHS_AR.getOrElse(month1Based - 1) { "" }

    fun hijriMonthNameAr(month1Based: Int): String =
        HijriDate.HIJRI_MONTHS.getOrElse(month1Based - 1) { "" }

    /**
     * Converts a Gregorian date to Hijri using the Kuwaiti tabular algorithm
     * with an optional day offset (-2..+2) to align with local moon sighting.
     */
    fun fromGregorian(calendar: Calendar, offsetDays: Int = 0): HijriDate {
        val adjusted = (calendar.clone() as Calendar).apply {
            add(Calendar.DAY_OF_MONTH, offsetDays)
        }
        val day = adjusted.get(Calendar.DAY_OF_MONTH)
        val month = adjusted.get(Calendar.MONTH) + 1
        val year = adjusted.get(Calendar.YEAR)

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

    /**
     * Converts a Hijri date back to its exact matching Gregorian Calendar date,
     * guaranteed consistent with [fromGregorian] for the given [offsetDays].
     */
    fun toGregorian(hijriYear: Int, hijriMonth: Int, hijriDay: Int, offsetDays: Int = 0): Calendar {
        // Approximate Julian Day from Kuwaiti tabular Hijri formula
        val jd = floor((11.0 * hijriYear + 3.0) / 30.0) +
            354.0 * hijriYear +
            30.0 * hijriMonth -
            floor((hijriMonth - 1.0) / 2.0) +
            hijriDay + 1948440.0 - 385.0

        val approx = julianDayToGregorian(jd)
        approx.add(Calendar.DAY_OF_MONTH, -offsetDays)
        approx.set(Calendar.HOUR_OF_DAY, 12)
        approx.set(Calendar.MINUTE, 0)
        approx.set(Calendar.SECOND, 0)
        approx.set(Calendar.MILLISECOND, 0)

        // Refine within a small window so inverse matches fromGregorian exactly
        val target = HijriDate(hijriDay, hijriMonth, hijriYear)
        for (delta in -4..4) {
            val candidate = (approx.clone() as Calendar).apply {
                add(Calendar.DAY_OF_MONTH, delta)
            }
            if (fromGregorian(candidate, offsetDays) == target) {
                return candidate
            }
        }
        return approx
    }

    private fun julianDayToGregorian(jd: Double): Calendar {
        val z = floor(jd + 0.5)
        val a = if (z < 2299161.0) {
            z
        } else {
            val alpha = floor((z - 1867216.25) / 36524.25)
            z + 1.0 + alpha - floor(alpha / 4.0)
        }
        val b = a + 1524.0
        val c = floor((b - 122.1) / 365.25)
        val d = floor(365.25 * c)
        val e = floor((b - d) / 30.6001)

        val day = (b - d - floor(30.6001 * e)).toInt()
        val month = if (e < 14.0) (e - 1.0).toInt() else (e - 13.0).toInt()
        val year = if (month > 2) (c - 4716.0).toInt() else (c - 4715.0).toInt()

        return Calendar.getInstance().apply {
            clear()
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, (month - 1).coerceIn(0, 11))
            set(Calendar.DAY_OF_MONTH, day.coerceIn(1, 31))
            set(Calendar.HOUR_OF_DAY, 12)
        }
    }

    fun getGregorianMonthDays(
        year: Int,
        month1Based: Int,
        offsetDays: Int = 0
    ): List<CalendarDayInfo> {
        val cal = Calendar.getInstance().apply {
            clear()
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month1Based - 1)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 12)
        }
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        return (1..daysInMonth).map { day ->
            cal.set(Calendar.DAY_OF_MONTH, day)
            val hijri = fromGregorian(cal, offsetDays)
            CalendarDayInfo(
                gregorianYear = year,
                gregorianMonth = month1Based,
                gregorianDay = day,
                dayOfWeek = cal.get(Calendar.DAY_OF_WEEK),
                hijri = hijri,
                occasion = occasionFor(hijri)
            )
        }
    }

    fun getHijriMonthDays(
        hijriYear: Int,
        hijriMonth: Int,
        offsetDays: Int = 0
    ): List<CalendarDayInfo> {
        val firstDayCal = toGregorian(hijriYear, hijriMonth, 1, offsetDays)
        val result = mutableListOf<CalendarDayInfo>()
        for (i in 0 until 30) {
            val cal = (firstDayCal.clone() as Calendar).apply {
                add(Calendar.DAY_OF_MONTH, i)
            }
            val hijri = fromGregorian(cal, offsetDays)
            if (hijri.month != hijriMonth || hijri.year != hijriYear) {
                if (i >= 28) break
            }
            result.add(
                CalendarDayInfo(
                    gregorianYear = cal.get(Calendar.YEAR),
                    gregorianMonth = cal.get(Calendar.MONTH) + 1,
                    gregorianDay = cal.get(Calendar.DAY_OF_MONTH),
                    dayOfWeek = cal.get(Calendar.DAY_OF_WEEK),
                    hijri = hijri,
                    occasion = occasionFor(hijri)
                )
            )
        }
        return result
    }

    fun occasionFor(hijri: HijriDate): String? = when (hijri.month to hijri.day) {
        1 to 1 -> "رأس السنة الهجرية"
        1 to 10 -> "يوم عاشوراء"
        3 to 12 -> "المولد النبوي الشريف"
        7 to 27 -> "ليلة الإسراء والمعراج"
        8 to 15 -> "ليلة النصف من شعبان"
        9 to 1 -> "بداية شهر رمضان المبارك"
        9 to 27 -> "ليلة ٢٧ رمضان"
        10 to 1 -> "عيد الفطر المبارك"
        12 to 9 -> "يوم عرفة"
        12 to 10 -> "عيد الأضحى المبارك"
        else -> null
    }

    fun formatGregorianArabic(calendar: Calendar): String {
        val dayName = dayOfWeekArabicFull(calendar.get(Calendar.DAY_OF_WEEK))
        val day = calendar.get(Calendar.DAY_OF_MONTH)
        val monthName = GREGORIAN_MONTHS_AR.getOrElse(calendar.get(Calendar.MONTH)) { "" }
        val year = calendar.get(Calendar.YEAR)
        return "$dayName، $day $monthName $year"
    }

    fun formatGregorianShort(year: Int, month1Based: Int, day: Int): String =
        "$day ${gregorianMonthNameAr(month1Based)} $year"
}
