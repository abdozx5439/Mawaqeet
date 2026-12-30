package com.mawaqeet.prayer.core

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.math.tan

/**
 * Pure offline astronomical prayer time calculator based on Jean Meeus solar equations
 * and PrayTimes standard conventions, supporting Egyptian General Authority of Survey
 * (19.5° Fajr, 17.5° Isha) and other major calculation methods.
 */
object PrayerTimeCalculator {

    fun calculateForDate(
        year: Int,
        month: Int, // 1..12
        day: Int,
        latitude: Double,
        longitude: Double,
        method: CalculationMethod,
        madhhab: AsrMadhhab,
        manualOffsetsMinutes: Map<PrayerType, Int> = emptyMap(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): DailyPrayerTimes {
        val baseCal = Calendar.getInstance(timeZone).apply {
            clear()
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, 12)
        }
        val tzHours = timeZone.getOffset(baseCal.timeInMillis) / 3_600_000.0

        val jDate = julianDate(year, month, day) - longitude / (15.0 * 24.0)

        // Initial approximations in day fraction
        var tFajr = 5.0 / 24.0
        var tSunrise = 6.0 / 24.0
        var tDhuhr = 12.0 / 24.0
        var tAsr = 13.0 / 24.0
        var tSunset = 18.0 / 24.0
        var tIsha = 18.0 / 24.0

        // Two refinement iterations yield sub-minute accuracy
        repeat(2) {
            tDhuhr = computeMidDay(jDate + tDhuhr) / 24.0
            tSunrise = computeSunAngleTime(jDate + tSunrise, 0.833, latitude, isMorning = true) / 24.0
            tSunset = computeSunAngleTime(jDate + tSunset, 0.833, latitude, isMorning = false) / 24.0
            tFajr = computeSunAngleTime(jDate + tFajr, method.fajrAngle, latitude, isMorning = true) / 24.0
            tAsr = computeAsrTime(jDate + tAsr, madhhab.shadowFactor, latitude) / 24.0
            tIsha = if (method.ishaIntervalMinutes == null) {
                computeSunAngleTime(jDate + tIsha, method.ishaAngle, latitude, isMorning = false) / 24.0
            } else {
                tSunset + method.ishaIntervalMinutes / (60.0 * 24.0)
            }
        }

        val hoursMap = mutableMapOf(
            PrayerType.FAJR to adjustToLocal(tFajr * 24.0, tzHours, longitude),
            PrayerType.SUNRISE to adjustToLocal(tSunrise * 24.0, tzHours, longitude),
            PrayerType.DHUHR to adjustToLocal(tDhuhr * 24.0, tzHours, longitude),
            PrayerType.ASR to adjustToLocal(tAsr * 24.0, tzHours, longitude),
            PrayerType.MAGHRIB to adjustToLocal(tSunset * 24.0, tzHours, longitude),
            PrayerType.ISHA to if (method.ishaIntervalMinutes != null) {
                adjustToLocal(tSunset * 24.0, tzHours, longitude) + method.ishaIntervalMinutes / 60.0
            } else {
                adjustToLocal(tIsha * 24.0, tzHours, longitude)
            }
        )

        val timesMillis = mutableMapOf<PrayerType, Long>()
        for (prayer in PrayerType.entries) {
            val rawHour = hoursMap[prayer] ?: 0.0
            val offsetMin = manualOffsetsMinutes[prayer] ?: 0
            val totalMinutes = (rawHour * 60.0).roundToLong() + offsetMin
            val midnight = Calendar.getInstance(timeZone).apply {
                clear()
                set(Calendar.YEAR, year)
                set(Calendar.MONTH, month - 1)
                set(Calendar.DAY_OF_MONTH, day)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            timesMillis[prayer] = midnight.timeInMillis + totalMinutes * 60_000L
        }

        return DailyPrayerTimes(year, month, day, timesMillis)
    }

    fun calculateForCalendar(
        calendar: Calendar,
        settings: AppSettings,
        timeZone: TimeZone = TimeZone.getDefault()
    ): DailyPrayerTimes {
        return calculateForDate(
            year = calendar.get(Calendar.YEAR),
            month = calendar.get(Calendar.MONTH) + 1,
            day = calendar.get(Calendar.DAY_OF_MONTH),
            latitude = settings.latitude,
            longitude = settings.longitude,
            method = settings.method,
            madhhab = settings.madhhab,
            manualOffsetsMinutes = settings.manualOffsetsMinutes,
            timeZone = timeZone
        )
    }

    fun findNextPrayer(
        nowMillis: Long,
        settings: AppSettings,
        timeZone: TimeZone = TimeZone.getDefault(),
        includeSunrise: Boolean = false
    ): NextPrayerInfo {
        val todayCal = Calendar.getInstance(timeZone).apply { timeInMillis = nowMillis }
        val todayTimes = calculateForCalendar(todayCal, settings, timeZone)

        val eligible = if (includeSunrise) PrayerType.entries else PrayerType.obligatory

        for (prayer in eligible) {
            val t = todayTimes.timeOf(prayer)
            if (t > nowMillis) {
                val prev = eligible.lastOrNull { todayTimes.timeOf(it) <= nowMillis }
                    ?.let { todayTimes.timeOf(it) }
                    ?: run {
                        val yCal = (todayCal.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, -1) }
                        calculateForCalendar(yCal, settings, timeZone).timeOf(PrayerType.ISHA)
                    }
                return NextPrayerInfo(
                    prayer = prayer,
                    timeMillis = t,
                    isTomorrow = false,
                    previousTimeMillis = prev
                )
            }
        }

        // Otherwise next prayer is tomorrow's Fajr
        val tomorrowCal = (todayCal.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, 1) }
        val tomorrowTimes = calculateForCalendar(tomorrowCal, settings, timeZone)
        return NextPrayerInfo(
            prayer = PrayerType.FAJR,
            timeMillis = tomorrowTimes.timeOf(PrayerType.FAJR),
            isTomorrow = true,
            previousTimeMillis = todayTimes.timeOf(PrayerType.ISHA)
        )
    }

    private fun adjustToLocal(hour: Double, tzHours: Double, longitude: Double): Double {
        return fixHour(hour + tzHours - longitude / 15.0)
    }

    private fun julianDate(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2.0 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    private data class SunPosition(val declination: Double, val equationOfTime: Double)

    private fun sunPosition(jd: Double): SunPosition {
        val d = jd - 2451545.0
        val g = fixAngle(357.529 + 0.98560028 * d)
        val q = fixAngle(280.459 + 0.98564736 * d)
        val l = fixAngle(q + 1.915 * dsin(g) + 0.020 * dsin(2.0 * g))
        val e = 23.439 - 0.00000036 * d

        val ra = darctan2(dcos(e) * dsin(l), dcos(l)) / 15.0
        val eqt = q / 15.0 - fixHour(ra)
        val decl = darcsin(dsin(e) * dsin(l))
        return SunPosition(decl, eqt)
    }

    private fun computeMidDay(jd: Double): Double {
        val eqt = sunPosition(jd).equationOfTime
        return fixHour(12.0 - eqt)
    }

    private fun computeSunAngleTime(
        jd: Double,
        angle: Double,
        latitude: Double,
        isMorning: Boolean
    ): Double {
        val decl = sunPosition(jd).declination
        val noon = computeMidDay(jd)
        val cosVal = (-dsin(angle) - dsin(decl) * dsin(latitude)) / (dcos(decl) * dcos(latitude))
        val clamped = cosVal.coerceIn(-1.0, 1.0)
        val t = darccos(clamped) / 15.0
        return noon + if (isMorning) -t else t
    }

    private fun computeAsrTime(jd: Double, shadowFactor: Double, latitude: Double): Double {
        val decl = sunPosition(jd).declination
        val angle = -darccot(shadowFactor + dtan(kotlin.math.abs(latitude - decl)))
        return computeSunAngleTime(jd, angle, latitude, isMorning = false)
    }

    private fun dtr(deg: Double): Double = deg * PI / 180.0
    private fun rtd(rad: Double): Double = rad * 180.0 / PI
    private fun dsin(d: Double): Double = sin(dtr(d))
    private fun dcos(d: Double): Double = cos(dtr(d))
    private fun dtan(d: Double): Double = tan(dtr(d))
    private fun darcsin(x: Double): Double = rtd(asin(x))
    private fun darccos(x: Double): Double = rtd(acos(x))
    private fun darctan2(y: Double, x: Double): Double = rtd(atan2(y, x))
    private fun darccot(x: Double): Double = rtd(atan(1.0 / x))

    private fun fixAngle(a: Double): Double = fix(a, 360.0)
    private fun fixHour(a: Double): Double = fix(a, 24.0)

    private fun fix(value: Double, base: Double): Double {
        var v = value - base * floor(value / base)
        if (v < 0) v += base
        return v
    }
}
