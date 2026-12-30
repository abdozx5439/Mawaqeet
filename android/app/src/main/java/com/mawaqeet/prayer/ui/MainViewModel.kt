package com.mawaqeet.prayer.ui

import android.app.Application
import android.content.Intent
import android.location.Address
import android.location.Geocoder
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mawaqeet.prayer.alarm.AdhanAudioPlayer
import com.mawaqeet.prayer.alarm.AlarmPlaybackService
import com.mawaqeet.prayer.alarm.AlarmScheduler
import com.mawaqeet.prayer.core.AppSettings
import com.mawaqeet.prayer.core.CityOption
import com.mawaqeet.prayer.core.DailyPrayerTimes
import com.mawaqeet.prayer.core.HijriCalendar
import com.mawaqeet.prayer.core.HijriDate
import com.mawaqeet.prayer.core.LocationLabelResolver
import com.mawaqeet.prayer.core.NextPrayerInfo
import com.mawaqeet.prayer.core.PrayerAlarm
import com.mawaqeet.prayer.core.PrayerTimeCalculator
import com.mawaqeet.prayer.core.PrayerType
import com.mawaqeet.prayer.core.RawGeocodedAddress
import com.mawaqeet.prayer.core.ToneType
import com.mawaqeet.prayer.core.WidgetSettings
import com.mawaqeet.prayer.data.SettingsRepository
import com.mawaqeet.prayer.widget.WidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.Locale
import kotlin.coroutines.resume

data class MainUiState(
    val settings: AppSettings = AppSettings(),
    val alarms: List<PrayerAlarm> = emptyList(),
    val nowMillis: Long = System.currentTimeMillis(),
    val todayTimes: DailyPrayerTimes = PrayerTimeCalculator.calculateForCalendar(Calendar.getInstance(), AppSettings()),
    val nextPrayer: NextPrayerInfo = PrayerTimeCalculator.findNextPrayer(System.currentTimeMillis(), AppSettings()),
    val hijriDate: HijriDate = HijriCalendar.fromGregorian(Calendar.getInstance()),
    val gregorianLabel: String = HijriCalendar.formatGregorianArabic(Calendar.getInstance()),
    val playingPreviewTone: ToneType? = null,
    val adhkarProgress: Map<String, Int> = emptyMap(),
    val tasbeehCount: Int = 0,
    val tasbeehPhraseIndex: Int = 0,
    val statusMessage: String? = null,
    val isLocatingGps: Boolean = false
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = SettingsRepository(application)
    private val previewPlayer = AdhanAudioPlayer(application)

    private val _uiState = MutableStateFlow(buildInitialState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            while (true) {
                delay(1000L)
                refreshClockTick()
            }
        }
    }

    private fun buildInitialState(): MainUiState {
        val settings = repo.loadSettings()
        val alarms = repo.loadAlarms()
        val now = System.currentTimeMillis()
        val cal = Calendar.getInstance().apply { timeInMillis = now }
        return MainUiState(
            settings = settings,
            alarms = alarms,
            nowMillis = now,
            todayTimes = PrayerTimeCalculator.calculateForCalendar(cal, settings),
            nextPrayer = PrayerTimeCalculator.findNextPrayer(now, settings),
            hijriDate = HijriCalendar.fromGregorian(cal, settings.hijriOffsetDays),
            gregorianLabel = HijriCalendar.formatGregorianArabic(cal)
        )
    }

    private fun refreshClockTick() {
        val current = _uiState.value
        val now = System.currentTimeMillis()
        val cal = Calendar.getInstance().apply { timeInMillis = now }
        val dayChanged = cal.get(Calendar.DAY_OF_MONTH) != current.todayTimes.day
        val today = if (dayChanged) {
            PrayerTimeCalculator.calculateForCalendar(cal, current.settings)
        } else current.todayTimes

        val next = if (now >= current.nextPrayer.timeMillis || dayChanged) {
            PrayerTimeCalculator.findNextPrayer(now, current.settings)
        } else current.nextPrayer

        _uiState.value = current.copy(
            nowMillis = now,
            todayTimes = today,
            nextPrayer = next,
            hijriDate = if (dayChanged) HijriCalendar.fromGregorian(cal, current.settings.hijriOffsetDays) else current.hijriDate,
            gregorianLabel = if (dayChanged) HijriCalendar.formatGregorianArabic(cal) else current.gregorianLabel
        )
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        val updated = transform(_uiState.value.settings)
        repo.saveSettings(updated)
        val now = System.currentTimeMillis()
        val cal = Calendar.getInstance().apply { timeInMillis = now }
        _uiState.value = _uiState.value.copy(
            settings = updated,
            nowMillis = now,
            todayTimes = PrayerTimeCalculator.calculateForCalendar(cal, updated),
            nextPrayer = PrayerTimeCalculator.findNextPrayer(now, updated),
            hijriDate = HijriCalendar.fromGregorian(cal, updated.hijriOffsetDays),
            gregorianLabel = HijriCalendar.formatGregorianArabic(cal)
        )
        AlarmScheduler.rescheduleAll(getApplication())
        WidgetUpdater.refreshAll(getApplication())
    }

    fun updateWidgetSettings(transform: (WidgetSettings) -> WidgetSettings) {
        updateSettings { it.copy(widgetSettings = transform(it.widgetSettings)) }
    }

    fun selectCity(city: CityOption) {
        val subtitle = listOfNotNull(
            city.areaAr.takeIf { it.isNotBlank() && it != city.nameAr },
            city.countryAr.takeIf { it.isNotBlank() }
        ).joinToString("، ")
        updateSettings {
            it.copy(
                cityName = city.nameAr,
                countryName = subtitle,
                latitude = city.latitude,
                longitude = city.longitude,
                useGpsLocation = false
            )
        }
        showStatus("تم اختيار: ${city.nameAr}" + if (subtitle.isNotBlank()) " ($subtitle)" else "")
    }

    fun setLocatingGps(locating: Boolean) {
        _uiState.value = _uiState.value.copy(isLocatingGps = locating)
    }

    fun applyGpsCoordinates(latitude: Double, longitude: Double) {
        viewModelScope.launch {
            setLocatingGps(true)
            val addresses = fetchGeocodedAddresses(latitude, longitude)
            val rawList = addresses.map { addr ->
                RawGeocodedAddress(
                    subLocality = addr.subLocality,
                    locality = addr.locality,
                    subAdminArea = addr.subAdminArea,
                    adminArea = addr.adminArea,
                    countryName = addr.countryName,
                    featureName = addr.featureName,
                    thoroughfare = addr.thoroughfare
                )
            }
            val resolved = LocationLabelResolver.resolve(
                candidates = rawList,
                latitude = latitude,
                longitude = longitude
            )
            updateSettings {
                it.copy(
                    cityName = resolved.displayName,
                    countryName = resolved.regionSubtitle,
                    latitude = latitude,
                    longitude = longitude,
                    useGpsLocation = true
                )
            }
            setLocatingGps(false)
            val detail = if (resolved.regionSubtitle.isNotBlank()) {
                "${resolved.displayName} — ${resolved.regionSubtitle}"
            } else {
                resolved.displayName
            }
            showStatus("تم تحديد الموقع: $detail")
        }
    }

    private suspend fun fetchGeocodedAddresses(latitude: Double, longitude: Double): List<Address> {
        val ctx = getApplication<Application>()
        if (!Geocoder.isPresent()) return emptyList()
        val geocoder = Geocoder(ctx, Locale("ar"))

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            suspendCancellableCoroutine { cont ->
                runCatching {
                    geocoder.getFromLocation(
                        latitude,
                        longitude,
                        5,
                        object : Geocoder.GeocodeListener {
                            override fun onGeocode(addresses: MutableList<Address>) {
                                if (cont.isActive) cont.resume(addresses)
                            }

                            override fun onError(errorMessage: String?) {
                                if (cont.isActive) cont.resume(emptyList())
                            }
                        }
                    )
                }.onFailure {
                    if (cont.isActive) cont.resume(emptyList())
                }
            }
        } else {
            withContext(Dispatchers.IO) {
                runCatching {
                    @Suppress("DEPRECATION")
                    geocoder.getFromLocation(latitude, longitude, 5).orEmpty()
                }.getOrDefault(emptyList())
            }
        }
    }

    fun adjustPrayerOffset(prayer: PrayerType, delta: Int) {
        updateSettings { current ->
            val map = current.manualOffsetsMinutes.toMutableMap()
            val newVal = ((map[prayer] ?: 0) + delta).coerceIn(-30, 30)
            map[prayer] = newVal
            current.copy(manualOffsetsMinutes = map)
        }
    }

    fun saveAlarm(alarm: PrayerAlarm) {
        val list = _uiState.value.alarms.toMutableList()
        val idx = list.indexOfFirst { it.id == alarm.id }
        if (idx >= 0) list[idx] = alarm else list.add(0, alarm)
        persistAlarms(list)
        showStatus("تم حفظ المنبه: ${alarm.label}")
    }

    fun toggleAlarm(alarmId: String, enabled: Boolean) {
        val list = _uiState.value.alarms.map {
            if (it.id == alarmId) it.copy(enabled = enabled) else it
        }
        persistAlarms(list)
    }

    fun deleteAlarm(alarmId: String) {
        val list = _uiState.value.alarms.filterNot { it.id == alarmId }
        persistAlarms(list)
        showStatus("تم حذف المنبه")
    }

    private fun persistAlarms(list: List<PrayerAlarm>) {
        repo.saveAlarms(list)
        _uiState.value = _uiState.value.copy(alarms = list)
        AlarmScheduler.rescheduleAll(getApplication())
    }

    fun nextTriggerFor(alarm: PrayerAlarm): Long? {
        return AlarmScheduler.computeNextTriggerMillis(
            alarm = alarm,
            settings = _uiState.value.settings,
            nowMillis = _uiState.value.nowMillis
        )
    }

    fun toggleTonePreview(toneType: ToneType, customUri: String? = null) {
        if (_uiState.value.playingPreviewTone == toneType) {
            stopTonePreview()
            return
        }
        _uiState.value = _uiState.value.copy(playingPreviewTone = toneType)
        previewPlayer.play(toneType, customUri, loop = false) {
            if (_uiState.value.playingPreviewTone == toneType) {
                _uiState.value = _uiState.value.copy(playingPreviewTone = null)
            }
        }
    }

    fun stopTonePreview() {
        previewPlayer.stop()
        _uiState.value = _uiState.value.copy(playingPreviewTone = null)
    }

    fun triggerTestAlarm() {
        val ctx = getApplication<Application>()
        val intent = Intent(ctx, AlarmPlaybackService::class.java).apply {
            putExtra(AlarmScheduler.EXTRA_ALARM_ID, "test_alarm")
            putExtra(AlarmScheduler.EXTRA_ALARM_LABEL, "تجربة منبه مواقيت")
            putExtra(AlarmScheduler.EXTRA_PRAYER_NAME, _uiState.value.nextPrayer.prayer.arabicName)
            putExtra(AlarmScheduler.EXTRA_TIMING_DESC, "اختبار الصوت والغفوة وشاشة التنبيه")
            putExtra(AlarmScheduler.EXTRA_TONE_TYPE, ToneType.ADHAN_MELODY.name)
            putExtra(AlarmScheduler.EXTRA_SNOOZE_MINUTES, 5)
            putExtra(AlarmScheduler.EXTRA_VIBRATE, true)
            putExtra(AlarmScheduler.EXTRA_TRIGGER_MILLIS, System.currentTimeMillis())
        }
        ContextCompat.startForegroundService(ctx, intent)
    }

    fun refreshWidgetsNow() {
        WidgetUpdater.refreshAll(getApplication())
        showStatus("تم تحديث جميع الودجت بنجاح")
    }

    fun incrementDhikr(id: String, maxCount: Int) {
        val map = _uiState.value.adhkarProgress.toMutableMap()
        val current = map[id] ?: 0
        if (current < maxCount) {
            map[id] = current + 1
            _uiState.value = _uiState.value.copy(adhkarProgress = map)
        }
    }

    fun resetAdhkarGroup(ids: List<String>) {
        val map = _uiState.value.adhkarProgress.toMutableMap()
        ids.forEach { map.remove(it) }
        _uiState.value = _uiState.value.copy(adhkarProgress = map)
    }

    fun incrementTasbeeh() {
        _uiState.value = _uiState.value.copy(tasbeehCount = _uiState.value.tasbeehCount + 1)
    }

    fun resetTasbeeh() {
        _uiState.value = _uiState.value.copy(tasbeehCount = 0)
    }

    fun selectTasbeehPhrase(index: Int) {
        _uiState.value = _uiState.value.copy(tasbeehPhraseIndex = index, tasbeehCount = 0)
    }

    fun showStatus(message: String) {
        _uiState.value = _uiState.value.copy(statusMessage = message)
    }

    fun clearStatus() {
        _uiState.value = _uiState.value.copy(statusMessage = null)
    }

    override fun onCleared() {
        previewPlayer.stop()
        super.onCleared()
    }
}
