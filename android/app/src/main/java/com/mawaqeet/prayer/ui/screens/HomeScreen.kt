package com.mawaqeet.prayer.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mawaqeet.prayer.R
import com.mawaqeet.prayer.core.PrayerType
import com.mawaqeet.prayer.core.formatClockTime
import com.mawaqeet.prayer.core.formatCountdown
import com.mawaqeet.prayer.ui.MainUiState
import com.mawaqeet.prayer.ui.theme.MawaqeetColors
import java.util.Calendar

private data class DailyVerse(val ayah: String, val surah: String)

private val DAILY_VERSES = listOf(
    DailyVerse("﴿إِنَّ الصَّلَاةَ كَانَتْ عَلَى الْمُؤْمِنِينَ كِتَابًا مَّوْقُوتًا﴾", "سورة النساء • 103"),
    DailyVerse("﴿أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ﴾", "سورة الرعد • 28"),
    DailyVerse("﴿وَأَقِمِ الصَّلَاةَ لِذِكْرِي﴾", "سورة طه • 14"),
    DailyVerse("﴿حَافِظُوا عَلَى الصَّلَوَاتِ وَالصَّلَاةِ الْوُسْطَىٰ﴾", "سورة البقرة • 238"),
    DailyVerse("﴿وَاسْتَعِينُوا بِالصَّبْرِ وَالصَّلَاةِ﴾", "سورة البقرة • 45"),
    DailyVerse("﴿إِنَّ الصَّلَاةَ تَنْهَىٰ عَنِ الْفَحْشَاءِ وَالْمُنكَرِ﴾", "سورة العنكبوت • 45")
)

@Composable
fun HomeScreen(
    state: MainUiState,
    onPrayerClick: (PrayerType) -> Unit,
    onCityClick: () -> Unit,
    onOpenQibla: () -> Unit,
    onOpenAdhkar: () -> Unit,
    onOpenWidgets: () -> Unit
) {
    val next = state.nextPrayer
    val remainingMs = (next.timeMillis - state.nowMillis).coerceAtLeast(0L)
    val spanMs = (next.timeMillis - next.previousTimeMillis).coerceAtLeast(1L)
    val progress = ((state.nowMillis - next.previousTimeMillis).toFloat() / spanMs.toFloat()).coerceIn(0f, 1f)

    // Choose dawn/day mosque artwork vs night mosque artwork dynamically
    val isDaytime = state.nowMillis in state.todayTimes.timeOf(PrayerType.SUNRISE)..state.todayTimes.timeOf(PrayerType.MAGHRIB)
    val heroImageRes = if (isDaytime) R.drawable.hero_mosque_dawn else R.drawable.hero_mosque_night

    val dayOfYear = remember(state.todayTimes.day, state.todayTimes.month) {
        Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
    }
    val dailyVerse = DAILY_VERSES[dayOfYear % DAILY_VERSES.size]
    val activeAlarmsCount = state.alarms.count { it.enabled }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = state.hijriDate.formatted(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = state.gregorianLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { onCityClick() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = state.settings.cityName,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // Illustrated Hero Next Prayer Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(216.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .border(1.dp, MawaqeetColors.Gold.copy(alpha = 0.28f), RoundedCornerShape(28.dp))
            ) {
                Image(
                    painter = painterResource(id = heroImageRes),
                    contentDescription = "صورة المسجد",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )

                // Atmospheric scrim for crystal-clear Arabic text contrast
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0x66062019),
                                    Color(0x9906241C),
                                    Color(0xEE041B15)
                                )
                            )
                        )
                )

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = Color(0x55000000),
                            shape = RoundedCornerShape(50),
                            border = androidx.compose.foundation.BorderStroke(0.8.dp, Color(0x44FFFFFF))
                        ) {
                            Text(
                                text = if (next.isTomorrow) "الصلاة القادمة (غداً)" else "الصلاة القادمة",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Surface(
                            color = Color(0x44F0C96D),
                            shape = RoundedCornerShape(50),
                            border = androidx.compose.foundation.BorderStroke(0.8.dp, MawaqeetColors.GoldBright.copy(alpha = 0.6f))
                        ) {
                            Text(
                                text = state.settings.method.shortName,
                                color = MawaqeetColors.GoldBright,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column {
                            Text(
                                text = next.prayer.arabicName,
                                color = Color.White,
                                fontSize = 34.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = formatClockTime(next.timeMillis, state.settings.use24Hour),
                                color = MawaqeetColors.GoldBright,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "متبقي على الأذان",
                                color = Color(0xFFE0EFE9),
                                fontSize = 12.sp
                            )
                            Text(
                                text = formatCountdown(remainingMs),
                                color = Color.White,
                                fontSize = 27.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(50)),
                            color = MawaqeetColors.GoldBright,
                            trackColor = Color(0x44FFFFFF),
                            strokeCap = StrokeCap.Round
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Alarm,
                                    contentDescription = null,
                                    tint = MawaqeetColors.GoldBright,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "$activeAlarmsCount منبه مفعّل",
                                    color = Color(0xFFE2F1EB),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }

                            if (state.settings.autoSilent.enabled) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.VolumeOff,
                                        contentDescription = null,
                                        tint = MawaqeetColors.GoldBright,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "الصامت التلقائي مفعّل",
                                        color = Color(0xFFE2F1EB),
                                        fontSize = 12.sp
                                    )
                                }
                            } else {
                                Text(
                                    text = if (isDaytime) "نهار مبارك" else "ليلة طيبة",
                                    color = Color(0xFFD5E9E1),
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        // Visual Image Quick Cards (Qibla + Adhkar)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                VisualFeatureCard(
                    modifier = Modifier.weight(1f),
                    imageRes = R.drawable.banner_qibla,
                    icon = Icons.Rounded.Explore,
                    title = "بوصلة القبلة",
                    subtitle = "اتجاه الكعبة الدقيق",
                    onClick = onOpenQibla
                )
                VisualFeatureCard(
                    modifier = Modifier.weight(1f),
                    imageRes = R.drawable.banner_adhkar,
                    icon = Icons.Rounded.MenuBook,
                    title = "أذكار اليوم",
                    subtitle = "الصباح والمساء والسبحة",
                    onClick = onOpenAdhkar
                )
            }
        }

        // Widget Shortcut Banner
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { onOpenWidgets() },
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(38.dp)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f), CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Widgets,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "تخصيص ودجت الشاشة الرئيسية",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "صغير أو كبير • شفاف • داكن • فاتح • زمردي",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                            )
                        }
                    }
                    Text(
                        text = "فتح",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Daily Inspiration Verse Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "آية اليوم",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MawaqeetColors.Gold
                    )
                    Text(
                        text = dailyVerse.ayah,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        lineHeight = 26.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = dailyVerse.surah,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Section title
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "مواقيت اليوم",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "اضغط على أي صلاة لإضافة منبه",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Prayer Rows
        items(PrayerType.entries) { prayer ->
            val timeMillis = state.todayTimes.timeOf(prayer)
            val isNext = !next.isTomorrow && next.prayer == prayer
            val prayerAlarms = state.alarms.filter { it.prayer == prayer && it.enabled }
            val hasCustomOffset = state.settings.offsetFor(prayer) != 0

            PrayerRowCard(
                prayer = prayer,
                timeFormatted = formatClockTime(timeMillis, state.settings.use24Hour),
                isNext = isNext,
                isPassed = timeMillis < state.nowMillis && !isNext,
                activeAlarmCount = prayerAlarms.size,
                manualOffsetMin = if (hasCustomOffset) state.settings.offsetFor(prayer) else 0,
                onClick = { onPrayerClick(prayer) }
            )
        }
    }
}

@Composable
private fun VisualFeatureCard(
    modifier: Modifier = Modifier,
    imageRes: Int,
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(118.dp)
            .clip(RoundedCornerShape(22.dp))
            .border(1.dp, MawaqeetColors.Gold.copy(alpha = 0.22f), RoundedCornerShape(22.dp))
            .clickable { onClick() }
    ) {
        Image(
            painter = painterResource(id = imageRes),
            contentDescription = title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0x22000000),
                            Color(0xBB052019),
                            Color(0xEE041712)
                        )
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(32.dp)
                    .background(Color(0x44000000), CircleShape)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MawaqeetColors.GoldBright,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column {
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = subtitle,
                    color = Color(0xFFD0E5DD),
                    fontSize = 11.sp,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun PrayerRowCard(
    prayer: PrayerType,
    timeFormatted: String,
    isNext: Boolean,
    isPassed: Boolean,
    activeAlarmCount: Int,
    manualOffsetMin: Int,
    onClick: () -> Unit
) {
    val bgColor = when {
        isNext -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surface
    }
    val borderColor = if (isNext) MaterialTheme.colorScheme.primary else Color.Transparent
    val contentAlpha = if (isPassed) 0.58f else 1f

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isNext) Modifier.border(1.5.dp, borderColor, RoundedCornerShape(18.dp))
                else Modifier
            )
            .clip(RoundedCornerShape(18.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = bgColor),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isNext) 2.5.dp else 0.6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(42.dp)
                        .background(
                            color = if (isNext) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                            else MaterialTheme.colorScheme.surfaceVariant,
                            shape = CircleShape
                        )
                ) {
                    Icon(
                        imageVector = prayerIcon(prayer),
                        contentDescription = null,
                        tint = if (isNext) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = contentAlpha),
                        modifier = Modifier.size(21.dp)
                    )
                }

                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = prayer.arabicName,
                            fontSize = 17.sp,
                            fontWeight = if (isNext) FontWeight.Bold else FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = contentAlpha)
                        )
                        if (isNext) {
                            Surface(
                                color = MaterialTheme.colorScheme.primary,
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = "القادمة",
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                        if (manualOffsetMin != 0) {
                            Text(
                                text = if (manualOffsetMin > 0) "+$manualOffsetMin د" else "$manualOffsetMin د",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }

                    Text(
                        text = when {
                            activeAlarmCount > 1 -> "$activeAlarmCount منبهات مفعلة"
                            activeAlarmCount == 1 -> "منبه مفعل"
                            else -> "اضغط لإضافة منبه"
                        },
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = contentAlpha)
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = timeFormatted,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isNext) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurface.copy(alpha = contentAlpha)
                )
                Icon(
                    imageVector = if (activeAlarmCount > 0) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
                    contentDescription = null,
                    tint = if (activeAlarmCount > 0) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

private fun prayerIcon(prayer: PrayerType): ImageVector = when (prayer) {
    PrayerType.FAJR -> Icons.Rounded.WbTwilight
    PrayerType.SUNRISE -> Icons.Rounded.WbSunny
    PrayerType.DHUHR -> Icons.Rounded.WbSunny
    PrayerType.ASR -> Icons.Rounded.WbSunny
    PrayerType.MAGHRIB -> Icons.Rounded.WbTwilight
    PrayerType.ISHA -> Icons.Rounded.Bedtime
}
