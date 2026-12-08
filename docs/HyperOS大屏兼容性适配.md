# 小米澎湃OS 适配说明（大屏 / 折叠 / 平板 / 车机边界）

> 发行：v1.10.0 起并入统一包 `main`（原 `hyperos` 分支已合并并删除，历史提交仍可通过 tag `v1.9.4-hyperos` 追溯）
> 依据：小米澎湃OS开发者平台官方文档
> - [大屏应用 UX 体验标准 pId=2040](https://dev.mi.com/xiaomihyperos/documentation/detail?pId=2040)
> - [大屏应用 UX 设计指南 pId=2041](https://dev.mi.com/xiaomihyperos/documentation/detail?pId=2041)
> - [断点适配逻辑 pId=2164](https://dev.mi.com/xiaomihyperos/documentation/detail?pId=2164)
> - [大屏适配技术指南 pId=2043](https://dev.mi.com/xiaomihyperos/documentation/detail?pId=2043)
> - [大屏设备适配说明 pId=1484](https://dev.mi.com/xiaomihyperos/documentation/detail?pId=1484)
> - [android T 无 AndroidX 实现悬停监听 pId=2046](https://dev.mi.com/xiaomihyperos/documentation/detail?pId=2046)
> - [小部件设计规范 pId=1664](https://dev.mi.com/xiaomihyperos/documentation/detail?pId=1664)
> - [大字体 pId=1632](https://dev.mi.com/xiaomihyperos/documentation/detail?pId=1632) / [暗色 pId=1595](https://dev.mi.com/xiaomihyperos/documentation/detail?pId=1595)
> - [Audio 接口 pId=1640](https://dev.mi.com/xiaomihyperos/documentation/detail?pId=1640) / [MiHaptic pId=1526](https://dev.mi.com/xiaomihyperos/documentation/detail?pId=1526)
>
> 验收用例见 [HyperOS大屏验收清单.md](HyperOS大屏验收清单.md)。本文只写「代码里怎么落的」，不代替真机验收。

## 0. 一句话范围

应用是**手机形态的背单词工具**：纯 Java + XML、无 Gradle、无 AndroidX、无 WebView、无相机、无账号体系、无视频播放。
因此本次适配的重点是 **L3 基础适配 + L2 完美适配的技术项**，L1 里能独立落地的（画中画、标准媒体播控、系统字体、无障碍、多语言）已实现，需要厂商 SDK / 企业资质的（应用接力、小米妙播、相机生态引擎、通行密钥、小米账号、超级岛）**明确不接入、不宣称**。

## 1. 断点与布局

| 能力 | 实现 | 位置 |
| --- | --- | --- |
| 断点判定（600 / 840dp，按**当前窗口**而非屏幕） | `WindowSize.widthDp/widthClass`，API 30+ 用 `WindowMetrics`，以下用 `Configuration` + `DisplayMetrics` 回退 | `util/WindowSize.java` |
| 高度断点（480 / 900dp，备用） | `WindowSize.heightClass` | 同上 |
| ≥840dp 侧边导航取代底部导航 | 布局内置 `nav_rail`（88dp，图标+文字，选中态同底部导航）；`applyWindowLayout()` 切换 rail / bottom 并保持同一 `currentTab` | `res/layout/activity_main.xml`、`MainActivity` |
| 内容限宽居中（Medium 720dp / Expanded 880dp） | 主界面用内容边距；内页 `Ui.capContentWidth`、`Ui.adaptiveContentWidth`（宽度变化自重算，不依赖重建） | `MainActivity.applyWindowLayout`、`util/Ui.java` |
| 大屏「增列」 | Expanded 断点首页切到 `panel_home_wide.xml`：左列问候/今日主卡/统计，右列复习/拼写/词汇森林/每日一句，两列独立滚动；跨断点时重建并重绑事件 | `res/layout/panel_home_wide.xml`、`MainActivity.rebuildHomeIfNeeded` |
| 组件不被横向拉伸 | 底部导航容器左右补白至最大 520dp；弹窗/Sheet 限宽 480/520dp | `MainActivity`、`ui/OppoDialog`、`ui/OppoSheet`、`ui/OppoTimePicker`、`ui/UpdateNoticeDialog` |
| 单行字数/图片尺寸 | 限宽 + `sp` 文本 + 首页双列；长释义按 2 行省略 | 各面板 |

## 2. 旋转、折叠、多窗口的连续性

- `AndroidManifest.xml`
  - `application`：`android:resizeableActivity="true"`、`LandscapeForPad=true`、`android.supports_size_changes=true`、`miui.supportAppContinuity=true`。
  - 所有 Activity：移除 `screenOrientation="portrait"`，统一
    `configChanges="orientation|screenSize|screenLayout|smallestScreenSize|density|keyboard|keyboardHidden|navigation"`。
    `density` 覆盖投屏；`keyboard|navigation` 覆盖外接键鼠插拔不重启。
- 方向策略：`WindowSize.applyOrientation()`（官方 2.2 示例）——长宽比 > 16:9 的窄长屏锁竖屏，平板/折叠内屏/接近方形窗口不锁；在 `onCreate` 与 `onConfigurationChanged` 都重算。
- 不重启路径的界面刷新：`MainActivity.onConfigurationChanged` 重新计算断点、重建首页（跨断点）、重放 inset、刷新折叠避让；`LearnActivity` 同步 hover 布局与操作区。
- 会被重建的路径（深浅色、字体档位）状态兜底：
  - `MainActivity.onSaveInstanceState` 保存当前 tab；
  - `LearnActivity.onSaveInstanceState` 保存 **队列（词 + isNew/redo/spell 标记）、当前序号、答题/正确/新学/复习/重排计数、开始时间、题型、已输入拼写**，恢复后重建同一题并回填输入框。
- 多窗口：`onMultiWindowModeChanged` 重算断点与折叠避让；小窗/分屏下折痕坐标不可信，主动跳过折痕分栏（防误判）。

## 3. 悬停（半折）监听与布局

- `util/FoldPosture.java`：官方 **pId=2046** 过渡方案
  - 监听 `Settings.Global` 的 `display_features`（`ContentObserver`），解析 `fold|hinge-[l,t,r,b]-flat|half-opened`；
  - 按官方 demo 做 **rotation=0 → 当前方向** 的坐标交换；
  - 输出物理姿态（TABLETOP / BOOK）、屏幕上折痕方向、折痕厚度（含 16dp 最小避让）。
- `MainActivity.applyFoldAdjustment()`：半开时把内容与导航分置折痕两侧（横折：内容在上、导航在下；竖折：内容在左、导航在左半屏），折痕附近不留内容。
- `LearnActivity.applyHoverLayout() + syncHoverDock()`：
  - 折痕另一侧生成「操作区」dock，镜像当前阶段的主要操作（选项 A–D / 记住了 / 继续 / 提交拼写 + 提示 / 结果页三个按钮），内容区只留阅读；
  - 折痕尺寸异常（<150dp 或 >78%）时退回单侧 + 避让，不做激进分栏。
- 取不到 `display_features`（部分机型/权限）时安全降级为无折叠特征，界面即普通自适应布局。

## 4. 输入：键鼠、触摸板、遥控器

| 项 | 实现 |
| --- | --- |
| 悬停态 / 聚焦态 | `Input.enhance()` 递归给可点击/可聚焦控件加 hover 与 focus 反馈（轻微放大 + 抬升），触屏不受影响 |
| 初始焦点 | 非触屏模式（`!isInTouchMode()`）下主界面把焦点放到当前 tab；触屏不抢焦点 |
| 走焦合理性 | 所有可点击控件强制 `focusable`，原生 focus search 顺序按布局层级 |
| 键盘快捷键 | MainActivity：`Ctrl/Alt + 1–4` 切 tab；LearnActivity：`1–4` 选选项、`Enter/DPAD_CENTER` 触发主操作（输入框聚焦时不拦截，避免抢走打字） |
| 滚轮 | 各页均为 `ScrollView`/`ListView`，系统原生支持；无横向列表 |
| 右键 | 本应用无上下文操作，**不做自定义右键菜单**（验收按不适用记录） |
| 外接键盘插拔 | `configChanges` 含 `keyboard`，不重启；输入法与物理键盘切换由系统处理 |

## 5. 视觉与系统设置

- **挖孔/刘海**：`Ui.padTop/​padVertical` 取 `statusBars | displayCutout` 的并集内边距（API 28+ 单独取 cutout）。
- **暗色**：`values-night` 全量色板 + `forceDarkAllowed=false`；`#0B151A` 深底，避免纯黑刺眼；对比度按 WCAG 2.1 AA 复核（正文 4.5:1、大字/图形 3:1），详情见 [小米字体与暗色适配.md](小米字体与暗色适配.md)。
- **系统字体大小**：全量 `sp`；固定高度容器改为 `wrap_content + minHeight`（导航、设置行、时间步进按钮），200% 字号不裁切；行距倍数随字号等比放大。
- **显示大小 / 投屏 density**：`density` 进 `configChanges`，宽度变化由 `adaptiveContentWidth` 与断点重算兜底。
- **系统栏沉浸**：`Ui.edgeToEdge`（透明状态栏/导航栏、浅色图标跟随明暗、cutout 全屏布局）。
- **多语言**：默认资源（`values/`）为英文，中文在 `values-zh/`，`values-en/` 与默认一致；共 283 条 key 一一对应。系统语言为中文显示中文，其余语言（法/日/德…）按 2040 L1 要求回落英文。
- **无障碍**：图标按钮补 `contentDescription`，装饰 Emoji/分隔线/进度条设 `importantForAccessibility="no"`，Switch 有名称，热力图有整体描述，触控目标 ≥48dp；输入框补 `importantForAutofill` 语义。

## 6. 通知、小部件、桌面

- **通知与状态栏**：通道「学习提醒」、单色小图标（22dp 居中、状态栏安全边距）、固定标题、单行正文 + BigText、`CATEGORY_REMINDER`、固定通知 id、`immutable` PendingIntent；Android 13 未授权直接返回且不影响主流程。另修复「通知异常导致每日提醒链断掉」的隐患（`ReminderReceiver` 两步分别 try/catch）。详见 [小米通知与状态栏适配.md](小米通知与状态栏适配.md)。
- **桌面小部件**：2×2 / 4×2 / 4×4 三种形态，按 `AppWidgetOptions` 的 minWidth/minHeight 选布局；`onAppWidgetOptionsChanged` 拖拽改尺寸即重建；内部无滚动、无输入；整卡与动作按钮分别有可读描述。详见小部件实现与 `widget/WidgetUpdater.java`。
- **桌面图标 / 快捷方式**：自适应图标补 monochrome 单色层（Android 13 主题图标）；长按图标 3 个静态快捷方式（开始学习 / 复习 / 模拟考试），`meta-data` 挂在 `MainActivity` 内。详见 [小米桌面适配.md](小米桌面适配.md)。

## 7. Level 1 独家体验

| 官方 L1 项 | 状态 | 说明 |
| --- | --- | --- |
| 画中画（PiP） | ✅ 已接入 | 「我的 → 单词浮窗」进入 `WordPipActivity`：16:9 画中画，轮播待复习单词，8 秒换词，点画面回到词芽。非视频应用也能用 PiP 做「边做事边背词」 |
| 系统媒体播放控制 | ✅ 已接入 | `system/PronounceSession`：标准 `MediaSession` + `MediaStyle` 通知，播控中心/蓝牙耳机可播放、暂停、上一词、下一词；元数据展示当前单词。小米妙播等系统侧能力识别标准会话，无需私有 SDK |
| 响应系统字体大小 | ✅ | 见第 5 节 |
| 无障碍模式（TalkBack / 自动填充 / 色彩） | ✅ 基本项 | TalkBack 标签、焦点顺序、自动填充语义；输入框不使用颜色单独传达状态 |
| 多语言（中英） | ✅ | `values-en` 全量 |
| 应用接力 / 小米妙播 / 相机生态引擎 / 通行密钥 / 小米账号 | ⛔ 不接入 | 需厂商签名级 SDK、账号授权或企业资质，且会改变「无账号、核心离线、无第三方 SDK」的隐私现状；对外材料不得写「已支持」 |
| 超级岛（OS2 焦点通知 / OS3） | ⛔ 不接入 | 需要小米通知模板与系统侧能力，当前版本无持续任务模型（背单词是短时任务），强行接入属滥用 |

## 8. 不适用项（明确写清，避免验收误判）

- 车机：音频焦点 / 行车防分心 / 系统播放器 / 柔性桌面——应用无车机分发计划，未做。
- 手写笔压感笔迹：无手写、绘图、标注功能。
- 跨应用拖放接收：无可接收内容的目标区域（输入框从拖放接收文本无产品语义）。
- WebView 适配、Jetpack Compose 适配：工程内无 WebView、无 Compose。
- Activity Embedding / 平行视窗：无 AndroidX，采用真响应式布局覆盖分屏、小窗、自由窗口；不申请 `embedded` 标记。
- 媒体收藏 / 歌词接口：单词发音无「收藏」「歌词」概念；播控只提供播放控制与元数据。

## 9. 构建与版本

- 版本号沿用 `1.9.0 (versionCode 11)`，包名 `com.zhanci.app` 不变（保证覆盖安装保留学习数据）。
- 本分支另附三份静态验收报告：`docs/HyperOS静态验收报告-资源与打包.md`、`docs/HyperOS静态验收报告-标准对照.md`，以及 `docs/HyperOS大屏验收清单.md`（真机矩阵）。
- 本分支预览包：`dist/ciya-1.9.0-hyperos-preview.apk`，**用临时预览密钥签名**，仅用于安装验收，不可覆盖已安装的正式版（正式发布须用仓库外的原签名密钥重新构建）。
- 编译校验：`aapt2 compile/link` + `javac`（android-35）+ `d8` + `zipalign` + `apksigner verify` 全通过；未做真机/模拟器运行验证。

## 10. 待真机验证（不要写成已通过）

1. 折叠内屏（Medium）展开/合起、半开 Tabletop/Book：内容与操作区是否正确分置折痕两侧，`display_features` 是否可读。
2. 平板横屏（Expanded）：侧边导航是否出现、首页双列是否溢出、跨 840dp 拖动窗口是否只在边界切一次。
3. 分屏 / 小窗：`onMultiWindowModeChanged` 后断点是否按窗口宽度（而不是屏幕）重算。
4. 外接键鼠：悬停/聚焦反馈、`Ctrl+Alt+1–4`、`1–4` 选项、Enter 主操作、Tab 走焦。
5. 字体 5 档 + 显示大小 3 档：导航/设置行/时间选择器不裁切。
6. 深色：对比度、状态栏图标明暗、`forceDarkAllowed=false` 是否被系统再次加深。
7. 通知：HyperOS 通知样式、每日提醒到达率、13+ 未授权路径。
8. 小部件：2×2 / 4×2 / 4×4 拖拽切换、深色桌面可读性、TalkBack 描述。
9. 画中画：进入/退出、8 秒轮播、点击回到应用；播控：耳机上一词/下一词、锁屏控制。
10. 快捷方式：长按图标 3 项是否正常拉起（`LearnActivity`/`ExamActivity` 已设 `exported=true` 以满足桌面拉起）。
