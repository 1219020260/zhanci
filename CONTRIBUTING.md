# 贡献指南

感谢你关注**斩词（ZhanCi）**。这是一个**完全离线**的 Android 背单词应用：没有网络权限、没有广告、没有第三方 SDK，所有学习数据只保存在本机。

我们欢迎这些方向的贡献：

- Bug 修复与兼容性改进（尤其 OPPO / ColorOS 真机问题）
- 完全离线的体验改进：复习算法、无障碍、动效、大屏适配
- 词库 / 转录数据修正（错词、释义、词性、页码）
- 文档、CI 与仓库治理

## 行为约定

- 一个 PR 只做一件事；不要顺手重排、格式化无关文件。
- 不要在 issue / PR / 提交信息中粘贴 keystore、密码、手写原图或任何个人信息。
- 就事论事；偏离「完全离线」定位的改动（联网、账号、广告、统计 SDK）维护者会拒绝。
- 安全问题**不要**公开提交，见 [SECURITY.md](SECURITY.md)。

## 构建

项目**不使用 Gradle**：⟨BT⟩build.ps1⟨BT⟩ 手工完成 aapt2 → javac → d8 → zipalign → apksigner，因此构建依赖 Windows 工具链（CI 只做数据校验，不构建 APK）。

### 环境要求（Windows）

- Windows 10/11 + PowerShell 7
- JDK 17（本地放置于 ⟨BT⟩.toolchain/jdk-17*⟨BT⟩，或自行指定）
- Android SDK：platform 35 + build-tools 35.0.0（本地放置于 ⟨BT⟩.toolchain/sdk⟨BT⟩）
- Python 3（构建辅助脚本 ⟨BT⟩tools/add_dex.py⟨BT⟩ 使用）

仓库**不包含**工具链与签名密钥，请自备。首次构建示例（密码只通过环境变量传入，不要写进文件）：

⟨BT⟩⟨BT⟩⟨BT⟩powershell
$env:JAVA_HOME = (Get-ChildItem .\.toolchain -Directory -Filter 'jdk-17*').FullName
$env:ANDROID_HOME = "$PWD\.toolchain\sdk"
$env:ANDROID_SDK_ROOT = $env:ANDROID_HOME
$env:ZHANCI_KS_PASS = '本地密钥密码'
$sb = [scriptblock]::Create((Get-Content -Raw .\build.ps1))
& $sb
⟨BT⟩⟨BT⟩⟨BT⟩

产物输出到 ⟨BT⟩dist/zhanci-<version>.apk⟨BT⟩。更完整的构建/升级说明见 [README.md](README.md) 与 [docs/UPDATE.md](docs/UPDATE.md)。

> **签名密钥是底线**：版本更新必须使用同一把密钥，否则已安装用户无法覆盖升级。本地密钥保存在 ⟨BT⟩.toolchain/keystore/zhanci.jks⟨BT⟩（已加入 ⟨BT⟩.gitignore⟨BT⟩），请离线备份；**永远不要提交到仓库或粘贴到 issue/PR**。

### 提交前自检（所有平台）

⟨BT⟩⟨BT⟩⟨BT⟩bash
python .github/scripts/validate_repo.py
⟨BT⟩⟨BT⟩⟨BT⟩

脚本会检查：所有被跟踪 JSON 可解析；⟨BT⟩content/final/deck.json⟨BT⟩、⟨BT⟩app/src/main/assets/deck.json⟨BT⟩（以及入仓后的 ⟨BT⟩content/workbook/deck.json⟨BT⟩）的结构与词条数；隐私政策页存在；README 相对链接有效；仓库中没有 keystore、私钥、手写原图或本地私有目录。CI 用同一脚本执行。

## 词库与数据规则

词库是本项目最重要的资产。修改前请先读 [content/SCHEMA.md](content/SCHEMA.md)（手写笔记转录规范）。

### 数据流水线

⟨BT⟩⟨BT⟩⟨BT⟩text
单词/（32 页手写原图，私有，已忽略）
  → content/raw/            转录结果（保留页码、置信度）
  → content/curate/         短语精选
  → content/enrich/         音标、例句、中文翻译、emoji
  → content/final/deck.json 最终词库（构建时复制为 assets/deck.json）
⟨BT⟩⟨BT⟩⟨BT⟩

### 硬性规则

- **手写原图绝对不入库**：⟨BT⟩单词/⟨BT⟩、⟨BT⟩work/⟨BT⟩（原图切片与中间产物）已在 ⟨BT⟩.gitignore⟨BT⟩ 中忽略。仓库只保留转录后的 JSON。
- 所有 JSON 使用 **UTF-8**、标准 JSON（不允许注释、尾逗号）。
- ⟨BT⟩content/final/deck.json⟨BT⟩ 顶层字段：⟨BT⟩id⟨BT⟩、⟨BT⟩name⟨BT⟩、⟨BT⟩subtitle⟨BT⟩、⟨BT⟩emoji⟨BT⟩、⟨BT⟩note⟨BT⟩、⟨BT⟩words⟨BT⟩；每条词条至少包含非空 ⟨BT⟩term⟨BT⟩（英文，小写，专有名词除外）、⟨BT⟩meaning⟨BT⟩（中文释义，多义项用 ⟨BT⟩；⟨BT⟩ 分隔）、⟨BT⟩page⟨BT⟩（1–32 原稿页码）、⟨BT⟩kind⟨BT⟩（⟨BT⟩word⟨BT⟩ 或 ⟨BT⟩phrase⟨BT⟩）。
- 第二词书 ⟨BT⟩content/workbook/deck.json⟨BT⟩：⟨BT⟩id/name/subtitle/emoji/source/words⟨BT⟩，每条含 ⟨BT⟩term⟨BT⟩、⟨BT⟩pos⟨BT⟩、⟨BT⟩meaning⟨BT⟩、⟨BT⟩page⟨BT⟩（1–37）、⟨BT⟩lesson⟨BT⟩。
- 保留原稿页码，便于对照与纠错；不确定的转录用 ⟨BT⟩confidence⟨BT⟩ 标记，不要编造。
- 校验脚本设有词条数下限（最终词库 ≥ 900，第二词书 ≥ 2800）；确需合并/删除词条时，请在同一次提交中调整脚本下限并说明原因。

### 新增词书

新增词书需要同时改 App 的加载逻辑与构建脚本（由维护者负责）。贡献数据时请先在 issue 中说明来源、规模与字段结构，再提交 ⟨BT⟩content/<id>/deck.json⟨BT⟩ 与纯数据 PR。

## 提交与 PR

- 从 ⟨BT⟩main⟨BT⟩ 拉分支：⟨BT⟩fix/xxx⟨BT⟩、⟨BT⟩feat/xxx⟨BT⟩、⟨BT⟩content/xxx⟨BT⟩、⟨BT⟩docs/xxx⟨BT⟩。
- 提交信息遵循 Conventional Commits（type 用英文，描述可用中文）：
  - ⟨BT⟩fix(spelling): 修复拼写页重复判分⟨BT⟩
  - ⟨BT⟩content: 修正 P12 三条释义⟨BT⟩
  - ⟨BT⟩docs: 补充贡献指南与安全策略⟨BT⟩
- 涉及 UI/交互的改动请附真机或模拟器截图/录屏；词库改动请附校验脚本输出。
- 不要向 ⟨BT⟩main⟨BT⟩ 强推（force push）、不要 rebase 已合并提交、不要修改 tag/Release/签名/版本号。

## 版本、签名与发版（仅维护者）

- 版本号与 ⟨BT⟩versionCode⟨BT⟩ 只在维护者发版时修改（⟨BT⟩build.ps1⟨BT⟩），普通 PR 不要改。
- 用户可见变更同步写入 [CHANGELOG.md](CHANGELOG.md)；tag 与 GitHub Release 由维护者创建，签名密钥保持不变。
- 发布检查清单与仓库治理说明见 [docs/GITHUB.md](docs/GITHUB.md)。

## 目录速览

⟨BT⟩⟨BT⟩⟨BT⟩text
app/                Android 工程（Java + XML，无 Gradle）
build.ps1           手工构建脚本（Windows）
content/            词库转录、精选、补充、最终数据
docs/               隐私政策静态页（GitHub Pages）、OPPO 适配、更新策略、仓库治理
dist/               安装包、图标、截图
.github/            CI 校验、issue / PR 模板
⟨BT⟩⟨BT⟩⟨BT⟩
