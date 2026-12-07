# 斩词 ZhanCi · 把单词，一刀斩下

一个**完全离线**的 Android 背单词应用，用「选词 + 拼写 + 间隔复习」的方式记单词，并配有桌面小组件、每日学习提醒和端侧记忆模型；设计采用 OPPO 风格的绿色/圆角/大卡片视觉。

- 安装包：[dist/zhanci-1.2.0.apk](dist/zhanci-1.1.0.apk)（279 KB，Android 6.0+，targetSdk 35）
- 包名：`com.zhanci.app` ｜ 版本：1.2.0 ｜ 签名：v1 + v2 + v3
- 公开仓库：https://github.com/1219020260/zhanci
- 词库来自 32 页手写英语笔记：**965 个词条**（681 单词 + 284 精选短语）
- 升级数据安全：同包名、同签名覆盖安装会保留全部学习数据；另有「导出/导入学习数据」双保险

![首页](dist/screenshots/01-home.png)

## 功能

- **学习 / 选词**：单词卡展示音标、发音、例句、笔记与 emoji 配图；选词页也可点「听发音」，随后做中文释义四选一，答错本组内再考一次。
- **拼写**：根据中文释义、词性、音标和挖空例句，用应用内自绘 QWERTY 键盘拼写；支持提示、自动判分、错误答案回显与重考。
- **语音朗读**：全部单词卡、选词、复习反馈和结果页均接入系统 TTS（端侧语音引擎），支持点读与自动发音；无可用英文语音时会提示，不影响拼写主流程。
- **间隔复习 + 端侧记忆模型**：按 1/2/4/7/15/30 天 SRS 复习，并用简化的贝叶斯知识追踪在本地动态调整间隔、优先安排薄弱词；不联网、无模型下载。
- **桌面小组件**：4×2 今日计划卡片，显示进度、连续打卡、待复习数；一键开始学习/复习，随学习进度自动更新。
- **每日学习提醒**：可设每日提醒时间；Android 13+ 动态申请通知权限；关机重启后会恢复提醒计划。
- **专项练习 / 词表**：选词练习、拼写挑战；965 个词条按原稿页码分组，可搜索、查看状态。
- **统计**：累计学习、已掌握、正确率、打卡天数、近 5 周热力图、掌握分布、端侧记忆强度。
- **我的**：每日目标、自动发音、震动、学习提醒时间、昵称、添加桌面小组件、数据备份、隐私政策、清除记录。
- **数据备份**：设置里可导出学习数据为本地 JSON（系统文件选择器保存），换机/重装/换签名前可导入恢复。
- **Haptics**：优先使用系统预置的 click / heavy-click 震动效果，适配线性马达；可按需关闭。
- **设计**：OPPO/ColorOS 风格绿色主色、薄荷底色、大圆角卡片、胶囊按钮、**悬浮式底部导航**；支持深色模式、字体缩放、小屏、edge-to-edge、挖孔屏安全区。
- **隐私**：完全离线、无网络/存储/定位/通讯录权限；首启隐私勾选 + 「暂不同意，仅浏览」访客模式；不收集、不上传任何个人信息。

| 学习卡 | 选词 | 我的 |
| --- | --- | --- |
| ![](dist/screenshots/02-learn-card.png) | ![](dist/screenshots/03-choice.png) | ![](dist/screenshots/06-profile.png) |

| 桌面小组件 | 每日提醒 |
| --- | --- |
| ![](dist/screenshots/04-widget.png) | ![](dist/screenshots/05-reminder.png) |

## 安装

1. 把 `dist/zhanci-1.1.0.apk` 传到 OPPO 手机。
2. 用文件管理器点击 APK，允许「安装未知来源应用」后安装。
3. 首次打开会请求阅读并同意隐私政策；可选择「暂不同意，仅浏览」。学习提醒开关会额外请求通知权限。
4. 桌面小组件：在「我的 → 添加桌面小组件」中一键添加；也可以长按桌面在小组件列表中找到「斩词 · 今日计划」。
5. 更新 App：直接将新 APK 覆盖安装即可（同包名、同签名），学习数据不会丢失；重要更新前可在「我的 → 数据备份」导出 JSON。

## 更新与学习数据安全

- **覆盖安装即更新**：保持 `com.zhanci.app` 包名、同一签名和递增的 `versionCode`，Android 会保留 SharedPreferences 中的学习进度、打卡、设置和词库状态。
- **不要卸载再安装**：卸载会清除应用私有数据；换机、签名变更或需要重装前，先在「我的 → 数据备份」导出 JSON，装好后导入。
- **签名密钥必须固定**：签名密钥不随仓库公开，保存在本地 `.toolchain/keystore/zhanci.jks`；请把它和密码备份到安全位置。构建脚本在密钥缺失时默认拒绝自动生成新密钥，避免无意中造成无法覆盖安装。
- **已实测升级**：v1.1.0 → v1.2.0 覆盖安装后，已学词数、连续打卡、学习提醒时间、桌面小组件数据全部保留；v1.0.0 → v1.1.0 升级也验证过。
- 源码级更新策略见 [docs/UPDATE.md](docs/UPDATE.md)。

## 权限说明

- `POST_NOTIFICATIONS`（Android 13+，可选）：仅用于本地学习提醒。
- `RECEIVE_BOOT_COMPLETED`（普通权限）：手机重启后恢复提醒计划。
- `VIBRATE`（普通权限）：答题震动，可在设置中关闭。
- **没有** INTERNET、存储、位置、通讯录、麦克风、日历等权限。
- 通知和震动都只在本机工作，不联网、不上传数据。

## OPPO / ColorOS 兼容性

- **targetSdk 35 / minSdk 23**：满足当前 Android 15 / ColorOS 15+ 的 targetSdk 与 v2 签名要求。
- **64 位 / 16KB page**：纯 Java，无 `.so`、无 `lib/`，天然满足；UI 不依赖 native 库。
- **Edge-to-edge / 挖孔屏**：Android 15 强制边到边，代码按 WindowInsets + DisplayCutout 适配；API 30+ 将 cutout 模式设为 `ALWAYS`。
- **深色模式 / 字体缩放 / 小屏**：已在 Android 15 模拟器逐页验证；OPPO 机器会使用系统 OPPO Sans 字体。
- **线性马达**：VibrationEffect 预置效果优先，旧系统降级为短震动。
- **ColorOS 自启动限制**：每日提醒依赖系统通知与后台唤醒；若收不到提醒，可在 ColorOS 设置中允许「自启动 / 后台运行」并开启通知。App 内每次打开都会补排提醒。
- **已知限制**：仍锁定竖屏，折叠屏/平板/平行视窗的大屏双栏布局未做；未在真实 OPPO 机器上回归；系统 TTS 英文语音取决于手机语音引擎。

详细的 27 条 OPPO 文档对照、ColorOS 17 / 大屏 / 隐私审核要求见 [docs/OPPO兼容性适配.md](docs/OPPO兼容性适配.md)。

### 关于「小布建议」与端侧 AI

- **小布建议 / 意图框架无法在本仓库中独立接入**：OPPO 官方要求企业开发者认证、云侧或白名单端侧意图共享、与 OPPO 联调发版；相关结论与原文依据见文档第 6 节。因此本 App **没有宣称已接入小布建议**。
- **已实现的本地替代**：桌面 AppWidget、每日通知提醒、应用内复习提醒。
- **端侧 AI 能力**：使用系统 TTS 做本地英文发音；使用本地贝叶斯记忆模型动态调整复习顺序与间隔。**没有**接入云端大模型 / OPPO AndesGPT，也不需要联网。
- 若未来取得 OPPO 企业资质，可按意图框架文档评估小布卡片接入。

## 词库

- 原始手写照片是私人学习资料，**不包含在公开仓库中**；仓库包含完整转录数据：
  - `content/raw/`：4 个转录文件，1318 条原始记录
  - `content/curate/`：短语精选，保留 284 条
  - `content/enrich/`：单词音标、例句、中文翻译、emoji
  - `content/final/deck.json`：最终 965 条词库，构建时打包为 `assets/deck.json`
- 词条保留原稿页码（P1–P32），可在「词书 → 查看词表」中查看。
- 手写转录难免有少量误读；原始数据与最终词库都保留，便于修正。

## 构建

依赖：Windows、JDK 17、Android SDK platform 35 / build-tools 35.0.0、Python 3（构建辅助脚本）。没有使用 Gradle，`build.ps1` 会完成 aapt2 → javac → d8 → zipalign → apksigner。

签名密钥**不在仓库中**。准备本地 keystore（不要提交），并设置密码环境变量：

```powershell
$env:JAVA_HOME = (Get-ChildItem .\.toolchain -Directory -Filter 'jdk-17*').FullName
$env:ANDROID_HOME = "$PWD\.toolchain\sdk"
$env:ANDROID_SDK_ROOT = $env:ANDROID_HOME
$env:ZHANCI_KS_PASS = '你的密钥密码'
$env:PYTHON = 'C:\Python311\python.exe'   # 可选，默认使用 PATH 中的 python
$sb = [scriptblock]::Create((Get-Content -Raw .\build.ps1))
& $sb
```

默认从 `.toolchain\keystore\zhanci.jks` 读取密钥；如不存在会用上述密码生成开发签名。输出：`dist/zhanci-1.1.0.apk`。

## 已验证 / 待验证

已在 Android 15（API 35）模拟器验证：安装、首启隐私/访客模式、学习卡、选词+发音、拼写判分与错误重考、结果页彩带、统计、词表、深色模式、fontScale 1.3、720×1280 小屏、桌面小组件添加/数据更新、通知权限申请与提醒通知、数据导出、v1.1.0→v1.2.0 覆盖升级后学习数据保留、APK 签名/无 lib/权限检查。

待 OPPO 真机验证：ColorOS 15/16/17 挖孔/曲面/折叠屏、自启动与提醒到达率、系统 TTS 英文发音、小组件在 OPPO 桌面上的尺寸/圆角表现、商店截图（1080×1920）与隐私政策公网 URL。

## 目录

```text
app/                    Android 工程（Java + XML，无 AndroidX/无 Gradle）
  src/main/java/com/zhanci/app/
    data/ model/ reminder/ ui/ util/ view/ widget/
  src/main/res/         布局 / drawable / 主题 / 图标 / 小组件
  src/main/assets/deck.json
build.ps1               手工构建脚本
content/                词库转录、精选、补充、最终数据
docs/                   OPPO 兼容性调研、隐私政策静态页
dist/                   安装包、商店图标、截图
```

## 版本

- v1.2.0（当前）：数据导出/导入、升级数据保留保障、OPPO 悬浮底部导航
- v1.1.0：OPPO 风格、桌面小组件、每日提醒、线性马达、端侧记忆模型、选词发音
- v1.0.0：首个可安装版本（选词 / 拼写 / SRS / 统计）