# 斩词 ZhanCi · 把单词，一刀斩下

一个**完全离线**的 Android 背单词应用：选词、拼写、间隔复习，配桌面小组件、每日提醒和端侧记忆模型；UI 采用 OPPO/ColorOS 风格的绿色、圆角、大卡片与悬浮导航。

- 安装包：[dist/zhanci-1.4.1.apk](dist/zhanci-1.4.1.apk)（428 KB，Android 6.0+，targetSdk 35）
- 包名：`com.zhanci.app` ｜ 版本：`1.4.0`（versionCode 5）｜ 签名：v1 + v2 + v3
- 公开仓库：https://github.com/1219020260/zhanci ｜ [v1.4.0 Release](https://github.com/1219020260/zhanci/releases/tag/v1.4.1)
- 隐私政策（GitHub Pages）：https://1219020260.github.io/zhanci/privacy-policy.html
- 两本词书：`考研阅读手记` **965 条** + `练习册配套单词` **2920 条**，可在「词书 → 切换词书」切换
- 升级数据安全：同包名、同签名覆盖安装保留全部学习数据；另有「导出/导入学习数据」双保险
- SHA-256：`FBD02B87F438BE58CD9D6AB4FBD475AAFF363F2BC2E4691C1E4E0BCC32DA4CE0`

![首页](dist/screenshots/01-home.png)

## v1.4.1 新功能

- **每日鼓励轮播**：首页「今日一句」升级为 14 句中英双语鼓励语自动轮播（8 秒一句），卡片可点按换一句，离开首页/退到后台自动暂停。
- **移除单词配图**：学习卡和拼写页不再显示单词 emoji/插图，只保留页码、发音、释义与例句；页面更紧凑，也避免练习册词条只有重复的占位图。
- **练习册词库**：解析《练习册配套单词页》37 页 / 73 Lesson，新增 **2920 个词条**（含词性、中文释义、页码）；与手写笔记词库分开成两本词书，学习进度按词条共享。
- **切换词书**：词书页右上角「切换词书」→ OPPO 风格底部 Sheet，切换后首页、词表、统计、桌面小组件同步。
- **真正的动效**：页面/标签交叉淡入、卡片与选项错峰入场、答对脉冲/答错晃动、进度环与数字滚动、统计热力图逐格点亮、结果页彩带；可跟随系统「减少动态效果」直接落终态。
- **拼写改为手机系统键盘**：不再使用应用内自绘键盘；隐藏 EditText 承接输入并强制 ASCII，进入即弹出英文 QWERTY；每个字母一个圆角小框，已输入字母显示、下一格高亮，到长度自动判分。
- **拼写页语音**：新增「🔊 听发音」；进入拼写题且自动发音开启时自动朗读一次；拼写结果页「再听一遍」。
- **全部菜单 OPPO 化**：替换原生 AlertDialog / TimePickerDialog，统一为圆角卡片、品牌绿 pill 按钮、底部 Sheet、自定义时/分选择器；带入场动画。
- **OPPO 悬浮底部导航**：选中项绿色胶囊高亮，替代全宽原生 tab。

| 学习卡 | 选词 | 拼写（系统英文键盘 + 字母框） |
| --- | --- | --- |
| ![](dist/screenshots/02-learn-card.png) | ![](dist/screenshots/03-choice.png) | ![](dist/screenshots/08-spell-system.png) |

| 词书 / 切换词书 | OPPO 弹窗 | 我的 |
| --- | --- | --- |
| ![](dist/screenshots/07-books.png) | ![](dist/screenshots/09-oppo-dialog.png) | ![](dist/screenshots/06-profile.png) |

| 桌面小组件 | 每日提醒 | 切换词书 Sheet |
| --- | --- | --- |
| ![](dist/screenshots/04-widget.png) | ![](dist/screenshots/05-reminder.png) | ![](dist/screenshots/10-deck-picker.png) |

## 功能

- **学习 / 选词**：单词卡展示音标、发音、例句、笔记与 emoji 配图；选词页可点「听发音」，中文释义四选一，答错本组内再考一次。
- **拼写**：根据中文释义、词性、音标和挖空例句拼写；使用手机系统英文键盘，每个字母一个框；支持提示、自动判分、错误回显与重考。
- **语音朗读**：单词卡、选词、拼写、复习反馈和结果页均接入系统 TTS（端侧语音引擎），支持点读与自动发音；无可用英文语音时提示，不影响学习流程。
- **间隔复习 + 端侧记忆模型**：1/2/4/7/15/30 天 SRS + 本地简化贝叶斯知识追踪，动态调整间隔、优先薄弱词；不联网、不下载模型。
- **桌面小组件**：4×2 今日计划卡片，显示进度、连续打卡、待复习数；一键开始学习/复习，随进度更新。
- **每日学习提醒**：自定义提醒时间；Android 13+ 动态申请通知权限；重启后恢复计划。
- **专项练习 / 词表**：选词练习、拼写挑战；两本词书按原稿/练习册页码分组，可搜索、查看状态。
- **统计**：累计学习、已掌握、正确率、打卡天数、近 5 周热力图、掌握分布、本地记忆强度。
- **我的**：每日目标、自动发音、震动、提醒时间、昵称、桌面小组件、数据备份、隐私政策、清除记录。
- **首页鼓励**：14 句中英双语每日鼓励轮播，自动播放、轻点换句，兼顾激励与学习节奏。
- **数据备份**：导出/导入学习数据 JSON（系统文件选择器，SAF；不要存储权限），换机/重装/换签名前使用。
- **Haptics**：系统预置 click/heavy-click 震动，适配线性马达，可关闭。
- **设计**：OPPO/ColorOS 绿色主色、薄荷底、大圆角卡片、胶囊按钮、悬浮导航、自绘弹窗与 Sheet；支持深色模式、字体缩放、小屏、edge-to-edge、挖孔屏安全区。
- **隐私**：完全离线、无 INTERNET/存储/定位/通讯录/麦克风权限；首启隐私勾选 + 访客模式；不收集、不上传任何个人信息。

## 安装

1. 把 `dist/zhanci-1.4.1.apk` 传到 OPPO 手机。
2. 用文件管理器点击 APK，允许「安装未知来源应用」后安装。
3. 首次打开阅读并同意隐私政策；可选「暂不同意，仅浏览」。学习提醒开关会申请通知权限。
4. 桌面小组件：「我的 → 添加桌面小组件」，或长按桌面在小组件列表找「斩词 · 今日计划」。
5. **更新 App**：直接覆盖安装新 APK（同包名、同签名）。不要卸载；重要更新前可在「我的 → 数据备份」导出 JSON。

## 更新与学习数据安全

- **覆盖安装即更新**：保持 `com.zhanci.app`、同一签名、递增 versionCode，Android 会保留 SharedPreferences 中的学习进度、打卡、设置与词书状态。
- **不要卸载再安装**：卸载会清除私有数据；换机、签名变更或重装前，先「我的 → 数据备份」导出 JSON，装好后导入。
- **签名密钥必须固定**：密钥不在仓库中，保存在本地 `.toolchain/keystore/zhanci.jks`；请和密码一起备份到安全位置。构建脚本在密钥缺失时默认拒绝自动生成新密钥。
- **已实测升级**：v1.0.0 → v1.1.0、v1.1.0 → v1.2.0、v1.3.0 → v1.4.0、v1.4.0 → v1.4.1 覆盖安装后，学习进度、连续打卡、提醒时间、桌面小组件数据保留。
- 词库更新（新增第二本词书）不会清空原有学习记录；词条状态按英文 term 共享。
- 源码级策略见 [docs/UPDATE.md](docs/UPDATE.md)。

## 权限说明

- `POST_NOTIFICATIONS`（Android 13+，可选）：仅用于本地学习提醒。
- `RECEIVE_BOOT_COMPLETED`：重启后恢复提醒计划。
- `VIBRATE`：答题震动，可关闭。
- **没有** INTERNET、存储、位置、通讯录、麦克风、日历权限。
- 所有数据只在本机；没有账号、没有云端同步。

> 注：当前版本仍然完全离线。如果后续要接入在线真人发音、云端 AI 或检查更新，需要新增 INTERNET 权限并同步更新隐私政策；OPPO 小布建议/AndesGPT 还需要企业资质与平台联调，详见下方说明。

## OPPO / ColorOS 兼容性

- **targetSdk 35 / minSdk 23**：满足 Android 15 / ColorOS 15+ 的 targetSdk 与 v2 签名要求。
- **64 位 / 16KB page**：纯 Java，无 `.so`、无 `lib/`，天然满足。
- **Edge-to-edge / 挖孔屏**：WindowInsets + DisplayCutout 适配；API 30+ cutout ALWAYS。
- **深色模式 / 字体缩放 / 小屏**：已验证；OPPO 会使用系统 OPPO Sans 字体。
- **线性马达**：VibrationEffect 预置效果优先，旧系统降级短震动。
- **自启动限制**：提醒依赖通知与后台唤醒；若收不到，请在 ColorOS 设置中允许「自启动 / 后台运行」并开启通知。每次打开 App 会补排提醒。
- **已知限制**：锁定竖屏，折叠屏/平板双栏未做；未在真实 OPPO 机器回归；系统 TTS 英文语音取决于手机语音引擎。

详见 [docs/OPPO兼容性适配.md](docs/OPPO兼容性适配.md)。

### 关于「小布建议」与端侧 AI

- **小布建议 / 意图框架无法在本仓库独立接入**：OPPO 官方要求企业开发者认证、云侧或白名单端侧意图共享、与 OPPO 联调发版；相关依据见文档第 6 节。本 App **没有宣称已接入小布建议**。
- **已实现的本地替代**：桌面 AppWidget、每日通知提醒、应用内复习提醒。
- **端侧 AI**：系统 TTS 本地英文发音 + 本地贝叶斯记忆模型；**没有**接入云端大模型/AndesGPT，也不需要联网。
- 若取得 OPPO 企业资质，可按意图框架文档评估小布卡片接入。

## 词库

- 原始手写照片与练习册 PDF 是私人学习资料，**不包含在公开仓库**；仓库包含完整转录数据：
  - `content/raw/`、`content/curate/`、`content/enrich/`：手写笔记词库的转录、精选、补充数据
  - `content/final/deck.json`：最终 965 条「考研阅读手记」词库（681 单词 + 284 短语），构建时 -> `assets/deck.json`
  - `content/workbook/deck.json`：37 页练习册解析出的 2920 条「练习册配套单词」词库，构建时 -> `assets/workbook.json`
  - 练习册词条带 `page`、`lesson` 字段；页码来源在 App 内显示为「练习册 Pxx」。
- 手写/PDF 转录难免有少量误读；原始数据与最终词库都保留，便于修正。

## 构建

依赖：Windows、JDK 17、Android SDK platform 35 / build-tools 35.0.0、Python 3（辅助脚本）。不使用 Gradle；`build.ps1` 完成 aapt2 → javac → d8 → zipalign → apksigner。

签名密钥**不在仓库**。准备本地 keystore（不要提交），设置密码环境变量：

```powershell
$env:JAVA_HOME = (Get-ChildItem .\.toolchain -Directory -Filter 'jdk-17*').FullName
$env:ANDROID_HOME = "$PWD\.toolchain\sdk"
$env:ANDROID_SDK_ROOT = $env:ANDROID_HOME
$env:ZHANCI_KS_PASS = '你的密钥密码'
$env:PYTHON = 'C:\Python311\python.exe'
$sb = [scriptblock]::Create((Get-Content -Raw .\build.ps1))
& $sb
```

默认从 `.toolchain\keystore\zhanci.jks` 读取密钥；不存在时构建脚本会拒绝自动生成新密钥（除非 `ZHANCI_ALLOW_NEW_KEY=1`）。输出：`dist/zhanci-1.4.1.apk`。

## 已验证 / 待验证

已在 Android 15（API 35）模拟器验证：安装、首启隐私/访客、无配图学习卡、选词+发音、拼写系统英文键盘/字母框/提示/自动判分/错误重考、拼写语音、OPPO 弹窗/时间选择/切换词书、统计、词表、深色模式、fontScale 1.3、720×1280 小屏、桌面小组件、通知权限与提醒、数据导出、覆盖升级后学习数据保留、动画/系统减少动态效果、APK 签名/权限检查。

待 OPPO 真机验证：ColorOS 15/16/17 挖孔/曲面/折叠屏、自启动与提醒到达率、系统 TTS 英文发音、小组件尺寸/圆角、商店截图（1080×1920）与隐私政策公网 URL。

## 目录

```text
app/                    Android 工程（Java + XML，无 AndroidX/无 Gradle）
  src/main/java/com/zhanci/app/
    data/ model/ reminder/ ui/ ui/dialog/ util/ view/ widget/
  src/main/res/         布局 / drawable / 主题 / 图标 / 小组件
  src/main/assets/deck.json, workbook.json
build.ps1               手工构建脚本
content/                词库转录、精选、补充、最终数据、练习册数据
docs/                   OPPO 兼容性、更新策略、隐私政策、GitHub 维护
dist/                   安装包、源码归档、截图
.github/                CI、Issue/PR 模板
```

## 版本

- v1.4.1（当前）：移除单词配图；练习册 2920 词第二词书 + 切换词书、系统英文键盘拼写 + 字母框 + 语音、OPPO 弹窗/时间选择、完整动效、悬浮导航
- v1.4.0：第二词书、系统键盘拼写、OPPO 菜单与完整动效
- v1.2.0：数据导出/导入、升级数据保留、悬浮底部导航
- v1.1.0：OPPO 风格、桌面小组件、每日提醒、线性马达、端侧记忆模型、选词发音
- v1.0.0：首个可安装版本（选词 / 拼写 / SRS / 统计）

## 许可

个人学习项目。代码与词库公开用于学习参考，**未授权商业使用、二次分发或冒名发布**；第三方素材/字体/emoji 版权归各自所有者。若需商用或再分发，请先联系仓库作者。