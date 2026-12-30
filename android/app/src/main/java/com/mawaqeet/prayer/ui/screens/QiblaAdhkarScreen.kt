package com.mawaqeet.prayer.ui.screens

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mawaqeet.prayer.core.AdhkarData
import com.mawaqeet.prayer.core.DhikrItem
import com.mawaqeet.prayer.core.QiblaCalculator
import com.mawaqeet.prayer.ui.MainUiState
import com.mawaqeet.prayer.ui.theme.MawaqeetColors
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun QiblaAdhkarScreen(
    state: MainUiState,
    initialSubTab: Int,
    onIncrementDhikr: (String, Int) -> Unit,
    onResetGroup: (List<String>) -> Unit,
    onIncrementTasbeeh: () -> Unit,
    onResetTasbeeh: () -> Unit,
    onSelectTasbeehPhrase: (Int) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(initialSubTab) }

    LaunchedEffect(initialSubTab) {
        selectedTab = initialSubTab
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp)) {
            Text(
                text = "القبلة والأذكار",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(10.dp))

            val tabs = listOf("القبلة", "الصباح", "المساء", "تسبيح")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                tabs.forEachIndexed { idx, title ->
                    val selected = selectedTab == idx
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { selectedTab = idx },
                        color = if (selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(vertical = 9.dp)
                        ) {
                            Text(
                                text = title,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        when (selectedTab) {
            0 -> QiblaCompassView(
                latitude = state.settings.latitude,
                longitude = state.settings.longitude,
                cityName = state.settings.cityName
            )
            1 -> AdhkarListView(
                items = AdhkarData.morningAdhkar,
                progressMap = state.adhkarProgress,
                onTapItem = onIncrementDhikr,
                onResetAll = { onResetGroup(AdhkarData.morningAdhkar.map { it.id }) }
            )
            2 -> AdhkarListView(
                items = AdhkarData.eveningAdhkar,
                progressMap = state.adhkarProgress,
                onTapItem = onIncrementDhikr,
                onResetAll = { onResetGroup(AdhkarData.eveningAdhkar.map { it.id }) }
            )
            else -> TasbeehView(
                count = state.tasbeehCount,
                phraseIndex = state.tasbeehPhraseIndex,
                onTap = onIncrementTasbeeh,
                onReset = onResetTasbeeh,
                onSelectPhrase = onSelectTasbeehPhrase
            )
        }
    }
}

@Composable
private fun QiblaCompassView(
    latitude: Double,
    longitude: Double,
    cityName: String
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    val qiblaBearing = remember(latitude, longitude) {
        QiblaCalculator.bearingDegrees(latitude, longitude)
    }
    val distanceKm = remember(latitude, longitude) {
        QiblaCalculator.distanceKm(latitude, longitude)
    }

    var headingDeg by remember { mutableFloatStateOf(0f) }
    var hasSensor by remember { mutableStateOf(true) }

    DisposableEffect(context) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val rotationSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val accelSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magSensor = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

        val accelVals = FloatArray(3)
        val magVals = FloatArray(3)
        val rotMatrix = FloatArray(9)
        val orientation = FloatArray(3)
        var hasAccel = false
        var hasMag = false

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                when (event.sensor.type) {
                    Sensor.TYPE_ROTATION_VECTOR -> {
                        SensorManager.getRotationMatrixFromVector(rotMatrix, event.values)
                        SensorManager.getOrientation(rotMatrix, orientation)
                        val az = (Math.toDegrees(orientation[0].toDouble()) + 360.0) % 360.0
                        headingDeg = az.toFloat()
                    }
                    Sensor.TYPE_ACCELEROMETER -> {
                        System.arraycopy(event.values, 0, accelVals, 0, 3)
                        hasAccel = true
                    }
                    Sensor.TYPE_MAGNETIC_FIELD -> {
                        System.arraycopy(event.values, 0, magVals, 0, 3)
                        hasMag = true
                    }
                }
                if (event.sensor.type != Sensor.TYPE_ROTATION_VECTOR && hasAccel && hasMag) {
                    if (SensorManager.getRotationMatrix(rotMatrix, null, accelVals, magVals)) {
                        SensorManager.getOrientation(rotMatrix, orientation)
                        val az = (Math.toDegrees(orientation[0].toDouble()) + 360.0) % 360.0
                        headingDeg = az.toFloat()
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }

        if (rotationSensor != null) {
            sensorManager.registerListener(listener, rotationSensor, SensorManager.SENSOR_DELAY_UI)
        } else if (accelSensor != null && magSensor != null) {
            sensorManager.registerListener(listener, accelSensor, SensorManager.SENSOR_DELAY_UI)
            sensorManager.registerListener(listener, magSensor, SensorManager.SENSOR_DELAY_UI)
        } else {
            hasSensor = false
        }

        onDispose {
            sensorManager.unregisterListener(listener)
        }
    }

    val diffToQibla = QiblaCalculator.shortestAngleDelta(headingDeg.toDouble(), qiblaBearing)
    val isAligned = hasSensor && abs(diffToQibla) <= 6.0

    LaunchedEffect(isAligned) {
        if (isAligned) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    val animatedNeedle by animateFloatAsState(
        targetValue = diffToQibla.toFloat(),
        animationSpec = tween(durationMillis = 180),
        label = "qibla_needle"
    )
    val animatedDial by animateFloatAsState(
        targetValue = -headingDeg,
        animationSpec = tween(durationMillis = 180),
        label = "qibla_dial"
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Surface(
                color = if (isAligned) Color(0xFF1D6E4E) else MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(50)
            ) {
                Text(
                    text = if (isAligned) "أنت الآن متجه نحو القبلة"
                    else if (hasSensor) "حرّك هاتفك حتى يشير السهم الذهبي للأعلى"
                    else "جهازك لا يدعم مستشعر البوصلة — الزاوية موضحة بالأسفل",
                    color = if (isAligned) Color.White else MaterialTheme.colorScheme.onPrimaryContainer,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }

        item {
            val primaryColor = MaterialTheme.colorScheme.primary
            val ringColor = if (isAligned) Color(0xFF28A76E) else MawaqeetColors.Gold
            val surfaceVariant = MaterialTheme.colorScheme.surfaceVariant
            val textMuted = MaterialTheme.colorScheme.onSurfaceVariant

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(276.dp)
                    .padding(8.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val radius = size.minDimension / 2f - 10f

                    // Outer circle
                    drawCircle(
                        color = surfaceVariant.copy(alpha = 0.6f),
                        radius = radius,
                        center = center
                    )
                    drawCircle(
                        color = ringColor,
                        radius = radius,
                        center = center,
                        style = Stroke(width = if (isAligned) 8f else 4f)
                    )

                    // Tick marks rotating with dial
                    rotate(degrees = animatedDial, pivot = center) {
                        for (deg in 0 until 360 step 15) {
                            val rad = (deg - 90) * PI / 180.0
                            val isMajor = deg % 90 == 0
                            val inner = if (isMajor) radius - 26f else radius - 14f
                            val outer = radius - 6f
                            drawLine(
                                color = if (deg == 0) Color(0xFFD9534F) else textMuted.copy(alpha = if (isMajor) 0.9f else 0.4f),
                                start = Offset(
                                    center.x + (inner * cos(rad)).toFloat(),
                                    center.y + (inner * sin(rad)).toFloat()
                                ),
                                end = Offset(
                                    center.x + (outer * cos(rad)).toFloat(),
                                    center.y + (outer * sin(rad)).toFloat()
                                ),
                                strokeWidth = if (isMajor) 5f else 2f,
                                cap = StrokeCap.Round
                            )
                        }
                    }

                    // Qibla needle pointing to Kaaba
                    rotate(degrees = animatedNeedle, pivot = center) {
                        val arrowPath = Path().apply {
                            moveTo(center.x, center.y - radius + 28f)
                            lineTo(center.x - 18f, center.y + 10f)
                            lineTo(center.x, center.y - 6f)
                            lineTo(center.x + 18f, center.y + 10f)
                            close()
                        }
                        drawPath(arrowPath, color = if (isAligned) Color(0xFF28A76E) else MawaqeetColors.GoldBright)

                        // Kaaba square indicator at tip
                        val tipY = center.y - radius + 16f
                        drawRect(
                            color = Color(0xFF1A1A1A),
                            topLeft = Offset(center.x - 10f, tipY - 10f),
                            size = androidx.compose.ui.geometry.Size(20f, 20f)
                        )
                        drawRect(
                            color = MawaqeetColors.GoldBright,
                            topLeft = Offset(center.x - 10f, tipY - 5f),
                            size = androidx.compose.ui.geometry.Size(20f, 3f)
                        )
                    }

                    // Center pivot
                    drawCircle(color = primaryColor, radius = 10f, center = center)
                }

                // North marker hint
                Text(
                    text = "▲",
                    color = if (isAligned) Color(0xFF28A76E) else MaterialTheme.colorScheme.primary,
                    fontSize = 18.sp,
                    modifier = Modifier.align(Alignment.TopCenter)
                )
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    StatColumn("الزاوية من الشمال", "${qiblaBearing.roundToInt()}°")
                    StatColumn("الاتجاه", QiblaCalculator.cardinalDirectionAr(qiblaBearing))
                    StatColumn("المسافة لمكة", "${distanceKm.roundToInt()} كم")
                }
            }
        }

        item {
            Text(
                text = "الموقع الحالي: $cityName",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun StatColumn(title: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.height(4.dp))
        Text(value, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun AdhkarListView(
    items: List<DhikrItem>,
    progressMap: Map<String, Int>,
    onTapItem: (String, Int) -> Unit,
    onResetAll: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val completedCount = items.count { (progressMap[it.id] ?: 0) >= it.repeatCount }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "تم إنجاز $completedCount من ${items.size}",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { completedCount.toFloat() / items.size.coerceAtLeast(1) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(50)),
                            strokeCap = StrokeCap.Round
                        )
                    }
                    IconButton(onClick = onResetAll) {
                        Icon(
                            Icons.Rounded.Refresh,
                            contentDescription = "إعادة تعيين",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }

        items(items, key = { it.id }) { item ->
            val current = progressMap[item.id] ?: 0
            val done = current >= item.repeatCount

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable {
                        if (!done) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onTapItem(item.id, item.repeatCount)
                        }
                    },
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (done) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    else MaterialTheme.colorScheme.surface
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = item.text,
                        fontSize = 17.sp,
                        lineHeight = 30.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = item.note,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            color = if (done) Color(0xFF1E7E57) else MaterialTheme.colorScheme.primary,
                            shape = RoundedCornerShape(50)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (done) {
                                    Icon(
                                        Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Text(
                                    text = "$current / ${item.repeatCount}",
                                    color = Color.White,
                                    fontSize = 13.sp,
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

@Composable
private fun TasbeehView(
    count: Int,
    phraseIndex: Int,
    onTap: () -> Unit,
    onReset: () -> Unit,
    onSelectPhrase: (Int) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val phrase = AdhkarData.tasbeehPhrases.getOrElse(phraseIndex) { AdhkarData.tasbeehPhrases.first() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            itemsIndexed(AdhkarData.tasbeehPhrases) { idx, text ->
                FilterChip(
                    selected = idx == phraseIndex,
                    onClick = { onSelectPhrase(idx) },
                    label = { Text(text, fontSize = 12.sp) }
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = phrase,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(26.dp))

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(210.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onTap()
                    }
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "$count",
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontSize = 58.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "اضغط للتسبيح",
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                        fontSize = 14.sp
                    )
                }
            }
        }

        Button(
            onClick = onReset,
            shape = RoundedCornerShape(14.dp)
        ) {
            Icon(Icons.Rounded.Refresh, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text("تصفير العداد")
        }
    }
}
