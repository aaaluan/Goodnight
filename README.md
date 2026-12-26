# 今夜好眠（Goodnight）

一款极简、温暖的睡前习惯打卡 Android App：每晚两次点击——「我已经上床了」和「我准备放下手机了」，不监测心率，不追踪睡眠周期，只帮你把睡前节奏慢下来。

- 应用名：今夜好眠
- 包名：`com.jinye.haomian`
- 版本：1.0.0（versionCode 1）
- 适配：Android 8.0（API 26）及以上，targetSdk 37，compileSdk 37（`compileSdkMinor = 2`，使用 Android 17.2 / API 37.2 平台编译），针对 OPPO Reno14 / ColorOS 17（Android 17）优化
- 技术栈：Kotlin、Jetpack Compose、Material 3、MVVM、Room、DataStore、Coroutines + Flow、Navigation Compose、AlarmManager
- 液态玻璃：基于开源库 [Kyant0/AndroidLiquidGlass（Backdrop）](https://github.com/Kyant0/AndroidLiquidGlass) 2.0.0：背景渐变作为 backdrop 图层，卡片、按钮、底部导航通过 `drawBackdrop` 实时模糊 + 折射 + 高光；Android 12 以下自动降级为半透明实色表面。

## 目录结构

```
E:\Goodnight
├── app\src\main\java\com\jinye\haomian
│   ├── GoodnightApp.kt              Application：创建通知渠道、初始化容器、恢复提醒
│   ├── MainActivity.kt              单 Activity，edge-to-edge，装载 Compose；监听时间/时区变化，回到前台重排提醒
│   ├── data
│   │   ├── AppContainer.kt          依赖容器（Room / DataStore / 调度器）
│   │   ├── SleepRepository.kt       打卡、修改、补录、删除（Mutex 串行化，防重复）
│   │   ├── db\                      Room：SleepRecordEntity / SleepRecordDao / AppDatabase
│   │   └── prefs\                   DataStore：计划时间、提醒开关、主题、首次使用日
│   ├── domain
│   │   ├── SleepDay.kt              04:00 睡眠日分界、日期/时间格式化
│   │   ├── StreakCalculator.kt      连续打卡天数
│   │   └── StatsCalculator.kt       每周统计（跨午夜归一化、平均、间隔）
│   ├── reminders
│   │   ├── ReminderType.kt          上床提醒 / 放下手机提醒 的频道、请求码、文案
│   │   ├── NotificationHelper.kt    通知渠道、权限判断、发送通知
│   │   ├── ReminderScheduler.kt     AlarmManager 调度、取消、按睡眠日去重、跳过已完成打卡、次日自动恢复
│   │   ├── ReminderReceiver.kt      到点广播：校验 → 通知 → 安排下一次
│   │   └── BootReceiver.kt          开机 / 更新时间 / 时区变化后恢复提醒
│   └── ui
│       ├── AppViewModel.kt          单一状态源（today / records / settings / streak / weeklyStats）
│       ├── AppRoot.kt               Scaffold + 液态玻璃底部导航（首页/历史/统计/设置）
│       ├── Destination.kt           底部导航路由
│       ├── theme\                   配色（暖白/米色/浅咖/夜间深色）、字体、圆角、动态渐变背景
│       ├── components\              GlassCard、glassSurface、TimePickerDialog
│       └── screens\                 HomeScreen / HistoryScreen / StatsScreen / SettingsScreen
├── app\src\test\java\...            单元测试：SleepDayTest / StreakCalculatorTest / StatsCalculatorTest
├── app\src\debug\AndroidManifest.xml 仅 debug 生效：临时导出提醒/开机接收器便于 adb 测试（release 不受影响）
├── keystore\goodnight-release.jks   发布签名（仅本机保留：keystore、keystore.properties、local.properties 均已被 .gitignore 忽略，不入库）
└── gradle\gradle-wrapper.properties Gradle 9.5.0（腾讯云镜像）
```

## 功能实现说明

### 1. 首页打卡
- 顶部显示当天日期（`12月26日 · 周六`）、随时段变化的问候语（早上好 / 中午好 / 下午好 / 晚上好 / 夜深了）；右上角月亮按钮轻点即可在浅色 / 深色主题间直接切换（图标随当前主题显示月亮 / 太阳，选择会保存，设置页主题同步为浅色或深色）。
- 「连续坚持 N 天」卡片：只有当天两次打卡都完成才计为完整一天，今天尚未完成时不会打断已有连续天数。
- 「今日计划」卡片：显示计划上床时间与计划放下手机时间（默认 22:30 / 22:45），点击任一时间即可用时钟选择器直接修改（与设置页共用同一份计划，保存后自动重排对应提醒）。
- 两个液态玻璃大按钮：「我已经上床了」「我准备放下手机了」。第一次点击直接读取当前手机时间完成打卡，无需填写任何内容；也支持提前打卡。
- 已打卡后按钮变为完成态（绿色对勾 + `已打卡 · HH:mm · 再点取消`）：再点一次按钮本身即取消该项打卡（保留另一项，连续天数与统计实时重算，并重新排上当天尚未到点的对应提醒，可随时再次点击重新打卡）；只有点击右侧「修改」才打开时间选择器修改打卡时间，不会取消打卡。
- 两次打卡都完成后，淡入显示「今天辛苦了，晚安。」卡片；取消任意一项后卡片随之收起。
- 打卡日期按 04:00 睡眠日归属：凌晨 04:00 前打卡计入前一天晚上。

### 2. 自定义计划时间
- 设置页「计划时间」或首页「今日计划」卡片中分别设置上床时间、放下手机时间，使用 Material 3 时钟表盘选择器（24 小时制）。
- 修改后立即保存到 DataStore，并自动取消旧闹钟、按新时间重排对应提醒。

### 3. 两个完全独立的本地提醒
- 两个通知渠道：`上床提醒`（「该准备上床啦，今晚早点休息。」）与 `放下手机提醒`（「放下手机吧，给自己一个安静的夜晚。」），互不影响。
- 独立开关；关闭开关立即取消对应 PendingIntent 闹钟；打开时若没有通知权限会先引导授权。
- 调度使用 `AlarmManager.setExactAndAllowWhileIdle`（已允许「闹钟和提醒」时）否则降级 `setAndAllowWhileIdle`，不依赖 App 内定时器；进程被杀、设备重启后由 `BootReceiver`（BOOT_COMPLETED / MY_PACKAGE_REPLACED / TIME_SET / TIMEZONE_CHANGED）与应用启动时恢复。
- 每个闹钟的 PendingIntent 都携带它所属的睡眠日（`reminder_day`）。到点时 `ReminderReceiver` 按该睡眠日校验：若对应打卡已完成，或这一天的该提醒已经发过，则跳过通知；随后总是按当前时间安排下一次闹钟——「当天已完成 → 自动跳到明天」，「第二天自动恢复」。即使手机时间被大幅调整导致旧闹钟延迟触发，去重与下一次排期也不会错位。
- 打卡成功后会自动撤掉当天对应类型的已发通知，并重排该提醒（顺延到明天）。
- 设置页「权限与后台」集中管理：通知权限、闹钟和提醒（精确闹钟）、后台运行（忽略电池优化），并给出 ColorOS 自启动建议；从系统设置返回时通过 ON_RESUME 自动刷新状态并重排两个闹钟（刚开启的精确闹钟权限立即生效）。

### 4. 历史记录
- 从今天往前按月份分组列出每一天：日期、周几（今天/昨天有标注）、上床时间、放下手机时间、状态标签（完整 / 部分 / 未打卡）。
- 起始日期为「首次使用日」与「最早一条记录」中较早者，中间没打卡的日子显示「未打卡」。
- 点击任意一天打开编辑弹窗：可修改、补录（只填一项即记为部分完成）、清除某一项或删除整条记录（删除有二次确认）。修改后立即重算连续天数与本周统计，并重排提醒。

### 5. 连续打卡
- 两项都完成才算完整一天；同一天只计一次；只完成一项不算完整；中断后从最近连续段重新计算。
- 非惩罚式：如果今天还没完成，连续天数按「截至昨天」计算，今天完成两次打卡后自动延续。
- 任何历史修改 / 补录 / 删除都会基于 Room 的 Flow 实时重新计算。

### 6. 每周统计
- 周一为一周起点，只统计本周一至今天。
- 周历条：一～日圆点显示完整（对勾）/ 部分（浅色圆 + 圆点）/ 未打卡 / 未来（淡显），今天有描边。
- 四张统计卡片：本周完整打卡天数、平均上床时间、平均放下手机时间、上床到放下手机的平均间隔。
- 时间平均做了跨午夜归一化：小于 12:00 的时间先加 24 小时（如 00:10 → 1450），因此 22:30 与 00:30 的平均是 23:30，而不是 11:30。
- 简单柱状图展示周一至周日每天「上床 → 放下手机」的间隔分钟数（无数据的日子显示短横线）。

### 7. 设置页
- 计划时间（上床 / 放下手机）。
- 睡前提醒独立开关，并展示对应文案与时间。
- 通知权限、闹钟和提醒、后台运行三项权限入口与实时状态。
- 主题切换：跟随系统 / 浅色 / 深色（暖白米色浅咖 / 柔和深色夜间主题）；首页右上角月亮按钮可一键在浅色与深色之间直接切换，与设置页双向同步。
- 清除本地数据：两次确认弹窗后清空 Room、DataStore、已发提醒状态与所有闹钟。
- 关于：应用名与版本号（来自 BuildConfig）。

### 8. 跨午夜与时区
- 统一由 `SleepDay` 处理：`of(epochMillis, zone)` 将 00:00–03:59 归入前一天；`instantFor(day, time, zone)` 把 04:00 之前的时间落到次日凌晨；历史编辑、补录、统计、提醒全部复用同一套换算。
- 提醒时间使用 `ZonedDateTime` 计算，夏令时 / 时区变化由系统时区数据库处理；`TIME_SET` / `TIMEZONE_CHANGED` 广播触发后台重排；前台运行时 `MainActivity` 动态监听 `TIME_CHANGED` / `TIMEZONE_CHANGED` / `DATE_CHANGED`，手动改时间后首页睡眠日立即刷新，不必等下一分钟。

### 9. 数据与隐私
- 所有数据仅保存在本机（Room 数据库 `goodnight.db` + DataStore `user_settings`），无账号、无登录、无服务器、无广告、无第三方统计 SDK。
- 权限仅 4 项：`POST_NOTIFICATIONS`（通知）、`SCHEDULE_EXACT_ALARM`（准点提醒）、`RECEIVE_BOOT_COMPLETED`（重启恢复提醒）、`REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`（后台稳定）。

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
- `app\build\outputs\apk\debug\app-debug.apk`（约 21 MB，含 debug 签名与测试用导出接收器）
- `app\build\outputs\apk\release\app-release.apk`（约 1.5 MB，已用 `keystore\goodnight-release.jks` 签名并通过 R8 压缩/资源裁剪，`apksigner verify` 通过 v2 签名校验）

> 发布签名口令保存在 `keystore.properties` 中；若要对外分发，请换成你自己的 keystore 并妥善保管。
>
> 仓库不含 `keystore\`、`keystore.properties` 与 `local.properties`：克隆后用 Android Studio 打开会自动生成本地 `local.properties`；缺少 `keystore.properties` 时 release 构建会自动跳过签名（仍可正常打包），配置自己的 keystore 并创建 `keystore.properties`（`storeFile` / `storePassword` / `keyAlias` / `keyPassword`）即可签名发布。

## 测试结果

### 单元测试（`gradle :app:testDebugUnitTest`，20 项全部通过）
- `SleepDayTest`（5 项）：04:00 睡眠日分界、凌晨时间归属前一天、`instantFor` 把凌晨时间落到次日、日期格式化/解析往返等。
- `StreakCalculatorTest`（8 项）：两项都完成才算完整一天、只完成一项不计、同一天不重复计入、中断后重算、今天未完成时不打断连续天数等。
- `StatsCalculatorTest`（7 项）：本周范围（周一起）、跨午夜时间平均（22:30 与 00:30 平均为 23:30）、平均间隔、间隔下限为 0、只统计本周等。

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
| 设置里把上床时间改为 14:45 → 提示「上床时间已更新，提醒已重新安排」，闹钟变为当天 14:45:00 精确闹钟 | 通过 |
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

测试过程截图保存在本机 `E:\AndroidDev\goodnight-shots\`（`01-home.png` … `114-release-dark-after-edit.png`，未入库）。

## 已知问题与系统权限限制说明

- **真机未验证**：整套实测在 MuMu 模拟器（Android 15 / API 35）上完成，没有 OPPO Reno14 / ColorOS 17 真机。ColorOS 的后台管理比原生 Android 更严格，首次在真机安装后建议按设置页提示，在「应用耗电管理」里允许自启动和后台运行，并保持「闹钟和提醒」「通知权限」开启。
- **通知权限**（Android 13+ 默认关闭）：未授权期间提醒不会出现。打开提醒开关时会请求授权；若已在系统里永久拒绝，会提示去系统设置开启。
- **精确闹钟 / 闹钟和提醒**（Android 12+ 新装应用默认不授予）：未允许时自动降级为 `setAndAllowWhileIdle`（系统可能延迟数分钟到 1 小时），设置页会显示红色提示并提供「去开启」。注意：撤销该权限时 Android 会直接停止应用并取消其闹钟，这是系统行为。
- **手动改时间 / 时区**：`BOOT_COMPLETED`、`MY_PACKAGE_REPLACED`、`TIME_SET`、`TIMEZONE_CHANGED` 属于 Android 8+ 仍可送达清单接收器的豁免广播，真机会触发 `BootReceiver` 重排。MuMu 模拟器以自身策略拦截了这类清单广播（`dumpsys activity broadcasts` 中可见 `skipped by policy ... blocked by mumu`），所以模拟器上是用 debug 包导出的 `BootReceiver` 显式广播验证重排逻辑；前台界面刷新由 `MainActivity` 的动态接收器完成，不受此限制。
- **强行停止**：Android 会在用户「强行停止」应用后清空它的全部闹钟并禁止接收广播，直到用户再次打开应用；打开后自动恢复全部提醒。
- **重启**：`BOOT_COMPLETED` 在开机后首次解锁时送达并重排提醒；若开机后未解锁就到了提醒时间，该次提醒要等解锁后才会弹出。
- **液态玻璃分级降级**：Android 12 以下为半透明实色表面；Android 12–12L 有模糊无折射；Android 13+ 才有完整折射/色散（`RuntimeShader`）。Backdrop 固定为 2.0.0（适配 Kotlin 2.2）；背景层 `layerBackdrop` 只能包住渐变画布，不能包住玻璃卡片，否则会形成绘制循环导致原生崩溃（参考 [Kyant0/AndroidLiquidGlass#100](https://github.com/Kyant0/AndroidLiquidGlass/issues/100)）。
- **debug 测试后门**：`app/src/debug/AndroidManifest.xml` 只在 debug 构建中把 `ReminderReceiver`、`BootReceiver` 设为 `exported=true` 以便用 adb 广播测试；release 包中两者均为 `exported=false`（已用 `aapt2 dump xmltree` 核对）。
- **构建提示**：AGP 9.3.3 对 `compileSdk = 37 + compileSdkMinor = 2` 会打印一条「建议使用更新版本 AGP 以使用 compile SDK 37.2」的警告，不影响构建与运行。
- **补录/修改不做时间顺序限制**：允许出现「放下手机」早于「上床」，此时统计中的间隔按 0 分钟计（非惩罚式），不影响完整打卡判定。
