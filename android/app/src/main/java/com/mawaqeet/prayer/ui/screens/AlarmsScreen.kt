package com.mawaqeet.prayer.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mawaqeet.prayer.core.AlarmTimingMode
import com.mawaqeet.prayer.core.PrayerAlarm
import com.mawaqeet.prayer.core.PrayerType
import com.mawaqeet.prayer.core.ToneType
import com.mawaqeet.prayer.core.dayOfWeekArabicShort
import com.mawaqeet.prayer.core.formatClockTime
import com.mawaqeet.prayer.core.formatMinutesArabic
import com.mawaqeet.prayer.ui.MainUiState
import java.util.Calendar
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmsScreen(
    state: MainUiState,
    preselectedPrayer: PrayerType?,
    onClearPreselectedPrayer: () -> Unit,
    pickedCustomAudio: Pair<String, String>?,
    onConsumePickedAudio: () -> Unit,
    onRequestPickAudio: () -> Unit,
    onSaveAlarm: (PrayerAlarm) -> Unit,
    onToggleAlarm: (String, Boolean) -> Unit,
    onDeleteAlarm: (String) -> Unit,
    onTogglePreviewTone: (ToneType, String?) -> Unit,
    onStopPreviewTone: () -> Unit,
    onTestAlarm: () -> Unit,
    nextTriggerProvider: (PrayerAlarm) -> Long?
) {
    var editingAlarm by remember { mutableStateOf<PrayerAlarm?>(null) }
    var showEditor by remember { mutableStateOf(false) }

    LaunchedEffect(preselectedPrayer) {
        if (preselectedPrayer != null) {
            editingAlarm = PrayerAlarm(
                id = UUID.randomUUID().toString(),
                label = "منبه ${preselectedPrayer.arabicName}",
                prayer = preselectedPrayer,
                timingMode = AlarmTimingMode.BEFORE,
                minutesOffset = 15,
                enabled = true
            )
            showEditor = true
            onClearPreselectedPrayer()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "المنبهات والأذان",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "منبهات قبل أو وقت أو بعد أي صلاة",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    OutlinedButton(
                        onClick = onTestAlarm,
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("تجربة", fontSize = 13.sp)
                    }
                }
            }

            if (state.alarms.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Alarm,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(44.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text("مفيش منبهات مضافة حالياً", fontWeight = FontWeight.Bold)
                            Text(
                                "اضغط على زر (+) عشان تضيف منبه قبل أو بعد أي صلاة",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(state.alarms, key = { it.id }) { alarm ->
                    val nextTrigger = if (alarm.enabled) nextTriggerProvider(alarm) else null
                    AlarmCard(
                        alarm = alarm,
                        nextTimeText = nextTrigger?.let { formatClockTime(it, state.settings.use24Hour) },
                        onToggle = { onToggleAlarm(alarm.id, it) },
                        onEdit = {
                            editingAlarm = alarm
                            showEditor = true
                        },
                        onDelete = { onDeleteAlarm(alarm.id) }
                    )
                }
            }
        }

        FloatingActionButton(
            onClick = {
                editingAlarm = PrayerAlarm(
                    id = UUID.randomUUID().toString(),
                    label = "منبه قبل الصلاة",
                    prayer = state.nextPrayer.prayer,
                    timingMode = AlarmTimingMode.BEFORE,
                    minutesOffset = 15,
                    enabled = true,
                    snoozeMinutes = 10,
                    toneType = ToneType.SOFT_BELL
                )
                showEditor = true
            },
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(20.dp),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "إضافة منبه")
        }
    }

    if (showEditor && editingAlarm != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = {
                onStopPreviewTone()
                showEditor = false
            },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            AlarmEditorSheet(
                initial = editingAlarm!!,
                playingPreview = state.playingPreviewTone,
                pickedCustomAudio = pickedCustomAudio,
                onConsumePickedAudio = onConsumePickedAudio,
                onRequestPickAudio = onRequestPickAudio,
                onTogglePreview = onTogglePreviewTone,
                onSave = { updated ->
                    onStopPreviewTone()
                    onSaveAlarm(updated)
                    showEditor = false
                },
                onCancel = {
                    onStopPreviewTone()
                    showEditor = false
                }
            )
        }
    }
}

@Composable
private fun AlarmCard(
    alarm: PrayerAlarm,
    nextTimeText: String?,
    onToggle: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val badgeColor = when (alarm.timingMode) {
        AlarmTimingMode.BEFORE -> Color(0xFF1F6F8B)
        AlarmTimingMode.AT -> MaterialTheme.colorScheme.primary
        AlarmTimingMode.AFTER -> Color(0xFF9C6615)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable { onEdit() },
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = if (alarm.enabled) 1.5.dp else 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = alarm.label,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Surface(
                            color = badgeColor.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = alarm.timingMode.arabicLabel,
                                color = badgeColor,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = alarm.timingDescription(),
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Switch(checked = alarm.enabled, onCheckedChange = onToggle)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (nextTimeText != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = "القادم: $nextTimeText",
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (alarm.toneType == ToneType.CUSTOM_URI && !alarm.customToneName.isNullOrBlank()) {
                                alarm.customToneName
                            } else alarm.toneType.arabicName,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row {
                    IconButton(onClick = onEdit, modifier = Modifier.size(34.dp)) {
                        Icon(
                            Icons.Rounded.Edit,
                            contentDescription = "تعديل",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                        Icon(
                            Icons.Rounded.Delete,
                            contentDescription = "حذف",
                            tint = Color(0xFFB54141),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Compact repeat days summary
            val daysOrder = listOf(
                Calendar.SATURDAY,
                Calendar.SUNDAY,
                Calendar.MONDAY,
                Calendar.TUESDAY,
                Calendar.WEDNESDAY,
                Calendar.THURSDAY,
                Calendar.FRIDAY
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                daysOrder.forEach { d ->
                    val active = d in alarm.repeatDays
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(24.dp)
                            .background(
                                color = if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                else Color.Transparent,
                                shape = CircleShape
                            )
                            .border(
                                width = 0.8.dp,
                                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                shape = CircleShape
                            )
                    ) {
                        Text(
                            text = dayOfWeekArabicShort(d),
                            fontSize = 10.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                            color = if (active) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AlarmEditorSheet(
    initial: PrayerAlarm,
    playingPreview: ToneType?,
    pickedCustomAudio: Pair<String, String>?,
    onConsumePickedAudio: () -> Unit,
    onRequestPickAudio: () -> Unit,
    onTogglePreview: (ToneType, String?) -> Unit,
    onSave: (PrayerAlarm) -> Unit,
    onCancel: () -> Unit
) {
    var label by remember { mutableStateOf(initial.label) }
    var prayer by remember { mutableStateOf(initial.prayer) }
    var timingMode by remember { mutableStateOf(initial.timingMode) }
    var minutesOffset by remember { mutableIntStateOf(initial.minutesOffset) }
    var repeatDays by remember { mutableStateOf(initial.repeatDays) }
    var snoozeMinutes by remember { mutableIntStateOf(initial.snoozeMinutes) }
    var toneType by remember { mutableStateOf(initial.toneType) }
    var customUri by remember { mutableStateOf(initial.customToneUri) }
    var customName by remember { mutableStateOf(initial.customToneName) }
    var vibrate by remember { mutableStateOf(initial.vibrate) }

    LaunchedEffect(pickedCustomAudio) {
        if (pickedCustomAudio != null) {
            customUri = pickedCustomAudio.first
            customName = pickedCustomAudio.second
            toneType = ToneType.CUSTOM_URI
            onConsumePickedAudio()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "ضبط منبه الصلاة",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )

        OutlinedTextField(
            value = label,
            onValueChange = { label = it },
            label = { Text("اسم المنبه") },
            placeholder = { Text("مثال: الاستيقاظ للفجر / أذكار بعد الظهر") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp)
        )

        // Prayer picker
        Text("اختر الصلاة", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            PrayerType.entries.forEach { p ->
                FilterChip(
                    selected = prayer == p,
                    onClick = { prayer = p },
                    label = { Text(p.arabicName) }
                )
            }
        }

        // Before / At / After picker
        Text("توقيت المنبه", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AlarmTimingMode.entries.forEach { mode ->
                val selected = timingMode == mode
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            timingMode = mode
                            if (mode == AlarmTimingMode.AT) minutesOffset = 0
                            else if (minutesOffset == 0) minutesOffset = 15
                        },
                    color = if (selected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(vertical = 10.dp)
                    ) {
                        Text(
                            text = mode.arabicLabel,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }

        if (timingMode != AlarmTimingMode.AT) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${timingMode.arabicLabel} بـ ${formatMinutesArabic(minutesOffset)}",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { minutesOffset = (minutesOffset - 1).coerceAtLeast(1) },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(Icons.Rounded.Remove, contentDescription = "إنقاص")
                            }
                            Text("$minutesOffset د", fontWeight = FontWeight.Bold)
                            IconButton(
                                onClick = { minutesOffset = (minutesOffset + 1).coerceAtMost(180) },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "زيادة")
                            }
                        }
                    }
                    Slider(
                        value = minutesOffset.toFloat(),
                        onValueChange = { minutesOffset = it.toInt().coerceIn(1, 120) },
                        valueRange = 1f..120f
                    )
                }
            }
        }

        // Repeat Days
        Text("أيام التكرار", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        val daysOrder = listOf(
            Calendar.SATURDAY,
            Calendar.SUNDAY,
            Calendar.MONDAY,
            Calendar.TUESDAY,
            Calendar.WEDNESDAY,
            Calendar.THURSDAY,
            Calendar.FRIDAY
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            daysOrder.forEach { d ->
                val active = d in repeatDays
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(
                            if (active) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceVariant
                        )
                        .clickable {
                            val next = repeatDays.toMutableSet()
                            if (active && next.size > 1) next.remove(d) else next.add(d)
                            repeatDays = next
                        }
                ) {
                    Text(
                        text = dayOfWeekArabicShort(d),
                        fontWeight = FontWeight.Bold,
                        color = if (active) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Snooze duration
        Text("مدة الغفوة", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(5, 10, 15, 20).forEach { m ->
                FilterChip(
                    selected = snoozeMinutes == m,
                    onClick = { snoozeMinutes = m },
                    label = { Text("$m د") }
                )
            }
        }

        // Tone Selector
        Text("صوت الأذان / المنبه", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            ToneType.entries.forEach { t ->
                val selected = toneType == t
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            if (t == ToneType.CUSTOM_URI) {
                                onRequestPickAudio()
                            } else {
                                toneType = t
                            }
                        },
                    color = if (selected) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (t == ToneType.CUSTOM_URI && !customName.isNullOrBlank()) {
                                    "ملف: $customName"
                                } else t.arabicName,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 13.sp
                            )
                            Text(
                                text = t.description,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (t == ToneType.CUSTOM_URI) {
                            IconButton(onClick = onRequestPickAudio) {
                                Icon(Icons.Rounded.AudioFile, contentDescription = "اختيار ملف")
                            }
                        } else {
                            IconButton(onClick = { onTogglePreview(t, customUri) }) {
                                Icon(
                                    imageVector = if (playingPreview == t) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                    contentDescription = "معاينة",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }

        // Vibrate toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("الاهتزاز مع المنبه", fontWeight = FontWeight.Medium)
            Switch(checked = vibrate, onCheckedChange = { vibrate = it })
        }

        // Save / Cancel buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onCancel,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("إلغاء")
            }
            Button(
                onClick = {
                    val safeLabel = label.trim().ifBlank { "منبه ${prayer.arabicName}" }
                    onSave(
                        initial.copy(
                            label = safeLabel,
                            prayer = prayer,
                            timingMode = timingMode,
                            minutesOffset = if (timingMode == AlarmTimingMode.AT) 0 else minutesOffset,
                            repeatDays = repeatDays,
                            snoozeMinutes = snoozeMinutes,
                            toneType = toneType,
                            customToneUri = customUri,
                            customToneName = customName,
                            vibrate = vibrate,
                            enabled = true
                        )
                    )
                },
                modifier = Modifier.weight(1.4f),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("حفظ المنبه", fontWeight = FontWeight.Bold)
            }
        }
    }
}
