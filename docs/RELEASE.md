# 发布与更新检查清单

这份清单用于避免再次出现“已安装更高版本”“下载到旧包”的问题。

## 铁律

1. **versionCode 只增不减**，发布前必须大于线上最新版本的 versionCode。
2. **versionName 与 versionCode 一起改**，不要只改显示版本号。
3. 已发布版本的 APK 不得覆盖、重传、删除；如需修复，发布新 versionCode。
4. 更新清单必须从**已签名的 APK 文件**生成，不能手填。
5. 先上传 APK 并验证，再发布更新清单；顺序不能反。
6. App 端必须先校验清单 versionCode 高于当前安装版本，才允许提示更新。

## 文案要求

**每次发版必须写一个 200 字以上的用户向小故事**，同时做到：

1. 故事写入 `app/src/main/assets/update_story.txt`，App 的软件更新页与更新弹窗会读取；
2. GitHub Release 正文同步这个故事，标题带一句轻松的小标题；
3. `CHANGELOG.md` 保持书面格式，不写故事；
4. 小故事要说明这次更新解决了什么，避免只写“优化体验”。

## 每次发布

1. 修改 `strings.xml` 的 `app_version`、`build.ps1` 的 `--version-code` / `--version-name`；
2. 执行 `build.ps1`，得到 `dist/ciya-<versionName>.apk`；
3. 用脚本生成清单：

```powershell
python work/tools/make_update_manifest.py \
  --apk dist/ciya-1.11.23.apk \
  --aapt2 .toolchain/sdk/build-tools/35.0.0/aapt2.exe \
  --apk-url https://gitee.com/shen-zixiang999/zhanci/raw/main/dist/ciya-1.11.23.apk \
  --notes "本次更新说明" \
  --out dist/update.json
```

4. 先推送 APK 到 Gitee，下载回来核对 SHA-256 与 versionCode；
5. 再推送 `dist/update.json`；
6. 验证 Gitee Contents API 返回的清单版本号正确；
7. 发布 GitHub Release；
8. 用上一版 App 实测一次：检查更新 → 显示详情 → 下载 → 安装器应显示升级而不是“已安装更高版本”。

## 更新源

- 国内主源：Gitee Contents API（不经 raw/CDN 缓存）
- 备用：GitHub Releases
- App 端硬门槛：`manifest.versionCode > installed.versionCode`
- 下载后仍校验 SHA-256、包名、versionCode、签名
