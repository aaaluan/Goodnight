# 今夜好眠 iOS 版

与 Android 版功能对齐的 SwiftUI 客户端：每天点一下「我已经上床了」完成打卡，顺手记录「我准备放下手机了」；本地通知 + 自定义提示音 + 灵动岛 / 实时活动（ActivityKit），不需要账号、不联网，数据只保存在本机。

- 版本：1.0.0（Build 1）
- 最低系统：iOS 17.0
- 技术栈：Swift 5、SwiftUI、UserNotifications、ActivityKit + WidgetKit、AVFoundation，无第三方依赖
- Bundle ID：主应用 `com.jinye.haomian`，Widget 扩展 `com.jinye.haomian.GoodnightWidget`（可在 Xcode 中改成自己的前缀）
- URL Scheme：`goodnight://`（灵动岛 / 实时活动点击后回到首页）

> 本目录的代码是在 Windows 上编写的，编写环境没有 macOS / Xcode / Swift 工具链，**尚未在 Xcode 中编译或运行过**。请在一台安装了 Xcode 15 或更新版本的 Mac 上打开工程、选择签名 Team 后构建；首次构建如有编译错误或警告，请以 Xcode 的提示为准修正。

## 在 Mac 上构建

1. 用 Xcode 15+ 打开 `ios/Goodnight.xcodeproj`。
2. 在 `Goodnight` 与 `GoodnightWidget` 两个 target 的 **Signing & Capabilities** 里选择你的开发 Team；如果 `com.jinye.haomian` 已被占用，把两个 Bundle ID 一起改成自己的（例如 `com.example.haomian` 与 `com.example.haomian.GoodnightWidget`）。
3. 选择一台 iPhone（iOS 17+）或模拟器，运行 `Goodnight` scheme。
4. 运行单元测试：`⌘U`，或命令行 `xcodebuild test -project Goodnight.xcodeproj -scheme Goodnight -destination 'platform=iOS Simulator,name=iPhone 15'`。

说明：不需要 App Groups / 额外 Entitlements。实时活动的状态数据（标题、文案、时间、是否预览）全部放在 `ReminderActivityAttributes.ContentState` 里，由主应用与 Widget 扩展共享同一份源文件 `Goodnight/Shared/ReminderActivityAttributes.swift`。

## 目录结构

```
ios/
├── Goodnight.xcodeproj               Xcode 工程（手写 pbxproj，3 个 target + 共享 scheme）
├── Goodnight/
│   ├── GoodnightApp.swift            入口：绑定 store / 通知中心，注入中文 locale
│   ├── Info.plist                    NSSupportsLiveActivities、goodnight:// URL Scheme 等
│   ├── Models/
│   │   ├── SleepRecord.swift         打卡记录（sleepDay、bedTime、phoneDownTime）
│   │   └── ReminderModels.swift      提醒类型 / 自定义内容 / 主题 / 设置（与 Android 默认值一致）
│   ├── Domain/
│   │   ├── SleepDay.swift            04:00 睡眠日分界、日期时间格式化、问候语
│   │   ├── StreakCalculator.swift    连续打卡天数
│   │   └── StatsCalculator.swift     本周统计（周一为一周起点、跨午夜归一化、间隔）
│   ├── Store/
│   │   ├── GoodnightStore.swift      单一状态源：JSON 持久化到 Application Support，变更即重排通知
│   │   └── ReminderMediaStore.swift  音频导入到 Library/Sounds（系统通知提示音从这里按文件名读取）
│   ├── Notifications/
│   │   ├── NotificationManager.swift 通知授权、分类 / 动作按钮、未来 15 个睡眠日滚动排期、预览、动作处理
│   │   └── AudioPreviewPlayer.swift  应用内预览：AVAudioPlayer 循环播放，最长 180 秒，duckOthers
│   ├── LiveActivity/
│   │   └── LiveActivityManager.swift 启动 / 结束灵动岛与锁屏实时活动（仅前台提醒与预览时启动）
│   ├── Shared/
│   │   └── ReminderActivityAttributes.swift  主应用与 Widget 共用的 ActivityAttributes
│   ├── Theme/
│   │   ├── Palette.swift             暖白 / 夜间深色两套配色
│   │   └── Components.swift          液态玻璃卡片（ultraThinMaterial）与按钮样式
│   └── Views/
│       ├── RootView.swift            底部悬浮胶囊导航、主题切换、goodnight:// 回首页
│       ├── HomeView.swift            首页：问候、连续天数、今日计划、两个打卡按钮、晚安卡片
│       ├── HistoryView.swift         月历历史、当天详情、补录 / 修改 / 清除 / 删除
│       ├── StatsView.swift           本周统计、7 天状态条、四个统计卡、每日间隔柱状图
│       ├── SettingsView.swift        提醒开关、通知权限、系统灵动岛开关、主题、关于、清除本地数据
│       ├── ReminderContentSheet.swift 自定义提醒文字与提示音频、预览提醒
│       └── TimeEditSheet.swift       滚轮时间选择
├── GoodnightWidget/
│   ├── GoodnightWidgetBundle.swift   WidgetBundle 入口
│   ├── ReminderLiveActivity.swift    灵动岛（展开 / 紧凑 / 极简）与锁屏实时活动卡片
│   └── Info.plist
├── GoodnightTests/
│   ├── SleepDayTests.swift
│   ├── StreakCalculatorTests.swift
│   └── StatsCalculatorTests.swift
└── Goodnight/Assets.xcassets         图标（深紫底 + 米色月亮，与 Android 启动图标一致）与强调色
```

## 与 Android 版对齐的功能

- 首页打卡：两个独立玻璃按钮「我已经上床了」「我准备放下手机了」，点击即记录当前时间，再点取消；已打卡时右侧「修改」可改时间。
- 04:00 睡眠日分界：凌晨 04:00 前的打卡计入前一天；连续天数、月历、本周统计都按睡眠日计算。
- 连续坚持天数：今天未打卡不打断已有连续天数；完成上床打卡即算当天成功。
- 历史记录：月历按月翻页（最早可回到首次使用月份），查看 / 补录 / 修改 / 清除 / 删除某天记录。
- 本周统计：周一起算，打卡成功天数、平均上床 / 平均放下手机（跨午夜归一化）、平均间隔、每日间隔柱状图。
- 今日计划：计划上床（默认 22:30）与计划放下手机（默认 22:45），滚轮选择，修改后立即重排通知。
- 两个独立提醒：默认关闭；每个提醒可自定义提示文字（≤60 字，留空用默认文案）与提示音频（mp3 / wav / m4a / aac / flac / ogg 等，导入时校验格式）。
- 通知动作按钮：提醒通知上提供「我已上床 / 我放下手机了」（一键打卡）、「10 分钟后再提醒」、「关闭提醒」。
- 提醒内容页「预览提醒」：立即发一条预览通知 + 若开启灵动岛则显示预览实时活动 + 有音频时循环播放约 3 分钟，关闭页面即全部停止。
- 设置：提醒开关、通知权限状态、系统灵动岛（实时活动）开关、外观（跟随系统 / 浅色 / 深色）、关于（版本、GitHub、微信，点按复制）、清除本地数据（二次确认）。
- 主题：浅色暖白 / 深色夜间两套配色，首页右上角按钮可在浅色与深色间快速切换。

## iOS 平台差异与边界

- **实时活动 / 灵动岛只能由应用在前台收到提醒时启动**（`UNUserNotificationCenterDelegate` 的 `willPresent`）或用户在应用内点「预览提醒」时启动。手机锁屏、应用在后台或被杀掉时到点由系统本地通知送达（带提示音），灵动岛 / 实时活动不会自动弹出——iOS 的本地通知无法拉起 Live Activity（只有推送更新可以，且需要服务端与 APNs，与「不联网」原则冲突）。预览的实时活动会立即结束，真实提醒的实时活动在用户点任意动作按钮后结束；不点按钮时实时活动展示至系统超时（约 8 小时锁屏 / 4 小时灵动岛）。
- **提示音由系统通知播放**：自定义音频放在 `Library/Sounds`，以 `UNNotificationSound(named:)` 引用；iOS 对通知提示音时长上限约 30 秒（超长会被截断），wav / caf / aiff 最稳妥，mp3 / m4a 等有时不被识别为通知声音而回落默认提示音。应用内预览使用 `AVAudioPlayer` 循环播放约 3 分钟，不受此限制。若像 Android 一样希望到点持续响铃，可考虑后续增加 `AVAudioSession` 后台播放或推送；当前版本没有常驻后台播放。
- **勿扰模式**：通知使用 `.timeSensitive`（时间敏感），用户可在系统设置里允许「今夜好眠」穿透专注模式；不像 Android 的 `AlarmManager.setAlarmClock` 那样绝对保证响铃。
- **没有「开机 / 改时间后恢复」问题**：iOS 系统负责持久化已排期的本地通知（待处理请求最多 64 条，本应用滚动排期 17 天 × 2 个提醒，远低于上限），应用每次回到前台会重新校准排期。
- **连接耳机**：系统通知提示音会自动从当前输出设备（包括蓝牙 / 有线耳机）播放，无需应用内路由。
- **灵动岛仅 iPhone 14 Pro 及以上机型**有硬件区域；其他 Face ID 机型与 iPad 显示为锁屏实时活动卡片。设置里的「系统灵动岛（实时活动）」是同一个开关。

## 测试

`GoodnightTests` 包含三组纯逻辑单测（不依赖 UI 与系统权限）：

- `SleepDayTests`：04:00 边界归属、key 与日期往返、跨月 / 跨年平移、睡眠日 + 分钟换算到真实时间、HH:mm 格式化。
- `StreakCalculatorTests`：连续天数、今天未打卡不打断、断签归零、只记放下手机不计入、跨月连续。
- `StatsCalculatorTests`：周一为一周起点、跨午夜归一化、格式、跳过未来日期与不完整天数、平均与间隔计算。

## 已知验证边界

- 本仓库编写环境为 Windows，无 Xcode / Swift 编译器，**以上代码没有经过编译、单元测试或真机运行**；逻辑与 Android 版已有的 42 个单测保持一致，但 Swift 实现仍可能在首次编译时暴露拼写、API 可用性或类型推断问题，需要 Mac 上修正后再判断功能是否正常。
- 真机功能（通知到点弹出、自定义提示音、动作按钮、灵动岛 / 实时活动展示、深浅色外观）均待有 Mac / iPhone 后验证。
