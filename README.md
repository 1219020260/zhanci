# 词芽 WordSprout · 统一版（OPPO / 小米双品牌自适应）

> **v1.10.0 起，OPPO/ColorOS 版与小米澎湃OS 版合并为一个安装包。**
> 同一个 APK 启动时识别厂商与 ROM，自动启用对应的系统适配；不再需要按品牌选包。

- 版本：**1.10.0（versionCode 16）**，包名 `com.zhanci.app`，targetSdk 35 / minSdk 23
- 同包名、同签名可**直接覆盖** v1.9.4 与 v1.9.4-hyperos，学习数据保留；不要卸载
- 产物：`dist/ciya-1.10.0.apk`（正式证书）；本地预览包为临时密钥，仅供验收
- 文档：[双版本合并说明](docs/EDITIONS.md) ｜ [澎湃OS 适配](docs/HyperOS大屏兼容性适配.md) ｜ [大屏验收清单](docs/HyperOS大屏验收清单.md) ｜ [更新策略](docs/UPDATE.md)

## 品牌自适应

| 设备 / ROM | 运行时启用的适配 |
| --- | --- |
| 小米 / Redmi / POCO（HyperOS / MIUI） | 折叠悬停与折痕避让（`Settings.Global.display_features`，官方 pId=2046 无 AndroidX 方案）、HyperOS 省电策略引导、大屏断点 / 侧栏 / 双列、键鼠、PiP、播控、多尺寸小部件 |
| OPPO / 一加 / realme（ColorOS / realme UI / OxygenOS） | ColorOS 后台耗电管理引导、ITGSA `TRIM/KILL` 内存回调、通知规范；同样具备大屏断点 / 键鼠 / PiP / 播控 / 小部件 |
| 其他 Android 6.0+ | 通用断点、限宽居中、深色、字号缩放、无障碍；品牌提示使用通用文案 |

识别只读取 `Build` 与系统属性（`ro.mi.os.version.name`、`ro.miui.ui.version.name`、`ro.build.version.opporom` 等），不申请权限、不上传信息。识别结果展示在「我的」页脚与「关于」弹窗，并给出该品牌的后台保活路径。

## 本版包含

- **主线功能全量保留**：选词 / 拼写 / 翻译 / SRS 复习、考研英语二 68 篇真题与 1,281 句逐句翻译、词汇森林、每日目标、数据备份、正式书面隐私、每次更新确认、应用内下载安装更新。
- **大屏**：600 / 840dp 断点（按当前窗口，不按屏幕）、≥840dp 侧边导航、内容限宽居中（720 / 880dp）、首页左右双列。
- **折叠**：HyperOS 半折 TableTop / Book 识别，内容与操作分置折痕两侧；读不到 `display_features` 时降级为普通单栏。
- **键鼠**：悬停 / 聚焦反馈、非触屏初始焦点、右键激活、`Ctrl/Alt+1–4` 切 tab、`1–4` 选选项、`Enter` 主操作。
- **Level 1**：PiP 单词浮窗（8 秒轮播待复习词）、标准 `MediaSession` 播控（耳机/播控中心上一词/下一词）、系统字体缩放、TalkBack/自动填充、中英双语。
- **桌面**：小部件 2×2 / 4×2 / 4×4、monochrome 图标、长按图标 3 个快捷方式。
- **视觉 / 语言**：品牌绿与渐变按 WCAG 2.1 AA 校色；默认英文、中文 `values-zh`，其他语言回落英文；字号 200% 不裁切。

## 应用内更新

- 统一包同时接受正式 tag（`vX.Y.Z`）与历史版别 tag（`vX.Y.Z-hyperos`），取版本最高者；同版本优先正式 tag。
- 因此旧的小米版用户能直接收到 v1.10.0 统一包；统一包用户不会被 `-hyperos` 旧包串版。
- 下载与安装前仍校验 SHA-256、包名、versionCode 递增、签名证书一致，任一失败阻止安装。

## 注意

- **Beta 边界**：折叠 / 平板 / 键鼠 / PiP / 播控 / 多尺寸小部件仍待真机验证；遇到问题可覆盖回 v1.9.4 稳定版（同签名）。
- 换版或重装前建议在「我的 → 数据备份」导出 JSON，**不要卸载**。
- 早期小米预览包使用临时签名，与正式包不能互相覆盖：需导出数据 → 卸载 → 安装 → 导入。
- 车机、手写笔压感、跨应用拖放接收、Activity Embedding / 平行视窗按不适用处理；应用接力 / 小米妙播 / 相机引擎 / 通行密钥 / 小米账号 / 超级岛等厂商能力需 SDK 与资质，不接入、不宣称。

## 构建

```powershell
$env:JAVA_HOME = (Get-ChildItem .\.toolchain -Directory -Filter 'jdk-17*').FullName
$env:ANDROID_HOME = "$PWD\.toolchain\sdk"
$env:ZHANCI_KS_PASS = 'key 密码，仅本地环境变量'
$env:PYTHON = 'C:\Python311\python.exe'
& ([scriptblock]::Create((Get-Content -Raw .\build.ps1)))
```

无 Gradle：`aapt2 → javac → d8 → zipalign → apksigner`，产物 `dist/ciya-1.10.0.apk`。
