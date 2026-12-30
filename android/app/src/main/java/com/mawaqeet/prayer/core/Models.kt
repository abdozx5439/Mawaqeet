package com.mawaqeet.prayer.core

import java.util.Calendar

enum class PrayerType(
    val arabicName: String,
    val isObligatory: Boolean = true
) {
    FAJR("الفجر"),
    SUNRISE("الشروق", isObligatory = false),
    DHUHR("الظهر"),
    ASR("العصر"),
    MAGHRIB("المغرب"),
    ISHA("العشاء");

    companion object {
        val obligatory = entries.filter { it.isObligatory }
    }
}

enum class CalculationMethod(
    val arabicName: String,
    val shortName: String,
    val fajrAngle: Double,
    val ishaAngle: Double,
    val ishaIntervalMinutes: Int? = null
) {
    EGYPT("الهيئة المصرية العامة للمساحة", "المساحة المصرية", 19.5, 17.5),
    UMM_AL_QURA("أم القرى (مكة المكرمة)", "أم القرى", 18.5, 0.0, ishaIntervalMinutes = 90),
    MWL("رابطة العالم الإسلامي", "الرابطة العالمية", 18.0, 17.0),
    ISNA("الجمعية الإسلامية بأمريكا الشمالية", "ISNA", 15.0, 15.0),
    KARACHI("جامعة العلوم الإسلامية بكراتشي", "كراتشي", 18.0, 18.0)
}

enum class AsrMadhhab(
    val arabicName: String,
    val shadowFactor: Double
) {
    SHAFI("الشافعي / المالكي / الحنبلي", 1.0),
    HANAFI("الحنفي", 2.0)
}

enum class AlarmTimingMode(val arabicLabel: String) {
    BEFORE("قبل الصلاة"),
    AT("وقت الصلاة"),
    AFTER("بعد الصلاة")
}

enum class ToneType(
    val arabicName: String,
    val description: String
) {
    ADHAN_MELODY("أذان / نداء هادئ", "نغمة روحانية مدمجة تشبه نداء الأذان"),
    TAKBEER_CHIME("تكبيرة قصيرة", "تنبيه قصير وهادئ بلمسة روحانية"),
    SOFT_BELL("رنين ناعم", "نغمة متدرجة لطيفة للاستيقاظ"),
    CLASSIC_ALARM("منبه قوي", "صوت منبه واضح للفجر والصلوات المهمة"),
    SYSTEM_ALARM("نغمة منبه الجهاز", "يستخدم نغمة المنبه الافتراضية للهاتف"),
    CUSTOM_URI("صوت مخصص من الجهاز", "اختيار ملف أذان MP3 أو نغمة من هاتفك")
}

enum class WidgetTheme(val arabicName: String) {
    EMERALD("زمردي"),
    DARK("داكن"),
    LIGHT("فاتح"),
    TRANSPARENT("شفاف")
}

enum class AppThemeMode(val arabicName: String) {
    SYSTEM("تلقائي حسب الجهاز"),
    LIGHT("فاتح"),
    DARK("داكن")
}

data class PrayerAlarm(
    val id: String,
    val label: String,
    val prayer: PrayerType,
    val timingMode: AlarmTimingMode = AlarmTimingMode.AT,
    val minutesOffset: Int = 0,
    val enabled: Boolean = true,
    val repeatDays: Set<Int> = ALL_DAYS,
    val snoozeMinutes: Int = 10,
    val toneType: ToneType = ToneType.ADHAN_MELODY,
    val customToneUri: String? = null,
    val customToneName: String? = null,
    val vibrate: Boolean = true
) {
    val signedOffsetMinutes: Int
        get() = when (timingMode) {
            AlarmTimingMode.BEFORE -> -minutesOffset
            AlarmTimingMode.AT -> 0
            AlarmTimingMode.AFTER -> minutesOffset
        }

    fun timingDescription(): String {
        return when (timingMode) {
            AlarmTimingMode.AT -> "عند أذان ${prayer.arabicName}"
            AlarmTimingMode.BEFORE -> if (minutesOffset == 0) {
                "عند أذان ${prayer.arabicName}"
            } else {
                "قبل ${prayer.arabicName} بـ ${formatMinutesArabic(minutesOffset)}"
            }
            AlarmTimingMode.AFTER -> if (minutesOffset == 0) {
                "عند أذان ${prayer.arabicName}"
            } else {
                "بعد ${prayer.arabicName} بـ ${formatMinutesArabic(minutesOffset)}"
            }
        }
    }

    companion object {
        val ALL_DAYS: Set<Int> = setOf(
            Calendar.SATURDAY,
            Calendar.SUNDAY,
            Calendar.MONDAY,
            Calendar.TUESDAY,
            Calendar.WEDNESDAY,
            Calendar.THURSDAY,
            Calendar.FRIDAY
        )

        fun defaultAlarms(): List<PrayerAlarm> = listOf(
            PrayerAlarm(
                id = "adhan_fajr",
                label = "أذان الفجر",
                prayer = PrayerType.FAJR,
                timingMode = AlarmTimingMode.AT,
                minutesOffset = 0,
                enabled = true,
                toneType = ToneType.ADHAN_MELODY
            ),
            PrayerAlarm(
                id = "pre_fajr",
                label = "الاستيقاظ قبل الفجر",
                prayer = PrayerType.FAJR,
                timingMode = AlarmTimingMode.BEFORE,
                minutesOffset = 20,
                enabled = true,
                snoozeMinutes = 5,
                toneType = ToneType.SOFT_BELL
            ),
            PrayerAlarm(
                id = "adhan_dhuhr",
                label = "أذان الظهر",
                prayer = PrayerType.DHUHR,
                timingMode = AlarmTimingMode.AT,
                minutesOffset = 0,
                enabled = true,
                toneType = ToneType.ADHAN_MELODY
            ),
            PrayerAlarm(
                id = "post_dhuhr_adhkar",
                label = "تذكير ما بعد الظهر",
                prayer = PrayerType.DHUHR,
                timingMode = AlarmTimingMode.AFTER,
                minutesOffset = 10,
                enabled = false,
                toneType = ToneType.TAKBEER_CHIME
            ),
            PrayerAlarm(
                id = "adhan_asr",
                label = "أذان العصر",
                prayer = PrayerType.ASR,
                timingMode = AlarmTimingMode.AT,
                minutesOffset = 0,
                enabled = true,
                toneType = ToneType.ADHAN_MELODY
            ),
            PrayerAlarm(
                id = "adhan_maghrib",
                label = "أذان المغرب",
                prayer = PrayerType.MAGHRIB,
                timingMode = AlarmTimingMode.AT,
                minutesOffset = 0,
                enabled = true,
                toneType = ToneType.ADHAN_MELODY
            ),
            PrayerAlarm(
                id = "adhan_isha",
                label = "أذان العشاء",
                prayer = PrayerType.ISHA,
                timingMode = AlarmTimingMode.AT,
                minutesOffset = 0,
                enabled = true,
                toneType = ToneType.ADHAN_MELODY
            )
        )
    }
}

data class WidgetSettings(
    val theme: WidgetTheme = WidgetTheme.EMERALD,
    val opacity: Float = 0.92f,
    val accentHex: String = "#F0C96D",
    val showHijri: Boolean = true,
    val showCity: Boolean = true,
    val showSunrise: Boolean = true,
    val use24Hour: Boolean = false
)

data class AutoSilentSettings(
    val enabled: Boolean = false,
    val startDelayMinutes: Int = 2,
    val durationMinutes: Int = 15,
    val prayers: Set<PrayerType> = PrayerType.obligatory.toSet()
)

data class AppSettings(
    val cityName: String = "القاهرة",
    val countryName: String = "مصر",
    val latitude: Double = 30.0444,
    val longitude: Double = 31.2357,
    val method: CalculationMethod = CalculationMethod.EGYPT,
    val madhhab: AsrMadhhab = AsrMadhhab.SHAFI,
    val use24Hour: Boolean = false,
    val hijriOffsetDays: Int = 0,
    val manualOffsetsMinutes: Map<PrayerType, Int> = emptyMap(),
    val appThemeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val widgetSettings: WidgetSettings = WidgetSettings(),
    val autoSilent: AutoSilentSettings = AutoSilentSettings(),
    val useGpsLocation: Boolean = false,
    val flipToStopAdhan: Boolean = true
) {
    fun offsetFor(prayer: PrayerType): Int = manualOffsetsMinutes[prayer] ?: 0
}

data class DailyPrayerTimes(
    val year: Int,
    val month: Int, // 1..12
    val day: Int,
    val timesMillis: Map<PrayerType, Long>
) {
    fun timeOf(prayer: PrayerType): Long = timesMillis[prayer] ?: 0L
}

data class NextPrayerInfo(
    val prayer: PrayerType,
    val timeMillis: Long,
    val isTomorrow: Boolean,
    val previousTimeMillis: Long
)

data class CityOption(
    val nameAr: String,
    val countryAr: String,
    val latitude: Double,
    val longitude: Double,
    val areaAr: String = ""
)

fun formatMinutesArabic(minutes: Int): String {
    return when (minutes) {
        1 -> "دقيقة"
        2 -> "دقيقتين"
        in 3..10 -> "$minutes دقائق"
        else -> "$minutes دقيقة"
    }
}

fun formatClockTime(millis: Long, use24Hour: Boolean): String {
    val cal = Calendar.getInstance().apply { timeInMillis = millis }
    val hour24 = cal.get(Calendar.HOUR_OF_DAY)
    val minute = cal.get(Calendar.MINUTE)
    return if (use24Hour) {
        String.format(java.util.Locale.ENGLISH, "%02d:%02d", hour24, minute)
    } else {
        val period = if (hour24 < 12) "ص" else "م"
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        String.format(java.util.Locale.ENGLISH, "%02d:%02d %s", hour12, minute, period)
    }
}

fun formatCountdown(remainingMillis: Long): String {
    val totalSeconds = (remainingMillis.coerceAtLeast(0L)) / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return String.format(java.util.Locale.ENGLISH, "%02d:%02d:%02d", hours, minutes, seconds)
}

fun dayOfWeekArabicShort(dayOfWeek: Int): String = when (dayOfWeek) {
    Calendar.SATURDAY -> "س"
    Calendar.SUNDAY -> "ح"
    Calendar.MONDAY -> "ن"
    Calendar.TUESDAY -> "ث"
    Calendar.WEDNESDAY -> "ر"
    Calendar.THURSDAY -> "خ"
    Calendar.FRIDAY -> "ج"
    else -> ""
}

fun dayOfWeekArabicFull(dayOfWeek: Int): String = when (dayOfWeek) {
    Calendar.SATURDAY -> "السبت"
    Calendar.SUNDAY -> "الأحد"
    Calendar.MONDAY -> "الإثنين"
    Calendar.TUESDAY -> "الثلاثاء"
    Calendar.WEDNESDAY -> "الأربعاء"
    Calendar.THURSDAY -> "الخميس"
    Calendar.FRIDAY -> "الجمعة"
    else -> ""
}
