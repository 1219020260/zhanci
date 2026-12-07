# 词芽 WordSprout · 每天长出一个新词

一个**核心离线 + 可选联网**的 Android 背单词应用：选词、拼写、考研句子翻译、考研英语二逐句翻译、间隔复习，配桌面小组件、每日提醒、端侧记忆模型与应用内更新。界面采用 OPPO/ColorOS 风格的绿色、圆角、大卡片、悬浮导航与轻动效。

## 先选版本：OPPO 版 还是 小米澎湃OS 版？

同一个词芽，两个安装包，**包名、签名、学习数据格式相同**：可以互相覆盖安装、学习数据保留；区别是系统适配、默认语言与 Beta 成熟度。

| 你的设备 / 系统 | 推荐版本 | 版本标识 | 下载 |
| --- | --- | --- | --- |
| **OPPO / 一加 / realme**（ColorOS / realme UI / OxygenOS），普通屏或大屏 | ✅ **OPPO/ColorOS 版（默认，稳定）** | `1.9.4`（versionCode 15） | [下载 APK（OPPO 版）](https://github.com/1219020260/zhanci/releases/download/v1.9.4/ciya-1.9.4.apk) |
| **小米 / Redmi / POCO**（澎湃OS / HyperOS / MIUI，含平板 / 折叠 / 直板） | ✅ **小米澎湃OS 版（Beta）** | `1.9.4-hyperos`（versionCode 15） | [下载 APK（HyperOS 版）](https://github.com/1219020260/zhanci/releases/download/v1.9.4-hyperos/ciya-1.9.4-hyperos.apk) |
| 小米 / Redmi / POCO **直板手机（普通屏）** | 求稳选 OPPO 版；想用 HyperOS 适配、画中画 / 播控 / 多尺寸小部件 / 键鼠时选小米澎湃OS 版（Beta） | 二选一 | 见上两行 |
| 其他品牌 Android 6.0+ 手机 | OPPO 版 | `1.9.4` | 见上 |
| 不确定 | OPPO 版 | `1.9.4` | 见上 |

- 两版**同包名 `com.zhanci.app`、同签名、同 versionCode 15**：直接覆盖安装即可换版本，学习数据保留；换版前建议在「我的 → 数据备份」导出一次，**不要卸载**。
- 同一 App 版本两版使用同一 versionCode；目标包 versionCode 更低时系统会拒绝降级，需先导出 → 卸载 → 安装 → 导入。
- **小米澎湃OS 版是 Beta**：包含 HyperOS 大屏/折叠/键鼠/画中画/播控/多尺寸小部件适配，相关场景仍待真机验证；与 OPPO 版内容同源，默认语言随系统（非中文显示英文，中文显示中文）。
- 两版不能同时安装（同包名）。详细规则见 [docs/EDITIONS.md](docs/EDITIONS.md)。

- 安装包：OPPO 版 [dist/ciya-1.9.4.apk](dist/ciya-1.9.4.apk)（926,554 字节）；HyperOS Beta [ciya-1.9.4-hyperos.apk](https://github.com/1219020260/zhanci/releases/download/v1.9.4-hyperos/ciya-1.9.4-hyperos.apk)（1,000,897 字节）
- 包名：`com.zhanci.app` ｜ 版本：`1.9.4`（versionCode 15）｜ 签名：v1 + v2 + v3
- 公开仓库：https://github.com/1219020260/zhanci ｜ **最新稳定版：v1.9.4** — [Releases](https://github.com/1219020260/zhanci/releases) · [tag v1.9.4](https://github.com/1219020260/zhanci/releases/tag/v1.9.4)；小米澎湃OS 版 Beta：[v1.9.4-hyperos](https://github.com/1219020260/zhanci/releases/tag/v1.9.4-hyperos)
- 隐私政策：https://1219020260.github.io/zhanci/privacy-policy.html
- 两本词书：`考研阅读手记` **965 条** + `练习册配套单词` **2920 条**，可在「词书 → 切换词书」切换
- 考研翻译：60 道句子翻译四选一；考研英语二逐句翻译：2010–2026（17 年）**68 篇 / 1,281 句**
- SHA-256（v1.9.4 APK）：`C8A9C0B2DB5CE97B6768F63572F722E245DDE61E4B8D024094041A033BA81119`

> **发布状态**：v1.9.4 已于 2026-12-08 发布（[tag v1.9.4](https://github.com/1219020260/zhanci/releases/tag/v1.9.4)，Latest）；小米澎湃OS 版 Beta [v1.9.4-hyperos](https://github.com/1219020260/zhanci/releases/tag/v1.9.4-hyperos)。v1.9.3、v1.9.2、v1.9.1、v1.9.0 为历史版本。

> 包名与 GitHub 仓库名沿用 `zhanci`，是为了让老用户能**覆盖安装并保留学习数据**、历史下载链接不失效；App 内品牌、图标与主题已全面改为「词芽」。


## 主题：把单词种成森林

- 旧版「斩词」主题已完全移除：新品牌为 **词芽 WordSprout**，slogan「每天长出一个新词」。
- 首页问候改为「词芽园丁」；学习按钮「开始培育」；统计「每一次，都算数」；引导页「把每一个词种成一片森林」。
- 新 App 图标：绿色圆角底 + 白色芽苗；桌面小组件预览、通知小图标同步更新。
- 学习、复习、打卡、连续天数、每日鼓励轮播等成长机制保留。
- v1.8.0（内部构建，内容并入 v1.9.0）起首页加入可视化「词汇森林」：学习进度直接长成树木与果实。「每日目标」可自定义，用于进度环、今日计划与打卡判定。

## 功能

- **词汇森林（v1.9.2 视觉重绘）**：首页「我的词汇森林」按学习进度生长——每 10 个学过的词长成一棵树（森林视图最多同时呈现 12 棵，累计数继续增长），已掌握的词结金色果实；芽苗/树冠轻摆，点击卡片进入统计。画面重绘为分层山丘、晨雾、太阳/月光、远中近三层森林、主树、小径、花与萤火，深色模式为夜空；幼苗状态会放大展示，并已做深色模式与多树状态截图验证。纯 Canvas 绘制、无图片资源，静态风景烘焙位图，仅主树冠/草叶/光点动态，支持系统「减少动态效果」。
- **每日目标自定义（新）**：预设 10/20/30/50 词/天，也可输入**任意大于 0 的整数、不设上限**；目标同步用于首页进度环、今日计划与打卡判定，可随时在「我的 → 每日目标」修改。
- **每次更新安全与隐私确认（新）**：版本更新后首次启动（新安装首次进入首页也会触发一次）必须先阅读「安全与隐私更新」与「本次更新」，可查看完整隐私政策；点「同意并继续」才进入 App，「退出」则关闭应用，未同意下次启动继续提示；弹窗不可取消、点击外部不关闭。访客模式下同意记录也会单独持久化（`notice_version`），避免每次启动重复弹窗；学习记录仍不落盘。
- **应用内更新（新，v1.9.1）**：检查更新发现新版本后，可直接下载 APK 并调起系统安装器；下载前校验 GitHub Release asset 的 SHA-256、限制固定 GitHub 域名 / 100MB / 重定向白名单；安装前校验包名、versionCode 必须更高、与当前安装包相同签名证书，任一失败即阻止；首次需在系统中允许「词芽」安装未知应用；下载进度为不透明弹窗，可取消。
- **不透明弹窗（v1.9.1）**：所有弹窗 / 底部 Sheet / 时间选择 / 更新确认 / 下载进度统一改为不透明背景（`dialog_surface`），不再透出下方页面内容，阅读更清晰。
- **正式书面隐私政策（新，v1.9.2）**：应用内隐私页与 [在线隐私政策](https://1219020260.github.io/zhanci/privacy-policy.html) 改为正式书面版本，按引言 / 适用范围 / 处理原则 / 本地保存 / 联网与第三方 / 权限 / 数据安全 / 保存与删除 / 未成年人 / 政策更新 / 联系方式 / 生效日期分节说明，内容与 App 内 `privacy_body` 一致。
- **考研英语二逐句翻译（v1.9.2 改版）**：由「整篇阅读 + 理解题」改为 **68 篇阅读按句切分、共 1,281 句**，每句给出四个中文翻译选项；选择后即时判对错并标出正确项，显示本句进度（第 n/N 句）与本篇得分，可「下一句 / 查看本篇结果 / 下一篇」；句中点击英文单词仍可查释义与发音；v1.9.3 修复 2019 区间切分/截断，避免句子被截断或两句合并，最终为 1,281 句。
- **森林视觉重绘（v1.9.2）**：见上方「词汇森林」说明（分层山丘、晨雾、太阳/月光、远中近景森林、主树、小径、花、萤火与深色夜空）。
- **更新弹窗精简（v1.9.2）**：检查更新弹窗的 Release 说明会去除 Markdown 标记、合并多余空行并限制为 180 字符，避免超长弹窗影响阅读。
- **Android 6 下载兼容（v1.9.2 修复）**：更新包下载改用 `getContentLength()`（API 23 可用）读取大小，兼容 Android 6.0；SHA-256 / 100MB / 重定向白名单校验保持不变。
- **年份弹层滚动修复（新，v1.9.4）**：考研英语二年份选择弹层可滚动到 2022–2026（含最早/最新年份），避免早期年份无法选到。
- **隐私细化（新，v1.9.4）**：隐私政策明确联网触发条件（含在线真人发音/自动发音时的自动请求）、系统 TTS 本地朗读、联网服务方接收 IP/请求时间/必要 User-Agent、访客模式不保存学习数据且不联网。
- **可选联网能力**：在线真人发音（有道 `dict.youdao.com` 音频，失败自动回退系统 TTS）+ 真题在线释义（同意隐私政策后，点击本地词书未收录的单词会请求有道 `dict.youdao.com/suggest`，仅发送当前单词；**访客模式不联网查词**）+ GitHub Release 检查更新（`api.github.com`，手动触发，可下载安装；**访客模式下检查更新同样不联网**）；真人发音默认关闭，核心词库、复习与记录仍在本机。

- **选词 / 学习**：无配图学习卡，突出单词、音标、释义、例句与笔记；四选一认词，答错本组再考一次。
- **拼写**：手机系统英文键盘（自动弹出英文 QWERTY），每个字母一个圆角框；提示、自动判分、错误回显、重考。**提示防作弊（v1.9.0 修复）**：拼写题使用过提示后，即使把字母填满也不计为通过（避免「连续点提示字母直接拼完」）。
- **考研翻译**：英文长难句 → 四个中文翻译选项；覆盖 affect/effect、adapt/adopt、principal/principle、imply/infer 等易混词，以及 account for / attribute to、be subject to / be subjected to 等同义替换；每题给解析。
- **考研英语二逐句翻译（v1.9.2 改版）**：2010–2026（17 年）**68 篇阅读按句切分、共 1,281 句**；每句四选一中文翻译，选择后即时显示对错并标出正确选项，显示本句进度与本篇得分；可继续下一句、查看本篇结果或进入下一篇；句中点击单词可查释义/发音（本地词书优先，未收录时联网查有道在线释义）；v1.9.3 修复 2019 区间切分/截断，避免句子被截断或两句合并，最终为 1,281 句。练习文本整理自公开考研英语二真题，译文为练习参考。
- **语音**：系统 TTS 朗读单词/句子；开启「在线真人发音」后单字优先真人音频；学习卡、选词、拼写、翻译、反馈均支持，可自动发音。
- **间隔复习 + 端侧记忆模型**：1/2/4/7/15/30 天 SRS + 本地简化贝叶斯知识追踪，动态调整薄弱词。
- **每日鼓励轮播**：14 句中英双语鼓励语，8 秒自动切换，可点按换一句。
- **桌面小组件**：4×2 「词芽 · 今日计划」，显示进度、打卡、待复习数，一键开始。
- **每日提醒**：OPPO 通知规范：单色芽苗小图标、固定短标题、单行动态正文、清晰「学习提醒」通道、CATEGORY_REMINDER。
- **数据备份**：导出/导入 JSON（系统文件选择器，SAF），换机/重装/换签名前使用。
- **隐私**：不收集/不上传学习记录、昵称或设备信息；可选联网仅访问有道（真人发音 / 在线释义）与 GitHub Releases；无广告、无第三方广告 SDK；核心数据只在本机。完整条款见正式书面[隐私政策](https://1219020260.github.io/zhanci/privacy-policy.html)。

## 界面预览

> 均为 v1.9.4 真机截图；README 只展示小尺寸缩略图，点击可看原图。

| 词汇森林 | 考研英语二逐句翻译 | 安全与隐私更新 |
|:---:|:---:|:---:|
| <a href="dist/screenshots/15-forest.png"><img src="dist/screenshots/15-forest.png" width="260" alt="词汇森林"></a> | <a href="dist/screenshots/14-exam-sentence.png"><img src="dist/screenshots/14-exam-sentence.png" width="260" alt="逐句翻译"></a> | <a href="dist/screenshots/16-update-notice.png"><img src="dist/screenshots/16-update-notice.png" width="260" alt="安全与隐私更新"></a> |


## 小米澎湃OS 版（Beta）

词芽为小米 / Redmi / POCO 的 HyperOS（澎湃OS）设备提供独立构建。**它不是「大屏专版」，而是 HyperOS 版**，在普通直板、折叠屏、平板、键鼠和 PiP 场景下做兼容；大屏只是其中一类使用场景。

- 下载：[ciya-1.9.4-hyperos.apk](https://github.com/1219020260/zhanci/releases/download/v1.9.4-hyperos/ciya-1.9.4-hyperos.apk) ｜ [Release（Pre-release/Beta）](https://github.com/1219020260/zhanci/releases/tag/v1.9.4-hyperos) ｜ [hyperos 分支](https://github.com/1219020260/zhanci/tree/hyperos)
- 版本：versionCode 15 / versionName `1.9.4-hyperos`；与 OPPO 版同包名、同签名、同 versionCode，可覆盖安装切换，学习数据保留。

### 适配内容

| 场景 | 适配 |
| --- | --- |
| 响应式窗口 | 600dp / 840dp 断点；窗口变化时切换单列 / 侧栏 / 双列首页（`WindowSize`、`panel_home_wide.xml`） |
| 折叠屏 | 折叠姿态与折痕/悬停区域处理，内容避开折痕（`FoldPosture`） |
| 键鼠 | 键盘方向键/回车/快捷键、鼠标悬停态；桌面级操作（`Input`、`shortcuts.xml`） |
| 画中画 | 单词浮窗 PiP（`WordPipActivity`，`supportsPictureInPicture`） |
| 媒体播控 | 发音与 MediaSession/耳机键播控同步（`PronounceSession`、`MediaActionReceiver`） |
| 小部件 | 2×2 / 4×2 / 4×4 多尺寸桌面小组件，monochrome 图标与快捷方式 |
| 多窗口/无障碍 | resizeable、无竖屏锁定、TalkBack 标签、字体缩放与 WCAG 对比度校色 |
| 语言 | 默认英文 + `values-zh` 中文；系统非中文时显示英文，中文系统显示中文 |
| 内容 | 与 OPPO 版同源的逐句翻译（68 篇 / 1,281 句）、词汇森林、SRS、正式隐私政策、应用内更新 |

### 与 OPPO 版的差异

- **定位**：OPPO/ColorOS 版是默认稳定版；HyperOS 版是面向小米设备的 Beta，含 HyperOS 大屏/折叠/键鼠/PiP/播控/小部件适配。
- **更新隔离**：HyperOS 版 App 内检查更新只接受 `-hyperos` Release，不会串到 OPPO 版；OPPO 版只认正式 Latest。
- **成熟度**：HyperOS 版为 Beta；折叠/平板/键鼠/PiP/播控/小部件等场景仍需真机验证，遇到问题可覆盖回 OPPO 稳定版。
- 两版不能同时安装；换版前建议在「我的 → 数据备份」导出一次，**不要卸载**。

## 安装

1. 把 `dist/ciya-1.9.4.apk` 传到 OPPO 手机。
2. 文件管理器点击 APK，允许「安装未知来源应用」。
3. 首次打开阅读并同意隐私政策；学习提醒需要通知权限。之后每次版本更新会先弹出「安全与隐私更新」确认，同意后继续；可选「在线真人发音 / 真题在线释义 / 检查更新」需要网络；真人发音默认关闭，访客模式下在线发音、真题查词与检查更新均不联网，核心学习仍可离线完成。
   - 应用内更新下载完成后，系统会要求允许「词芽」安装未知应用；授权后经系统安装器确认安装，不需要卸载。
4. 桌面小组件：「我的 → 添加桌面小组件」，或长按桌面找「词芽 · 今日计划」。
5. **更新**：直接覆盖安装（同包名、同签名），**不要卸载**；学习数据会保留。
6. v1.9.4 已发布，可从上表或 [GitHub Release v1.9.4](https://github.com/1219020260/zhanci/releases/tag/v1.9.4) 下载；旧版 App 内「我的 → 检查更新」可直接下载安装。小米澎湃OS 版 Beta 见 [v1.9.4-hyperos](https://github.com/1219020260/zhanci/releases/tag/v1.9.4-hyperos)。

## 更新与学习数据安全

- 保持 `com.zhanci.app` + 同一签名 + 递增 versionCode，Android 会保留 SharedPreferences 中的学习进度、打卡、设置和词书状态。
- 已实测（历史版本）：v1.0→v1.1、v1.1→v1.2、v1.3→v1.4.0、v1.4.0→v1.4.1、v1.4.1→v1.5.0、v1.5.0→v1.6.0、**v1.6.0→v1.7.0** 覆盖安装，学习进度/打卡/提醒/小组件/词书状态保留。
- **v1.9.0 已实测（QA 通过）**：v1.7.0 → v1.9.0 覆盖安装保留学习进度/打卡/提醒/小组件/词书与设置；新增 `assets/exam2.json`（只读资源）与 SharedPreferences `notice_version`（记录已同意的更新说明版本，旧版本忽略），其余学习数据 key 不变。
- **v1.9.1 已发布（2026-12-08，历史版本）**：新增应用内下载安装与 `REQUEST_INSTALL_PACKAGES`，保留 v1.9.0 数据；覆盖安装保留学习数据。
- **v1.9.2 已发布（2026-12-08，历史版本）**：正式书面隐私政策、逐句翻译/森林重绘、更新弹窗精简、Android 6 下载兼容；未改学习数据结构与词库，v1.9.1 → v1.9.2 覆盖安装保留数据。
- **v1.9.3（历史版本）**：修复 2019 区间切分/截断，逐句翻译最终 68 篇 / 1,281 句。
- **v1.9.4（当前稳定版）**：年份弹层可滚动到 2022–2026；隐私政策细化联网触发/系统 TTS/IP/访客说明；未改学习数据结构、权限与词库，v1.9.3 → v1.9.4 覆盖安装保留数据。
- **v1.9.4-hyperos（Beta）**：小米澎湃OS 大屏/折叠/键鼠/PiP/播控/小部件适配，同包名/签名/vc15。
- 换品牌没有换包名或签名；昵称若仍是旧默认「单词猎人」，升级时会温和迁移为「词芽园丁」；自定义昵称不会被覆盖。
- 重要更新或换机前，可在「我的 → 数据备份」导出 JSON。
- 源码策略见 [docs/UPDATE.md](docs/UPDATE.md)。

## 权限

- `POST_NOTIFICATIONS`（Android 13+，可选）：本地学习提醒。
- `RECEIVE_BOOT_COMPLETED`：重启后恢复提醒。
- `VIBRATE`：答题震动，可关闭。
- `INTERNET` / `ACCESS_NETWORK_STATE`：仅用于可选的在线真人发音、真题在线释义与检查更新，均为普通权限；真人发音默认关闭。
- `REQUEST_INSTALL_PACKAGES`（v1.9.1 新增，普通权限）：仅用于应用内下载更新后调起系统安装器；还需用户在系统设置中允许「安装未知应用」，由系统安装器最终确认安装。
- **没有** 存储 / 位置 / 通讯录 / 麦克风 / 日历权限。

## 安全加固（v1.9.0–v1.9.2）

- **禁明文网络**：`network_security_config` + `android:usesCleartextTraffic="false"`，仅允许 HTTPS。
- **备份导入限额**：导入学习数据最高 2 MB，且只接受本应用导出的格式（`app=zhanci`）。
- **更新链接白名单**：检查更新只允许打开 `https://github.com/1219020260/zhanci/releases/` 下的页面。
- **更新包下载/安装校验（v1.9.1）**：只从 GitHub Release 的 `.apk` asset 与 `github.com` 固定域名下载（重定向仅允许 `*.githubusercontent.com`，总大小上限 100MB），下载后校验 GitHub API 提供的 SHA-256；安装前再校验包名 `com.zhanci.app`、versionCode 更高、与已安装应用相同签名证书，失败即阻止；通过只读 FileProvider 交给系统安装器，不静默安装。
- **Android 6 兼容（v1.9.2）**：下载大小读取改用 API 23 可用的 `getContentLength()`，在 Android 6.0 上不再因 `getContentLengthLong()` 不可用而异常；校验逻辑不变。
- **点击劫持防护**：所有 Activity 与自绘对话框（OppoDialog / OppoSheet / OppoTimePicker）窗口均设置 `setFilterTouchesWhenObscured(true)`，被其他窗口遮挡时过滤触摸。
- **真题查词合规**：仅同意隐私政策后（非访客）才联网查词；访客只显示本地词书结果。请求使用固定 HTTPS 主机、不跟随重定向，响应体上限 512 KB。
- **公平运行内存适配**：接收 OPPO/ITGSA 的 `TRIM` / `KILL` 广播，`KILL` 前同步落盘学习数据；按安全审计修复，不再对外部传入的不可信 `Binder` 执行回调，满足 3 秒内落盘约束。
- **访客联网收敛**：访客模式（未同意隐私政策）下在线真人发音、真题查词与检查更新均不联网（提示先同意隐私政策），系统 TTS 仍可用。
- **日志收敛**：发版构建不输出 `Log.d` / `Log.v` 调试日志，仅保留少量错误日志。
- **无 WebView**：APK 不包含 `WebView` 组件，不涉及 WebView 相关兼容问题。

## OPPO / ColorOS 适配

- targetSdk 35 / minSdk 23；纯 Java，无 `.so`/lib，天然 64 位与 16 KB page。
- Edge-to-edge、DisplayCutout、深色模式、字体缩放、悬浮底部导航、自绘 OPPO 弹窗/底部 Sheet/时间选择器；v1.9.1 起以上弹窗/Sheet/更新确认/下载进度统一使用不透明背景（`dialog_surface`）。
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

## 词库与内容

- 手写笔记词库：965 条（681 单词 + 284 短语），`content/final/deck.json`。
- 练习册词库：37 页 / 73 Lesson / 2920 条，`content/workbook/deck.json`。
- 考研翻译题库：60 道句子翻译四选一，`content/translation/items.json`；覆盖 60 个易混/同义考点，含解析与 tags。
- 考研英语二逐句翻译：2010–2026（17 年）/ 68 篇 / 1,281 句，`content/exam/exam_sentences.json`；练习文本整理自公开考研英语二真题，译文为练习参考。
- 原始手写照片与练习册 PDF 不进入公开仓库；只保留转录后的 JSON。
- 构建时分别复制为 `assets/deck.json`、`assets/workbook.json`、`assets/translation.json`、`assets/exam2.json`、`assets/exam_sentences.json`。

## 构建

Windows + JDK 17 + Android SDK 35 + Python 3；无 Gradle，`build.ps1` 完成 aapt2 → javac → d8 → zipalign → apksigner。签名密钥不在仓库，缺失时默认拒绝自动生成。构建时会把 `content/final/deck.json`、`content/workbook/deck.json`、`content/translation/items.json`、`content/exam/kaoyan2.json`、`content/exam/exam_sentences.json` 分别复制为 `assets/` 下对应 JSON。

```powershell
$env:JAVA_HOME = (Get-ChildItem .\.toolchain -Directory -Filter 'jdk-17*').FullName
$env:ANDROID_HOME = "$PWD\.toolchain\sdk"
$env:ANDROID_SDK_ROOT = $env:ANDROID_HOME
$env:ZHANCI_KS_PASS = '你的密钥密码'
$env:PYTHON = 'C:\Python311\python.exe'
$sb = [scriptblock]::Create((Get-Content -Raw .\build.ps1))
& $sb
```

输出：`dist/ciya-1.9.4.apk`。

## 已验证 / 待验证

v1.9.4（**已发布，Latest**）：年份选择弹层可滚动到 2022–2026、隐私政策细化（联网触发/系统 TTS/IP/访客）、逐句翻译（68 篇 / 1,281 句）、森林视觉重绘、应用内更新与覆盖安装数据保留；小米澎湃OS 版 Beta 同版本发布。

v1.9.3 **已于 2026-12-08 发布（历史版本）**：修复 2019 区间切分/截断，逐句翻译最终 68 篇 / 1,281 句；森林重绘、正式书面隐私政策、更新弹窗精简、Android 6 下载兼容。

v1.9.2 **已于 2026-12-08 发布（历史版本）**：逐句翻译首版（1,284 句）、森林重绘、正式书面隐私政策、更新弹窗精简、Android 6 下载兼容、应用内更新全流程与覆盖安装数据保留。

v1.9.1 **已发布（2026-12-08，历史版本）**：应用内更新、全部弹窗不透明背景、6 项权限（含 `REQUEST_INSTALL_PACKAGES`）与更新校验流程。

v1.9.0 **QA 已通过（2026-12-07，历史版本）**：更新安全与隐私确认弹窗、覆盖安装数据保留、词汇森林、每日目标自定义、拼写提示防作弊、考研英语二真题 68 篇 / 340 题点词查义与提交判分、联网功能（真人发音 / 在线释义 / 检查更新与访客拦截）、全流程无 FATAL 崩溃。

历史版本 Android 15 模拟器已验证：覆盖升级数据保留、新品牌/流体图标、在线真人发音请求与回退、GitHub 检查更新弹窗、ColorOS 17 流体背景/玻璃卡片/渐变主卡、首页/词书/统计/我的、无配图学习卡、系统英文键盘 + 字母框、拼写语音、两本词书切换、考研翻译答题/解析/下一题、OPPO 弹窗/时间选择、通知图标与文案、首页鼓励轮播、小组件流体刷新、签名/权限。

待 OPPO 真机验证：ColorOS 通知样式/到达率、TTS 英文音色、第三方输入法强制英文、小组件尺寸、商店资源位截图。

## 目录

```text
app/                    Android 工程（Java + XML，无 AndroidX/Gradle）
  src/main/assets/      deck.json / workbook.json / translation.json / exam2.json / exam_sentences.json
content/                手写词库、练习册词库、考研翻译题库、考研英语二逐句翻译
docs/                   OPPO 适配、更新策略、隐私政策、GitHub 维护
dist/                   APK、源码归档、截图、图标
.github/                CI、Issue/PR 模板
```

## 版本

- v1.9.4（当前稳定版，已发布）：年份弹层可滚动到 2022–2026；隐私政策细化联网触发/系统 TTS/IP/访客；继承 v1.9.3 逐句翻译/森林重绘/正式书面隐私政策/更新弹窗精简/Android 6 兼容与应用内更新
- v1.9.4-hyperos（Beta，已发布）：小米澎湃OS 大屏/折叠/键鼠/PiP/播控/多尺寸小部件；与 OPPO 版同包名/签名/vc15
- v1.9.3（2026-12-08 已发布，历史版本）：修复 2019 区间切分/截断，逐句翻译最终 68 篇 / 1,281 句；继承 v1.9.2 森林重绘/正式书面隐私政策/更新弹窗精简/Android 6 兼容与应用内更新
- v1.9.2（2026-12-08 已发布，历史版本）：逐句翻译首版（1,284 句）；词汇森林视觉重绘；正式书面隐私政策；更新弹窗精简；Android 6 下载兼容（`getContentLength`）；继承 v1.9.1 应用内更新/不透明弹窗与 v1.9.0 全部功能
- v1.9.1（2026-12-08 已发布，历史版本）：应用内下载 APK 并调起系统安装器（SHA-256 / 包名 / versionCode / 签名校验，未知来源授权，可取消）；所有弹窗改为不透明背景；继承 v1.9.0 全部功能
- v1.9.0（2026-12-07 已发布，历史版本）：每次更新强制安全与隐私确认弹窗；考研英语二真题（2010–2026 · 68 篇 / 340 题、文章点词查义；v1.9.2 起改为逐句翻译）；拼写提示防作弊；安全加固（禁明文 / 备份导入 2MB 上限 / 更新链接白名单 / 点击劫持过滤 / 访客联网收敛 / ITGSA 内存落盘）；合并 v1.8.0 的词汇森林、每日目标自定义（>0 无上限）与 ColorOS 17 流体设计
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