# 今夜好眠（Goodnight）

一款极简、温暖的睡前习惯打卡 Android App：每晚点一下「我已经上床了」就算打卡成功，再顺手记下「我准备放下手机了」——不监测心率，不追踪睡眠周期，只帮你把睡前节奏慢下来。

- 应用名：今夜好眠
- 包名：`com.jinye.haomian`
- 版本：1.4.0（versionCode 5）
- 适配：Android 8.0（API 26）及以上，targetSdk 37，compileSdk 37（`compileSdkMinor = 2`，使用 Android 17.2 / API 37.2 平台编译），针对 OPPO Reno14 / ColorOS 17（Android 17）优化，并兼容其他品牌 Android 16+ 系统灵动岛（ColorOS 流体云、小米超级岛、荣耀灵动胶囊、vivo 原子岛、三星 Now Bar 与原生 Live Updates）；统一使用系统通知 / 系统灵动岛，不再包含自定义灵动岛；提醒音频走闹钟流并显式路由，连接耳机（有线 / USB / 蓝牙）时收进耳机播放
- 技术栈：Kotlin、Jetpack Compose、Material 3、MVVM、Room、DataStore、Coroutines + Flow、Navigation Compose、AlarmManager
- 液态玻璃：基于开源库 [Kyant0/AndroidLiquidGlass（Backdrop）](https://github.com/Kyant0/AndroidLiquidGlass) 2.0.0：背景渐变作为 backdrop 图层，卡片、按钮、底部导航通过 `drawBackdrop` 实时模糊 + 折射 + 高光；Android 12 以下自动降级为半透明实色表面。
- iOS 版：同一仓库的 [ios/](ios/README.md) 目录提供 SwiftUI 版（iOS 17+，版本 1.0.0），功能与 Android 版对齐（打卡、04:00 睡眠日、连续天数、历史月历、本周统计、自定义文字 / 音频提醒、通知动作按钮、ActivityKit 系统灵动岛 / 实时活动）；已由 GitHub Actions 的 macOS 构建器（Xcode）编译并通过 19 个单元测试、归档未签名 IPA（`.github/workflows/ios.yml`，artifact `Goodnight-unsigned-ipa`）；真机尚未运行验证，构建与免费 Apple ID 自签安装步骤详见 [ios/README.md](ios/README.md)。

## 目录结构

```
E:\Goodnight
├── app\src\main\java\com\jinye\haomian
│   ├── GoodnightApp.kt              Application：创建通知渠道、初始化容器、恢复提醒
│   ├── MainActivity.kt              单 Activity，edge-to-edge，装载 Compose；处理提醒通知 / 闹钟的点击意图（打开并跳到首页，同时关闭提醒）；监听时间/时区变化，回到前台重排提醒
│   ├── data
│   │   ├── AppContainer.kt          依赖容器（Room / DataStore / 调度器 / 提醒媒体存储）
│   │   ├── SleepRepository.kt       打卡、修改、补录、删除（Mutex 串行化，防重复）
│   │   ├── db\                      Room：SleepRecordEntity / SleepRecordDao / AppDatabase
│   │   └── prefs\                   DataStore：计划时间、提醒开关、提醒内容（文字/音频）、系统灵动岛开关、权限开关、主题、首次使用日
│   ├── domain
│   │   ├── SleepDay.kt              04:00 睡眠日分界、日期/时间格式化
│   │   ├── StreakCalculator.kt      连续打卡天数（完成上床打卡即计入）
│   │   └── StatsCalculator.kt       每周统计（打卡成功天数、跨午夜归一化、平均、间隔）
│   ├── reminders
│   │   ├── ReminderType.kt          上床提醒 / 放下手机提醒 的频道、请求码、通知 ID；自定义文字留空时回落默认文案
│   │   ├── ReminderMediaStore.kt    导入音频到应用私有目录 files/reminder_media（按 MIME 与扩展名校验格式）、删除旧文件
│   │   ├── NotificationHelper.kt    唯一通知出口：通知渠道（上床 / 放下手机 / 系统灵动岛常驻渠道 island_live）、权限与实时更新判断、构建统一皮肤样式的提醒通知（Android 16+ 实时更新常驻可提升通知 / 普通高优先级通知、3 个动作按钮、删除意图、预览；三星附加 Now Bar extras、荣耀使用单色位图小图标）
│   │   ├── SystemIsland.kt          各品牌系统灵动岛适配：识别 OPPO / 一加 / 真我、小米 / Redmi / POCO、荣耀、vivo、三星与原生 Android；按系统版本判断是否支持实时更新（Android 16+、三星 One UI 8.5+、小米 HyperOS 3+）；品牌灵动岛名称、ColorOS 流体云开关高亮 key、三星 Now Bar / 荣耀位图图标适配开关，纯逻辑可单测
│   │   ├── ReminderAudioService.kt  短时前台服务（mediaPlayback）：到点立即以 USAGE_ALARM 循环播放自定义音频（最长 3 分钟），自身通知即提醒通知；连接耳机时通过 `setPreferredDevice` 把音频收进耳机；打卡 / 延迟 / 关闭后立即停止
│   │   ├── HeadphoneRouting.kt      耳机输出选择：从当前输出设备中按优先级挑选耳机类设备（有线耳机 / USB 耳机 / USB DAC / BLE / A2DP / 助听器 / SCO），纯逻辑 `pickType` 可单测
│   │   ├── ReminderScheduler.kt     AlarmManager 调度（setAlarmClock 闹钟式精确闹钟 + USE_EXACT_ALARM，降级 setAndAllowWhileIdle）、取消、按睡眠日去重、跳过已完成打卡、贪睡、后台开关；到点先排下一次再弹出
│   │   ├── ReminderAlert.kt         到点决策：有自定义音频 → 启动前台服务即弹通知并播放；否则直接发通知
│   │   ├── ReminderActions.kt       提醒动作：打卡 / 10 分钟后再提醒 / 关闭（关闭时清除当天已发标记）/ 关闭预览
│   │   ├── ReminderReceiver.kt      到点广播：校验 → 弹出提醒 → 安排下一次；同时处理通知上的动作按钮（打卡 / 10 分钟后再提醒 / 关闭 / 关闭预览）
│   │   └── BootReceiver.kt          开机 / 更新时间 / 时区变化后恢复提醒
│   └── ui
│       ├── AppViewModel.kt          单一状态源（today / records / settings / streak / weeklyStats），处理打开首页请求、关闭提醒、预览提醒
│       ├── AppRoot.kt               Scaffold + iOS 风格液态玻璃悬浮胶囊底部导航（首页/历史/统计/设置）；收到首页请求时切回首页
│       ├── Destination.kt           底部导航路由
│       ├── theme\                   配色（暖白/米色/浅咖/夜间深色）、字体、圆角、动态渐变背景
│       ├── components\              GlassCard、glassSurface、TimePickerDialog
│       └── screens\                 HomeScreen / HistoryScreen / StatsScreen / SettingsScreen
├── app\src\test\java\...            单元测试：SleepDayTest / StreakCalculatorTest / StatsCalculatorTest / HeadphoneRoutingTest / SystemIslandTest
├── app\src\debug\AndroidManifest.xml 仅 debug 生效：临时导出提醒/开机接收器便于 adb 测试（release 不受影响）
├── keystore\goodnight-release.jks   发布签名（仅本机保留：keystore、keystore.properties、local.properties 均已被 .gitignore 忽略，不入库）
└── gradle\gradle-wrapper.properties Gradle 9.5.0（腾讯云镜像）
```

## 功能实现说明

### 1. 首页打卡
- 顶部显示当天日期（`12月26日 · 周六`）、随时段变化的问候语（早上好 / 中午好 / 下午好 / 晚上好 / 夜深了）；右上角月亮按钮轻点即可在浅色 / 深色主题间直接切换（图标随当前主题显示月亮 / 太阳，选择会保存，设置页主题同步为浅色或深色）。
- 「连续坚持 N 天」卡片：每天完成上床打卡即算当天打卡成功并计入连续天数（放下手机为可选记录）；今天尚未打卡时不会打断已有连续天数。
- 「今日计划」卡片：显示计划上床时间与计划放下手机时间（默认 22:30 / 22:45），点击任一时间即可用时钟选择器直接修改（保存后自动重排对应提醒）。
- 两个液态玻璃大按钮：「我已经上床了」「我准备放下手机了」。第一次点击直接读取当前手机时间完成打卡，无需填写任何内容；也支持提前打卡。
- 已打卡后按钮变为完成态（绿色对勾 + `已打卡 · HH:mm · 再点取消`）：再点一次按钮本身即取消该项打卡（保留另一项，连续天数与统计实时重算，并重新排上当天尚未到点的对应提醒，可随时再次点击重新打卡）；只有点击右侧「修改」才打开时间选择器修改打卡时间，不会取消打卡。
- 完成上床打卡即视为当天打卡成功，淡入显示「今天辛苦了，晚安。」卡片（只完成上床时副文案为「上床打卡已完成，今天打卡成功，好梦。」，再完成放下手机后变为「今晚的打卡都已完成，好梦。」）；取消上床打卡后卡片随之收起、连续天数重算。
- 打卡日期按 04:00 睡眠日归属：凌晨 04:00 前打卡计入前一天晚上；首页底部注明「完成上床打卡即算当天打卡成功；凌晨 04:00 前的打卡计入前一天」。

### 2. 自定义计划时间
- 在首页「今日计划」卡片中分别设置上床时间、放下手机时间，使用 Material 3 时钟表盘选择器（24 小时制）；设置页不再单独提供计划时间入口，睡前提醒的时间与首页计划保持一致。
- 修改后立即保存到 DataStore，并自动取消旧闹钟、按新时间重排对应提醒；修改计划时间时还会清除当天该提醒的「已发」标记，所以把时间改到更晚（仍在今天）会重新排上今天的提醒。

### 3. 两个完全独立的本地提醒
- 两个通知渠道：`上床提醒`（默认文案「该准备上床啦，今晚早点休息。」）与 `放下手机提醒`（默认文案「放下手机吧，给自己一个安静的夜晚。」），互不影响。
- 独立开关；关闭开关立即取消对应 PendingIntent 闹钟；打开时若没有通知权限会先引导授权。
- 调度使用 `AlarmManager.setAlarmClock`（闹钟式精确闹钟：Doze / 省电模式永不延迟，且系统豁免其广播启动前台服务；可用时附带打开首页的 showIntent，点系统闹钟图标即打开首页），没有精确闹钟权限或应用内「闹钟和提醒」开关关闭时降级为 `setAndAllowWhileIdle`。清单声明 `USE_EXACT_ALARM`（Android 13+ 安装即自动授予、用户不可撤销；Android 12/12L 用 `SCHEDULE_EXACT_ALARM` 并以 `maxSdkVersion="32"` 限定），所以 Android 13+ 上无需手动开启权限即可准点送达。不依赖 App 内定时器；进程被杀、设备重启后由 `BootReceiver`（BOOT_COMPLETED / MY_PACKAGE_REPLACED / TIME_SET / TIMEZONE_CHANGED）与应用启动时恢复。
- 每个闹钟的 PendingIntent 都携带它所属的睡眠日（`reminder_day`）。到点时 `ReminderReceiver` 按该睡眠日校验：若对应打卡已完成，或这一天的该提醒已经发过，则跳过；随后总是按当前时间安排下一次闹钟——「当天已完成 → 自动跳到明天」，「第二天自动恢复」。即使手机时间被大幅调整导致旧闹钟延迟触发，去重与下一次排期也不会错位。
- 到点时的执行顺序：先按当前时间排好下一次闹钟，再弹出提醒（弹出过程用 `runCatching` 包裹），因此即使通知或音频出错，也绝不会导致后续提醒不再出现。
- 到点即弹即播：有自定义提示音频时由 `ReminderAudioService`（短时 `mediaPlayback` 前台服务）在闹钟广播到达后立即循环播放（`USAGE_ALARM`，不依赖点击），它的前台通知就是提醒通知本身；没有自定义音频时直接发一条高优先级通知（带系统提示音）。详见第 6 节。
- 打卡、延迟（10 分钟）或关闭提醒后，立即停止正在播放的音频并撤销对应通知，同时重排该提醒。
- 点「关闭提醒」（或划掉通知，触发 `deleteIntent`）时不打卡也不贪睡，同时清除当天该提醒的「已发」标记：之后重新触发、把计划时间改到更晚的今天或重新打开提醒开关，都会再次正常弹出提醒；打开提醒开关时同样先清除已发标记再重排闹钟。

### 4. 系统灵动岛（Android 16+ 实时更新，兼容各品牌）—— 统一且唯一的灵动岛
- 从 1.2.0 起不再包含任何自定义灵动岛（已整体删除悬浮窗胶囊 `ReminderOverlayService`、锁屏全屏灵动岛 `ReminderIslandActivity` 与 Compose 卡片 `ui/reminder/ReminderIsland`，以及「显示在其他应用上层」「全屏通知」权限和对应设置开关），提醒只走系统通知 / 系统灵动岛。
- 当系统支持实时更新灵动岛（Android 16 及以上，且非三星 One UI 8.0 及更早 / 小米 HyperOS 2 及更早）、用户允许本应用发布「实时更新」（`NotificationManagerCompat.canPostPromotedNotifications()` 为 true）且应用内「系统灵动岛」开关打开、常驻渠道未被禁用时，到点提醒的**同一条通知**直接以实时更新（Live Updates）形式发出：常驻（`ongoing`）、`setRequestPromotedOngoing(true)` 请求提升、`setShortCriticalText(标题)` 作为状态栏胶囊文字、标准 `BigTextStyle`、`contentTitle`、`onlyAlertOnce`、`setShowWhen(false)`，走独立无声低优先级渠道「系统灵动岛提醒」（`island_live`，`IMPORTANCE_LOW`、无声音无振动、无角标），并在清单中声明普通权限 `POST_PROMOTED_NOTIFICATIONS`。满足官方对可提升通知的全部要求（无自定义 RemoteViews、非组摘要、不着色、有标题、渠道高于 `IMPORTANCE_MIN`）。
- ColorOS 16+ 的「流体云」完整实现了这套 API：系统状态栏胶囊与锁屏 / 通知栏实时卡片由系统绘制；通知标题为「上床提醒 / 放下手机提醒」，正文为自定义文字（留空用默认文案），并带三个动作按钮「我已上床 / 我放下手机了」（写入打卡）、「10 分钟后再提醒」（贪睡）与「关闭提醒」（不打卡，清除已发标记），由 `ReminderReceiver` 的 `ACTION_CHECK_IN` / `ACTION_SNOOZE` / `ACTION_DISMISS` 处理；用户划掉通知时由 `setDeleteIntent`（`ACTION_DISMISS`）同步清除已发标记。胶囊颜色使用应用主色（浅色 `#FFB08968` / 深色 `#FFDDBE9F`，`setColor`），小图标为月亮 `ic_stat_moon`，大图标为应用启动图标，形成与应用一致的皮肤。
- 点通知（或展开后的灵动岛卡片）即打开应用并**直接回到首页**（`MainActivity.reminderIntent` → `EXTRA_OPEN_HOME` → `AppViewModel.requestHome()` → `AppRoot` 导航到首页），同时关闭该提醒（清除已发标记、撤销通知、停止音频）。
- 生效条件不满足（Android 15 及以下，或三星 One UI 8.0 及更早、小米 HyperOS 2 及更早等没有实时更新入口的系统，或系统未允许实时更新，或开关关闭）时，自动降级为对应提醒渠道（`bed_reminder` / `phone_reminder`，`IMPORTANCE_HIGH`）的普通高优先级通知——同一套皮肤与内容、同一组动作按钮、同样点按打开首页，因此不会漏提醒。
- **多品牌兼容（1.4.0）**：Android 16+ 的「实时更新」是唯一对未申请厂商白名单的个人应用可用的跨品牌灵动岛通道；各品牌私有通道（小米焦点通知 / 超级岛 `miui.focus.param`、vivo 原子通知、荣耀灵动胶囊 API、OPPO 流体云专用通道）都需要企业资质、白名单或商务审批（华为实况窗仅 HarmonyOS NEXT），无法在个人应用中使用。`SystemIsland` 识别当前品牌并做对应适配：
  - **OPPO / 一加 / 真我（ColorOS 16+ 流体云）**：每应用的「实时活动 / 流体云」开关默认关闭，`canPostPromotedNotifications()` 为 false；设置页「系统灵动岛」开关会提示并跳转系统设置，ColorOS 通知页额外携带 `:settings:fragment_args_key = "shown_as_live_alert_enable_key"` 直接定位并高亮该开关。
  - **小米 / Redmi / POCO（HyperOS 3+ 超级岛）**：普通 promoted 常驻通知即可上岛（岛上显示小图标 + `shortCriticalText`，本应用已设置提醒标题）；HyperOS 2 及更早没有实时更新入口，判定为不支持。`miui.focus.param` 需要小米 APP_ID + 签名鉴权，未申请时系统按普通 promoted 通知处理，因此不附加。
  - **荣耀（MagicOS 10+ 灵动胶囊）**：普通 promoted 通知即可上岛，无需开关；但荣耀岛上非位图小图标会被画成灰色，所以荣耀机型上实时更新通知的小图标改用 24dp 单色位图（月亮矢量按通知强调色 `#FFB08968` 着色绘制并缓存），在状态栏 / 岛上保持应用配色。
  - **vivo（OriginOS 6+ 原子岛）**：普通 promoted 通知即可上岛；vivo 的 SuperX 私有 extras 只用于让岛自己走秒倒计时，本应用是静态提醒不需要，因此不附加。
  - **三星（One UI 8.5+ Now Bar）**：One UI 8.5（Android 16 QPR2）起普通 promoted 通知默认不上岛；实时更新通知额外附带 `android.ongoingActivityNoti.automation = true` 与 `android.ongoingActivityNoti.automationPackage = 包名` 两个 extras 打开 Now Bar（不加 `android.ongoingActivityNoti.style`，它会抵消该绕过）。One UI 8.0 及更早（含止步 8.0 的 S22 / Z Fold4 等）系统不提升任何通知，判定为不支持并直接走通知栏 + 提示音。三星上应用在前台时 Now Bar 条目处于 Pending 状态，回到桌面后才显示，属系统行为。
  - **原生 Android 16+ / Pixel 等**：标准实时更新即可，无需额外处理。
- 关于「应用内不弹胶囊」：ColorOS 默认在来源应用处于前台时不显示流体云胶囊（系统策略，第三方应用无法绕过；参考 ColorOS 增强模块中「前台应用内保留流体云胶囊」这类需额外授权的选项）。因此在应用内到点时，提醒会以**通知 + 立即自动播放提示音频**的方式准时送达，离开应用后即恢复为流体云胶囊 / 通知。OPPO Reno14（ColorOS 17）与其他品牌真机上的灵动岛表现待实测。

### 5. 自定义提醒内容（文字 / 音频）
- 设置页「睡前提醒」每项下方有「自定义内容」入口，可为上床提醒、放下手机提醒分别设置：
  - **提示文字**：最多 60 字；留空时使用默认文案。规则：不添加音频时只提示文字；文字也没填时提示默认内容（默认文案）。
  - **提示音频**：通过系统文件选择器（SAF）选择，选择器以 `*/*` 打开，可以浏览手机里的**全部文档**（不被 `audio/*` 过滤隐藏）；选择后按 MIME 类型与扩展名校验格式（音频支持 mp3、wav、m4a、aac、ogg、oga、opus、flac、amr、awb、mid、midi、mka 等），选错格式会提示「不支持的文件格式，请选择音频文件（mp3、wav、m4a、aac、flac、ogg 等）」，读取失败会提示「导入失败，请换一个文件重试」。导入到应用私有目录 `files/reminder_media/`，到点后**立即循环播放**（无需任何点击），最长约 3 分钟，打卡、延迟或关闭提醒后立即停止。**连接耳机（有线 / USB / 蓝牙）时音频会收进耳机播放**（见第 6 节），未连接时通过扬声器外放；对话框底部提示文案也写明了这一点。
- 对话框底部「预览提醒」会立即发送一条带「（预览）」标题的真实通知（走当前生效的通知 / 系统灵动岛路径）并播放草稿音频（未保存也生效，不写打卡记录、不排闹钟）；关闭预览可通过通知上的「关闭预览」按钮，或直接关闭对话框（`DisposableEffect` 自动撤销预览通知并停止预览音频），不会改动任何真实提醒状态。
- 保存时写入 DataStore，并自动删除被替换或移除的旧音频文件；更换选择时未保存的草稿文件也会被清理。清除本地数据时一并删除全部音频文件。
- 无音频时只发普通通知（不启动前台服务、不播放自定义音频，通知渠道自带系统提示音），Notification 上不显示静音；有音频时通知静音（`setSilent(true)`，仅前台服务通知）+ 音频服务负责出声，避免双重提示音。

### 6. 提醒送达机制：即弹即播、杀后台也准时、点开回首页
- **即弹即播**：有自定义音频时，到点后 `ReminderAlert.deliver` 启动 `ReminderAudioService`（`foregroundServiceType=mediaPlayback`）：在 `startForeground` 的同一步把提醒通知作为前台服务通知发出（Android 16+ 时即上述可提升的实时更新通知），并立即创建 `MediaPlayer`（`USAGE_ALARM` + `CONTENT_TYPE_MUSIC`、`PARTIAL_WAKE_LOCK`、`isLooping=true`）开始循环播放——不需要展开、不需要点击任何地方。启动失败（如极端情况下禁止后台前台服务）自动回落为直接发通知；没有可播放的音频文件也会回落为发通知。最迟 180 秒后自动停止播放并用 `STOP_FOREGROUND_DETACH` 停止前台服务（通知保留，可继续点按操作或划掉）；`onDestroy` 时兜底移除前台通知。模拟器实测：闹钟 15:15:00 触发，同秒 `ReminderAudioService isForeground=true foregroundId=2001 types=0x2`，`dumpsys audio` 中 `MediaPlayer state:started usage=USAGE_ALARM`。
- **杀后台也准时**：借助 `setAlarmClock` 精确闹钟（Doze 不延迟）+ `USE_EXACT_ALARM`（安装即授予）+ 系统对闹钟广播的 10 秒临时放行（`ALARM_MANAGER_ALARM_CLOCK`），即使进程已被划掉（`am kill` 后 `pidof` 为空），到点系统仍会拉起进程投递 `ReminderReceiver` → 立即启动前台服务弹通知 + 播放音频。实测日志：`Start proc ... for broadcast ReminderReceiver`、`Background started FGS: Allowed ... code:ALARM_MANAGER_ALARM_CLOCK`，冷启动到音频开始约 1 秒。ColorOS 会额外限制「自启动」与后台耗电，设置页新增「自启动」行（`SettingsLinkRow`，点击依次尝试 ColorOS 自启动管理页 `com.coloros.safecenter` / `com.oppo.safe` 的已知组件，找不到时回落到系统「应用信息」页），并在底部说明中给出「流体云」「自启动」「后台运行」的设置路径。
- **点开回首页**：通知的 `contentIntent` 指向 `MainActivity.reminderIntent`（携带 `EXTRA_OPEN_HOME` + `EXTRA_REMINDER_TAP` + 提醒类型；`onNewIntent` / 首次 `onCreate` 均处理）。无论应用当时停在哪个页面或在后台，点击后都会切回底部导航的「首页」，并通过 `EXTRA_REMINDER_TAP` 关闭该提醒（清除已发标记、撤销通知、停止音频并重排闹钟）；预览通知则只关闭预览。
- **动作按钮**：普通提醒 3 个——「我已上床 / 我放下手机了」（写入当前时间打卡并顺延闹钟）、「10 分钟后再提醒」（清已发标记 + 排 10 分钟后的精确闹钟，贪睡状态持久化）、「关闭提醒」（清已发标记）；预览通知 1 个——「关闭预览」。
- **Android 17（API 37）后台音频限制**：官方要求 targetSdk 37 应用在后台启动音频类前台服务需具备 while-in-use 能力，除非应用拥有精确闹钟权限且播放 `USAGE_ALARM` 音频流——本应用的「已授予精确闹钟 + `USAGE_ALARM`」正好落在该豁免内，因此到点从后台启动 `mediaPlayback` 前台服务播放闹钟音频在 Android 17 上依然合法。
- **戴耳机时收进耳机（1.3.0）**：提醒音频必须继续走 `USAGE_ALARM`（Android 17 后台播放豁免 + 闹钟音量语义），而系统默认会把闹钟流固定送到扬声器，即使插着 / 连着耳机也会外放。因此 `ReminderAudioService.startPlayback` 在 `setDataSource` 之后、`prepare()` 之前调用 `AudioManager.getDevices(GET_DEVICES_OUTPUTS)` 列出当前输出设备，由 `HeadphoneRouting.pickDevice` 按优先级挑出耳机类设备（带麦有线耳机 `WIRED_HEADSET` → 有线耳机 `WIRED_HEADPHONES` → USB 耳机 `USB_HEADSET` → USB 音频设备 / DAC `USB_DEVICE` → LE Audio 耳机 `BLE_HEADSET` → 蓝牙 A2DP → 助听器 `HEARING_AID` / `BLE_HEARING_AID` → 蓝牙 SCO），再调用 `MediaPlayer.setPreferredDevice(device)`。MediaPlayer 实现 `AudioRouting`：系统 MediaPlayerService 把它转成音频输出轨道（AudioTrack）的 `setOutputDevice(deviceId)`，AudioPolicyManager 对该轨道优先使用显式指定的设备（覆盖闹钟策略默认的扬声器），并且该偏好会在轨道创建时随 `AudioOutput.updateTrack()` 一起生效，所以调用时机选在 `prepare()` 之前。没有连接耳机、或 `setPreferredDevice` 返回 false 时保持原有行为（闹钟流默认路由 = 扬声器外放）。用 logcat 标签 `ReminderAudio` 可看到选择结果：有耳机时为 `prefer output type=… id=… accepted=…`，没有耳机时为 `no headphone output; default routing`。该路由不需要任何新权限（只读设备类型，不读蓝牙名称 / 地址）。

### 7. 历史记录（日历）
- 以月历形式展示，周一为一周起始，顶部显示月份与本月摘要（如「打卡成功 1 天 · 部分 1 天」或「这个月还没有打卡记录」）。
- 月份可通过左右箭头切换（切换带滑动淡入动画，范围从首次使用/最早记录所在月份到当前月份），浏览历史月份时底部出现「回到本月」快捷按钮。
- 日期状态：打卡成功（完成了上床打卡）为实心圆、部分（只记录了放下手机）为浅色描边圆、未打卡为普通数字、未来日期淡显不可点、今天带圆环；底部有图例说明。
- 轻点任意过去或今天的日期，以弹窗展示当天详情：日期与周几、状态标签（完整打卡 / 打卡成功 / 部分打卡 / 未打卡）、上床时间和放下手机时间；点击时间即可修改或补录（填了上床时间即算打卡成功并计入连续天数）、清除某一项或删除整条记录（删除有二次确认）。修改后立即重算连续天数与本周统计，并重排提醒。

### 8. 连续打卡
- 每天只要完成了上床打卡就算打卡成功，计入连续天数；放下手机只是可选的补充记录，不影响当天是否成功。
- 同一天只计一次；中断后从最近连续段重新计算。
- 非惩罚式：如果今天还没完成上床打卡，连续天数按「截至昨天」计算，今天完成上床打卡后自动延续。
- 任何历史修改 / 补录 / 删除都会基于 Room 的 Flow 实时重新计算。

### 9. 每周统计
- 周一为一周起点，只统计本周一至今天。
- 周历条：一～日圆点显示打卡成功（对勾）/ 部分（浅色圆 + 圆点，仅记录了放下手机）/ 未打卡 / 未来（淡显），今天有描边。
- 四张统计卡片：本周打卡成功天数（完成上床打卡的天数）、平均上床时间、平均放下手机时间、上床到放下手机的平均间隔。
- 时间平均做了跨午夜归一化：小于 12:00 的时间先加 24 小时（如 00:10 → 1450），因此 22:30 与 00:30 的平均是 23:30，而不是 11:30。
- 简单柱状图展示周一至周日每天「上床 → 放下手机」的间隔分钟数（无数据的日子显示短横线）。

### 10. 设置页与底部导航
- 底部导航为居中的 iOS 风格液态玻璃悬浮胶囊：四个入口（首页 / 历史 / 统计 / 设置）均为图标 + 文字，选中项有独立的胶囊高亮滑片（弹簧动画在各项间滑动）、图标弹跳放大与配色过渡，胶囊带模糊、折射与柔和阴影。
- 睡前提醒：每项为「开关 + 当前时间与提示文案（自定义文字或默认文案）+ 红字警告（通知 / 后台被关闭时提醒）+ 自定义内容入口（显示文字摘要与音频标记）」，备注说明提醒时间跟随首页「今日计划」。
- 「权限与后台」四个开关（通知权限、系统灵动岛、闹钟和提醒、后台运行）与「自启动」跳转行都支持在应用内直接开启和关闭，关闭立即生效、打开缺少系统权限时自动引导授权，从系统设置返回（ON_RESUME）自动刷新系统权限状态；「系统灵动岛」行在所有系统上都会显示，不支持的机型显示为灰色关闭态并说明原因：
  - 通知权限（总开关）：开启时副标题「已开启，到点会弹出提醒通知并自动播放提示音频」；关闭后到点不弹灵动岛也不发通知（闹钟保留），提示「已关闭提醒通知，不再弹出任何提醒」；打开时若无通知权限则请求授权或跳系统设置。
  - 系统灵动岛（默认开，按品牌显示灵动岛名称）：已开启 / 需要开启时副标题为「已开启，提醒会显示在系统灵动岛（流体云 / 超级岛 / 灵动胶囊 / 原子岛 / Now Bar / 实时更新）」或「需要为本应用开启「实时更新」，提醒才能显示在系统灵动岛（…）」；打开时若系统尚未允许本应用发布实时更新，会提示「请在系统设置中为本应用开启「实时更新 / …」」并跳转系统实时更新设置页（依次尝试 `Settings.ACTION_APP_NOTIFICATION_PROMOTION_SETTINGS`、`android.settings.MANAGE_APP_PROMOTED_NOTIFICATIONS`，ColorOS 额外携带 `:settings:fragment_args_key = "shown_as_live_alert_enable_key"` 高亮开关，找不到页面时回落到带同样高亮的应用通知设置页）；关闭时提示「已关闭系统灵动岛，提醒改用通知栏显示」。不支持实时更新时该行禁用并显示「当前系统（Android N）不支持实时更新，提醒会通过通知栏和提示音送达」（三星 One UI 8.0 及更早显示「当前 One UI 版本不支持实时更新…」）。
  - 闹钟和提醒：关闭后立即改用非精确闹钟（可能延迟几分钟到 1 小时）；打开时若未允许则跳转系统「闹钟和提醒」页（Android 13+ 因 `USE_EXACT_ALARM` 安装即授予，默认已开启）。
  - 后台运行：打开时若未忽略电池优化则弹出系统「要允许应用一直在后台运行吗？」弹窗；关闭后立即取消全部闹钟、贪睡失效，到点不会弹出提醒。
  - 自启动（链接行，无开关）：说明「OPPO / 一加 / 真我 / 小米 / vivo 等需允许自启动和后台运行，划掉后台后仍能准时收到提醒；点击前往系统设置」，点击依次尝试 ColorOS 自启动管理页（`com.coloros.safecenter`、`com.oppo.safe` 的已知组件），都不可用时回落到系统「应用信息」页；均失败时提示「未找到自启动设置页，请在系统设置中允许「今夜好眠」自启动」。
  - 底部注明：以上开关可直接开启或关闭、缺权限时引导授权；到点后提醒以系统灵动岛或通知栏弹出并自动循环播放自定义提示音频；系统灵动岛使用 Android 16+「实时更新」标准，列出 OPPO / 一加 / 真我（ColorOS 16+ 流体云，每应用开关默认关闭需手动开启）、小米 / Redmi / POCO（HyperOS 3+ 超级岛）、荣耀（MagicOS 10+ 灵动胶囊）、vivo（OriginOS 6+ 原子岛）、三星（One UI 8.5+ Now Bar）与原生 Android 16+，并说明 Android 15 及以下或未实现实时更新的系统没有第三方灵动岛入口、提醒以高优先级通知和提示音频送达；同时保留 ColorOS 的「流体云」「自启动」「后台运行」建议与「在应用内时，ColorOS 默认不会显示流体云胶囊，提醒会通过通知和提示音送达」的如实说明。
  - 已移除的旧设置项：「灵动岛悬浮提醒」「锁屏全屏提醒」开关及相关悬浮窗 / 全屏通知授权跳转随自定义灵动岛一并删除。
- 主题切换：跟随系统 / 浅色 / 深色（暖白米色浅咖 / 柔和深色夜间主题）；首页右上角月亮按钮可一键在浅色与深色之间直接切换，与设置页双向同步。
- 清除本地数据：两次确认弹窗后清空 Room、DataStore、已发提醒与贪睡状态、自定义提醒音频文件与所有闹钟。
- 关于：应用名与版本号（来自 BuildConfig）、作者（GitHub：aaaluan）、联系方式（微信：z2172438863，轻点整行即可复制微信号并弹出提示）。

### 11. 跨午夜与时区
- 统一由 `SleepDay` 处理：`of(epochMillis, zone)` 将 00:00–03:59 归入前一天；`instantFor(day, time, zone)` 把 04:00 之前的时间落到次日凌晨；历史编辑、补录、统计、提醒全部复用同一套换算。
- 提醒时间使用 `ZonedDateTime` 计算，夏令时 / 时区变化由系统时区数据库处理；`TIME_SET` / `TIMEZONE_CHANGED` 广播触发后台重排；前台运行时 `MainActivity` 动态监听 `TIME_CHANGED` / `TIMEZONE_CHANGED` / `DATE_CHANGED`，手动改时间后首页睡眠日立即刷新，不必等下一分钟。

### 12. 数据与隐私
- 所有数据仅保存在本机（Room 数据库 `goodnight.db` + DataStore `user_settings` + 自定义提醒音频 `files/reminder_media/`），无账号、无登录、无服务器、无广告、无第三方统计 SDK。
- 权限共 9 项：`POST_NOTIFICATIONS`（通知）、`POST_PROMOTED_NOTIFICATIONS`（Android 16+ 系统灵动岛 / 实时更新，普通权限、不弹窗）、`USE_EXACT_ALARM`（Android 13+ 安装即授予的精确闹钟，用于准点提醒）、`SCHEDULE_EXACT_ALARM`（仅 `maxSdkVersion="32"`，Android 12/12L 上的精确闹钟）、`RECEIVE_BOOT_COMPLETED`（重启恢复提醒）、`REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`（后台稳定）、`FOREGROUND_SERVICE` 与 `FOREGROUND_SERVICE_MEDIA_PLAYBACK`（到点播放提示音频的前台服务）、`WAKE_LOCK`（熄屏播放音频时保持唤醒）。已不再声明 `SYSTEM_ALERT_WINDOW`（悬浮窗）与 `USE_FULL_SCREEN_INTENT`（全屏通知）。

## 构建方式

```bash
# 命令行（Git Bash）
cd /e/Goodnight
JAVA_HOME="/e/Android Studio APP/jbr" GRADLE_USER_HOME=E:/AndroidDev/gradle-home \
  /e/AndroidDev/gradle-9.5.0/bin/gradle :app:assembleDebug
JAVA_HOME="/e/Android Studio APP/jbr" GRADLE_USER_HOME=E:/AndroidDev/gradle-home \
  /e/AndroidDev/gradle-9.5.0/bin/gradle :app:assembleRelease
```

或直接用 Android Studio 2026.1.2 打开 `E:\Goodnight` 运行。构建环境：AGP 9.3.3（内置 Kotlin 2.2.10）、Gradle 9.5.0、JDK 21（Studio 自带 JBR）、KSP 2.2.10-2.0.2、Android SDK Platform 37.2（`android-37.2`）、Build-Tools 37.0.0。Compose 1.13.1 等依赖要求编译平台不低于 API 37.1，因此 `app/build.gradle.kts` 中设置了 `compileSdkMinor = 2`。

单元测试：`gradle :app:testDebugUnitTest`（报告在 `app\build\reports\tests\testDebugUnitTest\`）。

产物：
- `app\build\outputs\apk\debug\app-debug.apk`（约 22 MB，含 debug 签名与测试用导出接收器）
- `app\build\outputs\apk\release\app-release.apk`（约 1.7 MB，已用 `keystore\goodnight-release.jks` 签名并通过 R8 压缩/资源裁剪，`apksigner verify` 通过 v2 签名校验）

> 发布签名口令保存在 `keystore.properties` 中；若要对外分发，请换成你自己的 keystore 并妥善保管。
>
> 仓库不含 `keystore\`、`keystore.properties` 与 `local.properties`：克隆后用 Android Studio 打开会自动生成本地 `local.properties`；缺少 `keystore.properties` 时 release 构建会自动跳过签名（仍可正常打包），配置自己的 keystore 并创建 `keystore.properties`（`storeFile` / `storePassword` / `keyAlias` / `keyPassword`）即可签名发布。

## 测试结果

### 单元测试（`gradle :app:testDebugUnitTest`，42 项全部通过）
- `SleepDayTest`（5 项）：04:00 睡眠日分界、凌晨时间归属前一天、`instantFor` 把凌晨时间落到次日、日期格式化/解析往返等。
- `StreakCalculatorTest`（8 项）：只有完成上床打卡的日期才进入成功集合、同一天不重复计入、中断后重算、今天未完成时不打断连续天数等。
- `StatsCalculatorTest`（8 项）：本周范围（周一起）、跨午夜时间平均（22:30 与 00:30 平均为 23:30）、只完成上床打卡即算打卡成功、只记录放下手机不算成功、删除放下手机保留成功仅少间隔、删除上床减少成功天数、间隔下限为 0、只统计本周等。
- `HeadphoneRoutingTest`（8 项，1.3.0 新增）：只有扬声器 / 空列表返回 null（走默认路由）、有线耳机优先于扬声器、无有线时选蓝牙 A2DP、有线耳机优先于 USB 与蓝牙、USB 耳机 / USB DAC 作为有线替代、BLE 耳机优先于 A2DP、SCO 兜底。
- `SystemIslandTest`（13 项，1.4.0 新增）：OPPO / 一加 / 真我、小米 / Redmi / POCO（大小写不敏感）、荣耀 / vivo / 三星 / 其他品牌识别；Android 16 以下所有品牌均不支持；原生 Android 16 由 `canPostPromotedNotifications()` 决定 SUPPORTED / NEEDS_USER_SWITCH；ColorOS 在未允许前为 NEEDS_USER_SWITCH；三星 One UI 8.0 永不提升、8.5 / 9.0 可提升、版本号缺失时交给平台判断；小米 HyperOS 2 无灵动岛、HyperOS 3 可提升；各品牌灵动岛名称；Only-on brand 适配项（三星 Now Bar extras、荣耀位图小图标、ColorOS 高亮 key）。

### 模拟器实测（MuMu 模拟器，Android 15 / API 35，900×1600 竖屏）
> 手边没有 OPPO Reno14 / ColorOS 17 真机，以下均为在模拟器上实际点击、查看界面与 `dumpsys alarm / notification` 核对的结果；release 包也单独安装复测了主流程与权限流程。

| 场景 | 结果 |
| --- | --- |
| 首页右上角月亮按钮：浅色 → 深色（图标变为太阳、界面切换为夜间主题）→ 再点回浅色；DataStore 记录 `theme_mode=LIGHT`，设置页主题同步选中「浅色」，强行停止后重启保持 | 通过 |
| 首次启动：首页日期、问候语、今日计划 22:30 / 22:45、连续坚持 0 天、两个打卡按钮 | 通过 |
| 点击「今日计划」里的计划上床时间 → 弹出「计划上床时间」时钟选择器（当前 22:30）→ 改为 23:15 → 首页立即显示 23:15 并提示「上床时间已更新，提醒已重新安排」，设置页同步为 23:15，已开启的上床闹钟重排为当天 23:15 精确闹钟 | 通过 |
| 点击计划放下手机时间 → 弹出「计划放下手机时间」选择器 → 改为 23:20 → 首页与设置同步为 23:20（提示「放下手机时间已更新，提醒已重新安排」）；再次从首页把上床改为 23:45 → 只有上床闹钟变为 23:45，放下手机闹钟仍为 23:20 | 通过 |
| 上床按钮第一次点击 → 直接读取当前时间完成打卡（`已打卡 · 16:21 · 再点取消`），上床闹钟顺延到次日 23:45 | 通过 |
| 再次点击已打卡卡片本身 → 取消上床打卡（提示「已取消上床打卡」），回到未打卡态、不弹时间选择器，当天 23:45 的上床闹钟重新排上；再次点击可重新打卡 | 通过 |
| 上床、放下手机都打卡 → 连续坚持 1 天、出现「今天辛苦了，晚安。」卡片；点击已打卡卡片的「修改」→ 弹出「修改上床时间 / 修改放下手机时间」选择器（取消后仍保持已打卡）；把放下手机时间改为 22:00 → 卡片显示 `已打卡 · 22:00 · 再点取消`，仍为完整打卡 | 通过 |
| 再次点击已打卡的放下手机卡片 → 仅该项回到未打卡（上床 16:21 保留），「今天辛苦了，晚安。」收起、连续天数变 0，历史页显示「部分 上床 16:21 / 放下 —」，放下手机闹钟重新排回当天 23:20；重启应用后数据与浅色计划时间保持 | 通过 |
| 放下手机打卡 → 连续坚持 1 天，出现「今天辛苦了，晚安。」卡片 | 通过 |
| 用时间选择器修改错误时间 → 首页、历史、统计立即同步 | 通过 |
| 提前打卡、只完成一项（部分完成）时首页与历史的状态显示 | 通过 |
| 历史记录：修改、补录（只补上床 22:30 → 变为完整）、清除单侧时间 | 通过 |
| 历史记录：删除 → 二次确认 → 当天变为未打卡，连续天数与统计重算 | 通过 |
| 每周统计：周历条、完整打卡天数、平均上床/放下手机时间、平均间隔、柱状图随打卡与修改实时更新；跨周边界（12月28日–1月3日）显示正确 | 通过 |
| 把计划上床时间改为 14:45 → 提示「上床时间已更新，提醒已重新安排」，闹钟变为当天 14:45:00 精确闹钟 | 通过 |
| 真实到点闹钟（14:45）→ 弹出通知「该准备上床啦，今晚早点休息。」，下一次闹钟自动排到次日 14:45 | 通过 |
| 打卡后当天该提醒不再发（到点广播/显式广播均不通知），已发通知随打卡自动消失 | 通过 |
| 两个提醒独立开关：同时开启 → 两个独立闹钟；关掉上床提醒 → 只剩放下手机闹钟；再开 → 恢复两个 | 通过 |
| 没有通知权限时打开开关 → 弹出系统授权弹窗；拒绝 → 开关回退并提示「未获得通知权限，提醒暂时无法生效」；允许 → 正常调度 | 通过 |
| 精确闹钟未允许 → 开关下方红字提示与「去开启」入口，闹钟降级为非精确（窗口 +1h）；在系统页开启后返回 → 状态变为「已开启」，已有闹钟自动升级为精确（无需其他操作） | 通过 |
| 同一天同一类型提醒重复触发 → 只保留一条通知，不重复响铃 | 通过 |
| 强行停止后重新打开 → 打卡记录与计划时间保留，两个闹钟重新排上 | 通过 |
| 跨天（设备日期从 12-26 改到 12-27）→ 首页日期/问候切换、按钮重置；连续仍为 1 天；历史出现「昨天 / 今天」；当天两项完成后连续变为 2 天 | 通过 |
| 跨午夜：12-28 01:30 仍归属 12-27（首页仍是 12月27日，打卡状态与连续不变）；12-28 04:01 归属 12-28（新的一天，按钮重置） | 通过 |
| 时钟大幅跳变：旧睡眠日（12-29）的闹钟在 12-30 补触发 → 按原睡眠日去重、发通知，下一次正确排到 12-30 22:30（不会错跳到 12-31） | 通过 |
| 12-30 上床打卡后，对 12-30 的提醒广播 → 不再通知 | 通过 |
| 前台手动改系统时间 → 首页日期 2 秒内即时刷新（不用等下一分钟） | 通过 |
| 应用被强行停止后触发 `BootReceiver`（当时 23:05，已过 22:30）→ 闹钟排到次日 22:30 精确闹钟，无残留通知 | 通过 |
| 深色主题（首页、统计、设置）显示正常，可切回「跟随系统」 | 通过 |
| 清除本地数据：第一次弹窗 → 「继续」 → 第二次「再次确认」→「确认清除」→ 提示「已清除本地数据」；设置恢复 22:30 / 22:45、开关关闭，闹钟 0 个、通知 0 条、数据库 0 行、已发状态清空 | 通过 |
| Release 包（R8 压缩、v2 签名）全新安装：首页渲染正常；开提醒弹出通知授权 → 允许 → 降级非精确闹钟 → 去开启精确闹钟返回后升级为精确；两次打卡 → 连续 1 天；历史、统计渲染正常 | 通过 |
| Release 包新功能复测：右上角月亮按钮切换深 / 浅色；首页把计划上床 22:30 改为 22:00 → 已开启的精确闹钟由 22:30 重排为当天 22:00；点击打卡 → 闹钟顺延到次日 22:00 → 再点卡片取消 → 闹钟排回当天 22:00（提示「已取消上床打卡」）；点「修改」正常弹出修改时间选择器，取消后仍保持已打卡 | 通过 |
| 历史记录改为日历：月历正确排布（2026-12-01 为周二、周一起始）、今天 26 日带圆环、未来日期淡显；点击未来日期无反应 | 通过 |
| 日历月份切换：点击上 / 下月箭头带滑动淡入切换到 2026-11、2026-10，月份摘要（「完整 2 天 · 部分 1 天」/「完整打卡 1 天」）与各日状态样式正确；边界月份箭头禁用；浏览历史月份时出现「回到本月」，点击返回 2026-12 | 通过 |
| 点击日历日期弹窗：26 日（今天）弹窗显示「12月26日 周六 / 今天的打卡记录 / 未打卡」与上床时间、放下手机时间；25 日（昨天）显示「昨天的打卡记录」；11-15 完整记录弹窗显示上床 22:30 / 放下手机 22:45 与「完整」标签 | 通过 |
| 日历补录：点击 12-25 → 弹窗点击上床时间 → 选择 22:30 → 状态标签变「部分」、保存按钮可用 → 保存后日历 25 日变为部分样式、摘要变「部分打卡 1 天」、空状态提示消失 | 通过 |
| 日历删除：点击 11-18 部分记录 → 删除 → 二次确认「删除这条记录？」→ 确认后日历恢复未打卡，摘要变「完整打卡 2 天」 | 通过 |
| 深色模式下的日历与日期弹窗显示正常 | 通过 |
| 底部悬浮胶囊导航：居中胶囊悬浮于底部，选中项高亮滑片随 首页 / 历史 / 统计 / 设置 切换滑动并同步颜色与图标，点击各项页面切换正常；深色模式下胶囊显示正常 | 通过 |
| 设置页：已移除「计划时间」卡片，首屏直接为「睡前提醒」并注明提醒时间跟随首页「今日计划」；关于卡片显示作者「GitHub：aaaluan」与联系方式「微信：z2172438863」，点击联系方式复制成功并提示「微信号已复制：z2172438863」 | 通过 |
| Release 包新功能复测：全新安装后历史页日历显示正常，点击 26 日弹窗补录上床 22:30 → 保存后日历显示部分样式与「部分打卡 1 天」；设置页关于显示作者 / 联系方式，悬浮胶囊导航切换正常 | 通过 |
| 设置页「自定义内容」对话框（上床提醒）：输入文字「Time」（计数 4/60）、通过系统文件选择器导入音频 night.wav 与视频 night.mp4（文件行显示文件名与「更换 / 移除」、可单独移除），提示文案「不添加音频和视频时只提示文字，文字留空时使用默认文案」；保存后摘要「文字「Time」· 音频 · 视频」，媒体文件复制到 `files/reminder_media/` | 通过 |
| 对话框「预览灵动岛」→ 透明页顶部弹出灵动岛卡片（视频循环播放且静音、音频循环、文字「Time」、按钮「结束预览」），点击后关闭 | 通过 |
| 到点广播（上床提醒，解锁，应用在前台，自定义文字 + 音频 + 视频）→ 灵动岛卡片悬浮在应用之上：视频循环播放、文字「Time」、主按钮「我已上床」、「10 分钟后再提醒」、×；前台服务为 `mediaPlayback` 类型（`isForeground=true types=0x2`），其通知在静默组，无重复通知横幅 | 通过 |
| 灵动岛悬浮在桌面（按 HOME 后的横屏桌面）之上，无重复通知横幅；点击 × 关闭 → 卡片消失、服务停止、通知清零、不记贪睡 | 通过 |
| 放下手机提醒（未填文字、无音视频）到点 → 灵动岛只显示默认文案「放下手机吧，给自己一个安静的夜晚。」文字卡片，无声波徽标、无视频、日志无 Ringtone / 播放器记录（不播放提示音） | 通过 |
| 灵动岛点击「我放下手机了」→ 写入 phoneDownTime，灵动岛与通知撤销，闹钟顺延到次日 22:30 / 22:45 精确闹钟 | 通过 |
| 灵动岛「10 分钟后再提醒」→ `shared_prefs/reminder_fired_state.xml` 写入贪睡时间，10 分钟后的精确闹钟与下一次唤醒均已重排 | 通过 |
| 关闭「灵动岛悬浮提醒」后触发提醒 → 回落到高优先级通知横幅（含标题与文案），无悬浮窗服务 | 通过 |
| 「通知权限」总开关关闭 → 提示「已关闭提醒通知，不再弹出任何提醒」，两个提醒行出现红字警告；此时触发提醒不弹灵动岛、不发任何通知，闹钟保留；重新打开 → 提示「已开启提醒通知」，警告消失 | 通过 |
| 「灵动岛悬浮提醒」关闭 / 打开 → 提示「已关闭灵动岛悬浮提醒」/「已开启灵动岛悬浮提醒」，副标题与开关状态同步 | 通过 |
| 「锁屏全屏提醒」关闭 / 打开 → 提示「已关闭锁屏全屏提醒」/「已开启锁屏全屏提醒」，副标题同步为「已关闭，锁屏时只显示普通通知」/「已开启，锁屏时以灵动岛卡片弹出」 | 通过 |
| 「闹钟和提醒」关闭 → 提示「已关闭准时提醒，提醒可能会延迟几分钟送达」，两个闹钟立即重排为非精确（window=+1h，flags=ALLOW_WHILE_IDLE）；重新打开 → 恢复精确（window=0，exactAllowReason=permission） | 通过 |
| 「后台运行」打开（未忽略电池优化）→ 提示「请在系统弹窗中允许「今夜好眠」后台运行」并弹出系统弹窗「要允许应用一直在后台运行吗？」→ 允许 → 开关变为「已开启，提醒不会被系统拦截」，`dumpsys deviceidle whitelist` 出现 `com.jinye.haomian` | 通过 |
| 「后台运行」关闭 → 提示「已暂停后台提醒，到点不会弹出提醒」，两个提醒行红字警告，`dumpsys alarm` 中提醒闹钟立即清零；再打开 → 提示「已开启后台运行」，两个闹钟恢复 | 通过 |
| 锁屏（PIN 安全锁）到点 → 全屏通知启动 `ReminderIslandActivity` 覆盖在锁屏之上，灵动岛卡片（默认文案、「我放下手机了」、「10 分钟后再提醒」、×）弹出；点击 × → 通知撤销、回到锁屏、不记贪睡 | 通过 |
| 滑动锁屏（`isKeyguardShowing=true`、`deviceLocked=0`）到点 → 同样由全屏灵动岛弹出（而不是被 Keyguard 遮住的悬浮窗），点击 × 后通知清零 | 通过 |
| Release 包新功能复测（灵动岛与自定义内容）：全新安装（R8 压缩、v2 签名）启动与首页渲染正常；设置页显示「自定义内容」行与「权限与后台」五个开关；打开上床提醒自定义内容对话框，默认文案占位与新提示文案正常；点「预览灵动岛」→ 由 `ReminderIslandActivity` 在顶部弹出文字卡片（默认文案、「预览效果 · 每天 22:30」、「结束预览」，未添加音视频时不播放任何提示音）；点「结束预览」回到应用 | 通过 |
| 灵动岛先出胶囊（放下手机提醒，已含音频 + 视频）：触发后屏幕顶部只出现深色胶囊「放下手机提醒 点按展开 ●」，不展开卡片；等待 3 秒仍保持胶囊；此时 `dumpsys media.audio_flinger` 活动音轨 0 条、logcat 无 MediaPlayer / NuPlayer 记录（展开前不播放任何声音） | 通过 |
| 点击胶囊 → 弹簧展开为完整卡片（视频循环播放、「放下手机提醒 / 每天 22:45 · 灵动岛提醒」、默认文案「放下手机吧，给自己一个安静的夜晚。」、「我放下手机了」「10 分钟后再提醒」、×；同时设置了音频时视频静音、不显示声波徽标）；展开后音频与视频才开始播放：`audio_flinger` 出现 1 条活动音轨、logcat 出现 NuPlayerDriver 与 MediaCodec 视频解码；前台服务 `isForeground=true types=0x2`、通知静默 | 通过 |
| 自定义内容选文件：选择器以 `*/*` 打开，列出手机中的全部文档（gn-note.txt、night.mp4、night.wav 与 3 个 .dat 文件），不再被音频 / 视频过滤隐藏 | 通过 |
| 格式校验：音频选了 night.mp4 → 红字「不支持的文件格式，请选择音频文件（mp3、wav、m4a、aac、flac、ogg 等）」；视频选了 gn-note.txt → 红字「不支持的文件格式，请选择视频文件（mp4、3gp、mkv、webm、mov 等）」；分别改选 night.wav、night.mp4 → 导入成功，摘要「默认文案 · 音频 · 视频」，文件复制到 `files/reminder_media/` | 通过 |
| 点击灵动岛 ×：胶囊 / 卡片消失、服务停止、`reminder_fired_state.xml` 清空（已发标记被清除），次日 22:30 / 22:45 两个闹钟保留；当天再次触发 → 胶囊重新弹出；再次展开点 × → 已发标记再次清空 | 通过 |
| 设置里关闭再打开放下手机提醒开关 → 闹钟移除后重新排上（22:45） | 通过 |
| 首页把计划上床时间改为 23:40 → 提示「上床时间已更新，提醒已重新安排」，已发标记清空，上床闹钟重排为当天 23:40:00 精确闹钟；到 23:40 真实闹钟自动弹出胶囊「上床提醒 点按展开 ●」，下一次闹钟自动排到次日 23:40 | 通过 |
| 点按胶囊展开 → 点「我已上床」→ 写入上床打卡（`bedTime` 有值、`phoneDownTime` 为空）、灵动岛消失；首页显示 连续坚持 1 天 /「今天已打卡成功，放下手机时也可以顺手记一下」/「今天辛苦了，晚安。」「上床打卡已完成，今天打卡成功，好梦。」与脚注「完成上床打卡即算当天打卡成功；凌晨 04:00 前的打卡计入前一天」 | 通过 |
| 只记录放下手机的一天不计入成功：历史补录 12-25 只填放下手机 22:45 → 弹窗标签「部分打卡」、提示「点击时间即可修改或补录；只要完成了上床打卡就算当天打卡成功，计入连续天数。」，日历 25 日为浅色描边「部分」样式、摘要「打卡成功 1 天 · 部分 1 天」；首页连续仍为 1 天；统计「打卡成功 1 天」、25 日仅浅色圆点、平均间隔「--」 | 通过 |
| 历史弹窗给 12-25 补录上床 22:30 → 标签变「完整打卡」→ 保存后日历「打卡成功 2 天」（25、26 均为实心）、首页 连续坚持 2 天、统计「打卡成功 2 天」/ 平均上床 23:05 / 平均放下手机 22:45 / 平均间隔 15 分钟，柱状图周五为 15 | 通过 |
| 首页再点「我准备放下手机了」→ 两张卡均显示已打卡，连续卡片副标题「今晚的打卡都已完成，继续保持」，晚安卡副文案「今晚的打卡都已完成，好梦。」 | 通过 |
| Release 包新功能复测（上一轮，R8 压缩 + v2 签名全新安装）：启动与首页渲染正常，新副标题与脚注显示；打开上床提醒 → 系统通知授权弹窗 → 允许 → 提醒启用，未允许精确闹钟时显示红字提示且闹钟降级为非精确（window=+1h）；授予精确闹钟与悬浮窗权限后红字消失，闹钟自动重排为精确（window=0，exactAllowReason=permission）；首页把计划上床时间改为 23:55 → 提示「上床时间已更新，提醒已重新安排」，精确闹钟排到当天 23:55:00；自定义内容对话框显示新提示文案；「预览灵动岛」先出现胶囊「上床提醒 点按展开 ●」→ 点按展开为「预览效果 · 每天 23:55」卡片 → 点「结束预览」关闭；23:55 真实闹钟自动弹出胶囊（3 秒后仍为胶囊，下一次闹钟已排到次日 23:55）→ 点按展开卡片 → 点「我已上床」→ 首页显示 连续坚持 1 天 /「今天已打卡成功，放下手机时也可以顺手记一下」/「上床打卡已完成，今天打卡成功，好梦。」，灵动岛服务停止，闹钟保留次日 23:55 精确闹钟 | 通过 |
| 灵动岛下移避开状态栏（悬浮窗路径，上床提醒含音频 + 视频）：到点后悬浮窗 frame `[330,36][570,105]`，胶囊位于 36px 状态栏下方（y 48..105，中心 (450,76)），不再与状态栏重叠；点按 (450,76) 正常展开为卡片（视频 + 文字 + 主按钮 + 贪睡） | 通过 |
| 展开卡片小幅慢速上滑（50px，不足 64dp 阈值）松手 → 弹簧回位，卡片保持展开并继续播放视频与音频 | 通过 |
| 展开卡片上滑（≥ 64dp，约 400ms）→ 拖到一半时卡片随手指上提并缩小、变淡（中途截图可见），松手后收回为顶部胶囊「上床提醒 点按展开 ●」；音频停止（`audio_flinger` 活动音轨 2 → 0）、视频停止，前台服务仍在运行、`reminder_fired_state.xml` 的 `last_fired_bed` 保留；再次点按胶囊 → 重新展开，视频与音频重新开始播放 | 通过 |
| 快速短距离上滑（65px / 40ms，距离不足 64dp 但速度超过 900dp/s）→ 同样收回胶囊（速度阈值生效），音频停止 | 通过 |
| 在卡片视频区域（TextureView）内起手向上滑 → 同样正常收回胶囊（视频视图不拦截上滑手势） | 通过 |
| 展开状态点按主按钮「我已上床」→ 写入上床打卡，灵动岛与前台服务停止；首页显示「已上床 · 已打卡 · HH:mm · 再点取消」、连续坚持 1 天与「今天辛苦了，晚安。」卡片 | 通过 |
| 拖动 / 上滑手势不影响卡片按钮与 × 的点击：收回后重新展开 → 关闭按钮 / 主按钮点击均正常响应 | 通过 |
| 预览灵动岛（Activity 路径）：设置 → 上床提醒「自定义内容」→「预览灵动岛」→ 胶囊位于状态栏下方（y 48..103，中心 (450,76)）→ 点按展开卡片（「预览效果 · 每天 22:30」、顶部握把、视频、文字、「结束预览」）→ 上滑（450,480 → 320，250ms）收回为胶囊 → 再展开点「结束预览」关闭预览，回到对话框 | 通过 |
| 胶囊展开 / 收回过渡动画：展开时卡片自顶部向下弹簧展开，收回时卡片加速缩小淡出、胶囊带缩放进场 | 通过 |
| Release 包新功能复测（上一轮，R8 压缩 + v2 签名全新安装）：首页把计划上床时间改为 11:35 → 精确闹钟排到当天 11:35:00；到点真实闹钟自动弹出胶囊「上床提醒 点按展开 ●」，悬浮窗 frame `[330,36][570,105]`（位于状态栏下方），下一次闹钟自动排到次日 11:35；点按胶囊展开为「每天 11:35 · 灵动岛提醒」卡片（frame `[135,36][765,395]`、顶部握把、「该准备上床啦，今晚早点休息。」、「我已上床」、「10 分钟后再提醒」、×）→ 在卡片上上滑（450,200 → 450,70，250ms）→ 收回胶囊（frame 回到 `[330,36][570,105]`）→ 再次点按展开 → 点「我已上床」→ 首页显示「已上床 · 已打卡 · 11:36 · 再点取消」、连续坚持 1 天与「今天辛苦了，晚安。」卡片，灵动岛服务停止、悬浮窗移除，闹钟保留次日 11:35 精确闹钟 | 通过 |
| 本轮形变动画 —— 胶囊新文案：到点广播（上床提醒，悬浮窗路径）→ 顶部胶囊「上床提醒 点按或下拉展开 ●」，frame `[306,36][594,105]`（288×69px，文案变长后胶囊略宽）；点按 → 弹簧形变展开为文字卡片，frame `[135,36][765,395]`（630×359px）；点 × 关闭 → 悬浮窗 0 个、前台服务停止 | 通过 |
| 按住胶囊下拉（分段 motionevent 停在中途截图）：外壳宽度、高度、圆角随手指实时增大，中途 frame `[255,36][644,191]`（进度约 0.30）→ `[195,36][705,293]`（约 0.65），松手后以展开弹簧成形为完整卡片 `[135,36][765,395]` | 通过 |
| 展开卡片按住上滑（分段 motionevent 停在中途）：外壳随手指实时缩小，中途 frame `[182,36][717,314]`（约 0.72）→ `[195,36][705,293]`（约 0.30），松手后以收起弹簧吸回胶囊 `[306,36][594,105]` | 通过 |
| 过渡曲线调优（v2）：中途截图可见外壳越接近卡片，内容越清晰（约 0.65–0.78 时卡片标题 / 视频区可见且被外壳圆角轮廓正确裁剪，无矩形溢出）；越接近胶囊，卡片内容淡出、胶囊内容淡入缩小 | 通过 |
| 小幅慢速上滑（距离不足阈值）松手 → 回位弹簧回到展开卡片；快速短距离上滑（65px / 40ms）→ 收回胶囊 | 通过 |
| 预览灵动岛（Activity 路径，已附音频 night.wav + 视频 night.mp4）：胶囊 → 按住下拉，中途进度约 0.30 时仅见变大的深色外壳（胶囊内容淡出中），约 0.78 时卡片可见、视频区为黑底占位（未挂载 TextureView，无溢出）→ 松手展开：视频循环播放并被圆角裁剪、音频 1 条活动音轨（同时设置了音频时视频静音）→ 上滑收回：胶囊恢复、活动音轨 1 → 0 → 按住下拉再次展开：音轨恢复 1 条 → 点「结束预览」→ 回到 MainActivity、音轨 0 | 通过 |
| 悬浮窗路径带音频 + 视频（横屏桌面）：点按胶囊展开 → 视频播放且被圆角裁剪、音轨 1 条活动，frame `[485,36][1115,677]`；上滑 → 胶囊 frame `[656,36][944,105]`（仍居中于状态栏下方）、音轨 0；按住下拉 → 展开 frame `[485,36][1115,677]`、音轨恢复 1；点 × → 悬浮窗 0 个、服务 0 个、音轨 0 | 通过 |
| Release 包新功能复测（本轮，R8 压缩 + v2 签名全新安装）：首页把计划上床时间改为 12:10 → 精确闹钟排到当天 12:10:00（`exactAllowReason=permission`）；到点真实闹钟自动弹出胶囊「上床提醒 点按或下拉展开 ●」，悬浮窗 frame `[306,36][594,105]`，前台服务 `isForeground=true types=0x2` 通知静默，展开前活动音轨 0；**按住下拉**（分段 motionevent，中途截图为变大的深色外壳）松手 → 弹簧形变成形为文字卡片「每天 12:10 · 灵动岛提醒」（frame `[135,36][765,395]`、顶部握把、「该准备上床啦，今晚早点休息。」、「我已上床」、「10 分钟后再提醒」、×）；在卡片上上滑（450,250 → 450,185，40ms）→ 吸回胶囊（frame `[306,36][594,105]`）→ 点按胶囊再次展开（frame `[135,36][765,395]`）→ 点「我已上床」→ 悬浮窗 0 个，首页显示「连续坚持 1 天」「已上床 · 已打卡 · 12:10 · 再点取消」「今天辛苦了，晚安。」，下一次上床闹钟自动排到 2026-12-28 12:10:00 精确闹钟 | 通过 |
| 系统灵动岛与移除视频（debug，API 35）：设置页「权限与后台」在 Android 15 不显示「系统灵动岛」行、其余开关与底部说明文案更新为含流体云引导；自定义内容对话框只剩「提示音频」（无视频，副标题「自定义文字和音频，到点后以灵动岛卡片或系统灵动岛弹出。」） | 通过 |
| 自定义内容选文件：选择器以 `*/*` 打开 → 选 night.wav 导入成功（显示「night.wav 更换 ×」）；再选 night.mp4 被拒并提示「不支持的文件格式，请选择音频文件（mp3、wav、m4a、aac、flac、ogg 等）」，原音频保留；保存后摘要「默认文案 · 音频」并提示「已保存提醒内容」 | 通过 |
| 预览灵动岛（仅音频 night.wav）：胶囊 → 点按展开为文字 + 「正在播放：自定义音频」声波徽标卡片（无视频区）→ `audio_flinger` 活动音轨 1 → 上滑收回胶囊、活动音轨 0 → 返回键关闭预览回到对话框 | 通过 |
| 悬浮窗路径（上床提醒，自定义音频 night.wav）：到点广播 → 胶囊 frame `[306,36][594,105]` → 点按展开为「每天 22:30 · 灵动岛提醒」文字 + 「正在播放：night.wav」+「我已上床」+「10 分钟后再提醒」+ ×（frame `[135,36][765,434]`），展开前无声音、展开后活动音轨 1 → 上滑收回胶囊（frame 回到 `[306,36][594,105]`）、音轨 0 → 再展开点「我已上床」→ 悬浮窗 0 个、通知清零，首页显示「已上床 · 已打卡 · 13:44 · 再点取消」「连续坚持 1 天」「今天辛苦了，晚安。」 | 通过 |
| 关闭「灵动岛悬浮提醒」后触发放下手机提醒 → 回落到通知栏通知「放下手机提醒 · 放下手机吧，给自己一个安静的夜晚。」 | 通过 |
| 系统灵动岛通知动作按钮的广播路径（API 35 用 `am broadcast` 直接验证 `ReminderReceiver` 新增动作）：`ACTION_CHECK_IN`（phone_down）→ 写入放下手机打卡 13:45、通知撤销，首页两项均已打卡；`ACTION_SNOOZE`（phone_down）→ 精确闹钟重排到 13:55:25（10 分钟后） | 通过 |
| 通知渠道：`dumpsys notification` 可见新渠道 `island_live`（系统灵动岛提醒，IMPORTANCE_LOW=2、无声音无振动、mShowBadge=false）；API 35 上 `canPostPromotedNotifications()` 为 false，提醒全部回落到原有路径 | 通过 |
| Release 包（1.1.0 / versionCode 2，R8 压缩 + v2 签名全新安装）：设置 → 关于显示「版本 1.1.0」；`aapt2` 核对权限含 `POST_PROMOTED_NOTIFICATIONS`；开启上床提醒并把计划上床时间改为 13:50 → 精确闹钟排到 13:50:00（`exactAllowReason=permission`） | 通过 |
| Release 包真实到点闹钟（13:50:00）：前台停在首页 → 到点自动弹出胶囊「上床提醒 点按或下拉展开 ●」（frame `[306,36][594,105]`，状态栏出现常驻月亮图标）→ 点按展开为文字卡片「每天 13:50 · 灵动岛提醒」（frame `[135,36][765,395]`、顶部握把、默认文案、「我已上床」、「10 分钟后再提醒」、×，无视频区）→ 点「我已上床」→ 悬浮窗 0 个，首页显示「连续坚持 1 天」「已上床 · 已打卡 · 13:50 · 再点取消」「今天辛苦了，晚安。」，下一次上床闹钟自动排到 2026-12-28 13:50:00 精确闹钟 | 通过 |
| 1.2.0 设置页（debug，API 35）：睡前提醒两项 + 自定义内容；「权限与后台」只有 通知权限（副标题「已开启，到点会弹出提醒通知并自动播放提示音频」）/ 闹钟和提醒 / 后台运行 / 自启动（链接行，副标题「OPPO / 一加 / 真我 需允许自启动，划掉后台后仍能准时收到提醒；点击前往系统设置」）；不再有「灵动岛悬浮提醒」「锁屏全屏提醒」；底部段落为新的流体云 / 自启动 / 后台运行 / 应用内说明 | 通过 |
| 自定义内容对话框（上床提醒）：新副标题「自定义文字和音频，到点后以系统灵动岛或通知弹出，并自动播放音频。」；输入「Time for bed test」（17/60）→ 文件选择器仍以 `*/*` 列出全部文档 → 选 night.wav 成功（「night.wav 更换 ×」）；点「预览提醒」→ 前台服务 `ReminderAudioService isForeground=true foregroundId=11001 types=0x2`，通知 11001「上床提醒（预览）/ Time for bed test」+ 渠道 `bed_reminder` + 颜色 `#ffb08968` + 月亮小图标 + 启动图标大图标 + 动作「关闭预览」，`dumpsys audio` 中 `MediaPlayer state:started usage=USAGE_ALARM` 立即播放（无需任何点击）；**点通知上「关闭预览」** → 通知、服务、音频全部清零；再次预览后直接点「取消」关闭对话框（`onDispose`）→ 同样全部清零 | 通过 |
| 保存自定义内容 → 提示「已保存提醒内容」，行副标题变「每天 22:30 · Time for bed test」「自定义内容 文字「Time for…」· 音频」 | 通过 |
| 精确闹钟调度：`dumpsys alarm` 中上床提醒为 `RTC_WAKEUP ... window=0 exactAllowReason=policy_permission`，并带有 `Alarm clock:` 段（`triggerTime` + `showIntent=PendingIntent ... startActivity`），同时列入「Next wake from idle」 | 通过 |
| **应用内**真实到点（上床提醒 15:15，自定义文字 + night.wav，前台停在首页）：15:15:00 准时触发，无需任何点击 → 通知 2001「上床提醒 / Time for bed test」（`flags=ONLY_ALERT_ONCE\|NO_CLEAR\|FOREGROUND_SERVICE`、`actions=3`、`color=0xffb08968`）立即出现，`ReminderAudioService isForeground=true foregroundId=2001 types=0x2`，`MediaPlayer state:started usage=USAGE_ALARM content=CONTENT_TYPE_MUSIC` 同秒开始循环播放 | 通过 |
| 切到设置页后展开通知栏 → 通知卡片：月亮小图标 +「今夜好眠」、标题「上床提醒」、正文「Time for bed test」、启动图标大图标、三个按钮「我已上床」「10 分钟后再提醒」「关闭提醒」；点通知正文 → 应用直接回到**首页**（底部导航选中「首页」），通知 / 服务 / 音频全部清零 | 通过 |
| **杀掉后台进程**后真实到点（debug，上床提醒 15:20，自定义文字 + night.wav）：按 HOME 后 `am kill com.jinye.haomian`（`pidof` 为空）→ 15:20:00.023 系统冷启动进程投递 `ReminderReceiver`（logcat `Start proc ... for broadcast ReminderReceiver`）→ 15:20:01 `Background started FGS: Allowed ... code:SYSTEM_ALLOW_LISTED` → 通知 2001 + `ReminderAudioService` 前台 + `MediaPlayer state:started`（pid 为新进程）自动弹出并播放，桌面状态栏出现月亮图标，logcat 无 FATAL / `ForegroundServiceStartNotAllowedException` | 通过 |
| 动作按钮广播（debug `am broadcast`）：`ACTION_CHECK_IN`（bed）→ 写入上床打卡（首页「已打卡 · 15:20 · 再点取消」「连续坚持 1 天」「今天辛苦了，晚安。」），通知 / 服务 / 音频清零，上床闹钟重排到次日 15:20:00；`ACTION_SNOOZE`（phone_down，先用 `ACTION_REMINDER` 显式广播触发默认文案提醒 2002）→ 通知 2002 撤销，排上 10 分钟后（15:31:52.898）的 `Alarm clock` 精确闹钟，上床闹钟不变；再次 `ACTION_REMINDER` → 2002 重新弹出且闹钟回到次日 22:45；`ACTION_DISMISS` → 通知撤销并清除已发标记（再次 `ACTION_REMINDER` 仍能弹出） | 通过 |
| 无自定义音频的提醒（放下手机提醒，默认文案）：显式广播触发 → 只发普通高优先级通知 2002（渠道 `phone_reminder`、`AUTO_CANCEL`、`actions=3`），不启动前台服务、无 `MediaPlayer` | 通过 |
| 设置页「自启动」行点击（API 35 模拟器无 ColorOS 组件）→ 回落到系统「应用信息」页（今夜好眠），返回正常，无崩溃 | 通过 |
| Release 包（1.2.0 / versionCode 3，R8 压缩 + v2 签名全新安装）：`dumpsys package` 显示 versionName=1.2.0、`USE_EXACT_ALARM: granted=true`；`aapt2` 核对权限为 9 项（无 `SYSTEM_ALERT_WINDOW` / `USE_FULL_SCREEN_INTENT`，`SCHEDULE_EXACT_ALARM` 带 `maxSdkVersion=32`）；设置 → 关于显示「版本 1.2.0」；对话框预览提醒（night.wav）→ 通知 11001 + 前台服务 + 音频立即播放 → 通知栏点「关闭预览」→ 全部清零 | 通过 |
| Release 包**应用内**真实到点（15:25，自定义文字「Release test」+ night.wav，前台停在设置页）：通知卡片（月亮小图标 +「今夜好眠」、「上床提醒 / Release test」、三按钮、启动图标大图标）出现 + `MediaPlayer state:started` 自动播放；点通知 → 直接回到**首页**，通知 / 服务 / 音频清零 | 通过 |
| Release 包**杀掉后台**后真实到点（15:30，HOME 后 `am kill`，`pidof` 为空）：15:30:00.253 logcat `Background started FGS: Allowed ... code:ALARM_MANAGER_ALARM_CLOCK`，新进程 pid 启动，通知 2001 + 前台服务 + `MediaPlayer state:started` 自动出现；回到应用后在通知栏点「我已上床」→ 首页「已打卡 · 15:30」「连续坚持 1 天」「今天辛苦了，晚安。」，通知 / 服务 / 音频清零，上床闹钟重排到 2026-12-28 15:30:00 | 通过 |
| 1.3.0 自定义内容对话框（debug，API 35）：底部提示文案更新为「…连接耳机（有线、USB、蓝牙）时音频会收进耳机播放，未连接时通过扬声器外放；…」；文件选择器导入 night.wav（「night.wav 更换 ×」）→ 点「预览提醒」→ 通知 11001 + `ReminderAudioService foregroundId=11001 types=0x2`，logcat `ReminderAudio: no headphone output; default routing`（模拟器仅有扬声器输出），`dumpsys audio` 中 `MediaPlayer state:started usage=USAGE_ALARM content=CONTENT_TYPE_MUSIC deviceIds:[2]`；点「保存」→「已保存提醒内容」，预览自动停止（服务 / 通知 / 播放清零），`files/reminder_media/bed_audio_*.wav`（105,884 字节） | 通过 |
| 1.3.0 到点提醒播放（debug，上床提醒自定义音频 night.wav，显式广播触发）：开启上床提醒 + 后台运行后触发 → logcat `ReminderAudio: no headphone output; default routing`，前台服务 `foregroundId=2001 types=0x2`，通知 2001（`channel=bed_reminder`、`color=0xffb08968`、`actions=3`），`MediaPlayer piid:335 deviceIds:[2] state:started usage=USAGE_ALARM content=CONTENT_TYPE_MUSIC`；`ACTION_DISMISS` 后服务 / 通知 / 播放全部清零 | 通过 |
| Release 包（1.3.0 / versionCode 4，R8 压缩 + v2 签名全新安装）：`dumpsys package` 显示 versionName=1.3.0、`USE_EXACT_ALARM: granted=true`；设置 → 关于显示「版本 1.3.0」；自定义内容对话框提示文案含耳机说明；导入 night.wav → 预览提醒 → logcat `ReminderAudio: no headphone output; default routing`（release 也保留该日志）+ `ReminderAudioService foregroundId=11001` + `MediaPlayer piid:343 state:started usage=USAGE_ALARM deviceIds:[2]`；保存后预览清零 | 通过 |
| Release 包**应用内**真实到点（17:20，自定义音频 night.wav，前台停在首页）：17:20:00.008 `Background started FGS: Allowed ... code:PROC_STATE_TOP`（targetSdkVersion=37），17:20:00.030 `ReminderAudio: no headphone output; default routing`，通知 2001 + 前台服务 `foregroundId=2001 types=0x2` + `MediaPlayer piid:351 state:started usage=USAGE_ALARM deviceIds:[2]` 同时出现，状态栏出现月亮图标；点首页「我已经上床了」打卡 → 通知 / 服务 / 播放清零，上床闹钟重排到 2026-12-28 17:20:00 | 通过 |
| 戴耳机路由（1.3.0 新增）：MuMu 模拟器只暴露 `speaker(2)` 输出、`cmd audio` 无连接耳机模拟命令，耳机路由分支无法在模拟器上执行；由 `HeadphoneRoutingTest` 8 项单测覆盖选择优先级，`setPreferredDevice` 调用顺序与生效链路在 AOSP 源码核实，真机戴耳机实测待做（见「已知问题」） | 单测通过 / 真机待实测 |
| 1.4.0 设置页（release，API 35）：「权限与后台」显示常驻的「系统灵动岛」行——灰色禁用图标与开关，副标题「当前系统（Android 35）不支持实时更新，提醒会通过通知栏和提示音送达」；点击禁用的开关无反应、不跳转（`ResumedActivity` 仍为 `MainActivity`）；「自启动」行副标题更新为「OPPO / 一加 / 真我 / 小米 / vivo 等需允许自启动和后台运行，划掉后台后仍能准时收到提醒；点击前往系统设置」；底部说明更新为 Android 16+ 各品牌实时更新标准（ColorOS 16+ 流体云、小米 / Redmi / POCO HyperOS 3+ 超级岛、荣耀 MagicOS 10+ 灵动胶囊、vivo OriginOS 6+ 原子岛、三星 One UI 8.5+ Now Bar、原生 Android 16+）与 Android 15 及以下回落说明 | 通过 |
| Release 包（1.4.0 / versionCode 5，R8 压缩 + v2 签名，覆盖安装自 1.3.0 保留数据）：`dumpsys package` 显示 `versionCode=5` / `versionName=1.4.0`；设置 → 关于显示「版本 1.4.0」；原有上床提醒 17:20 + 自定义音频 night.wav + 后台运行白名单保留，精确闹钟仍为 2026-12-28 17:20:00（`exactAllowReason=policy_permission`）；自定义内容对话框提示音频 night.wav 保留 → 点「预览提醒」→ 通知 11001（`channel=bed_reminder`、小图标为矢量资源 `ic_stat_moon`、`color=0xffb08968`、动作「关闭预览」）出现在通知栏并显示暖咖色月亮小图标，前台服务 `ReminderAudioService` + logcat `ReminderAudio: no headphone output; default routing` 立即播放；点「取消」后通知 / 服务 / 播放清零；`island_live` 渠道（IMPORTANCE_LOW=2、无声无振动无角标）与新的多品牌描述仍在 | 通过 |
| 多品牌灵动岛适配（1.4.0）：`SystemIslandTest` 13 项单测覆盖品牌识别（OPPO / 一加 / 真我、小米 / Redmi / POCO、荣耀、vivo、三星、其他）、Android 16 以下均不支持、三星 One UI 8.0 不支持 / 8.5 与 9.0 支持、HyperOS 2 不支持 / 3 支持、ColorOS 未允许时为 NEEDS_USER_SWITCH、各品牌灵动岛名称、三星 Now Bar extras / 荣耀位图小图标 / ColorOS 高亮 key 仅对对应品牌生效；MuMu 模拟器（Android 15 / API 35）只验证了不支持提示与回落路径，三星 One UI 8.5+、小米 HyperOS 3+、荣耀 MagicOS 10、vivo OriginOS 6、OPPO ColorOS 16+ 真机上的系统灵动岛展示均未实测（见「已知问题」） | 单测通过 / 真机待实测 |

测试过程截图保存在本机 `E:\AndroidDev\goodnight-shots\`（早期 `01-home.png` … `144-release-settings-about.png`，round-3 `01-launch.png` … `115-release-bed-success.png`，round-5 `116-debug-home-fresh.png` … `152-release-bed-success.png`，round-6 `153-debug-home-fresh.png` … `193-release-bed-success.png`，round-7 `194-debug-home.png` … `220-release-bed-success.png`，round-8 `221-r8-home-fresh.png` … `259-r8-release-about.png`，round-9 `260-r9-home-fresh.png` … `273-r9-release-about.png`，round-10 `274-r10-release-settings-top.png` … `278-r10-release-preview-shade.png`，均未入库）。

## 已知问题与系统权限限制说明

- **系统灵动岛（Android 16+ 实时更新 / 各品牌灵动岛）**：1.2.0 起所有提醒统一走系统通知 / 系统灵动岛。本地 MuMu 模拟器为 Android 15（API 35），无法实际弹出 Android 16 实时更新胶囊，只验证了 `island_live` 渠道创建与「通知 + 立即自动播放音频 + 动作按钮 + 点按回首页」的完整链路（与实时更新共用同一套构建代码，仅渠道与 `setRequestPromotedOngoing(true)` / `setShortCriticalText` 分支不同）；OPPO Reno14（ColorOS 17）真机上的流体云胶囊展示、展开卡片与按钮待实测。ColorOS 默认关闭第三方应用的流体云：需在「设置 > 通知 > 流体云」中为本应用开启（或从设置页「系统灵动岛」开关一键跳转，1.4.0 起带高亮定位参数）。
- **多品牌灵动岛兼容（1.4.0）的验证边界**：各品牌适配规则来自 `tigerduck-app/live-updates-compat` 的真机实测记录与社区适配文档（三星 Now Bar extras、荣耀位图小图标、ColorOS 高亮 key、One UI 8.0 / HyperOS 2 无入口等），本机只有 MuMu 模拟器（Android 15 / API 35），没有三星 One UI 8.5+、小米 HyperOS 3+、荣耀 MagicOS 10、vivo OriginOS 6 或 OPPO ColorOS 16+ 真机，**这些品牌的真机灵动岛效果均未实测**；单元测试覆盖了品牌识别、版本门槛与各品牌专属适配项，模拟器验证了 Android 15 上「系统灵动岛」行禁用提示与提醒回落路径。另外：Android 16 以下（以及三星 One UI 8.0 及更早、小米 HyperOS 2 及更早）没有第三方可用的系统灵动岛入口——小米焦点通知 / 超级岛、vivo 原子通知、荣耀灵动胶囊、OPPO 流体云专用通道均需企业资质 / 白名单 / 商务审批，本应用不会要求这些权限，提醒会以高优先级通知 + 提示音频送达。一加 / 真我 / Redmi / POCO 按与 OPPO / 小米同系统处理，未单独实测。
- **应用内不显示流体云胶囊**：ColorOS 默认在来源应用处于前台时不显示流体云胶囊，这是系统策略，第三方应用无法绕过。因此应用内到点时，提醒通过通知栏通知 + 立即自动循环播放的提示音频送达（不需要点击）；离开应用后系统会正常显示胶囊 / 通知。这是与「微信级」体验唯一的已知系统级差异。
- **杀后台后能否送达取决于 ColorOS 自启动与后台策略**：原生 Android 上 `setAlarmClock` 闹钟 + `USE_EXACT_ALARM` 可保证进程被杀后仍准点唤醒（已在模拟器验证）；但 ColorOS 会额外拦截被划掉应用的自启动与后台行为，首次安装后请在「设置 > 应用 > 自启动」允许「今夜好眠」（设置页「自启动」行可一键跳转）并允许「后台运行」（设置页开关），否则划掉后台后可能收不到提醒。强行停止（系统设置里的「强行停止」）会清空全部闹钟并禁止广播直到再次打开应用，任何应用（包括微信）都无法绕过。
- **真机未验证**：整套实测在 MuMu 模拟器（Android 15 / API 35）上完成，没有 OPPO Reno14 / ColorOS 17 真机，也没有其他品牌 Android 16+ 真机。ColorOS 的后台管理比原生 Android 更严格，首次在真机安装后建议按设置页提示，在「应用耗电管理」里允许自启动和后台运行，并保持「闹钟和提醒」「通知权限」「流体云」开启；其他品牌（小米 HyperOS 3+、荣耀 MagicOS 10+、vivo OriginOS 6+、三星 One UI 8.5+）同样建议允许自启动与后台运行、保持通知权限开启。
- **通知权限**（Android 13+ 默认关闭）：未授权期间提醒不会出现。打开提醒开关时会请求授权；若已在系统里永久拒绝，会提示去系统设置开启。
- **精确闹钟 / 闹钟和提醒**：Android 13+ 使用 `USE_EXACT_ALARM`（安装即自动授予、用户不可撤销），「闹钟和提醒」默认已开启，无需手动授权；关闭应用内「闹钟和提醒」开关后自动降级为 `setAndAllowWhileIdle`（系统可能延迟数分钟到 1 小时）并显示红字提示。Android 12/12L 使用 `SCHEDULE_EXACT_ALARM`（可被撤销），未允许时同样降级，打开开关会跳转系统授权页。
- **提醒前台服务**：`ReminderAudioService` 以 `mediaPlayback` 类型前台服务运行，负责把提醒通知置为前台并循环播放闹钟音频，最长 180 秒后自动停止播放（`STOP_FOREGROUND_DETACH` 保留通知），`onDestroy` 兜底移除前台通知。Android 17（API 37）要求后台音频前台服务具备 while-in-use 能力，但应用拥有精确闹钟权限且播放 `USAGE_ALARM` 音频流时豁免；打卡、延迟或关闭提醒后服务立即停止。
- **戴耳机时收进耳机（1.3.0）的验证边界**：提醒音频必须走 `USAGE_ALARM`（Android 17 后台音频豁免的前提），而闹钟流在系统默认策略下即使插着耳机也会从扬声器外放，所以 1.3.0 在 `MediaPlayer.setPreferredDevice(...)` 上显式指定当前连接的耳机类输出设备。设备选择逻辑由 `HeadphoneRoutingTest` 8 项单测覆盖；`setPreferredDevice` 在 `setDataSource` 之后、`prepare()` 之前调用（MediaPlayerService 在 `AudioOutput.updateTrack()` 创建音轨时应用该设备）。本地 MuMu 模拟器只暴露扬声器输出（`dumpsys audio` 仅有 `speaker(2)`，也没有耳机模拟命令），所以「无耳机 → 默认外放」路径与日志 `no headphone output; default routing` 在模拟器上验证，**真机戴耳机（有线 / USB / 蓝牙）时音频是否收进耳机、ColorOS 是否有自己的闹钟路由策略需在 OPPO Reno14 真机上实测**；若真机上仍外放，可用 `adb logcat -s ReminderAudio` 查看 `prefer output type=… id=… accepted=…` 判断是设备未被选中还是被系统策略覆盖。
- **手动改时间 / 时区**：`BOOT_COMPLETED`、`MY_PACKAGE_REPLACED`、`TIME_SET`、`TIMEZONE_CHANGED` 属于 Android 8+ 仍可送达清单接收器的豁免广播，真机会触发 `BootReceiver` 重排。MuMu 模拟器以自身策略拦截了这类清单广播（`dumpsys activity broadcasts` 中可见 `skipped by policy ... blocked by mumu`），所以模拟器上是用 debug 包导出的 `BootReceiver` 显式广播验证重排逻辑；前台界面刷新由 `MainActivity` 的动态接收器完成，不受此限制。
- **强行停止**：Android 会在用户「强行停止」应用后清空它的全部闹钟并禁止接收广播，直到用户再次打开应用；打开后自动恢复全部提醒。
- **重启**：`BOOT_COMPLETED` 在开机后首次解锁时送达并重排提醒；若开机后未解锁就到了提醒时间，该次提醒要等解锁后才会弹出。
- **液态玻璃分级降级**：Android 12 以下为半透明实色表面；Android 12–12L 有模糊无折射；Android 13+ 才有完整折射/色散（`RuntimeShader`）。Backdrop 固定为 2.0.0（适配 Kotlin 2.2）；背景层 `layerBackdrop` 只能包住渐变画布，不能包住玻璃卡片，否则会形成绘制循环导致原生崩溃（参考 [Kyant0/AndroidLiquidGlass#100](https://github.com/Kyant0/AndroidLiquidGlass/issues/100)）。
- **debug 测试后门**：`app/src/debug/AndroidManifest.xml` 只在 debug 构建中把 `ReminderReceiver`、`BootReceiver` 设为 `exported=true` 以便用 adb 广播测试；release 包中两者均为 `exported=false`（已用 `aapt2 dump xmltree` 核对）。
- **构建提示**：AGP 9.3.3 对 `compileSdk = 37 + compileSdkMinor = 2` 会打印一条「建议使用更新版本 AGP 以使用 compile SDK 37.2」的警告，不影响构建与运行。
- **补录/修改不做时间顺序限制**：允许出现「放下手机」早于「上床」，此时统计中的间隔按 0 分钟计（非惩罚式），不影响打卡成功判定（只填了放下手机时间、没填上床时间时只算「部分打卡」，不计入打卡成功与连续天数）。
