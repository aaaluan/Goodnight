package com.jinye.haomian.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jinye.haomian.BuildConfig
import com.jinye.haomian.data.prefs.ThemeMode
import com.jinye.haomian.domain.SleepDay
import com.jinye.haomian.reminders.NotificationHelper
import com.jinye.haomian.reminders.ReminderType
import com.jinye.haomian.ui.AppViewModel
import com.jinye.haomian.ui.components.GlassCard
import com.jinye.haomian.ui.components.TimePickerDialog
import com.jinye.haomian.ui.theme.LocalGoodnightPalette
import com.kyant.backdrop.Backdrop

@Composable
fun SettingsScreen(vm: AppViewModel, backdrop: Backdrop, onMessage: (String) -> Unit) {
    val palette = LocalGoodnightPalette.current
    val context = LocalContext.current
    val settings by vm.settings.collectAsStateWithLifecycle()

    var refreshTick by remember { mutableIntStateOf(0) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refreshTick++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notificationGranted = remember(refreshTick) { NotificationHelper.hasNotificationPermission(context) }
    val exactAlarmAllowed = remember(refreshTick) { canScheduleExactAlarms(context) }
    val ignoringBattery = remember(refreshTick) { isIgnoringBatteryOptimizations(context) }

    var enableTarget by remember { mutableStateOf<ReminderType?>(null) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        val target = enableTarget
        enableTarget = null
        refreshTick++
        if (granted && target != null) {
            vm.setReminderEnabled(target, true)
        } else if (!granted) {
            onMessage("未获得通知权限，提醒暂时无法生效")
        }
    }
    val permissionRequestLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        refreshTick++
        if (granted) onMessage("通知权限已开启") else onMessage("未获得通知权限，可稍后在系统设置中开启")
    }

    fun requestEnable(type: ReminderType) {
        val runtimePermissionGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        when {
            NotificationHelper.hasNotificationPermission(context) -> vm.setReminderEnabled(type, true)
            !runtimePermissionGranted -> {
                enableTarget = type
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
            else -> {
                onMessage("请先在系统设置中开启「今夜好眠」的通知权限")
                openNotificationSettings(context)
            }
        }
    }

    var timeDialog by remember { mutableStateOf<ReminderType?>(null) }
    var clearConfirmStep by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
    ) {
        Spacer(Modifier.height(12.dp))
        Text("设置", style = MaterialTheme.typography.headlineMedium, color = palette.textPrimary)
        Spacer(Modifier.height(4.dp))
        Text(
            text = "把睡前节奏，调成你喜欢的样子",
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textSecondary,
        )

        SectionTitle("计划时间")
        GlassCard(
            backdrop = backdrop,
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
        ) {
            TimeSettingRow(
                icon = Icons.Outlined.Bedtime,
                title = "上床时间",
                time = SleepDay.formatClock(settings.bedHour, settings.bedMinute),
                onClick = { timeDialog = ReminderType.BED },
            )
            HorizontalDivider(thickness = 0.7.dp, color = palette.outline.copy(alpha = 0.55f))
            TimeSettingRow(
                icon = Icons.Outlined.PhoneAndroid,
                title = "放下手机时间",
                time = SleepDay.formatClock(settings.phoneHour, settings.phoneMinute),
                onClick = { timeDialog = ReminderType.PHONE_DOWN },
            )
            Text(
                text = "修改后会自动重新安排对应的提醒时间。",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
                modifier = Modifier.padding(top = 2.dp, bottom = 12.dp),
            )
        }

        SectionTitle("睡前提醒")
        GlassCard(
            backdrop = backdrop,
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
        ) {
            ReminderToggleRow(
                icon = Icons.Outlined.Notifications,
                title = "上床提醒",
                subtitle = "每天 ${SleepDay.formatClock(settings.bedHour, settings.bedMinute)} · 该准备上床啦，今晚早点休息。",
                checked = settings.bedReminderEnabled,
                warning = if (settings.bedReminderEnabled && !notificationGranted) "通知权限未开启，提醒不会显示" else null,
                onCheckedChange = { checked ->
                    if (checked) requestEnable(ReminderType.BED) else vm.setReminderEnabled(ReminderType.BED, false)
                },
            )
            HorizontalDivider(thickness = 0.7.dp, color = palette.outline.copy(alpha = 0.55f))
            ReminderToggleRow(
                icon = Icons.Outlined.PhoneAndroid,
                title = "放下手机提醒",
                subtitle = "每天 ${SleepDay.formatClock(settings.phoneHour, settings.phoneMinute)} · 放下手机吧，给自己一个安静的夜晚。",
                checked = settings.phoneReminderEnabled,
                warning = if (settings.phoneReminderEnabled && !notificationGranted) "通知权限未开启，提醒不会显示" else null,
                onCheckedChange = { checked ->
                    if (checked) requestEnable(ReminderType.PHONE_DOWN) else vm.setReminderEnabled(ReminderType.PHONE_DOWN, false)
                },
            )
            Column(Modifier.padding(top = 4.dp, bottom = 12.dp)) {
                Text(
                    text = "完成当天对应打卡后，当天不再发送该提醒，第二天自动恢复；关闭开关会立即取消对应提醒。",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                )
                if ((settings.bedReminderEnabled || settings.phoneReminderEnabled) && !exactAlarmAllowed) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "当前未允许「闹钟和提醒」权限，提醒可能会延迟几分钟送达。",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.error,
                    )
                }
            }
        }

        SectionTitle("权限与后台")
        GlassCard(
            backdrop = backdrop,
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
        ) {
            PermissionRow(
                icon = Icons.Outlined.Notifications,
                title = "通知权限",
                subtitle = if (notificationGranted) "已开启，可以收到睡前提醒" else "未开启，到点后无法显示提醒",
                granted = notificationGranted,
                actionLabel = "去开启",
                onAction = {
                    val runtimeGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
                    if (runtimeGranted) {
                        openNotificationSettings(context)
                    } else {
                        permissionRequestLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                },
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                HorizontalDivider(thickness = 0.7.dp, color = palette.outline.copy(alpha = 0.55f))
                PermissionRow(
                    icon = Icons.Outlined.Alarm,
                    title = "闹钟和提醒",
                    subtitle = if (exactAlarmAllowed) "已允许，提醒会准时送达" else "未允许，系统可能延迟提醒",
                    granted = exactAlarmAllowed,
                    actionLabel = "去开启",
                    onAction = { openExactAlarmSettings(context) },
                )
            }
            HorizontalDivider(thickness = 0.7.dp, color = palette.outline.copy(alpha = 0.55f))
            PermissionRow(
                icon = Icons.Outlined.BatteryChargingFull,
                title = "后台运行",
                subtitle = if (ignoringBattery) "已忽略电池优化，提醒更稳定" else "受电池优化限制，提醒可能被延迟",
                granted = ignoringBattery,
                actionLabel = "去设置",
                onAction = { requestIgnoreBatteryOptimization(context) },
            )
            Text(
                text = "OPPO / ColorOS 建议同时允许「自启动」和「后台运行」（设置 > 电池 > 应用耗电管理 > 今夜好眠），避免提醒被系统拦截。",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
                modifier = Modifier.padding(top = 2.dp, bottom = 12.dp),
            )
        }

        SectionTitle("外观")
        GlassCard(
            backdrop = backdrop,
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(18.dp),
        ) {
            Text("主题", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ThemeMode.entries.forEach { mode ->
                    val selected = settings.themeMode == mode
                    val background by animateColorAsState(
                        targetValue = if (selected) palette.primary.copy(alpha = 0.20f) else palette.surfaceVariant.copy(alpha = 0.65f),
                        animationSpec = tween(220),
                        label = "theme_bg",
                    )
                    val foreground by animateColorAsState(
                        targetValue = if (selected) palette.primary else palette.textSecondary,
                        animationSpec = tween(220),
                        label = "theme_fg",
                    )
                    val chipShape = RoundedCornerShape(16.dp)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(chipShape)
                            .background(background)
                            .then(if (selected) Modifier.border(1.dp, palette.primary.copy(alpha = 0.45f), chipShape) else Modifier)
                            .clickable { vm.setThemeMode(mode) }
                            .padding(vertical = 11.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = themeLabel(mode),
                            style = MaterialTheme.typography.titleSmall,
                            color = foreground,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        )
                    }
                }
            }
        }

        SectionTitle("数据")
        GlassCard(
            backdrop = backdrop,
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { clearConfirmStep = 1 }
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RowIconBadge(Icons.Outlined.DeleteOutline, tint = palette.error, background = palette.error.copy(alpha = 0.14f))
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text("清除本地数据", style = MaterialTheme.typography.titleSmall, color = palette.error)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "删除全部打卡记录、设置与提醒（需二次确认）",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = palette.textSecondary.copy(alpha = 0.6f),
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        SectionTitle("关于")
        GlassCard(
            backdrop = backdrop,
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RowIconBadge(Icons.Outlined.Info, tint = palette.primary, background = palette.primary.copy(alpha = 0.15f))
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text("今夜好眠", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                    Spacer(Modifier.height(2.dp))
                    Text("版本 ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                }
            }
            HorizontalDivider(thickness = 0.7.dp, color = palette.outline.copy(alpha = 0.55f))
            Text(
                text = "所有数据只保存在这台手机上，不需要账号，也不联网。凌晨 04:00 之前的打卡会记入前一天。",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
                modifier = Modifier.padding(top = 10.dp, bottom = 10.dp),
            )
        }

        Spacer(Modifier.height(24.dp))
    }

    val activeTimeDialog = timeDialog
    if (activeTimeDialog != null) {
        val isBed = activeTimeDialog == ReminderType.BED
        TimePickerDialog(
            title = if (isBed) "上床时间" else "放下手机时间",
            initialHour = if (isBed) settings.bedHour else settings.phoneHour,
            initialMinute = if (isBed) settings.bedMinute else settings.phoneMinute,
            onDismiss = { timeDialog = null },
            onConfirm = { hour, minute ->
                if (isBed) vm.setBedTime(hour, minute) else vm.setPhoneTime(hour, minute)
                timeDialog = null
                onMessage(if (isBed) "上床时间已更新，提醒已重新安排" else "放下手机时间已更新，提醒已重新安排")
            },
        )
    }

    if (clearConfirmStep == 1) {
        AlertDialog(
            onDismissRequest = { clearConfirmStep = 0 },
            containerColor = palette.surface,
            shape = RoundedCornerShape(28.dp),
            title = { Text("清除本地数据", color = palette.textPrimary) },
            text = { Text("这会删除全部打卡记录、历史统计、计划时间与提醒设置，且无法恢复。", color = palette.textSecondary) },
            confirmButton = {
                TextButton(onClick = { clearConfirmStep = 2 }) {
                    Text("继续", color = palette.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { clearConfirmStep = 0 }) {
                    Text("取消", color = palette.textSecondary)
                }
            },
        )
    }
    if (clearConfirmStep == 2) {
        AlertDialog(
            onDismissRequest = { clearConfirmStep = 0 },
            containerColor = palette.surface,
            shape = RoundedCornerShape(28.dp),
            title = { Text("再次确认", color = palette.textPrimary) },
            text = { Text("清除后所有记录和设置都无法找回，确定要清空吗？", color = palette.textSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    clearConfirmStep = 0
                    vm.clearAllData()
                    onMessage("已清除本地数据")
                }) {
                    Text("确认清除", color = palette.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { clearConfirmStep = 0 }) {
                    Text("取消", color = palette.textSecondary)
                }
            },
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    val palette = LocalGoodnightPalette.current
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = palette.textSecondary,
        modifier = Modifier.padding(start = 6.dp, top = 20.dp, bottom = 8.dp),
    )
}

@Composable
private fun RowIconBadge(icon: ImageVector, tint: Color, background: Color) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(background),
        contentAlignment = Alignment.Center,
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(19.dp))
    }
}

@Composable
private fun TimeSettingRow(icon: ImageVector, title: String, time: String, onClick: () -> Unit) {
    val palette = LocalGoodnightPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RowIconBadge(icon, tint = palette.primary, background = palette.primary.copy(alpha = 0.15f))
        Spacer(Modifier.width(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = palette.textPrimary,
            modifier = Modifier.weight(1f),
        )
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(percent = 50))
                .background(palette.primary.copy(alpha = 0.16f))
                .padding(horizontal = 14.dp, vertical = 7.dp),
        ) {
            Text(time, style = MaterialTheme.typography.titleMedium, color = palette.primary)
        }
    }
}

@Composable
private fun ReminderToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    warning: String?,
    onCheckedChange: (Boolean) -> Unit,
) {
    val palette = LocalGoodnightPalette.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RowIconBadge(icon, tint = palette.primary, background = palette.primary.copy(alpha = 0.15f))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
            Spacer(Modifier.height(2.dp))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
            if (warning != null) {
                Spacer(Modifier.height(3.dp))
                Text(warning, style = MaterialTheme.typography.bodySmall, color = palette.error)
            }
        }
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = palette.onPrimary,
                checkedTrackColor = palette.primary,
                checkedBorderColor = Color.Transparent,
                uncheckedThumbColor = palette.textSecondary,
                uncheckedTrackColor = palette.surfaceVariant,
                uncheckedBorderColor = palette.outline,
            ),
        )
    }
}

@Composable
private fun PermissionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    granted: Boolean,
    actionLabel: String,
    onAction: () -> Unit,
) {
    val palette = LocalGoodnightPalette.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RowIconBadge(
            icon = icon,
            tint = if (granted) palette.success else palette.primary,
            background = if (granted) palette.success.copy(alpha = 0.15f) else palette.primary.copy(alpha = 0.15f),
        )
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
            Spacer(Modifier.height(2.dp))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
        }
        Spacer(Modifier.width(8.dp))
        if (granted) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = palette.success,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(3.dp))
                Text("已开启", style = MaterialTheme.typography.labelMedium, color = palette.success)
            }
        } else {
            TextButton(onClick = onAction, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                Text(actionLabel, style = MaterialTheme.typography.labelLarge, color = palette.primary)
            }
        }
    }
}

private fun canScheduleExactAlarms(context: Context): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
        context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()

private fun isIgnoringBatteryOptimizations(context: Context): Boolean {
    val powerManager = context.getSystemService(PowerManager::class.java) ?: return false
    return powerManager.isIgnoringBatteryOptimizations(context.packageName)
}

private fun openNotificationSettings(context: Context) {
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }.onFailure { openAppDetailsSettings(context) }
}

private fun openExactAlarmSettings(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
    val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}"))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }.onFailure { openAppDetailsSettings(context) }
}

@SuppressLint("BatteryLife")
private fun requestIgnoreBatteryOptimization(context: Context) {
    val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${context.packageName}"))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }.onFailure {
        runCatching {
            context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}

private fun openAppDetailsSettings(context: Context) {
    runCatching {
        context.startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}

private fun themeLabel(mode: ThemeMode): String = when (mode) {
    ThemeMode.SYSTEM -> "跟随系统"
    ThemeMode.LIGHT -> "浅色"
    ThemeMode.DARK -> "深色"
}
