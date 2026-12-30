package com.mawaqeet.prayer.ui.screens

import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocationSearching
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import com.mawaqeet.prayer.core.AppSettings
import com.mawaqeet.prayer.core.AppThemeMode
import com.mawaqeet.prayer.core.AsrMadhhab
import com.mawaqeet.prayer.core.CalculationMethod
import com.mawaqeet.prayer.core.CitiesData
import com.mawaqeet.prayer.core.CityOption
import com.mawaqeet.prayer.core.PrayerType
import com.mawaqeet.prayer.ui.MainUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    state: MainUiState,
    openCityPickerInitially: Boolean,
    onCityPickerOpened: () -> Unit,
    onSelectCity: (CityOption) -> Unit,
    onRequestGpsLocation: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onAdjustPrayerOffset: (PrayerType, Int) -> Unit,
    onOpenWidgets: () -> Unit = {}
) {
    val context = LocalContext.current
    val settings = state.settings
    var showCityDialog by remember { mutableStateOf(openCityPickerInitially) }

    if (openCityPickerInitially) {
        showCityDialog = true
        onCityPickerOpened()
    }

    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val hasNotifications = NotificationManagerCompat.from(context).areNotificationsEnabled()
    val hasExactAlarm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) alarmManager.canScheduleExactAlarms() else true
    val hasDndPolicy = nm.isNotificationPolicyAccessGranted

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "الإعدادات",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        }

        // Location Card
        item {
            SectionCard("الموقع والمدينة أو الحي") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = settings.cityName,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = buildString {
                                if (settings.countryName.isNotBlank()) {
                                    append(settings.countryName)
                                    append(" • ")
                                }
                                append(String.format(java.util.Locale.ENGLISH, "%.4f, %.4f", settings.latitude, settings.longitude))
                            },
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onRequestGpsLocation,
                        enabled = !state.isLocatingGps,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        if (state.isLocatingGps) {
                            androidx.compose.material3.CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("جاري التحديد...", fontSize = 12.sp)
                        } else {
                            Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("تحديد الحي بـ GPS", fontSize = 12.sp)
                        }
                    }
                    OutlinedButton(
                        onClick = { showCityDialog = true },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.LocationSearching, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("مدينة أو حي", fontSize = 12.sp)
                    }
                }
            }
        }

        // Calculation Method & Madhhab
        item {
            SectionCard("طريقة الحساب والمذهب") {
                CalculationMethod.entries.forEach { method ->
                    val selected = settings.method == method
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onUpdateSettings { it.copy(method = method) } },
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    method.arabicName,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 13.sp
                                )
                                Text(
                                    text = if (method.ishaIntervalMinutes != null) {
                                        "الفجر ${method.fajrAngle}° • العشاء +${method.ishaIntervalMinutes} د"
                                    } else {
                                        "الفجر ${method.fajrAngle}° • العشاء ${method.ishaAngle}°"
                                    },
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (selected) {
                                Icon(
                                    Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                HorizontalDivider()
                Text("حساب صلاة العصر", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AsrMadhhab.entries.forEach { m ->
                        FilterChip(
                            selected = settings.madhhab == m,
                            onClick = { onUpdateSettings { it.copy(madhhab = m) } },
                            label = { Text(m.arabicName, fontSize = 11.sp) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Manual Minute Offsets
        item {
            SectionCard("تعديل يدوي للدقائق لكل صلاة") {
                PrayerType.entries.forEach { prayer ->
                    val offset = settings.offsetFor(prayer)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(prayer.arabicName, fontWeight = FontWeight.Medium)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { onAdjustPrayerOffset(prayer, -1) },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(Icons.Rounded.Remove, contentDescription = "إنقاص دقيقة")
                            }
                            Text(
                                text = if (offset > 0) "+$offset د" else "$offset د",
                                fontWeight = FontWeight.Bold,
                                color = if (offset != 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.width(56.dp),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                            IconButton(
                                onClick = { onAdjustPrayerOffset(prayer, 1) },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "زيادة دقيقة")
                            }
                        }
                    }
                }
            }
        }

        // Auto-Silent Mode
        item {
            val silent = settings.autoSilent
            SectionCard("وضع الصامت التلقائي وقت الصلاة") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("تفعيل الصامت تلقائياً", fontWeight = FontWeight.SemiBold)
                        Text(
                            "يحول الهاتف لصامت ويعيده تلقائياً بعد الصلاة",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = silent.enabled,
                        onCheckedChange = { enabled ->
                            onUpdateSettings { it.copy(autoSilent = silent.copy(enabled = enabled)) }
                        }
                    )
                }

                if (silent.enabled) {
                    if (!hasDndPolicy) {
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("منح صلاحية عدم الإزعاج (موصى به)", fontSize = 12.sp)
                        }
                    }

                    Text("يبدأ بعد الأذان بـ ${silent.startDelayMinutes} دقيقة", fontSize = 13.sp)
                    Slider(
                        value = silent.startDelayMinutes.toFloat(),
                        onValueChange = { v ->
                            onUpdateSettings { it.copy(autoSilent = silent.copy(startDelayMinutes = v.toInt())) }
                        },
                        valueRange = 0f..10f
                    )

                    Text("مدة الوضع الصامت: ${silent.durationMinutes} دقيقة", fontSize = 13.sp)
                    Slider(
                        value = silent.durationMinutes.toFloat(),
                        onValueChange = { v ->
                            onUpdateSettings { it.copy(autoSilent = silent.copy(durationMinutes = v.toInt())) }
                        },
                        valueRange = 5f..45f
                    )

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PrayerType.obligatory.forEach { p ->
                            val selected = p in silent.prayers
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    val next = silent.prayers.toMutableSet()
                                    if (selected) next.remove(p) else next.add(p)
                                    onUpdateSettings { it.copy(autoSilent = silent.copy(prayers = next)) }
                                },
                                label = { Text(p.arabicName) }
                            )
                        }
                    }
                }
            }
        }

        // Display & Hijri Settings
        item {
            SectionCard("العرض والتاريخ الهجري") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("تعديل التاريخ الهجري (${state.hijriDate.formatted()})", fontSize = 13.sp, modifier = Modifier.weight(1f))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { onUpdateSettings { it.copy(hijriOffsetDays = (it.hijriOffsetDays - 1).coerceIn(-2, 2)) } },
                            modifier = Modifier.size(34.dp)
                        ) { Icon(Icons.Rounded.Remove, contentDescription = null) }
                        Text("${settings.hijriOffsetDays}", fontWeight = FontWeight.Bold)
                        IconButton(
                            onClick = { onUpdateSettings { it.copy(hijriOffsetDays = (it.hijriOffsetDays + 1).coerceIn(-2, 2)) } },
                            modifier = Modifier.size(34.dp)
                        ) { Icon(Icons.Rounded.Add, contentDescription = null) }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("تنسيق الساعة 24 ساعة")
                    Switch(
                        checked = settings.use24Hour,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(use24Hour = v) } }
                    )
                }

                Text("مظهر التطبيق", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.appThemeMode == mode,
                            onClick = { onUpdateSettings { it.copy(appThemeMode = mode) } },
                            label = { Text(mode.arabicName, fontSize = 11.sp) }
                        )
                    }
                }
            }
        }

        // Adhan & Flip-to-Stop Settings
        item {
            SectionCard("إيقاف الأذان الذكي") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("إيقاف الأذان عند قلب الهاتف", fontWeight = FontWeight.SemiBold)
                        Text(
                            "اقلب الهاتف على وجهه لإسكات وإغلاق الأذان فوراً — كما يُغلق تلقائياً بعد انتهاء الملف الصوتي",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = settings.flipToStopAdhan,
                        onCheckedChange = { enabled ->
                            onUpdateSettings { it.copy(flipToStopAdhan = enabled) }
                        }
                    )
                }
            }
        }

        // Widget Customization Shortcut
        item {
            SectionCard("ودجت الشاشة الرئيسية") {
                OutlinedButton(
                    onClick = onOpenWidgets,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("فتح إعدادات وتخصيص الودجت (صغير / كبير / شفاف)", fontSize = 12.sp)
                }
            }
        }

        // Permissions Health Check
        item {
            SectionCard("حالة الصلاحيات (لدقة المنبهات)") {
                PermissionRow("الإشعارات", hasNotifications) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        context.startActivity(
                            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                            }
                        )
                    }
                }
                PermissionRow("المنبهات الدقيقة", hasExactAlarm) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM))
                    }
                }
                PermissionRow("عدم الإزعاج (للصامت التلقائي)", hasDndPolicy) {
                    context.startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
                }
            }
        }
    }

    if (showCityDialog) {
        CityPickerDialog(
            onDismiss = { showCityDialog = false },
            onSelect = {
                onSelectCity(it)
                showCityDialog = false
            }
        )
    }
}

@Composable
private fun SectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = MaterialTheme.colorScheme.primary)
            content()
        }
    }
}

@Composable
private fun PermissionRow(label: String, granted: Boolean, onFix: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = if (granted) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
                contentDescription = null,
                tint = if (granted) Color(0xFF1F8A5E) else Color(0xFFD9822B),
                modifier = Modifier.size(18.dp)
            )
            Text(label, fontSize = 13.sp)
        }
        if (!granted) {
            TextButton(onClick = onFix) {
                Text("تفعيل", fontSize = 12.sp)
            }
        } else {
            Text("جاهز", fontSize = 12.sp, color = Color(0xFF1F8A5E), fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun CityPickerDialog(
    onDismiss: () -> Unit,
    onSelect: (CityOption) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(query) {
        val q = query.trim()
        if (q.isEmpty()) CitiesData.cities
        else CitiesData.cities.filter {
            it.nameAr.contains(q) || it.areaAr.contains(q) || it.countryAr.contains(q)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("اختر مدينتك أو حيك", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("ابحث عن حي أو مدينة أو محافظة...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                ) {
                    items(filtered) { city ->
                        val meta = listOfNotNull(
                            city.areaAr.takeIf { it.isNotBlank() && it != city.nameAr },
                            city.countryAr.takeIf { it.isNotBlank() }
                        ).joinToString(" • ")
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSelect(city) }
                                .padding(horizontal = 10.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(city.nameAr, fontWeight = FontWeight.SemiBold)
                            Text(meta, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("إغلاق") }
        }
    )
}
