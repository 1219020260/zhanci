# 词芽 WordSprout · 每天长出一个新词

一个**核心离线 + 可选联网**的 Android 背单词应用：选词、拼写、考研句子翻译、间隔复习，配桌面小组件、每日提醒与端侧记忆模型。界面采用 OPPO/ColorOS 风格的绿色、圆角、大卡片、悬浮导航与轻动效。

- 安装包：[dist/ciya-1.7.0.apk](dist/ciya-1.7.0.apk)（516 KB，Android 6.0+，targetSdk 35）
- 包名：`com.zhanci.app` ｜ 版本：`1.7.0`（versionCode 9）｜ 签名：v1 + v2 + v3
- 公开仓库：https://github.com/1219020260/zhanci ｜ [v1.7.0 Release](https://github.com/1219020260/zhanci/releases/tag/v1.7.0)
- 隐私政策：https://1219020260.github.io/zhanci/privacy-policy.html
- 两本词书：`考研阅读手记` **965 条** + `练习册配套单词` **2920 条**，可在「词书 → 切换词书」切换
- 考研翻译：60 道句子翻译四选一，训练易混词辨析与同义替换
- SHA-256：`2C3C4E317C292A1DF936523EF2DAA145573C7575C0B67DF287B137662EF6BC10`

> 包名与 GitHub 仓库名沿用 `zhanci`，是为了让老用户能**覆盖安装并保留学习数据**、历史下载链接不失效；App 内品牌、图标与主题已全面改为「词芽」。

![首页](dist/screenshots/01-home.png)

## 主题：把单词种成森林

- 旧版「斩词」主题已完全移除：新品牌为 **词芽 WordSprout**，slogan「每天长出一个新词」。
- 首页问候改为「词芽园丁」；学习按钮「开始培育」；统计「每一次，都算数」；引导页「把每一个词种成一片森林」。
- 新 App 图标：绿色圆角底 + 白色芽苗；桌面小组件预览、通知小图标同步更新。
- 学习、复习、打卡、连续天数、每日鼓励轮播等成长机制保留。

## 功能

- **可选联网能力（新）**：在线真人发音（有道词典音频，失败自动回退系统 TTS）+ GitHub Release 检查更新；默认关闭/手动触发；核心词库、复习与记录仍在本机。

- **选词 / 学习**：无配图学习卡，突出单词、音标、释义、例句与笔记；四选一认词，答错本组再考一次。
- **拼写**：手机系统英文键盘（自动弹出英文 QWERTY），每个字母一个圆角框；提示、自动判分、错误回显、重考。
- **考研翻译（新）**：英文长难句 → 四个中文翻译选项；覆盖 affect/effect、adapt/adopt、principal/principle、imply/infer 等易混词，以及 account for / attribute to、be subject to / be subjected to 等同义替换；每题给解析。
- **语音**：系统 TTS 朗读单词/句子；开启「在线真人发音」后单字优先真人音频；学习卡、选词、拼写、翻译、反馈均支持，可自动发音。
- **间隔复习 + 端侧记忆模型**：1/2/4/7/15/30 天 SRS + 本地简化贝叶斯知识追踪，动态调整薄弱词。
- **每日鼓励轮播**：14 句中英双语鼓励语，8 秒自动切换，可点按换一句。
- **桌面小组件**：4×2 「词芽 · 今日计划」，显示进度、打卡、待复习数，一键开始。
- **每日提醒**：OPPO 通知规范：单色芽苗小图标、固定短标题、单行动态正文、清晰「学习提醒」通道、CATEGORY_REMINDER。
- **数据备份**：导出/导入 JSON（系统文件选择器，SAF），换机/重装/换签名前使用。
- **隐私**：不收集/不上传学习记录、昵称或设备信息；可选联网仅访问有道发音与 GitHub Releases；无广告、无第三方广告 SDK；核心数据只在本机。

| 词书 / 切换 | 考研翻译 | 解析 |
| --- | --- | --- |
| ![](dist/screenshots/07-books.png) | ![](dist/screenshots/11-translation.png) | ![](dist/screenshots/12-translation-explain.png) |

| 拼写（系统英文键盘 + 字母框） | 我的 | 桌面小组件 |
| --- | --- | --- |
| ![](dist/screenshots/08-spell-system.png) | ![](dist/screenshots/06-profile.png) | ![](dist/screenshots/04-widget.png) |

## 安装

1. 把 `dist/ciya-1.7.0.apk` 传到 OPPO 手机。
2. 文件管理器点击 APK，允许「安装未知来源应用」。
3. 首次打开阅读并同意隐私政策；学习提醒需要通知权限。
4. 桌面小组件：「我的 → 添加桌面小组件」，或长按桌面找「词芽 · 今日计划」。
5. **更新**：直接覆盖安装（同包名、同签名），**不要卸载**；学习数据会保留。

## 更新与学习数据安全

- 保持 `com.zhanci.app` + 同一签名 + 递增 versionCode，Android 会保留 SharedPreferences 中的学习进度、打卡、设置和词书状态。
- 已实测：v1.0→v1.1、v1.1→v1.2、v1.3→v1.4.0、v1.4.0→v1.4.1、v1.4.1→v1.5.0、v1.5.0→v1.6.0、**v1.6.0→v1.7.0** 覆盖安装，学习进度/打卡/提醒/小组件/词书状态保留。
- 换品牌没有换包名或签名；昵称若仍是旧默认「单词猎人」，升级时会温和迁移为「词芽园丁」；自定义昵称不会被覆盖。
- 重要更新或换机前，可在「我的 → 数据备份」导出 JSON。
- 源码策略见 [docs/UPDATE.md](docs/UPDATE.md)。

## 权限

- `POST_NOTIFICATIONS`（Android 13+，可选）：本地学习提醒。
- `RECEIVE_BOOT_COMPLETED`：重启后恢复提醒。
- `VIBRATE`：答题震动，可关闭。
- `INTERNET` / `ACCESS_NETWORK_STATE`：仅用于可选的在线真人发音与检查更新。
- **没有** 存储 / 位置 / 通讯录 / 麦克风 / 日历权限。

## OPPO / ColorOS 适配

- targetSdk 35 / minSdk 23；纯 Java，无 `.so`/lib，天然 64 位与 16 KB page。
- Edge-to-edge、DisplayCutout、深色模式、字体缩放、悬浮底部导航、自绘 OPPO 弹窗/底部 Sheet/时间选择器。
- **ColorOS 17 设计语言**：参考 coloros.com/version/coloros17/ 的「全新流体设计 / 有色有生命」：极光渐变、玻璃/半透明材质、大圆角、柔光、流体动效；App 内提供流体背景、玻璃材质、Android 12+ 弹窗窗口模糊（不支持时回退半透明玻璃）、本地每日色相微调的「灵感主题」；不包含系统级私有渲染引擎。
- **通知设计**按 OPPO《通知设计规范》调整：单色透明底芽苗小图标、标题 ≤30 字符且不含变量/不重复应用名、正文单行可展开、通道命名「学习提醒」、设置 CATEGORY_REMINDER，收起态/展开态表现符合规范。
- 已核对 OPPO《游戏资源位设计规范》（id=13255）：主要是游戏分发资源位/商店素材规格与 OPPO Sans 字体，不适用于本工具 App 的核心界面；商店截图建议按 OPPO 资源位要求另出 1080×2400 等尺寸素材。
- 真机仍需验证：ColorOS 15/16/17 自启动、通知到达率、TTS 英文音色、系统输入法、小组件尺寸。

详细对照见 [docs/OPPO兼容性适配.md](docs/OPPO兼容性适配.md)。

### 小布建议 / 端侧 AI 边界

- **小布建议 / 意图框架无法由本地 App 独立接入**：需要 OPPO 企业开发者认证、云侧/白名单端侧意图共享、与 OPPO 联调发版。本 App 没有宣称已接入。
- 本地替代：桌面 AppWidget、每日通知提醒、应用内复习提醒。
- 端侧能力：系统 TTS 本地发音 + 本地贝叶斯记忆模型；可选在线真人发音/更新检查（不上传学习数据）。没有云端大模型/AndesGPT；要做云 AI 需要服务端/API Key，当前未接入。

## 词库与内容

- 手写笔记词库：965 条（681 单词 + 284 短语），`content/final/deck.json`。
- 练习册词库：37 页 / 73 Lesson / 2920 条，`content/workbook/deck.json`。
- 考研翻译题库：60 道句子翻译四选一，`content/translation/items.json`；覆盖 60 个易混/同义考点，含解析与 tags。
- 原始手写照片与练习册 PDF 不进入公开仓库；只保留转录后的 JSON。
- 构建时分别复制为 `assets/deck.json`、`assets/workbook.json`、`assets/translation.json`。

## 构建

Windows + JDK 17 + Android SDK 35 + Python 3；无 Gradle，`build.ps1` 完成 aapt2 → javac → d8 → zipalign → apksigner。签名密钥不在仓库，缺失时默认拒绝自动生成。

```powershell
$env:JAVA_HOME = (Get-ChildItem .\.toolchain -Directory -Filter 'jdk-17*').FullName
$env:ANDROID_HOME = "$PWD\.toolchain\sdk"
$env:ANDROID_SDK_ROOT = $env:ANDROID_HOME
$env:ZHANCI_KS_PASS = '你的密钥密码'
$env:PYTHON = 'C:\Python311\python.exe'
$sb = [scriptblock]::Create((Get-Content -Raw .\build.ps1))
& $sb
```

输出：`dist/ciya-1.7.0.apk`。

## 已验证 / 待验证

Android 15 模拟器已验证：覆盖升级数据保留、新品牌/流体图标、在线真人发音请求与回退、GitHub 检查更新弹窗、ColorOS 17 流体背景/玻璃卡片/渐变主卡、首页/词书/统计/我的、无配图学习卡、系统英文键盘 + 字母框、拼写语音、两本词书切换、考研翻译答题/解析/下一题、OPPO 弹窗/时间选择、通知图标与文案、首页鼓励轮播、小组件流体刷新、签名/权限。

待 OPPO 真机验证：ColorOS 通知样式/到达率、TTS 英文音色、第三方输入法强制英文、小组件尺寸、商店资源位截图。

## 目录

```text
app/                    Android 工程（Java + XML，无 AndroidX/Gradle）
  src/main/assets/      deck.json / workbook.json / translation.json
content/                手写词库、练习册词库、考研翻译题库
docs/                   OPPO 适配、更新策略、隐私政策、GitHub 维护
dist/                   APK、源码归档、截图、图标
.github/                CI、Issue/PR 模板
```

## 版本

- v1.7.0（当前）：可选联网（在线真人发音 + 检查更新）、Android 12+ 弹窗模糊、ColorOS 17 流体设计、考研翻译 60 题
- v1.6.0：ColorOS 17 流体设计（极光渐变/玻璃卡片/流体动效/流动背景）+ 流体芽苗图标
- v1.5.0：品牌从「斩词」改为「词芽 WordSprout」，新图标/文案/通知；新增考研句子翻译 60 题；移除单词配图；首页鼓励轮播
- v1.4.1：移除学习卡/拼写页单词配图、首页 14 句鼓励轮播
- v1.4.0：练习册 2920 词第二词书、系统英文键盘拼写 + 字母框 + 语音、OPPO 弹窗/时间选择、完整动效、悬浮导航
- v1.2.0：数据导出/导入、悬浮底部导航
- v1.1.0：OPPO 风格、桌面小组件、每日提醒、线性马达、端侧记忆模型
- v1.0.0：首个可安装版本

## 许可

个人学习项目，自定义非商用许可；代码与词库公开供学习参考，**未授权商业使用、二次分发或冒名发布**。详见 [LICENSE](LICENSE)。