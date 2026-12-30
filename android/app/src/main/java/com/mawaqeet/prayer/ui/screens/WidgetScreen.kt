package com.mawaqeet.prayer.ui.screens

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mawaqeet.prayer.core.PrayerType
import com.mawaqeet.prayer.core.WidgetSettings
import com.mawaqeet.prayer.core.WidgetTheme
import com.mawaqeet.prayer.core.formatClockTime
import com.mawaqeet.prayer.core.formatCountdown
import com.mawaqeet.prayer.ui.MainUiState
import com.mawaqeet.prayer.widget.LargePrayerWidgetProvider
import com.mawaqeet.prayer.widget.SmallPrayerWidgetProvider

@Composable
fun WidgetScreen(
    state: MainUiState,
    onUpdateWidget: ((WidgetSettings) -> WidgetSettings) -> Unit,
    onRefreshNow: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val ws = state.settings.widgetSettings
    val accentColor = runCatching {
        Color(android.graphics.Color.parseColor(ws.accentHex))
    }.getOrDefault(Color(0xFFF0C96D))

    val bgBase = when (ws.theme) {
        WidgetTheme.EMERALD -> Color(0xFF0D4A39)
        WidgetTheme.DARK -> Color(0xFF12171A)
        WidgetTheme.LIGHT -> Color(0xFFFAF8F2)
        WidgetTheme.TRANSPARENT -> Color(0xFF071D17)
    }
    val effectiveAlpha = if (ws.theme == WidgetTheme.TRANSPARENT) ws.opacity.coerceIn(0f, 0.5f) else ws.opacity
    val primaryText = if (ws.theme == WidgetTheme.LIGHT) Color(0xFF10382C) else Color.White
    val secondaryText = if (ws.theme == WidgetTheme.LIGHT) Color(0xFF4D655C) else Color(0xFFC7DDD4)
    val previewAccent = if (ws.theme == WidgetTheme.LIGHT) Color(0xFF0D6249) else accentColor
    val dividerColor = if (ws.theme == WidgetTheme.LIGHT) Color(0x2210382C) else Color(0x33FFFFFF)
    val pillColor = if (ws.theme == WidgetTheme.LIGHT) Color(0x240E5C45) else accentColor.copy(alpha = 0.25f)

    val remainingMs = (state.nextPrayer.timeMillis - state.nowMillis).coerceAtLeast(0L)

    fun requestPin(isLarge: Boolean) {
        val provider = if (isLarge) {
            ComponentName(context, LargePrayerWidgetProvider::class.java)
        } else {
            ComponentName(context, SmallPrayerWidgetProvider::class.java)
        }
        val manager = AppWidgetManager.getInstance(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && manager.isRequestPinAppWidgetSupported) {
            manager.requestPinAppWidget(provider, null, null)
        } else {
            onShowMessage("اضغط مطولاً على الشاشة الرئيسية ثم اختر الودجت لإضافة مواقيت")
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "تخصيص الودجت",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "معاينة فورية للودجت الصغير والكبير على الشاشة الرئيسية",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Simulated wallpaper preview container
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                Color(0xFF1F3B4D),
                                Color(0xFF3E6B5C),
                                Color(0xFFB58C5A)
                            )
                        )
                    )
                    .padding(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    // Small Widget Preview
                    Text("الودجت الصغير (3×1)", color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(bgBase.copy(alpha = effectiveAlpha))
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                if (ws.showCity) {
                                    Text(state.settings.cityName, color = secondaryText, fontSize = 11.sp)
                                }
                                Text(
                                    state.nextPrayer.prayer.arabicName,
                                    color = primaryText,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                if (ws.showHijri) {
                                    Text(state.hijriDate.formatted(), color = secondaryText, fontSize = 10.sp)
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    formatClockTime(state.nextPrayer.timeMillis, ws.use24Hour),
                                    color = previewAccent,
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    "متبقي ${formatCountdown(remainingMs)}",
                                    color = primaryText,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                    // Large Widget Preview
                    Text("الودجت الكبير (4×2)", color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(bgBase.copy(alpha = effectiveAlpha))
                            .padding(14.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    if (ws.showCity) {
                                        Text(
                                            state.settings.cityName,
                                            color = previewAccent,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    if (ws.showHijri) {
                                        Text(
                                            state.hijriDate.formatted(),
                                            color = secondaryText,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        "القادمة: ${state.nextPrayer.prayer.arabicName}",
                                        color = primaryText,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        formatCountdown(remainingMs),
                                        color = previewAccent,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            HorizontalDivider(color = dividerColor)

                            val listToShow = if (ws.showSunrise) PrayerType.entries else PrayerType.obligatory
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                listToShow.forEach { prayer ->
                                    val isNext = !state.nextPrayer.isTomorrow && state.nextPrayer.prayer == prayer
                                    val shortTime = formatClockTime(state.todayTimes.timeOf(prayer), ws.use24Hour)
                                        .replace(" ص", "")
                                        .replace(" م", "")
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (isNext) pillColor else Color.Transparent)
                                            .padding(vertical = 6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = prayer.arabicName,
                                            fontSize = 10.sp,
                                            color = if (isNext) previewAccent else secondaryText,
                                            fontWeight = if (isNext) FontWeight.Bold else FontWeight.Normal
                                        )
                                        Text(
                                            text = shortTime,
                                            fontSize = 11.sp,
                                            color = primaryText,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Pin & Refresh Buttons
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { requestPin(isLarge = false) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.AddToHomeScreen, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("إضافة الصغير", fontSize = 12.sp)
                }
                Button(
                    onClick = { requestPin(isLarge = true) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.AddToHomeScreen, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("إضافة الكبير", fontSize = 12.sp)
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedButton(
                onClick = onRefreshNow,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("تحديث جميع الودجت الآن")
            }
        }

        // Theme & Transparency Settings
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("المظهر والألوان", fontWeight = FontWeight.Bold, fontSize = 15.sp)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        WidgetTheme.entries.forEach { theme ->
                            FilterChip(
                                selected = ws.theme == theme,
                                onClick = { onUpdateWidget { it.copy(theme = theme) } },
                                label = { Text(theme.arabicName, fontSize = 12.sp) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Opacity slider
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("درجة الشفافية (التعتيم)", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            Text("${(ws.opacity * 100).toInt()}%", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                        Slider(
                            value = ws.opacity,
                            onValueChange = { value -> onUpdateWidget { it.copy(opacity = value) } },
                            valueRange = 0.0f..1.0f
                        )
                    }

                    // Accent Color Swatches
                    Text("اللون المميز للوقت", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    val swatches = listOf("#F0C96D", "#6ED9B6", "#7CC7F8", "#F4A261", "#FFFFFF")
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        swatches.forEach { hex ->
                            val c = Color(android.graphics.Color.parseColor(hex))
                            val selected = ws.accentHex.equals(hex, ignoreCase = true)
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(c)
                                    .border(
                                        width = if (selected) 3.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary else Color.Gray.copy(alpha = 0.4f),
                                        shape = CircleShape
                                    )
                                    .clickable { onUpdateWidget { it.copy(accentHex = hex) } }
                            )
                        }
                    }

                    HorizontalDivider()

                    ToggleRow("عرض التاريخ الهجري", ws.showHijri) { v ->
                        onUpdateWidget { it.copy(showHijri = v) }
                    }
                    ToggleRow("عرض اسم المدينة", ws.showCity) { v ->
                        onUpdateWidget { it.copy(showCity = v) }
                    }
                    ToggleRow("عرض وقت الشروق في الكبير", ws.showSunrise) { v ->
                        onUpdateWidget { it.copy(showSunrise = v) }
                    }
                    ToggleRow("تنسيق 24 ساعة للودجت", ws.use24Hour) { v ->
                        onUpdateWidget { it.copy(use24Hour = v) }
                    }
                }
            }
        }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontSize = 14.sp)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
