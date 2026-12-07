# HyperOS 静态验收报告 · 资源与打包（只读审查）

- 工程：`C:/Users/12190/Desktop/Tomorrow-xiaomi`
- 分支 / 提交：`feature/hyperos-large-screen` / `4059fae`
- 审查对象：提交快照 + 构建产物 `dist/ciya-1.9.0-hyperos-preview.apk`
- 审查方式：源码 grep 交叉比对 + `.toolchain/sdk/build-tools/35.0.0/aapt2.exe dump badging / dump resources / dump xmltree`（只读）
- 审查人：general-purpose-2（资源/打包审查）
- 说明：审查期间工作区存在他人未提交改动（`app/src/main/java/.../MainActivity.java`、`Input.java`，以及新增 `res/values-en/a11y_strings.xml`、`res/values-en/widget_strings.xml`，时间戳 00:11）。本报告的「源码」结论以提交 `4059fae` 为准，「APK」结论以 00:09 产出的 `ciya-1.9.0-hyperos-preview.apk` 为准 —— 两者与当前工作区**不一致**，详见 §2 与 §7。

---

## 0. 结论速览

| 项目 | 结果 | 说明 |
|---|---|---|
| 资源引用可解析性 | ✅ 通过 | `@string/@drawable/@color/@dimen/@style/@layout/@id/@xml/@anim/@mipmap` 与 `R.*` 全量交叉比对，**0 条悬空引用** |
| XML 合法性 | ✅ 通过 | 全部 `res/**/*.xml` + `AndroidManifest.xml` 均通过 XML 解析 |
| 同名 string 冲突 | ✅ 无 | 4 个基础 values 文件之间无重名 key |
| 中英覆盖率 | ❌ **未达 100%** | 提交 `4059fae` 缺 **10 条** en 翻译（8 条 a11y + 2 条 widget） |
| 小部件 id 对应 | ✅ 通过 | 3 个布局与 `WidgetUpdater` 的 set 调用一一对应，small/4x2 分支不触碰 tall 专属 id |
| 小部件文案 i18n | ❌ **未实现** | `WidgetUpdater` 文案全部硬编码中文，`widget_strings` 英文永不生效 |
| 小部件配置一致性 | ⚠️ 部分 | `minWidth/minHeight=110dp` 与 `targetCell=4x2` 不匹配；`description` 仅 v31 有（符合 API 约束） |
| 快捷方式 | ⚠️ 通过但缺守卫 | 3 个 intent 的 targetClass 真实存在、extra key = `mode`、取值 `learn/review` 正确；但无 onboarded 守卫 |
| Manifest 大屏配置 | ✅ 通过 | 8 个 Activity 均无 `screenOrientation`，`configChanges` 均含 `density\|keyboard\|navigation` |
| APK 与源码一致性 | ✅ 一致 | badging/xmltree 与源码逐项吻合，无偏差项（1 处版本号来自构建脚本） |
| 新资源引用/冲突 | ✅ 通过 | `bg_nav_rail` `bg_hover_dock` `ic_launcher_monochrome` 均被引用，无重复定义 |

---

## 1. 资源引用完整性

| 检查项 | 结果 | 证据 | 需修复 |
|---|---|---|---|
| `@string/` 引用全部可解析 | ✅ | 全量扫描 `res/**/*.xml` + `java/**/*.java` + Manifest，未解析名单为空 | — |
| `@drawable/` 引用全部可解析 | ✅ | 同上（含 `@mipmap/`、`@anim/`、`@xml/`） | — |
| `@color/` 引用全部可解析 | ✅ | `values/colors.xml` 54 项，`values-night/colors.xml` 54 项，**键集完全相同**（无缺失/多余） | — |
| `@dimen/` 引用全部可解析 | ✅ | `values/dimens.xml` 15 项，全部被布局消费 | — |
| `@style/` 引用全部可解析 | ✅ | 21 个 style；`values-v27/-v31/-night*` 只覆盖 `Theme.ZhanCi`，其余按资源合并规则回退到 `values/styles.xml`，属正常 | — |
| `R.string/R.drawable/R.layout/R.id` 常量引用 | ✅ | 全量比对 `R.<type>.<name>`，0 条不存在 | — |
| XML 格式合法 | ✅ | 全部 xml 通过 `ElementTree` 解析，0 报错 | — |
| 同名 string 冲突 | ✅ 无 | `values/{strings,hyperos_strings,a11y_strings,widget_strings}.xml` 283 个 key 互不重名；各文件内部亦无重名 | — |
| `values-en` 是否缺新增 key | ❌ | 见 §2 | 补齐 10 条 |

**旁证**：`aapt2 link` 无报错本身已说明引用层面闭合；本项检查为二次确认，结论一致。

---

## 2. 中英覆盖（重点缺陷）

`values/` 侧 key 总数 **283**：`strings.xml` 256 + `hyperos_strings.xml` 17 + `a11y_strings.xml` 8 + `widget_strings.xml` 2。
`values-en/` 侧 key 总数 **273**：`strings.xml` 256 + `hyperos_strings.xml` 17。

| 检查项 | 结果 | 证据 | 需修复 |
|---|---|---|---|
| `strings.xml` → `values-en` | ✅ 256/256 | 键集与 `%1$s/%1$d` 占位符序号**逐条一致**，0 处顺序错乱 | — |
| `hyperos_strings.xml` → `values-en` | ✅ 17/17 | 键集一致 | — |
| `a11y_strings.xml` → `values-en` | ❌ **0/8** | 提交 `4059fae` 只新增了 `res/values/a11y_strings.xml`，**未新增** `res/values-en/a11y_strings.xml`（`git diff --name-status d39d8e3 4059fae -- app/src/main/res` 无该文件） | 新建 en 文件，补 8 条 |
| `widget_strings.xml` → `values-en` | ❌ **0/2** | 同理，缺 `res/values-en/widget_strings.xml` | 新建 en 文件，补 2 条 |
| 英文未转义撇号 | ✅ 无 | 扫描 `values-en/*.xml` 全部单引号，均为 `\'`（如 `Today\'s`）；`widget_add_tip` 的 `\"` 转义正确 | — |
| 英文残留中文 | ✅ 无 | `values-en/`（含工作区新增的两个文件，共 4 个）CJK 字符命中 0 | — |
| 占位符数量/类型不匹配 | ✅ 无 | 37 个含 `%` 的 key，zh/en 参数序列完全相同 | — |
| plurals / string-array | ✅ 不涉及 | 全工程无 `<plurals>` / `<string-array>` | — |

**缺失清单（英文系统将回退为中文的 10 条）**

| # | key | 定义位置 | 使用位置 | en 现状 |
|---|---|---|---|---|
| 1 | `a11y_back` | `res/values/a11y_strings.xml` | `layout/activity_privacy.xml`、`layout/activity_wordlist.xml` | 缺失 |
| 2 | `a11y_close` | 同上 | `layout/activity_exam.xml`、`layout/activity_translation.xml` | 缺失 |
| 3 | `a11y_speak_again` | 同上 | `layout/view_feedback.xml` | 缺失 |
| 4 | `a11y_hour_increase` | 同上 | `layout/sheet_time_picker.xml` | 缺失 |
| 5 | `a11y_hour_decrease` | 同上 | `layout/sheet_time_picker.xml` | 缺失 |
| 6 | `a11y_minute_increase` | 同上 | `layout/sheet_time_picker.xml` | 缺失 |
| 7 | `a11y_minute_decrease` | 同上 | `layout/sheet_time_picker.xml` | 缺失 |
| 8 | `a11y_heatmap` | 同上 | `layout/panel_stats.xml` | 缺失 |
| 9 | `widget_week_title` | `res/values/widget_strings.xml` | `layout/widget_zhanci_tall.xml` | 缺失 |
| 10 | `widget_week_default` | `res/values/widget_strings.xml` | `layout/widget_zhanci_tall.xml` | 缺失 |

**APK 实证**

```
aapt2 dump badging  →  locales: '--_--' 'en'
aapt2 dump resources →  type string entryCount=283, 带 "(en)" 的条目仅 273 条
  resource 0x7f080000 string/a11y_back
    () "返回"                      ← 只有默认配置，无 (en)
  resource 0x7f08010e string/widget_week_default
    () "▮ ▯ ▯ ▯ ▯ ▯ ▯ 0/7 天"      ← 只有默认配置，无 (en)
```

**工作区现状（不改代码前提下请注意）**：审查时 `res/values-en/a11y_strings.xml`（8 条）与 `res/values-en/widget_strings.xml`（2 条）已被**他人未提交**地创建（00:11），内容与键集均正确；但 00:09 的 APK **不含**这两份文件。要消除此项缺陷，需**重新打包**并把这两个文件纳入提交。

---

## 3. 小部件

### 3.1 布局 id ↔ `WidgetUpdater` 调用 （`app/src/main/java/com/zhanci/app/widget/WidgetUpdater.java`）

| 调用 | 行号 | widget_zhanci（4x2） | widget_zhanci_small（2x2） | widget_zhanci_tall（4x4） |
|---|---|---|---|---|
| `setTextViewText(R.id.widget_progress_text)` | :173 | ✅ 有 | ✅ 有 | ✅ 有 |
| `setProgressBar(R.id.widget_progress)` | :174 | ✅ 有 | ✅ 有 | ✅ 有 |
| `setTextViewText(R.id.widget_streak)` | :175 | ✅ 有 | ✅ 有 | ✅ 有 |
| `setTextViewText(R.id.widget_sub)` | :176 | ✅ 有 | ✅ 有 | ✅ 有 |
| `setTextViewText(R.id.widget_action)` | :177 | ✅ 有 | ✅ 有 | ✅ 有 |
| `setOnClickPendingIntent(R.id.widget_root)` | :189 | ✅ 有 | ✅ 有 | ✅ 有 |
| `setOnClickPendingIntent(R.id.widget_action)` | :202 | ✅ 有 | ✅ 有 | ✅ 有 |
| `setContentDescription(R.id.widget_root)` | :211 | ✅ 有 | ✅ 有 | ✅ 有 |
| `setContentDescription(R.id.widget_action)` | :221 | ✅ 有 | ✅ 有 | ✅ 有 |
| `setTextViewText(R.id.widget_week)` | :181 | ⛔ 无（且被 `if (layoutId == tall)` 守卫） | ⛔ 无（同） | ✅ 有 |
| `setProgressBar(R.id.widget_week_progress)` | :182 | ⛔ 无（同） | ⛔ 无（同） | ✅ 有 |

| 检查项 | 结果 | 证据 | 需修复 |
|---|---|---|---|
| small 分支是否会 set 不存在的 id | ✅ 不会 | 全部公有 id 均在 `widget_zhanci_small.xml` 中存在；tall 专属 id 有 `layoutId == R.layout.widget_zhanci_tall` 显式守卫（`WidgetUpdater.java:179-183`） | — |
| 4x2 分支是否会 set 不存在的 id | ✅ 不会 | 同上 | — |
| `widget_title`（仅 4x2/4x4 有，small 无）是否被误用 | ✅ 未使用 | `WidgetUpdater` 从不写 `widget_title` | — |
| 尺寸路由阈值与布局匹配 | ✅ | `layoutFor()`：`w<180 \|\| h<100 → small`，`h>=200 → tall`，其余 4x2（`WidgetUpdater.java:226-243`） | — |
| 异常回退 | ✅ | `build()` 抛异常时回退 4x2 布局（`WidgetUpdater.java:68-77`），并过滤非法 layoutId（:94-98） | — |

### 3.2 `zhanci_widget_info.xml` ↔ `xml-v31/zhanci_widget_info.xml`

| 属性 | `xml/`（<API31） | `xml-v31/`（≥API31） | 结果 |
|---|---|---|---|
| `minWidth` | 110dp | 110dp | ✅ 一致 |
| `minHeight` | 110dp | 110dp | ✅ 一致 |
| `resizeMode` | horizontal\|vertical | horizontal\|vertical | ✅ 一致 |
| `initialLayout` | `@layout/widget_zhanci` | `@layout/widget_zhanci` | ✅ 一致 |
| `previewImage` | `@drawable/widget_preview` | `@drawable/widget_preview` | ✅ 一致 |
| `updatePeriodMillis` | 1800000 | 1800000 | ✅ 一致（30 分钟，系统下限） |
| `targetCellWidth/Height` | 无 | 4 / 2 | ⚠️ 仅 v31 有（该属性 API31 才存在，**正确**） |
| `description` | 无 | `@string/widget_desc` | ⚠️ 仅 v31 有（该属性 API31 才存在，**正确**） |

| 检查项 | 结果 | 证据 | 需修复 |
|---|---|---|---|
| 两版是否一致 | ⚠️ 基本一致 | 差异仅 `targetCell*`、`description`，均为 API31 新增属性，放在 `xml-v31` 是正确做法 | — |
| `minWidth/minHeight`（110dp）与 `targetCell`（4x2）是否自洽 | ❌ 不自洽 | `xml-v31/zhanci_widget_info.xml:3-6`：110dp ≈ 2x2 格，`targetCellWidth=4/Height=2` ≈ 250dp×110dp | 建议 `minWidth=250dp`、`minHeight=110dp`，否则老桌面按 110dp 默认落 2x2，且 `initialLayout` 是 4x2 布局，首次落位会先渲染挤压的 4x2 再被 `onAppWidgetOptionsChanged` 纠正 |
| 打包是否有 v31 变体 | ✅ | `dump resources`：`resource 0x7f0a0003 xml/zhanci_widget_info` 含 `(v31) res/xml-v31/...` | — |
| `widget_strings.xml` ↔ values-en | ❌ | 见 §2 第 9/10 条 | 补 en |
| 小部件文案 i18n | ❌ **硬编码中文** | `WidgetUpdater.java:123-150`（"打开词芽"/"访客模式"/"还差 N 个词"/"开始学习"/"去复习"/"已达标"）、`:168`（`N/7 天`）、`:205-211`、`:217-221`（中文 contentDescription）全为字面量；`R.string` 仅用于布局默认文案 | 改用 `context.getString(R.string.…)`，否则英文系统下小部件正文 100% 中文，`widget_strings` 的英文投入无效 |
| 首帧默认文案写死数值 | ⚠️ 低 | `strings.xml:252-253`：`widget_progress_default="0 / 20"`、`widget_sub_default="还差 20 个词"`，与实际 goal 无关（仅更新前瞬时可见） | 可接受，或改为 `-- / --` |
| `RemoteViews` 属性兼容性 | ⚠️ 待实机 | 布局使用 `style="?android:attr/progressBarStyleHorizontal"`、`fontFamily`、`setContentDescription`（API15+）；框架属性和 TextView 属性一般可渲染，但 `?android:attr` 在宿主主题下解析存在理论风险 | 建议 HyperOS 桌面实机确认进度条样式与字重 |

---

## 4. 快捷方式（`res/xml/shortcuts.xml`）

| 检查项 | 结果 | 证据 | 需修复 |
|---|---|---|---|
| 3 个 shortcut 是否齐全 | ✅ | `start_learn` / `review` / `exam`（`shortcuts.xml:12/28/44`） | — |
| `targetClass` 是否真实存在 | ✅ | `com.zhanci.app.ui.LearnActivity`、`com.zhanci.app.ui.ExamActivity` 均存在于 `java/com/zhanci/app/ui/` | — |
| targetClass 是否可被外部拉起 | ✅ | Manifest 中 `LearnActivity` `exported=true`、`ExamActivity` `exported=true`（:71 / :85 区块） | — |
| extra key 是否为 `"mode"` | ✅ | `shortcuts.xml:22/38`；`LearnActivity.EXTRA_MODE = "mode"`（`LearnActivity.java:61`） | — |
| 取值是否 `learn` / `review` | ✅ | `shortcuts.xml:23/39`；`MODE_LEARN="learn"`、`MODE_REVIEW="review"`（`LearnActivity.java:62-63`），`onCreate` 用 `getStringExtra(EXTRA_MODE)` 读取（`:152`） | — |
| label 是否全部 `@string` 引用 | ✅ | 6 个 label + 3 个 `shortcutDisabledMessage` 均为 `@string/shortcut_*`；对应 key 在 zh + en 均存在（§2 已核对） | — |
| icon 是否可解析 | ✅ | `ic_book` / `ic_refresh` / `ic_edit` 均存在于 `res/drawable/` | — |
| Manifest `android.app.shortcuts` 是否在 MainActivity 内 | ✅ | `AndroidManifest.xml:55-57`（MainActivity 的 `<meta-data>` 内），APK xmltree 亦确认位于 `activity .ui.MainActivity` 下、`resource=@0x7f0a0002` | — |
| 打包后 shortcuts 是否随 APK 生效 | ✅ | `dump xmltree --file res/xml/shortcuts.xml` 三个 intent 的 targetClass / extra 均正确 | — |
| 未引导用户点快捷方式的兜底 | ❌ | `LearnActivity` 全文无 `onboarded()` 判断、无跳 `OnboardingActivity`（`grep -n "onboarded\|OnboardingActivity" LearnActivity.java` 返回空）；`exam` 快捷方式亦无 extra | 建议在 `LearnActivity.onCreate` 加 `if (!store.onboarded()) → 跳 Onboarding` 守卫，否则冷启动直接进入空 deck 学习页 |
| `enabled="true"` 恒真 | ⚠️ 低 | 3 个 shortcut 均 `enabled="true"`，`shortcutDisabledMessage`（"请先完成新手引导"/"暂无可复习的单词"/"暂无可用真题"）永远不会显示，属死文案 | 可按状态 `ShortcutManager.setDynamicShortcuts/enable`（可选优化） |

---

## 5. Manifest（`app/src/main/AndroidManifest.xml`）

| 检查项 | 结果 | 证据 | 需修复 |
|---|---|---|---|
| Activity 数量 | ℹ️ 8 个 | 任务描述为 7 个，实际含 `PrivacyActivity` 共 8 个（Main / Onboarding / Learn / Translation / Exam / WordList / WordPip / Privacy） | 与任务描述对齐说明 |
| 是否残留 `screenOrientation` | ✅ 无 | Manifest 全文无该属性；`grep -rn screenOrientation app/src/main` 无命中 | — |
| 是否所有 `configChanges` 含 `density\|keyboard\|navigation` | ✅ 8/8 | 每个 Activity 均为 `orientation\|screenSize\|screenLayout\|smallestScreenSize\|density\|keyboard\|keyboardHidden\|navigation`；APK 实测位掩码 `0x1df0` = keyboard(0x10)+keyboardHidden(0x20)+navigation(0x40)+orientation(0x80)+screenLayout(0x100)+screenSize(0x400)+smallestScreenSize(0x800)+density(0x1000) | — |
| `LearnActivity` `exported=true` | ✅ | `AndroidManifest.xml:74` | — |
| `ExamActivity` `exported=true` | ✅ | `AndroidManifest.xml:88` | — |
| `WordPipActivity` `supportsPictureInPicture` | ✅ | `AndroidManifest.xml:131-137`；APK xmltree 确认 `supportsPictureInPicture=true` | — |
| application 层 3 个 meta-data | ✅ 齐全 | `LandscapeForPad`、`android.supports_size_changes`、`miui.supportAppContinuity`（:36-45），APK 中逐个可见 | — |
| `resizeableActivity` | ✅ | application 与 8 个 Activity 全部 `true` | — |
| 运行期强制竖屏 | ⚠️ 需知悉 | `util/WindowSize.java:157-170` `applyOrientation()`：长宽比 >16:9 时 `setRequestedOrientation(PORTRAIT)`，否则 `UNSPECIFIED` | Manifest 层面合规；窄长屏仍会被锁竖屏，属设计选择，请在验收说明中写明 |
| `android.supports_size_changes` 是否真实存在 | ⚠️ | 该 name 非 Android 官方 meta-data（官方为 `android:resizeableActivity` / `configChanges`） | 与小米「pId=1484/2043」文档再核对，无效则可删（无副作用） |
| `MemoryReceiver` 暴露面 | ⚠️ 低 | `exported=true` 且无 `android:permission`，任意应用可向其发送 `itgsa.intent.action.TRIM/KILL`（:112-118） | 建议加自定义 signature 级权限或改 `exported=false` |
| `dataExtractionRules` 与 minSdk | ⚠️ 低 | `minSdk=23` 使用 API31 属性 | 平台忽略，无功能影响（lint 会报 API 级别提示） |

---

## 6. 构建产物核对（`dist/ciya-1.9.0-hyperos-preview.apk`）

命令：`.toolchain/sdk/build-tools/35.0.0/aapt2.exe dump badging` / `dump resources` / `dump xmltree --file AndroidManifest.xml`

| 项 | APK 实测 | 源码 | 一致性 |
|---|---|---|---|
| package | `com.zhanci.app` | Manifest `package="com.zhanci.app"` | ✅ |
| versionCode | `11` | 源码/Manifest 无（由 `build.ps1:59` `--version-code 11` 注入） | ✅ 与构建脚本一致 |
| versionName | `1.9.0` | 由 `build.ps1:60` `--version-name 1.9.0` 注入 | ✅ |
| minSdk / targetSdk | `23` / `35` | `uses-sdk 23 / 35` | ✅ |
| compileSdk | `35`（platformBuild `15`） | `build.ps1` 平台 | ✅ |
| `supports-screens` | `'small' 'normal' 'large' 'xlarge'` | 未声明 → 全量默认 | ✅ |
| `resizeableActivity` | application + 8 Activity 全 `true` | 同 | ✅ |
| `supportsPictureInPicture` | 仅 `WordPipActivity=true` | 同 | ✅ |
| shortcuts meta-data | 在 `activity .ui.MainActivity`，`resource=@0x7f0a0002` | 同 | ✅ |
| 导出组件 | `MainActivity` / `LearnActivity` / `ExamActivity` / `ZhanCiWidgetProvider` / `MemoryReceiver` / `BootReceiver` `exported=true`；其余 `false` | 同 | ✅ |
| 权限列表 | POST_NOTIFICATIONS / RECEIVE_BOOT_COMPLETED / VIBRATE / INTERNET / ACCESS_NETWORK_STATE（5 条） | 同 | ✅ |
| `screenOrientation` | 无 | 无 | ✅ |
| `configChanges` | 全部 `0x1df0` | 同 | ✅ |
| locales | `'--_--' 'en'` | values + values-en | ⚠️ 见 §2（en 只有 273/283） |
| v31 资源变体 | `xml/zhanci_widget_info` 含 `(v31)`；v27/v31/night 样式已打包 | 同 | ✅ |
| 新布局打包 | `layout/widget_zhanci_small`、`widget_zhanci_tall`、`activity_word_pip` 均在 APK 内 | 同 | ✅ |
| 未发现的不一致 | — | — | ✅ 除「APK 早于工作区新增的 2 个 en 文件」外，**无任何 APK↔源码偏差** |

⚠️ **产物时效性**：APK 生成于 00:09，工作区 00:11 新增的 `res/values-en/a11y_strings.xml`、`res/values-en/widget_strings.xml` 以及 `MainActivity.java`、`Input.java` 的改动**均未进入该 APK**。本 APK 不能作为最终验收包。

---

## 7. 无用 / 冲突资源

| 检查项 | 结果 | 证据 | 需修复 |
|---|---|---|---|
| 同名资源重复定义（同 type 同 name 同 config） | ✅ 无 | 跨目录扫描：`mipmap/ic_launcher`、`ic_launcher_round`、`ic_launcher_foreground` 仅按密度/anydpi 分目录（正常）；`zhanci_widget_info` 仅 `xml/` + `xml-v31/`（正常）；values 变体仅按 locale/night/v27/v31 分目录（正常） | — |
| `values` 内部 key 重复 | ✅ 无 | `strings/hyperos_strings/a11y_strings/widget_strings/colors` 全部无重复 key（colors 54↔54 键集相同） | — |
| `bg_nav_rail` 是否被引用 | ✅ 已引用 | `layout/activity_main.xml:29`（`@+id/nav_rail` 的 background，大屏 ≥840dp 侧边导航） | — |
| `bg_hover_dock` 是否被引用 | ✅ 已引用 | `layout/activity_learning.xml:69`（`@+id/hover_dock` 的 background） | — |
| `ic_launcher_monochrome` 是否被 anydpi-v26 引用 | ✅ 已引用 | `mipmap-anydpi-v26/ic_launcher.xml:16` 与 `ic_launcher_round.xml:10` 的 `<monochrome android:drawable="@drawable/ic_launcher_monochrome" />` | — |
| monochrome 元素放置目录 | ⚠️ 低 | `<monochrome>` 是 API33 特性，却放在 `mipmap-anydpi-v26`；AAPT2 不报错，API26–32 一般忽略未知子标签 | 建议迁到 `mipmap-anydpi-v33`（可选） |
| 新增 drawable 是否有未使用 | ✅ 无 | 本提交仅新增 `bg_hover_dock` / `bg_nav_rail` / `ic_launcher_monochrome`，三者均被引用 | — |
| 遗留未引用资源（**非本提交新增**） | ⚠️ 低 | 12 项零引用：`anim/seamless_exit`、`drawable/bg_illustration`、`bg_nav`、`bg_slot`、`bg_spell_input`、`ic_check`、`ic_fire`、`ic_info`、`ic_search`、`ic_shield`、`ic_target`、`ic_trash` | 可后续清理，不影响验收 |
| 未使用 style | ⚠️ 低 | `Widget.ZhanCi.Card` 0 引用（其余 20 个 style 均有引用） | 可选清理 |
| 定义了但从未使用的字符串 | ❌ 2 条 | `size_rail_desc`（"应用主导航"）、`hover_dock_desc`（"主要操作"）在 `values/hyperos_strings.xml:5-6` 与 `values-en/hyperos_strings.xml:5-6` 定义，但**全工程 0 处引用**（`grep -rn` 只命中定义行）；`layout/activity_main.xml` 的 `nav_rail` 容器、`layout/activity_learning.xml` 的 `hover_dock` 容器均无 `contentDescription` | 要么给容器补 `android:contentDescription`，要么删除这 4 条（zh/en）——当前状态是「以为做了 a11y，实际没做」 |

---

## 8. 最严重的 5 条问题（按严重度）

| # | 严重度 | 问题 | 证据 | 修复建议 |
|---|---|---|---|---|
| 1 | 🔴 高 | **英文覆盖缺 10 条**：`a11y_strings.xml`(8) + `widget_strings.xml`(2) 没有 `values-en` 副本，英文系统下这 10 条回落中文（TalkBack 中文播报 + 4x4 小部件中文标题） | `git diff --name-status d39d8e3 4059fae -- app/src/main/res` 只新增 `values/a11y_strings.xml`、`values/widget_strings.xml`；`aapt2 dump resources` 中 `string/a11y_back` 等仅 `()` 配置；badging `locales: '--_--' 'en'` 且 en 条目 273/283 | 把工作区已有的 `res/values-en/a11y_strings.xml`、`res/values-en/widget_strings.xml`（键集已核对正确）纳入提交，并**重新打包** |
| 2 | 🔴 高 | **小部件文案全部硬编码中文**，`widget_strings` 的英文翻译在运行期完全不生效 | `WidgetUpdater.java:123-150`、`:168`（`"/7 天"`）、`:205-211`、`:217-221` 全为中文字面量；文件内 `R.string` 仅出现在 import | 全部替换为 `context.getString(R.string.…)`（新增 key 并补 en），或在 `widget_strings` 里扩展文案 key |
| 3 | 🟠 中 | **`size_rail_desc` / `hover_dock_desc` 是死资源**：大屏侧边导航与悬浮操作栏的 a11y 描述只定义未使用，容器无 `contentDescription` | `values/hyperos_strings.xml:5-6`、`values-en/hyperos_strings.xml:5-6` 定义；`grep -rn` 0 引用；`activity_main.xml:19-31`（nav_rail）、`activity_learning.xml:64-73`（hover_dock）无 `contentDescription` | 给两个容器补 `android:contentDescription="@string/…"`，或删除 4 条字符串 |
| 4 | 🟠 中 | **小部件 `minWidth/minHeight`(110dp) 与 `targetCell`(4x2) 不自洽**，且 `initialLayout` 固定为 4x2 布局 → 2x2 落位先渲染挤压的 4x2，老桌面默认只给 2x2 | `xml-v31/zhanci_widget_info.xml:3-6`（110dp + 4×2）、`:8`（`initialLayout=@layout/widget_zhanci`）、`xml/zhanci_widget_info.xml:3-4` | `minWidth` 提到 250dp（或 `initialLayout` 改 4x2 仅表意、按尺寸在首帧前纠正），并在 HyperOS 桌面实测 2x2/4x2/4x4 |
| 5 | 🟠 中 | **快捷方式「开始学习」绕过新手引导**：`start_learn` 直达 `LearnActivity`，而 `LearnActivity` 无 `onboarded()` 守卫，未引导用户冷启动会进空词库学习页 | `shortcuts.xml:19-23`；`grep -n "onboarded\|OnboardingActivity" LearnActivity.java` 返回空；`LearnActivity.java:150-156` 仅读 `mode` | 在 `LearnActivity.onCreate` 开头加：`if (!store.onboarded()) { startActivity(OnboardingActivity); finish(); return; }` |

**其余待办（低）**：`MemoryReceiver` 无权限保护（`AndroidManifest.xml:112-118`）；`android.supports_size_changes` 非官方 API；`<monochrome>` 建议放 `-v33`；`Widget.ZhanCi.Card` 与 12 个遗留 drawable 未引用；`widget_progress_default="0 / 20"` 首帧数值写死；3 个 shortcut 恒 `enabled="true"` 使 `shortcutDisabledMessage` 成为死文案。

---

## 9. 复现命令（只读，可直接重跑）

```bash
aapt2=./.toolchain/sdk/build-tools/35.0.0/aapt2.exe
$aapt2 dump badging dist/ciya-1.9.0-hyperos-preview.apk
$aapt2 dump resources dist/ciya-1.9.0-hyperos-preview.apk | grep -A2 "string/a11y_back\|string/widget_week_default"
$aapt2 dump xmltree --file AndroidManifest.xml dist/ciya-1.9.0-hyperos-preview.apk
$aapt2 dump xmltree --file res/xml/shortcuts.xml dist/ciya-1.9.0-hyperos-preview.apk
git diff --name-status d39d8e3 4059fae -- app/src/main/res
```
