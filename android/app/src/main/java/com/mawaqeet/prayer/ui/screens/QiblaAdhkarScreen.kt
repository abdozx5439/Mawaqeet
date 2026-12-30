package com.mawaqeet.prayer.ui.screens

import android.content.Context
import android.graphics.Paint as AndroidPaint
import android.graphics.Typeface
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RotateLeft
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.Warning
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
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
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun QiblaAdhkarScreen(
    state: MainUiState,
    selectedSubTab: Int,
    onSelectSubTab: (Int) -> Unit,
    onIncrementDhikr: (String, Int) -> Unit,
    onResetGroup: (List<String>) -> Unit,
    onIncrementTasbeeh: () -> Unit,
    onResetTasbeeh: () -> Unit,
    onSelectTasbeehPhrase: (Int) -> Unit
) {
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
                    val selected = selectedSubTab == idx
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectSubTab(idx) },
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

        when (selectedSubTab) {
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

private fun unwrapAngle(current: Float, target: Float): Float {
    var delta = (target - current) % 360f
    if (delta > 180f) delta -= 360f
    if (delta < -180f) delta += 360f
    return current + delta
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
    val distanceFormatted = remember(distanceKm) {
        NumberFormat.getIntegerInstance(Locale.US).format(distanceKm.roundToInt())
    }

    var headingDeg by remember { mutableFloatStateOf(0f) }
    var unwrappedDial by remember { mutableFloatStateOf(0f) }
    var unwrappedNeedle by remember(qiblaBearing) {
        mutableFloatStateOf(QiblaCalculator.shortestAngleDelta(0.0, qiblaBearing).toFloat())
    }
    var hasSensor by remember { mutableStateOf(true) }
    var lowAccuracy by remember { mutableStateOf(false) }

    DisposableEffect(context, qiblaBearing) {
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

        fun applyHeading(azDegrees: Double) {
            val newHeading = ((azDegrees % 360.0) + 360.0).toFloat() % 360f
            val newDiff = QiblaCalculator.shortestAngleDelta(newHeading.toDouble(), qiblaBearing).toFloat()
            unwrappedDial = unwrapAngle(unwrappedDial, -newHeading)
            unwrappedNeedle = unwrapAngle(unwrappedNeedle, newDiff)
            headingDeg = newHeading
        }

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                when (event.sensor.type) {
                    Sensor.TYPE_ROTATION_VECTOR -> {
                        SensorManager.getRotationMatrixFromVector(rotMatrix, event.values)
                        SensorManager.getOrientation(rotMatrix, orientation)
                        applyHeading(Math.toDegrees(orientation[0].toDouble()))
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
                        applyHeading(Math.toDegrees(orientation[0].toDouble()))
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
                if (sensor?.type == Sensor.TYPE_MAGNETIC_FIELD || sensor?.type == Sensor.TYPE_ROTATION_VECTOR) {
                    lowAccuracy = accuracy == SensorManager.SENSOR_STATUS_UNRELIABLE ||
                        accuracy == SensorManager.SENSOR_STATUS_ACCURACY_LOW
                }
            }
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
    val absDiff = abs(diffToQibla).roundToInt()
    val isAligned = hasSensor && abs(diffToQibla) <= 6.0

    LaunchedEffect(isAligned) {
        if (isAligned) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    val animatedNeedle by animateFloatAsState(
        targetValue = unwrappedNeedle,
        animationSpec = tween(durationMillis = 150),
        label = "qibla_needle"
    )
    val animatedDial by animateFloatAsState(
        targetValue = unwrappedDial,
        animationSpec = tween(durationMillis = 150),
        label = "qibla_dial"
    )
    val accentColor by animateColorAsState(
        targetValue = if (isAligned) Color(0xFF39E09B) else MawaqeetColors.GoldBright,
        animationSpec = tween(durationMillis = 260),
        label = "qibla_accent"
    )
    val pulseTransition = rememberInfiniteTransition(label = "qibla_pulse")
    val pulseFactor by pulseTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_factor"
    )

    val cardinalPaint = remember {
        AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            textAlign = AndroidPaint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }
    val degreePaint = remember {
        AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            textAlign = AndroidPaint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Status & Turn Guidance Pill
        item {
            val pillBg by animateColorAsState(
                targetValue = if (isAligned) Color(0xFF0E5C3F) else MaterialTheme.colorScheme.surface,
                animationSpec = tween(250),
                label = "pill_bg"
            )
            val pillBorder by animateColorAsState(
                targetValue = if (isAligned) Color(0xFF39E09B) else MawaqeetColors.Gold.copy(alpha = 0.55f),
                animationSpec = tween(250),
                label = "pill_border"
            )
            val pillTextColor = if (isAligned) Color.White else MaterialTheme.colorScheme.onSurface
            val statusText = when {
                !hasSensor -> "الجهاز لا يدعم مستشعر البوصلة"
                isAligned -> "أنت الآن متجه نحو القبلة"
                diffToQibla > 0 -> "استدر يميناً بمقدار $absDiff°"
                else -> "استدر يساراً بمقدار $absDiff°"
            }
            val statusIcon = when {
                !hasSensor -> Icons.Rounded.Warning
                isAligned -> Icons.Rounded.CheckCircle
                diffToQibla > 0 -> Icons.Rounded.RotateRight
                else -> Icons.Rounded.RotateLeft
            }
            val iconTint = if (isAligned) Color(0xFF5FF5B5) else MawaqeetColors.Gold

            Surface(
                color = pillBg,
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, pillBorder),
                shadowElevation = if (isAligned) 6.dp else 1.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = statusIcon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = statusText,
                        color = pillTextColor,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Luxury Emerald & Gold Compass Dial
        item {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(318.dp)
                    .padding(top = 6.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f + 4.dp.toPx())
                    val outerRadius = (size.minDimension / 2f) - 18.dp.toPx()
                    val bezelThickness = 9.dp.toPx()
                    val dialRadius = outerRadius - bezelThickness

                    // 1. Soft breathing glow halo behind the bezel
                    val glowRadius = (outerRadius + 16.dp.toPx()) * (if (isAligned) pulseFactor else 1f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                accentColor.copy(alpha = if (isAligned) 0.38f else 0.16f),
                                accentColor.copy(alpha = if (isAligned) 0.14f else 0.04f),
                                Color.Transparent
                            ),
                            center = center,
                            radius = glowRadius
                        ),
                        radius = glowRadius,
                        center = center
                    )

                    // 2. Metallic gold outer bezel ring
                    drawCircle(
                        brush = Brush.linearGradient(
                            colors = if (isAligned) {
                                listOf(
                                    Color(0xFF1A8F62),
                                    Color(0xFF69F0B8),
                                    Color(0xFF0E6846),
                                    Color(0xFF42E3A0)
                                )
                            } else {
                                listOf(
                                    Color(0xFF8C6621),
                                    Color(0xFFF6D98B),
                                    Color(0xFFB38632),
                                    Color(0xFFF2CB6E),
                                    Color(0xFF705019)
                                )
                            },
                            start = Offset(center.x - outerRadius, center.y - outerRadius),
                            end = Offset(center.x + outerRadius, center.y + outerRadius)
                        ),
                        radius = outerRadius,
                        center = center
                    )

                    // Inner recessed dark groove between bezel and dial
                    drawCircle(
                        color = Color(0xFF041913),
                        radius = dialRadius + 2.5.dp.toPx(),
                        center = center
                    )

                    // 3. Deep emerald radial dial face
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF136049),
                                Color(0xFF093629),
                                Color(0xFF041B15)
                            ),
                            center = Offset(center.x, center.y - dialRadius * 0.16f),
                            radius = dialRadius * 1.15f
                        ),
                        radius = dialRadius,
                        center = center
                    )

                    // Delicate inner concentric rings
                    drawCircle(
                        color = MawaqeetColors.GoldBright.copy(alpha = 0.28f),
                        radius = dialRadius - 2.dp.toPx(),
                        center = center,
                        style = Stroke(width = 1.dp.toPx())
                    )
                    drawCircle(
                        color = MawaqeetColors.GoldBright.copy(alpha = 0.16f),
                        radius = dialRadius * 0.67f,
                        center = center,
                        style = Stroke(width = 1.dp.toPx())
                    )
                    drawCircle(
                        color = MawaqeetColors.GoldBright.copy(alpha = 0.11f),
                        radius = dialRadius * 0.44f,
                        center = center,
                        style = Stroke(width = 1.dp.toPx())
                    )

                    // 4. Subtle 8-point Islamic star (Rub el Hizb) watermark
                    val starSide = dialRadius * 0.72f
                    val starColor = MawaqeetColors.GoldBright.copy(alpha = if (isAligned) 0.18f else 0.10f)
                    for (angle in listOf(0f, 45f)) {
                        rotate(degrees = angle, pivot = center) {
                            drawRect(
                                color = starColor,
                                topLeft = Offset(center.x - starSide / 2f, center.y - starSide / 2f),
                                size = Size(starSide, starSide),
                                style = Stroke(width = 1.1.dp.toPx())
                            )
                        }
                    }

                    // 5. Rotating dial: graduations, degree numbers, Arabic cardinals & Qibla marker
                    rotate(degrees = animatedDial, pivot = center) {
                        for (deg in 0 until 360 step 5) {
                            val rad = (deg - 90) * PI / 180.0
                            val isCardinal = deg % 90 == 0
                            val isMajor = deg % 30 == 0
                            val isMedium = deg % 15 == 0
                            val tickOuter = dialRadius - 5.dp.toPx()
                            val tickLen = when {
                                isCardinal -> 15.dp.toPx()
                                isMajor -> 12.dp.toPx()
                                isMedium -> 8.dp.toPx()
                                else -> 5.dp.toPx()
                            }
                            val tickInner = tickOuter - tickLen
                            val tickColor = when {
                                deg == 0 -> Color(0xFFFF6464)
                                isCardinal -> MawaqeetColors.GoldBright
                                isMajor -> MawaqeetColors.GoldBright.copy(alpha = 0.78f)
                                isMedium -> Color(0xFFDCEBE5).copy(alpha = 0.55f)
                                else -> Color(0xFFDCEBE5).copy(alpha = 0.25f)
                            }
                            drawLine(
                                color = tickColor,
                                start = Offset(
                                    center.x + (tickInner * cos(rad)).toFloat(),
                                    center.y + (tickInner * sin(rad)).toFloat()
                                ),
                                end = Offset(
                                    center.x + (tickOuter * cos(rad)).toFloat(),
                                    center.y + (tickOuter * sin(rad)).toFloat()
                                ),
                                strokeWidth = when {
                                    isCardinal -> 2.4.dp.toPx()
                                    isMajor -> 1.8.dp.toPx()
                                    else -> 1.dp.toPx()
                                },
                                cap = StrokeCap.Round
                            )
                        }

                        // Small ruby-red North triangle at 0°
                        val northY = center.y - dialRadius + 2.dp.toPx()
                        val northTri = Path().apply {
                            moveTo(center.x, northY + 1.dp.toPx())
                            lineTo(center.x - 5.dp.toPx(), northY + 9.dp.toPx())
                            lineTo(center.x + 5.dp.toPx(), northY + 9.dp.toPx())
                            close()
                        }
                        drawPath(northTri, color = Color(0xFFFF5E5E))

                        // Glowing Qibla diamond marker pinned on the dial at exact bearing
                        rotate(degrees = qiblaBearing.toFloat(), pivot = center) {
                            val markerY = center.y - dialRadius + 7.dp.toPx()
                            val diamond = Path().apply {
                                moveTo(center.x, markerY - 6.dp.toPx())
                                lineTo(center.x + 5.dp.toPx(), markerY)
                                lineTo(center.x, markerY + 6.dp.toPx())
                                lineTo(center.x - 5.dp.toPx(), markerY)
                                close()
                            }
                            drawCircle(
                                color = accentColor.copy(alpha = 0.35f),
                                radius = 9.dp.toPx(),
                                center = Offset(center.x, markerY)
                            )
                            drawPath(diamond, color = accentColor)
                        }

                        // Arabic cardinal labels (kept upright as dial rotates)
                        val labelRadius = dialRadius * 0.77f
                        val cardinals = listOf(
                            0 to ("ش" to Color(0xFFFF8686)),
                            90 to ("ق" to MawaqeetColors.GoldBright),
                            180 to ("ج" to MawaqeetColors.GoldBright),
                            270 to ("غ" to MawaqeetColors.GoldBright)
                        )
                        cardinalPaint.textSize = 15.sp.toPx()
                        degreePaint.textSize = 9.5.sp.toPx()
                        degreePaint.color = Color(0xFFE7D9B8).copy(alpha = 0.65f).toArgb()

                        drawIntoCanvas { canvas ->
                            val nc = canvas.nativeCanvas
                            val cardOffset = (cardinalPaint.descent() + cardinalPaint.ascent()) / 2f
                            for ((deg, pair) in cardinals) {
                                val (text, color) = pair
                                val rad = (deg - 90) * PI / 180.0
                                val tx = center.x + (labelRadius * cos(rad)).toFloat()
                                val ty = center.y + (labelRadius * sin(rad)).toFloat()
                                nc.save()
                                nc.rotate(-animatedDial, tx, ty)
                                cardinalPaint.color = color.toArgb()
                                nc.drawText(text, tx, ty - cardOffset, cardinalPaint)
                                nc.restore()
                            }

                            // Subtle degree markers every 30° (excluding cardinals)
                            val degOffset = (degreePaint.descent() + degreePaint.ascent()) / 2f
                            for (deg in 30 until 360 step 30) {
                                if (deg % 90 == 0) continue
                                val rad = (deg - 90) * PI / 180.0
                                val tx = center.x + (labelRadius * cos(rad)).toFloat()
                                val ty = center.y + (labelRadius * sin(rad)).toFloat()
                                nc.save()
                                nc.rotate(-animatedDial, tx, ty)
                                nc.drawText("$deg", tx, ty - degOffset, degreePaint)
                                nc.restore()
                            }
                        }
                    }

                    // 6. Faceted two-tone Qibla needle + refined Kaaba emblem
                    rotate(degrees = animatedNeedle, pivot = center) {
                        val needleTipY = center.y - dialRadius * 0.62f
                        val tailY = center.y + dialRadius * 0.38f
                        val halfWidth = 11.dp.toPx()

                        // Subtle drop shadow
                        val shadowPath = Path().apply {
                            moveTo(center.x, needleTipY + 2.dp.toPx())
                            lineTo(center.x - halfWidth, center.y + 3.dp.toPx())
                            lineTo(center.x, tailY + 2.dp.toPx())
                            lineTo(center.x + halfWidth, center.y + 3.dp.toPx())
                            close()
                        }
                        drawPath(shadowPath, color = Color(0x4D000000))

                        // Tail counterweight (emerald-slate two-tone)
                        val tailLeft = Path().apply {
                            moveTo(center.x, center.y)
                            lineTo(center.x - halfWidth * 0.7f, center.y)
                            lineTo(center.x, tailY)
                            close()
                        }
                        val tailRight = Path().apply {
                            moveTo(center.x, center.y)
                            lineTo(center.x + halfWidth * 0.7f, center.y)
                            lineTo(center.x, tailY)
                            close()
                        }
                        drawPath(tailLeft, color = Color(0xFF47695E))
                        drawPath(tailRight, color = Color(0xFF28423A))

                        // Front pointer (faceted metallic gold, or vibrant emerald when aligned)
                        val lightFacet = if (isAligned) Color(0xFF6CF7BA) else Color(0xFFFFE394)
                        val darkFacet = if (isAligned) Color(0xFF1A9E66) else Color(0xFFC49234)
                        val frontLeft = Path().apply {
                            moveTo(center.x, needleTipY)
                            lineTo(center.x - halfWidth, center.y)
                            lineTo(center.x, center.y - 4.dp.toPx())
                            close()
                        }
                        val frontRight = Path().apply {
                            moveTo(center.x, needleTipY)
                            lineTo(center.x + halfWidth, center.y)
                            lineTo(center.x, center.y - 4.dp.toPx())
                            close()
                        }
                        drawPath(frontLeft, color = lightFacet)
                        drawPath(frontRight, color = darkFacet)

                        // Fine gold stem connecting spear tip to Kaaba emblem
                        val kaabaCenterY = center.y - dialRadius * 0.78f
                        drawLine(
                            color = accentColor,
                            start = Offset(center.x, needleTipY),
                            end = Offset(center.x, kaabaCenterY + 11.dp.toPx()),
                            strokeWidth = 2.dp.toPx(),
                            cap = StrokeCap.Round
                        )

                        // Refined Kaaba emblem with glow, gold outline, Kiswah band & door
                        val kSize = 20.dp.toPx()
                        val kLeft = center.x - kSize / 2f
                        val kTop = kaabaCenterY - kSize / 2f
                        drawCircle(
                            color = accentColor.copy(alpha = if (isAligned) 0.45f else 0.22f),
                            radius = 16.dp.toPx(),
                            center = Offset(center.x, kaabaCenterY)
                        )
                        drawRoundRect(
                            color = Color(0xFF121212),
                            topLeft = Offset(kLeft, kTop),
                            size = Size(kSize, kSize),
                            cornerRadius = CornerRadius(3.5.dp.toPx(), 3.5.dp.toPx())
                        )
                        drawRoundRect(
                            color = accentColor,
                            topLeft = Offset(kLeft, kTop),
                            size = Size(kSize, kSize),
                            cornerRadius = CornerRadius(3.5.dp.toPx(), 3.5.dp.toPx()),
                            style = Stroke(width = 1.2.dp.toPx())
                        )
                        // Gold Kiswah band
                        drawRect(
                            color = MawaqeetColors.GoldBright,
                            topLeft = Offset(kLeft + 1.dp.toPx(), kTop + kSize * 0.26f),
                            size = Size(kSize - 2.dp.toPx(), kSize * 0.14f)
                        )
                        // Small gold Kaaba door
                        drawRect(
                            color = MawaqeetColors.Gold,
                            topLeft = Offset(center.x - 2.dp.toPx(), kTop + kSize * 0.54f),
                            size = Size(4.dp.toPx(), kSize * 0.28f)
                        )
                    }

                    // 7. Layered jewel center pivot
                    drawCircle(color = Color(0xFF051C16), radius = 11.dp.toPx(), center = center)
                    drawCircle(
                        color = accentColor,
                        radius = 8.5.dp.toPx(),
                        center = center,
                        style = Stroke(width = 2.dp.toPx())
                    )
                    drawCircle(color = Color(0xFF0A392C), radius = 6.5.dp.toPx(), center = center)
                    drawCircle(color = accentColor, radius = 3.2.dp.toPx(), center = center)

                    // 8. Fixed top alignment chevron above the bezel (12 o'clock)
                    val chevronBaseY = center.y - outerRadius - 3.dp.toPx()
                    val chevronPath = Path().apply {
                        moveTo(center.x, chevronBaseY + 2.dp.toPx())
                        lineTo(center.x - 9.dp.toPx(), chevronBaseY - 12.dp.toPx())
                        lineTo(center.x, chevronBaseY - 8.dp.toPx())
                        lineTo(center.x + 9.dp.toPx(), chevronBaseY - 12.dp.toPx())
                        close()
                    }
                    drawPath(chevronPath, color = accentColor)
                }
            }
        }

        // Live Heading Readout Chip
        if (hasSensor) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(50)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Explore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "اتجاه الهاتف: ${headingDeg.roundToInt()}°  •  الفرق عن القبلة: $absDiff°",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Luxury Stats Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0A3327)),
                border = BorderStroke(1.dp, MawaqeetColors.Gold.copy(alpha = 0.35f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatColumn(
                        title = "زاوية القبلة",
                        value = "${qiblaBearing.roundToInt()}°",
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(34.dp)
                            .background(MawaqeetColors.Gold.copy(alpha = 0.28f))
                    )
                    StatColumn(
                        title = "الاتجاه",
                        value = QiblaCalculator.cardinalDirectionAr(qiblaBearing),
                        modifier = Modifier.weight(1.2f)
                    )
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(34.dp)
                            .background(MawaqeetColors.Gold.copy(alpha = 0.28f))
                    )
                    StatColumn(
                        title = "المسافة لمكة",
                        value = "$distanceFormatted كم",
                        modifier = Modifier.weight(1.1f)
                    )
                }
            }
        }

        // Location & Calibration Footer
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(50),
                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = MawaqeetColors.Gold,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = cityName,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        if (lowAccuracy) {
            item {
                Text(
                    text = "دقة البوصلة منخفضة — حرّك هاتفك بشكل رقم 8 في الهواء للمعايرة",
                    fontSize = 11.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun StatColumn(
    title: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = title,
            fontSize = 11.sp,
            color = Color(0xFFBBD1C9),
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = MawaqeetColors.GoldBright,
            maxLines = 1,
            textAlign = TextAlign.Center
        )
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
