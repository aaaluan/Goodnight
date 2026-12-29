package com.jinye.haomian.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jinye.haomian.data.prefs.ThemeMode
import com.jinye.haomian.domain.DateLabels
import com.jinye.haomian.domain.SleepDay
import com.jinye.haomian.ui.AppViewModel
import com.jinye.haomian.ui.components.GlassCard
import com.jinye.haomian.ui.components.TimePickerDialog
import com.jinye.haomian.ui.components.glassSurface
import com.jinye.haomian.ui.components.glassTintColor
import com.jinye.haomian.ui.theme.LocalGoodnightPalette
import com.kyant.backdrop.Backdrop
import kotlinx.coroutines.delay
import java.time.LocalTime

@Composable
fun HomeScreen(vm: AppViewModel, backdrop: Backdrop, onMessage: (String) -> Unit) {
    val palette = LocalGoodnightPalette.current
    val today by vm.today.collectAsStateWithLifecycle()
    val record by vm.todayRecord.collectAsStateWithLifecycle()
    val streak by vm.streak.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val dailyPoem by vm.dailyPoem.collectAsStateWithLifecycle()
    val hour by produceState(initialValue = LocalTime.now().hour) {
        while (true) {
            value = LocalTime.now().hour
            val now = System.currentTimeMillis()
            delay(60_000L - (now % 60_000L) + 100L)
        }
    }
    val (greeting, subGreeting) = remember(hour) { greetingFor(hour) }
    var editingBed by remember { mutableStateOf(false) }
    var editingPhone by remember { mutableStateOf(false) }
    var editingPlanBed by remember { mutableStateOf(false) }
    var editingPlanPhone by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
    ) {
        Spacer(Modifier.height(12.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = "${DateLabels.monthDay(today)} · ${DateLabels.weekday(today)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.textSecondary,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = greeting,
                    style = MaterialTheme.typography.headlineMedium,
                    color = palette.textPrimary,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = subGreeting,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary,
                )
            }
            GlassIconBadge(
                backdrop = backdrop,
                icon = if (palette.isDark) Icons.Rounded.LightMode else Icons.Rounded.Bedtime,
                contentDescription = if (palette.isDark) "切换为浅色模式" else "切换为深色模式",
                size = 56.dp,
                iconSize = 26.dp,
                onClick = {
                    vm.setThemeMode(if (palette.isDark) ThemeMode.LIGHT else ThemeMode.DARK)
                },
            )
        }

        Spacer(Modifier.height(20.dp))

        GlassCard(backdrop = backdrop, modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(palette.tertiary.copy(alpha = 0.30f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocalFireDepartment,
                        contentDescription = null,
                        tint = palette.primary,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "连续坚持 $streak 天",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = when {
                            streak == 0 -> "完成今天的上床打卡，开启你的连续记录"
                            record?.isComplete == true -> "今晚的打卡都已完成，继续保持"
                            record?.isSuccess == true -> "今天已打卡成功，放下手机时也可以顺手记一下"
                            else -> "今天完成上床打卡，连续天数就能延续"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        GlassCard(backdrop = backdrop, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "今日计划",
                style = MaterialTheme.typography.labelMedium,
                color = palette.textSecondary,
            )
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                PlanTimeItem(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Outlined.Bedtime,
                    label = "计划上床",
                    time = SleepDay.formatClock(settings.bedHour, settings.bedMinute),
                    onClick = { editingPlanBed = true },
                )
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(40.dp)
                        .background(palette.outline.copy(alpha = 0.6f)),
                )
                PlanTimeItem(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Outlined.PhoneAndroid,
                    label = "计划放下手机",
                    time = SleepDay.formatClock(settings.phoneHour, settings.phoneMinute),
                    onClick = { editingPlanPhone = true },
                )
            }
        }

        Spacer(Modifier.height(22.dp))

        Text(
            text = "今晚的打卡",
            style = MaterialTheme.typography.titleMedium,
            color = palette.textPrimary,
            modifier = Modifier.padding(start = 4.dp),
        )
        Spacer(Modifier.height(10.dp))

        CheckInButton(
            backdrop = backdrop,
            icon = Icons.Rounded.Bedtime,
            title = "我已经上床了",
            doneLabel = "已上床",
            checkedInAt = record?.bedTime,
            onClick = { vm.checkInBed() },
            onUndo = {
                vm.undoBedCheckIn()
                onMessage("已取消上床打卡")
            },
            onEdit = { editingBed = true },
        )
        Spacer(Modifier.height(12.dp))
        CheckInButton(
            backdrop = backdrop,
            icon = Icons.Rounded.PhoneAndroid,
            title = "我准备放下手机了",
            doneLabel = "已放下手机",
            checkedInAt = record?.phoneDownTime,
            onClick = { vm.checkInPhoneDown() },
            onUndo = {
                vm.undoPhoneCheckIn()
                onMessage("已取消放下手机打卡")
            },
            onEdit = { editingPhone = true },
        )

        AnimatedVisibility(
            visible = record?.isSuccess == true,
            enter = fadeIn(tween(320)) + expandVertically(tween(320)),
            exit = fadeOut(tween(200)) + shrinkVertically(tween(200)),
        ) {
            Box(Modifier.padding(top = 16.dp)) {
                GlassCard(
                    backdrop = backdrop,
                    modifier = Modifier.fillMaxWidth(),
                    overlay = palette.primary.copy(alpha = 0.16f),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NightsStay,
                            contentDescription = null,
                            tint = palette.primary,
                            modifier = Modifier.size(28.dp),
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "今天辛苦了，晚安。",
                            style = MaterialTheme.typography.titleLarge,
                            color = palette.textPrimary,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (record?.isComplete == true) {
                                "今晚的打卡都已完成，好梦。"
                            } else {
                                "上床打卡已完成，今天打卡成功，好梦。"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                        )
                    }
                }
            }
        }

        dailyPoem?.let { poem ->
            Spacer(Modifier.height(22.dp))
            DailyPoemCard(poem = poem, backdrop = backdrop)
        }

        Spacer(Modifier.height(18.dp))
        Text(
            text = "完成上床打卡即算当天打卡成功；凌晨 04:00 前的打卡计入前一天",
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary.copy(alpha = 0.8f),
            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
        )
    }

    if (editingPlanBed) {
        TimePickerDialog(
            title = "计划上床时间",
            initialHour = settings.bedHour,
            initialMinute = settings.bedMinute,
            onDismiss = { editingPlanBed = false },
            onConfirm = { hourValue, minuteValue ->
                vm.setBedTime(hourValue, minuteValue)
                onMessage("上床时间已更新，提醒已重新安排")
                editingPlanBed = false
            },
        )
    }

    if (editingPlanPhone) {
        TimePickerDialog(
            title = "计划放下手机时间",
            initialHour = settings.phoneHour,
            initialMinute = settings.phoneMinute,
            onDismiss = { editingPlanPhone = false },
            onConfirm = { hourValue, minuteValue ->
                vm.setPhoneTime(hourValue, minuteValue)
                onMessage("放下手机时间已更新，提醒已重新安排")
                editingPlanPhone = false
            },
        )
    }

    if (editingBed) {
        val current = record?.bedTime?.let { SleepDay.clockTimeOf(it) }
        TimePickerDialog(
            title = "修改上床时间",
            initialHour = current?.hour ?: settings.bedHour,
            initialMinute = current?.minute ?: settings.bedMinute,
            onDismiss = { editingBed = false },
            onConfirm = { hourValue, minuteValue ->
                vm.updateTodayBedTime(hourValue, minuteValue)
                editingBed = false
            },
        )
    }

    if (editingPhone) {
        val current = record?.phoneDownTime?.let { SleepDay.clockTimeOf(it) }
        TimePickerDialog(
            title = "修改放下手机时间",
            initialHour = current?.hour ?: settings.phoneHour,
            initialMinute = current?.minute ?: settings.phoneMinute,
            onDismiss = { editingPhone = false },
            onConfirm = { hourValue, minuteValue ->
                vm.updateTodayPhoneTime(hourValue, minuteValue)
                editingPhone = false
            },
        )
    }
}

private fun greetingFor(hour: Int): Pair<String, String> = when (hour) {
    in 5..10 -> "早上好" to "新的一天，愿你从容。"
    11, 12 -> "中午好" to "记得给下午留一点松弛。"
    in 13..17 -> "下午好" to "忙里偷闲，喝口水吧。"
    in 18..22 -> "晚上好" to "把节奏慢下来，准备迎接夜晚。"
    else -> "夜深了" to "该休息啦，愿你一夜好眠。"
}

@Composable
private fun GlassIconBadge(
    backdrop: Backdrop,
    icon: ImageVector,
    contentDescription: String?,
    size: Dp,
    iconSize: Dp,
    onClick: () -> Unit,
    tint: Color = LocalGoodnightPalette.current.primary,
) {
    val palette = LocalGoodnightPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow),
        label = "theme_badge_press",
    )
    Box(
        modifier = Modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .glassSurface(
                backdrop = backdrop,
                shape = CircleShape,
                tint = glassTintColor(),
                borderColor = palette.glassBorder,
                blurRadius = 12.dp,
                refractionHeight = 8.dp,
                refractionAmount = 14.dp,
            )
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(iconSize),
        )
    }
}

@Composable
private fun PlanTimeItem(
    modifier: Modifier,
    icon: ImageVector,
    label: String,
    time: String,
    onClick: () -> Unit,
) {
    val palette = LocalGoodnightPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMediumLow),
        label = "plan_time_press",
    )
    Column(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(18.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.primary,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
            )
        }
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = time,
                style = MaterialTheme.typography.headlineSmall,
                color = palette.textPrimary,
            )
            Spacer(Modifier.width(5.dp))
            Icon(
                imageVector = Icons.Outlined.Edit,
                contentDescription = "修改$label 时间",
                tint = palette.textSecondary.copy(alpha = 0.7f),
                modifier = Modifier.size(14.dp),
            )
        }
    }
}

@Composable
private fun CheckInButton(
    backdrop: Backdrop,
    icon: ImageVector,
    title: String,
    doneLabel: String,
    checkedInAt: Long?,
    onClick: () -> Unit,
    onUndo: () -> Unit,
    onEdit: () -> Unit,
) {
    val palette = LocalGoodnightPalette.current
    val done = checkedInAt != null
    val shape = RoundedCornerShape(28.dp)
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow),
        label = "checkin_press",
    )
    val iconContainer by animateColorAsState(
        targetValue = if (done) palette.success.copy(alpha = 0.22f) else palette.primary.copy(alpha = 0.16f),
        animationSpec = tween(260),
        label = "checkin_icon_bg",
    )
    val overlay = if (done) palette.success.copy(alpha = 0.20f) else Color.Transparent

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .glassSurface(
                backdrop = backdrop,
                shape = shape,
                tint = glassTintColor(),
                borderColor = palette.glassBorder,
                blurRadius = 18.dp,
                refractionHeight = 12.dp,
                refractionAmount = 20.dp,
                overlay = overlay,
            )
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
            ) { if (done) onUndo() else onClick() }
            .padding(horizontal = 18.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(iconContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (done) Icons.Rounded.Check else icon,
                contentDescription = null,
                tint = if (done) palette.success else palette.primary,
                modifier = Modifier.size(24.dp),
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = if (done) doneLabel else title,
                style = MaterialTheme.typography.titleMedium,
                color = palette.textPrimary,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = if (done && checkedInAt != null) "已打卡 · ${SleepDay.formatClock(checkedInAt)} · 再点取消" else "点击打卡，记录此刻",
                style = MaterialTheme.typography.bodySmall,
                color = if (done) palette.success else palette.textSecondary,
                fontWeight = if (done) FontWeight.Medium else FontWeight.Normal,
            )
        }
        if (done) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(percent = 50))
                    .clickable(onClick = onEdit)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = null,
                    tint = palette.textSecondary,
                    modifier = Modifier.size(14.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "修改",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textSecondary,
                )
            }
        } else {
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = palette.textSecondary.copy(alpha = 0.7f),
                modifier = Modifier.size(22.dp),
            )
        }
    }
}
