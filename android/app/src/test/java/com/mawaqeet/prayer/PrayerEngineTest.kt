package com.mawaqeet.prayer

import com.mawaqeet.prayer.core.AlarmTimingMode
import com.mawaqeet.prayer.core.AsrMadhhab
import com.mawaqeet.prayer.core.CalculationMethod
import com.mawaqeet.prayer.core.HijriCalendar
import com.mawaqeet.prayer.core.PrayerAlarm
import com.mawaqeet.prayer.core.PrayerTimeCalculator
import com.mawaqeet.prayer.core.PrayerType
import com.mawaqeet.prayer.core.QiblaCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class PrayerEngineTest {

    @Test
    fun cairoWinterPrayerTimesAreOrderedAndAccurate() {
        val tz = TimeZone.getTimeZone("Africa/Cairo")
        val daily = PrayerTimeCalculator.calculateForDate(
            year = 2026,
            month = 12,
            day = 28,
            latitude = 30.0444,
            longitude = 31.2357,
            method = CalculationMethod.EGYPT,
            madhhab = AsrMadhhab.SHAFI,
            timeZone = tz
        )

        val fajr = daily.timeOf(PrayerType.FAJR)
        val sunrise = daily.timeOf(PrayerType.SUNRISE)
        val dhuhr = daily.timeOf(PrayerType.DHUHR)
        val asr = daily.timeOf(PrayerType.ASR)
        val maghrib = daily.timeOf(PrayerType.MAGHRIB)
        val isha = daily.timeOf(PrayerType.ISHA)

        assertTrue("Fajr < Sunrise", fajr < sunrise)
        assertTrue("Sunrise < Dhuhr", sunrise < dhuhr)
        assertTrue("Dhuhr < Asr", dhuhr < asr)
        assertTrue("Asr < Maghrib", asr < maghrib)
        assertTrue("Maghrib < Isha", maghrib < isha)

        fun hourOf(ms: Long): Int = Calendar.getInstance(tz).apply { timeInMillis = ms }.get(Calendar.HOUR_OF_DAY)
        fun minOf(ms: Long): Int = Calendar.getInstance(tz).apply { timeInMillis = ms }.get(Calendar.MINUTE)

        // Cairo late December standard expectations (UTC+2):
        // Fajr ~05:18, Sunrise ~06:50, Dhuhr ~11:57, Asr ~14:44, Maghrib ~17:04, Isha ~18:27
        assertEquals(5, hourOf(fajr))
        assertTrue("Fajr minute reasonable: ${minOf(fajr)}", minOf(fajr) in 12..25)
        assertEquals(6, hourOf(sunrise))
        assertTrue("Sunrise minute reasonable: ${minOf(sunrise)}", minOf(sunrise) in 44..56)
        assertTrue("Dhuhr near noon: ${hourOf(dhuhr)}:${minOf(dhuhr)}", hourOf(dhuhr) == 11 && minOf(dhuhr) in 50..59)
        assertEquals(14, hourOf(asr))
        assertTrue("Asr minute reasonable: ${minOf(asr)}", minOf(asr) in 35..55)
        assertEquals(17, hourOf(maghrib))
        assertTrue("Maghrib minute reasonable: ${minOf(maghrib)}", minOf(maghrib) in 0..15)
        assertEquals(18, hourOf(isha))
        assertTrue("Isha minute reasonable: ${minOf(isha)}", minOf(isha) in 18..38)
    }

    @Test
    fun manualOffsetsShiftPrayerTimeExactMinutes() {
        val tz = TimeZone.getTimeZone("Africa/Cairo")
        val base = PrayerTimeCalculator.calculateForDate(
            2026, 12, 28, 30.0444, 31.2357, CalculationMethod.EGYPT, AsrMadhhab.SHAFI, emptyMap(), tz
        )
        val shifted = PrayerTimeCalculator.calculateForDate(
            2026, 12, 28, 30.0444, 31.2357, CalculationMethod.EGYPT, AsrMadhhab.SHAFI,
            mapOf(PrayerType.FAJR to 5, PrayerType.MAGHRIB to -3), tz
        )

        assertEquals(5 * 60_000L, shifted.timeOf(PrayerType.FAJR) - base.timeOf(PrayerType.FAJR))
        assertEquals(-3 * 60_000L, shifted.timeOf(PrayerType.MAGHRIB) - base.timeOf(PrayerType.MAGHRIB))
    }

    @Test
    fun qiblaFromCairoPointsSoutheast() {
        val bearing = QiblaCalculator.bearingDegrees(30.0444, 31.2357)
        val distance = QiblaCalculator.distanceKm(30.0444, 31.2357)
        // Expected Cairo -> Mecca bearing is ~136°, distance ~1285 km
        assertTrue("Bearing $bearing should be ~136°", bearing in 134.0..138.0)
        assertTrue("Distance $distance should be ~1285 km", distance in 1250.0..1320.0)
        assertEquals("الجنوب الشرقي", QiblaCalculator.cardinalDirectionAr(bearing))
    }

    @Test
    fun hijriDateConversionAndOffset() {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(2026, Calendar.DECEMBER, 28)
        }
        val hijri = HijriCalendar.fromGregorian(cal, offsetDays = 0)
        assertTrue("Hijri year should be 1448, got ${hijri.year}", hijri.year == 1448)
        assertTrue("Hijri day should be valid 1..30", hijri.day in 1..30)
        assertTrue("Hijri month name non-empty", hijri.monthNameAr.isNotBlank())
    }

    @Test
    fun flexibleBeforeAndAfterOffsetsAreSignedProperly() {
        val before = PrayerAlarm(
            id = "1",
            label = "قبل الفجر",
            prayer = PrayerType.FAJR,
            timingMode = AlarmTimingMode.BEFORE,
            minutesOffset = 20
        )
        val at = PrayerAlarm(
            id = "2",
            label = "أذان الفجر",
            prayer = PrayerType.FAJR,
            timingMode = AlarmTimingMode.AT,
            minutesOffset = 15 // ignored when AT
        )
        val after = PrayerAlarm(
            id = "3",
            label = "بعد الظهر",
            prayer = PrayerType.DHUHR,
            timingMode = AlarmTimingMode.AFTER,
            minutesOffset = 10
        )

        assertEquals(-20, before.signedOffsetMinutes)
        assertEquals(0, at.signedOffsetMinutes)
        assertEquals(10, after.signedOffsetMinutes)
        assertEquals("قبل الفجر بـ 20 دقيقة", before.timingDescription())
        assertEquals("بعد الظهر بـ 10 دقائق", after.timingDescription())
    }

    @Test
    fun hijriToGregorianRoundTripAndMonthBuilders() {
        val gregorianDays = HijriCalendar.getGregorianMonthDays(2026, 12, offsetDays = 0)
        assertEquals(31, gregorianDays.size)
        for (info in gregorianDays) {
            val back = HijriCalendar.toGregorian(info.hijri.year, info.hijri.month, info.hijri.day, offsetDays = 0)
            assertEquals("Year mismatch for ${info.hijri}", info.gregorianYear, back.get(Calendar.YEAR))
            assertEquals("Month mismatch for ${info.hijri}", info.gregorianMonth, back.get(Calendar.MONTH) + 1)
            assertEquals("Day mismatch for ${info.hijri}", info.gregorianDay, back.get(Calendar.DAY_OF_MONTH))
        }

        val ramadanDays = HijriCalendar.getHijriMonthDays(1448, 9, offsetDays = 0)
        assertTrue("Ramadan should have 29 or 30 days, got ${ramadanDays.size}", ramadanDays.size in 29..30)
        assertEquals(1, ramadanDays.first().hijri.day)
        assertEquals(9, ramadanDays.first().hijri.month)
        assertEquals("بداية شهر رمضان المبارك", ramadanDays.first().occasion)
        assertTrue("All days in Hijri month should be month 9", ramadanDays.all { it.hijri.month == 9 })
    }

    @Test
    fun hijriToGregorianRespectsOffsetDays() {
        val cal = Calendar.getInstance().apply {
            clear()
            set(2026, Calendar.DECEMBER, 30)
            set(Calendar.HOUR_OF_DAY, 12)
        }
        for (offset in -2..2) {
            val h = HijriCalendar.fromGregorian(cal, offsetDays = offset)
            val back = HijriCalendar.toGregorian(h.year, h.month, h.day, offsetDays = offset)
            assertEquals("Offset $offset year", 2026, back.get(Calendar.YEAR))
            assertEquals("Offset $offset month", 12, back.get(Calendar.MONTH) + 1)
            assertEquals("Offset $offset day", 30, back.get(Calendar.DAY_OF_MONTH))
        }
    }

    @Test
    fun locationResolverPrefersNeighborhoodOverGovernorate() {
        val resolved = com.mawaqeet.prayer.core.LocationLabelResolver.resolve(
            candidates = listOf(
                com.mawaqeet.prayer.core.RawGeocodedAddress(
                    subLocality = null,
                    locality = "القاهرة",
                    subAdminArea = "محافظة القاهرة",
                    adminArea = "محافظة القاهرة",
                    countryName = "مصر"
                ),
                com.mawaqeet.prayer.core.RawGeocodedAddress(
                    subLocality = "مدينة نصر",
                    locality = "القاهرة",
                    subAdminArea = "قسم أول مدينة نصر",
                    adminArea = "محافظة القاهرة",
                    countryName = "مصر"
                )
            ),
            latitude = 30.0561,
            longitude = 31.3301
        )
        assertEquals("مدينة نصر", resolved.displayName)
        assertEquals("القاهرة، مصر", resolved.regionSubtitle)
    }

    @Test
    fun locationResolverFiltersPlusCodesAndFallsBackToNearestDistrict() {
        val resolved = com.mawaqeet.prayer.core.LocationLabelResolver.resolve(
            candidates = listOf(
                com.mawaqeet.prayer.core.RawGeocodedAddress(
                    subLocality = "26VW+2H",
                    locality = "القاهرة",
                    subAdminArea = "محافظة القاهرة",
                    adminArea = "محافظة القاهرة",
                    countryName = "مصر"
                )
            ),
            latitude = 29.9610,
            longitude = 31.2580
        )
        assertEquals("المعادي", resolved.displayName)
        assertEquals("القاهرة، مصر", resolved.regionSubtitle)
    }

    @Test
    fun locationResolverOfflineFallbackUsesNearestCityOrDistrict() {
        val resolved = com.mawaqeet.prayer.core.LocationLabelResolver.resolve(
            candidates = emptyList(),
            latitude = 31.2140,
            longitude = 29.9470
        )
        assertEquals("سموحة", resolved.displayName)
        assertEquals("الإسكندرية، مصر", resolved.regionSubtitle)
    }
}
