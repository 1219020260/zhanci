# HyperOS 大屏静态验收报告（2040 体验标准逐条对照）

> **本报告是静态验收，未接真机、未跑 UI。** 凡标「已实现」均为「源码/资源/APK 清单里能查到对应实现」，不等于真机通过。
> 需要实机确认的条目集中列在第 3 节。

| 项 | 内容 |
| --- | --- |
| 工程 | `C:/Users/12190/Desktop/Tomorrow-xiaomi` |
| 分支 / 提交 | `main`（v1.10.0 统一包；原始适配提交 `4059fae` 仍在历史中） |
| 验收产物 | `dist/ciya-1.9.0-hyperos-preview.apk`（临时预览密钥签名） |
| 依据标准 | [pId=2040 大屏应用 UX 体验标准](https://dev.mi.com/xiaomihyperos/documentation/detail?pId=2040)、[pId=2041 大屏 UX 设计指南](https://dev.mi.com/xiaomihyperos/documentation/detail?pId=2041)，辅以 [pId=2043 大屏适配技术指南](https://dev.mi.com/xiaomihyperos/documentation/detail?pId=2043)、[pId=2046 悬停监听](https://dev.mi.com/xiaomihyperos/documentation/detail?pId=2046) |
| 验收方式 | 读源码 + 资源 + `aapt2 dump badging / xmltree / resources`（只读）；未修改任何代码/资源/清单 |
| 结论口径 | 已实现 / 部分 / 不适用 / 未实现（**未实现 = 代码里完全没有对应实现且本应实现**） |

---

## 0. 结论摘要

共核对 2040 条目 **45 条**（L3 14 / L2 16 / L1 15）。

| 等级 | 已实现 | 部分 | 不适用 | 未实现 | 小计 |
| --- | --- | --- | --- | --- | --- |
| L3 基础适配 | 7 | 4 | 3 | 0 | 14 |
| L2 完美适配 | 10 | 3 | 3 | 0 | 16 |
| L1 独家体验 | 1 | 5 | 9 | 0 | 15 |
| **合计** | **18** | **12** | **15** | **0** | **45** |

**一句话**：L3/L2 的技术骨架扎实（清单、断点、折叠、键鼠、暗色、限宽都有真实代码，且 APK 与源码一致）；扣分集中在两类：**① 只能真机判定的显示类项（黑边/截断/接缝）被写成"已适配"；② L1 的多语言英文兜底与无障碍细节存在「文档写了、代码没做到」的偏差**，第 2 节逐条给出。

---

## 1. 主表（2040 条目逐条）

### 1.1 Level 3 基础适配

| # | 2040 条目 | 结论 | 证据（文件:行 / 命令输出） |
| --- | --- | --- | --- |
| L3-1 | **屏幕尺寸适配**：界面始终填满可用区域、四周无黑边；元素不重叠、不被边缘不合理截断 | **部分** | 无任何尺寸限制属性：`grep maxAspectRatio\|minAspectRatio\|largestWidthLimit` 无命中；`AndroidManifest.xml:28` `resizeableActivity="true"`；`activity_main.xml:3-6` 根 FrameLayout `match_parent` + `bg_fluid_app` 渐变铺满。**但** `MainActivity.java:332-336` 在 ≥600dp 给 `contentFrame` 加左右 margin，而动画背景 `FluidBackgroundView` 是挂在 `contentFrame` 内（`MainActivity.java:228-229`），大屏会出现「动画背景 vs 根渐变」的接缝，属视觉待确认项；"元素不重叠/不截断"静态无法判定 → 真机 |
| L3-2 | **旋转方向适配**：至少 1 竖 + 全部 2 个横屏方向 | **部分** | 清单层已无方向锁：`grep -rn screenOrientation` 无命中，`aapt2 dump xmltree` 也无该属性。运行时策略 `WindowSize.java:156-172`：`longSide/shortSide > 16/9` 时 `setRequestedOrientation(PORTRAIT)`。**这是 2043 第二章 2.2 的官方示例代码**，但 2040 原文要求支持全部 2 个横屏方向 → 手机形态（20:9）横屏不可用，判**部分**（平板/折叠内屏/近方形窗口不锁，2 个横屏方向可用）。另注：targetSdk=35，升到 36 后系统会忽略此锁 |
| L3-3 | **多屏幕设备适配**：折叠内/外屏开合切换后界面跟随流转 | **已实现** | 5 个必需 configChanges 全覆盖：`AndroidManifest.xml:49,66,73,80,87,95,133,151`（8 个 Activity 全同）；`aapt2 dump xmltree` 实际值 `configChanges=0x00001df0` = `screenSize\|smallestScreenSize\|screenLayout\|orientation\|density\|keyboard\|keyboardHidden\|navigation`。断点按窗口宽度重算：`MainActivity.java:1300-1314`、`WindowSize.java:99-108` |
| L3-4 | **切换后连续运行**：浏览位置/任务进度/已输入内容不丢 | **已实现** | tab：`MainActivity.java:1328-1331` 存、`:249-252` 恢复；学习队列+序号+统计+题型+已输入拼写：`LearnActivity.java:225-253`（`STATE_TERMS/STATE_FLAGS/STATE_TYPED` 等）→ `:255-288` 重建队列 → `:299-320` 回填输入框与字母槽；首页滚动位置：`MainActivity.java:284-287` |
| L3-5 | **关键内容显示完整**：文字不截断、行高不裁切；媒体不模糊拉伸；车机系统栏兼容 | **部分** | 限宽+sp：`WindowSize.java:141-150`（Medium 720 / Expanded 880）、`grep textSize` 全库 279 处均为 `sp`。**但**存在固定高度容器：`activity_learning.xml:12` 顶栏 `58dp`、`:41-42` 计数器 `54dp` 定宽 → 200% 字号有截断风险（见 2 节 I3）。车机部分：不适用（无车机分发） |
| L3-6 | **功能正常可用**：任何屏幕与窗口下主功能可展示可触发 | **部分** | 静态无阻断（导航双形态同一 `currentTab`：`MainActivity.java:1189-1243`；弹层宽度自适应：`OppoDialog.java:422-430`）。实际可用性必须真机点一遍 |
| L3-7 | **弹出界面可正常关闭**：任何窗口下关闭方式完整呈现 | **已实现** | `OppoDialog.java:152` 点外关闭 + `:165-177` 系统返回键拦截关闭；`OppoSheet.java:114,129`；`OppoTimePicker.java:49,177`。唯一例外是更新/隐私同意弹窗 `UpdateNoticeDialog.java:64-65` 主动禁返回与点外，但提供「暂不更新」`btn_notice_decline`（`:103-111`）→ 有明确出口，不构成阻断（同意类弹窗按合规要求不可点外取消，属合理设计） |
| L3-8 | 「车机」音频焦点适配 | **不适用** | 无车机分发。附注：已有通用 `util/AudioFocus.java`（186 行），手机场景音频焦点有处理 |
| L3-9 | 「车机」行车防分心适配 | **不适用** | 无车机分发、无视频场景 |
| L3-10 | 「车机」系统播放器适配 | **不适用** | 无车机分发 |
| L3-11 | **应用内操作不与系统手势冲突**（底部上滑/侧边返回/悬停多任务） | **已实现** | 全库无手势拦截：`grep requestDisallowInterceptTouchEvent\|onInterceptTouchEvent\|onTouchEvent` 无命中；无 `FLAG_FULLSCREEN`、无 `HIDE_NAVIGATION`、无 `IMMERSIVE`（`grep` 仅命中 `Ui.java:81 LAYOUT_HIDE_NAVIGATION` 这一个布局标志，不隐藏系统栏）；无自定义 edge-swipe |
| L3-12 | **响应系统级手势**：侧边手势/辅助操作可返回上一级 | **已实现** | 全部为原生 Activity + `Ui.edgeToEdge`（不消费 back）；弹层额外显式处理 `KEYCODE_BACK`（见 L3-7） |
| L3-13 | **物理键盘**：可输入；键盘插拔前后实时切换、不重启 | **已实现** | `configChanges` 含 `keyboard\|keyboardHidden\|navigation`（同上，8 个 Activity）；焦点语义 `Input.java:22-33,111-117` |
| L3-14 | **基于光标的指点设备**：点击/选取；列表、卡片组支持滚轮滚动 | **已实现** | 悬停态 `Input.java:44-61`（`ACTION_HOVER_ENTER/EXIT` → 轻微放大+抬升）；可滚动容器均为 `ScrollView`（`panel_home_wide.xml:12,295` 两列独立滚动）或 `ListView`，系统原生支持滚轮 |

### 1.2 Level 2 完美适配

| # | 2040 条目 | 结论 | 证据 |
| --- | --- | --- | --- |
| L2-1 | **显示大小与密度**：dp 设计 / 自动计算，跨设备显示尺寸相近 | **已实现** | `Ui.java:28-34`（dp/sp）；`density` 进 configChanges 覆盖投屏改密度；`Ui.java:193-213` `adaptiveContentWidth` 宽度变化自重算不依赖重建 |
| L2-2 | **内容密度适宜**：大屏增列 / 展开更多内容 | **已实现** | `panel_home_wide.xml`：外层 horizontal + 2 个 `ScrollView`（`:12`、`:295`，`layout_weight=1`）→ 左列问候/今日主卡/统计（`tv_stat_learned/mastered/days`），右列 `card_review`(`:316`)/`card_spell`(`:354`)/`forest_view`(`:432`)/`quote_card`(`:457`)，与文档描述一致；跨 840dp 重建重绑 `MainActivity.java:279-307` |
| L2-3 | **单行字数舒适**：缩进/分栏/增大字号控制每行字数 | **已实现** | 主界面 `contentFrame` 限宽（`MainActivity.java:321-336`）；内页 `adaptiveContentWidth`：Exam 760 / Learn 720 / WordList 760 / Privacy 720 / Translation 720 / Onboarding 600（各 Activity onCreate 一行） |
| L2-4 | **图片尺寸适宜**（横图 ≤40~50%、竖图 ≤50~60% 屏高） | **不适用** | 应用无独立位图图片元素，全是矢量 `drawable/*.xml` 与自绘 View（`ForestView`/`RingView`/`HeatmapView`）；无 `<ImageView>` 承载大图 |
| L2-5 | **组件形态与尺寸合理**：按钮/列表/输入框/提示有最大宽度；弹窗/面板不铺满 | **已实现** | 弹窗/Sheet/时间选择器/更新说明统一 `DialogFit`：`OppoDialog.java:393-394`（480/520）、`:422-430` `min(窗口宽-2*24dp, cap)`，≥840dp 放宽到 520；`OppoSheet.java:114`、`OppoTimePicker.java`、`UpdateNoticeDialog.java:140` 同源；底部导航限宽 520dp：`MainActivity.java:338-339` |
| L2-6 | **组件位置合理 + 大屏用 Navigation rail 取代底部导航** | **已实现** | `activity_main.xml:22-23` `nav_rail` 88dp（`layout_gravity=start`）；`MainActivity.java:313-339` ≥840dp 显示 rail、隐藏 bottom nav，切换保持 `currentTab`，选中态双形态同步 `:1189-1243`。（2041 §2.2.4.9 要求项） |
| L2-7 | **多任务与多窗口适配**：分屏/浮窗正常显示；切换连续；一致浏览点位 | **部分** | 断点按窗口算：`WindowSize.java:32-48`（API30+ `getCurrentWindowMetrics`）；`isInMultiWindow` `:126-135`；`MainActivity.java:1317-1325` `onMultiWindowModeChanged` 重算断点+折叠避让；小窗下跳过折痕分栏（`applyFoldAdjustment` `:363-364` 的 `!WindowSize.isMultiWindow`）。**但** `LearnActivity` 未重写 `onMultiWindowModeChanged`（`grep` 仅 `:495 onConfigurationChanged`），进出分屏时折叠布局可能滞后一拍（见 2 节 I6）；"一致浏览点位"必须真机 |
| L2-8 | **屏幕孔洞适配**：刘海/挖孔不遮挡内容 | **已实现** | `Ui.java:93-117` `padTop` = `statusBars \| displayCutout` 并集（API30+ 用 Type 并集，API28-29 取 `getSafeInsetTop`）；`Ui.java:56-61` `layoutInDisplayCutoutMode=ALWAYS/SHORT_EDGES`；应用点 `MainActivity.java:224-226` |
| L2-9 | **悬停模式适配**：识别形态、自动变化且连续；内容不跨转轴；主要操作在下半屏 | **已实现** | `FoldPosture.java:39-45` 正则解析 `Settings.Global.display_features` 的 `fold|hinge-[l,t,r,b]-flat|half-opened`，`:126-136` 做 rotation=0 → 当前方向的坐标交换，`:190-197` 折痕厚度含 16dp 最小避让；`MainActivity.java:348-384` 内容/导航分置折痕两侧；`LearnActivity.java:323-389` `applyHoverLayout` + `:392-461` `syncHoverDock` 把选项 A–D / 记住了 / 继续 / 提交拼写+提示 / 结果三按钮镜像到另一侧（符合 2041 §2.2.5.1「区域 2 展示、区域 1 交互」）；异常尺寸（<150dp 或 >78%）退回单侧 `:357-358,372-373` |
| L2-10 | **跨应用拖放**：多窗口下接收其他应用拖入内容 | **不适用** | 全库无 `OnDragListener`/`startDrag`/`DragEvent`（`grep` 无命中）；仅 2 个输入框，从外部拖文本进来无产品语义。文档 §8 已声明不接入 |
| L2-11 | **系统状态栏、导航栏沉浸** | **已实现** | `Ui.java:49-91` `edgeToEdge`：透明状态栏/导航栏、`setDecorFitsSystemWindows(false)`、`setStatusBar/NavigationBarContrastEnforced(false)`、`APPEARANCE_LIGHT_*` 跟随明暗；各 Activity onCreate 均调用 |
| L2-12 | **暗色模式适配**：跟随系统；WCAG 2.1 AA 且不刺眼 | **已实现** | `values-night/colors.xml` 与 `values/colors.xml` 键集合**完全一致**（`comm -3` 空输出）；`values-night/styles.xml:16,25` + `values/styles.xml:20,29` `forceDarkAllowed=false`；深底 `#0B151A` 非纯黑。实测对比度（脚本计算）：深色 `text_primary/bg` 17.38、`text_secondary/bg` 8.82、`text_tertiary/bg` 5.84、`on_brand(#062824)/brand(#4EE3D2)` 9.91；浅色 `on_brand(#FFF)/brand(#00796B)` 5.32 → 全部 ≥4.5（图形 ≥3） |
| L2-13 | **基于焦点的交互**：聚焦态、初始焦点清晰、走焦合理 | **已实现** | `Input.java:35-68` 递归给 clickable/focusable 加 focus 反馈（scale 1.015 + elevation 6dp），并强制 `setFocusable(true)`（`:41-43`）；初始焦点 `MainActivity.java:264-266` + `Input.java:111-117` 仅非触屏模式抢焦点；走焦沿用原生 focus search，布局层级即走焦顺序 |
| L2-14 | **基于光标的交互**：悬停态 + 支持右键 | **部分** | 悬停态 **已实现**（`Input.java:44-61`，`ACTION_HOVER_ENTER/EXIT`，触屏不受影响）。右键 **不适用**：本应用无上下文操作，文档 §4 已按「不适用」记录，无 `ACTION_SECONDARY` 处理 |
| L2-15 | **常用基础键盘快捷键**：Ctrl+方向/Ctrl+C/V/Z；空格播放、左右快进、Esc 退出全屏、M 静音 | **部分** | 已实现：`MainActivity.java:1343-1373` Ctrl/Alt+1–4 切 tab；`LearnActivity.java:508-520` 1–4 选选项、Enter/NUMPAD_ENTER 主操作（输入框聚焦时不拦截）。`Ctrl+C/V/Z` 由 TextView/EditText 系统默认承担。**未实现**：空格播放/暂停、左右方向键、Esc、M 静音（播控走 `MediaSession`，未绑定键盘事件） |
| L2-16 | **手写笔压感/笔迹**（手写、标注、绘图类应用） | **不适用** | 无手写/绘图/标注功能；`LetterSlotsView` 是拼字槽，非笔迹 |

### 1.3 Level 1 独家体验

| # | 2040 条目 | 结论 | 证据 |
| --- | --- | --- | --- |
| L1-1 | **支持画中画（PiP）** | **已实现** | 清单：`AndroidManifest.xml:131-137` `android:supportsPictureInPicture="true"`（`aapt2 dump xmltree` 实测 `supportsPictureInPicture(0x010104f7)=true`，configChanges 齐全）；实现：`WordPipActivity.java:124-133` 16:9 `setAspectRatio(new Rational(16,9))` + `enterPictureInPictureMode`，`:136-152` `onPictureInPictureModeChanged` 切换 8 秒轮播；入口「我的 → 单词浮窗」`MainActivity.java:698-705` + `panel_profile.xml:515 row_pip`；API<26 直接提示不崩 `:57-60`。注：2040 原文写的是"视频播放场景"，本应用为非视频场景的合规变体 |
| L1-2 | **系统媒体播放控制**：MediaStyle/MediaSession，播控中心显示信息并可控制；提供收藏、歌词接口 | **部分** | `PronounceSession.java:119-157` 标准 `MediaSession`（`FLAG_HANDLES_MEDIA_BUTTONS\|TRANSPORT_CONTROLS` + `Callback` play/pause/skipToNext/Previous）；`:231-253` `PlaybackState` + `MediaMetadata`（title=当前单词）；`:255-292` `Notification.MediaStyle` + 3 个 action；`MediaActionReceiver.java:11-17` 接收指令；`Speaker.java:80,148,398` 接线。**缺**：收藏 / 歌词接口未提供（文档 §8 已声明不适用——单词发音无歌词概念，但 2040 把这两项列在同一行要求里，对外材料不宜写"完全满足"） |
| L1-3 | **智能多设备媒体控制**（小米蓝牙耳机 / 米家） | **部分** | 仅依赖标准会话（`PronounceSession` 无厂商 SDK），系统侧能否识别必须真机；未接小米妙播 SDK（文档 §7 明确不接入） |
| L1-4 | **响应系统字体大小** | **部分** | 全库 `textSize` 279 处均为 `sp`（`grep` 统计，无 dp）；`setTextSize(float)` 默认单位即 SP；固定高容器改 `minHeight`（`activity_main.xml:42,72,102,132,175` 76/76/76/76/68dp 等）。**但** `activity_learning.xml:12` 顶栏 `58dp`、`:41-42` 计数器 `54dp` 定宽；自定义绘制字号 `LetterSlotsView.java:314` `Math.min(density*20f, cellHeight*0.44f)`、`LetterKeyboardView.java:103` 用 density 而非 scaledDensity → 不随系统字号放大（见 2 节 I3） |
| L1-5 | **不同字体档位下界面显示正常** | **部分** | 同上；固定 58dp 顶栏 + 54dp 定宽计数在 200% 档有截断风险，静态判**部分**，需真机 5 档逐页看 |
| L1-6 | **无障碍 - TalkBack** | **部分** | 标签：布局内 `contentDescription` 27 处（含 4 个 Switch：`panel_profile.xml:176,228,267,306`）；装饰元素 `importantForAccessibility="no"` **71 处**；触控目标 `minHeight=48dp` 覆盖各页（`activity_*.xml` 25,47 / 27 / 25 / 109 / 337 等）；`HeatmapView.java:81` 整图描述。**不足**：热力图描述硬编码中文 `"近五周学习记录"`（英文界面仍读中文）；`ForestView`/`RingView`/`LetterSlotsView`/`LetterKeyboardView` 等自绘 View 未建立虚拟视图树（无 `ExploreByTouchHelper` 等价实现），TalkBack 只能读到整块 |
| L1-7 | **无障碍 - 自动填充** | **不适用** | 仅 2 个输入框且主动关闭：`activity_wordlist.xml:57`、`view_spell.xml:81` `importantForAutofill="no"`。二者分别是「搜索词」与「拼写练习」，无身份/地址/支付语义，按不适用记录（但**不是**文档所说的"补了自动填充语义"） |
| L1-8 | **无障碍 - 色彩校正 / 音频声音增强** | **不适用** | 无图像/视频内容；音频为 TTS 朗读，不涉及音效增强场景 |
| L1-9 | **多语言支持**：中英双语、跟随系统、无对应语言时显示英文 | **部分** | 覆盖度达标：`values/strings.xml` 256 条 vs `values-en/strings.xml` 256 条，键集合 `comm -3` **无差异**；`values-en/hyperos_strings.xml` 17 条同样对齐。**但"回落英文"不成立**：默认资源 `values/` 是中文，`aapt2 dump badging` 输出 `locales: '--_--' 'en'`，即法语/德语/日语等系统语言会回落到**默认（中文）**，不会落到 `values-en`（见 2 节 I1，2040 明确要求"没有该语言文案时显示英文文案"） |
| L1-10 | **应用接力** | **不适用（不接入）** | 需小米签名级 SDK + 账号授权，会破坏「无账号、核心离线、无第三方 SDK」现状；`grep` 无 handoff 相关实现；文档 §7 明确 ⛔，对外不宣称 |
| L1-11 | **小米妙播** | **不适用（不接入）** | 同上；仅提供标准 MediaSession，未接私有 SDK |
| L1-12 | **相机生态引擎** | **不适用（不接入）** | 应用无相机/拍摄功能（`grep Camera` 无命中），清单无 CAMERA 权限 |
| L1-13 | **通行密钥（Passkey）** | **不适用（不接入）** | 无登录体系、无账号 |
| L1-14 | **小米账号服务** | **不适用（不接入）** | 无账号体系，只有本地 `Store` |
| L1-15 | **超级岛（OS2 焦点通知 / OS3）** | **不适用（不接入）** | 无持续任务模型（背单词是短时任务）；`PronounceSession` 用标准 `MediaStyle` 而非小米模板；文档 §7 已声明不接入 |

---

## 2. 文档与代码不一致清单

> 这是本次最重要的验收动作：逐条比对 `docs/HyperOS大屏兼容性适配.md` 的「已接入/已实现」与 `README.md`「小米澎湃OS 适配」段落。**结论：未发现凭空捏造的功能（没有"文档说有、代码完全不存在"的重大项）**，但存在 9 处**表述强于实现**或**描述与实现不符**的地方，按严重度排列。

| 编号 | 严重度 | 文档原文 | 代码实际情况 | 位置 |
| --- | --- | --- | --- | --- |
| **I1** | **高** | 适配文档 §5「多语言：…**系统语言非中文时回落英文**」；README「中英双语已接入」 | `values/` 为中文默认，`values-en/` 只对 `en` 生效。`aapt2 dump badging` → `locales: '--_--' 'en'`。法语/德语/日语等**非中非英**语言会落到默认中文，不是英文 → 不满足 2040 L1「没有该语言文案时显示英文文案」 | `app/src/main/res/values/strings.xml`（默认中文）、`app/src/main/res/values-en/strings.xml`；`aapt2 dump badging` 输出 |
| **I2** | **中** | 适配文档 §1「内页 `Ui.capContentWidth`、`Ui.adaptiveContentWidth`（宽度变化自重算）」 | `capContentWidth` **零调用点**（死代码），内页实际只用 `adaptiveContentWidth`（720/760/600），且 `adaptiveContentWidth` 内部并未调用 `capContentWidth` 之外的其他路径 | `util/Ui.java:179-187`（无引用）vs `:193-213`（有引用）；`grep -rn capContentWidth` 仅命中定义处 |
| **I3** | **中** | 适配文档 §5「系统字体大小：**全量 sp**；固定高度容器改为 `wrap_content + minHeight`，**200% 字号不裁切**」；README「字号 200% 不裁切」 | ① `activity_learning.xml:12` 学习页顶栏仍为固定 `58dp`，`:41-42` 计数器 `tv_counter` 固定宽 `54dp`、`textSize 12sp`，200% 时 "1 / 20" 放不下；② 自绘字号用 `density` 而非 `scaledDensity`：`LetterSlotsView.java:314`、`LetterKeyboardView.java:103` → 拼字槽/键盘字母不随系统字号放大 | `app/src/main/res/layout/activity_learning.xml:12,41-42`；`view/LetterSlotsView.java:314`；`view/LetterKeyboardView.java:103` |
| **I4** | **中** | README「**品牌绿与渐变按 WCAG 2.1 AA 重新校色，深浅色都保证白字可读**」 | 深色下 `brand #4EE3D2` 上的白字对比度实测 **1.59**（远低于 4.5），代码自己已改用 `on_brand #062824`（实测 9.91），`colors.xml` 注释也写着"白字 1.59（不可用）"。即"白字可读"只在浅色成立，深色是靠换文字色解决的 → **属夸大表述**，应改成"深浅色下正文对比度均 ≥4.5（深色 brand 用深色文字）" | `values-night/colors.xml`（`on_brand` 与注释）、`values/colors.xml:16`；脚本对比度计算 |
| **I5** | **低** | README §小米澎湃OS「**移除全部竖屏锁**，改为「窄长屏锁竖屏、大屏不锁」」 | 清单层确实无 `screenOrientation`，但运行时 `WindowSize.applyOrientation` 对 `>16:9` 的窗口调用 `setRequestedOrientation(PORTRAIT)`，即**手机形态仍然是竖屏锁**。表述本身后半句是对的，前半句易被读成"横竖屏全支持"，与 2040 L3「2 个横屏方向」有出入，建议在 README 里直接写"手机形态单向、大屏可旋转" | `util/WindowSize.java:156-172`；`MainActivity.java:217,1304` |
| **I6** | **低** | 适配文档 §2「多窗口：`onMultiWindowModeChanged` 重算断点与折叠避让」 | 只有 `MainActivity` 实现（`:1317-1325`）；`LearnActivity`、`ExamActivity` 等只重写 `onConfigurationChanged`，`grep` 在 `LearnActivity` 无 `onMultiWindowModeChanged` → 学习页进出分屏时折叠分栏可能滞后（依赖系统是否同时下发 config 变更） | `ui/MainActivity.java:1317` vs `ui/LearnActivity.java:495` |
| **I7** | **低** | 适配文档 §5「无障碍：…输入框补 `importantForAutofill` 语义」 | 实际是 `importantForAutofill="no"`（**关闭**自动填充），不是"补语义"；两个输入框也都无 `autofillHints`。文档把"主动不支持"写成了"已适配" | `res/layout/activity_wordlist.xml:57`、`res/layout/view_spell.xml:81` |
| **I8** | **低** | 适配文档 §5「无障碍：热力图有整体描述」 | 有，但 `setContentDescription("近五周学习记录")` **硬编码中文**，英文界面 TalkBack 仍读中文，与 L1 多语言要求冲突 | `view/HeatmapView.java:81` |
| **I9** | **低** | 适配文档 §7「系统媒体播放控制 ✅ 已接入」 | 播放/暂停/上一词/下一词/元数据确实做了；但 2040 该条目同时要求"提供收藏、歌词显示的功能接口"，代码未提供（文档 §8 已声明不适用）。建议在 §7 该行加注「不含收藏/歌词」以免验收方按整条要求判定 | `system/PronounceSession.java:119-292` |

**反向核对（文档写了 = 代码真的有）已通过的关键项**（列举以证明本次核对不是抽样）：

- `LandscapeForPad` / `android.supports_size_changes` / `miui.supportAppContinuity` 三个 meta-data：`AndroidManifest.xml:36-45`，`aapt2 dump xmltree` 逐字对得上（值均为 `true`）。
- 8 个 Activity 的 `configChanges` 全部一致且解析值 `0x00001df0` 覆盖 5 个必需项 + keyboard 三项。
- `panel_home_wide` 左右列内容与 README 描述（今日主卡/统计 ｜ 复习、拼写、词汇森林、每日一句）逐 id 对得上：`card_review:316`、`card_spell:354`、`forest_view:432`、`quote_card:457`。
- 弹窗限宽 480/520、底部导航限宽 520：`OppoDialog.java:393-394,422-430`、`MainActivity.java:338`。
- `nav_rail` 88dp：`activity_main.xml:23`（**但** `MainActivity.java:320` 预留 96dp，比 rail 多 8dp 留缝，非缺陷，仅与"88dp"字面不同）。
- 小部件三形态按 `minWidth/minHeight` 选布局：`WidgetUpdater.java:22-23,228-241`，`zhanci_widget_info.xml` `minWidth/minHeight=110dp` + `resizeMode=horizontal|vertical`。
- 通知链路（「通知异常不阻断每日提醒链」）：`reminder/ReminderReceiver.java:13-20` 两步分别 try/catch；`ReminderScheduler.java:131-149` `setSmallIcon` + `BigTextStyle` + `CATEGORY_REMINDER` + 固定 id `21001` + `FLAG_IMMUTABLE`。
- 图标单色层与 3 个快捷方式：`mipmap-anydpi-v26/ic_launcher.xml:16 <monochrome>`；`res/xml/shortcuts.xml` `start_learn` / `review` / `exam`。
- APK 与源码一致：`dist/ciya-1.9.0-hyperos-preview.apk` 内 `res/layout/panel_home_wide.xml`、`res/layout/activity_word_pip.xml`、`res/drawable/bg_nav_rail.xml` 均存在；`classes.dex` 内含 `FoldPosture`、`WindowSize`、`WordPipActivity`、`PronounceSession`；`aapt2 dump resources` 含 `(night)` 配置项。

---

## 3. 必须真机（或模拟器）才能验的项

> 以下条目静态代码只能证明"做了对应实现"，**不能证明效果**。任何对外材料不得写成"已通过"。

**L3 显示类**
1. 平板横屏/折叠内屏是否**四周无黑边**，内容限宽后**动画背景与根渐变之间是否出现可见接缝**（对应 L3-1、`MainActivity.java:332-336`）。
2. 各页在平板、折叠内屏、折叠外屏的**元素重叠 / 边缘截断**（尤其长释义两行省略、首页双列卡片高度不对齐）。
3. **旋转**：手机形态确实锁竖屏不再旋转（符合预期）；平板/折叠内屏横竖旋转后布局是否一次到位、不闪。
4. 折叠内外屏开合时 Activity 是否真的**不重建**（可用 `adb shell dumpsys activity` 前后对比 + 观察 tab/队列是否原样保留）。
5. 弹窗在分屏窄窗口下是否**仍可关闭、按钮不被裁**。

**L2 交互类**
6. 分屏/小窗拖动窗口跨 600/840dp 边界：是否**只在边界切一次**、不抖动；`onMultiWindowModeChanged` 后断点是否按**窗口**宽度（不是屏幕）算。
7. 折叠半开 Tabletop/Book：`display_features` 是否可读、内容/操作是否真的分置折痕两侧、折痕 16dp 内是否无内容；部分机型读不到时是否正常降级。
8. 外接键鼠：悬停放大/抬升是否生效且不干扰触屏；`Ctrl/Alt+1–4`、`1–4`、`Enter` 是否真的触发；Tab 走焦顺序是否合理；滚轮是否滚动当前列。
9. 深色：实际观感是否刺眼、`forceDarkAllowed=false` 是否被系统二次加深、状态栏图标明暗是否跟随。

**L1 类**
10. **字号 5 档 + 显示大小 3 档**：学习页顶栏（58dp）/计数器（54dp）/时间选择器/设置行是否裁切（对应 I3）。
11. **多语言**：把系统语言切到英语（应英文）、**再切到法语/日语（当前会显示中文，即 I1 的实锤验证）**。
12. 画中画：进入/退出、8 秒轮播、点击画面回到应用、退出后页面状态保留。
13. 播控：锁屏/播控中心上一词/下一词、蓝牙耳机按键、通知 3 个按钮；未授权通知权限时是否不崩。
14. TalkBack：开关、热力图、按钮标签是否可读；英文界面下热力图描述仍为中文（I8）。
15. 无障碍扫描（Accessibility Scanner）：触控目标是否都 ≥48dp、对比度是否全部达标。

**构建/签名**
16. `dist/ciya-1.9.0-hyperos-preview.apk` 为**临时预览密钥**签名：只能全新安装，不能覆盖已安装的正式版（`apksigner verify` 的证书主体需与正式版不同；正式发布须用仓库外原密钥重建）。

---

## 附：本次使用的只读命令（可复现）

```bash
# APK 清单与源码一致性
.toolchain/sdk/build-tools/35.0.0/aapt2.exe dump badging dist/ciya-1.9.0-hyperos-preview.apk
.toolchain/sdk/build-tools/35.0.0/aapt2.exe dump xmltree dist/ciya-1.9.0-hyperos-preview.apk --file AndroidManifest.xml
.toolchain/sdk/build-tools/35.0.0/aapt2.exe dump resources dist/ciya-1.9.0-hyperos-preview.apk | grep night

# 清单配置值与关键类
# configChanges=0x00001df0 → DENSITY|SMALLEST_SCREEN_SIZE|SCREEN_SIZE|SCREEN_LAYOUT|ORIENTATION|NAVIGATION|KEYBOARD_HIDDEN|KEYBOARD
unzip -p dist/ciya-1.9.0-hyperos-preview.apk classes.dex | grep -ac "FoldPosture"

# 字符串键对齐（中英各 256 条，无差异）
grep -o 'name="[^"]*"' app/src/main/res/values/strings.xml    | sort > a
grep -o 'name="[^"]*"' app/src/main/res/values-en/strings.xml | sort > b
comm -3 a b   # 空输出
```

> 报告仅做静态核对，未修改任何代码/资源/清单，未执行 `build.ps1`，未做任何 git 操作。
