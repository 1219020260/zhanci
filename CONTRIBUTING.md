# 贡献指南

感谢你关注**词芽（ZhanCi）**。这是一个**核心离线 + 可选联网**的 Android 背单词应用：核心词库与学习数据保存在本机；联网只用于可选的在线真人发音与检查更新。没有广告、没有第三方广告 SDK。

我们欢迎这些方向的贡献：

- Bug 修复与兼容性改进（尤其 OPPO / ColorOS 真机问题）
- 核心离线的体验改进：复习算法、无障碍、动效、大屏适配
- 词库 / 转录数据修正（错词、释义、词性、页码）
- 文档、CI 与仓库治理

## 行为约定

- 一个 PR 只做一件事；不要顺手重排、格式化无关文件。
- 不要在 issue / PR / 提交信息中粘贴 keystore、密码、手写原图或任何个人信息。
- 就事论事；未经隐私评估的联网/账号/广告/统计 SDK 改动维护者会拒绝；现有在线发音/更新检查已单独评估。
- 安全问题**不要**公开提交，见 [SECURITY.md](SECURITY.md)。

## 构建

项目**不使用 Gradle**：`build.ps1` 手工完成 aapt2 → javac → d8 → zipalign → apksigner，因此构建依赖 Windows 工具链（CI 只做数据校验，不构建 APK）。

### 环境要求（Windows）

- Windows 10/11 + PowerShell 7
- JDK 17（本地放置于 `.toolchain/jdk-17*`，或自行指定）
- Android SDK：platform 35 + build-tools 35.0.0（本地放置于 `.toolchain/sdk`）
- Python 3（构建辅助脚本 `tools/add_dex.py` 使用）

仓库**不包含**工具链与签名密钥，请自备。首次构建示例（密码只通过环境变量传入，不要写进文件）：

```powershell
$env:JAVA_HOME = (Get-ChildItem .\.toolchain -Directory -Filter 'jdk-17*').FullName
$env:ANDROID_HOME = "$PWD\.toolchain\sdk"
$env:ANDROID_SDK_ROOT = $env:ANDROID_HOME
$env:ZHANCI_KS_PASS = '本地密钥密码'
$sb = [scriptblock]::Create((Get-Content -Raw .\build.ps1))
& $sb
```

产物输出到 `dist/zhanci-<version>.apk`。更完整的构建/升级说明见 [README.md](README.md) 与 [docs/UPDATE.md](docs/UPDATE.md)。

> **签名密钥是底线**：版本更新必须使用同一把密钥，否则已安装用户无法覆盖升级。本地密钥保存在 `.toolchain/keystore/zhanci.jks`（已加入 `.gitignore`），请离线备份；**永远不要提交到仓库或粘贴到 issue/PR**。

### 提交前自检（所有平台）

```bash
python .github/scripts/validate_repo.py
```

脚本会检查：所有被跟踪 JSON 可解析；`content/final/deck.json`、`app/src/main/assets/deck.json`（以及入仓后的 `content/workbook/deck.json`）的结构与词条数；隐私政策页存在；README 相对链接有效；仓库中没有 keystore、私钥、手写原图或本地私有目录。CI 用同一脚本执行。

## 词库与数据规则

词库是本项目最重要的资产。修改前请先读 [content/SCHEMA.md](content/SCHEMA.md)（手写笔记转录规范）。

### 数据流水线

```text
单词/（32 页手写原图，私有，已忽略）
  → content/raw/            转录结果（保留页码、置信度）
  → content/curate/         短语精选
  → content/enrich/         音标、例句、中文翻译、emoji
  → content/final/deck.json 最终词库（构建时复制为 assets/deck.json）
```

### 硬性规则

- **手写原图绝对不入库**：`单词/`、`work/`（原图切片与中间产物）已在 `.gitignore` 中忽略。仓库只保留转录后的 JSON。
- 所有 JSON 使用 **UTF-8**、标准 JSON（不允许注释、尾逗号）。
- `content/final/deck.json` 顶层字段：`id`、`name`、`subtitle`、`emoji`、`note`、`words`；每条词条至少包含非空 `term`（英文，小写，专有名词除外）、`meaning`（中文释义，多义项用 `；` 分隔）、`page`（1–32 原稿页码）、`kind`（`word` 或 `phrase`）。
- 第二词书 `content/workbook/deck.json`：`id/name/subtitle/emoji/source/words`，每条含 `term`、`pos`、`meaning`、`page`（1–37）、`lesson`。
- 保留原稿页码，便于对照与纠错；不确定的转录用 `confidence` 标记，不要编造。
- 校验脚本设有词条数下限（最终词库 ≥ 900，第二词书 ≥ 2800）；确需合并/删除词条时，请在同一次提交中调整脚本下限并说明原因。

### 新增词书

新增词书需要同时改 App 的加载逻辑与构建脚本（由维护者负责）。贡献数据时请先在 issue 中说明来源、规模与字段结构，再提交 `content/<id>/deck.json` 与纯数据 PR。

## 提交与 PR

- 从 `main` 拉分支：`fix/xxx`、`feat/xxx`、`content/xxx`、`docs/xxx`。
- 提交信息遵循 Conventional Commits（type 用英文，描述可用中文）：
  - `fix(spelling): 修复拼写页重复判分`
  - `content: 修正 P12 三条释义`
  - `docs: 补充贡献指南与安全策略`
- 涉及 UI/交互的改动请附真机或模拟器截图/录屏；词库改动请附校验脚本输出。
- 不要向 `main` 强推（force push）、不要 rebase 已合并提交、不要修改 tag/Release/签名/版本号。

## 版本、签名与发版（仅维护者）

- 版本号与 `versionCode` 只在维护者发版时修改（`build.ps1`），普通 PR 不要改。
- 用户可见变更同步写入 [CHANGELOG.md](CHANGELOG.md)；tag 与 GitHub Release 由维护者创建，签名密钥保持不变。
- 发布检查清单与仓库治理说明见 [docs/GITHUB.md](docs/GITHUB.md)。

## 目录速览

```text
app/                Android 工程（Java + XML，无 Gradle）
build.ps1           手工构建脚本（Windows）
content/            词库转录、精选、补充、最终数据
docs/               隐私政策静态页（GitHub Pages）、OPPO 适配、更新策略、仓库治理
dist/               安装包、图标、截图
.github/            CI 校验、issue / PR 模板
```