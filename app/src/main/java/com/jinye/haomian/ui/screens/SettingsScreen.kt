package com.jinye.haomian.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.content.ClipData
import android.content.ClipboardManager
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
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Autorenew
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Chat
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchColors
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jinye.haomian.BuildConfig
import com.jinye.haomian.data.prefs.ReminderContent
import com.jinye.haomian.data.prefs.ThemeMode
import com.jinye.haomian.data.prefs.UserSettings
import com.jinye.haomian.reminders.NotificationHelper
import com.jinye.haomian.reminders.OemSettings
import com.jinye.haomian.reminders.ReminderMediaImport
import com.jinye.haomian.reminders.ReminderType
import com.jinye.haomian.reminders.SystemIsland
import com.jinye.haomian.ui.AppViewModel
import com.jinye.haomian.ui.components.GlassCard
import com.jinye.haomian.ui.theme.LocalGoodnightPalette
import com.kyant.backdrop.Backdrop
import java.io.File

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
    val islandFacts = SystemIsland.current
    val islandBrand = SystemIsland.currentBrand
    val islandName = SystemIsland.islandName(islandBrand)
    val systemIslandAllowed = remember(refreshTick) { NotificationHelper.canPostPromotedNotifications(context) }
    val systemIslandSupport = SystemIsland.support(islandFacts, systemIslandAllowed)
    val systemIslandUsable = systemIslandSupport != SystemIsland.Support.UNSUPPORTED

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
        if (granted) {
            vm.setNotificationsEnabled(true)
            onMessage("提醒通知已开启")
        } else {
            onMessage("未获得通知权限，可稍后在系统设置中开启")
        }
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

    var contentDialogType by remember { mutableStateOf<ReminderType?>(null) }
    var clearConfirmStep by remember { mutableIntStateOf(0) }

    val reminderWarning = when {
        !settings.notificationsEnabled -> "提醒通知已在「权限与后台」中关闭"
        !notificationGranted -> "通知权限未开启，提醒不会显示"
        !settings.backgroundEnabled -> "后台运行已暂停，到点不会弹出提醒"
        else -> null
    }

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

        SectionTitle("睡前提醒")
        GlassCard(
            backdrop = backdrop,
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
        ) {
            ReminderSettingItem(
                type = ReminderType.BED,
                icon = Icons.Outlined.Notifications,
                title = "上床提醒",
                settings = settings,
                globalWarning = reminderWarning,
                onCheckedChange = { checked ->
                    if (checked) requestEnable(ReminderType.BED) else vm.setReminderEnabled(ReminderType.BED, false)
                },
                onEditContent = { contentDialogType = ReminderType.BED },
            )
            HorizontalDivider(thickness = 0.7.dp, color = palette.outline.copy(alpha = 0.55f))
            ReminderSettingItem(
                type = ReminderType.PHONE_DOWN,
                icon = Icons.Outlined.PhoneAndroid,
                title = "放下手机提醒",
                settings = settings,
                globalWarning = reminderWarning,
                onCheckedChange = { checked ->
                    if (checked) requestEnable(ReminderType.PHONE_DOWN) else vm.setReminderEnabled(ReminderType.PHONE_DOWN, false)
                },
                onEditContent = { contentDialogType = ReminderType.PHONE_DOWN },
            )
            Column(Modifier.padding(top = 4.dp, bottom = 12.dp)) {
                Text(
                    text = "提醒时间跟随首页「今日计划」中的时间，在首页轻点时间即可修改；完成当天对应打卡后，当天不再发送该提醒，第二天自动恢复。",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                )
                if ((settings.bedReminderEnabled || settings.phoneReminderEnabled) &&
                    settings.notificationsEnabled && settings.exactAlarmEnabled && !exactAlarmAllowed
                ) {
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
            CapabilityRow(
                icon = Icons.Outlined.Notifications,
                title = "通知权限",
                subtitle = when {
                    !settings.notificationsEnabled -> "已关闭，到点不会弹出任何提醒"
                    notificationGranted -> "已开启，到点会弹出提醒通知并自动播放提示音频"
                    else -> "尚未允许通知权限，打开开关去授权"
                },
                checked = settings.notificationsEnabled && notificationGranted,
                onCheckedChange = { checked ->
                    if (checked) {
                        vm.setNotificationsEnabled(true)
                        val runtimeGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
                        when {
                            notificationGranted -> onMessage("已开启提醒通知")
                            !runtimeGranted -> permissionRequestLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            else -> {
                                onMessage("请在系统设置中开启「今夜好眠」的通知权限")
                                openNotificationSettings(context)
                            }
                        }
                    } else {
                        vm.setNotificationsEnabled(false)
                        onMessage("已关闭提醒通知，不再弹出任何提醒")
                    }
                },
            )
            HorizontalDivider(thickness = 0.7.dp, color = palette.outline.copy(alpha = 0.55f))
            CapabilityRow(
                icon = Icons.Outlined.Bolt,
                title = "系统灵动岛",
                subtitle = when (systemIslandSupport) {
                    SystemIsland.Support.UNSUPPORTED -> if (islandBrand == SystemIsland.Brand.SAMSUNG) {
                        "当前 One UI 版本不支持实时更新，提醒会通过通知栏和提示音送达"
                    } else {
                        "当前系统（Android ${islandFacts.sdkInt}）不支持实时更新，提醒会通过通知栏和提示音送达"
                    }
                    SystemIsland.Support.SUPPORTED -> if (settings.systemIslandEnabled) {
                        "已开启，提醒会显示在系统灵动岛（$islandName）"
                    } else {
                        "已关闭，提醒改用通知栏显示"
                    }
                    SystemIsland.Support.NEEDS_USER_SWITCH -> if (settings.systemIslandEnabled) {
                        "需要为本应用开启「实时更新」，提醒才能显示在系统灵动岛（$islandName）"
                    } else {
                        "已关闭，提醒改用通知栏显示"
                    }
                },
                checked = systemIslandUsable && settings.systemIslandEnabled && systemIslandAllowed,
                enabled = systemIslandUsable,
                onCheckedChange = { checked ->
                    if (checked) {
                        vm.setSystemIslandEnabled(true)
                        if (systemIslandAllowed) {
                            onMessage("已开启系统灵动岛（$islandName）")
                        } else {
                            onMessage("请在系统设置中为本应用开启「实时更新 / $islandName」")
                            openPromotedNotificationSettings(context, islandBrand)
                        }
                    } else {
                        vm.setSystemIslandEnabled(false)
                        onMessage("已关闭系统灵动岛，提醒改用通知栏显示")
                    }
                },
            )
            HorizontalDivider(thickness = 0.7.dp, color = palette.outline.copy(alpha = 0.55f))
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                CapabilityRow(
                    icon = Icons.Outlined.Alarm,
                    title = "闹钟和提醒",
                    subtitle = when {
                        !settings.exactAlarmEnabled -> "已关闭，提醒可能会延迟几分钟送达"
                        exactAlarmAllowed -> "已开启，提醒会准时送达"
                        else -> "需要允许「闹钟和提醒」才能准时送达"
                    },
                    checked = settings.exactAlarmEnabled && exactAlarmAllowed,
                    onCheckedChange = { checked ->
                        if (checked) {
                            vm.setExactAlarmEnabled(true)
                            if (exactAlarmAllowed) {
                                onMessage("已开启准时提醒")
                            } else {
                                onMessage("请允许「闹钟和提醒」，提醒才能准时送达")
                                openExactAlarmSettings(context)
                            }
                        } else {
                            vm.setExactAlarmEnabled(false)
                            onMessage("已关闭准时提醒，提醒可能会延迟几分钟送达")
                        }
                    },
                )
            }
            HorizontalDivider(thickness = 0.7.dp, color = palette.outline.copy(alpha = 0.55f))
            CapabilityRow(
                icon = Icons.Outlined.BatteryChargingFull,
                title = "后台运行",
                subtitle = when {
                    !settings.backgroundEnabled -> "已关闭，应用不会在后台弹出提醒"
                    ignoringBattery -> "已开启，提醒不会被系统拦截"
                    else -> "需要允许忽略电池优化，提醒才不会被拦截"
                },
                checked = settings.backgroundEnabled && ignoringBattery,
                onCheckedChange = { checked ->
                    if (checked) {
                        vm.setBackgroundEnabled(true)
                        if (ignoringBattery) {
                            onMessage("已开启后台运行")
                        } else {
                            onMessage("请在系统弹窗中允许「今夜好眠」后台运行")
                            requestIgnoreBatteryOptimization(context)
                        }
                    } else {
                        vm.setBackgroundEnabled(false)
                        onMessage("已暂停后台提醒，到点不会弹出提醒")
                    }
                },
            )
            HorizontalDivider(thickness = 0.7.dp, color = palette.outline.copy(alpha = 0.55f))
            SettingsLinkRow(
                icon = Icons.Outlined.Autorenew,
                title = "自启动",
                subtitle = "小米 / 华为 / 荣耀 / vivo / OPPO / 一加 / 真我 / 三星 / 魅族等需允许自启动和后台运行，划掉后台后仍能准时收到提醒；点击前往系统设置",
                onClick = {
                    if (!openAutoStartSettings(context)) {
                        onMessage("未找到自启动设置页，请在系统设置中允许「今夜好眠」自启动")
                    }
                },
            )
            Text(
                text = "以上开关都可以直接在这里开启或关闭，关闭后立即生效；打开时若缺少系统权限，会引导你前往系统设置授权。到点后提醒会以系统灵动岛或通知栏弹出，并自动循环播放自定义提示音频。\n\n" +
                    "系统灵动岛使用 Android 16 及以上系统的「实时更新」标准：OPPO / 一加 / 真我（ColorOS 16+ 流体云，需在系统设置中为本应用开启「实时活动 / 流体云」开关，默认关闭）、小米 / Redmi / POCO（HyperOS 3+ 超级岛）、荣耀（MagicOS 10+ 灵动胶囊）、vivo（OriginOS 6+ 原子岛）、三星（One UI 8.5+ Now Bar）以及原生 Android 16+ 都会显示；Android 15 及以下或未实现实时更新的系统没有第三方灵动岛入口，提醒会以高优先级通知和提示音频送达。\n\n" +
                    "ColorOS 建议同时开启「流体云」（设置 > 通知 > 流体云）、「自启动」和「后台运行」（设置 > 电池 > 应用耗电管理 > 今夜好眠），划掉后台后仍能准时收到提醒；在应用内时，ColorOS 默认不会显示流体云胶囊，提醒会通过通知和提示音送达。小米、华为、荣耀、vivo、三星、魅族等机型同样需要在「自启动」入口允许自启动和后台运行，否则清理后台后可能收不到提醒。",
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
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RowIconBadge(Icons.Outlined.Person, tint = palette.primary, background = palette.primary.copy(alpha = 0.15f))
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text("作者", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                    Spacer(Modifier.height(2.dp))
                    Text("GitHub：$AuthorGitHub", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                }
            }
            HorizontalDivider(thickness = 0.7.dp, color = palette.outline.copy(alpha = 0.55f))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable {
                        val clipboard = context.getSystemService(ClipboardManager::class.java)
                        clipboard?.setPrimaryClip(ClipData.newPlainText("wechat", WeChatId))
                        onMessage("微信号已复制：$WeChatId")
                    }
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RowIconBadge(Icons.Outlined.Chat, tint = palette.success, background = palette.success.copy(alpha = 0.15f))
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text("联系方式", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                    Spacer(Modifier.height(2.dp))
                    Text("微信：$WeChatId", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                }
                Spacer(Modifier.width(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = null,
                        tint = palette.primary,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("复制", style = MaterialTheme.typography.labelLarge, color = palette.primary)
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

    val dialogType = contentDialogType
    if (dialogType != null) {
        ReminderContentDialog(
            type = dialogType,
            initial = dialogType.content(settings),
            vm = vm,
            onDismiss = { contentDialogType = null },
            onMessage = onMessage,
        )
    }

    if (clearConfirmStep == 1) {
        AlertDialog(
            onDismissRequest = { clearConfirmStep = 0 },
            containerColor = palette.surface,
            shape = RoundedCornerShape(28.dp),
            title = { Text("清除本地数据", color = palette.textPrimary) },
            text = { Text("这会删除全部打卡记录、历史统计、计划时间、提醒设置与自定义提示音频，且无法恢复。", color = palette.textSecondary) },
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
private fun goodnightSwitchColors(): SwitchColors {
    val palette = LocalGoodnightPalette.current
    return SwitchDefaults.colors(
        checkedThumbColor = palette.onPrimary,
        checkedTrackColor = palette.primary,
        checkedBorderColor = Color.Transparent,
        uncheckedThumbColor = palette.textSecondary,
        uncheckedTrackColor = palette.surfaceVariant,
        uncheckedBorderColor = palette.outline,
    )
}

@Composable
private fun ReminderSettingItem(
    type: ReminderType,
    icon: ImageVector,
    title: String,
    settings: UserSettings,
    globalWarning: String?,
    onCheckedChange: (Boolean) -> Unit,
    onEditContent: () -> Unit,
) {
    val palette = LocalGoodnightPalette.current
    val context = LocalContext.current
    val enabled = when (type) {
        ReminderType.BED -> settings.bedReminderEnabled
        ReminderType.PHONE_DOWN -> settings.phoneReminderEnabled
    }
    val content = type.content(settings)
    ReminderToggleRow(
        icon = icon,
        title = title,
        subtitle = "每天 ${type.timeLabel(settings)} · ${type.resolveText(context, content)}",
        checked = enabled,
        warning = if (enabled) globalWarning else null,
        onCheckedChange = onCheckedChange,
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onEditContent)
            .padding(start = 50.dp, end = 4.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Outlined.EditNote,
            contentDescription = null,
            tint = palette.primary,
            modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(5.dp))
        Text("自定义内容", style = MaterialTheme.typography.labelLarge, color = palette.primary)
        Spacer(Modifier.width(8.dp))
        Text(
            text = contentSummary(content),
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = palette.textSecondary.copy(alpha = 0.6f),
            modifier = Modifier.size(18.dp),
        )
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
        modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 6.dp),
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
            colors = goodnightSwitchColors(),
        )
    }
}

@Composable
private fun CapabilityRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit,
) {
    val palette = LocalGoodnightPalette.current
    val badgeTint = when {
        !enabled -> palette.textSecondary
        checked -> palette.success
        else -> palette.primary
    }
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RowIconBadge(
            icon = icon,
            tint = badgeTint,
            background = badgeTint.copy(alpha = 0.15f),
        )
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                color = if (enabled) palette.textPrimary else palette.textSecondary,
            )
            Spacer(Modifier.height(2.dp))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
        }
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = checked && enabled,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            colors = goodnightSwitchColors(),
        )
    }
}

@Composable
private fun SettingsLinkRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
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
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
            Spacer(Modifier.height(2.dp))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
        }
        Spacer(Modifier.width(8.dp))
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = palette.textSecondary.copy(alpha = 0.6f),
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun ReminderContentDialog(
    type: ReminderType,
    initial: ReminderContent,
    vm: AppViewModel,
    onDismiss: () -> Unit,
    onMessage: (String) -> Unit,
) {
    val palette = LocalGoodnightPalette.current
    val context = LocalContext.current
    var text by remember { mutableStateOf(initial.text) }
    var audioPath by remember { mutableStateOf(initial.audioPath) }
    var audioName by remember { mutableStateOf(initial.audioName) }
    var importingAudio by remember { mutableStateOf(false) }
    var importError by remember { mutableStateOf<String?>(null) }

    // Closing the dialog always ends a preview started from it (audio + preview notification).
    DisposableEffect(Unit) {
        onDispose { vm.stopReminderPreview(type) }
    }

    fun discardAudio(path: String?) {
        if (path != initial.audioPath) vm.deleteReminderMediaFile(path)
    }

    // The picker opens with */* so every document on the phone is reachable; the import
    // validates the type afterwards instead of hiding files behind a narrow MIME filter.
    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            importingAudio = true
            importError = null
            vm.importReminderMedia(type, uri) { result ->
                importingAudio = false
                when (result) {
                    is ReminderMediaImport.Success -> {
                        discardAudio(audioPath)
                        audioPath = result.media.path
                        audioName = result.media.name
                    }
                    ReminderMediaImport.UnsupportedFormat ->
                        importError = "不支持的文件格式，请选择音频文件（mp3、wav、m4a、aac、flac、ogg 等）"
                    ReminderMediaImport.Failed ->
                        importError = "导入失败，请换一个文件重试"
                }
            }
        }
    }

    val busy = importingAudio

    fun cancel() {
        discardAudio(audioPath)
        onDismiss()
    }

    Dialog(
        onDismissRequest = { cancel() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(32.dp),
            color = palette.surface,
            border = BorderStroke(1.dp, palette.glassBorder),
            modifier = Modifier.padding(horizontal = 20.dp).widthIn(max = 420.dp).fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp),
            ) {
                Text(
                    text = "提醒内容 · ${type.title(context)}",
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.textPrimary,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "自定义文字和音频，到点后以系统灵动岛或通知弹出，并自动播放音频。",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                )
                Spacer(Modifier.height(16.dp))
                Text("提示文字", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = text,
                    onValueChange = { if (it.length <= 60) text = it },
                    placeholder = {
                        Text(
                            text = context.getString(type.messageRes),
                            color = palette.textSecondary.copy(alpha = 0.7f),
                        )
                    },
                    supportingText = {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("留空使用默认文案")
                            Text("${text.length}/60")
                        }
                    },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = palette.textPrimary,
                        unfocusedTextColor = palette.textPrimary,
                        cursorColor = palette.primary,
                        focusedBorderColor = palette.primary,
                        unfocusedBorderColor = palette.outline,
                        focusedContainerColor = palette.surfaceVariant.copy(alpha = 0.5f),
                        unfocusedContainerColor = palette.surfaceVariant.copy(alpha = 0.5f),
                        focusedSupportingTextColor = palette.textSecondary,
                        unfocusedSupportingTextColor = palette.textSecondary,
                        focusedPlaceholderColor = palette.textSecondary.copy(alpha = 0.7f),
                        unfocusedPlaceholderColor = palette.textSecondary.copy(alpha = 0.7f),
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(12.dp))
                MediaPickerRow(
                    icon = Icons.Outlined.MusicNote,
                    title = "提示音频",
                    valueLabel = if (audioPath != null) (audioName ?: "已选择音频") else "未选择",
                    hasFile = audioPath != null,
                    busy = importingAudio,
                    onPick = { audioPicker.launch(arrayOf("*/*")) },
                    onRemove = {
                        discardAudio(audioPath)
                        audioPath = null
                        audioName = null
                    },
                )
                val error = importError
                if (error != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.error,
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "选择文件时可以浏览手机里的全部文档：音频支持 mp3、wav、m4a、aac、flac、ogg 等，其他格式会提示不支持。到点弹出提醒时会立即循环播放音频，最长约 3 分钟，打卡、延迟或关闭提醒后停止；连接耳机（有线、USB、蓝牙）时音频会收进耳机播放，未连接时通过扬声器外放；不添加音频时只提示文字，文字留空时使用默认文案。",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                )
                Spacer(Modifier.height(18.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                        onClick = {
                            vm.previewReminder(
                                type = type,
                                content = ReminderContent(
                                    text = text.trim(),
                                    audioPath = audioPath,
                                    audioName = audioName,
                                ),
                            )
                            onMessage("已发送预览，请查看通知栏或系统灵动岛")
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        Text("预览提醒", color = palette.primary)
                    }
                    Spacer(Modifier.weight(1f))
                    TextButton(
                        onClick = { cancel() },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Text("取消", color = palette.textSecondary)
                    }
                    Spacer(Modifier.width(4.dp))
                    Button(
                        onClick = {
                            vm.saveReminderContent(
                                type = type,
                                content = ReminderContent(
                                    text = text.trim(),
                                    audioPath = audioPath,
                                    audioName = audioName,
                                ),
                            )
                            onMessage("已保存提醒内容")
                            onDismiss()
                        },
                        enabled = !busy,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.primary,
                            contentColor = palette.onPrimary,
                        ),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                    ) {
                        Text("保存")
                    }
                }
            }
        }
    }
}

@Composable
private fun MediaPickerRow(
    icon: ImageVector,
    title: String,
    valueLabel: String,
    hasFile: Boolean,
    busy: Boolean,
    onPick: () -> Unit,
    onRemove: () -> Unit,
) {
    val palette = LocalGoodnightPalette.current
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(palette.surfaceVariant.copy(alpha = 0.5f))
            .border(1.dp, palette.outline.copy(alpha = 0.5f), shape)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RowIconBadge(icon, tint = palette.primary, background = palette.primary.copy(alpha = 0.15f))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
            Spacer(Modifier.height(2.dp))
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(8.dp))
        if (busy) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = palette.primary,
            )
        } else {
            if (hasFile) {
                IconButton(onClick = onRemove, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "移除",
                        tint = palette.textSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Spacer(Modifier.width(2.dp))
            }
            TextButton(
                onClick = onPick,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Text(if (hasFile) "更换" else "选择", style = MaterialTheme.typography.labelLarge, color = palette.primary)
            }
        }
    }
}

private fun contentSummary(content: ReminderContent): String {
    val parts = mutableListOf<String>()
    val custom = content.text.trim()
    parts += if (custom.isEmpty()) "默认文案" else "文字「${custom.take(8)}${if (custom.length > 8) "…" else ""}」"
    if (isMediaFile(content.audioPath)) parts += "音频"
    return parts.joinToString(" · ")
}

private fun isMediaFile(path: String?): Boolean {
    if (path == null) return false
    val file = File(path)
    return file.isFile && file.length() > 0
}

private fun canScheduleExactAlarms(context: Context): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
        context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()

private fun isIgnoringBatteryOptimizations(context: Context): Boolean {
    val powerManager = context.getSystemService(PowerManager::class.java) ?: return false
    return powerManager.isIgnoringBatteryOptimizations(context.packageName)
}

private fun openNotificationSettings(context: Context, highlightKey: String? = null) {
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        if (highlightKey != null) putExtra(SystemIsland.EXTRA_FRAGMENT_ARG_KEY, highlightKey)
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

// OEM ROMs rename or move the auto-start page between releases, so probe the brand's known
// targets in order; the app details page is the final fallback and always resolves.
private fun openAutoStartSettings(context: Context): Boolean {
    val oem = OemSettings.oemOf(Build.MANUFACTURER, Build.BRAND)
    val brandTargets = OemSettings.autoStartTargets(oem).map { target ->
        if (target.className != null) {
            Intent().setClassName(target.packageName, target.className)
        } else {
            Intent(target.action).setPackage(target.packageName)
        }.apply {
            if (target.withAppPackageExtra) putExtra("packageName", context.packageName)
        }
    }
    val candidates = brandTargets +
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
    for (intent in candidates) {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (runCatching { context.startActivity(intent) }.isSuccess) return true
    }
    return false
}

// The promotion-settings action differs across Android builds / OEMs; ColorOS keeps the per-app
// live alert switch on the app's notification page, where the fragment key scrolls to and
// highlights the row. Probe the known actions and fall back to that page.
private fun openPromotedNotificationSettings(context: Context, brand: SystemIsland.Brand) {
    val pkg = context.packageName
    val highlightKey = SystemIsland.promotionSwitchHighlightKey(brand)
    val actions = listOf(
        Settings.ACTION_APP_NOTIFICATION_PROMOTION_SETTINGS,
        "android.settings.MANAGE_APP_PROMOTED_NOTIFICATIONS",
    )
    for (action in actions) {
        val intent = Intent(action, Uri.parse("package:$pkg")).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, pkg)
            if (highlightKey != null) putExtra(SystemIsland.EXTRA_FRAGMENT_ARG_KEY, highlightKey)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { context.startActivity(intent) }.isSuccess) return
    }
    openNotificationSettings(context, highlightKey)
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

private const val WeChatId = "z2172438863"
private const val AuthorGitHub = "aaaluan"

private fun themeLabel(mode: ThemeMode): String = when (mode) {
    ThemeMode.SYSTEM -> "跟随系统"
    ThemeMode.LIGHT -> "浅色"
    ThemeMode.DARK -> "深色"
}
