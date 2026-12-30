package com.mawaqeet.prayer.data

import android.content.Context
import android.content.SharedPreferences
import com.mawaqeet.prayer.core.AlarmTimingMode
import com.mawaqeet.prayer.core.AppSettings
import com.mawaqeet.prayer.core.AppThemeMode
import com.mawaqeet.prayer.core.AsrMadhhab
import com.mawaqeet.prayer.core.AutoSilentSettings
import com.mawaqeet.prayer.core.CalculationMethod
import com.mawaqeet.prayer.core.PrayerAlarm
import com.mawaqeet.prayer.core.PrayerType
import com.mawaqeet.prayer.core.ToneType
import com.mawaqeet.prayer.core.WidgetSettings
import com.mawaqeet.prayer.core.WidgetTheme
import org.json.JSONArray
import org.json.JSONObject

class SettingsRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadSettings(): AppSettings {
        val raw = prefs.getString(KEY_SETTINGS, null) ?: return AppSettings()
        return runCatching {
            val json = JSONObject(raw)
            val offsets = mutableMapOf<PrayerType, Int>()
            json.optJSONObject("manualOffsetsMinutes")?.let { obj ->
                for (prayer in PrayerType.entries) {
                    if (obj.has(prayer.name)) {
                        offsets[prayer] = obj.optInt(prayer.name, 0)
                    }
                }
            }

            val wObj = json.optJSONObject("widgetSettings")
            val widget = if (wObj != null) {
                WidgetSettings(
                    theme = enumOrDefault(wObj.optString("theme"), WidgetTheme.EMERALD),
                    opacity = wObj.optDouble("opacity", 0.92).toFloat().coerceIn(0f, 1f),
                    accentHex = wObj.optString("accentHex", "#F0C96D").ifBlank { "#F0C96D" },
                    showHijri = wObj.optBoolean("showHijri", true),
                    showCity = wObj.optBoolean("showCity", true),
                    showSunrise = wObj.optBoolean("showSunrise", true),
                    use24Hour = wObj.optBoolean("use24Hour", false)
                )
            } else WidgetSettings()

            val sObj = json.optJSONObject("autoSilent")
            val silent = if (sObj != null) {
                val prayersArr = sObj.optJSONArray("prayers")
                val prayersSet = if (prayersArr != null) {
                    (0 until prayersArr.length()).mapNotNull { i ->
                        runCatching { PrayerType.valueOf(prayersArr.getString(i)) }.getOrNull()
                    }.toSet()
                } else PrayerType.obligatory.toSet()

                AutoSilentSettings(
                    enabled = sObj.optBoolean("enabled", false),
                    startDelayMinutes = sObj.optInt("startDelayMinutes", 2).coerceIn(0, 15),
                    durationMinutes = sObj.optInt("durationMinutes", 15).coerceIn(5, 60),
                    prayers = prayersSet
                )
            } else AutoSilentSettings()

            AppSettings(
                cityName = json.optString("cityName", "القاهرة"),
                countryName = json.optString("countryName", "مصر"),
                latitude = json.optDouble("latitude", 30.0444),
                longitude = json.optDouble("longitude", 31.2357),
                method = enumOrDefault(json.optString("method"), CalculationMethod.EGYPT),
                madhhab = enumOrDefault(json.optString("madhhab"), AsrMadhhab.SHAFI),
                use24Hour = json.optBoolean("use24Hour", false),
                hijriOffsetDays = json.optInt("hijriOffsetDays", 0).coerceIn(-2, 2),
                manualOffsetsMinutes = offsets,
                appThemeMode = enumOrDefault(json.optString("appThemeMode"), AppThemeMode.SYSTEM),
                widgetSettings = widget,
                autoSilent = silent,
                useGpsLocation = json.optBoolean("useGpsLocation", false),
                flipToStopAdhan = json.optBoolean("flipToStopAdhan", true)
            )
        }.getOrDefault(AppSettings())
    }

    fun saveSettings(settings: AppSettings) {
        val offsetsObj = JSONObject()
        for ((prayer, value) in settings.manualOffsetsMinutes) {
            offsetsObj.put(prayer.name, value)
        }
        val widgetObj = JSONObject().apply {
            put("theme", settings.widgetSettings.theme.name)
            put("opacity", settings.widgetSettings.opacity.toDouble())
            put("accentHex", settings.widgetSettings.accentHex)
            put("showHijri", settings.widgetSettings.showHijri)
            put("showCity", settings.widgetSettings.showCity)
            put("showSunrise", settings.widgetSettings.showSunrise)
            put("use24Hour", settings.widgetSettings.use24Hour)
        }
        val silentPrayers = JSONArray().apply {
            settings.autoSilent.prayers.forEach { put(it.name) }
        }
        val silentObj = JSONObject().apply {
            put("enabled", settings.autoSilent.enabled)
            put("startDelayMinutes", settings.autoSilent.startDelayMinutes)
            put("durationMinutes", settings.autoSilent.durationMinutes)
            put("prayers", silentPrayers)
        }
        val json = JSONObject().apply {
            put("cityName", settings.cityName)
            put("countryName", settings.countryName)
            put("latitude", settings.latitude)
            put("longitude", settings.longitude)
            put("method", settings.method.name)
            put("madhhab", settings.madhhab.name)
            put("use24Hour", settings.use24Hour)
            put("hijriOffsetDays", settings.hijriOffsetDays)
            put("manualOffsetsMinutes", offsetsObj)
            put("appThemeMode", settings.appThemeMode.name)
            put("widgetSettings", widgetObj)
            put("autoSilent", silentObj)
            put("useGpsLocation", settings.useGpsLocation)
            put("flipToStopAdhan", settings.flipToStopAdhan)
        }
        prefs.edit().putString(KEY_SETTINGS, json.toString()).apply()
    }

    fun loadAlarms(): List<PrayerAlarm> {
        val raw = prefs.getString(KEY_ALARMS, null) ?: return PrayerAlarm.defaultAlarms().also {
            saveAlarms(it)
        }
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                val daysArr = obj.optJSONArray("repeatDays")
                val days = if (daysArr != null && daysArr.length() > 0) {
                    (0 until daysArr.length()).map { daysArr.getInt(it) }.toSet()
                } else PrayerAlarm.ALL_DAYS
                PrayerAlarm(
                    id = obj.getString("id"),
                    label = obj.optString("label", "منبه الصلاة"),
                    prayer = enumOrDefault(obj.optString("prayer"), PrayerType.FAJR),
                    timingMode = enumOrDefault(obj.optString("timingMode"), AlarmTimingMode.AT),
                    minutesOffset = obj.optInt("minutesOffset", 0).coerceIn(0, 180),
                    enabled = obj.optBoolean("enabled", true),
                    repeatDays = days,
                    snoozeMinutes = obj.optInt("snoozeMinutes", 10).coerceIn(1, 30),
                    toneType = enumOrDefault(obj.optString("toneType"), ToneType.ADHAN_MELODY),
                    customToneUri = obj.optString("customToneUri", "").ifBlank { null },
                    customToneName = obj.optString("customToneName", "").ifBlank { null },
                    vibrate = obj.optBoolean("vibrate", true)
                )
            }
        }.getOrElse { PrayerAlarm.defaultAlarms() }
    }

    fun saveAlarms(alarms: List<PrayerAlarm>) {
        val arr = JSONArray()
        for (alarm in alarms) {
            val daysArr = JSONArray().apply { alarm.repeatDays.forEach { put(it) } }
            arr.put(
                JSONObject().apply {
                    put("id", alarm.id)
                    put("label", alarm.label)
                    put("prayer", alarm.prayer.name)
                    put("timingMode", alarm.timingMode.name)
                    put("minutesOffset", alarm.minutesOffset)
                    put("enabled", alarm.enabled)
                    put("repeatDays", daysArr)
                    put("snoozeMinutes", alarm.snoozeMinutes)
                    put("toneType", alarm.toneType.name)
                    put("customToneUri", alarm.customToneUri ?: "")
                    put("customToneName", alarm.customToneName ?: "")
                    put("vibrate", alarm.vibrate)
                }
            )
        }
        prefs.edit().putString(KEY_ALARMS, arr.toString()).apply()
    }

    fun savePreviousRingerMode(mode: Int, previousFilter: Int) {
        prefs.edit()
            .putInt(KEY_PREV_RINGER_MODE, mode)
            .putInt(KEY_PREV_DND_FILTER, previousFilter)
            .putBoolean(KEY_SILENT_ACTIVE, true)
            .apply()
    }

    fun isSilentActive(): Boolean = prefs.getBoolean(KEY_SILENT_ACTIVE, false)
    fun getPreviousRingerMode(): Int = prefs.getInt(KEY_PREV_RINGER_MODE, -1)
    fun getPreviousDndFilter(): Int = prefs.getInt(KEY_PREV_DND_FILTER, -1)
    fun clearSilentActive() {
        prefs.edit().putBoolean(KEY_SILENT_ACTIVE, false).apply()
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(name: String?, default: T): T {
        if (name.isNullOrBlank()) return default
        return runCatching { enumValueOf<T>(name) }.getOrDefault(default)
    }

    companion object {
        private const val PREFS_NAME = "mawaqeet_prefs"
        private const val KEY_SETTINGS = "settings_json"
        private const val KEY_ALARMS = "alarms_json"
        private const val KEY_PREV_RINGER_MODE = "prev_ringer_mode"
        private const val KEY_PREV_DND_FILTER = "prev_dnd_filter"
        private const val KEY_SILENT_ACTIVE = "silent_active"
    }
}
