# 词芽双版本：OPPO/ColorOS 版 与 小米澎湃OS 大屏版

词芽提供两个安装包，**同包名 `com.zhanci.app`、同签名、同 versionCode 15**，学习数据格式相同，可直接覆盖安装切换，学习数据保留。两版不能同时安装。

## 一、选择版本

| 设备 / 系统 | 推荐版本 | 版本标识 | 下载 |
| --- | --- | --- | --- |
| OPPO / 一加 / realme（ColorOS / realme UI / OxygenOS），普通屏或大屏 | **OPPO/ColorOS 版（稳定）** | 1.9.4 / vc15 | [v1.9.4 Release](https://github.com/1219020260/zhanci/releases/tag/v1.9.4) |
| 小米 / Redmi / POCO 平板、折叠屏（HyperOS / MIUI） | **HyperOS 大屏版（Beta）** | 1.9.4-hyperos / vc15 | [v1.9.4-hyperos Release](https://github.com/1219020260/zhanci/releases/tag/v1.9.4-hyperos) |
| 小米 / Redmi / POCO 直板手机（普通屏） | 推荐 OPPO 版；需要大屏特性（PiP/播控/多尺寸小部件/键鼠）再选大屏版 | 二选一 | 见上 |
| 其他 Android 6.0+ 手机 | OPPO 版 | 1.9.4 / vc15 | 见上 |

## 二、两版差异

- **共同**：逐句翻译（68 篇 / 1,281 句）、词汇森林、选词/拼写/翻译/SRS、桌面组件、每日提醒、应用内更新、正式书面隐私与更新确认。
- **OPPO/ColorOS 版**：ColorOS 17 流体视觉、OPPO 通知规范、稳定版；默认中文。
- **HyperOS 大屏版（Beta）**：600/840dp 断点、侧栏与双列首页、折叠悬停/折痕避让、键鼠快捷键、PiP 单词浮窗、媒体播控、2×2/4×2/4×4 小部件、monochrome 图标/快捷方式、英文默认 + values-zh；折叠/平板/键鼠/PiP/播控/小部件尚未完成真机验证，仅作 Beta。

## 三、覆盖安装与数据

- 两版同签名、同 versionCode，可互相覆盖安装，SharedPreferences 保留。
- 同一 App 版本可直接换版；目标包 versionCode 更低时系统拒绝降级，需先导出数据 → 卸载 → 安装 → 导入。
- 早期小米预览包使用临时签名，与正式包不能覆盖；需先导出 → 卸载 → 安装正式版 → 导入。
- 换版前建议在「我的 → 数据备份」导出 JSON；不要在未备份时卸载。

## 四、分支与发布

- `main`：OPPO/ColorOS 稳定版；正式 Release 为 Latest。
- `feature/hyperos-large-screen`：HyperOS 大屏版；发布为 **Pre-release（Beta）**，资产名 `ciya-*-hyperos.apk`，tag 以 `-hyperos` 结尾。
- 两版 App 内检查更新按 edition 过滤：OPPO 版只认正式 tag，HyperOS 版只认 `-hyperos` tag/资产，互不串版。
- 只允许 `main → feature/hyperos-large-screen` 单向同步，避免两套内容分叉。

## 五、已知限制

- HyperOS Beta 尚未完成真机折叠/平板/键鼠/PiP/播控/小部件验证；遇到问题可覆盖回 OPPO 版。
- 其他品牌 Android 6.0+ 设备均可安装 OPPO 版；HyperOS 版也可安装，但不保证大屏特性。
- 内容与学习数据同源；译文为练习参考，真题文本权益归原权利人。
