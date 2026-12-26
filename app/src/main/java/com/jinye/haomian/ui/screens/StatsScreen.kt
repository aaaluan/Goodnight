package com.jinye.haomian.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jinye.haomian.domain.DateLabels
import com.jinye.haomian.domain.StatsCalculator
import com.jinye.haomian.domain.WeeklyStats
import com.jinye.haomian.ui.AppViewModel
import com.jinye.haomian.ui.components.GlassCard
import com.jinye.haomian.ui.theme.LocalGoodnightPalette
import com.kyant.backdrop.Backdrop
import java.time.LocalDate

@Composable
fun StatsScreen(vm: AppViewModel, backdrop: Backdrop) {
    val palette = LocalGoodnightPalette.current
    val stats by vm.weeklyStats.collectAsStateWithLifecycle()
    val today by vm.today.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
    ) {
        Spacer(Modifier.height(12.dp))
        Text("本周统计", style = MaterialTheme.typography.headlineMedium, color = palette.textPrimary)
        Spacer(Modifier.height(4.dp))
        Text(
            text = "${DateLabels.monthDay(stats.weekStart)} - ${DateLabels.monthDay(stats.weekEnd)}",
            style = MaterialTheme.typography.labelLarge,
            color = palette.textSecondary,
        )
        Spacer(Modifier.height(16.dp))

        GlassCard(backdrop = backdrop, modifier = Modifier.fillMaxWidth()) {
            WeekStrip(stats = stats, today = today)
        }

        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard(
                backdrop = backdrop,
                modifier = Modifier.weight(1f),
                icon = Icons.Rounded.CheckCircle,
                label = "完整打卡",
                value = stats.completedDays.toString(),
                unit = "天",
            )
            StatCard(
                backdrop = backdrop,
                modifier = Modifier.weight(1f),
                icon = Icons.Outlined.Bedtime,
                label = "平均上床",
                value = stats.avgBedMinutes?.let { StatsCalculator.formatNormalized(it) } ?: "--:--",
                unit = "",
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard(
                backdrop = backdrop,
                modifier = Modifier.weight(1f),
                icon = Icons.Outlined.PhoneAndroid,
                label = "平均放下手机",
                value = stats.avgPhoneMinutes?.let { StatsCalculator.formatNormalized(it) } ?: "--:--",
                unit = "",
            )
            StatCard(
                backdrop = backdrop,
                modifier = Modifier.weight(1f),
                icon = Icons.Outlined.Schedule,
                label = "平均间隔",
                value = stats.avgIntervalMinutes?.toString() ?: "--",
                unit = if (stats.avgIntervalMinutes != null) "分钟" else "",
            )
        }

        Spacer(Modifier.height(12.dp))
        GlassCard(backdrop = backdrop, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "上床到放下手机的间隔",
                style = MaterialTheme.typography.titleMedium,
                color = palette.textPrimary,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "每天的间隔时长（分钟）",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
            )
            Spacer(Modifier.height(16.dp))
            if (stats.avgIntervalMinutes == null) {
                Text(
                    text = "完成每天两次打卡后，这里会显示上床到放下手机的间隔。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary,
                )
            } else {
                IntervalChart(stats = stats, today = today)
            }
        }

        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun WeekStrip(stats: WeeklyStats, today: LocalDate) {
    val palette = LocalGoodnightPalette.current
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        stats.days.forEach { day ->
            val isToday = day.date == today
            val circleColor = when {
                day.complete -> palette.primary
                day.bedMinutes != null || day.phoneMinutes != null -> palette.primary.copy(alpha = 0.18f)
                else -> palette.surfaceVariant.copy(alpha = 0.70f)
            }
            val contentColor = when {
                day.complete -> palette.onPrimary
                day.isFuture -> palette.textSecondary.copy(alpha = 0.45f)
                isToday -> palette.primary
                else -> palette.textPrimary
            }
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = DateLabels.weekdayShort(day.date),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isToday) palette.primary else palette.textSecondary,
                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
                )
                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .then(if (isToday) Modifier.border(1.5.dp, palette.primary, CircleShape) else Modifier)
                        .clip(CircleShape)
                        .background(circleColor),
                    contentAlignment = Alignment.Center,
                ) {
                    if (day.complete) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "已完成",
                            tint = contentColor,
                            modifier = Modifier.size(18.dp),
                        )
                    } else {
                        Text(
                            text = day.date.dayOfMonth.toString(),
                            style = MaterialTheme.typography.bodySmall,
                            color = contentColor,
                            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                        )
                    }
                }
                Spacer(Modifier.height(5.dp))
                val dotColor = when {
                    day.complete -> palette.primary
                    day.bedMinutes != null || day.phoneMinutes != null -> palette.tertiary
                    else -> Color.Transparent
                }
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(dotColor),
                )
            }
        }
    }
}

@Composable
private fun StatCard(
    backdrop: Backdrop,
    modifier: Modifier,
    icon: ImageVector,
    label: String,
    value: String,
    unit: String,
) {
    val palette = LocalGoodnightPalette.current
    GlassCard(
        backdrop = backdrop,
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        refractionHeight = 6.dp,
        refractionAmount = 10.dp,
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
                style = MaterialTheme.typography.labelMedium,
                color = palette.textSecondary,
                maxLines = 1,
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = palette.textPrimary,
                fontWeight = FontWeight.Bold,
            )
            if (unit.isNotEmpty()) {
                Spacer(Modifier.width(4.dp))
                Text(
                    text = unit,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                    modifier = Modifier.padding(bottom = 3.dp),
                )
            }
        }
    }
}

@Composable
private fun IntervalChart(stats: WeeklyStats, today: LocalDate) {
    val palette = LocalGoodnightPalette.current
    val maxInterval = remember(stats.days) {
        (stats.days.mapNotNull { it.intervalMinutes }.maxOrNull() ?: 0).coerceAtLeast(1)
    }
    Row(
        modifier = Modifier.fillMaxWidth().height(156.dp),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        stats.days.forEach { day ->
            Column(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom,
            ) {
                val interval = day.intervalMinutes
                if (interval != null) {
                    Text(
                        text = interval.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary,
                    )
                    Spacer(Modifier.height(4.dp))
                    val target = (interval.toFloat() / maxInterval).coerceIn(0.10f, 1f)
                    val fraction by animateFloatAsState(
                        targetValue = target,
                        animationSpec = tween(durationMillis = 650),
                        label = "bar_fraction",
                    )
                    Box(
                        modifier = Modifier
                            .width(18.dp)
                            .fillMaxHeight(fraction)
                            .clip(RoundedCornerShape(topStart = 9.dp, topEnd = 9.dp, bottomStart = 4.dp, bottomEnd = 4.dp))
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        palette.primary,
                                        palette.primary.copy(alpha = 0.55f),
                                    )
                                )
                            ),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .width(18.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(percent = 50))
                            .background(palette.outline.copy(alpha = 0.7f)),
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = DateLabels.weekdayShort(day.date),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (day.date == today) palette.primary else palette.textSecondary,
                    fontWeight = if (day.date == today) FontWeight.Bold else FontWeight.Medium,
                )
            }
        }
    }
}
