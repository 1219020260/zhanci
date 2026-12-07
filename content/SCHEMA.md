# 手写单词本转录规范（阶段 1）

来源：`单词/` 下 32 张手写笔记照片，按文件名排序编号 p01–p32。
为方便阅读，已生成每条 3 张横向高清切片：`work/bands/p01_b1.jpg` … `p32_b3.jpg`。
切片上下有重叠；若一行被切断，请结合重叠部分和相邻切片判读。

## 输出文件
- p01–p08 → `content/raw/pages_01_08.json`
- p09–p16 → `content/raw/pages_09_16.json`
- p17–p24 → `content/raw/pages_17_24.json`
- p25–p32 → `content/raw/pages_25_32.json`

UTF-8、标准 JSON（不允许注释、尾逗号）。每写完一页就更新文件，避免丢失。

## JSON 结构
```json
{
  "pages": [
    {
      "page": 5,
      "header": "2018 (二) Section II Part A Text 2",
      "entries": [
        {
          "term": "despite",
          "pos": "prep.",
          "meaning": "尽管；虽然",
          "note": "",
          "kind": "word",
          "confidence": "high"
        }
      ]
    }
  ]
}
```

字段：
- page：页码（整数，1–32）
- header：页面顶部标题/文章出处，没有就空字符串
- term：英文词条，小写（专有名词保留大写）；变体形式尽量还原为原形，如 "prepared - prepare" 取 `prepare`
- pos：词性，可选 n. / v. / adj. / adv. / prep. / conj. / pron. / num. / int. / phr.，不确定或没有就空字符串
- meaning：中文释义，保留笔记里的全部义项，用 `；` 分隔；不要混入英文
- note：可选补充（原文语境、搭配、变体说明等），中文，≤40 字，没有就空字符串
- kind：`word`（单个单词）或 `phrase`（短语/搭配）
- confidence：`high` / `medium` / `low`（字迹看不清而推断时用 medium/low）

## 转录规则
1. 一行里常有多个「英文 中文」词条，必须拆成多条。例如：
   `despite 尽管，虽然 common 普遍的、常见的` → 两条。
2. 词性括注（v.) (n.) (adj.) 从 term 中剥离放进 pos。中文里的括注保留在释义里。
3. 只收录可复用的单词、固定搭配、短语。纯语法/句子结构分析、整句翻译、纯中文批注不要单独成条；
   若属于某词条的语境，可放进该词条的 note。
   例如 `those who do not 原文：那些没有(选择间隔年)的学生`、`who do not (定语从句)=...` 属于语法分析，可跳过。
4. 不要编造。看不清的词宁可标 low 并写最可能的拼写；完全无法辨认的条目不要写。
5. 不要补充音标、例句、emoji（后续阶段统一生成）。
6. 同一页同一 term 只保留一条，合并不同义项；跨页重复没关系。
7. 核对英文拼写与中文释义，不要漏掉页面上的条目；每页大致会有 10–40 条。

## 自检
写完运行：
```
python "<项目目录>\work\tools\validate_raw.py" "<项目目录>\content\raw\pages_XX_YY.json" --pages X-Y
```
要求输出 `OK`。有错误必须修到通过。最后报告：每页条数、总条数、不确定条目数。