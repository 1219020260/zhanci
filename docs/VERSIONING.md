# 版本号规则

## 原则

词芽使用 `versionName`（用户可见版本号）和 `versionCode`（Android 内部递增号）双重版本。

**任何会进入 APK 的代码、资源、文案或行为改动，都必须同时提升 `versionCode` 与 `versionName`。** 已发布的版本号不得复用、覆盖或回退。

## 编号方式

- 功能新增：次版本号 +1，例如 `1.11.x → 1.12.0`
- 修复、优化、文案/资源调整：修订号 +1，例如 `1.11.7 → 1.11.8`
- 每次提升 `versionName` 时，`versionCode` 必须 +1，且保持递增
- 不修改 APK 的纯文档提交可以不单独发版，但一旦重新构建 APK，就必须使用新版本号

## 发布前检查

1. `strings.xml`、`build.ps1`、`README.md`、`CHANGELOG.md`、`dist/update.json` 的版本号一致；
2. 使用同一把签名密钥；
3. 发布后保留旧版本，不删除历史 Release。
