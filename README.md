# 词芽 WordSprout · 小米澎湃OS 版（Beta）

> **你当前在 HyperOS 分支。** 普通 OPPO/一加/realme 手机请使用 **OPPO/ColorOS 稳定版 v1.9.4**：  
> https://github.com/1219020260/zhanci/releases/tag/v1.9.4

本分支是词芽的 **小米/Redmi/POCO 澎湃OS（HyperOS）版**，包含大屏 / 折叠屏 / 键鼠 / PiP 等 HyperOS 适配能力。与 OPPO 版**同包名、同签名、同 versionCode 15**，可直接覆盖安装切换，学习数据保留；两版不能同时安装。

| 设备 | 推荐 | 下载 |
| --- | --- | --- |
| 小米 / Redmi / POCO 平板、折叠屏（HyperOS / MIUI） | **v1.9.4-hyperos Beta** | [APK](https://github.com/1219020260/zhanci/releases/download/v1.9.4-hyperos/ciya-1.9.4-hyperos.apk) · [Release](https://github.com/1219020260/zhanci/releases/tag/v1.9.4-hyperos) |
| OPPO / 一加 / realme、其他 Android 6.0+ | v1.9.4 稳定版 | [Releases](https://github.com/1219020260/zhanci/releases/tag/v1.9.4) |

## 本版包含

- 大屏 600/840dp 断点、侧栏与双列首页；
- 折叠屏悬停 / 折痕避让；
- 键盘快捷键与鼠标悬停；
- PiP 单词浮窗、媒体播控；
- 2×2 / 4×2 / 4×4 小部件、monochrome 图标与快捷方式；
- 英文默认 + `values-zh` 中文；
- 与 OPPO v1.9.4 同源的逐句翻译（68 篇 / 1,281 句）、词汇森林、正式书面隐私、应用内更新。

## 注意

- **Beta**：折叠/平板/键鼠/PiP/播控/多尺寸小部件仍待真机验证；不稳定时请覆盖回 OPPO 稳定版。
- 同包名/签名/versionCode 15，可直接覆盖切换；换版前建议导出备份，**不要卸载**。
- 版别更新已隔离：本版 App 内检查更新只认 `-hyperos` Release，不会串到 OPPO 版。
- 详细差异与切换规则：[docs/EDITIONS.md](https://github.com/1219020260/zhanci/blob/main/docs/EDITIONS.md)。

## 构建

```powershell
$env:JAVA_HOME=...   # JDK 17
$env:ANDROID_HOME=... # Android SDK
$env:ZHANCI_KS_PASS=... # keystore 密码，仅本地环境变量
.\build.ps1
```

产物：`dist/ciya-1.9.4-hyperos.apk`（versionCode 15 / versionName 1.9.4-hyperos，正式证书）。
