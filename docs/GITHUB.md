# GitHub 仓库维护手册

> 面向仓库维护者。记录仓库设置、GitHub Pages、CI、发布规则与安全审计结论，避免配置只存在某个人的本地环境里。
> 本文档由仓库治理维护，不包含 App 功能说明（见 [README.md](../README.md)）。

## 一、仓库与 About 信息

| 项目 | 值 |
| --- | --- |
| 仓库 | <https://github.com/1219020260/zhanci> |
| 可见性 | Public |
| 默认分支 | `main` |
| 描述 | 词芽 WordSprout · ColorOS 17 流体设计｜词汇森林 + 考研英语二逐句翻译 + 核心离线背单词 + 可选联网发音/查词/应用内更新 |
| Homepage | <https://1219020260.github.io/zhanci/> |
| Topics | `android`、`vocabulary`、`offline`、`appwidget`、`tts`、`oppo`、`coloros` |
| Issues / Wiki | 开启 / 关闭 |
| 许可证 | 自定义非商用许可（[LICENSE](../LICENSE)）；公开仓库不等于开源授权 |

维护命令（需要仓库写权限的 `gh` 登录态）：

```bash
gh repo edit 1219020260/zhanci \
  --description "词芽 WordSprout · ColorOS 17 流体设计｜词汇森林 + 考研英语二逐句翻译 + 核心离线背单词 + 可选联网发音/查词/应用内更新" \
  --homepage "https://1219020260.github.io/zhanci/" \
  --add-topic oppo --add-topic coloros --add-topic tts
```

## 二、GitHub Pages：隐私政策公网 URL

应用商店（OPPO 等）审核要求提供**可公开访问**的隐私政策链接，因此用 GitHub Pages 托管 `docs/privacy-policy.html`。

| 项目 | 值 |
| --- | --- |
| 状态 | 已启用，构建成功（`status: built`） |
| Source | `main` 分支 / `/docs` 目录（legacy build） |
| HTTPS | 强制开启 |
| 隐私政策 URL | <https://1219020260.github.io/zhanci/privacy-policy.html> |
| 站点根 | <https://1219020260.github.io/zhanci/>（`docs/index.html` 落地页） |

### 启用与检查命令（已完成，留作复现）

```bash
# 启用 Pages（branch + /docs）
gh api --method POST repos/1219020260/zhanci/pages \
  --input - <<< '{"source":{"branch":"main","path":"/docs"}}'

# 查看状态 / 最近一次构建
gh api repos/1219020260/zhanci/pages
gh api repos/1219020260/zhanci/pages/builds/latest

# 公网验证（任意机器）
curl -sI https://1219020260.github.io/zhanci/privacy-policy.html
```

网页端等价操作：**Settings → Pages → Build and deployment → Deploy from a branch → main / /docs → Save**。
修改 `docs/` 下的文件并 push 到 `main` 后会自动重建（约 30–60 秒）。

### 如果 API 失败（账号/仓库不支持 Pages）

GitHub Pages 对公共仓库免费；若 API 返回 403/404，按顺序排查：

1. 账号是否被限制 Pages 功能（Settings → Pages 页是否可见）。
2. Token 是否具备 `repo` scope（本项目维护 token 还包含 `workflow`、`admin:org`）。
3. 仓库是否满足公开条件；新仓库需要至少一次成功构建。

替代方案（仅在 Pages 不可用时）：Cloudflare Pages / Netlify 托管同一份 HTML；或把 `docs/` 发布到对象存储静态站点。
**不要**直接用 `raw.githubusercontent.com` 作为商店审核链接（不是网页，可能被拒）。

### 隐私政策更新流程

1. 修改 `docs/privacy-policy.html`（文件名、路径保持 `docs/privacy-policy.html` 不变，商店链接固定）。
2. push 到 `main`，等待 Pages 重建。
3. 用上面的 URL 验证内容已更新（缓存可加 `?v=日期` 强制刷新）。
4. 若隐私政策版本号/生效日期变化，同步 App 内隐私页（维护者负责）。

## 三、CI：仓库校验工作流

文件：`.github/workflows/repository-checks.yml`，逻辑：`.github/scripts/validate_repo.py`。

| 项目 | 值 |
| --- | --- |
| 触发 | push 到 `main`、任意 PR、手动 `workflow_dispatch` |
| 环境 | Ubuntu latest + Python 3.12 |
| 权限 | 仅 `contents: read` |
| Secrets | **不使用**任何 secrets |
| 是否构建 APK | 否（见下） |

校验内容：

1. **安全**：被跟踪文件中不得出现 `.jks` / `.keystore` / 私钥块 / `keystore` 目录 / `.toolchain/` / `work/` / `单词/`；图片只允许出现在 `app/src/main/res/`、`dist/`、`docs/`（防止手写原图误入）。
2. **JSON**：所有被跟踪 `.json` 必须可解析。
3. **词库**：`content/final/deck.json`、`app/src/main/assets/deck.json` 结构完整（`words` 非空、`term`/`meaning` 非空、`kind`/`page` 合法）且词条数 ≥ 900，并打印统计；`assets/deck.json` 与最终词库不一致时给出警告。
4. **第二词书**：`content/workbook/deck.json` 入仓后自动校验（≥ 2800 词、页码 1–37、`lesson` 统计）；未入仓时仅警告。
5. **隐私政策**：`docs/privacy-policy.html` 必须存在且是完整 HTML。
6. **文档链接**：`README.md` 的相对链接必须指向仓库内真实文件。
7. **卫生**：跟踪文件 > 5 MB 提醒；`.gitignore` 必须覆盖密钥/私有目录规则。

本地运行（Windows 上任意 Python 3 均可）：

```bash
python .github/scripts/validate_repo.py
```

查看结果：

```bash
gh run list -R 1219020260/zhanci --workflow=repository-checks.yml
gh run view -R 1219020260/zhanci --log
```

**为什么 CI 不构建 APK**：本项目无 Gradle，`build.ps1` 依赖 Windows + 本地 `.toolchain`（JDK 17、SDK 35、build-tools 35.0.0），且签名依赖本地密钥。让 CI 构建成本高、失败率高、还会引入密钥托管风险。正式 APK 由维护者在 Windows 本机构建后上传到 GitHub Release，CI 只守住数据与仓库卫生。

## 四、Release 与 Tag 规则

> 当前状态（2026-12-08）：**v1.9.4 已发布（Latest）**；小米澎湃OS 大屏 Beta `v1.9.4-hyperos` 已发布为 Pre-release；v1.9.3、v1.9.2、v1.9.1、v1.9.0 为历史版本；v1.8.0 为内部构建、未单独发版。

| 版本 | tag | GitHub Release | 说明 |
| --- | --- | --- | --- |
| v1.9.4 | ✅ [`v1.9.4`](https://github.com/1219020260/zhanci/releases/tag/v1.9.4) | ✅（Latest） | 年份弹层可滚动到 2022–2026；隐私细化联网触发/系统 TTS/IP/访客；APK 926,554 字节 / vc15 |
| v1.9.4-hyperos | ✅ [`v1.9.4-hyperos`](https://github.com/1219020260/zhanci/releases/tag/v1.9.4-hyperos) | ✅ Pre-release（HyperOS Beta） | 小米澎湃OS 大屏版：大屏/折叠/键鼠/PiP/播控/小部件；同包名/签名/vc15；1,000,897 字节；未真机验证，Beta |
| v1.9.3 | ✅ [`v1.9.3`](https://github.com/1219020260/zhanci/releases/tag/v1.9.3) | ✅（Latest） | 修复 2019 区间切分/截断，逐句翻译最终 68 篇 / 1,281 句（v1.9.2 首版 1,284 句）；APK 926,554 字节（SHA-256 见 CHANGELOG v1.9.3）+ source zip |
| v1.9.2 | ✅ [`v1.9.2`](https://github.com/1219020260/zhanci/releases/tag/v1.9.2) | ✅ | 逐句翻译改版（68 篇 / 1,284 句）、森林视觉重绘、正式书面隐私政策、更新弹窗精简、Android 6 下载兼容；APK 926,554 字节（SHA-256 见 CHANGELOG v1.9.2）+ source zip |
| v1.9.1 | ✅ [`v1.9.1`](https://github.com/1219020260/zhanci/releases/tag/v1.9.1) | ✅ | 应用内下载 APK 并调起系统安装器（SHA-256 / 包名 / versionCode / 签名校验、未知来源授权、可取消）、全部弹窗改为不透明背景；APK 656,063 字节（SHA-256 见 CHANGELOG v1.9.1）+ source zip |
| v1.9.0 | ✅ [`v1.9.0`](https://github.com/1219020260/zhanci/releases/tag/v1.9.0) | ✅ | 每次更新强制安全与隐私确认、拼写提示防作弊、考研英语二真题（2010–2026 · 68 篇 / 340 题、点词查义）、安全加固，合并 v1.8 森林/每日目标；APK（647,788 字节，大小/SHA-256 见 README）+ source zip |
| v1.8.0 | ❌ 未打 tag | ❌ 未创建 | **内部构建，未单独发版**；词汇森林、每日目标自定义（>0 无上限）已并入 v1.9.0 |
| v1.7.0 | ✅ `v1.7.0` | ✅ | 可选联网真人发音/检查更新、弹窗模糊、ColorOS 17 流体；APK + source zip |
| v1.6.0 | ✅ `v1.6.0` | ✅ | ColorOS 17 流体设计、流体芽苗图标；APK + source zip |
| v1.5.0 | ✅ `v1.5.0` | ✅ | 词芽品牌升级 + 考研翻译 + OPPO 通知规范；APK + source zip |
| v1.4.1 | ✅ `v1.4.1` | ✅ | 移除单词配图、首页鼓励轮播；APK + source zip |
| v1.4.0 | ✅ `v1.4.0` | ✅ | 练习册 2920 词第二词书、系统键盘、OPPO 弹窗/动效；APK + source zip |
| v1.2.0 | ✅ `v1.2.0` | ✅ | 数据导出/导入；APK + source zip |
| v1.1.0 | ✅ `v1.1.0` | ✅ | APK + source zip |
| v1.0.0 | ❌ | ❌ | 早期可安装版本，README/CHANGELOG 保留记录 |

**发布新版本（仅维护者；以下为 v1.9.4 发布流程，v1.9.3 已按此流程成功执行）**：

1. 在 `build.ps1` 中递增 `--version-code` 与 `--version-name`（v1.9.4 = versionCode 15）；**继续使用同一把签名密钥**。
2. 把 [CHANGELOG.md](../CHANGELOG.md) 对应版本状态改为「已发布（日期）」，确认版本对比链接有效。
3. `apksigner verify --verbose` 通过；用旧版本 **`adb install -r`** 覆盖安装，确认学习数据保留、更新确认与应用内下载安装流程正常；QA 通过后发版。
4. 确认 `.gitignore` 已加入 `!dist/ciya-1.9.4.apk`（仓库保留各历史版本 APK），提交 APK 与文档。
5. 打 tag 并推送：`git tag -a v1.9.4 -m "词芽 v1.9.4" && git push origin v1.9.4`。
6. 生成源码包：`python work/tools/make_source_zip.py` → `dist/ciya-1.9.4-source.zip`（先确认脚本输出路径已改为 1.9.4；不入公开仓库的工作目录会被排除）。
7. 先写好发版说明 `work/release-notes/v1.9.4.md`（该目录不入公开仓库），再创建 Release 并上传 APK 与源码包：
   `gh release create v1.9.4 dist/ciya-1.9.4.apk dist/ciya-1.9.4-source.zip --title "词芽 v1.9.4" --notes-file work/release-notes/v1.9.4.md`
8. **App 内更新依赖 GitHub Release 资产元数据**：确认 Release 里 `ciya-1.9.4.apk` asset 名以 `.apk` 结尾、大小 ≤100MB，且 GitHub API `assets[].digest` 返回 `sha256:<64位>`（GitHub 对上传资产自动计算）；缺失 digest 时 App 会拒绝下载，只能跳 Release 页手动安装。
9. 回归检查：Release 资产可下载、README/CHANGELOG/大小/SHA-256、Pages 隐私 URL；在旧版 App 内「检查更新 → 下载并安装」走通一遍（含 Android 6 下载兼容、未知来源授权与签名校验）。

**禁止**：删除或重打已发布 tag、对 `main` 强推、修改历史版本资产、更换正式签名密钥（更换会导致老用户无法覆盖升级）。

## 五、安全与隐私底线

- **签名密钥永不入库**：key 只存在维护者本地 `.toolchain/keystore/zhanci.jks`；密码只通过环境变量 `ZHANCI_KS_PASS` 传入。`.gitignore` 已忽略 `.toolchain/`、`keystore/`、`*.jks`、`*.keystore`。
- **手写原图永不入库**：`单词/`、`work/` 已忽略；仓库只保留转录后的 JSON（见 [content/SCHEMA.md](../content/SCHEMA.md)）。
- **CI 不接收 secrets**，工作流权限仅 `contents: read`，checkout 不保留凭据（`persist-credentials: false`）。
- **联网仅限可选在线真人发音、真题在线释义与更新检查**，不引入广告/统计 SDK；核心学习数据不联网，查词仅发送当前单词；访客模式下三项联网功能均拦截。更新包仅从 GitHub Release 下载并在本地校验 SHA-256 / 包名 / versionCode / 签名，不上传学习数据、不静默安装。
- 若怀疑密钥泄露：立即通过 [SECURITY.md](../SECURITY.md) 的私密渠道报告，由维护者评估轮换与发布说明；**不要**把密钥贴到 issue/PR 或用于其他仓库。
- 每次修改 `.gitignore` 或新增二进制文件前，先跑一遍 `python .github/scripts/validate_repo.py`。

## 六、审计记录与待决事项

### 2026-12-07 仓库审计（仓库治理）

- 被跟踪文件 221 个（v1.9.0 发版提交前）；v1.9.0 提交新增 `Exam*`、`ForestView`、`UpdateNoticeDialog`、`exam2.json`、`network_security_config.xml` 等（历史截图 `13-exam.png` 已从当前树移除），数量以 `git ls-files` 实测为准。
- v1.9.1 已发布（tag `v1.9.1` / Release Latest，APK 656,063 字节、SHA-256 488551DB… 见 CHANGELOG v1.9.1）；v1.9.0 为上一版本；v1.8.0 为内部构建产物、未单独发版。
- v1.9.2 已发布（tag `v1.9.2` / Release Latest，926,554 字节、SHA-256 见 CHANGELOG v1.9.2）；v1.9.1、v1.9.0 为历史版本。
- v1.9.4 已发布（tag `v1.9.4` / Release Latest，926,554 字节 / vc15）；小米 HyperOS 大屏 Beta `v1.9.4-hyperos` 为 Pre-release；v1.9.3、v1.9.2、v1.9.1、v1.9.0 为历史版本。
- v1.9.4 待提交内容：年份弹层滚动修复（`ExamSentenceActivity`/`OppoSheet`）、隐私政策细化文案（`strings.xml`/`docs/privacy-policy.html`）、`ciya-1.9.4.apk` 等；逐句数据仍为 68 篇 / 1,281 句。
- 现有 git 历史中**未发现**任何 `.jks` / `.keystore` / 私钥 / 手写原图路径；图片均为启动图标、小组件预览与商店截图。
- 仓库中签名字样只出现在文档/构建脚本的说明里（不含真实密钥）。
- `.gitignore` 已覆盖 `.toolchain/`、`keystore/`、`*.jks`、`*.keystore`、`单词/`、`work/`，覆盖到位。
- GitHub Pages 已启用并验证公网可访问；Release 与 tag 对应关系见上表。

### 待决事项（需维护者/项目负责人决定）

1. **v1.0.0 无 tag/Release**：保留历史记录即可，不追溯。
2. **分支保护未启用**：单人维护下可选；启用后建议要求 PR + `Repository Checks` 通过，并禁止 force push。
3. **真机回归**：OPPO/ColorOS 15/16/17 的通知到达率、自启动、TTS 英文音色、系统输入法兼容性、小组件尺寸仍需真机验证。
4. **商店审核**：GitHub Pages 域名是否被 OPPO 商店接受，以实际审核为准；不接受时迁移到自有域名/对象存储静态站点即可。
5. **可选增强**：`CODE_OF_CONDUCT.md`、Dependabot；当前无第三方运行时依赖，暂不需要。

## 七、相关文件

- 贡献与构建：[CONTRIBUTING.md](../CONTRIBUTING.md)
- 安全报告：[SECURITY.md](../SECURITY.md)
- 更新日志：[CHANGELOG.md](../CHANGELOG.md)
- 升级/数据安全策略：[docs/UPDATE.md](UPDATE.md)
- OPPO 兼容性：[docs/OPPO兼容性适配.md](OPPO兼容性适配.md)