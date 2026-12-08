# 发行形态：双版合并为统一包（v1.10.0）

## 一、结论

自 **v1.10.0 / versionCode 16** 起，词芽不再发布「OPPO/ColorOS 版」与「小米澎湃OS 版」两个安装包，改为**一个 APK**：

- 包名不变：`com.zhanci.app`
- 签名不变：正式密钥（v1 + v2 + v3）
- 数据目录不变：SharedPreferences 中的学习进度、打卡、设置、词书状态原样保留
- 启动时通过 `util/DeviceBrand` 识别厂商与 ROM，按品牌启用对应能力

## 二、品牌识别与适配矩阵

| 识别结果 | 判定依据 | 启用能力 |
| --- | --- | --- |
| 小米 / Redmi / POCO（HyperOS / MIUI） | `Build.MANUFACTURER/BRAND`、`ro.mi.os.version.name`、`ro.miui.ui.version.name` | 折叠悬停与折痕避让（`display_features`）、HyperOS 省电策略提示、大屏断点/侧栏/双列、键鼠、PiP、播控、2×2/4×2/4×4 小部件 |
| OPPO / 一加 / realme | `Build.*`、`ro.build.version.opporom`、`ro.build.version.oplusrom`、`ro.coloros.version` | ColorOS/realme UI 后台耗电提示、ITGSA `TRIM/KILL` 内存回调、通知规范；大屏/键鼠/PiP/播控同样可用 |
| 其他 Android 6.0+ | 以上均不匹配 | 通用断点、限宽、深色、字号、无障碍；品牌提示用通用文案 |

- 品牌识别只读 `Build` 与系统属性，不申请权限、不上传。
- 识别结果展示在「我的」页脚与「关于」弹窗，并附带该品牌的后台保活路径。
- 折叠监听仅在小米设备注册；其他品牌读到空 `display_features` 时即降级为普通单栏。

## 三、覆盖安装与迁移

| 起点 | 目标 | 是否可直接覆盖 | 说明 |
| --- | --- | --- | --- |
| v1.9.4（OPPO 正式） | v1.10.0 | 是 | 同包名/同签名，versionCode 16 > 15 |
| v1.9.4-hyperos（Beta，正式签名） | v1.10.0 | 是 | 同上；数据保留 |
| 早期小米预览包（临时签名） | v1.10.0 | 否 | 需导出数据 → 卸载 → 安装 → 导入 |
| v1.10.0 | v1.9.4 / v1.9.4-hyperos | 否 | 系统拒绝 versionCode 降级；需卸载 |

换版前建议「我的 → 数据备份」导出 JSON，**不要卸载**。

## 四、应用内更新通道

- 统一包同时接受正式 tag（`vX.Y.Z`）与历史版别 tag（`vX.Y.Z-hyperos`），按语义版本取最高；同版本优先正式 tag。
- 旧小米版用户（1.9.4-hyperos）能收到 v1.10.0；统一包用户不会被旧的 `-hyperos` 包串版。
- 下载与安装前仍校验 SHA-256、包名、versionCode 递增、签名证书一致，任一失败阻止安装。

## 五、已知限制

- 折叠 / 平板 / 键鼠 / PiP / 播控 / 多尺寸小部件仍待真机验证，当前按 Beta 口径发布。
- 品牌识别是启发式：极少数改写厂商字段的机器会落到「其他品牌」，此时仅失去品牌专属提示，不影响功能。
- 车机、手写笔压感、跨应用拖放接收、Activity Embedding / 平行视窗按不适用处理。
- 应用接力 / 小米妙播 / 相机引擎 / 通行密钥 / 小米账号 / 超级岛需厂商 SDK 与企业资质，**不接入、不宣称**。
