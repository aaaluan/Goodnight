# 今夜好眠 iOS 版

与 Android 版功能对齐的 SwiftUI 客户端：每天点一下「我已经上床了」完成打卡，顺手记录「我准备放下手机了」；本地通知 + 自定义提示音 + 灵动岛 / 实时活动（ActivityKit），不需要账号、不联网，数据只保存在本机。冷启动以古风宣纸卷轴逐字书写当日诗词，首页常驻「今日诗词」卡片；长按卡片上的「好眠」朱印还有一封彩蛋信。

- 版本：1.1.0（Build 2）
- 最低系统：iOS 17.0
- 技术栈：Swift 5、SwiftUI、UserNotifications、ActivityKit + WidgetKit、AVFoundation，无第三方依赖
- Bundle ID：主应用 `com.jinye.haomian`，Widget 扩展 `com.jinye.haomian.GoodnightWidget`（可在 Xcode 中改成自己的前缀）
- URL Scheme：`goodnight://`（灵动岛 / 实时活动点击后回到首页）

> 本目录的代码在 Windows 上编写，已通过仓库自带的 GitHub Actions 工作流（`.github/workflows/ios.yml`，macOS 构建器 + Xcode）完成编译、跑通全部单元测试，并归档出未签名 IPA；**尚未在真机或模拟器上人工运行界面与通知功能**，真机行为待有 iPhone 后验证。

## 在 Mac 上构建

1. 用 Xcode 15+ 打开 `ios/Goodnight.xcodeproj`。
2. 在 `Goodnight` 与 `GoodnightWidget` 两个 target 的 **Signing & Capabilities** 里选择你的开发 Team；如果 `com.jinye.haomian` 已被占用，把两个 Bundle ID 一起改成自己的（例如 `com.example.haomian` 与 `com.example.haomian.GoodnightWidget`）。
3. 选择一台 iPhone（iOS 17+）或模拟器，运行 `Goodnight` scheme。
4. 运行单元测试：`⌘U`，或命令行 `xcodebuild test -project Goodnight.xcodeproj -scheme Goodnight -destination 'platform=iOS Simulator,name=iPhone 15'`。

说明：不需要 App Groups / 额外 Entitlements。实时活动的状态数据（标题、文案、时间、是否预览）全部放在 `ReminderActivityAttributes.ContentState` 里，由主应用与 Widget 扩展共享同一份源文件 `Goodnight/Shared/ReminderActivityAttributes.swift`。

## 云端构建与未签名 IPA（GitHub Actions）

仓库提供 `.github/workflows/ios.yml`：推送到 `ios/**` 或在 Actions 页面手动运行（workflow_dispatch）时，在 GitHub 免费的 macOS 构建器上依次执行：

1. 运行单元测试：`xcodebuild test -project ios/Goodnight.xcodeproj -scheme Goodnight -destination "id=<可用 iPhone 模拟器 UDID>" CODE_SIGNING_ALLOWED=NO CODE_SIGNING_REQUIRED=NO`
2. 归档 Release（不签名）：`xcodebuild archive -configuration Release -destination 'generic/platform=iOS' -archivePath build/Goodnight.xcarchive CODE_SIGNING_ALLOWED=NO CODE_SIGNING_REQUIRED=NO CODE_SIGN_IDENTITY="" DEVELOPMENT_TEAM=""`
3. 把 `Goodnight.app` 放进 `Payload/` 压缩成 `build/Goodnight-unsigned.ipa`
4. 以 artifact `Goodnight-unsigned-ipa` 上传，在 Actions 运行页面底部下载

未签名 IPA 不能直接装进 iPhone，需要每个人用**自己的 Apple ID** 在电脑上签名后安装，见下节。

## 给朋友安装：用免费 Apple ID 自签（Windows + Sideloadly）

免费的 Apple ID 无法由别人代签后「直接安装」：临时签名只认签它的那台设备、7 天过期，所以每个使用的人要在自己的电脑上用**自己的 Apple ID** 签一次（不需要共享任何账号密码）：

1. 安装 [Apple 官网版 iTunes](https://www.apple.com/itunes/download/win64)（**不要** Microsoft Store 版，已装商店版需先卸载；Sideloadly 依赖它的驱动）和 [Sideloadly](https://sideloadly.io/)（Windows 64 位）。
2. 数据线连接 iPhone，手机弹「要信任此电脑吗？」点**信任**并输入锁屏密码；Sideloadly 的 iDevice 栏出现设备名。
3. 把 `Goodnight-unsigned.ipa` 拖进 Sideloadly 的 IPA 框，Apple ID 填自己的邮箱，点 **Start**。
4. 按提示输入 Apple ID 密码（只发给 Apple 服务器）和双重认证验证码；完成后手机桌面出现「今夜好眠」。
5. 首次打开会提示未受信任：iPhone **设置 → 通用 → VPN 与设备管理** → 点自己的 Apple ID → **信任**，再打开应用。
6. 首次打开时允许通知；在专注模式 / 勿扰里允许「时间敏感」通知，提醒才能按时弹出。

注意事项：

- 免费账号限制：签名 7 天有效，到期后应用打不开，用同一 Apple ID + 同一 IPA 重新连电脑签一次即可（覆盖安装，数据不丢，**不要卸载应用**）；最多同时装 3 个自签 App；Widget 扩展也会占用一个 App ID 名额（免费账号每周可建 10 个）。
- 不要把 Apple ID 密码发给别人代签（包括发 IPA 的人）。
- 2026 年 10–11 月起 Apple 登录接口曾大面积拒绝第三方签名工具（Sideloadly / SideStore / AltStore 报 503、登录失败等）。遇到时稍后重试或换网络，也可改用同类工具（如 iloader、爱思助手「IPA 签名」；嫌每周重签麻烦可用 SideStore / AltStore 自动续签）。
- 想要「发个链接点一下就能装、90 天内不用管」，只有 Apple Developer Program（$99/年）的 TestFlight 或 Ad Hoc 分发。
- 应用被锁屏 / 后台 / 杀掉时到点只有系统本地通知 + 提示音，灵动岛 / 实时活动不会自动弹出（iOS 系统限制，见下文「iOS 平台差异与边界」）。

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
│   │   ├── StatsCalculator.swift     本周统计（周一为一周起点、跨午夜归一化、间隔）
│   │   ├── Poem.swift                诗词模型与内置诗库 PoemLibrary（115 首公版古诗词，与 Android 版同一份诗库）：含节日 / 节气 → 相关诗词映射与按日期取优先诗词
│   │   ├── PoemDeck.swift            每日抽诗（洗牌袋）：一轮内不重复、重洗不与前一天撞诗、当日固定；传入优先诗词时从牌堆候选中优先抽取，另含可复现随机数 SeededGenerator
│   │   ├── ChineseCalendar.swift     农历换算（1900-01-31–2100-12-31）、农历节日（闰月不重复过节）、二十四节气（2000–2099，寿星公式 + 例外年修正）、年月 YearMonth
│   │   └── Letter.swift              彩蛋信件的文案（收信人、正文、祝愿、署名、日期）
│   ├── Store/
│   │   ├── GoodnightStore.swift      单一状态源：JSON 持久化到 Application Support，变更即重排通知
│   │   ├── ReminderMediaStore.swift  音频导入到 Library/Sounds（系统通知提示音从这里按文件名读取）
│   │   └── PoemStore.swift           每日诗词状态：洗牌袋牌堆持久化到 poem.json，按日历日（非 04:00 睡眠日）取诗，节日 / 节气优先相关诗词
│   ├── Notifications/
│   │   ├── NotificationManager.swift 通知授权、分类 / 动作按钮、未来 15 个睡眠日滚动排期、预览、动作处理
│   │   └── AudioPreviewPlayer.swift  应用内预览：AVAudioPlayer 循环播放，最长 180 秒，duckOthers
│   ├── LiveActivity/
│   │   └── LiveActivityManager.swift 启动 / 结束灵动岛与锁屏实时活动（仅前台提醒与预览时启动）
│   ├── Shared/
│   │   └── ReminderActivityAttributes.swift  主应用与 Widget 共用的 ActivityAttributes
│   ├── Theme/
│   │   ├── Palette.swift             暖白 / 夜间深色两套配色
│   │   └── Components.swift          液态玻璃卡片（ultraThinMaterial）、按钮样式与可换行 FlowLayout
│   └── Views/
│       ├── RootView.swift            底部悬浮胶囊导航、主题切换、goodnight:// 回首页；启动动画盖层与 560pt 居中限宽、Dynamic Type 上限
│       ├── PoemSplashView.swift      古风诗词启动动画：宣纸 / 明月 / 远山画布，竖排从右往左逐字浮现（150ms/字、3.2–5.6 秒），钤「好眠」朱印后停留 2.4 秒再 0.9 秒淡出；轻触跳过
│       ├── HomeView.swift            首页：问候、连续天数、今日计划、两个打卡按钮、晚安卡片、今日诗词卡片
│       ├── DailyPoemCard.swift       今日诗词卡片（竖排从右往左）与「好眠」朱印 SealBadge；长按朱印弹出彩蛋信件
│       ├── LetterSheet.swift         彩蛋「一封信」：宣纸底、竖排章节 + 正文 + 署名 + 朱印
│       ├── HistoryView.swift         月历历史（2000-01 – 2099-12 跨年选择器、节日 / 节气标注、未来年月查看）、当天详情、补录 / 修改 / 清除 / 删除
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
│   ├── StatsCalculatorTests.swift
│   ├── PoemLibraryTests.swift
│   ├── PoemDeckTests.swift
│   ├── ChineseCalendarTests.swift
│   └── LetterTests.swift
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
- 古风诗词启动动画（1.1.0 同步 Android 1.8.0）：冷启动以宣纸卷轴呈现当日诗词——竖排、从右往左逐字浮现（逐字 150ms，整首约 3.2–5.6 秒），落款处钤「好眠」朱印，整首停留约 2.4 秒后约 0.9 秒淡出进入首页；轻触任意处跳过；从提醒通知 / `goodnight://` 打开时不播放。
- 今日诗词卡片（1.1.0 同步）：首页常驻展示今天这首诗词（竖排从右往左 + 「好眠」朱印 + 朝代·作者《题名》落款）。115 首公版诗库洗牌袋抽取：每天一首、当天固定，一轮 115 天内不重复，新一轮首日不与前一天重复；农历节日与二十四节气当天优先从牌堆抽取相关诗词。
- 历史跨年查询与节日 / 节气（1.1.0 同步 Android 1.7.0 / 1.8.0）：轻点历史页顶部年月打开「选择年月」弹窗，可在 2000 年 1 月 – 2099 年 12 月（含未来年月）间任意切换，显示该年每月记录天数；日历日期格下方与图例下方标出农历节日（朱红）与二十四节气（青绿）；未来月份仅供查看，日期不可点；当天详情副标题注明节日 / 节气名称。
- 多机型适配（1.1.0 同步）：主内容与底部导航在大屏 iPhone / iPad 上居中限宽 560pt；Dynamic Type 上限 `.xxxLarge`，避免超大字号撑破日历格与月份磁贴。

## 彩蛋：长按「好眠」朱印，一封信

在首页「今日诗词」卡片右上角有一枚「好眠」小朱印，**长按约 0.45 秒**（或使用 VoiceOver 的「查看一封信」自定义动作）会弹出一封宣纸底、宋体排版的「一封信」，可上下滚动，「收起」关闭。信件文案以 `ios/Goodnight/Domain/Letter.swift` 为准（公开仓库中可见，仅作彩蛋，不联网、不外发）。此彩蛋为 iOS 专属，Android 版不包含。

## iOS 平台差异与边界

- **实时活动 / 灵动岛只能由应用在前台收到提醒时启动**（`UNUserNotificationCenterDelegate` 的 `willPresent`）或用户在应用内点「预览提醒」时启动。手机锁屏、应用在后台或被杀掉时到点由系统本地通知送达（带提示音），灵动岛 / 实时活动不会自动弹出——iOS 的本地通知无法拉起 Live Activity（只有推送更新可以，且需要服务端与 APNs，与「不联网」原则冲突）。预览的实时活动会立即结束，真实提醒的实时活动在用户点任意动作按钮后结束；不点按钮时实时活动展示至系统超时（约 8 小时锁屏 / 4 小时灵动岛）。
- **提示音由系统通知播放**：自定义音频放在 `Library/Sounds`，以 `UNNotificationSound(named:)` 引用；iOS 对通知提示音时长上限约 30 秒（超长会被截断），wav / caf / aiff 最稳妥，mp3 / m4a 等有时不被识别为通知声音而回落默认提示音。应用内预览使用 `AVAudioPlayer` 循环播放约 3 分钟，不受此限制。若像 Android 一样希望到点持续响铃，可考虑后续增加 `AVAudioSession` 后台播放或推送；当前版本没有常驻后台播放。
- **勿扰模式**：通知使用 `.timeSensitive`（时间敏感），用户可在系统设置里允许「今夜好眠」穿透专注模式；不像 Android 的 `AlarmManager.setAlarmClock` 那样绝对保证响铃。
- **没有「开机 / 改时间后恢复」问题**：iOS 系统负责持久化已排期的本地通知（待处理请求最多 64 条，本应用滚动排期 17 天 × 2 个提醒，远低于上限），应用每次回到前台会重新校准排期。
- **连接耳机**：系统通知提示音会自动从当前输出设备（包括蓝牙 / 有线耳机）播放，无需应用内路由。
- **灵动岛仅 iPhone 14 Pro 及以上机型**有硬件区域；其他 Face ID 机型与 iPad 显示为锁屏实时活动卡片。设置里的「系统灵动岛（实时活动）」是同一个开关。

## 测试

`GoodnightTests` 包含七组纯逻辑单测（共 58 个用例，不依赖 UI 与系统权限），已由 GitHub Actions 的 `xcodebuild test` 在 iPhone 模拟器上全部跑通：

- `SleepDayTests`（7）：04:00 边界归属、key 与日期往返、跨月 / 跨年平移、睡眠日 + 分钟换算到真实时间、HH:mm 格式化。
- `StreakCalculatorTests`（6）：连续天数、今天未打卡不打断、断签归零、只记放下手机不计入、跨月连续。
- `StatsCalculatorTests`（6）：周一为一周起点、跨午夜归一化、格式、跳过未来日期与不完整天数、平均与间隔计算。
- `PoemLibraryTests`（8）：诗库规模、id / 题名唯一、每首格式（行数、每行 2–9 字、无空白、字数与落款）、按 id 查找、fallback 稳定且一轮覆盖全库、节日 / 节气均有相关诗词、新增诗全部带节日 / 节气标签、节日 / 节气当天优先诗词。
- `PoemDeckTests`（17）：首抽入袋、同日固定、整轮不重复且每首恰好一次、新一轮不与前一天撞诗、多轮连续不回溯、诗库删减清理牌堆、牌堆耗尽重洗不撞诗、单首 / 空库边界、优先诗词（在堆 / 已抽过 / 不重复前一天 / 同日固定 / 高频优先仍整轮覆盖）。
- `ChineseCalendarTests`（12）：农历换算锚点（含闰月）、1900–2100 范围、2024–2027 节日日期、除夕随腊月大小、闰月不过节、2000–2099 二十四节气日期表（含 2026 年等）、公开例外年修正、100 年节气顺序完整、节气与节日同日节日在前、月内节日节气排序、显示名与种类、YearMonth 跨年翻月与比较。
- `LetterTests`（2）：信件五段文案逐字保持、正文为整段（无空白、无句号）。

## 已知验证边界

- 已通过 GitHub Actions 的 macOS 构建器（Xcode）编译主应用、Widget 扩展与测试三个 target，单元测试全部通过，并成功归档未签名 IPA；Windows 本机没有 Xcode，编译与测试结论来自 CI 日志。
- **尚未在 iPhone 真机或模拟器上人工运行**：界面布局与交互（含启动诗词动画的节奏、今日诗词卡片竖排版式、彩蛋信件弹层、历史跨年选择器与节日 / 节气标注、宽屏与大字适配）、通知到点弹出、自定义提示音、动作按钮、灵动岛 / 实时活动展示、深浅色外观等实际表现均未人工验证；首次在真机上运行若发现问题，请以 Xcode 与设备日志为准修正。
