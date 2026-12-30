package com.mawaqeet.prayer.ui.screens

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
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mawaqeet.prayer.R
import com.mawaqeet.prayer.core.CalendarDayInfo
import com.mawaqeet.prayer.core.HijriCalendar
import com.mawaqeet.prayer.core.PrayerTimeCalculator
import com.mawaqeet.prayer.core.PrayerType
import com.mawaqeet.prayer.core.dayOfWeekArabicFull
import com.mawaqeet.prayer.core.formatClockTime
import com.mawaqeet.prayer.ui.MainUiState
import com.mawaqeet.prayer.ui.theme.MawaqeetColors
import java.util.Calendar

private enum class CalendarMode(val label: String) {
    GREGORIAN("ميلادي"),
    HIJRI("هجري")
}

private enum class CalendarDisplayView(val label: String) {
    MONTH_GRID("التقويم"),
    MONTHLY_TABLE("جدول الشهر")
}

private val WEEKDAYS_RTL_HEADERS = listOf("سبت", "أحد", "إثن", "ثلا", "أرب", "خمي", "جمع")

private fun dayOfWeekToSaturdayIndex(dayOfWeek: Int): Int = when (dayOfWeek) {
    Calendar.SATURDAY -> 0
    Calendar.SUNDAY -> 1
    Calendar.MONDAY -> 2
    Calendar.TUESDAY -> 3
    Calendar.WEDNESDAY -> 4
    Calendar.THURSDAY -> 5
    Calendar.FRIDAY -> 6
    else -> 0
}

@Composable
fun CalendarScreen(state: MainUiState) {
    val todayCal = remember(state.todayTimes.year, state.todayTimes.month, state.todayTimes.day) {
        Calendar.getInstance().apply {
            clear()
            set(Calendar.YEAR, state.todayTimes.year)
            set(Calendar.MONTH, state.todayTimes.month - 1)
            set(Calendar.DAY_OF_MONTH, state.todayTimes.day)
            set(Calendar.HOUR_OF_DAY, 12)
        }
    }
    val offsetDays = state.settings.hijriOffsetDays

    var calendarMode by remember { mutableStateOf(CalendarMode.GREGORIAN) }
    var displayView by remember { mutableStateOf(CalendarDisplayView.MONTH_GRID) }

    var gregYear by remember { mutableIntStateOf(state.todayTimes.year) }
    var gregMonth by remember { mutableIntStateOf(state.todayTimes.month) } // 1..12

    val initialHijri = remember(todayCal, offsetDays) { HijriCalendar.fromGregorian(todayCal, offsetDays) }
    var hijriYear by remember { mutableIntStateOf(initialHijri.year) }
    var hijriMonth by remember { mutableIntStateOf(initialHijri.month) } // 1..12

    var selectedGregYear by remember { mutableIntStateOf(state.todayTimes.year) }
    var selectedGregMonth by remember { mutableIntStateOf(state.todayTimes.month) }
    var selectedGregDay by remember { mutableIntStateOf(state.todayTimes.day) }

    val monthDays = remember(calendarMode, gregYear, gregMonth, hijriYear, hijriMonth, offsetDays) {
        if (calendarMode == CalendarMode.GREGORIAN) {
            HijriCalendar.getGregorianMonthDays(gregYear, gregMonth, offsetDays)
        } else {
            HijriCalendar.getHijriMonthDays(hijriYear, hijriMonth, offsetDays)
        }
    }

    val selectedCal = remember(selectedGregYear, selectedGregMonth, selectedGregDay) {
        Calendar.getInstance().apply {
            clear()
            set(Calendar.YEAR, selectedGregYear)
            set(Calendar.MONTH, selectedGregMonth - 1)
            set(Calendar.DAY_OF_MONTH, selectedGregDay)
            set(Calendar.HOUR_OF_DAY, 12)
        }
    }
    val selectedHijri = remember(selectedCal, offsetDays) {
        HijriCalendar.fromGregorian(selectedCal, offsetDays)
    }
    val selectedOccasion = remember(selectedHijri) {
        HijriCalendar.occasionFor(selectedHijri)
    }
    val selectedTimes = remember(selectedGregYear, selectedGregMonth, selectedGregDay, state.settings) {
        PrayerTimeCalculator.calculateForCalendar(selectedCal, state.settings)
    }

    val jumpToToday: () -> Unit = {
        gregYear = state.todayTimes.year
        gregMonth = state.todayTimes.month
        val h = HijriCalendar.fromGregorian(todayCal, offsetDays)
        hijriYear = h.year
        hijriMonth = h.month
        selectedGregYear = state.todayTimes.year
        selectedGregMonth = state.todayTimes.month
        selectedGregDay = state.todayTimes.day
    }

    val selectDayInfo: (CalendarDayInfo) -> Unit = { info ->
        selectedGregYear = info.gregorianYear
        selectedGregMonth = info.gregorianMonth
        selectedGregDay = info.gregorianDay
    }

    val shiftSelectedDay: (Int) -> Unit = { delta ->
        val nextCal = (selectedCal.clone() as Calendar).apply {
            add(Calendar.DAY_OF_MONTH, delta)
        }
        val ny = nextCal.get(Calendar.YEAR)
        val nm = nextCal.get(Calendar.MONTH) + 1
        val nd = nextCal.get(Calendar.DAY_OF_MONTH)
        selectedGregYear = ny
        selectedGregMonth = nm
        selectedGregDay = nd
        if (calendarMode == CalendarMode.GREGORIAN) {
            gregYear = ny
            gregMonth = nm
        } else {
            val h = HijriCalendar.fromGregorian(nextCal, offsetDays)
            hijriYear = h.year
            hijriMonth = h.month
        }
    }

    val shiftMonth: (Int) -> Unit = { delta ->
        if (calendarMode == CalendarMode.GREGORIAN) {
            var m = gregMonth + delta
            var y = gregYear
            while (m > 12) {
                m -= 12
                y += 1
            }
            while (m < 1) {
                m += 12
                y -= 1
            }
            gregMonth = m
            gregYear = y
        } else {
            var m = hijriMonth + delta
            var y = hijriYear
            while (m > 12) {
                m -= 12
                y += 1
            }
            while (m < 1) {
                m += 12
                y -= 1
            }
            hijriMonth = m
            hijriYear = y
        }
    }

    val primaryMonthTitle = if (calendarMode == CalendarMode.GREGORIAN) {
        "${HijriCalendar.gregorianMonthNameAr(gregMonth)} $gregYear"
    } else {
        "${HijriCalendar.hijriMonthNameAr(hijriMonth)} $hijriYear هـ"
    }

    val secondaryMonthRange = remember(monthDays, calendarMode) {
        if (monthDays.isEmpty()) return@remember ""
        val first = monthDays.first()
        val last = monthDays.last()
        if (calendarMode == CalendarMode.GREGORIAN) {
            if (first.hijri.month == last.hijri.month && first.hijri.year == last.hijri.year) {
                "${first.hijri.monthNameAr} ${first.hijri.year} هـ"
            } else if (first.hijri.year == last.hijri.year) {
                "${first.hijri.monthNameAr} – ${last.hijri.monthNameAr} ${last.hijri.year} هـ"
            } else {
                "${first.hijri.monthNameAr} ${first.hijri.year} – ${last.hijri.monthNameAr} ${last.hijri.year} هـ"
            }
        } else {
            val m1 = HijriCalendar.gregorianMonthNameAr(first.gregorianMonth)
            val m2 = HijriCalendar.gregorianMonthNameAr(last.gregorianMonth)
            if (first.gregorianMonth == last.gregorianMonth && first.gregorianYear == last.gregorianYear) {
                "$m1 ${first.gregorianYear}"
            } else if (first.gregorianYear == last.gregorianYear) {
                "$m1 – $m2 ${last.gregorianYear}"
            } else {
                "$m1 ${first.gregorianYear} – $m2 ${last.gregorianYear}"
            }
        }
    }

    val isTodaySelected = selectedGregYear == state.todayTimes.year &&
        selectedGregMonth == state.todayTimes.month &&
        selectedGregDay == state.todayTimes.day

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Illustrated Header Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(116.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .border(1.dp, MawaqeetColors.Gold.copy(alpha = 0.28f), RoundedCornerShape(24.dp))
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
                                    Color(0xB8072D23),
                                    Color(0x66062019)
                                )
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarMonth,
                                contentDescription = null,
                                tint = MawaqeetColors.GoldBright,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "التقويم الهجري والميلادي",
                                color = Color.White,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Text(
                            text = "مواقيت الصلاة لجميع الأيام أوفلاين",
                            color = Color(0xFFD7ECE4),
                            fontSize = 12.sp
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocationOn,
                                contentDescription = null,
                                tint = MawaqeetColors.GoldBright,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "${state.settings.cityName} • ${state.settings.method.shortName}",
                                color = MawaqeetColors.GoldBright,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (isTodaySelected) Color(0x44FFFFFF) else MawaqeetColors.GoldBright,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { jumpToToday() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Today,
                                contentDescription = null,
                                tint = if (isTodaySelected) Color.White else Color(0xFF072B21),
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "اليوم",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isTodaySelected) Color.White else Color(0xFF072B21)
                            )
                        }
                    }
                }
            }
        }

        // Calendar System & View Toggles
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SegmentedTogglePill(
                    modifier = Modifier.weight(1f),
                    options = CalendarMode.entries.map { it.label },
                    selectedIndex = calendarMode.ordinal,
                    onSelect = { idx ->
                        val nextMode = CalendarMode.entries[idx]
                        if (nextMode != calendarMode) {
                            calendarMode = nextMode
                            if (nextMode == CalendarMode.HIJRI) {
                                hijriYear = selectedHijri.year
                                hijriMonth = selectedHijri.month
                            } else {
                                gregYear = selectedGregYear
                                gregMonth = selectedGregMonth
                            }
                        }
                    }
                )
                SegmentedTogglePill(
                    modifier = Modifier.weight(1f),
                    options = CalendarDisplayView.entries.map { it.label },
                    selectedIndex = displayView.ordinal,
                    onSelect = { idx -> displayView = CalendarDisplayView.entries[idx] }
                )
            }
        }

        // Month Header & Navigator
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // In RTL, Right chevron steps to previous month visually
                        IconButton(
                            onClick = { shiftMonth(-1) },
                            modifier = Modifier
                                .size(38.dp)
                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f), CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = "الشهر السابق",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = primaryMonthTitle,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = secondaryMonthRange,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = MawaqeetColors.Gold
                            )
                        }

                        IconButton(
                            onClick = { shiftMonth(1) },
                            modifier = Modifier
                                .size(38.dp)
                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f), CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ChevronLeft,
                                contentDescription = "الشهر التالي",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    if (displayView == CalendarDisplayView.MONTH_GRID && monthDays.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        // Weekday Headers
                        Row(modifier = Modifier.fillMaxWidth()) {
                            WEEKDAYS_RTL_HEADERS.forEachIndexed { idx, label ->
                                val isFriday = idx == 6
                                Text(
                                    text = label,
                                    modifier = Modifier.weight(1f),
                                    textAlign = TextAlign.Center,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isFriday) MawaqeetColors.Gold else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))

                        val leadingBlanks = dayOfWeekToSaturdayIndex(monthDays.first().dayOfWeek)
                        val cells: List<CalendarDayInfo?> = List(leadingBlanks) { null } + monthDays
                        val rows = cells.chunked(7)

                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            rows.forEach { week ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    for (i in 0 until 7) {
                                        val info = week.getOrNull(i)
                                        if (info == null) {
                                            Spacer(modifier = Modifier.weight(1f).aspectRatio(0.92f))
                                        } else {
                                            val isToday = info.gregorianYear == state.todayTimes.year &&
                                                info.gregorianMonth == state.todayTimes.month &&
                                                info.gregorianDay == state.todayTimes.day
                                            val isSelected = info.gregorianYear == selectedGregYear &&
                                                info.gregorianMonth == selectedGregMonth &&
                                                info.gregorianDay == selectedGregDay
                                            val isFriday = info.dayOfWeek == Calendar.FRIDAY

                                            DualCalendarDayCell(
                                                modifier = Modifier.weight(1f),
                                                info = info,
                                                calendarMode = calendarMode,
                                                isToday = isToday,
                                                isSelected = isSelected,
                                                isFriday = isFriday,
                                                onClick = { selectDayInfo(info) }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Legend
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LegendDot(color = MaterialTheme.colorScheme.primary, text = "اليوم المحدد")
                            Spacer(modifier = Modifier.width(12.dp))
                            LegendDot(color = MawaqeetColors.Gold, text = "مناسبة إسلامية")
                        }
                    }
                }
            }
        }

        // Selected Day Prayer Times Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MawaqeetColors.Gold.copy(alpha = 0.28f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { shiftSelectedDay(-1) },
                            modifier = Modifier
                                .size(34.dp)
                                .background(MaterialTheme.colorScheme.surfaceVariant, CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = "اليوم السابق",
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = HijriCalendar.formatGregorianArabic(selectedCal),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = selectedHijri.formatted(),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        IconButton(
                            onClick = { shiftSelectedDay(1) },
                            modifier = Modifier
                                .size(34.dp)
                                .background(MaterialTheme.colorScheme.surfaceVariant, CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ChevronLeft,
                                contentDescription = "اليوم التالي",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    if (selectedOccasion != null) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = MawaqeetColors.Gold.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, MawaqeetColors.Gold.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = null,
                                    tint = MawaqeetColors.Gold,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = selectedOccasion,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    // 2x3 vibrant prayer times grid
                    val pairs = PrayerType.entries.chunked(2)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        pairs.forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                pair.forEach { prayer ->
                                    CalendarPrayerTile(
                                        modifier = Modifier.weight(1f),
                                        prayer = prayer,
                                        timeFormatted = formatClockTime(
                                            selectedTimes.timeOf(prayer),
                                            state.settings.use24Hour
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Full Monthly Schedule Table when selected
        if (displayView == CalendarDisplayView.MONTHLY_TABLE) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                    colors = CardDefaults.cardColors(containerColor = MawaqeetColors.Emerald)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "اليوم",
                            modifier = Modifier.weight(1.3f),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = MawaqeetColors.GoldBright
                        )
                        listOf("الفجر", "الشروق", "الظهر", "العصر", "المغرب", "العشاء").forEach { title ->
                            Text(
                                text = title,
                                modifier = Modifier.weight(1f),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            items(monthDays) { info ->
                val isToday = info.gregorianYear == state.todayTimes.year &&
                    info.gregorianMonth == state.todayTimes.month &&
                    info.gregorianDay == state.todayTimes.day
                val isSelected = info.gregorianYear == selectedGregYear &&
                    info.gregorianMonth == selectedGregMonth &&
                    info.gregorianDay == selectedGregDay
                val isFriday = info.dayOfWeek == Calendar.FRIDAY

                val rowTimes = remember(info.gregorianYear, info.gregorianMonth, info.gregorianDay, state.settings) {
                    PrayerTimeCalculator.calculateForCalendar(info.toCalendar(), state.settings)
                }

                val rowBg = when {
                    isSelected -> MaterialTheme.colorScheme.primaryContainer
                    isToday -> MawaqeetColors.Gold.copy(alpha = 0.14f)
                    isFriday -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.32f)
                    else -> MaterialTheme.colorScheme.surface
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(rowBg)
                        .clickable { selectDayInfo(info) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1.3f)) {
                            Text(
                                text = "${info.gregorianDay}/${info.gregorianMonth} • ${info.hijri.day}/${info.hijri.month}",
                                fontSize = 10.sp,
                                fontWeight = if (isSelected || isToday) FontWeight.ExtraBold else FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Clip
                            )
                            Text(
                                text = dayOfWeekArabicFull(info.dayOfWeek).removePrefix("ال"),
                                fontSize = 9.sp,
                                color = if (isFriday) MawaqeetColors.Gold else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        PrayerType.entries.forEach { prayer ->
                            val compactTime = formatClockTime(rowTimes.timeOf(prayer), use24Hour = true)
                            Text(
                                text = compactTime,
                                modifier = Modifier.weight(1f),
                                fontSize = 10.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (prayer == PrayerType.SUNRISE) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                }
            }
        }
    }
}

@Composable
private fun DualCalendarDayCell(
    modifier: Modifier = Modifier,
    info: CalendarDayInfo,
    calendarMode: CalendarMode,
    isToday: Boolean,
    isSelected: Boolean,
    isFriday: Boolean,
    onClick: () -> Unit
) {
    val primaryNum = if (calendarMode == CalendarMode.GREGORIAN) info.gregorianDay else info.hijri.day
    val secondaryNum = if (calendarMode == CalendarMode.GREGORIAN) info.hijri.day else info.gregorianDay

    val bgColor = when {
        isSelected -> MaterialTheme.colorScheme.primary
        isFriday -> MawaqeetColors.Gold.copy(alpha = 0.08f)
        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.32f)
    }
    val borderMod = if (isToday && !isSelected) {
        Modifier.border(1.8.dp, MawaqeetColors.Gold, RoundedCornerShape(12.dp))
    } else if (isSelected) {
        Modifier.border(1.dp, MawaqeetColors.GoldBright.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
    } else {
        Modifier
    }

    val primaryColor = when {
        isSelected -> MaterialTheme.colorScheme.onPrimary
        isFriday -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurface
    }
    val secondaryColor = when {
        isSelected -> MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
        else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
    }

    Box(
        modifier = modifier
            .aspectRatio(0.92f)
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .then(borderMod)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = primaryNum.toString(),
                fontSize = 14.sp,
                fontWeight = if (isSelected || isToday) FontWeight.ExtraBold else FontWeight.SemiBold,
                color = primaryColor,
                lineHeight = 16.sp
            )
            Text(
                text = secondaryNum.toString(),
                fontSize = 9.sp,
                fontWeight = FontWeight.Medium,
                color = secondaryColor,
                lineHeight = 11.sp
            )
        }
        if (info.occasion != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(4.dp)
                    .size(5.dp)
                    .background(
                        if (isSelected) MawaqeetColors.GoldBright else MawaqeetColors.Gold,
                        CircleShape
                    )
            )
        }
    }
}

@Composable
private fun CalendarPrayerTile(
    modifier: Modifier = Modifier,
    prayer: PrayerType,
    timeFormatted: String
) {
    val accent = prayerAccentColor(prayer)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = accent.copy(alpha = 0.11f),
        border = BorderStroke(0.8.dp, accent.copy(alpha = 0.28f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(28.dp)
                        .background(accent.copy(alpha = 0.18f), CircleShape)
                ) {
                    Icon(
                        imageVector = prayerCalendarIcon(prayer),
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = prayer.arabicName,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = timeFormatted,
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun SegmentedTogglePill(
    modifier: Modifier = Modifier,
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            options.forEachIndexed { idx, label ->
                val selected = idx == selectedIndex
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
                        )
                        .clickable { onSelect(idx) }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        fontSize = 12.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(modifier = Modifier.size(8.dp).background(color, CircleShape))
        Text(text = text, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

internal fun prayerAccentColor(prayer: PrayerType): Color = when (prayer) {
    PrayerType.FAJR -> Color(0xFF4F87B0)
    PrayerType.SUNRISE -> Color(0xFFD99430)
    PrayerType.DHUHR -> Color(0xFFCFA026)
    PrayerType.ASR -> Color(0xFFCC7D3B)
    PrayerType.MAGHRIB -> Color(0xFFD15B47)
    PrayerType.ISHA -> Color(0xFF1E6E5D)
}

private fun prayerCalendarIcon(prayer: PrayerType): ImageVector = when (prayer) {
    PrayerType.FAJR -> Icons.Rounded.NightsStay
    PrayerType.SUNRISE -> Icons.Rounded.WbTwilight
    PrayerType.DHUHR -> Icons.Rounded.WbSunny
    PrayerType.ASR -> Icons.Rounded.WbSunny
    PrayerType.MAGHRIB -> Icons.Rounded.WbTwilight
    PrayerType.ISHA -> Icons.Rounded.Bedtime
}
