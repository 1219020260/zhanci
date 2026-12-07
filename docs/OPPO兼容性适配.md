# OPPO / ColorOS 兼容性与上架适配调研（核心离线 + 可选联网的背单词 App「词芽」）

- 调研时间：2026-12-07；调研对象：OPPO 开放平台文档中心 https://open.oppomobile.com/documentation/page/center
- App 现状（v1.9.4，本地构建，待 QA/发布，尚未发布；v1.9.3 已于 2026-12-08 发布为历史版本，v1.9.2 及更早为历史版本）：原生 Java，包名 com.zhanci.app，应用名「词芽 WordSprout」，minSdk 23 / targetSdk 35，纯 Java、无第三方 SDK、无 WebView；**核心学习离线 + 可选联网**（有道真人发音 / 真题在线释义 / GitHub 检查更新；真人发音默认关闭）；权限为 6 项常规权限（POST_NOTIFICATIONS / RECEIVE_BOOT_COMPLETED / VIBRATE / INTERNET / ACCESS_NETWORK_STATE / REQUEST_INSTALL_PACKAGES；其中通知为运行时权限、可选，见 2.15）；含首页词汇森林 / 选词 / 拼写（系统英文键盘）/ 考研翻译 / 考研英语二真题 / 复习（SRS）/ 统计；v1.9.0 增加每次更新强制安全与隐私确认、拼写提示防作弊、网络明文禁用、备份导入 2MB 上限、更新链接白名单、点击劫持过滤、访客联网收敛与 ITGSA 公平运行内存落盘适配；v1.9.1 增加应用内下载 APK 并调起系统安装器（SHA-256 / 包名 / versionCode / 签名校验、未知来源授权、可取消）与全部弹窗不透明背景；v1.9.2 将考研英语二改为逐句翻译四选一（首版 68 篇 / 1,284 句）、词汇森林视觉重绘，隐私政策改为正式书面版（与 App 内 `privacy_body` 一致）、精简检查更新说明，并修复 Android 6 下载大小读取兼容；v1.9.3 修复 2019 区间切分/截断，逐句翻译最终为 68 篇 / 1,281 句；v1.9.4 修复年份弹层滚动（可到 2022–2026），并细化隐私政策（联网触发/系统 TTS/IP/访客模式）。
- 取数方式（该站是 Vue SPA，直接抓 HTML 只有空壳）：① 无头 Chrome 渲染真实页面取正文；② 站内 JSON 接口取目录 / 检索结果：/wiki/new-doc/index.json、/wiki/new-doc/room-list.json?doc_id=...、/newsearch/wiki/index.json?keyword=...；③ 必要时用 web 搜索交叉验证 Android 侧行为（Google/OPPO 双源）。
- 可信度标注：★=关键项；【原文】=逐字读到文档正文；【推断】=基于文档/平台机制的合理推断，OPPO 文档未逐字说明。

## 0. 结论摘要（先看这 5 条）

1. ★targetSdk 35 在 Android 15 / ColorOS 15 起强制 edge-to-edge；OPPO 明确要求 targetSdk 35+ 的非浮窗在挖孔屏必须使用 LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS，否则可能黑边甚至 IllegalArgumentException 崩溃。我们已在 Ui.edgeToEdge 中 API 30+ 动态设置 ALWAYS（主题 shortEdges 仅作旧系统兜底），Android 15 模拟器已验证 edge-to-edge，待 OPPO 真机复核。
2. 包体要求：审核规范「不支持仅 32 位包」；targetSdk≥30 必须 v2 签名。本 App 纯 Java、无 .so（APK 已确认无 lib/），v1+v2+v3 签名已验证，因此 64 位与 16KB page size 天然满足；今后不得引入未做 16KB 对齐的三方 native 库。
3. ★折叠屏/平板/分屏：OPPO 要求 resizeable + 响应式（breakpoint）布局、应用连续性；当前七个 Activity（Main / Onboarding / Learn / Translation / Exam / WordList / Privacy）仍锁定 screenOrientation=portrait（targetSdk 35，作为已知限制记录），大屏展开/分屏/平行视窗下的显示与操作待 OPPO 真机复核；targetSdk 升到 36 后系统将直接忽略方向锁。
4. ★隐私合规：首启必须主动提示阅读隐私政策，不得默认勾选、必须有拒绝选项；平台填写的隐私政策链接必须是公开静态 HTML（不能放博客/云文档/GitHub，不能是 PDF/Word/图片）。App 内已有未默认勾选的同意弹窗 + 内置隐私页 + docs/privacy-policy.html 静态 HTML（**已托管 GitHub Pages**：https://1219020260.github.io/zhanci/privacy-policy.html ），并新增「暂不同意，仅浏览（不保存记录）」访客模式。
5. ★上架路径（核心离线 App）：可尝试「单机资源验证」——通过后免 APP 核准（备案），否则商店详情会显示「未核准」；个人开发者仍需电子版权证书 + 免责承诺函 + 单机承诺函；图标 512×512 PNG、3~5 张 1080×2400 截图、审核 1~3 个工作日。**注意**：v1.7.0 起有可选联网（真人发音默认关闭；v1.9.0 起真题查词在点击未收录单词时自动联网），是否仍按「单机资源」认定需向平台确认。

> 其他已核对、不适用：13771/13772（View 无缝动画能力介绍 / 接入指引，见 1.1、1.6）、12168（接口鉴权接入，见 1.2）、13271（设计规范，见 1.3）、13258（意图框架接入说明，见 1.4）、10797（微信分享SDK策略更新，见 1.5）、13210/13211/13212（系统资源服务三篇，见 1.7）、12811（安第斯大模型，见 1.8）、10749/10767/10744/10746（Hyper Boost 系列，见 1.9、1.10）——均为可选能力或与离线 App 无关，不构成上架阻塞项。

## 1. 用户指定的三篇文档分别是什么

> 结论先说：这三篇都**不是**应用兼容性 / 上架审核文档，与离线背单词 App 的核心适配关系不大（详见各条「与本 App 关系」）。

### 1.1 《View 无缝动画接入指引》—— id=13772【原文】
- 分类：移动服务 > 系统能力 > 动效能力（服务名：无缝过渡能力）；原文 h1 为「view无缝动画接入指引」。
- 核心内容：三方应用通过 SDK 实现卡片 View ⇄ 全屏 Activity 的无缝过渡动画。介绍了两种接入方式（金标联盟 SharedViewDemo；OPPO 侧 SDK com.oplus.animation:viewseamless:1.0.0@aar）、规格限制（ColorOS 16.1+、动效等级 B+ 及以上机型；浮窗/兼容模式/平行视窗/分屏不支持）、接口（OplusViewSeamless.setSeamlessView、AnimationCallback、VIEW_SEAMLESS_OPEN 等 Bundle 参数）、常见问题、异常处理与 Demo。
- 与背单词 App 的关系：纯体验增强项，与兼容性/审核无关；不接入不影响上架。若接入需 compileOnly 引入 aar、按 SDK_INT/ColorOS 版本降级，且会引入 OPPO 专属依赖。

### 1.2 《接口鉴权接入》—— id=12168【原文】
- 分类：移动服务 > 接口鉴权 > 接口鉴权接入；服务名：开放平台公共技术服务。
- 核心内容：调用 OPPO 开放平台 OpenAPI 的鉴权规范：用户操作时序图、正式环境域名 https://openapi.heytapmobi.com、获取 access_token、发起接口调用的两种 X-Api-Sign 签名方式（表单参数排序签名 / JSON Content-MD5 签名）、Header 签名计算方法、错误码枚举、Agent Skill 等。
- 与背单词 App 的关系：属于**服务端**调用 OPPO 开放能力（推送/统计/支付等）的鉴权协议；本 App 核心学习离线、无服务端，完全用不到（v1.7.0 起的可选联网仅两处固定 HTTPS，不调用 OPPO OpenAPI）。只有未来做云同步/推送时才需要。

### 1.3 《设计规范》—— id=13271【原文】
- 分类：移动服务 > 智慧服务 > 设计规范。
- 核心内容：这是一个**目录页**，正文只有 7 个二级标题：介绍、设计原则、桌面服务卡规范、状态栏服务卡规范、通知中心服务卡规范、锁屏服务卡规范、AOD 服务卡规范（面向 ColorOS 智慧服务卡 / 负一屏 / 桌面卡片的设计规范总入口）。
- 与背单词 App 的关系：普通 App 图标、界面设计不受此规范约束；只有计划做负一屏/桌面卡片/小布建议时才需要读它的子文档。

### 1.4 补充调研：id=13258 ——《接入说明》（意图框架 / 智慧服务）
- 链接：https://open.oppomobile.com/documentation/page/info?id=13258 ；分类：移动服务 > 智慧服务 > 服务接入指南（服务名「服务接入指南」，path_prefix=intention_frame）；正文 h1 为「接入说明」（room-list 中该 id 显示为「简介」目录页，属同一组意图框架接入文档组）。
- 核心内容：提供基于「意图共享」的接入方案——应用通过共享意图接入 OPPO 意图框架，即可在 OPPO 系统多入口获得服务推荐和触达，适用于：①流体云（事实活动全局触达、跨设备流动）；②小布建议（场景感知的服务分发）；③跨端多设备（一次开发、多入口适应）。同组文档还有接入准备、接入流程、环境搭建、账号关联（云侧）、接口认证（client_id/client_secret/accessToken）、意图共享（云侧/端侧）、意图数据结构、卡片模板（进度可视化/赛事/强调信息/大图形/对称/出行等）、代码示例与常见问题；需要云侧账号、接口认证并按模板提交服务数据。
- 与本 App 的关系：**不相关**（不属于兼容性/上架/隐私硬性要求）。它是 ColorOS 智慧服务（负一屏 / 小布建议 / 流体云）的服务接入开发指南，依赖意图框架、云侧账号与在线服务，与「词芽」核心离线、无账号的定位冲突（v1.7.0 起仅可选联网发音/更新检查，无账号体系）。若未来要做「复习提醒 / 打卡进度卡片」，再单独立项评估（需引入账号体系与云侧服务，会改变当前隐私与权限现状）。
- 结论：作为「已核对、不适用」记录；不加入第 3 节检查清单。

### 1.5 补充调研：id=10797 ——《微信分享SDK策略更新》
- 链接：https://open.oppomobile.com/documentation/page/info?id=10797 ；分类：移动服务 > 手机适配服务（path_prefix=phoneadaptation）；标题「微信分享SDK策略更新」。
- 核心内容：Android 11 的「软件包可见性」变更会使集成微信 OpenSDK 的应用无法通过 OpenSDK 拉起微信（分享消息、拉起小程序等），仅影响 targetSdkVersion=30+ 的应用。官方适配方案：①AndroidManifest.xml 增加 <queries><package android:name="com.tencent.mm" /></queries>；②升级 Android Studio 3.3+（建议 4.0+）、SDK Build-Tools 30+、AGP 3.6.0+；③Android 11+ 分享文件需改用 FileProvider。
- 与本 App 的关系：**不相关**。词芽未集成微信 OpenSDK、无分享、无三方 SDK；核心功能离线（v1.7.0 起两处可选 HTTPS 请求与本条无关）；现有 <queries> 仅声明 TTS_SERVICE，与微信无关。若未来增加「分享到微信」功能，需按该文档补 com.tencent.mm 的 queries 声明与 FileProvider 配置。
- 结论：作为「已核对、不适用」记录；不加入第 3 节检查清单。

### 1.6 补充调研：id=13771 ——《View无缝动画能力介绍》
- 链接：https://open.oppomobile.com/documentation/page/info?id=13771 ；分类：移动服务 > 系统能力 > 动效能力（服务名「无缝过渡能力」，path_prefix=viewseamless）；正文 h1 为「View无缝动画能力介绍」，与 1.1 的 13772《View 无缝动画接入指引》是同一服务的「能力介绍 + 接入指引」两篇文档（13772 已见 1.1，不重复）。
- 核心内容：ColorOS 全场景无缝过渡动画能力介绍——实现应用内页面跳转、返回、转屏切换的顺滑过渡，画面随操作轨迹精准联动、无卡顿断层；三方应用可通过 SDK 实现「卡片 View → 全屏 Activity」的无缝过渡，用于提升交互体验与产品口碑。正文以设计说明为主，「建议适配场景」小节在页面上以图示/表格呈现，本次文本抓取未取到完整列表（需打开原页查看）。
- 与本 App 的关系：**不相关（可选体验增强）**。词芽是普通多 Activity 应用（首页/选词/拼写/复习），不依赖该动画能力即可正常适配与上架；接入需引入 OPPO 专属 aar（com.oplus.animation:viewseamless:1.0.0）且仅 ColorOS 16.1+/动效等级 B+ 生效，与「无第三方 SDK」的现状冲突、收益有限，暂不接入。
- 结论：作为「已核对、不适用」记录；不加入第 3 节检查清单。

### 1.7 补充调研：id=13210 / 13211 / 13212 ——《系统资源服务》三篇
- 链接：[13210 系统资源服务介绍](https://open.oppomobile.com/documentation/page/info?id=13210)、[13211 系统资源服务能力接入指南](https://open.oppomobile.com/documentation/page/info?id=13211)、[13212 系统资源服务能力接口指导](https://open.oppomobile.com/documentation/page/info?id=13212)。分类：移动服务 > 系统能力 > 系统资源服务（服务名「系统资源服务」，path_prefix=sysresource）；同组还有 13213 版本更新说明、13214 FAQ、13215 联系我们。
- 核心内容：
  - **13210《系统资源服务介绍》**：向三方应用开放「查询系统 CPU / 内存 / 温度是否处于高负载状态」的能力（ColorOS 支持 OS14.0.1 与 OS15.0 以上）；工作原理为 APP 在开放平台申请能力 → 通过系统资源能力 SDK 向 OCS 鉴权 → 鉴权通过后调用 API；页末为 OPPO 开发者服务协议相关的隐私说明条款。
  - **13211《系统资源服务能力接入指南》**：需注册为 OPPO **企业开发者** → 创建应用 → 在「应用分发 > 开发服务 > 系统资源服务能力」申请长期授权码（填应用名、包名、SHA1、功能、申请理由，7 个工作日内审核）→ 配置 OPPO maven 仓库与凭证，依赖 com.oplus.ocs:base:1.0.16 与 com.oplus.ocs:sysres:1.0.0 → AndroidManifest 写入 com.oplus.ocs.sysresource.AUTH_CODE → 调 SysResUnit 鉴权。
  - **13212《系统资源服务能力接口指导》**：初始化 SysResUnitClient；调用 getSysResource(String res)，res 取 res_cpu_pressure / res_mem_pressure / res_thermal_pressure，返回 boolean 表示该系统资源是否高负载。
- 与本 App 的关系：**不相关**。① 它是给游戏/重负载应用做性能感知与画质/降级策略的可选能力，词芽是轻量单词工具，无此需求；② 接入要求企业开发者、OPPO 专属 SDK + maven 凭证 + 授权码审批 + OCS 在线鉴权，与「无第三方 SDK、核心离线」定位直接冲突；③ 其「隐私说明」是能力使用条款，不构成普通应用新增的隐私合规义务。若未来做「高温/低电量时自动降级动效」可再评估，收益很小。
- 结论：作为「已核对、不适用」记录；不加入第 3 节检查清单。

### 1.8 补充调研：id=12811 ——《安第斯大模型》
- 链接：https://open.oppomobile.com/documentation/page/info?id=12811 ；分类：移动服务 > 大模型 > 安第斯大模型（服务名「安第斯大模型」，path_prefix=andesgpt）；正文 h1 为「安第斯大模型」。
- 核心内容：OPPO 自研大模型 AndesGPT 的技术/能力介绍页——定位为个性专属大模型与智能体、驱动 OPPO AI 战略；规格分 AndesGPT-Tiny / Turbo / Titan（十亿至千亿以上参数，按场景调度）；核心能力聚焦知识、记忆、工具、创作，具备对话增强、个性专属、端云协同三大特征；介绍了 Swapped Attention 算法（KV 缓存、多层级缓存及落地规划）、应用价值（用户/开发者/生态）、落地应用（新小布智能助理）与典型场景（端云协同的超级用机助手、内容创作、旅游攻略隐私数据端侧处理）。该页为技术介绍，**未提供面向三方 App 的接入流程、API 参数或申请入口**。
- 与本 App 的关系：**不相关**。它不构成应用兼容性/上架/隐私合规要求；词芽核心离线、无三方 SDK，可选联网仅两处固定 HTTPS（有道发音 / GitHub 检查更新），不需要也不应接入云端大模型。若未来做「AI 例句/释义生成」等联网功能，应另查「端侧AI / AI能力开放服务」（11630）等接入文档，并重新评估网络权限、隐私政策与个人信息合规。
- 结论：作为「已核对、不适用」记录；不加入第 3 节检查清单。

### 1.9 补充调研：id=10767 / 10749 ——《HyperBoost 接入指南》/《HyperBoost 介绍》
- 链接：[10767 接入指南](https://open.oppomobile.com/documentation/page/info?id=10767)、[10749 介绍](https://open.oppomobile.com/documentation/page/info?id=10749)；分类：移动服务 > 系统能力 > Hyper Boost（服务名「Hyper Boost」，path_prefix=hyperboost）。
- 核心内容：HyperBoost 是 OPPO 自研的全场景系统级资源调度优化工具——介绍篇含三大能力（系统资源调度、4D 振感、智能帧率）、支持设备（Find X2+/Reno/A/K 系列等）、工作原理（SDK → ColorOS 应用增强服务 → Framework → 内核）与隐私说明；接入篇要求企业开发者，在「应用服务 > 移动服务 > Hyper Boost」申请长期授权码（包名+SHA1，7 个工作日），配置 OPPO maven 凭证，依赖 com.oplus.ocs:hyperboost:1.0.6 + base:1.0.13，Manifest 写 AUTH_CODE 并初始化 HyperBoostUnit 鉴权。**与本 App 关系：不相关（可选性能增强）**——它面向游戏/重负载应用提频、绑核，词芽是轻量单词工具，无此性能诉求；接入需企业开发者 + OPPO 专属 SDK/maven 凭证/授权码 + 在线鉴权，与「无第三方 SDK、核心离线」定位冲突（4D 振感虽可用于拼写反馈，但收益小）。**结论：已核对、不适用，不加入第 3 节检查清单。**

### 1.10 补充调研：id=10744 / 10746 ——《HyperBoost 接口指导》/《HyperBoost 常见问题（FAQ）》
- 链接：[10744 接口指导](https://open.oppomobile.com/documentation/page/info?id=10744)、[10746 FAQ](https://open.oppomobile.com/documentation/page/info?id=10746)；分类：移动服务 > 系统能力 > Hyper Boost。
- 核心内容：接口指导定义普通应用/游戏应用两套系统资源调度 API（appActionLoading 提频≤10 秒且间隔≥30 秒、appActionBurst/Ddr/Gpu、appActionEnd、appActionBind 绑大核、温控回调 registerNotifier；游戏侧 gameSceneStart/End 等）与 4D 振感接口；FAQ 说明授权码默认有效期 5 年、鉴权失败错误码 1001–1008、提频未生效原因（频率限制、后台自动取消、前台总时长 20% 上限、机型/包名/业务开关）及 SDK 底层由 OPPO 自研 APK 提供服务。**与本 App 关系：不相关**——轻量应用无提频/绑核/游戏场景需求，且接入必须依赖 OPPO SDK 与在线鉴权；FAQ 的授权码/错误码仅对已接入 HyperBoost 的应用有意义。**结论：已核对、不适用，不加入第 3 节检查清单。**

## 2. 与背单词 App 相关的 ColorOS / OPPO 要求对照

| # | 要求（依据文档 id） | 我们的现状 / 影响 | 结论 |
|---|---|---|---|
| 2.1 | **可安装的 targetSdk 下限**：Android 15 设备不能安装 targetSdk<24 的应用（13047）；平台上传校验 targetSdk<30 直接拒绝，要求升级到 30+（13238）；targetSdk≥30 必须带 v2 签名（12097、13237）。 | minSdk 23 / targetSdk 35，满足；v1+v2+v3 签名已实测通过。 | 已满足 |
| 2.2 | **Android 16/17 前瞻**：targetSdk 36 起大屏忽略 screenOrientation/resizeable/宽高比等限制（Adaptive Apps），Android 17 取消 opt-out；Android 16 提供 16KB 兼容模式（13346、13339、13789）。 | targetSdk 35 暂不受 Adaptive Apps 强制；但大屏体验已受影响。 | 列入升级任务（待规划） |
| 2.3 | ★**Edge-to-edge（Android 15+）**：targetSdk 35+ 默认边到边，状态栏/导航栏透明、setStatusBarColor/setNavigationBarColor 失效，必须按 insets 布局（13047）。 | Ui.edgeToEdge + padTop/padBottom/padVertical 已用 WindowInsets/DisplayCutout 处理；theme 也设置透明状态栏并随日夜切换图标颜色。 | 已做，需真机复核 |
| 2.4 | ★**挖孔/凹形屏**：用 DisplayCutout 安全区避让，关键内容/控件不进凹口区（10667、10159）；Android 15 起 targetSdk 35+ 非浮窗必须 ALWAYS 模式，否则黑边/崩溃（13047；Google 文档同口径）。 | 已在 Ui.edgeToEdge 中 API 30+ 动态设置 LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS（主题 shortEdges 仅作旧系统兜底），已用 Android 15 模拟器验证 edge-to-edge，待 OPPO 真机复核。 | 已改（模拟器已验证，待真机复核） |
| 2.5 | **曲面屏 / 全面屏误触**：OPPO 无独立「曲面屏」适配文档，按凹形屏+沉浸式要求处理（10159、10161）。 | 关键按钮多居中/卡片内，边缘留白需实测。 | 待验证【推断】 |
| 2.6 | **分屏 / 多窗口**：resizeableActivity=true 时支持分屏；要测 3:7 / 7:3 布局、横屏、多级菜单（10160）。 | targetSdk≥24 默认 resizeable=true，但全部 Activity 锁竖屏且用固定布局。 | 待验证 |
| 2.7 | ★**折叠屏 / 平板 / 大屏**：建议 resizeable + 响应式布局（相对拉伸/断点/栅格）、分屏与平行视窗、应用连续性；平板发布需填「兼容设备 + 适配方式（横竖屏自适应 / 平行视窗）」（11815、11170、11174、11967）。 | 当前仍锁定竖屏（targetSdk 35），作为已知限制记录；展开态/平行视窗表现待 OPPO 真机复核。 | 已知限制（targetSdk 35） |
| 2.8 | **状态栏 / 导航栏沉浸式**：透明状态栏 + 图标亮暗反色；ColorOS 老版本另有私有 flag（10161）。 | Ui.edgeToEdge 已按 Android 30+/26+/23+ 分支处理；values-night 设 windowLightStatusBar=false。 | 已满足（真机复核） |
| 2.9 | **深色模式**：优先 values-night 主题适配，Force Dark 仅作兜底，需核查视图反色异常（10658）。 | values-night/values-night-v27/31 全套颜色 + android:forceDarkAllowed=false + Ui.isNight；Onboarding/Privacy/统计等页面均用主题色。 | 已做，需逐页复核 |
| 2.10 | **字体缩放 / 显示大小**：大屏规范要求按放大倍率适配、文本折行；Android 侧用 sp 跟随 fontScale（11815、11170）。 | 字号基本用 sp，但存在固定高度容器、38sp 超大标题、自绘键盘/槽位。 | 待验证（最大字号） |
| 2.11 | **分辨率 / 花屏 / 多图标**：审核规范禁止花屏、分辨率不匹配、桌面多图标（12131）。 | 单 launcher Activity；图标有 adaptive 版本；纯 vector + 多密度位图。 | 已满足 |
| 2.12 | **64 位**：审核规范「不支持仅 32 位包上传，支持 64+32 双包」；仅含 native 代码才需适配，纯 Java/Kotlin 自动 64 位（12131、10948）。 | 纯 Java、无 jniLibs、无三方 SDK；APK 已解包确认无 lib/ 目录。 | 已满足 |
| 2.13 | **16KB page size**：Android 15 引入 16KB 内存页，Android 16 增加兼容模式；仅影响含 4KB 对齐 native 库的应用（13346、13047）。 | APK 无 .so，不受影响；未来若引入 native 库/三方 SDK 需按 16KB 重新编译。 | 已满足（需守住） |
| 2.14 | **签名**：apksigner 打 v1+v2+v3；Android 11+ 必须 v2；不可频繁更改签名（13237、12097、12131）。 | 已实测 v1+v2+v3 签名通过（apksigner verify --verbose），包名 com.zhanci.app。 | 已满足 |
| 2.15 | **权限最小化**：按需申请、运行时申请、拒绝后 48 小时内不得重复索权；敏感权限需在平台填写用途与截图（13653、13449、13264）。 | 无存储/位置/通讯录/麦克风/日历等敏感权限；v1.9.1 起 6 项常规权限：POST_NOTIFICATIONS / RECEIVE_BOOT_COMPLETED / VIBRATE / INTERNET / ACCESS_NETWORK_STATE / REQUEST_INSTALL_PACKAGES（仅用于更新包安装；另需用户允许「安装未知应用」；通知为运行时权限、可选）。<queries> TTS_SERVICE 仅为查询声明。 | 已满足（REQUEST_INSTALL_PACKAGES 需在平台填写用途） |
| 2.16 | ★**隐私弹窗**：首次启动主动提醒阅读、不得默认勾选、必须有拒绝选项、不得因拒绝而强制退出；隐私政策与用户协议独立成文（12131 第六章、13663 参考）。 | Onboarding 有 cb_privacy 复选框（默认未勾选）+「我已阅读并同意《隐私政策》」+ 未勾选时提示；已增加「暂不同意，仅浏览（不保存记录）」访客模式，不再强制退出，同意后可开启本地记录；隐私政策有内置页 + docs/privacy-policy.html 静态 HTML（已托管 GitHub Pages，见 2.17）；v1.9.0 起每次版本更新强制重新确认（见 16.7 / 17 节，v1.9.1 沿用）。 | 已满足 |
| 2.17 | ★**隐私政策链接**：必须在平台填写；要求静态 HTML、中文、免登录、可自动分析，禁止博客/云文档/GitHub/PDF/Word/图片（13064、10035）。 | 已托管 GitHub Pages：https://1219020260.github.io/zhanci/privacy-policy.html （静态 HTML、中文、免登录）；App 内也有「关于与隐私」入口。OPPO 口径中的「GitHub」通常指仓库/日志页，github.io 静态页是否被接受以平台审核为准；不接受则迁移自有域名/对象存储，页面内容不变。 | 已具备公网 URL，待商店确认域名可接受性 |
| 2.18 | **隐私检测**：上架前可用 OPPO「隐私安全检测服务」自测，报告可下载（12127、13063）。 | 不采集个人信息，预期无问题；建议仍跑一次自测留档。 | 待执行 |
| 2.19 | **OAID / 设备标识**：OAID 受应用级开关管控，需接 MSA SDK（12344）。 | 不采集设备标识；可选联网功能也不发送设备标识/学习记录。 | 不适用 |
| 2.20 | **上架流程与材料**：创建应用→上传 APK→基础资料（分类/简介/隐私链接/兼容设备/敏感权限）→图标 512×512 PNG 直角不透明→3~5 张 1080×2400 截图→电子版权证书/资质→提交审核 1~3 个工作日（10035、12131、13798）。 | 512×512 直角不透明图标已生成（dist/icon-512.png，adaptive foreground 已备）；截图已备 16 张（dist/screenshots/01-home…16-update-notice，含 14-exam-sentence / 15-forest / 16-update-notice，1080×2400），需按平台要求挑选 3~5 张；其余上架资料待补。 | 部分完成（需挑选截图） |
| 2.21 | ★**单机资源验证**：单机 App 且无自营推广/广告域名可申请「单机资源」认证，通过后无需 APP 核准；不申请则商店详情展示「未核准」（12975、13803）。 | 核心功能离线、无自有服务端、无广告 SDK；v1.7.0 起有可选联网（真人发音默认关闭；v1.9.0 真题查词在点击未收录单词时触发；v1.9.1 检查更新可手动下载 GitHub Release APK），仅访问有道（发音/释义）与 GitHub 公开版本信息/更新包。 | 可申请，但需平台确认可选联网/应用内更新是否影响「单机」认定 |
| 2.22 | **个人开发者资质**：实名认证；电子版权证书、免责承诺函必填；单机应用无需备案但需上传单机承诺函；个人账号暂不支持广告推广（13797、13798、13803）。 | 若以个人开发者上架需准备上述材料。 | 待办 |
| 2.23 | **分类与行业资质**：教育学习类若含在线教育/付费课程需相应资质（在线教育、网络出版服务许可证等）；实用工具类适用安全权限检测标准（12133、13264）。 | 建议按「教育工具/实用工具（非在线教育、无付费课程、无广告）」申报，需与平台确认。 | 待确认 |
| 2.24 | **兼容性问题处理规定**：新 Android/新机型适配问题逾期未处理，可能被下架并公告（11006）。 | 需要建立 ColorOS 版本回归机制。 | 待建立 |
| 2.25 | **审核禁止项**：不得无法安装/启动崩溃/花屏；不得强制更新、热更新；不得常驻通知栏；不得依赖第三方程序才能使用主功能（12131、13264）。 | 手动「检查更新」发现新版本后可下载 APK 并调起系统安装器：**非静默、非强制**，需用户确认下载并在系统安装器确认；下载前校验 GitHub asset SHA-256，安装前校验包名/versionCode/签名，需允许安装未知应用，可取消；无常驻通知栏；无 WebView/第三方程序依赖；发音优先系统 TTS，失败降级。**商店对自更新政策需提前确认**（部分商店禁止应用内直接安装更新；OPPO 以审核规则为准，必要时退回「仅跳 Release 页手动下载」）。 | 待验证（需平台确认） |
| 2.26 | **公平运行内存**：高内存应用会收到预警/查杀广播，需 3 秒内保存现场（13825）。 | v1.9.0 已接入 `.system.MemoryReceiver`：注册 `itgsa.intent.action.TRIM / KILL`，`KILL` 前同步 flush 学习数据；按安全审计修复，不再对外部传入的不可信 `Binder` 执行回调；`TRIM` 无大图缓存需释放。 | 已适配（待真机复核） |
| 2.27 | **权限受阻跳转优化**：拒绝 2 次后引导到权限管理页并高亮（12983）。 | 仅 POST_NOTIFICATIONS 为运行时权限（Android 13+，可选）；未申请其他运行时权限。 | 待验证（可选通知） |

## 3. 可直接执行的适配检查清单

### A. 代码与资源（ColorOS 兼容性）
- [x] ★已在 Ui.edgeToEdge 中 API 30+ 动态设置 LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS（主题 shortEdges 仅作旧系统兜底）；Android 15 模拟器已验证 edge-to-edge，待 OPPO 真机复核。
- [ ] ColorOS 15/16 真机逐页检查 edge-to-edge：状态栏、导航栏、挖孔区、手势条不遮挡首页/选词/拼写/复习/统计/关于页。
- [ ] 检查 MaxAspectRatio / resizeableActivity：评估移除 screenOrientation="portrait" 或在 sw600dp+ 提供横屏/双栏布局，避免折叠屏展开、平板、平行视窗下内容被拉伸或大面积留白。
- [ ] 折叠屏（折叠态/展开态/半折态）+ 平板 + 分屏 3:7 / 7:3 回归：布局不断裂、不闪退、状态不丢。
- [ ] 暗色模式逐页回归（系统开关 + 快捷开关 + 自动切换）：dialog、Toast、系统输入法、状态栏图标反色、闪屏页。
- [ ] 字体最大 + 显示大小最大 + 粗体：检查 38sp 标题、按钮、单词卡、键盘按键不截断不重叠。
- [ ] 挖孔/曲面屏：关键按钮距屏幕边缘 ≥16dp，拼写键盘不被导航条/挖孔遮挡（拼写页 adjustNothing）。
- [ ] TTS 不可用场景：关闭/卸载系统 TTS 引擎、删除英文语音数据时，发音按钮提示且主流程可用、不崩溃。
- [ ] 多窗口 / 分屏切换、横竖屏切换（若支持）后复习进度、当前单词、输入状态不丢（现 configChanges 已声明，注意不会重建）。
- [ ] 低内存设备（2GB、ColorOS 老版本）启动、词库加载、连续复习 100 词的流畅度与 ANR。
- [ ] 桌面只显示一个图标；圆形/方形/水滴形遮罩下自适应图标显示正常。

### B. 隐私与数据
- [x] ★首启隐私弹窗：默认未勾选、同意/拒绝双按钮；已增加「暂不同意，仅浏览（不保存记录）」访客模式，拒绝不再强制退出、可再次进入阅读。
- [ ] 隐私政策单独成文，含主体、收集范围（本 App 为「不收集」）、投诉渠道、生效/更新日期。
- [x] ★已把隐私政策静态 HTML 托管到公网 GitHub Pages（https://1219020260.github.io/zhanci/privacy-policy.html ，中文、免登录、静态 HTML），待填入平台并确认域名可接受性；不接受则迁移自有域名/对象存储。
- [ ] 「关于与隐私」入口 ≤4 步可到达隐私政策；文本与平台提交链接内容一致。
- [ ] 用 OPPO 隐私安全检测服务自测并保存报告（截图/PDF 留档）。
- [ ] 复核 APK 无存储/位置/通讯录/麦克风/日历等敏感权限（v1.9.1 起 6 项常规权限，含 REQUEST_INSTALL_PACKAGES）、无三方 SDK、不采集 IMEI/OAID/MAC/软件安装列表；确认 INTERNET/ACCESS_NETWORK_STATE 与 REQUEST_INSTALL_PACKAGES 用途已按平台要求填写，并确认「安装未知应用」授权流程与系统安装器行为。
- [ ] 确认 <queries> TTS_SERVICE 不会被平台识别为敏感权限（只是查询声明）。

### C. 构建与签名
- [x] 构建后解压 APK 确认无 lib/ 目录（已实测：APK 无 lib/ → 64 位 / 16KB 免适配）。
- [x] 使用 apksigner 打 v1+v2+v3 签名并 apksigner verify --verbose 校验（已实测：v1/v2/v3 均通过，包名 com.zhanci.app）。
- [ ] 固定签名密钥并备份；后续版本不得更换（审核规范：不可频繁更改签名）。
- [ ] aapt dump badging 核对包名 com.zhanci.app、minSdk 23、targetSdk 35、versionCode 递增（v1.9.1 = 12）、versionName 1.9.1。
- [ ] targetSdk 36/37 升级单独排期：Adaptive Apps、预测性返回 onBackInvokedCallback、16KB 等。

### D. 上架材料（OPPO 开放平台）
- [ ] 注册欢太账号 → 个人开发者实名认证（或企业认证）。
- [ ] 软著 / APP 电子版权证书（个人开发者必备）。
- [ ] 下载并上传免责承诺函、单机承诺函（个人开发者通用模板）。
- [ ] ★提交「单机资源验证」，关注 1~3 个工作日结果（通过后免 APP 核准）。
- [x] 512×512 PNG 直角图标（dist/icon-512.png 已生成，与安装包图标一致、不透明、无黑边、无角标）。
- [ ] 3~5 张 1080×2400 截图（dist/screenshots 已备 13 张，与功能一致、无其他品牌水印、去掉状态栏通知图标；含首页词汇森林、学习卡、拼写、翻译、真题、我的等）。
- [ ] 应用名称「词芽」查重并与核准名称一致；一句话简介 / 软件介绍 / 版本说明 / 年龄分级。
- [ ] 隐私政策链接（建议使用 v1.9.2 正式书面版 https://1219020260.github.io/zhanci/privacy-policy.html ，日期 2026-12-08、版本 1.9.2）、权限说明（INTERNET/ACCESS_NETWORK_STATE 仅用于可选在线发音/真题释义/检查更新；REQUEST_INSTALL_PACKAGES 仅用于应用内更新后调起系统安装器，需说明用户须允许「安装未知应用」）、兼容设备与适配方式（手机/平板）。
- [ ] 确认平台是否允许应用内下载安装更新（部分商店禁止）；准备「仅跳 Release 页手动下载」的兜底说明，按审核要求填写版本更新说明。
- [ ] 提交审核（1~3 个工作日）；备注「核心功能离线、可选联网默认关闭、无账号、无需测试账号；应用内更新需用户手动检查、确认下载并在系统安装器确认，非静默更新」。

### E. 真机回归矩阵（建议）
- [ ] ColorOS 14（Android 14）直板机。
- [ ] ColorOS 15 / 16（Android 15 / 16）挖孔直板机。
- [ ] Find N 系列折叠屏（折叠/展开/半折/悬停）。
- [ ] OPPO Pad / 平板 + 平行视窗 + 分屏。
- [ ] 暗色模式 + 最大字体 + 最大显示大小组合。
- [ ] 安装 → 首启隐私 → 选词 → 拼写 → 复习 → 统计 → 卸载 → 重装全流程。
- [ ] 低内存 / 后台被查杀后重新打开，复习进度与连续天数不丢。

## 4. 来源、文档 id 与可信度说明

### 4.1 直接读取到原文的 OPPO 文档（无头浏览器渲染正文）
| id | 标题 | 用途 |
|---|---|---|
| [13772](https://open.oppomobile.com/documentation/page/info?id=13772) | View 无缝动画接入指引 | 用户指定文档① |
| [12168](https://open.oppomobile.com/documentation/page/info?id=12168) | 接口鉴权接入 | 用户指定文档② |
| [13271](https://open.oppomobile.com/documentation/page/info?id=13271) | 设计规范 | 用户指定文档③ |
| [13258](https://open.oppomobile.com/documentation/page/info?id=13258) | 接入说明（智慧服务·服务接入指南 / 意图框架） | 补充调研（不适用） |
| [10797](https://open.oppomobile.com/documentation/page/info?id=10797) | 微信分享SDK策略更新（手机适配服务） | 补充调研（不适用） |
| [13771](https://open.oppomobile.com/documentation/page/info?id=13771) | View无缝动画能力介绍（无缝过渡能力） | 补充调研（不适用） |
| [13210](https://open.oppomobile.com/documentation/page/info?id=13210) | 系统资源服务介绍 | 补充调研（不适用） |
| [13211](https://open.oppomobile.com/documentation/page/info?id=13211) | 系统资源服务能力接入指南 | 补充调研（不适用） |
| [13212](https://open.oppomobile.com/documentation/page/info?id=13212) | 系统资源服务能力接口指导 | 补充调研（不适用） |
| [12811](https://open.oppomobile.com/documentation/page/info?id=12811) | 安第斯大模型（大模型） | 补充调研（不适用） |
| [10749](https://open.oppomobile.com/documentation/page/info?id=10749)、[10767](https://open.oppomobile.com/documentation/page/info?id=10767) | HyperBoost 介绍 / 接入指南（Hyper Boost） | 补充调研（不适用） |
| [10744](https://open.oppomobile.com/documentation/page/info?id=10744)、[10746](https://open.oppomobile.com/documentation/page/info?id=10746) | HyperBoost 接口指导 / 常见问题（FAQ） | 补充调研（不适用） |
| [13556](https://open.oppomobile.com/documentation/page/info?id=13556)、[13572](https://open.oppomobile.com/documentation/page/info?id=13572)、[13573](https://open.oppomobile.com/documentation/page/info?id=13573)、[13558](https://open.oppomobile.com/documentation/page/info?id=13558)、[13570](https://open.oppomobile.com/documentation/page/info?id=13570) | 意图框架：接入说明 / 接入准备 / 接入流程 / 意图共享（端侧）/ FAQ | 小布建议可行性（第 6 节依据） |
| [10165](https://open.oppomobile.com/documentation/page/info?id=10165)、[13707](https://open.oppomobile.com/documentation/page/info?id=13707)、[13712](https://open.oppomobile.com/documentation/page/info?id=13712) | 应用自启动管理说明 / 日历权限使用及申请标准 / 日历Picker适配指南 | 提醒与本地替代（第 6 节依据） |
| [12131](https://open.oppomobile.com/documentation/page/info?id=12131) | OPPO 应用审核规范（2026-12-06 更新） | 审核/图标/截图/隐私/包体 |
| [10948](https://open.oppomobile.com/documentation/page/info?id=10948) | 应用升级64位架构 | 64 位 |
| [13346](https://open.oppomobile.com/documentation/page/info?id=13346) | Android 16 应用兼容性适配指导 | 16KB/Adaptive Apps |
| [13047](https://open.oppomobile.com/documentation/page/info?id=13047) | Android 15 应用兼容性适配指导 | edge-to-edge/挖孔/targetSdk 下限 |
| [13789](https://open.oppomobile.com/documentation/page/info?id=13789) | Android 17 应用兼容性适配指导 | 前瞻（id=11814 同题页面为较旧版本） |
| [11006](https://open.oppomobile.com/documentation/page/info?id=11006) | 应用兼容性问题处理规定 | 未适配处罚 |
| [10658](https://open.oppomobile.com/documentation/page/info?id=10658) | 暗色模式适配指导 | 深色模式 |
| [10667](https://open.oppomobile.com/documentation/page/info?id=10667) | 挖孔屏适配指导 | 挖孔/DisplayCutout |
| [10159](https://open.oppomobile.com/documentation/page/info?id=10159) | OPPO凹形屏适配说明 | 凹口/全面屏 |
| [10160](https://open.oppomobile.com/documentation/page/info?id=10160) | OPPO手机应用分屏适配说明 | 分屏 |
| [10161](https://open.oppomobile.com/documentation/page/info?id=10161) | OPPO沉浸式状态栏适配说明 | 状态栏 |
| [11815](https://open.oppomobile.com/documentation/page/info?id=11815) | 三方应用开发适配指导书（折叠屏） | 大屏/连续性 |
| [11170](https://open.oppomobile.com/documentation/page/info?id=11170) | 响应式UI框架指导 | 断点/栅格 |
| [11174](https://open.oppomobile.com/documentation/page/info?id=11174) | 平板应用上传指南 | 兼容设备/适配方式 |
| [11967](https://open.oppomobile.com/documentation/page/info?id=11967) | ITGSA大屏设备应用适配白皮书（索引页） | 大屏 |
| [13653](https://open.oppomobile.com/documentation/page/info?id=13653) | 权限使用及申请标准 | 权限最小化 |
| [13449](https://open.oppomobile.com/documentation/page/info?id=13449) | 权限申请说明填写指引 | 权限填写 |
| [13264](https://open.oppomobile.com/documentation/page/info?id=13264) | 应用上架安全权限检测标准 | 实用工具安全检测 |
| [12127](https://open.oppomobile.com/documentation/page/info?id=12127) | 隐私安全检测服务操作指引 | 隐私自测 |
| [13063](https://open.oppomobile.com/documentation/page/info?id=13063) | APP隐私安全检测常见问题合规指引 | 隐私违规示例 |
| [13064](https://open.oppomobile.com/documentation/page/info?id=13064) | 隐私政策文本规范及链接要求FAQ | 隐私政策链接 |
| [13663](https://open.oppomobile.com/documentation/page/info?id=13663) | 用户隐私保护（隐私弹窗，小游戏文档） | 弹窗要求参考 |
| [12975](https://open.oppomobile.com/documentation/page/info?id=12975) | 应用/游戏单机资源验证流程 | 单机免核准 |
| [12983](https://open.oppomobile.com/documentation/page/info?id=12983) | 应用权限受阻跳转优化适配 | 权限（不适用） |
| [13825](https://open.oppomobile.com/documentation/page/info?id=13825) | 公平运行内存适配 | 内存（低优先） |
| [12344](https://open.oppomobile.com/documentation/page/info?id=12344) | OAID 应用级管控功能适配方案 | 设备标识（不适用） |
| [10035](https://open.oppomobile.com/documentation/page/info?id=10035) | 移动应用发布上架软件商店 | 上架流程 |
| [11441](https://open.oppomobile.com/documentation/page/info?id=11441) | 软件商店介绍 | 渠道背景 |
| [13797](https://open.oppomobile.com/documentation/page/info?id=13797) | 个人开发者认证 | 个人上架 |
| [13798](https://open.oppomobile.com/documentation/page/info?id=13798) | 个人开发者发布移动应用 | 个人上架 |
| [13803](https://open.oppomobile.com/documentation/page/info?id=13803) | 个人开发者发布应用常见问题 | 资质/单机承诺函 |
| [12133](https://open.oppomobile.com/documentation/page/info?id=12133) | OPPO 应用从业资质规范 | 分类资质 |
| [12097](https://open.oppomobile.com/documentation/page/info?id=12097) | 应用上传FAQ | v2 签名 |
| [13237](https://open.oppomobile.com/documentation/page/info?id=13237) | 应用签名使用指导 | v1/v2/v3 签名 |
| [13238](https://open.oppomobile.com/documentation/page/info?id=13238) | 传包解析常见报错FAQ | targetSdk<30 被拒 |
| [13701](https://open.oppomobile.com/documentation/page/info?id=13701) | OPPO 通讯录权限使用及申请标准 | 权限标准示例 |

### 4.2 通过站内 JSON 接口获得（目录 / 检索摘要，非逐字全文）
- /wiki/new-doc/index.json：文档树，含 12129/10948/11814/11815/11819/10797 等 id 与标题（证实 13271、12168 的目录归属）。
- /wiki/new-doc/room-list.json?doc_id=...：确认 13772「View 无缝动画接入指引」、12168「接口鉴权接入」、13271「设计规范」及服务分类；同时取得「手机适配服务」「Android适配服务」「审核规范」「软件商店」等分组下的完整文档清单。
- /newsearch/wiki/index.json?keyword=...：检索到 13047、13346、13789、12131、13264、13653、13064、13825、12983、12344、13803 等文档的 id、标题与正文摘要（用于补齐未逐页渲染的条目；与渲染正文交叉一致）。

### 4.3 间接推断 / 待确认（非 OPPO 原文逐字）
- 曲面屏防误触边距、字体缩放逐项检查：OPPO 无专门文档，按凹形屏/沉浸式/大屏放大倍率要求推导。【推断】
- 「纯 Java 无 .so ⇒ 64 位与 16KB 不受影响」：基于 Android 平台机制与 OPPO 64 位文档的「只有原生代码才需要适配」推导；仍建议构建后解包确认无 lib/。【推断】
- 应用分类与资质（教育学习 vs 实用工具）：需以后台实际分类选项与审核反馈为准。【待确认】
- 平台最新 targetSdk 门槛：检索到的明确要求为 ≥30（13238/12097），2026 年是否会提高以实际上传校验为准。【待确认】
- 站内文档 id 偶有映射不一致（如 11814 在目录/room-list 中标题与正文不一致），本文尽量以「渲染正文 + 检索接口」双重确认后引用。

## 5. 首次交付实测与产物（v1.0.0，仅存档）

> 本节 5.1–5.4 记录 v1.0.0 首次上架准备时的实测与产物，用于复盘历史流程；v1.9.0 已发布历史见第 16 节；v1.9.1 已发布历史见第 17 节；v1.9.2 已发布历史见第 18 节；v1.9.3 已发布历史见第 19 节；当前 v1.9.4 待 QA/发布版本的构建事实见第 20 节。

### 5.1 构建与签名实测
- APK：`dist/zhanci-1.0.0.apk`（239,657 bytes，包名 com.zhanci.app，versionName 1.0.0，minSdk 23 / targetSdk 35）。
- 签名：apksigner verify 通过 v1 / v2 / v3，证书 CN=ZhanCi；SHA-256（证书）064bab40…6fa6。
- APK 解包：无 `lib/`、无 `.so`，仅 `classes.dex` + `assets/deck.json`；aapt2 确认无 uses-permission，仅 `<queries>` 声明 TTS_SERVICE。
- 词库：965 个词条（681 个单词 + 284 个精选短语），来自 32 页手写笔记；assets/deck.json ≈ 238 KB。

### 5.2 已在 Android 15 模拟器验证
- 首启隐私：默认不勾选；勾选并同意 → 首页；「暂不同意」→ 访客模式，可浏览/学习但学习记录不写入，首页横幅可随时同意并开启记录。
- 主流程：首页 → 学习卡（音标/发音/例句/emoji）→ 选词 → 反馈 → 拼写（自绘键盘、提示、自动判分、错误重答）→ 结果页（含彩带）→ 统计/我的/词表。
- 适配：深色模式、fontScale 1.3、1080×1920、1080×2400、720×1280 小屏、edge-to-edge + Insets、切后台返回。
- 结果：无崩溃、无 ANR、无权限弹窗；三键/手势导航下内容可正常操作。

### 5.3 商店材料
- 图标：`dist/icon-512.png`（512×512、直角、不透明）。
- 截图：历史截图为 `01-onboarding.png` ~ `06-stats.png`（1080×1920）；当前版本截图已更新为 `dist/screenshots/01-home.png` ~ `13-exam.png`（1080×2400，共 13 张）。
- 隐私政策静态页：`docs/privacy-policy.html`（后续版本已托管 GitHub Pages，见 2.17/15 节）；内容与 App 内版本一致。
- 源码归档：`dist/zhanci-1.0.0-source.zip`（App 源码 + 最终词库 + 转录/精选/补充数据 + 构建脚本 + 文档 + 截图，不含手写原图和工具链）。

### 5.4 仍需 OPPO 真机/后台完成
- ColorOS 15/16 挖孔屏、曲面屏、折叠屏、分屏/平行视窗回归（当前竖屏锁定，大屏双栏未做）。
- 系统 TTS 英文发音可用性（工程内已做引擎不可用降级，不阻塞拼写）。
- 公网隐私政策 URL、软著/电子版权证书、个人开发者认证、单机承诺函、单机资源验证、商店审核。

## 6. 小布建议 / 提醒接入可行性（2026-12-07 补充）
- **结论先行**：在没有 OPPO **企业资质** + 云侧服务的情况下，**不能**真正接入小布建议/意图卡片；**能**做的是纯本地提醒（AppWidget、Shortcut、通知 + 定时任务），且不得对外宣称「已接入小布建议」。
- **接入条件（原文依据）**：三方应用只能通过「意图共享」接入 OPPO 意图框架（覆盖小布建议卡片、流体云、负一屏、跨端设备），不存在「只改 APK 清单即可」的本地声明方式（[13258](https://open.oppomobile.com/documentation/page/info?id=13258)、[13556](https://open.oppomobile.com/documentation/page/info?id=13556)）；首次接入需注册开放平台账号并**完成企业认证**，接入前要与 OPPO 确认服务形态/QPS/包名等（[13572](https://open.oppomobile.com/documentation/page/info?id=13572)）；云侧方案需 accessToken、账号关联与 AppID（13573、13570）；端侧方案虽在本地用 ContentProviderClient 调 IntelligentIntentProvider.shareIntent，但需 OPPO 配置白名单/授权（无权限报 10101001/10101002），且必须经 OPPO 联调、验收、**OPPO 发版并把卡片上架正式环境**（[13558](https://open.oppomobile.com/documentation/page/info?id=13558)、[13573](https://open.oppomobile.com/documentation/page/info?id=13573)）。
- **轻量替代/本地可实现**：① AppWidget 桌面小组件（Android 标准，零权限、零网络、无 OPPO SDK）展示「今日待复习 N 词」，点击进 App；② manifest 静态 Shortcut 一键开始复习；③ 通知渠道（[11252](https://open.oppomobile.com/documentation/page/info?id=11252)）+ WorkManager/JobScheduler 每日提醒（Android 13+ 需 POST_NOTIFICATIONS；**不要用精确闹钟**——SCHEDULE_EXACT_ALARM 在 targetSdk 33+/Android 13+ 默认关闭，见 12262）；④ 日历提醒传统上需 READ/WRITE_CALENDAR（属权限合规审核，平台推荐日历 Picker 替代，见 [13707](https://open.oppomobile.com/documentation/page/info?id=13707)、[13712](https://open.oppomobile.com/documentation/page/info?id=13712)），为提醒申请日历权限对核心离线 App 不划算。
- **ColorOS 限制**：OPPO 手机默认禁止应用自启动、需用户自行允许（[10165](https://open.oppomobile.com/documentation/page/info?id=10165)），审核规范亦禁止频繁自启动/关联启动（11106）；未开通知/自启动/后台白名单时，每日提醒可能延迟或漏发 → 产品应引导用户开启通知与自启动，并在打开 App 时补提醒兜底。
- **能做 / 不能做**：能做 = AppWidget、静态 Shortcut、通知 + WorkManager 每日提醒、App 内「今日复习」提醒入口（全部本地、无需 OPPO 资质与云服务）；不能做 = 小布建议卡片、流体云、负一屏服务推荐、意图共享出卡/销卡、跨端设备卡片（需企业资质 + 平台服务开通 + 与 OPPO 联调发版）。**禁止在商店描述或 App 内宣称「已接入小布建议」；待取得企业资质并按 13573 完成联调发版后，再更新本文件与宣传口径。**

## 7. v1.1.0 更新与端侧能力边界（2026-12-07）

### 7.1 v1.1.0 新增
- **桌面小组件（AppWidget）**：4×2 今日计划卡片，显示学习进度、打卡、待复习；点击可直接开始学习/复习。零权限、零联网。
- **每日学习提醒**：通知渠道 + AlarmManager（setAndAllowWhileIdle，不申请精确闹钟权限）；Android 13+ 动态申请 POST_NOTIFICATIONS；BOOT_COMPLETED 恢复提醒；ColorOS 需用户允许自启动才能稳定到达。
- **线性马达适配**：API 29+ 优先 VibrationEffect 预置 click/tick/heavy-click，旧系统降级短震动；VIBRATE 普通权限，可在设置中关闭。
- **OPPO 风格视觉**：绿色主色、薄荷底色、大圆角、胶囊按钮；仅视觉参考 ColorOS 风格，不接入 OPPO 私有 UI/动效 SDK。
- **端侧记忆模型**：简化的本地贝叶斯知识追踪，按答题对错动态调整复习间隔并优先薄弱词；不需要网络、模型或第三方 SDK。系统 TTS 负责本地英文发音。
- **选词发音**：选词页新增「听发音」并在自动发音开启时朗读单词。

### 7.2 小布建议 / 端侧大模型：没有接入
- 小布建议、流体云、意图框架需要 OPPO 企业开发者认证 + 平台服务开通 + 云侧/白名单端侧意图共享 + OPPO 联调发版；没有「只打包一个本地 APK 就能出现在小布建议」的公开方式（见第 6 节）。
- OPPO AndesGPT / 端侧大模型能力没有面向本应用的公开接入渠道；本 App 核心功能离线、不引入第三方 SDK，可选联网仅两处固定 HTTPS（有道发音 / GitHub 检查更新）、不涉及大模型，因此**没有接入**，也不在文案中宣称接入。
- 已用本地能力替代：桌面小组件、每日通知提醒、端侧贝叶斯记忆模型、系统 TTS 发音。
- 若未来完成企业认证并拿到意图框架接入资质，可按 13556/13572/13573/13558/13570 与 OPPO 联调后，再把「小布建议」作为正式接入项。

### 7.3 公开仓库说明
- 公开仓库不包含：签名密钥（keystore）、32 页手写原图。两者属于安全/隐私敏感文件，仅保留在本地。
- 仓库包含：App 源码、词库转录/精选/补充数据、构建脚本、OPPO 调研文档、隐私政策、安装包与截图。
- APK 使用开发签名，正式分发请换用自有密钥并妥善保管。

## 8. v1.2.0 更新数据安全与视觉调整（2026-12-07）

- **升级保留数据**：同包名/同签名/versionCode 递增覆盖安装；实测 v1.0→v1.1、v1.1→v1.2 后学习进度、打卡、提醒设置、小组件数据均保留。
- **导出/导入学习数据**：新增「我的 → 数据备份」，JSON 走系统 SAF 文件选择器，不申请存储权限、不联网；用于换机、重装或必须更换签名前的备份恢复。
- **构建密钥保护**：签名密钥不进入公开仓库；build.ps1 在本地 keystore 缺失时默认拒绝生成新密钥，避免误打无法覆盖安装的新签名包；新版本只递增 versionCode。
- **OPPO 风格底部导航**：全宽 tab 改为悬浮胶囊式导航，选中项使用品牌绿浅色胶囊背景，贴合 ColorOS 的圆角/悬浮视觉；这是视觉适配，不依赖 OPPO 私有 SDK。
- **其他 v1.1.0 特性保留**：桌面小组件、每日提醒、线性马达、端侧记忆模型、选词发音。
- **权限未变化（v1.2.0 时）**：POST_NOTIFICATIONS / RECEIVE_BOOT_COMPLETED / VIBRATE；无网络、存储等敏感权限（v1.7.0 起新增 INTERNET / ACCESS_NETWORK_STATE，见第 14 节）。
- 仍待 OPPO 真机验证：ColorOS 15/16/17 的通知到达率、自启动限制、桌面小组件尺寸/圆角、TTS 英文语音、数据备份在不同文件管理器中的表现。

## 9. v1.4.0 练习册词书 / 系统键盘 / 动效与弹窗（2026-12-07）

- **第二词书**：新增《练习册配套单词》37 页 / 73 Lesson / 2920 词（content/workbook/deck.json），与 965 条手写词库分开；词书页「切换词书」入口切换，首页/词表/统计/桌面小组件同步；学习状态按英文 term 共享，升级不清空旧数据。
- **拼写系统键盘**：移除自绘 QWERTY，改用隐藏 EditText 承接系统输入并设置 textVisiblePassword + IME_FLAG_FORCE_ASCII，实测 Gboard 直接弹英文 QWERTY；每个字母一个圆角框，提示/自动判分/错误重考保留。注意这是系统输入法能力，不保证所有第三方输入法都强制英文，但主流输入法已验证。
- **拼写语音**：拼写页新增「听发音」，自动发音开启时进入拼写题自动读一次英文；结果页「再听一遍」。
- **OPPO 风格菜单**：不再使用原生 AlertDialog / TimePickerDialog；统一为 OppoDialog / OppoSheet / OppoTimePicker（圆角卡片、pill 按钮、底部 Sheet、自定义时/分选择），覆盖每日目标、昵称、退出、清除记录、隐私同意、导入确认、提醒时间、单词详情。
- **动效**：页面/标签、学习卡、选项 stagger、对错反馈、拼写字母框、进度环/进度条、结果页彩带、统计热力图、引导页/隐私页；遵循系统 animator duration scale 与「减少动态效果」。
- **悬浮导航**：底部导航为悬浮胶囊，选中项浅绿胶囊高亮。
- **隐私政策公网 URL**：GitHub Pages 已托管 https://1219020260.github.io/zhanci/privacy-policy.html （公开静态 HTML，HTTP 200）。OPPO 上架时请以商店审核要求为准；若商店不接受 github.io 域名，可迁移到自有域名/对象存储静态站点，页面内容不变。
- **权限（v1.4.0 时）**：POST_NOTIFICATIONS / RECEIVE_BOOT_COMPLETED / VIBRATE；无 INTERNET、存储等权限。所有词库、学习数据与语音均本地处理（v1.7.0 起新增 INTERNET / ACCESS_NETWORK_STATE，见第 14 节）。
- **升级数据安全**：v1.3.0 → v1.4.0 覆盖安装实测保留学习进度、打卡、提醒时间、小组件；签名/包名/versionCode 规则不变（v1.4.0 = versionCode 5）。
- 仍待 OPPO 真机验证：ColorOS 15/16/17 通知到达率、自启动、TTS 英文音色、系统输入法兼容性、桌面小组件尺寸/圆角、GitHub Pages 在商店审核中的可接受性。

## 10. OPPO 通知设计规范落地（2026-12-07，PDF 文档）

参考：OPPO《通知设计规范》（openfs PDF）。已按规范调整每日学习提醒：

- **小图标**：单色、透明底的白色芽苗剪影（§ic_notification.xml§），符合通知图标要求，不使用彩色/复杂图形。
- **应用名称**：由系统通知栏自动显示「词芽」，正文/标题不重复应用名。
- **标题**：固定为「今日学习提醒」，短、无变量、不含开发者语言，≤30 字符；避免旧版「今天还差 N 个词」这类变量标题。
- **正文**：单行动态文案，展开视图用 BigText 显示完整内容；示例：「还差 17 个新词，花几分钟照料一下」「今天新词已完成，还有 3 个词待复习」。


## 14. ColorOS 17 系统能力替代方案与可选联网（v1.7.0，2026-12-07；v1.8.0 延续）

### 14.1 系统级能力的替代实现

| OPPO/ColorOS 能力 | 限制 | 本 App 的替代方案 | 效果 |
| --- | --- | --- | --- |
| 系统级实时模糊（跨窗口毛玻璃） | 三方无法直接调用系统渲染服务 | Android 12+ 自绘弹窗/Sheet 调用 `FLAG_BLUR_BEHIND` + `Window.setBackgroundBlurRadius(24dp)`；不支持时使用半透明玻璃卡片 + 柔光描边 | 支持机型上有真实背景模糊；其他机型保持统一玻璃观感 |
| AI 灵感主题 | AI 主题/系统级取色不对三方开放 | 本地「灵感主题」：首页极光流体背景按日期轻微偏移色相；固定青绿→青蓝→靛蓝流体渐变 | 每天有细微变化，无网络/无账号 |
| 私有渲染引擎（极光/潮汐） | 系统私有 | 原生 Canvas + RadialGradient + ValueAnimator 绘制流体背景；ViewPropertyAnimator 实现流体动效 | 低开销、无私有依赖 |
| View 无缝动画 AAR（13771/13772） | ColorOS 16.1+ B+ 机型、闭源 AAR、白名单/联调 | 页面进入缩放 0.94→1 + 淡入；返回轻滑+fade；卡片按压反馈；关键路径保持视觉连续 | 近似无缝感，兼容所有 API 23+ |
| 小布建议 / 意图框架 | 企业开发者、云侧/端侧意图共享、联调 | 桌面 AppWidget + 本地通知提醒 + 应用内复习提醒 | 本地提醒闭环 |

**说明**：以上是设计/性能上的可接受替代，不会宣称 1:1 复刻 ColorOS 17 系统 UI，也不打包 OPPO 闭源 AAR。

### 14.2 可选联网（v1.7.0 起，v1.9.0 扩展为三项；查词仅同意隐私政策后可用）

- 权限：INTERNET / ACCESS_NETWORK_STATE（普通权限），仅用于下面三项可选功能；核心词库、复习算法、学习记录仍全部本机运行。
- **在线真人发音**（默认关闭）：「我的 → 在线真人发音」开启后，单个英文单词通过有道词典发音服务 `dict.youdao.com/dictvoice` 获取音频；失败/断网/短语自动回退系统 TTS；不发送学习记录、昵称或设备信息。
- **真题在线释义**（v1.9.0，用户点击触发，仅非访客/已同意隐私政策）：考研英语二文章中点击单词，先查本地词书；未收录时仅把该单词发送到有道在线释义 `dict.youdao.com/suggest` 获取中文释义；不发送学习记录/设备标识，失败显示「联网查词失败」。访客模式下不联网查词，只提示本地未收录。
- **检查更新**（手动触发）：访问 `https://api.github.com/repos/1219020260/zhanci/releases/latest`，比对版本；发现新版本弹出 OPPO 风格弹窗，可打开 Release 页，不在 App 内静默下载安装。**访客模式下不联网检查更新**，提示先同意隐私政策。
- 隐私政策/应用内隐私页已同步新增联网说明、数据流向与权限列表；应用商店审核需按实际 INTERNET 权限与第三方词典服务披露。
- 上架口径：真人发音默认关闭、检查更新手动触发；真题释义只在用户点击未收录单词时联网，不得后台自动请求；关闭可选功能后核心学习可完全离线完成。
- 待真机验证：有道发音在 OPPO 网络环境下的可用性/延迟、GitHub API 失败回退、商店对第三方发音服务的审核要求。

## 15. v1.8.0 词汇森林与每日目标自定义（内部构建，已并入 v1.9.0，2026-12-07）

### 15.1 词汇森林（首页可视化）

- 首页新增「我的词汇森林」卡片：按**当前词书**累计学习词数生长，每 10 个学过的词长成一棵树（视图最多同时呈现 12 棵，累计数继续增长）；已掌握的词结金色果实；芽苗/树冠缓慢摆动、生长弹入。
- 纯 Canvas + 原生 ValueAnimator/ViewPropertyAnimator 绘制，无图片资源、无第三方库；背景雪山/日光/草地使用流体色板，不依赖系统私有渲染；支持系统「减少动态效果」。
- 点击森林卡进入统计页；切换词书后按当前词书数据重新计算。
- 与品牌「词芽」一致：学习 = 种下一个词；复习 = 照料；掌握 = 结果。**无额外权限、无网络**。

### 15.2 每日目标自定义（>0 整数、无上限）

- 「我的 → 每日目标」除预设 10/20/30/50 词/天外，可输入任意**大于 0 的整数、不设上限**（非法输入提示「请输入大于 0 的整数」）。
- 目标值存入原有 SharedPreferences `goal` 键（int），驱动首页进度环、今日计划、打卡判定与桌面小组件；升级不新增键、无需迁移即可兼容旧数据。
- 大数值目标只改变进度分母，不改变 SRS 复习算法与词库总量。

### 15.3 v1.8.0 权限、联网与系统能力口径（v1.9.0 沿用并扩展）

- 权限：无存储/位置/通讯录/麦克风/日历等敏感权限；仅 POST_NOTIFICATIONS / RECEIVE_BOOT_COMPLETED / VIBRATE / INTERNET / ACCESS_NETWORK_STATE 五项常规权限（v1.7.0 起；其中 POST_NOTIFICATIONS 为 Android 13+ 运行时权限、可选）。
- 联网：v1.7.0 引入有道发音与 GitHub 检查更新两处可选 HTTPS；v1.9.0 新增第三处「真题在线释义」（见 14.2 / 16.6），均为可选或用户点击触发，不发送学习数据。
- 系统能力替代：仍**不接入**小布建议/意图框架/流体云/AndesGPT/OPPO 闭源 AAR；以 AppWidget、本地通知、端侧记忆模型、系统 TTS、本地流体 Canvas 动效作为替代；ColorOS 17「流体设计」仅为视觉参考，不是系统私有能力。
- v1.8.0 内部构建事实（已被 v1.9.0 取代）：`dist/ciya-1.8.0.apk`，532,801 字节，versionCode 10；当前 v1.9.0 构建事实见 16.6。

## 16. v1.9.0 考研真题、安全加固与 OPPO 文档复核（2026-12-07，已发布；历史版本）

> 注：v1.9.2 起考研英语二由「整篇阅读 + 理解题」改为逐句中文翻译四选一，见第 18.4 节。

### 16.1 公平运行内存（id=13825）

- **文档要点**（沿用第 2.26 节调研结论）：高内存占用应用会收到系统预警/查杀广播，要求应用在 **3 秒内保存现场**并回调系统（ITGSA 公平运行内存机制）。本 App 因 API 23–33 无法可靠校验广播发送方，按 M-1 修复选择只落盘、不对外部传入的 `Binder` 回调。
- **本 App 实现（v1.9.0）**：新增 `.system.MemoryReceiver`，在 AndroidManifest 注册 `itgsa.intent.action.TRIM` / `itgsa.intent.action.KILL`；收到 `KILL` 前同步调用 `store().flush()` 把学习数据落盘，满足 3 秒内保存现场的要求。按安全审计修复，**不再读取/回调广播携带的外部传入 `Binder`**（避免 confused-deputy 重定向与解析不可信 Parcel）；`TRIM` 场景本 App 不持有大图缓存，不做额外释放。接收器仍按系统广播需要导出，但因无法可靠校验发送方（minSdk 23 覆盖的 API 23–33 无 `getSentFromUid()`），选择「不回调、只落盘」。若后续版本需要系统侧回执，再按受信任发送方校验单独评估。
- **结论**：已适配；待 OPPO 真机/云测复核广播实际到达与 3 秒时限。

### 16.2 Android 16 兼容性（id=13346 / 13339）

- **文档要点**：Android 16 行为变更与兼容性适配指导（16 KB 内存页兼容模式、Adaptive Apps 大屏强制、预测性返回等；13339 为同组 Android 16 适配文档【推断，按平台文档分组标注】）。
- **本 App 现状**：纯 Java、无 `.so`（16 KB 不适用）；targetSdk 35，暂不受 targetSdk 36 起的大屏方向强制；未使用 WebView、预测性返回等受变更项；v1.9.0 已禁用明文网络，无外部存储/媒体权限。
- **结论**：当前构建无需为 Android 16 改代码；targetSdk 36 升级与「不得引入未做 16KB 对齐的 native 库」列入后续版本约束（见 2.2 / 2.13）。

### 16.3 WebView 139（id=13852）

- **文档要点**：WebView 139 相关适配说明（涉及使用系统 WebView 的应用的兼容行为）。
- **本 App 现状**：APK **不包含 WebView 组件**（dex 无 `android.webkit.WebView`，页面全部原生 View/Canvas），不加载网页内容。
- **结论**：**不适用**，无需适配。

### 16.4 沉浸式状态栏（id=10161）

- **文档要点**：沉浸式状态栏适配（透明状态栏、图标亮暗反色、内容不被状态栏遮挡）。
- **本 App 现状**：`Ui.edgeToEdge` 在 Activity 创建时设置透明状态栏/导航栏、按 WindowInsets 留白，状态栏图标随 `values-night` 与系统暗色模式反色；v1.9.0 在 `edgeToEdge` 中额外加入 `getDecorView().setFilterTouchesWhenObscured(true)` 做点击劫持防护。
- **结论**：已满足；ColorOS 真机逐页复核仍待办（见第 3 节 A 清单）。

### 16.5 暗色模式（id=10658）

- **文档要点**：优先使用 `values-night` 主题适配，Force Dark 仅作兜底，需核查自绘/图片反色异常。
- **本 App 现状**：`values-night` / `values-night-v27` / `values-night-v31` 全套颜色，`android:forceDarkAllowed=false`，自绘 View（森林 / 进度环 / 热力图 / 彩带）均走主题色；v1.9.0 新增真题页也使用主题色与流体背景。
- **结论**：已满足；待逐页真机复核（尤其真题长文阅读的对比度与最大字体）。

### 16.6 v1.9.0 权限、联网与构建事实

- **权限**：v1.9.0 为 5 项常规权限（POST_NOTIFICATIONS / RECEIVE_BOOT_COMPLETED / VIBRATE / INTERNET / ACCESS_NETWORK_STATE），未新增敏感权限；v1.9.1 新增 `REQUEST_INSTALL_PACKAGES`（见第 17 节）。
- **联网**：在 v1.7.0 的「在线真人发音 + 检查更新」之外新增**真题在线释义**——考研英语二文章中点击本地词书未收录的单词时，自动请求 `dict.youdao.com/suggest` 获取中文释义，仅发送当前单词，不发送学习记录/设备标识；App 内隐私页已补该项，商店隐私披露需按三项联网功能填写。**访客模式下三项联网功能全部拦截**（在线发音 / 真题查词 / 检查更新），提示先同意隐私政策。
- **安全**：`network_security_config` + `usesCleartextTraffic=false`（仅 HTTPS）；备份导入 2MB 上限并校验本应用格式，深层嵌套 JSON 异常兜底不崩溃；检查更新链接白名单仅 `https://github.com/1219020260/zhanci/releases/`；所有 Activity 与自绘对话框启用 `setFilterTouchesWhenObscured(true)`；真题查词仅同意隐私政策后（非访客）联网，固定 HTTPS 主机、不跟随重定向、响应 512 KB 上限；访客模式下在线真人发音、真题查词与检查更新三项均不联网；发版构建不输出 `Log.d` / `Log.v` 调试日志；无 WebView。
- **更新确认**：每次 versionName 变化后首次启动强制展示「安全与隐私更新」弹窗（本次更新 / 安全与隐私 / 查看完整隐私政策），不可取消；同意后记录 `notice_version` 并进入，退出则关闭应用、下次启动再提示。商店隐私合规可按「版本更新重新征得同意」表述。
- **本构建事实**：`dist/ciya-1.9.0.apk`，647,788 字节，versionCode 11 / versionName 1.9.0，签名 v1+v2+v3；**已于 2026-12-07 发布**（tag [v1.9.0](https://github.com/1219020260/zhanci/releases/tag/v1.9.0) / GitHub Release Latest）；SHA-256 见 README。
- **真机待验证**：ITGSA 广播与 3 秒内落盘、ColorOS 网络下有道查词延迟/失败回退、暗色/最大字体下真题阅读页。

### 16.7 版本更新强制安全与隐私确认（v1.9.0）

- **行为**：`MainActivity.maybeShowUpdateNotice()` 在启动/回到首页时检查 `app_version` 与本地 `notice_version`；不一致则显示 `UpdateNoticeDialog`（标题「安全与隐私更新」，含「本次更新」「安全与隐私」摘要、「查看完整隐私政策」、按钮「退出」「同意并继续」）。`setCancelable(false)` + 点击外部不关闭，返回键不可取消。新安装首次进入首页时 `notice_version` 为空，也会触发一次。
- **同意/退出**：「同意并继续」写入 `notice_version`，下次同版本不再提示；「退出」调用 `finishAffinity()` 关闭应用，未写入记录，下次启动继续提示。
- **隐私合规**：满足「更新隐私政策/安全说明后重新征得用户同意」的要求；弹窗内可直达完整隐私政策页；不默认勾选、不自动同意。
- **数据影响**：仅新增 `notice_version`（string）SharedPreferences 键；不修改学习数据；v1.7.0 → v1.9.0 首次启动会触发一次确认。访客模式下该键也会单独落盘（学习记录仍不落盘），避免每次冷启动重复弹窗。
- **待真机复核**：ColorOS 上弹窗 Window 背景模糊/遮挡、返回键行为、退出后重启是否再次提示。

## 17. v1.9.1 应用内更新下载安装与不透明弹窗（2026-12-08，已发布；历史版本）

### 17.1 应用内更新流程

- 手动「我的 → 检查更新」→ 请求 `https://api.github.com/repos/1219020260/zhanci/releases/latest`；仅当版本更高时显示确认弹窗（含更新说明与「下载后会校验 SHA-256 与安装包签名」提示）。
- 用户点「下载并安装」→ 不透明下载进度弹窗（可取消）→ 仅从 GitHub Release 的 `.apk` asset 下载：URL 必须为 `https://github.com/1219020260/zhanci/releases/download/`，解析/重定向后主机仅允许 `github.com` 或 `*.githubusercontent.com`；大小 ≤100MB 且不超过 asset 声明大小 +2MB。
- 下载中同步计算 SHA-256，与 GitHub API `assets[].digest` 的 `sha256:` 值比对；不一致则删除文件并阻止安装。
- 校验通过后 `UpdateInstaller` 用 `PackageManager.getPackageArchiveInfo` 再校验：包名 `com.zhanci.app`、versionCode 必须高于当前安装包、签名证书摘要与当前安装包一致；Android 8+ 若未允许「安装未知应用」，跳转 `ACTION_MANAGE_UNKNOWN_APP_SOURCES` 并提示后重试；全部通过后通过只读 FileProvider（authority `com.zhanci.app.updates`，exported=false，仅 cache/update 下的 ciya-update.apk）以 `application/vnd.android.package-archive` 调起系统安装器，由用户在系统安装器最终确认。
- 任一校验失败均阻止安装并提示；下载失败可跳 Release 页手动下载。

### 17.2 权限与平台合规

- 新增 `REQUEST_INSTALL_PACKAGES`（普通权限）：仅用于调起系统安装器；另需用户在系统设置允许「安装未知应用」。
- 新增只读 FileProvider（非导出、grantUriPermissions=true），不暴露其他文件。
- **商店审核注意**：部分应用商店对「应用内自更新/直接安装 APK」有单独政策。本实现为**非静默、非强制**：必须用户手动检查更新 → 确认下载 → 系统安装器确认；提交前需在平台隐私/权限说明中填写 REQUEST_INSTALL_PACKAGES 用途，并确认平台是否允许自更新。若平台不允许，可退回「仅跳 Release 页手动下载」路径。
- 权限总数由 5 项增至 6 项：POST_NOTIFICATIONS / RECEIVE_BOOT_COMPLETED / VIBRATE / INTERNET / ACCESS_NETWORK_STATE / REQUEST_INSTALL_PACKAGES；仍无存储/位置/通讯录/麦克风/日历。

### 17.3 不透明弹窗

- `bg_dialog.xml` / `bg_sheet_oppo.xml` 改为 `dialog_surface` 纯色底（浅色 `#FFFFFF`、深色 `#FF182A30`），不再使用半透明玻璃渐变；OppoDialog / OppoSheet / OppoTimePicker / 更新确认 / 下载进度统一不透明，避免阅读时透出下层内容。
- 下载进度弹窗不可点外部关闭，提供「取消下载」；安装进度由系统安装器展示。

### 17.4 隐私与数据

- 联网新增下载域名：`api.github.com`（查询版本）与 `github.com` / `*.githubusercontent.com`（下载 APK）；仅下载公开安装包，不上传学习记录、昵称或设备标识；APK 仅缓存在应用私有 `cache/update`，安装后可清理。
- 不新增存储权限；不静默安装；不静默更新；不修改学习数据与词库。

### 17.5 本构建事实与待验证

- 本构建（已发布）：`dist/ciya-1.9.1.apk`，656,063 字节，versionCode 12 / versionName 1.9.1，签名 v1+v2+v3；**2026-12-08 已发布**（tag `v1.9.1`）；SHA-256 `488551DBB79331F5D6A86B37D940DE509767515707C9F97CE3894C9353265662`。
- 待真机验证：ColorOS 15/16/17 上未知来源设置跳转与返回重试、系统安装器调起/覆盖安装、下载中断/取消/校验失败路径、弱网与大文件、后台下载被查杀。
- 待商店确认：自更新政策、REQUEST_INSTALL_PACKAGES 说明是否接受，以及是否要求改为「仅跳 Release 页手动下载」。

## 18. v1.9.2 逐句翻译改版、森林重绘、正式书面隐私政策与 Android 6 兼容（2026-12-08，已发布；历史版本）

### 18.1 正式书面隐私政策

- App 内 `privacy_body` 与 [docs/privacy-policy.html](privacy-policy.html) 统一为正式书面结构：引言、适用范围、处理原则、本地保存的信息、联网功能与第三方服务、权限说明、数据安全、保存期限与删除、未成年人保护、政策更新、联系我们、生效日期；版本 1.9.2，更新/生效日期 2026-12-08。
- 权限披露 6 项（含 `REQUEST_INSTALL_PACKAGES`）；联网披露三项功能 + 应用内更新下载（api.github.com、github.com / *.githubusercontent.com）；明确不收集设备标识/位置/通讯录/相册/麦克风/剪贴板/账号信息、无广告/统计/推送 SDK、无服务器端数据副本、本地数据删除方式。
- 上架时建议使用该公网静态页作为隐私政策链接；App 内「查看完整隐私政策」与关于页同源，内容一致。

### 18.2 更新弹窗精简

- 检查更新弹窗的 Release 说明去除 Markdown 标记（`#` / `*` / 反引号）、合并多余空行并限制 180 字符，避免超长文本。
- 「安全与隐私更新」确认弹窗文案精简为 5 条要点（本地优先 / 联网与第三方 / 6 项权限 / 应用内更新校验 / 安全加固），弹窗仍不可取消、需同意后继续。

### 18.3 Android 6 下载兼容

- 更新包下载读取大小由 `getContentLengthLong()`（API 24+）改为 `getContentLength()`（API 23 可用），修复 Android 6.0 上可能出现的异常；SHA-256 / 100MB / 重定向白名单校验不变。

### 18.4 考研英语二逐句翻译与森林视觉重绘

- 考研英语二：v1.9.2 起由「整篇阅读 + 理解题」改为 68 篇阅读按句切分、首版合计 **1,284 句**的逐句中文翻译四选一（v1.9.3 修复 2019 区间切分/截断后最终为 1,281 句）；每句 4 个选项，选择后即时判对错并标出正确项，显示「第 n/N 句」与本篇得分，支持下一句 / 查看本篇结果 / 下一篇；句中点击英文单词可查释义与发音（本地词书优先，未收录走有道在线释义）；修复切分问题，避免句子被截断或两句合并（1,281 句）。
- 数据：新增只读资源 `assets/exam_sentences.json`（v1.9.2 首版 68 篇 / 1,284 句，878,120 字节；v1.9.3 最终 1,281 句 / 877,688 字节），不写 SharedPreferences；原 `exam2.json` 保留为历史资源。
- 森林：首页词汇森林视觉重绘（分层山丘、晨雾、太阳/月光、远/中/近三层森林、主树、小径、花、萤火；深色模式夜空；幼苗态放大展示；已做深色/多树状态截图验证）；静态风景烘焙 Bitmap，仅主树冠/草叶/光点动态。
- 截图说明：`dist/screenshots/13-exam.png` 为 v1.9.1 阅读界面（历史）；逐句翻译界面已有 `14-exam-sentence.png`，森林重绘与更新确认分别为 `15-forest.png`、`16-update-notice.png`。

### 18.5 构建与数据

- 本构建（已发布）：`dist/ciya-1.9.2.apk`，926,554 字节，versionCode 13 / versionName 1.9.2，签名 v1+v2+v3；SHA-256 `2E49DD3731EF514BD71F0A761490EAE619757E23B968736FE47D9501B2841707`；**2026-12-08 已发布**（tag `v1.9.2`）。
- 未改权限列表（仍 6 项）、SharedPreferences 结构与词库/词书；新增只读资源 `assets/exam_sentences.json`（首版 1,284 句）；v1.9.1 → v1.9.2 覆盖安装保留学习数据。
- 待真机：Android 6.0 应用内更新下载/安装、ColorOS 更新弹窗与正式书面隐私页显示。
- 待商店确认：正式书面隐私政策链接、自更新政策与权限说明。

## 19. v1.9.3 2019 区间切分修复（最终逐句，2026-12-08，已发布；历史版本）

- **修复**：修复 2019 区间逐句切分/截断问题，避免句子被截断或两句合并；逐句翻译最终为 **68 篇 / 1,281 句**（v1.9.2 首版 1,284 句）。
- **数据**：只读 `assets/exam_sentences.json` 更新为 68 篇 / 1,281 句、877,688 字节；不改 SharedPreferences 结构、权限列表（仍 6 项）与词库/词书；原 `exam2.json` 保留为历史资源。
- **继承**：v1.9.2 的森林视觉重绘、正式书面隐私政策、弹窗不透明/更新弹窗精简、Android 6 下载兼容与应用内更新保持不变。
- **本构建（已发布）**：`dist/ciya-1.9.3.apk`，926,554 字节，versionCode 14 / versionName 1.9.3，签名 v1+v2+v3；SHA-256 `D29872349A776D113E91EE01AE5E43FA7A3F4146773E9DAA065CB2B8B433F74E`；**2026-12-08 已发布**（tag `v1.9.3`）。
- **截图**：逐句翻译可用 `dist/screenshots/14-exam-sentence.png`，森林重绘可用 `15-forest.png`，更新确认可用 `16-update-notice.png`。
- **待真机/QA**：2019 区间逐句无截断/两句合并；v1.9.2 → v1.9.3 覆盖安装数据保留；Android 6 下载兼容继承验证。

## 20. v1.9.4 年份弹层滚动修复与隐私细化（2026-12-08，已发布；OPPO 稳定版）

- **年份弹层**：修复考研英语二年份选择弹层，可滚动到 2022–2026（含最早/最新年份），避免早期年份不可选；年份/Text 选择仍使用 OPPO 风格底部 Sheet。
- **隐私细化**：隐私政策与 App `privacy_body` 同步细化：①联网触发条件（在线真人发音/点开单词自动发音时的自动请求、真题查词、检查更新）；②系统 TTS 为设备本地朗读、不向本应用上传内容，具体受语音引擎提供方政策约束；③联网请求会向服务方传输 IP 地址、请求时间及必要 User-Agent/查询内容，有道/GitHub 可能位于中国境外；④新增访客模式条款（不保存学习数据、不联网、仅浏览本地内容）。
- **数据**：未改 SharedPreferences 结构、权限列表、词库与逐句数据（仍 68 篇 / 1,281 句）；versionCode 15，v1.9.3 → v1.9.4 覆盖安装保留学习数据（待 QA）。
- **本构建**：`dist/ciya-1.9.4.apk`，926,554 字节，versionCode 15 / versionName 1.9.4，签名 v1+v2+v3；SHA-256 `C8A9C0B2DB5CE97B6768F63572F722E245DDE61E4B8D024094041A033BA81119`；**已于 2026-12-08 发布（Latest）**。
- **截图**：逐句翻译 `14-exam-sentence.png`、森林 `15-forest.png`、更新确认 `16-update-notice.png` 可继续使用；年份弹层滚动修复可补截 `2022/2026` 年份列表。
- **待真机/QA**：年份弹层滚动到 2022–2026、隐私页/更新弹窗文案与 App 内一致、v1.9.3 → v1.9.4 覆盖安装数据保留。

