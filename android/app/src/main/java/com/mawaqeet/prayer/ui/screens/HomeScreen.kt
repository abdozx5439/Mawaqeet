package com.mawaqeet.prayer.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.NightsStay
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mawaqeet.prayer.R
import com.mawaqeet.prayer.core.HijriCalendar
import com.mawaqeet.prayer.core.PrayerTimeCalculator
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
    onOpenCalendar: () -> Unit,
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

    // Day preview selector right on Home (-1 yesterday, 0 today, +1 tomorrow)
    var dayOffset by remember { mutableIntStateOf(0) }
    val displayCal = remember(state.todayTimes.year, state.todayTimes.month, state.todayTimes.day, dayOffset) {
        Calendar.getInstance().apply {
            clear()
            set(Calendar.YEAR, state.todayTimes.year)
            set(Calendar.MONTH, state.todayTimes.month - 1)
            set(Calendar.DAY_OF_MONTH, state.todayTimes.day)
            set(Calendar.HOUR_OF_DAY, 12)
            add(Calendar.DAY_OF_MONTH, dayOffset)
        }
    }
    val displayedTimes = remember(displayCal, state.settings, dayOffset, state.todayTimes) {
        if (dayOffset == 0) state.todayTimes
        else PrayerTimeCalculator.calculateForCalendar(displayCal, state.settings)
    }
    val displayedHijri = remember(displayCal, state.settings.hijriOffsetDays) {
        HijriCalendar.fromGregorian(displayCal, state.settings.hijriOffsetDays)
    }

    val dayOfYear = remember(state.todayTimes.day, state.todayTimes.month) {
        Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
    }
    val dailyVerse = DAILY_VERSES[dayOfYear % DAILY_VERSES.size]
    val activeAlarmsCount = state.alarms.count { it.enabled }

    // Subtle living motion for hero card & live dot
    val ambientTransition = rememberInfiniteTransition(label = "home_ambient")
    val heroScale by ambientTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.055f,
        animationSpec = infiniteRepeatable(
            animation = tween(14000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "hero_scale"
    )
    val pulseAlpha by ambientTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "live_dot"
    )
    val nextRingScale by ambientTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(1300, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "next_ring"
    )

    val greetingLabel = remember(state.nowMillis, state.todayTimes) {
        val hour = Calendar.getInstance().apply { timeInMillis = state.nowMillis }.get(Calendar.HOUR_OF_DAY)
        when (hour) {
            in 4..11 -> "صباح الخير والبركة"
            in 12..16 -> "نهارك مبارك"
            in 17..20 -> "مساء الطمأنينة"
            else -> "ليلة طيبة هادئة"
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        // Branded Top Header with New Logo + Clickable Date
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onOpenCalendar() }
                        .padding(vertical = 2.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.app_logo),
                        contentDescription = "شعار مواقيت",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, MawaqeetColors.Gold.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                    )
                    Column {
                        Text(
                            text = state.hijriDate.formatted(),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = state.gregorianLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { onCityClick() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = state.settings.cityName,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 128.dp)
                        )
                    }
                }
            }
        }

        // Animated Illustrated Hero Next Prayer Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(222.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .border(1.2.dp, MawaqeetColors.Gold.copy(alpha = 0.36f), RoundedCornerShape(28.dp))
            ) {
                Image(
                    painter = painterResource(id = heroImageRes),
                    contentDescription = "صورة المسجد",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .scale(heroScale)
                )

                // Atmospheric scrim for vivid colors + crystal-clear Arabic text contrast
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0x55062019),
                                    Color(0x8806241C),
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
                            color = Color(0x66000000),
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(0.8.dp, Color(0x55FFFFFF))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .alpha(pulseAlpha)
                                        .background(MawaqeetColors.GoldBright, CircleShape)
                                )
                                Text(
                                    text = if (next.isTomorrow) "الصلاة القادمة (غداً)" else "الصلاة القادمة",
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        Surface(
                            color = Color(0x44F0C96D),
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(0.8.dp, MawaqeetColors.GoldBright.copy(alpha = 0.65f))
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
                                text = greetingLabel,
                                color = Color(0xFFD6ECE3),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = next.prayer.arabicName,
                                color = Color.White,
                                fontSize = 36.sp,
                                fontWeight = FontWeight.ExtraBold,
                                lineHeight = 40.sp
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
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.sp
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.5.dp)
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
                                    text = "إيقاف تلقائي عند القلب أو الانتهاء",
                                    color = Color(0xFFD5E9E1),
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        // Illustrated Quick Feature Cards (Qibla + Adhkar)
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

        // Illustrated Dual Calendar Highlight Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .border(1.dp, MawaqeetColors.Gold.copy(alpha = 0.28f), RoundedCornerShape(22.dp))
                    .clickable { onOpenCalendar() }
            ) {
                Image(
                    painter = painterResource(id = R.drawable.banner_calendar),
                    contentDescription = "التقويم الهجري والميلادي",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color(0xEE041B15),
                                    Color(0xC2062B21),
                                    Color(0x55062019)
                                )
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(46.dp)
                                .background(Color(0x44F0C96D), RoundedCornerShape(14.dp))
                                .border(0.8.dp, MawaqeetColors.GoldBright.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarMonth,
                                contentDescription = null,
                                tint = MawaqeetColors.GoldBright,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "التقويم الهجري والميلادي",
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "تعرّف على مواعيد الصلاة في جميع أيام السنة",
                                color = Color(0xFFD6ECE3),
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MawaqeetColors.GoldBright
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "فتح",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF072B21)
                            )
                            Icon(
                                imageVector = Icons.Rounded.ChevronLeft,
                                contentDescription = null,
                                tint = Color(0xFF072B21),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        // Illustrated Daily Inspiration Verse Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .border(1.dp, MawaqeetColors.Gold.copy(alpha = 0.25f), RoundedCornerShape(22.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.banner_verse),
                    contentDescription = "خلفية آية اليوم",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xB8041C16),
                                    Color(0xD805231B),
                                    Color(0xE8041913)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        color = Color(0x33F0C96D),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(0.6.dp, MawaqeetColors.GoldBright.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = "آية اليوم",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MawaqeetColors.GoldBright,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = dailyVerse.ayah,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        lineHeight = 28.sp,
                        color = Color.White
                    )
                    Text(
                        text = dailyVerse.surah,
                        fontSize = 11.sp,
                        color = Color(0xFFD5E9E0)
                    )
                }
            }
        }

        // Section Header + Quick Day Switcher (أمس / اليوم / غداً / كل الأيام)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = when (dayOffset) {
                                -1 -> "مواقيت أمس"
                                1 -> "مواقيت غداً"
                                else -> "مواقيت اليوم"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        if (dayOffset != 0) {
                            Text(
                                text = "${HijriCalendar.formatGregorianArabic(displayCal)} • ${displayedHijri.formattedShort()}",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Text(
                        text = "اضغط على أي صلاة لضبط منبه",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickDayChip(
                        modifier = Modifier.weight(1f),
                        label = "أمس",
                        selected = dayOffset == -1,
                        onClick = { dayOffset = -1 }
                    )
                    QuickDayChip(
                        modifier = Modifier.weight(1f),
                        label = "اليوم",
                        selected = dayOffset == 0,
                        onClick = { dayOffset = 0 }
                    )
                    QuickDayChip(
                        modifier = Modifier.weight(1f),
                        label = "غداً",
                        selected = dayOffset == 1,
                        onClick = { dayOffset = 1 }
                    )
                    Surface(
                        modifier = Modifier
                            .weight(1.15f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onOpenCalendar() },
                        shape = RoundedCornerShape(12.dp),
                        color = MawaqeetColors.Gold.copy(alpha = 0.16f),
                        border = BorderStroke(0.8.dp, MawaqeetColors.Gold.copy(alpha = 0.45f))
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "كل الأيام",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // Vibrant Prayer Rows
        items(PrayerType.entries) { prayer ->
            val timeMillis = displayedTimes.timeOf(prayer)
            val isNext = dayOffset == 0 && !next.isTomorrow && next.prayer == prayer
            val prayerAlarms = state.alarms.filter { it.prayer == prayer && it.enabled }
            val hasCustomOffset = state.settings.offsetFor(prayer) != 0

            PrayerRowCard(
                prayer = prayer,
                timeFormatted = formatClockTime(timeMillis, state.settings.use24Hour),
                isNext = isNext,
                isPassed = dayOffset == 0 && timeMillis < state.nowMillis && !isNext,
                nextIconScale = if (isNext) nextRingScale else 1f,
                activeAlarmCount = prayerAlarms.size,
                manualOffsetMin = if (hasCustomOffset) state.settings.offsetFor(prayer) else 0,
                onClick = { onPrayerClick(prayer) }
            )
        }

        // Illustrated Widget Shortcut Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(88.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .border(0.8.dp, MawaqeetColors.Gold.copy(alpha = 0.25f), RoundedCornerShape(20.dp))
                    .clickable { onOpenWidgets() }
            ) {
                Image(
                    painter = painterResource(id = R.drawable.banner_widget_card),
                    contentDescription = "ودجت الشاشة الرئيسية",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color(0xEE041B15),
                                    Color(0xC0062B21),
                                    Color(0x77052019)
                                )
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .fillMaxSize()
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
                                .size(40.dp)
                                .background(Color(0x33F0C96D), CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Widgets,
                                contentDescription = null,
                                tint = MawaqeetColors.GoldBright,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "تخصيص ودجت الشاشة الرئيسية",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "صغير أو كبير • شفاف • داكن • فاتح • زمردي",
                                fontSize = 11.sp,
                                color = Color(0xFFD5EBE2)
                            )
                        }
                    }
                    Text(
                        text = "فتح",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MawaqeetColors.GoldBright
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickDayChip(
    modifier: Modifier = Modifier,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
    ) {
        Box(
            modifier = Modifier.padding(vertical = 7.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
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
            .height(122.dp)
            .clip(RoundedCornerShape(22.dp))
            .border(1.dp, MawaqeetColors.Gold.copy(alpha = 0.25f), RoundedCornerShape(22.dp))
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
                            Color(0x18000000),
                            Color(0xAA052019),
                            Color(0xEC041712)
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
                    .size(34.dp)
                    .background(Color(0x55000000), CircleShape)
                    .border(0.6.dp, MawaqeetColors.GoldBright.copy(alpha = 0.45f), CircleShape)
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
    nextIconScale: Float,
    activeAlarmCount: Int,
    manualOffsetMin: Int,
    onClick: () -> Unit
) {
    val accent = prayerAccentColor(prayer)
    val bgColor = when {
        isNext -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surface
    }
    val borderColor = if (isNext) MawaqeetColors.Gold else accent.copy(alpha = 0.14f)
    val contentAlpha = if (isPassed) 0.62f else 1f

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(if (isNext) 1.5.dp else 0.7.dp, borderColor, RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = bgColor),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isNext) 3.dp else 0.8.dp)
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
                        .size(44.dp)
                        .scale(nextIconScale)
                        .background(
                            color = accent.copy(alpha = if (isNext) 0.24f else 0.14f),
                            shape = CircleShape
                        )
                        .then(
                            if (isNext) Modifier.border(1.2.dp, accent.copy(alpha = 0.5f), CircleShape)
                            else Modifier
                        )
                ) {
                    Icon(
                        imageVector = prayerIcon(prayer),
                        contentDescription = null,
                        tint = accent.copy(alpha = contentAlpha),
                        modifier = Modifier.size(22.dp)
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
                            fontWeight = if (isNext) FontWeight.ExtraBold else FontWeight.SemiBold,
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
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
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
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isNext) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurface.copy(alpha = contentAlpha)
                )
                Icon(
                    imageVector = if (activeAlarmCount > 0) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
                    contentDescription = null,
                    tint = if (activeAlarmCount > 0) accent.copy(alpha = contentAlpha)
                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

private fun prayerIcon(prayer: PrayerType): ImageVector = when (prayer) {
    PrayerType.FAJR -> Icons.Rounded.NightsStay
    PrayerType.SUNRISE -> Icons.Rounded.WbTwilight
    PrayerType.DHUHR -> Icons.Rounded.WbSunny
    PrayerType.ASR -> Icons.Rounded.WbSunny
    PrayerType.MAGHRIB -> Icons.Rounded.WbTwilight
    PrayerType.ISHA -> Icons.Rounded.Bedtime
}
