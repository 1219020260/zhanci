# GitHub 仓库维护手册

> 面向仓库维护者。记录仓库设置、GitHub Pages、CI、发布规则与安全审计结论，避免配置只存在某个人的本地环境里。
> 本文档由仓库治理维护，不包含 App 功能说明（见 [README.md](../README.md)）。

## 一、仓库与 About 信息

| 项目 | 值 |
| --- | --- |
| 仓库 | <https://github.com/1219020260/zhanci> |
| 可见性 | Public |
| 默认分支 | ⟨BT⟩main⟨BT⟩ |
| 描述 | 斩词 · 完全离线的 Android 背单词应用：选词 / 拼写 / SRS 复习、桌面小组件与每日提醒，OPPO 风格 UI |
| Homepage | <https://1219020260.github.io/zhanci/> |
| Topics | ⟨BT⟩android⟨BT⟩、⟨BT⟩vocabulary⟨BT⟩、⟨BT⟩offline⟨BT⟩、⟨BT⟩appwidget⟨BT⟩、⟨BT⟩tts⟨BT⟩、⟨BT⟩oppo⟨BT⟩ |
| Issues / Wiki | 开启 / 关闭 |
| 许可证 | 暂未声明（见「待决事项」） |

维护命令（需要仓库写权限的 ⟨BT⟩gh⟨BT⟩ 登录态）：

⟨BT⟩⟨BT⟩⟨BT⟩bash
gh repo edit 1219020260/zhanci \
  --description "斩词 · 完全离线的 Android 背单词应用：选词 / 拼写 / SRS 复习、桌面小组件与每日提醒，OPPO 风格 UI" \
  --homepage "https://1219020260.github.io/zhanci/" \
  --add-topic oppo
⟨BT⟩⟨BT⟩⟨BT⟩

## 二、GitHub Pages：隐私政策公网 URL

应用商店（OPPO 等）审核要求提供**可公开访问**的隐私政策链接，因此用 GitHub Pages 托管 ⟨BT⟩docs/privacy-policy.html⟨BT⟩。

| 项目 | 值 |
| --- | --- |
| 状态 | 已启用，构建成功（⟨BT⟩status: built⟨BT⟩） |
| Source | ⟨BT⟩main⟨BT⟩ 分支 / ⟨BT⟩/docs⟨BT⟩ 目录（legacy build） |
| HTTPS | 强制开启 |
| 隐私政策 URL | <https://1219020260.github.io/zhanci/privacy-policy.html> |
| 站点根 | <https://1219020260.github.io/zhanci/>（暂无 ⟨BT⟩index.html⟨BT⟩，根路径会 404） |

### 启用与检查命令（已完成，留作复现）

⟨BT⟩⟨BT⟩⟨BT⟩bash
# 启用 Pages（branch + /docs）
gh api --method POST repos/1219020260/zhanci/pages \
  --input - <<< '{"source":{"branch":"main","path":"/docs"}}'

# 查看状态 / 最近一次构建
gh api repos/1219020260/zhanci/pages
gh api repos/1219020260/zhanci/pages/builds/latest

# 公网验证（任意机器）
curl -sI https://1219020260.github.io/zhanci/privacy-policy.html
⟨BT⟩⟨BT⟩⟨BT⟩

网页端等价操作：**Settings → Pages → Build and deployment → Deploy from a branch → main / /docs → Save**。
修改 ⟨BT⟩docs/⟨BT⟩ 下的文件并 push 到 ⟨BT⟩main⟨BT⟩ 后会自动重建（约 30–60 秒）。

### 如果 API 失败（账号/仓库不支持 Pages）

GitHub Pages 对公共仓库免费；若 API 返回 403/404，按顺序排查：

1. 账号是否被限制 Pages 功能（Settings → Pages 页是否可见）。
2. Token 是否具备 ⟨BT⟩repo⟨BT⟩ scope（本项目维护 token 还包含 ⟨BT⟩workflow⟨BT⟩、⟨BT⟩admin:org⟨BT⟩）。
3. 仓库是否满足公开条件；新仓库需要至少一次成功构建。

替代方案（仅在 Pages 不可用时）：Cloudflare Pages / Netlify 托管同一份 HTML；或把 ⟨BT⟩docs/⟨BT⟩ 发布到对象存储静态站点。
**不要**直接用 ⟨BT⟩raw.githubusercontent.com⟨BT⟩ 作为商店审核链接（不是网页，可能被拒）。

### 隐私政策更新流程

1. 修改 ⟨BT⟩docs/privacy-policy.html⟨BT⟩（文件名、路径保持 ⟨BT⟩docs/privacy-policy.html⟨BT⟩ 不变，商店链接固定）。
2. push 到 ⟨BT⟩main⟨BT⟩，等待 Pages 重建。
3. 用上面的 URL 验证内容已更新（缓存可加 ⟨BT⟩?v=日期⟨BT⟩ 强制刷新）。
4. 若隐私政策版本号/生效日期变化，同步 App 内隐私页（维护者负责）。

## 三、CI：仓库校验工作流

文件：⟨BT⟩.github/workflows/repository-checks.yml⟨BT⟩，逻辑：⟨BT⟩.github/scripts/validate_repo.py⟨BT⟩。

| 项目 | 值 |
| --- | --- |
| 触发 | push 到 ⟨BT⟩main⟨BT⟩、任意 PR、手动 ⟨BT⟩workflow_dispatch⟨BT⟩ |
| 环境 | Ubuntu latest + Python 3.12 |
| 权限 | 仅 ⟨BT⟩contents: read⟨BT⟩ |
| Secrets | **不使用**任何 secrets |
| 是否构建 APK | 否（见下） |

校验内容：

1. **安全**：被跟踪文件中不得出现 ⟨BT⟩.jks⟨BT⟩ / ⟨BT⟩.keystore⟨BT⟩ / 私钥块 / ⟨BT⟩keystore⟨BT⟩ 目录 / ⟨BT⟩.toolchain/⟨BT⟩ / ⟨BT⟩work/⟨BT⟩ / ⟨BT⟩单词/⟨BT⟩；图片只允许出现在 ⟨BT⟩app/src/main/res/⟨BT⟩、⟨BT⟩dist/⟨BT⟩、⟨BT⟩docs/⟨BT⟩（防止手写原图误入）。
2. **JSON**：所有被跟踪 ⟨BT⟩.json⟨BT⟩ 必须可解析。
3. **词库**：⟨BT⟩content/final/deck.json⟨BT⟩、⟨BT⟩app/src/main/assets/deck.json⟨BT⟩ 结构完整（⟨BT⟩words⟨BT⟩ 非空、⟨BT⟩term⟨BT⟩/⟨BT⟩meaning⟨BT⟩ 非空、⟨BT⟩kind⟨BT⟩/⟨BT⟩page⟨BT⟩ 合法）且词条数 ≥ 900，并打印统计；⟨BT⟩assets/deck.json⟨BT⟩ 与最终词库不一致时给出警告。
4. **第二词书**：⟨BT⟩content/workbook/deck.json⟨BT⟩ 入仓后自动校验（≥ 2800 词、页码 1–37、⟨BT⟩lesson⟨BT⟩ 统计）；未入仓时仅警告。
5. **隐私政策**：⟨BT⟩docs/privacy-policy.html⟨BT⟩ 必须存在且是完整 HTML。
6. **文档链接**：⟨BT⟩README.md⟨BT⟩ 的相对链接必须指向仓库内真实文件。
7. **卫生**：跟踪文件 > 5 MB 提醒；⟨BT⟩.gitignore⟨BT⟩ 必须覆盖密钥/私有目录规则。

本地运行（Windows 上任意 Python 3 均可）：

⟨BT⟩⟨BT⟩⟨BT⟩bash
python .github/scripts/validate_repo.py
⟨BT⟩⟨BT⟩⟨BT⟩

查看结果：

⟨BT⟩⟨BT⟩⟨BT⟩bash
gh run list -R 1219020260/zhanci --workflow=repository-checks.yml
gh run view -R 1219020260/zhanci --log
⟨BT⟩⟨BT⟩⟨BT⟩

**为什么 CI 不构建 APK**：本项目无 Gradle，⟨BT⟩build.ps1⟨BT⟩ 依赖 Windows + 本地 ⟨BT⟩.toolchain⟨BT⟩（JDK 17、SDK 35、build-tools 35.0.0），且签名依赖本地密钥。让 CI 构建成本高、失败率高、还会引入密钥托管风险。正式 APK 由维护者在 Windows 本机构建后上传到 GitHub Release，CI 只守住数据与仓库卫生。

## 四、Release 与 Tag 规则

| 版本 | tag | GitHub Release | 说明 |
| --- | --- | --- | --- |
| v1.2.0 | ✅ ⟨BT⟩v1.2.0⟨BT⟩ | ✅（Latest） | APK + source zip 均在 Release 资产中 |
| v1.1.0 | ✅ ⟨BT⟩v1.1.0⟨BT⟩ | ✅ | APK + source zip |
| v1.0.0 | ❌ | ❌ | 早期可安装版本，README/CHANGELOG 保留记录 |

**发布新版本（仅维护者）**：

1. 在 ⟨BT⟩build.ps1⟨BT⟩ 中递增 ⟨BT⟩--version-code⟨BT⟩ 与 ⟨BT⟩--version-name⟨BT⟩；**继续使用同一把签名密钥**。
2. 把 [CHANGELOG.md](../CHANGELOG.md) 的 ⟨BT⟩[Unreleased]⟨BT⟩ 改为目标版本 + 发布日期。
3. Windows 本地构建，⟨BT⟩apksigner verify --verbose⟨BT⟩ 通过；用旧版本 **⟨BT⟩adb install -r⟨BT⟩** 覆盖安装，确认学习数据保留。
4. 打 tag 并推送：⟨BT⟩git tag -a v1.3.0 -m "v1.3.0" && git push origin v1.3.0⟨BT⟩。
5. 创建 Release 并上传 APK 与源码包：
   ⟨BT⟩gh release create v1.3.0 dist/zhanci-1.3.0.apk dist/zhanci-1.3.0-source.zip --title "斩词 v1.3.0" --notes-file work/release-notes/v1.3.0.md⟨BT⟩
6. 回归检查：Release 资产可下载、README 下载链接、CHANGELOG、Pages 隐私 URL。

**禁止**：删除或重打已发布 tag、对 ⟨BT⟩main⟨BT⟩ 强推、修改历史版本资产、更换正式签名密钥（更换会导致老用户无法覆盖升级）。

## 五、安全与隐私底线

- **签名密钥永不入库**：key 只存在维护者本地 ⟨BT⟩.toolchain/keystore/zhanci.jks⟨BT⟩；密码只通过环境变量 ⟨BT⟩ZHANCI_KS_PASS⟨BT⟩ 传入。⟨BT⟩.gitignore⟨BT⟩ 已忽略 ⟨BT⟩.toolchain/⟨BT⟩、⟨BT⟩keystore/⟨BT⟩、⟨BT⟩*.jks⟨BT⟩、⟨BT⟩*.keystore⟨BT⟩。
- **手写原图永不入库**：⟨BT⟩单词/⟨BT⟩、⟨BT⟩work/⟨BT⟩ 已忽略；仓库只保留转录后的 JSON（见 [content/SCHEMA.md](../content/SCHEMA.md)）。
- **CI 不接收 secrets**，工作流权限仅 ⟨BT⟩contents: read⟨BT⟩，checkout 不保留凭据（⟨BT⟩persist-credentials: false⟨BT⟩）。
- **不新增网络权限 / 第三方 SDK / 广告统计**，这是应用对用户的隐私承诺。
- 若怀疑密钥泄露：立即通过 [SECURITY.md](../SECURITY.md) 的私密渠道报告，由维护者评估轮换与发布说明；**不要**把密钥贴到 issue/PR 或用于其他仓库。
- 每次修改 ⟨BT⟩.gitignore⟨BT⟩ 或新增二进制文件前，先跑一遍 ⟨BT⟩python .github/scripts/validate_repo.py⟨BT⟩。

## 六、审计记录与待决事项

### 2026-12-07 仓库审计（仓库治理）

- 被跟踪文件 162 个，仅包含：App 源码/资源、词库转录 JSON、文档、图标与截图、2 个历史 APK（1.1.0 / 1.2.0）。
- 执行中的 git 历史中**未发现**任何 ⟨BT⟩.jks⟨BT⟩ / ⟨BT⟩.keystore⟨BT⟩ / 私钥 / 手写原图路径；图片均为启动图标、小组件预览与商店截图。
- 仓库中签名字样只出现在文档/构建脚本的说明里（不含真实密钥）。
- ⟨BT⟩.gitignore⟨BT⟩ 已覆盖 ⟨BT⟩.toolchain/⟨BT⟩、⟨BT⟩keystore/⟨BT⟩、⟨BT⟩*.jks⟨BT⟩、⟨BT⟩*.keystore⟨BT⟩、⟨BT⟩单词/⟨BT⟩、⟨BT⟩work/⟨BT⟩，覆盖到位。
- GitHub Pages 已启用并验证公网可访问；Release 与 tag 对应关系见上表。

### 待决事项（需维护者/项目负责人决定）

1. **许可证缺失**：仓库 ⟨BT⟩licenseInfo⟨BT⟩ 为空。建议明确代码与词库的授权方式（如代码 MIT / 词库 CC BY-NC），超出仓库治理权限。
2. **README 下载链接文字不一致**：README 中下载条目标签写 ⟨BT⟩dist/zhanci-1.2.0.apk⟨BT⟩，实际链接指向 ⟨BT⟩dist/zhanci-1.1.0.apk⟨BT⟩；安装步骤也写 1.1.0。README 由项目负责人维护，本任务未改动。
3. **隐私政策版本号滞后**：⟨BT⟩docs/privacy-policy.html⟨BT⟩ 页脚仍为 ⟨BT⟩斩词 v1.0.0⟨BT⟩，正文 meta 为 ⟨BT⟩版本 1.2.0⟨BT⟩；建议与当前版本统一（文件由负责人维护）。
4. **v1.0.0 无 tag/Release**：如需完整历史可补 tag，或不追溯（本任务未改动 tag/Release）。
5. **分支保护未启用**：单人维护下可选；启用后建议要求 PR + ⟨BT⟩Repository Checks⟨BT⟩ 通过，并禁止 force push。
6. **Pages 根路径无落地页**：如商店审核需要站点首页，可增加 ⟨BT⟩docs/index.html⟨BT⟩（需要负责人同意后添加）。
7. **第二词书待入仓**：⟨BT⟩content/workbook/deck.json⟨BT⟩ 已在本地完成（37 页 / 2920 词 / 73 Lesson），尚未提交到 ⟨BT⟩main⟨BT⟩；入仓后 CI 自动纳入校验。
8. **可选增强**：⟨BT⟩CODE_OF_CONDUCT.md⟨BT⟩、依赖/工作流版本自动更新（Dependabot）；当前无第三方运行时依赖，暂不需要。

## 七、相关文件

- 贡献与构建：[CONTRIBUTING.md](../CONTRIBUTING.md)
- 安全报告：[SECURITY.md](../SECURITY.md)
- 更新日志：[CHANGELOG.md](../CHANGELOG.md)
- 升级/数据安全策略：[docs/UPDATE.md](UPDATE.md)
- OPPO 兼容性：[docs/OPPO兼容性适配.md](OPPO兼容性适配.md)
