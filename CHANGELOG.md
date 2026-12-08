# 更新日志

记录词芽（WordSprout，曾用名「斩词」）的可见变更。格式参考 [Keep a Changelog](https://keepachangelog.com/zh-CN/1.1.0/)，
版本号遵循 [语义化版本](https://semver.org/lang/zh-CN/)。

Android 的 `versionCode` 单调递增，且必须使用**同一把签名密钥**发布，否则已安装用户无法覆盖升级。历史版本可从
[Releases](https://github.com/1219020260/zhanci/releases) 下载。

> 关于「离线」的口径：v1.1.0–v1.4.1 条目中的「完全离线/无 INTERNET」描述的是**当时版本**。自 v1.7.0 起应用为「核心离线 + 可选联网」（在线真人发音、检查更新），v1.9.0 新增真题在线释义，v1.9.1 增加应用内下载/安装更新（仅访问 GitHub Release，不发送学习数据），v1.9.2 真题改为逐句翻译、森林视觉重绘、隐私政策改为正式书面版本，v1.9.3 修复 2019 区间切分，v1.9.4 修复年份弹层滚动并细化隐私说明。

## [1.11.2] · 国内 Gitee 更新源 - 2026-12-08（已发布）

> 状态：**已发布**。versionCode 19 / versionName 1.11.2；同包名同签名，可直接覆盖 v1.11.1。

### 变更

- 应用内检查更新优先请求 Gitee 静态更新清单，失败时回退 GitHub Releases；
- 下载白名单支持 Gitee 原始文件及其 CDN 重定向，仍校验 SHA-256、包名、versionCode 与签名；
- 新增国内镜像与 `dist/update.json` 发布流程；
- 隐私口径补充 Gitee（仅获取版本信息，不上传学习数据）。

## [1.11.1] · 自定义词书 TXT 短语增强 - 2026-12-08（已发布）

> 状态：**已发布**。versionCode 18 / versionName 1.11.1；同包名同签名，可直接覆盖 v1.11.0。

### 修复 / 增强

- TXT 自定义词书支持 "give up 放弃" 这类多词短语，自动标记为 phrase；
- 补齐英文默认资源（widget/wordbook/import 相关），修复部分系统语言下资源回退；
- 生词本/错题本、自定义词书、应用内更新与隐私确认逻辑不变。

### 数据

- 包名/签名不变，versionCode 18；v1.11.0 → v1.11.1 覆盖安装保留学习数据。

## [1.11.0] · 生词本 / 错题本 / 自定义词书 - 2026-12-08（已发布）

> 状态：**已发布**。versionCode 17 / versionName 1.11.0；同包名同签名，可直接覆盖 v1.10.0 并保留学习数据。

### 新增

- **生词本**：学习反馈页可一键收藏/取消收藏；按收藏顺序保存，支持从词书页进入、查看释义、移除与清空。
- **错题本**：答错自动加入，后续答对自动移出；支持按错题专项练习。
- **生词/错题专项练习**：从全部词书解析词条，最多 300 个，复用选词、拼写、反馈与 SRS 记录。
- **自定义词书导入**：支持 JSON / CSV / TXT；系统文件选择器导入，自动切换并在「切换词书」中列出；本地保存，不上传。
- 词书页新增「我的词库」：生词本、错题本、导入自定义词书三个入口。

### 数据

- 包名/签名不变，versionCode 17；新增 SharedPreferences 键 `bookmarks`、`wrong_terms` 等，原有学习数据兼容；v1.10.0 → v1.11.0 覆盖安装保留数据。

## [1.10.0] · 统一包：双版合并 + 运行期品牌自适应 - 2026-12-08（已发布）

> 状态：**已于 2026-12-08 发布**（tag `v1.10.0`，Latest）。OPPO/ColorOS 版与小米澎湃OS 版合并为一个安装包：`versionCode 16` / `versionName 1.10.0`，同包名同签名，可直接覆盖 v1.9.4 与 v1.9.4-hyperos 并保留学习数据。

### 新增

- **运行期品牌识别** `util/DeviceBrand`：读取 `Build` 与系统属性（`ro.mi.os.version.name`、`ro.miui.ui.version.name`、`ro.build.version.opporom`、`ro.build.version.oplusrom`、`ro.coloros.version`），识别小米/Redmi/POCO、OPPO/一加/realme、vivo、荣耀、三星与其他品牌，不申请权限、不上传信息
- 「我的」页脚与「关于」弹窗展示识别到的机型 + ROM，并给出该品牌的后台保活/通知设置路径（HyperOS / MIUI / ColorOS / OriginOS / MagicOS / 通用）

### 变更

- **折叠悬停按品牌启用**：`FoldPosture` 仅在小米设备注册 `Settings.Global.display_features` 监听；其他品牌直接降级为普通单栏，不做无意义监听
- **应用内更新通道合并**：同时接受正式 tag（`vX.Y.Z`）与历史版别 tag（`vX.Y.Z-hyperos`），按语义版本取最高，同版本优先正式 tag；旧小米版用户可直接收到统一包，统一包不会被旧 `-hyperos` 包串版
- 发行标识 `Edition` 改为 `unified`，正式 tag/资产不再带版别后缀
- 构建版本提升：`versionCode 15 → 16`、`versionName 1.9.4-hyperos → 1.10.0`，产物 `dist/ciya-1.10.0.apk`
- 关于文案改为「单一安装包 + 运行期品牌自适应」口径

### 保留（来自 main v1.9.4 与 hyperos）

- 逐句翻译（68 篇 / 1,281 句）、词汇森林、年份弹层滚动修复、正式书面隐私、应用内下载安装更新
- 600/840dp 断点、侧栏与双列首页、折叠悬停/折痕避让、键鼠快捷键、PiP 单词浮窗、媒体播控、2×2/4×2/4×4 小部件、monochrome 图标/快捷方式、英文默认 + `values-zh`

## [1.9.4-hyperos] · 小米澎湃OS 大屏版合并 main v1.9.4 - 2026-12-08（本地构建，未发布）

> 状态：**本地合并 + 构建，未打 tag、未发 Release、未 push**。合并 main `38a656c`（v1.9.4，versionCode 15），在 v1.9.3-hyperos 基础上同步年份选择弹层滚动修复与隐私说明细化。产物 `work/github/ciya-1.9.4-hyperos.apk`：1,000,897 字节，SHA-256 `4BA87E68196738C797E469141490F01717E146BC5E6A3F45E9386C0C21950F96`，versionCode 15，versionName 1.9.4-hyperos，正式 keystore 签名（证书 SHA-256 `064bab40...`，与 OPPO 版相同）。

### 同步内容（来自 main v1.9.4）

- 年份选择弹层可滚动到 2022–2026：`OppoSheet` 对长列表（>8 项）在 show 前把滚动容器高度设为 54% 屏高，`show()` 内再按 56% 屏高兜底；与分支原有 `DialogFit` 大屏限高共存
- 隐私说明细化：联网触发条件、系统 TTS、IP/请求头与境外服务、访客模式、隐私同意状态本地保存
- 更新确认文案新增「年份选择弹层滚动修复」「隐私说明细化」两条

### 版别

- versionCode 15 与 OPPO v1.9.4 同号 → 两版可互相覆盖安装、学习记录保留（未真机验证）
- versionName `1.9.4-hyperos`；`UpdateChecker` 的 `-hyperos` 过滤与下载/安装校验不变

---

## [1.9.4] · 年份弹层滚动修复 + 隐私细化 - 2026-12-08（已发布）

> 状态：**已于 2026-12-08 发布**（tag `v1.9.4`，Latest）。`dist/ciya-1.9.4.apk` 926,554 字节，versionCode 15，SHA-256 `C8A9C0B2DB5CE97B6768F63572F722E245DDE61E4B8D024094041A033BA81119`；v1.9.3 为历史版本。小米澎湃OS 大屏 Beta：[v1.9.4-hyperos](https://github.com/1219020260/zhanci/releases/tag/v1.9.4-hyperos)。

### 修复

- 修复考研英语二年份选择弹层：可滚动到 2022–2026（含最早/最新年份），避免早期年份无法选到

### 变更 / 隐私

- 隐私政策细化：明确联网触发条件（在线真人发音/点开单词自动发音时的自动请求、真题查词、检查更新）、系统 TTS 本地朗读、联网服务方接收 IP 地址/请求时间/必要 User-Agent、访客模式不保存学习数据且不联网

### 数据

- 包名/签名不变，versionCode 15；未改 SharedPreferences 结构、权限列表与词库/词书；逐句翻译仍为 68 篇 / 1,281 句（`assets/exam_sentences.json` 877,688 字节）；v1.9.3 → v1.9.4 覆盖安装保留学习数据（待 QA 最终确认）

## [1.9.3-hyperos] · 小米澎湃OS 大屏版合并 main v1.9.3 - 2026-12-08（本地构建，未发布）

> 状态：**本地合并 + 构建，未打 tag、未发 Release、未 push**。合并 main `7a6d45b`（v1.9.3，versionCode 14），在 v1.9.2-hyperos 基础上同步 2019 区间逐句切分修复（逐句翻译 68 篇 / 1,281 句）与版本号。产物 `work/github/ciya-1.9.3-hyperos.apk`：1,000,897 字节，SHA-256 `EBE6567F078890AB6E9634CCD738D835868433B854297EE424325E564AE2CDBA`，versionCode 14，versionName 1.9.3-hyperos，正式 keystore 签名（证书 SHA-256 `064bab40...`，与 OPPO 版相同）。

### 同步内容（来自 main v1.9.3）

- 逐句翻译切分修复：2019 区间避免句子被截断/两句合并；`assets/exam_sentences.json` 更新为 68 篇 / 1,281 句
- 更新确认文案补充「修复逐句翻译切分」条目
- `README.md` / `CHANGELOG.md` 版本与构建说明更新

### 版别

- versionCode 14 与 OPPO v1.9.3 同号 → 两版可互相覆盖安装、学习记录保留（未真机验证）
- versionName `1.9.3-hyperos`；`UpdateChecker` 仍只认 `-hyperos` tag / `-hyperos.apk` 资产；下载/安装校验不变

---

## [1.9.3] · 2019 区间切分修复（最终逐句） - 2026-12-08

> 状态：**已发布（2026-12-08）**。`dist/ciya-1.9.3.apk` 926,554 字节，versionCode 14，SHA-256 `D29872349A776D113E91EE01AE5E43FA7A3F4146773E9DAA065CB2B8B433F74E`；GitHub Release：[v1.9.3](https://github.com/1219020260/zhanci/releases/tag/v1.9.3)。

### 修复

- 修复 2019 区间切分/截断问题，逐句翻译最终为 **68 篇 / 1,281 句**（v1.9.2 首版为 1,284 句）
- 逐句题目经最终切分校验，避免句子被截断或两句合并

### 数据

- 包名/签名不变，versionCode 14；**未改 SharedPreferences 结构、权限列表与词库/词书**；更新只读资源 `assets/exam_sentences.json`（68 篇 / 1,281 句，877,688 字节）；原 `exam2.json` 保留为历史资源；v1.9.2 → v1.9.3 覆盖安装保留学习数据（待 QA 最终确认）

---

## [1.9.2-hyperos] · 小米澎湃OS 大屏版合并 main v1.9.2 - 2026-12-08（本地构建，未发布）

> 状态：**本地合并 + 构建，未打 tag、未发 Release、未 push**。分支 `feature/hyperos-large-screen` 合并 main 的 v1.9.2 最终状态（`0a0f583` + 逐句切分修复 `38f3155` + 清理 `e4a36b6`；不含后续 v1.9.3/versionCode 14）后的首个可覆盖安装的小米版构建。产物 `work/github/ciya-1.9.2-hyperos.apk`：1,000,897 字节，versionCode 13，versionName 1.9.2-hyperos，SHA-256 `E1DD2FCFEDFC523F8DD6A1131F82CD9B57388A8ED88BB0F0A7CDF0B485B762E5`；正式 keystore 签名，证书 SHA-256 `064bab40966fa05b134e941ae34007b02b5e4160ec8ff59815703a302eb06fa6`，与 OPPO 版 `ciya-1.9.2.apk` 相同。

### 合并接入（来自 main v1.9.2）

- 考研英语二逐句翻译：`ExamSentence*`、`ExamSentenceRepository`、`ExamSentenceActivity`、`activity_exam_sentence.xml`、`assets/exam_sentences.json`（68 篇 / 1,284 句，切分修复后的 v1.9.2 最终数据）与首页入口（原「考研英语二真题」按钮 → 逐句翻译）
- 词汇森林视觉重绘（main 版 `ForestView`）
- 应用内下载并安装更新（`UpdateDownloader` / `UpdateInstaller` / `UpdateDownloadDialog` / `UpdateFileProvider` / `dialog_update_download.xml` / `REQUEST_INSTALL_PACKAGES`）
- 正式书面隐私政策与更新确认文案（v1.9.2，6 项权限）、更新弹窗精简、Android 6 下载兼容

### 保留的 HyperOS 大屏能力

600/840dp 断点、侧边导航与内容限宽、双列首页、折叠/悬停、键鼠与快捷键、画中画单词浮窗、媒体播控、多尺寸小部件、快捷方式、英文默认（中文 `values-zh`）、深色/字号/无障碍适配。

### 版别与更新安全

- 新增 `util/Edition` 与 `res/values/edition.xml`（`edition_name=HyperOS`）
- `UpdateChecker` 改为查询 `/releases?per_page=30`，只接受 tag 以 `-hyperos` 结尾、资产名以 `-hyperos.apk` 结尾的 Release；OPPO 版与小米版互不串版
- 下载/安装校验沿用 main：SHA-256、固定域名白名单、≤100MB、包名 `com.zhanci.app`、versionCode 更高、同签名证书

### 数据

- 包名 `com.zhanci.app`、签名不变，versionCode 13 与 OPPO v1.9.2 同号 → **两版可互相覆盖安装、学习数据保留**（未启动模拟器/真机验证，需 QA 在真机确认）
- versionName 由 1.9.2 变为 1.9.2-hyperos，首次启动会再确认一次「安全与隐私更新」（`notice_version` 机制不变）

---

## [1.9.2] · 逐句翻译改版 + 森林重绘 + 正式书面隐私政策 - 2026-12-08

> 状态：**已发布（2026-12-08）**。`dist/ciya-1.9.2.apk` 926,554 字节，versionCode 13，SHA-256 `2E49DD3731EF514BD71F0A761490EAE619757E23B968736FE47D9501B2841707`；GitHub Release：[v1.9.2](https://github.com/1219020260/zhanci/releases/tag/v1.9.2)。QA 通过：逐句翻译/切分修复、森林重绘、正式书面隐私政策、更新弹窗精简、Android 6 下载兼容、应用内更新与覆盖安装数据保留。

### 变更

- 考研英语二由「阅读 + 理解题」改为**逐句中文翻译四选一**：68 篇阅读按句切分共 **1,284 句**（v1.9.3 最终修正为 1,281 句）；每句四选一，选择后即时判对错并标出正确项，显示本句进度（第 n/N 句）与本篇得分，可下一句 / 查看本篇结果 / 下一篇；句中点击单词仍可查释义与发音；**修复切分：避免句子被截断或两句合并**（由 1,263 句修正为 1,281 句）
- 词汇森林视觉重绘：分层山丘、晨雾、太阳/月光、远中近三层森林、主树、小径、花与萤火，深色模式为夜空；幼苗态放大展示，深色/多树截图验证通过；静态风景烘焙位图，仅主树冠/草叶/光点动态
- 隐私政策改为正式书面版本：应用内隐私页与 GitHub Pages 隐私政策统一结构（引言 / 适用范围 / 处理原则 / 本地保存 / 联网与第三方 / 权限 / 数据安全 / 保存与删除 / 未成年人 / 政策更新 / 联系方式 / 生效日期），版本 1.9.2、日期 2026-12-08，内容与 App `privacy_body` 一致
- 更新弹窗精简：检查更新弹窗的 Release 说明去除 Markdown 标记（`#` / `*` / 反引号）、合并多余空行并限制为 180 字符，避免超长弹窗

### 修复

- Android 6 下载兼容：更新包下载读取大小由 `getContentLengthLong()` 改为 API 23 可用的 `getContentLength()`，避免 Android 6.0 上异常；SHA-256 / 100MB / 重定向白名单校验不变

### 数据

- 包名/签名不变，versionCode 13；**未改 SharedPreferences 结构、权限列表与词库/词书**（仍为 6 项权限、含 `REQUEST_INSTALL_PACKAGES`）；新增只读资源 `assets/exam_sentences.json`（68 篇 / 1,284 句，878,120 字节），原 `exam2.json` 保留为历史资源；v1.9.1 → v1.9.2 覆盖安装保留学习数据（已随 v1.9.2 发布）

## [1.9.1] · 应用内更新 + 不透明弹窗 - 2026-12-08

> 状态：**已发布（2026-12-08）**。`dist/ciya-1.9.1.apk` 656,063 字节，versionCode 12，SHA-256 `488551DBB79331F5D6A86B37D940DE509767515707C9F97CE3894C9353265662`；GitHub Release：[v1.9.1](https://github.com/1219020260/zhanci/releases/tag/v1.9.1)。

### 新增

- 应用内更新：检查更新发现新版本后可直接下载 APK 并调起系统安装器；下载进度为不透明弹窗、可取消
- 下载前校验：仅接受 GitHub Release 的 `.apk` asset（`github.com` 固定域名、重定向仅 `*.githubusercontent.com`、总大小 ≤100MB），并校验 GitHub API 提供的 `sha256`
- 安装前校验：包名 `com.zhanci.app`、versionCode 必须更高、与当前安装包相同签名证书，任一失败即阻止；需用户允许「安装未知应用」
- 所有弹窗 / 底部 Sheet / 时间选择 / 更新确认 / 下载进度改为不透明背景

### 变更

- 检查更新弹窗按钮改为「下载并安装」，并提示「下载后会校验 SHA-256 与安装包签名」；下载失败可跳转 Release 手动下载
- 弹窗视觉统一：`dialog_surface` 不透明底（浅色 `#FFFFFF` / 深色 `#FF182A30`），不再透出页面内容

### 权限

- 新增 `REQUEST_INSTALL_PACKAGES`（普通权限）：仅用于应用内下载更新后调起系统安装器；用户还需在系统设置允许「安装未知应用」
- 新增只读 `FileProvider`（authority `com.zhanci.app.updates`，`exported=false`，`grantUriPermissions=true`），只向系统安装器暴露缓存中的更新 APK

### 数据

- 包名/签名不变，versionCode 12；**未改 SharedPreferences 结构与词库**；v1.9.0 → v1.9.1 覆盖安装保留学习数据（已随 v1.9.1 发布）
- 新的更新提示版本会触发一次「安全与隐私更新」确认（`notice_version` 机制不变）

## [1.9.0] · 考研英语二真题 + 安全加固 - 2026-12-07

> 状态：**已发布（2026-12-07）**。`dist/ciya-1.9.0.apk` 647,788 字节，versionCode 11，SHA-256 `63283293E2DF1824CDB9BADD253ADEDC9ED78238D94B063BD9938DF81A8460DD`；GitHub Release：[v1.9.0](https://github.com/1219020260/zhanci/releases/tag/v1.9.0)。QA 通过：更新确认弹窗、覆盖安装数据保留、森林/每日目标、拼写防作弊、真题答题与查词、联网与访客拦截、无 FATAL。

### 新增

- 考研英语二真题：2010–2026（17 年）68 篇阅读 / 340 道四选一；按年份 / Text 选题、提交判分、可重新做题；文章内点击单词查词义与发音
- 查词：本地词书优先；未收录时自动联网请求有道在线释义（`dict.youdao.com/suggest`，仅发送当前单词）
- 合并 v1.8.0 内容：首页词汇森林（每 10 词一树、掌握结果实、点击进统计）、每日目标自定义（>0 整数、无上限）
- 每次版本更新强制确认：更新后首次启动（新安装首次进入首页也会触发一次）展示「安全与隐私更新」与「本次更新」，可查看完整隐私政策；不可取消、点击外部不关闭；「同意并继续」后进入，「退出」则关闭应用，未同意下次启动再次提示（`notice_version` 记录已同意的版本；访客模式下也单独持久化，避免重复弹窗）
- 拼写提示防作弊：使用过提示的拼写题即使填满字母也不计为通过（修复「连续点提示字母直接拼完」的问题）

### 安全 / 隐私

- 网络明文禁用：`network_security_config` + `usesCleartextTraffic=false`，仅允许 HTTPS
- 备份导入 2MB 上限；继续校验本应用备份格式（`app=zhanci`）
- 检查更新链接白名单：只允许 `https://github.com/1219020260/zhanci/releases/` 下的页面
- 点击劫持防护：所有 Activity 与自绘对话框窗口启用 `setFilterTouchesWhenObscured(true)`
- 真题查词合规：仅同意隐私政策后（非访客）联网；固定 HTTPS 主机、不跟随重定向、响应体 512 KB 上限
- 访客联网收敛：访客模式下在线真人发音、真题查词与检查更新均不联网（提示先同意隐私政策；系统 TTS 仍可用）
- 备份导入异常兜底：深层嵌套 JSON 解析异常不再崩溃（catch Throwable），失败保持原数据
- ITGSA / OPPO 公平运行内存适配：`TRIM` / `KILL` 广播接收器，`KILL` 前同步 flush 学习数据；按安全审计修复，不再对外部传入的不可信 `Binder` 执行回调（3 秒内落盘约束）
- 日志收敛：发版构建不输出 `Log.d` / `Log.v` 调试日志（错误日志保留）
- 无 WebView 组件

### 数据

- 包名/签名不变，versionCode 11；v1.7.0 → v1.9.0 覆盖安装保留学习数据（v1.8.0 为内部构建，未单独发版）
- 新增 `assets/exam2.json`（320,942 字节）为只读资源；新增 SharedPreferences `notice_version`（记录已同意的更新说明版本，访客模式下也单独落盘以避免重复弹窗，旧版本忽略）；其余数据 key 不变，每日目标（>0 无上限）、词书选择、提醒、小组件等设置保留

## 1.8.0 · 词汇森林（内部构建，未单独发版，内容并入 1.9.0） - 2026-12-07

> 状态：内部构建，**未发布、未打 tag**；其功能已并入 v1.9.0。

### 新增

- 首页「我的词汇森林」：按当前词书累计学习词数生长，每 10 个词长成一棵树（视图最多同时呈现 12 棵，累计数继续增长），已掌握的词结金色果实；芽苗/树冠缓慢摆动，点击卡片进入统计
- 森林采用纯 Canvas 绘制与流体色板，无图片资源；支持系统「减少动态效果」
- 每日目标支持自定义：预设 10/20/30/50 词/天，也可输入任意大于 0 的整数、不设上限；首页进度环、今日计划与打卡判定同步
- 树苗/树林状态与词书进度实时同步（切换词书后按当前词书统计）

### 数据

- 包名/签名不变，versionCode 10；v1.7.0 → v1.8.0 覆盖安装保留学习数据；森林由本机学习数据派生，每日目标沿用原 `goal` 键，不新增 SharedPreferences 结构
- 可选联网（在线真人发音/检查更新）与 v1.7.0 相同：默认关闭/手动触发，权限不变（INTERNET / ACCESS_NETWORK_STATE），不发送学习数据

## [1.7.0] · 可选联网与系统能力替代 - 2026-12-07

### 新增

- 「在线真人发音」（默认关闭）：对单个英文单词通过有道词典发音服务获取真人音频，失败/断网自动回退系统 TTS；不发送学习记录
- 「检查更新」：手动向 GitHub Releases 查询最新版本，发现新版本可打开下载页
- Android 12+ 弹窗窗口模糊（系统支持时），不支持时回退现有半透明玻璃材质
- 本地「灵感主题」：流体背景色相按日期轻微变化，作为 AI 主题的本地替代
- 设置页新增在线发音开关与版本检查入口

### 权限

- 新增 INTERNET / ACCESS_NETWORK_STATE，仅用于上述可选功能；核心词库、复习与记录仍在本机
- 隐私政策/应用内隐私页同步更新联网说明与数据流向

### 数据

- 包名/签名不变，versionCode 9；v1.6.0 → v1.7.0 覆盖安装保留学习数据

## [1.6.0] · ColorOS 17 流体设计 - 2026-12-07

### 变更 / 新增

- 参考 ColorOS 17「全新流体设计」：极光流体渐变背景、玻璃/半透明卡片、柔光描边、大圆角、流体玻璃底部导航
- 首页新增缓慢漂移的极光流体背景（18s 循环），卡片/标签/拼写/翻译等动效曲线改为 300–460ms 流体 ease-out / spring
- 新流体芽苗 App 图标（青绿→蓝→紫渐变 + 白色芽苗）、自适应图标背景渐变、小组件流体渐变、商店 512 图标更新
- 文案/隐私/关于/通知/引导页保持「词芽 WordSprout」品牌
- 参考 OPPO 通知设计规范与 13771/13772 无缝动画设计：本地缩放淡入过渡 + 系统通知规范；不打包 OPPO 闭源 AAR

### 数据

- 包名/签名不变，versionCode 8；覆盖安装 v1.5.0 → v1.6.0 保留学习数据、词书选择、提醒与小组件

## [1.5.0] · 品牌升级「词芽」+ 考研翻译 - 2026-12-07

### 变更 / 新增

- 品牌从「斩词」升级为「词芽 WordSprout」：新名称、slogan「每天长出一个新词」、新芽苗 App 图标、控件/引导页/关于/隐私/小组件/通知文案全面更新
- 新增「考研翻译」练习：60 道英文长难句四选一中文翻译，训练易混词与同义替换，含解析；从词书页进入
- 首页「今日一句」14 句中英鼓励语轮播；学习卡/拼写页移除单词配图，页面更紧凑
- 通知按 OPPO《通知设计规范》调整：单色芽苗小图标、固定短标题、单行正文、学习提醒通道、CATEGORY_REMINDER
- 词芽 banner/通知/小组件预览/商店 512 图标全部更新

### 数据

- 包名、签名、versionCode 继续递增（7），覆盖安装 v1.4.1 → v1.5.0 保留学习数据
- 昵称仅迁移旧默认「单词猎人」→「词芽园丁」，不覆盖自定义昵称

## [1.4.1] · 移除单词配图 - 2026-12-07

### 新增

- 首页「今日一句」升级为 14 句中英双语鼓励语轮播（8 秒自动切换，可点按换句）

### 变更

- 学习卡移除单词 emoji/插图区域，页码标签移到顶部标签行；页面更紧凑
- 拼写页移除单词 emoji/插图，只保留释义、词性、字母框、提示与系统键盘
- 不改变词库字段与学习逻辑；覆盖安装 v1.4.0 → v1.4.1 实测保留学习数据（versionCode 6）

## [1.4.0] · 练习册词书 + 系统键盘 + 完整动效 - 2026-12-07

### 新增

- 第二词书《练习册配套单词》：解析 37 页 / 73 Lesson，新增 2920 个词条（词性、中文释义、页码、Lesson）
- 词书页「切换词书」入口：首页、词表、统计、桌面小组件随当前词书同步；学习状态按 term 共享
- 拼写改用手机系统英文键盘：隐藏 EditText + textVisiblePassword + IME_FLAG_FORCE_ASCII，进入自动弹出英文 QWERTY
- 拼写页每个字母一个圆角框，输入弹跳、下一格高亮、到长度自动判分；拼写页「听发音」与进入自动朗读一次
- OPPO 风格自定义弹窗 / 底部 Sheet / 时/分选择器，替换全部原生 AlertDialog、TimePickerDialog
- 完整 UI 动效：页面与标签切换、卡片错峰入场、选项 stagger、对错反馈、进度环/数字滚动、统计热力图逐格点亮、结果页彩带、引导页/隐私页入场
- 遵守系统动画时长缩放与「减少动态效果」设置

### 变更

- 底部导航继续使用悬浮胶囊样式；选中态胶囊高亮
- 优化练习册词书的页码标签（练习册 Pxx）、词书来源文案与切换后的统计刷新
- APK 体积 424 KB，仍为纯 Java、无 AndroidX、无第三方 SDK

### 安全

- 权限不变：POST_NOTIFICATIONS / RECEIVE_BOOT_COMPLETED / VIBRATE；**无 INTERNET**、存储、位置等权限
- 数据仍仅保存在本机 SharedPreferences；学习数据导出/导入仍可用
- 覆盖安装 v1.3.0 → v1.4.0 实测保留学习进度、打卡、提醒、小组件数据

## [1.2.0] · 学习数据更新保障 - 2026-12-07

### 新增

- 学习数据**导出 / 导入**：本地 JSON、系统文件选择器保存，不经过网络
- OPPO 风格悬浮式底部导航

### 变更

- 覆盖安装升级时保留全部学习数据（同包名 + 同签名 + 递增 versionCode）
- targetSdk 35，完善深色模式、字体缩放、小屏与 edge-to-edge 适配
- 桌面小组件与每日提醒在升级后保持原有设置

### 安全

- 仍然无 `INTERNET` 权限；数据只存本机，不收集、不上传任何个人信息

## [1.1.0] · OPPO 风格离线背单词 - 2026-12-07

### 新增

- OPPO / ColorOS 风格界面：绿色主色、圆角大卡片、胶囊按钮
- 桌面小组件「斩词 · 今日计划」：进度、连续打卡、待复习数，一键开始学习/复习
- 每日学习提醒：可选时间；Android 13+ 动态申请通知权限；重启后恢复提醒
- 端侧贝叶斯记忆模型：在本地动态调整 SRS（1/2/4/7/15/30 天）复习间隔
- 选词页发音、系统 TTS 朗读与线性马达震动反馈
- 词表：965 个词条按原稿页码分组，可搜索、查看掌握状态

### 安全

- 首启隐私政策确认与访客模式；完全离线、无第三方 SDK

## [1.0.0] · 初版（GitHub 上未单独打 tag / 无独立 Release，日期未记录）

### 新增

- 首个可安装版本：选词、拼写、间隔复习（SRS）、统计、词表
- 32 页手写笔记转录为 965 词条词库（681 单词 + 284 精选短语）

---

版本对比：

> v1.9.3 已于 2026-12-08 发布：[tag v1.9.3](https://github.com/1219020260/zhanci/releases/tag/v1.9.3)；v1.9.4 已于 2026-12-08 发布；v1.9.2、v1.9.1、v1.9.0 为历史版本；v1.8.0 未单独发版、无 tag。

- [Unreleased]: https://github.com/1219020260/zhanci/compare/v1.9.3...HEAD
- [1.9.4]: https://github.com/1219020260/zhanci/compare/v1.9.3...v1.9.4
- [1.9.3]: https://github.com/1219020260/zhanci/compare/v1.9.2...v1.9.3
- [1.9.2]: https://github.com/1219020260/zhanci/compare/v1.9.1...v1.9.2
- [1.9.1]: https://github.com/1219020260/zhanci/compare/v1.9.0...v1.9.1
- [1.9.0]: https://github.com/1219020260/zhanci/compare/v1.7.0...v1.9.0
- [1.7.0]: https://github.com/1219020260/zhanci/compare/v1.6.0...v1.7.0
- [1.6.0]: https://github.com/1219020260/zhanci/compare/v1.5.0...v1.6.0
- [1.5.0]: https://github.com/1219020260/zhanci/compare/v1.4.1...v1.5.0
- [1.4.1]: https://github.com/1219020260/zhanci/compare/v1.4.0...v1.4.1
- [1.4.0]: https://github.com/1219020260/zhanci/compare/v1.2.0...v1.4.0
- [1.2.0]: https://github.com/1219020260/zhanci/compare/v1.1.0...v1.2.0
- [1.1.0]: https://github.com/1219020260/zhanci/releases/tag/v1.1.0
- [1.0.0]: https://github.com/1219020260/zhanci