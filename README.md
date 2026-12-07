# 词芽 WordSprout · 每天长出一个新词

> 🧪 **你正在浏览小米澎湃OS 适配分支 `feature/hyperos-large-screen`（未合并、未发布）**
>
> - 基线是 **v1.9.0 / versionCode 11**，主线已走到 **v1.9.1 / v1.9.2**（code 12 / 13）。本分支**刻意不升版本号**，也不发布 APK。
> - 能力：600/840dp 断点与侧边导航、折叠悬停与折痕避让、键鼠焦点/快捷键、Level 1（画中画单词浮窗 + 标准媒体播控）、小部件 2×2/4×2/4×4、默认英文 + 中文 `values-zh`。
> - `dist/ciya-1.9.0-hyperos-preview.apk` 只在本地存在（`.gitignore` 排除），且是**临时预览密钥**，仅供验收，不能覆盖安装、不能发版。
> - 主线状态请看 [`main`](https://github.com/1219020260/zhanci/tree/main)；版本与合并规则见「小米澎湃OS / HyperOS 适配」一节。

一个**核心离线 + 可选联网**的 Android 背单词应用：选词、拼写、考研句子翻译、考研英语二真题、间隔复习，配桌面小组件、每日提醒与端侧记忆模型。界面采用 OPPO/ColorOS 风格的绿色、圆角、大卡片、悬浮导航与轻动效。

- 安装包：本分支**不提供 APK**（验收包只在本地、临时密钥签名）；正式包见主线 [Releases](https://github.com/1219020260/zhanci/releases)
- 包名：`com.zhanci.app` ｜ 版本：`1.9.0`（versionCode 11）｜ 签名：v1 + v2 + v3
- 公开仓库：https://github.com/1219020260/zhanci ｜ [Releases](https://github.com/1219020260/zhanci/releases)（最新已发布为 v1.7.0；**v1.8.0 为内部构建、未单独发版，内容并入 v1.9.0；v1.9.0 为本地构建，待 QA 最终确认，尚未发布**）
- 隐私政策：https://1219020260.github.io/zhanci/privacy-policy.html
- 两本词书：`考研阅读手记` **965 条** + `练习册配套单词` **2920 条**，可在「词书 → 切换词书」切换
- 考研翻译：60 道句子翻译四选一；考研英语二真题：2010–2026（17 年）**68 篇 / 340 题**
- SHA-256（主线 v1.9.0 APK，仅存档参考）：`63283293E2DF1824CDB9BADD253ADEDC9ED78238D94B063BD9938DF81A8460DD`

> **构建状态**：v1.9.0 为本地构建，**待 QA 最终确认，尚未发布**；GitHub tag/Release 待 QA 通过后创建。

> 包名与 GitHub 仓库名沿用 `zhanci`，是为了让老用户能**覆盖安装并保留学习数据**、历史下载链接不失效；App 内品牌、图标与主题已全面改为「词芽」。

![首页 · 我的词汇森林](dist/screenshots/01-home.png)

> 首页即「我的词汇森林」：累计学习 2 词时，第 1 棵树正在发芽（构建截图）。每 10 个学过的词长成一棵树，已掌握的词结金色果实；点击卡片直达统计。

## 主题：把单词种成森林

- 旧版「斩词」主题已完全移除：新品牌为 **词芽 WordSprout**，slogan「每天长出一个新词」。
- 首页问候改为「词芽园丁」；学习按钮「开始培育」；统计「每一次，都算数」；引导页「把每一个词种成一片森林」。
- 新 App 图标：绿色圆角底 + 白色芽苗；桌面小组件预览、通知小图标同步更新。
- 学习、复习、打卡、连续天数、每日鼓励轮播等成长机制保留。
- v1.8.0（内部构建，内容并入 v1.9.0）起首页加入可视化「词汇森林」：学习进度直接长成树木与果实。「每日目标」可自定义，用于进度环、今日计划与打卡判定。

## 功能

- **词汇森林（新）**：首页「我的词汇森林」按学习进度生长——每 10 个学过的词长成一棵树（森林视图最多同时呈现 12 棵，累计数继续增长），已掌握的词结金色果实；芽苗/树冠轻摆，点击卡片进入统计。纯 Canvas 绘制，无图片资源，支持系统「减少动态效果」。
- **每日目标自定义（新）**：预设 10/20/30/50 词/天，也可输入**任意大于 0 的整数、不设上限**；目标同步用于首页进度环、今日计划与打卡判定，可随时在「我的 → 每日目标」修改。
- **每次更新安全与隐私确认（新）**：版本更新后首次启动（新安装首次进入首页也会触发一次）必须先阅读「安全与隐私更新」与「本次更新」，可查看完整隐私政策；点「同意并继续」才进入 App，「退出」则关闭应用，未同意下次启动继续提示；弹窗不可取消、点击外部不关闭。访客模式下同意记录也会单独持久化（`notice_version`），避免每次启动重复弹窗；学习记录仍不落盘。
- **可选联网能力**：在线真人发音（有道 `dict.youdao.com` 音频，失败自动回退系统 TTS）+ 真题在线释义（同意隐私政策后，点击本地词书未收录的单词会请求有道 `dict.youdao.com/suggest`，仅发送当前单词；**访客模式不联网查词**）+ GitHub Release 检查更新（`api.github.com`，手动触发；**访客模式下检查更新同样不联网**，会提示先同意隐私政策）；真人发音默认关闭，核心词库、复习与记录仍在本机。

- **选词 / 学习**：无配图学习卡，突出单词、音标、释义、例句与笔记；四选一认词，答错本组再考一次。
- **拼写**：手机系统英文键盘（自动弹出英文 QWERTY），每个字母一个圆角框；提示、自动判分、错误回显、重考。**提示防作弊（v1.9.0 修复）**：拼写题使用过提示后，即使把字母填满也不计为通过（避免「连续点提示字母直接拼完」）。
- **考研翻译**：英文长难句 → 四个中文翻译选项；覆盖 affect/effect、adapt/adopt、principal/principle、imply/infer 等易混词，以及 account for / attribute to、be subject to / be subjected to 等同义替换；每题给解析。
- **考研英语二真题（新）**：2010–2026（17 年）**68 篇阅读 / 340 道四选一**；按年份 / Text 选题、提交判分、可重新做题；文章内点击单词查词义与发音，本地词书优先、未收录时联网查有道在线释义。题目数据来源：百分百英语公开真题练习数据。
- **语音**：系统 TTS 朗读单词/句子；开启「在线真人发音」后单字优先真人音频；学习卡、选词、拼写、翻译、反馈均支持，可自动发音。
- **间隔复习 + 端侧记忆模型**：1/2/4/7/15/30 天 SRS + 本地简化贝叶斯知识追踪，动态调整薄弱词。
- **每日鼓励轮播**：14 句中英双语鼓励语，8 秒自动切换，可点按换一句。
- **桌面小组件**：4×2 「词芽 · 今日计划」，显示进度、打卡、待复习数，一键开始。
- **每日提醒**：OPPO 通知规范：单色芽苗小图标、固定短标题、单行动态正文、清晰「学习提醒」通道、CATEGORY_REMINDER。
- **数据备份**：导出/导入 JSON（系统文件选择器，SAF），换机/重装/换签名前使用。
- **隐私**：不收集/不上传学习记录、昵称或设备信息；可选联网仅访问有道（真人发音 / 在线释义）与 GitHub Releases；无广告、无第三方广告 SDK；核心数据只在本机。

| 词书 / 切换 | 考研翻译 | 解析 |
| --- | --- | --- |
| ![](dist/screenshots/07-books.png) | ![](dist/screenshots/11-translation.png) | ![](dist/screenshots/12-translation-explain.png) |

| 拼写（系统英文键盘 + 字母框） | 我的 | 桌面小组件 |
| --- | --- | --- |
| ![](dist/screenshots/08-spell-system.png) | ![](dist/screenshots/06-profile.png) | ![](dist/screenshots/04-widget.png) |

| 考研英语二真题（2010–2026 · 68 篇 / 340 题） |
| --- |
| ![](dist/screenshots/13-exam.png) |

## 安装

1. 把 `dist/ciya-1.9.0.apk` 传到 OPPO 手机。
2. 文件管理器点击 APK，允许「安装未知来源应用」。
3. 首次打开阅读并同意隐私政策；学习提醒需要通知权限。之后每次版本更新会先弹出「安全与隐私更新」确认，同意后继续；可选「在线真人发音 / 真题在线释义 / 检查更新」需要网络；真人发音默认关闭，访客模式下在线发音与真题查词均不联网，核心学习仍可离线完成。
4. 桌面小组件：「我的 → 添加桌面小组件」，或长按桌面找「词芽 · 今日计划」。
5. **更新**：直接覆盖安装（同包名、同签名），**不要卸载**；学习数据会保留。
6. v1.9.0 当前为本地构建、待 QA 最终确认，尚未发布：APK 见上方 `dist/` 链接；GitHub Release 待 QA 通过后发布。

## 更新与学习数据安全

- 保持 `com.zhanci.app` + 同一签名 + 递增 versionCode，Android 会保留 SharedPreferences 中的学习进度、打卡、设置和词书状态。
- 已实测（历史版本）：v1.0→v1.1、v1.1→v1.2、v1.3→v1.4.0、v1.4.0→v1.4.1、v1.4.1→v1.5.0、v1.5.0→v1.6.0、**v1.6.0→v1.7.0** 覆盖安装，学习进度/打卡/提醒/小组件/词书状态保留。
- **v1.9.0** 为当前构建：新增 `assets/exam2.json`（只读资源）与 SharedPreferences `notice_version`（记录已同意的更新说明版本，旧版本忽略）；其余学习数据 key 不变，v1.7.0 → v1.9.0 可直接覆盖安装，实际覆盖回归待 QA 最终确认后更新为「已实测」。
- 换品牌没有换包名或签名；昵称若仍是旧默认「单词猎人」，升级时会温和迁移为「词芽园丁」；自定义昵称不会被覆盖。
- 重要更新或换机前，可在「我的 → 数据备份」导出 JSON。
- 源码策略见 [docs/UPDATE.md](docs/UPDATE.md)。

## 权限

- `POST_NOTIFICATIONS`（Android 13+，可选）：本地学习提醒。
- `RECEIVE_BOOT_COMPLETED`：重启后恢复提醒。
- `VIBRATE`：答题震动，可关闭。
- `INTERNET` / `ACCESS_NETWORK_STATE`：仅用于可选的在线真人发音、真题在线释义与检查更新，均为普通权限；真人发音默认关闭。
- **没有** 存储 / 位置 / 通讯录 / 麦克风 / 日历权限。

## 安全加固（v1.9.0）

- **禁明文网络**：`network_security_config` + `android:usesCleartextTraffic="false"`，仅允许 HTTPS。
- **备份导入限额**：导入学习数据最高 2 MB，且只接受本应用导出的格式（`app=zhanci`）。
- **更新链接白名单**：检查更新只允许打开 `https://github.com/1219020260/zhanci/releases/` 下的页面。
- **点击劫持防护**：所有 Activity 与自绘对话框（OppoDialog / OppoSheet / OppoTimePicker）窗口均设置 `setFilterTouchesWhenObscured(true)`，被其他窗口遮挡时过滤触摸。
- **真题查词合规**：仅同意隐私政策后（非访客）才联网查词；访客只显示本地词书结果。请求使用固定 HTTPS 主机、不跟随重定向，响应体上限 512 KB。
- **公平运行内存适配**：接收 OPPO/ITGSA 的 `TRIM` / `KILL` 广播，`KILL` 前同步落盘学习数据；按安全审计修复，不再对外部传入的不可信 `Binder` 执行回调，满足 3 秒内落盘约束。
- **访客联网收敛**：访客模式（未同意隐私政策）下在线真人发音、真题查词与检查更新均不联网（提示先同意隐私政策），系统 TTS 仍可用。
- **日志收敛**：发版构建不输出 `Log.d` / `Log.v` 调试日志，仅保留少量错误日志。
- **无 WebView**：APK 不包含 `WebView` 组件，不涉及 WebView 相关兼容问题。

## OPPO / ColorOS 适配

- targetSdk 35 / minSdk 23；纯 Java，无 `.so`/lib，天然 64 位与 16 KB page。
- Edge-to-edge、DisplayCutout、深色模式、字体缩放、悬浮底部导航、自绘 OPPO 弹窗/底部 Sheet/时间选择器。
- **ColorOS 17 设计语言**：参考 coloros.com/version/coloros17/ 的「全新流体设计 / 有色有生命」：极光渐变、玻璃/半透明材质、大圆角、柔光、流体动效；App 内提供流体背景、玻璃材质、Android 12+ 弹窗窗口模糊（不支持时回退半透明玻璃）、本地每日色相微调的「灵感主题」；不包含系统级私有渲染引擎。
- **通知设计**按 OPPO《通知设计规范》调整：单色透明底芽苗小图标、标题 ≤30 字符且不含变量/不重复应用名、正文单行可展开、通道命名「学习提醒」、设置 CATEGORY_REMINDER，收起态/展开态表现符合规范。
- 已核对 OPPO《游戏资源位设计规范》（id=13255）：主要是游戏分发资源位/商店素材规格与 OPPO Sans 字体，不适用于本工具 App 的核心界面；商店截图建议按 OPPO 资源位要求另出 1080×2400 等尺寸素材。
- **公平运行内存（ITGSA/OPPO，id=13825）**：v1.9.0 新增 `itgsa.intent.action.TRIM / KILL` 接收器；`KILL` 前同步 flush 学习数据；按安全审计修复，不再对外部传入的不可信 `Binder` 执行回调（满足 3 秒内落盘约束），`TRIM` 无需额外释放（无大图缓存）。
- **Android 16（13346/13339）/ WebView 139（13852）**：APK 无 `.so`，16 KB page 不受影响；APK 无 WebView，WebView 139 适配不适用；targetSdk 35 暂不受大屏 Adaptive Apps 强制，升级 targetSdk 36 列入后续计划。
- 真机仍需验证：ColorOS 15/16/17 自启动、通知到达率、TTS 英文音色、系统输入法、小组件尺寸。

详细对照见 [docs/OPPO兼容性适配.md](docs/OPPO兼容性适配.md)。

### 小布建议 / 端侧 AI 边界

- **小布建议 / 意图框架无法由本地 App 独立接入**：需要 OPPO 企业开发者认证、云侧/白名单端侧意图共享、与 OPPO 联调发版。本 App 没有宣称已接入。
- 本地替代：桌面 AppWidget、每日通知提醒、应用内复习提醒。
- 端侧能力：系统 TTS 本地发音 + 本地贝叶斯记忆模型；可选在线真人发音 / 真题释义 / 更新检查（不上传学习数据）。没有云端大模型/AndesGPT；要做云 AI 需要服务端/API Key，当前未接入。

## 小米澎湃OS / HyperOS 适配（分支 `feature/hyperos-large-screen`）

### 分支定位

从 `main` 的 v1.9.0 WIP 独立出来做澎湃OS 大屏 / 折叠适配，**只推分支，不合并、不改 `main`、不打 tag、不发 Release**。主线 v1.9.1 / v1.9.2 的功能（应用内下载更新、正式隐私政策）不在本分支内。

### 版本与合并约定（重要）

- 本分支保持 **1.9.0 / versionCode 11**，不抢占主线版本号。
- 合入 `main` 时：
  1. 以 `main` 当时的版本号为准重新构建（当前 `1.9.2` / code 13），**禁止用本分支 1.9.0 产物发版**；
  2. 用仓库外的**原签名密钥**重新签名，保证老用户可覆盖升级；
  3. `versionCode` 必须大于当时的线上版本。
- `dist/ciya-1.9.0-hyperos-preview.apk` 为临时预览密钥（`work/preview/preview.jks`），不入库。

### 已实现

- **断点**：按当前窗口宽度（600 / 840dp，`WindowMetrics`）判定，不按屏幕尺寸；分屏、小窗、平行窗口都按各自窗口算。
- **导航与布局**：≥840dp 用侧边导航 rail 取代底部导航，内容限宽居中（Medium 720dp / Expanded 880dp）；大屏首页切换为左右双列（今日主卡 / 统计 ｜ 复习、拼写、词汇森林、每日一句），两列独立滚动。
- **折叠与悬停**：监听 `Settings.Global.display_features`（官方 pId=2046 的无 AndroidX 方案），识别 TableTop / Book 与折痕；内容与主要操作分置折痕两侧，学习页在另一侧生成操作区（选项 / 记住了 / 继续 / 提交）。
- **连续运行**：移除全部竖屏锁，改为「窄长屏锁竖屏、大屏不锁」；`configChanges` 含 `density|keyboard|navigation`；主界面保存 tab，学习页保存队列、序号、统计、已作答态与已输入拼写。
- **键鼠/焦点**：悬停与聚焦反馈、非触屏初始焦点、右键激活、`Ctrl/Alt+1–4` 切 tab、`1–4` 选选项、`Enter` 触发主操作。
- **Level 1**：画中画「单词浮窗」（`WordPipActivity`，8 秒轮播待复习词）、标准 `MediaSession` 播控（耳机/播控中心上一词/下一词）、系统字体缩放、TalkBack/自动填充、中英双语；应用接力、小米妙播、相机引擎、通行密钥、小米账号、超级岛需厂商 SDK/资质，**明确不接入、不宣称**。
- **桌面**：小部件 2×2 / 4×2 / 4×4；图标补 monochrome 单色层；长按图标 3 个快捷方式（开始学习 / 复习 / 模拟考试）。
- **视觉**：品牌绿与渐变按 WCAG 2.1 AA 重新校色，品牌底文字统一用 `on_brand`（亮色白字 / 暗色深字）；固定高度容器改 `wrap_content + minHeight`，字号 200% 不裁切。
- **语言**：默认资源为英文、中文放 `values-zh`，系统语言既非中文也非英文时按规范回落英文。

### 新增文件索引

| 类别 | 路径 |
| --- | --- |
| 断点 / 方向 | `app/src/main/java/com/zhanci/app/util/WindowSize.java` |
| 折叠悬停 | `app/src/main/java/com/zhanci/app/util/FoldPosture.java` |
| 键鼠 / 焦点 | `app/src/main/java/com/zhanci/app/util/Input.java` |
| 大屏首页 | `app/src/main/res/layout/panel_home_wide.xml`、`activity_main.xml`（nav_rail） |
| 学习页悬停区 | `activity_learning.xml`（hover_dock）+ `LearnActivity` |
| 画中画 | `app/src/main/java/com/zhanci/app/ui/WordPipActivity.java`、`activity_word_pip.xml` |
| 媒体播控 | `system/PronounceSession.java`、`system/MediaActionReceiver.java` |
| 说明 / 验收 | `docs/HyperOS大屏兼容性适配.md`、`docs/HyperOS大屏验收清单.md`、两份静态验收报告 |

### 构建

```powershell
# 与主线相同的无 Gradle 流程：JDK17 + SDK35 + Python + 签名密钥
$env:JAVA_HOME = (Get-ChildItem .\.toolchain -Directory -Filter 'jdk-17*').FullName
$env:ANDROID_HOME = "$PWD\.toolchain\sdk"
$env:ZHANCI_KS_PASS = '你的密钥密码'
$env:PYTHON = 'C:\Python311\python.exe'
& ([scriptblock]::Create((Get-Content -Raw .\build.ps1)))
```

本分支产物命名为 `dist/ciya-1.9.0-hyperos-preview.apk`，由临时密钥签名，只用于验收。

### 验收

- 静态：`docs/HyperOS静态验收报告-标准对照.md`（2040 共 45 条：已实现 18 / 部分 12 / 不适用 15 / 文档与代码不一致 0）、`docs/HyperOS静态验收报告-资源与打包.md`（资源引用零悬空、APK 与源码一致）。
- 真机：按 `docs/HyperOS大屏验收清单.md` 的窗口矩阵执行；折叠 / 平板 / 分屏 / 键鼠 / 字号 / 深色 / 小部件 / PiP / 播控均**未实机验证**，报告不得写「已通过」。

### 已知边界

- 车机、手写笔压感、跨应用拖放接收、Activity Embedding / 平行视窗：按不适用处理（无对应产品场景）。
- 厂商服务能力（接力 / 妙播 / 相机 / Passkey / 账号 / 超级岛）需 SDK 与企业资质，明确不接入。
- `FoldPosture` 为官方过渡方案，部分机型读不到 `display_features` 时降级为普通单栏。
- 画中画 / 播控依赖系统能力；Android 13+ 无通知权限时播控通知不显示，但媒体会话本身仍可用。

详细对照见 [docs/HyperOS大屏兼容性适配.md](docs/HyperOS大屏兼容性适配.md)，真机矩阵见 [docs/HyperOS大屏验收清单.md](docs/HyperOS大屏验收清单.md)。

## 词库与内容

- 手写笔记词库：965 条（681 单词 + 284 短语），`content/final/deck.json`。
- 练习册词库：37 页 / 73 Lesson / 2920 条，`content/workbook/deck.json`。
- 考研翻译题库：60 道句子翻译四选一，`content/translation/items.json`；覆盖 60 个易混/同义考点，含解析与 tags。
- 考研英语二真题：2010–2026（17 年）/ 68 篇 / 340 题，`content/exam/kaoyan2.json`；来源：百分百英语公开真题练习数据。
- 原始手写照片与练习册 PDF 不进入公开仓库；只保留转录后的 JSON。
- 构建时分别复制为 `assets/deck.json`、`assets/workbook.json`、`assets/translation.json`、`assets/exam2.json`。

## 构建

Windows + JDK 17 + Android SDK 35 + Python 3；无 Gradle，`build.ps1` 完成 aapt2 → javac → d8 → zipalign → apksigner。签名密钥不在仓库，缺失时默认拒绝自动生成。构建时会把 `content/final/deck.json`、`content/workbook/deck.json`、`content/translation/items.json`、`content/exam/kaoyan2.json` 分别复制为 `assets/` 下对应 JSON。

```powershell
$env:JAVA_HOME = (Get-ChildItem .\.toolchain -Directory -Filter 'jdk-17*').FullName
$env:ANDROID_HOME = "$PWD\.toolchain\sdk"
$env:ANDROID_SDK_ROOT = $env:ANDROID_HOME
$env:ZHANCI_KS_PASS = '你的密钥密码'
$env:PYTHON = 'C:\Python311\python.exe'
$sb = [scriptblock]::Create((Get-Content -Raw .\build.ps1))
& $sb
```

输出：`dist/ciya-1.9.0.apk`。

## 已验证 / 待验证

v1.9.0 构建（**待 QA 最终确认，尚未发布**）：每次版本更新强制安全与隐私确认弹窗（不可取消、未同意退出、下次启动再提示、可查看完整隐私政策）、考研英语二真题 68 篇 / 340 题加载与答题、文章点词查义（本地词书优先 / 有道在线释义）、首页词汇森林、每日目标自定义、拼写提示防作弊、安全加固（禁明文、2MB 备份导入上限、更新链接白名单、点击劫持过滤、ITGSA 内存落盘、访客联网收敛）。

历史版本 Android 15 模拟器已验证：覆盖升级数据保留、新品牌/流体图标、在线真人发音请求与回退、GitHub 检查更新弹窗、ColorOS 17 流体背景/玻璃卡片/渐变主卡、首页/词书/统计/我的、无配图学习卡、系统英文键盘 + 字母框、拼写语音、两本词书切换、考研翻译答题/解析/下一题、OPPO 弹窗/时间选择、通知图标与文案、首页鼓励轮播、小组件流体刷新、签名/权限。

待 OPPO 真机验证：ColorOS 通知样式/到达率、TTS 英文音色、第三方输入法强制英文、小组件尺寸、商店资源位截图。

## 目录

```text
app/                    Android 工程（Java + XML，无 AndroidX/Gradle）
  src/main/assets/      deck.json / workbook.json / translation.json / exam2.json
content/                手写词库、练习册词库、考研翻译题库、考研英语二真题
docs/                   OPPO 适配、更新策略、隐私政策、GitHub 维护
dist/                   APK、源码归档、截图、图标
.github/                CI、Issue/PR 模板
```

## 版本

- v1.9.0（当前本地构建，待 QA 最终确认，尚未发布）：每次更新强制安全与隐私确认弹窗；考研英语二真题（2010–2026 · 68 篇 / 340 题、文章点词查义）；拼写提示防作弊；安全加固（禁明文 / 备份导入 2MB 上限 / 更新链接白名单 / 点击劫持过滤 / 访客联网收敛 / ITGSA 内存落盘）；合并 v1.8.0 的词汇森林、每日目标自定义（>0 无上限）与 ColorOS 17 流体设计
- v1.8.0：内部构建，未单独发版；内容并入 v1.9.0
- v1.7.0：可选联网（在线真人发音 + 检查更新）、Android 12+ 弹窗模糊、ColorOS 17 流体设计、考研翻译 60 题
- v1.6.0：ColorOS 17 流体设计（极光渐变/玻璃卡片/流体动效/流动背景）+ 流体芽苗图标
- v1.5.0：品牌从「斩词」改为「词芽 WordSprout」，新图标/文案/通知；新增考研句子翻译 60 题；移除单词配图；首页鼓励轮播
- v1.4.1：移除学习卡/拼写页单词配图、首页 14 句鼓励轮播
- v1.4.0：练习册 2920 词第二词书、系统英文键盘拼写 + 字母框 + 语音、OPPO 弹窗/时间选择、完整动效、悬浮导航
- v1.2.0：数据导出/导入、悬浮底部导航
- v1.1.0：OPPO 风格、桌面小组件、每日提醒、线性马达、端侧记忆模型
- v1.0.0：首个可安装版本

## 许可

个人学习项目，自定义非商用许可；代码与词库公开供学习参考，**未授权商业使用、二次分发或冒名发布**。详见 [LICENSE](LICENSE)。