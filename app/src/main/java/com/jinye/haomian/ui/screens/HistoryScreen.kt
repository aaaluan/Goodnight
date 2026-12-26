package com.jinye.haomian.ui.screens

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
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PhoneAndroid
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jinye.haomian.data.prefs.UserSettings
import com.jinye.haomian.domain.DateLabels
import com.jinye.haomian.domain.SleepDay
import com.jinye.haomian.reminders.ReminderType
import com.jinye.haomian.ui.AppViewModel
import com.jinye.haomian.ui.components.GlassCard
import com.jinye.haomian.ui.components.TimePickerDialog
import com.jinye.haomian.ui.theme.LocalGoodnightPalette
import com.kyant.backdrop.Backdrop
import java.time.LocalDate
import java.time.LocalTime

private sealed interface HistoryItem {
    data class MonthHeader(val year: Int, val month: Int) : HistoryItem
    data class DayEntry(val date: LocalDate) : HistoryItem
}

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
    val entries = remember(today, records, settings.firstUseDay) {
        val firstUse = settings.firstUseDay?.let { runCatching { SleepDay.parse(it) }.getOrNull() }
        val earliest = listOfNotNull(firstUse, byDay.keys.minOrNull(), today).min()
        val days = generateSequence(today) { it.minusDays(1) }.takeWhile { !it.isBefore(earliest) }.toList()
        buildList {
            var lastYearMonth = -1
            days.forEach { date ->
                val yearMonth = date.year * 100 + date.monthValue
                if (yearMonth != lastYearMonth) {
                    add(HistoryItem.MonthHeader(date.year, date.monthValue))
                    lastYearMonth = yearMonth
                }
                add(HistoryItem.DayEntry(date))
            }
        }
    }
    var editingDay by remember { mutableStateOf<LocalDate?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "header") {
            Column(Modifier.padding(bottom = 4.dp)) {
                Text(
                    text = "历史记录",
                    style = MaterialTheme.typography.headlineMedium,
                    color = palette.textPrimary,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "轻点任意一天，可以修改、补录或删除记录",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary,
                )
            }
        }
        if (records.isEmpty()) {
            item(key = "empty") {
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
        }
        items(
            items = entries,
            key = { entry ->
                when (entry) {
                    is HistoryItem.MonthHeader -> "m-${entry.year}-${entry.month}"
                    is HistoryItem.DayEntry -> "d-${entry.date}"
                }
            },
        ) { entry ->
            when (entry) {
                is HistoryItem.MonthHeader -> Text(
                    text = "${entry.year}年${entry.month}月",
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.textSecondary,
                    modifier = Modifier.padding(start = 4.dp, top = 10.dp),
                )
                is HistoryItem.DayEntry -> DayRow(
                    backdrop = backdrop,
                    date = entry.date,
                    today = today,
                    record = byDay[entry.date],
                    onClick = { editingDay = entry.date },
                )
            }
        }
    }

    val editing = editingDay
    if (editing != null) {
        val record = byDay[editing]
        RecordEditDialog(
            day = editing,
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
}

@Composable
private fun DayRow(
    backdrop: Backdrop,
    date: LocalDate,
    today: LocalDate,
    record: com.jinye.haomian.data.db.SleepRecordEntity?,
    onClick: () -> Unit,
) {
    val palette = LocalGoodnightPalette.current
    val hasAny = record?.bedTime != null || record?.phoneDownTime != null
    val complete = record?.isComplete == true
    val isToday = date == today
    val isYesterday = date == today.minusDays(1)

    GlassCard(
        backdrop = backdrop,
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        refractionHeight = 6.dp,
        refractionAmount = 10.dp,
        onClick = onClick,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.width(84.dp)) {
                Text(
                    text = "${date.monthValue}月${date.dayOfMonth}日",
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.textPrimary,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = when {
                        isToday -> "今天 · ${DateLabels.weekday(date)}"
                        isYesterday -> "昨天 · ${DateLabels.weekday(date)}"
                        else -> DateLabels.weekday(date)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isToday) palette.primary else palette.textSecondary,
                    maxLines = 1,
                )
            }
            Column(Modifier.weight(1f).padding(start = 2.dp)) {
                TimeLine(label = "上床", time = record?.bedTime?.let { SleepDay.formatClock(it) })
                Spacer(Modifier.height(5.dp))
                TimeLine(label = "放下", time = record?.phoneDownTime?.let { SleepDay.formatClock(it) })
            }
            Spacer(Modifier.width(8.dp))
            StatusChip(complete = complete, partial = hasAny)
        }
    }
}

@Composable
private fun TimeLine(label: String, time: String?) {
    val palette = LocalGoodnightPalette.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary,
            modifier = Modifier.width(30.dp),
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = time ?: "—",
            style = MaterialTheme.typography.titleSmall,
            color = if (time != null) palette.textPrimary else palette.textSecondary.copy(alpha = 0.7f),
            fontWeight = if (time != null) FontWeight.SemiBold else FontWeight.Normal,
        )
    }
}

@Composable
private fun StatusChip(complete: Boolean, partial: Boolean) {
    val palette = LocalGoodnightPalette.current
    val label: String
    val background: androidx.compose.ui.graphics.Color
    val foreground: androidx.compose.ui.graphics.Color
    when {
        complete -> {
            label = "完整"
            background = palette.success.copy(alpha = 0.18f)
            foreground = palette.success
        }
        partial -> {
            label = "部分"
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

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = shape,
            color = palette.surface,
            contentColor = palette.textPrimary,
            modifier = Modifier.fillMaxWidth().border(1.dp, palette.glassBorder, shape),
        ) {
            Column(Modifier.padding(24.dp)) {
                Text("编辑记录", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                Spacer(Modifier.height(2.dp))
                Text(DateLabels.full(day), style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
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
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "补录或修改后，会自动重新计算连续天数与本周统计。",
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
                        enabled = bed != null || phone != null,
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
            .clip(RoundedCornerShape(18.dp))
            .background(palette.surfaceVariant.copy(alpha = 0.75f))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = palette.primary, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
            Spacer(Modifier.height(1.dp))
            Text(
                text = time?.let { SleepDay.formatClock(it.hour, it.minute) } ?: "未记录",
                style = MaterialTheme.typography.titleMedium,
                color = if (time != null) palette.textPrimary else palette.textSecondary,
            )
        }
        if (time != null) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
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
