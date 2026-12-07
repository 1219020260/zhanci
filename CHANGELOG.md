# 更新日志

记录斩词（ZhanCi）的可见变更。格式参考 [Keep a Changelog](https://keepachangelog.com/zh-CN/1.1.0/)，
版本号遵循 [语义化版本](https://semver.org/lang/zh-CN/)。

Android 的 `versionCode` 单调递增，且必须使用**同一把签名密钥**发布，否则已安装用户无法覆盖升级。历史版本可从
[Releases](https://github.com/1219020260/zhanci/releases) 下载。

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

- [Unreleased]: https://github.com/1219020260/zhanci/compare/v1.4.0...HEAD
- [1.4.0]: https://github.com/1219020260/zhanci/compare/v1.2.0...v1.4.0
- [1.2.0]: https://github.com/1219020260/zhanci/compare/v1.1.0...v1.2.0
- [1.1.0]: https://github.com/1219020260/zhanci/releases/tag/v1.1.0
- [1.0.0]: https://github.com/1219020260/zhanci
