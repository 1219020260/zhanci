# 练习册配套单词（第二词书）

本目录的 `deck.json` 由用户提供的《练习册配套单词页》PDF（37 页）解析而来，用于 App 的第二本词书。

## 数据概况

- 来源：37 页；第 1 页 40 词，第 2–37 页每页 2 个 Lesson × 40 词
- Lesson 1–73，共 **2920** 个词条，无跨页重复
- 字段：`term`（小写英文）、`pos`（标准化词性）、`meaning`（中文释义）、`page`（1–37）、`lesson`（Lesson N）
- 可选 `note`：变体拼写/搭配；已从释义中剥离英文噪声

## 解析与校验

- 使用 PDF 文字层坐标（旋转页面分栏）逐行对齐「单词 ↔ 释义」，不是简单按行切分
- 每页单词数 = 释义数；每 Lesson 40 词；页脚 Lesson/页码噪声已剔除
- 详细统计见 `stats.json`；字段与构建方式见 [content/SCHEMA.md](../SCHEMA.md)

## 构建

构建时 `build.ps1` 会复制 `content/workbook/deck.json` → `app/src/main/assets/workbook.json`，App 与手写词库分开加载。
