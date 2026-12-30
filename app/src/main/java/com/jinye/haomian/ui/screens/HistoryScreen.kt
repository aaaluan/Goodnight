package com.jinye.haomian.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jinye.haomian.data.db.SleepRecordEntity
import com.jinye.haomian.domain.ChineseCalendar
import com.jinye.haomian.domain.DateLabels
import com.jinye.haomian.domain.Occasion
import com.jinye.haomian.domain.OccasionKind
import com.jinye.haomian.domain.SleepDay
import com.jinye.haomian.reminders.ReminderType
import com.jinye.haomian.ui.AppViewModel
import com.jinye.haomian.ui.components.GlassCard
import com.jinye.haomian.ui.components.TimePickerDialog
import com.jinye.haomian.ui.theme.LocalGoodnightPalette
import com.kyant.backdrop.Backdrop
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth

private val EarliestBrowsableMonth: YearMonth = YearMonth.of(2000, 1)

// Matches the solar-term table (2000–2099) so every browsable month can label festivals/terms.
private val LatestBrowsableMonth: YearMonth = YearMonth.of(2099, 12)

private val DialogMaxWidth = 420.dp

@Composable
fun HistoryScreen(vm: AppViewModel, backdrop: Backdrop) {
    val palette = LocalGoodnightPalette.current
    val today by vm.today.collectAsStateWithLifecycle()
    val records by vm.records.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()

    val byDay = remember(records) {
        buildMap {
            records.forEach { record ->
                runCatching { SleepDay.parse(record.sleepDay) }.getOrNull()?.let { put(it, record) }
            }
        }
    }
    val recordMonths = remember(byDay) {
        byDay.keys.groupingBy { YearMonth.from(it) }.eachCount()
    }
    val currentMonth = remember(today) { YearMonth.from(today) }
    var selectedMonth by remember { mutableStateOf(currentMonth) }
    val month = selectedMonth.coerceIn(EarliestBrowsableMonth, LatestBrowsableMonth)
    var showMonthPicker by remember { mutableStateOf(false) }
    var editingDay by remember { mutableStateOf<LocalDate?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
    ) {
        Spacer(Modifier.height(12.dp))
        Text("历史记录", style = MaterialTheme.typography.headlineMedium, color = palette.textPrimary)
        Spacer(Modifier.height(4.dp))
        Text(
            text = "轻点日期查看或补录，轻点年月可跨年查看任意月份",
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textSecondary,
        )
        Spacer(Modifier.height(16.dp))

        CalendarCard(
            backdrop = backdrop,
            month = month,
            currentMonth = currentMonth,
            earliestMonth = EarliestBrowsableMonth,
            latestMonth = LatestBrowsableMonth,
            today = today,
            byDay = byDay,
            onMonthChange = { selectedMonth = it },
            onTitleClick = { showMonthPicker = true },
            onDayClick = { editingDay = it },
        )

        if (records.isEmpty()) {
            Spacer(Modifier.height(12.dp))
            GlassCard(
                backdrop = backdrop,
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(18.dp),
            ) {
                Text(
                    text = "还没有打卡记录。回到首页完成今晚的打卡，这里就会出现你的第一条记录。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary,
                )
            }
        }

        Spacer(Modifier.height(24.dp))
    }

    val editing = editingDay
    if (editing != null) {
        val record = byDay[editing]
        RecordEditDialog(
            day = editing,
            today = today,
            initialBed = record?.bedTime?.let { SleepDay.clockTimeOf(it) },
            initialPhone = record?.phoneDownTime?.let { SleepDay.clockTimeOf(it) },
            defaultBed = LocalTime.of(settings.bedHour, settings.bedMinute),
            defaultPhone = LocalTime.of(settings.phoneHour, settings.phoneMinute),
            onDismiss = { editingDay = null },
            onSave = { bed, phone ->
                vm.saveRecord(editing, bed, phone)
                editingDay = null
            },
            onDelete = {
                vm.deleteRecord(editing)
                editingDay = null
            },
        )
    }

    if (showMonthPicker) {
        MonthPickerDialog(
            initialMonth = month,
            currentMonth = currentMonth,
            earliestMonth = EarliestBrowsableMonth,
            latestMonth = LatestBrowsableMonth,
            recordMonths = recordMonths,
            onDismiss = { showMonthPicker = false },
            onSelect = {
                selectedMonth = it
                showMonthPicker = false
            },
        )
    }
}

@Composable
private fun CalendarCard(
    backdrop: Backdrop,
    month: YearMonth,
    currentMonth: YearMonth,
    earliestMonth: YearMonth,
    latestMonth: YearMonth,
    today: LocalDate,
    byDay: Map<LocalDate, SleepRecordEntity>,
    onMonthChange: (YearMonth) -> Unit,
    onTitleClick: () -> Unit,
    onDayClick: (LocalDate) -> Unit,
) {
    val palette = LocalGoodnightPalette.current
    val (successCount, partialCount) = remember(month, byDay) {
        var success = 0
        var partial = 0
        byDay.forEach { (date, record) ->
            if (YearMonth.from(date) == month) {
                when {
                    record.isSuccess -> success++
                    record.phoneDownTime != null -> partial++
                }
            }
        }
        success to partial
    }
    val isFutureMonth = month > currentMonth
    val summary = when {
        successCount == 0 && partialCount == 0 && isFutureMonth -> "未来月份 · 仅供查看节日与节气"
        successCount == 0 && partialCount == 0 -> "这个月还没有打卡记录"
        partialCount == 0 -> "打卡成功 $successCount 天"
        successCount == 0 -> "部分记录 $partialCount 天"
        else -> "打卡成功 $successCount 天 · 部分 $partialCount 天"
    }
    val monthOccasions = remember(month) { ChineseCalendar.occasionsInMonth(month) }
    val occasionByDay = remember(monthOccasions) {
        buildMap {
            monthOccasions.forEach { (date, occasion) ->
                if (!containsKey(date)) put(date, occasion)
            }
        }
    }

    GlassCard(
        backdrop = backdrop,
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 16.dp),
        refractionHeight = 8.dp,
        refractionAmount = 12.dp,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            MonthNavButton(
                icon = Icons.Rounded.ChevronLeft,
                contentDescription = "上个月",
                enabled = month > earliestMonth,
                onClick = { onMonthChange(month.minusMonths(1)) },
            )
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(percent = 50))
                        .clickable(onClick = onTitleClick)
                        .semantics(mergeDescendants = true) {
                            contentDescription = "选择年月，当前 ${month.year}年${month.monthValue}月"
                        }
                        .padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${month.year}年${month.monthValue}月",
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.textPrimary,
                    )
                    Icon(
                        imageVector = Icons.Rounded.ArrowDropDown,
                        contentDescription = null,
                        tint = palette.textSecondary,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                )
            }
            MonthNavButton(
                icon = Icons.Rounded.ChevronRight,
                contentDescription = "下个月",
                enabled = month < latestMonth,
                onClick = { onMonthChange(month.plusMonths(1)) },
            )
        }
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth()) {
            listOf("一", "二", "三", "四", "五", "六", "日").forEachIndexed { index, label ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (index >= 5) palette.primary.copy(alpha = 0.85f) else palette.textSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        AnimatedContent(
            targetState = month,
            transitionSpec = {
                if (targetState > initialState) {
                    (slideInHorizontally(tween(260)) { it / 3 } + fadeIn(tween(260))) togetherWith
                        (slideOutHorizontally(tween(180)) { -it / 3 } + fadeOut(tween(180)))
                } else {
                    (slideInHorizontally(tween(260)) { -it / 3 } + fadeIn(tween(260))) togetherWith
                        (slideOutHorizontally(tween(180)) { it / 3 } + fadeOut(tween(180)))
                }
            },
            label = "calendar_month",
        ) { targetMonth ->
            CalendarGrid(
                month = targetMonth,
                today = today,
                byDay = byDay,
                occasionByDay = occasionByDay,
                onDayClick = onDayClick,
            )
        }
        Spacer(Modifier.height(12.dp))
        CalendarLegend()
        if (monthOccasions.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            OccasionChips(monthOccasions)
        }
        if (month != currentMonth) {
            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .clip(RoundedCornerShape(percent = 50))
                    .background(palette.primary.copy(alpha = 0.14f))
                    .clickable { onMonthChange(currentMonth) }
                    .padding(horizontal = 14.dp, vertical = 6.dp),
            ) {
                Text(
                    text = "回到本月",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.primary,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
private fun MonthNavButton(
    icon: ImageVector,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val palette = LocalGoodnightPalette.current
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(palette.surfaceVariant.copy(alpha = if (enabled) 0.75f else 0.35f))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (enabled) palette.textPrimary else palette.textSecondary.copy(alpha = 0.35f),
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun CalendarGrid(
    month: YearMonth,
    today: LocalDate,
    byDay: Map<LocalDate, SleepRecordEntity>,
    occasionByDay: Map<LocalDate, Occasion>,
    onDayClick: (LocalDate) -> Unit,
) {
    val leading = month.atDay(1).dayOfWeek.value - 1
    val daysInMonth = month.lengthOfMonth()
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        for (row in 0 until 6) {
            Row(Modifier.fillMaxWidth()) {
                for (column in 0 until 7) {
                    val dayNumber = row * 7 + column - leading + 1
                    val date = if (dayNumber in 1..daysInMonth) month.atDay(dayNumber) else null
                    Box(
                        modifier = Modifier.weight(1f).height(48.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (date != null) {
                            DayCell(
                                date = date,
                                today = today,
                                record = byDay[date],
                                occasion = occasionByDay[date],
                                onClick = { onDayClick(date) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayCell(
    date: LocalDate,
    today: LocalDate,
    record: SleepRecordEntity?,
    occasion: Occasion?,
    onClick: () -> Unit,
) {
    val palette = LocalGoodnightPalette.current
    val isToday = date == today
    val isFuture = date.isAfter(today)
    val success = record?.isSuccess == true
    val partial = !success && record?.phoneDownTime != null
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.88f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow),
        label = "calendar_day_press",
    )
    val circleColor by animateColorAsState(
        targetValue = when {
            success -> palette.primary
            partial -> palette.primary.copy(alpha = 0.16f)
            else -> Color.Transparent
        },
        animationSpec = tween(220),
        label = "calendar_day_fill",
    )
    val textColor = when {
        success -> palette.onPrimary
        isFuture -> palette.textSecondary.copy(alpha = 0.35f)
        partial -> palette.textPrimary
        isToday -> palette.primary
        else -> palette.textSecondary
    }
    val statusLabel = when {
        success -> "打卡成功"
        partial -> "部分打卡"
        isFuture -> "未到"
        else -> "未打卡"
    }
    // Festival / solar-term labels keep their full accent on future days: previewing upcoming
    // festivals is the reason future months are browsable; only the day number stays muted.
    val occasionAccent = when (occasion?.kind) {
        OccasionKind.FESTIVAL -> palette.error
        OccasionKind.SOLAR_TERM -> palette.success
        null -> Color.Transparent
    }
    val cellDescription = buildString {
        append(DateLabels.monthDay(date))
        if (occasion != null) append("，${occasion.name}")
        append("，$statusLabel")
    }
    Column(
        modifier = Modifier
            .width(44.dp)
            .height(48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(12.dp))
            .semantics { contentDescription = cellDescription }
            .then(
                if (isFuture) {
                    Modifier
                } else {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onClick,
                    )
                }
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .then(if (isToday) Modifier.border(1.5.dp, palette.primary, CircleShape) else Modifier)
                .clip(CircleShape)
                .background(circleColor)
                .then(
                    if (partial && !isFuture) {
                        Modifier.border(1.dp, palette.primary.copy(alpha = 0.5f), CircleShape)
                    } else {
                        Modifier
                    }
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = date.dayOfMonth.toString(),
                style = MaterialTheme.typography.bodyMedium,
                color = textColor,
                fontWeight = if (success || partial || isToday) FontWeight.SemiBold else FontWeight.Normal,
            )
        }
        Text(
            text = occasion?.shortName.orEmpty(),
            fontSize = 9.sp,
            lineHeight = 11.sp,
            maxLines = 1,
            softWrap = false,
            color = occasionAccent,
            fontWeight = if (occasion?.kind == OccasionKind.FESTIVAL) FontWeight.SemiBold else FontWeight.Medium,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CalendarLegend() {
    val palette = LocalGoodnightPalette.current
    // FlowRow so the legend wraps instead of clipping on narrow screens / large font scales.
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        LegendDot(fill = palette.primary, border = null, label = "打卡成功")
        LegendDot(fill = palette.primary.copy(alpha = 0.16f), border = palette.primary.copy(alpha = 0.5f), label = "部分")
        LegendDot(fill = Color.Transparent, border = palette.outline, label = "未打卡")
        LegendDot(fill = Color.Transparent, border = palette.primary, borderWidth = 1.5.dp, label = "今天")
    }
}

@Composable
private fun LegendDot(
    fill: Color,
    border: Color?,
    label: String,
    borderWidth: androidx.compose.ui.unit.Dp = 1.dp,
) {
    val palette = LocalGoodnightPalette.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(fill)
                .then(if (border != null) Modifier.border(borderWidth, border, CircleShape) else Modifier),
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = palette.textSecondary,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OccasionChips(occasions: List<Pair<LocalDate, Occasion>>) {
    val palette = LocalGoodnightPalette.current
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        occasions.forEach { (date, occasion) ->
            val isFestival = occasion.kind == OccasionKind.FESTIVAL
            val accent = if (isFestival) palette.error else palette.success
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(percent = 50))
                    .background(accent.copy(alpha = 0.12f))
                    .semantics(mergeDescendants = true) {
                        contentDescription = "${date.monthValue}月${date.dayOfMonth}日 ${occasion.name}"
                    }
                    .padding(horizontal = 9.dp, vertical = 4.dp),
            ) {
                Text(
                    text = "${date.dayOfMonth}日 ${occasion.name}",
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    fontWeight = if (isFestival) FontWeight.SemiBold else FontWeight.Medium,
                )
            }
        }
    }
}

@Composable
private fun MonthPickerDialog(
    initialMonth: YearMonth,
    currentMonth: YearMonth,
    earliestMonth: YearMonth,
    latestMonth: YearMonth,
    recordMonths: Map<YearMonth, Int>,
    onDismiss: () -> Unit,
    onSelect: (YearMonth) -> Unit,
) {
    val palette = LocalGoodnightPalette.current
    var year by remember { mutableStateOf(initialMonth.year) }
    val shape = RoundedCornerShape(30.dp)
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = shape,
            color = palette.surface,
            contentColor = palette.textPrimary,
            modifier = Modifier.widthIn(max = DialogMaxWidth).fillMaxWidth().border(1.dp, palette.glassBorder, shape),
        ) {
            Column(Modifier.padding(24.dp)) {
                Text(
                    text = "选择年月",
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.textPrimary,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "可跨年查看任意月份，未来月份可提前查看节日与节气",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                )
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MonthNavButton(
                        icon = Icons.Rounded.ChevronLeft,
                        contentDescription = "上一年",
                        enabled = year > earliestMonth.year,
                        onClick = { year -= 1 },
                    )
                    Text(
                        text = "${year}年",
                        style = MaterialTheme.typography.headlineSmall,
                        color = palette.textPrimary,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                    MonthNavButton(
                        icon = Icons.Rounded.ChevronRight,
                        contentDescription = "下一年",
                        enabled = year < latestMonth.year,
                        onClick = { year += 1 },
                    )
                }
                Spacer(Modifier.height(14.dp))
                for (row in 0 until 4) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        for (column in 0 until 3) {
                            val monthNumber = row * 3 + column + 1
                            val candidate = YearMonth.of(year, monthNumber)
                            MonthTile(
                                monthNumber = monthNumber,
                                selected = candidate == initialMonth,
                                current = candidate == currentMonth,
                                future = candidate > currentMonth,
                                recordDays = recordMonths[candidate] ?: 0,
                                onClick = { onSelect(candidate) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    if (row < 3) Spacer(Modifier.height(8.dp))
                }
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) {
                        Text("取消", color = palette.textSecondary)
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthTile(
    monthNumber: Int,
    selected: Boolean,
    current: Boolean,
    future: Boolean,
    recordDays: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalGoodnightPalette.current
    val background = when {
        selected -> palette.primary
        current -> palette.primary.copy(alpha = 0.14f)
        else -> palette.surfaceVariant.copy(alpha = 0.75f)
    }
    val foreground = when {
        selected -> palette.onPrimary
        current -> palette.primary
        future -> palette.textSecondary
        else -> palette.textPrimary
    }
    val subLabel = when {
        current -> "本月"
        recordDays > 0 -> "$recordDays 天记录"
        else -> null
    }
    val subColor = when {
        selected -> palette.onPrimary.copy(alpha = 0.85f)
        current -> palette.primary.copy(alpha = 0.85f)
        else -> palette.textSecondary
    }
    val description = buildString {
        append("${monthNumber}月")
        when {
            current -> append("，本月")
            recordDays > 0 -> append("，$recordDays 天记录")
            future -> append("，未来月份")
        }
    }
    Column(
        modifier = modifier
            .heightIn(min = 60.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(background)
            .semantics(mergeDescendants = true) { contentDescription = description }
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = "${monthNumber}月",
            style = MaterialTheme.typography.titleSmall,
            color = foreground,
            fontWeight = if (selected || current) FontWeight.SemiBold else FontWeight.Medium,
        )
        if (subLabel != null) {
            Text(
                text = subLabel,
                style = MaterialTheme.typography.labelSmall,
                color = subColor,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun StatusChip(complete: Boolean, success: Boolean, partial: Boolean) {
    val palette = LocalGoodnightPalette.current
    val label: String
    val background: Color
    val foreground: Color
    when {
        complete -> {
            label = "完整打卡"
            background = palette.success.copy(alpha = 0.18f)
            foreground = palette.success
        }
        success -> {
            label = "打卡成功"
            background = palette.success.copy(alpha = 0.18f)
            foreground = palette.success
        }
        partial -> {
            label = "部分打卡"
            background = palette.primary.copy(alpha = 0.20f)
            foreground = palette.primary
        }
        else -> {
            label = "未打卡"
            background = palette.outline.copy(alpha = 0.30f)
            foreground = palette.textSecondary
        }
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(percent = 50))
            .background(background)
            .padding(horizontal = 10.dp, vertical = 5.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = foreground,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun RecordEditDialog(
    day: LocalDate,
    today: LocalDate,
    initialBed: LocalTime?,
    initialPhone: LocalTime?,
    defaultBed: LocalTime,
    defaultPhone: LocalTime,
    onDismiss: () -> Unit,
    onSave: (LocalTime?, LocalTime?) -> Unit,
    onDelete: () -> Unit,
) {
    val palette = LocalGoodnightPalette.current
    var bed by remember { mutableStateOf(initialBed) }
    var phone by remember { mutableStateOf(initialPhone) }
    var picker by remember { mutableStateOf<ReminderType?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(30.dp)
    val hadRecord = initialBed != null || initialPhone != null
    val hasAny = bed != null || phone != null
    val success = bed != null
    val complete = success && phone != null
    val partial = !success && phone != null
    val occasions = remember(day) { ChineseCalendar.occasionsOf(day) }
    val subtitle = buildString {
        if (occasions.isNotEmpty()) {
            append(occasions.joinToString("、") { it.name })
            append(" · ")
        }
        append(
            when (day) {
                today -> "今天的打卡记录"
                today.minusDays(1) -> "昨天的打卡记录"
                else -> "当天的打卡记录"
            }
        )
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = shape,
            color = palette.surface,
            contentColor = palette.textPrimary,
            modifier = Modifier.widthIn(max = DialogMaxWidth).fillMaxWidth().border(1.dp, palette.glassBorder, shape),
        ) {
            Column(Modifier.padding(24.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = DateLabels.full(day),
                            style = MaterialTheme.typography.titleLarge,
                            color = palette.textPrimary,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    StatusChip(complete = complete, success = success, partial = partial)
                }
                Spacer(Modifier.height(18.dp))
                EditTimeRow(
                    label = "上床时间",
                    icon = Icons.Outlined.Bedtime,
                    time = bed,
                    onClick = { picker = ReminderType.BED },
                    onClear = { bed = null },
                )
                Spacer(Modifier.height(10.dp))
                EditTimeRow(
                    label = "放下手机时间",
                    icon = Icons.Outlined.PhoneAndroid,
                    time = phone,
                    onClick = { picker = ReminderType.PHONE_DOWN },
                    onClear = { phone = null },
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "点击时间即可修改或补录；只要完成了上床打卡就算当天打卡成功，计入连续天数。",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                )
                Spacer(Modifier.height(14.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    if (hadRecord) {
                        TextButton(
                            onClick = { confirmDelete = true },
                            contentPadding = PaddingValues(horizontal = 8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = null,
                                tint = palette.error,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("删除", color = palette.error)
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = onDismiss) {
                        Text("取消", color = palette.textSecondary)
                    }
                    Spacer(Modifier.width(6.dp))
                    Button(
                        onClick = { onSave(bed, phone) },
                        enabled = hasAny,
                        shape = RoundedCornerShape(percent = 50),
                    ) {
                        Text("保存")
                    }
                }
            }
        }
    }

    val activePicker = picker
    if (activePicker != null) {
        val current = if (activePicker == ReminderType.BED) bed else phone
        val fallback = if (activePicker == ReminderType.BED) defaultBed else defaultPhone
        TimePickerDialog(
            title = if (activePicker == ReminderType.BED) "选择上床时间" else "选择放下手机时间",
            initialHour = current?.hour ?: fallback.hour,
            initialMinute = current?.minute ?: fallback.minute,
            onDismiss = { picker = null },
            onConfirm = { hour, minute ->
                if (activePicker == ReminderType.BED) {
                    bed = LocalTime.of(hour, minute)
                } else {
                    phone = LocalTime.of(hour, minute)
                }
                picker = null
            },
        )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = palette.surface,
            shape = RoundedCornerShape(28.dp),
            title = { Text("删除这条记录？", color = palette.textPrimary) },
            text = { Text("将删除 ${DateLabels.full(day)} 的打卡记录，删除后无法恢复。", color = palette.textSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    onDelete()
                }) { Text("删除", color = palette.error) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text("取消", color = palette.textSecondary)
                }
            },
        )
    }
}

@Composable
private fun EditTimeRow(
    label: String,
    icon: ImageVector,
    time: LocalTime?,
    onClick: () -> Unit,
    onClear: () -> Unit,
) {
    val palette = LocalGoodnightPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(palette.surfaceVariant.copy(alpha = 0.75f))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(palette.primary.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = palette.primary, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
            Spacer(Modifier.height(2.dp))
            if (time != null) {
                Text(
                    text = SleepDay.formatClock(time.hour, time.minute),
                    style = MaterialTheme.typography.headlineSmall,
                    color = palette.textPrimary,
                    fontWeight = FontWeight.SemiBold,
                )
            } else {
                Text(
                    text = "未记录",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textSecondary.copy(alpha = 0.75f),
                )
            }
        }
        if (time != null) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(palette.surface.copy(alpha = 0.85f))
                    .clickable(onClick = onClear),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "清除$label",
                    tint = palette.textSecondary,
                    modifier = Modifier.size(16.dp),
                )
            }
        } else {
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = palette.textSecondary.copy(alpha = 0.6f),
                modifier = Modifier.size(20.dp),
            )
        }
    }
}
