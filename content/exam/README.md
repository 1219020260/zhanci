# 考研英语二 · 阅读真题（2010–2026）

「词芽」App「考研英语二真题」题库的内容数据：**68 篇**阅读、**340 道**四选一小题，覆盖 **2010–2026** 年（每年 4 篇，每篇 5 题）。每题保留英文原文、4 个选项与正确答案，文章点击可查词。

## 一、文件说明

- `kaoyan2.json`：唯一数据源（构建时 `build.ps1` 会复制为 `app/src/main/assets/exam2.json`，由 `ExamRepository` 读取）。
- `stats.json`：题量/年份/答案分布/内容长度等统计，以及校验结果（`checks`）、重复检测、清洗记录、原文排版差异清单（`originalTextAnomalies`）、5 篇抽样复核（`sampleReview`）。
- `README.md`：本说明。

本目录只放内容文件，不含脚本、构建产物或 App 代码；不要改动 App/UI/构建/git 文件。

## 二、数据格式

顶层字段：

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `extractedAt` | string | 数据整理日期 `2026-12-07` |
| `exam` | string | 固定为「考研英语二」 |
| `years` | int[17] | `[2010, …, 2026]` 连续年份 |
| `passages` | array | 68 篇阅读，按 `year` 升序、`textNum` 升序排列 |

`passages[]` 每篇字段：

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `id` | string | `ky2-<年份>-t<篇号>`，如 `ky2-2010-t1`；全局唯一 |
| `year` | int | 2010–2026 |
| `textNum` | int | 1–4，对应该年第几篇阅读 |
| `topic` | string | 话题标注：经济/教育/科技/环境/社会/健康/心理/法律/文化/其他 |
| `difficulty` | string | 难度标注：简单/中等/困难 |
| `content` | string | 英文原文，UTF-8；**段落之间用一个空行（`\n\n`）分隔**，保留原段落 |
| `questions` | object[5] | 5 道题，题号按篇递增 |
| `answers` | string[5] | 逐题答案速查，与 `questions[].answer` 顺序一致 |

`questions[]` 每题字段：

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `num` | int | 题号 21–40（第 1 篇 21–25 … 第 4 篇 36–40） |
| `stem` | string | 题干，与整理前数据逐字一致 |
| `options` | string[4] | 选项，保留 `A.`/`B.`/`C.`/`D.` 前缀与原文文本 |
| `answer` | string | 正确项字母，A/B/C/D 之一，对应 `options` 序号（A→options[0]） |

示例（节选，`content` 仅示开头）：

```json
{
  "id": "ky2-2010-t1",
  "year": 2010,
  "textNum": 1,
  "topic": "经济",
  "difficulty": "简单",
  "content": "The longest bull run in a century of art-market history ended on a dramatic note …",
  "questions": [
    {
      "num": 21,
      "stem": "In the first paragraph, Damien Hirst’s sale was referred to as “a last victory” because.",
      "options": ["A. the art market had witnessed a succession of victories", "B. the auctioneer finally got the two pieces at the highest bids", "C. Beautiful Inside My Head Forever won over all masterpieces", "D. it was successfully made just before the world financial crisis"],
      "answer": "D"
    }
  ],
  "answers": ["D", "A", "B", "C", "C"]
}
```

> `content` 的段落以空行分隔；JSON 中即 `\n\n`。App 端按空行渲染段落。

## 三、清洗规则

只做**空白规范化**，不改写文字：

- 统一换行为 LF；逐行去除行首/行尾空白；合并连续空格与制表符；把 3 个以上连续换行压缩为 1 个空行；去掉标点前的多余空格；整体 `trim`。
- **保留原段落换行**（原文段落之间本来就为空行），不合并、不重排段落。
- 不改拼写、大小写、标点符号本身、引号方向与段落顺序；题干、选项与答案逐字保留，`answers` 与 `questions[].answer` 相互校验一致。
- 实际改动只有 2 处（各删 1 个标点前空格）：`ky2-2020-t1` 的 `she says .` → `she says.`，`ky2-2020-t2` 的 `trade in them .They` → `trade in them.They`；其余 66 篇正文与整理前数据逐字一致。
- 原始数据中的排版差异（2022 年 4 篇引号方向、个别引号/句号旁缺或多空格、全角括号与全角 `＄`、3 处软连字符等）**保持原样**，清单见 `stats.json` 的 `originalTextAnomalies`。

## 四、如何校验

生成时已执行 25 项校验，全部通过，结果见 `stats.json` 的 `checks`（`stats.sampleReview` 记录了 5 篇抽样逐字段对照整理前数据，全部 `originalMatch: true`）。核心校验项：

1. 文件为 UTF-8、**无 BOM**、LF 换行，可被 `JSON.parse` 解析；
2. `years` 为 2010–2026 连续 17 年；`passages` 68 篇；每年 4 篇、`textNum` 1–4 各 1 篇；每篇 5 题、共 340 题；
3. 题号 21–40 按篇递增且跨年一致；`id` 唯一且与 `year`/`textNum` 对应；
4. `answer` ∈ {A,B,C,D}，且 `options[字母序号]` 以该字母加 `.` 开头；每题 4 个选项、选项互不重复；
5. `answers` 与逐题 `answer` 完全一致；`content`/题干/选项/话题/难度非空；
6. 无重复文章、无完全重复题目、无重复题号；`content` 保留段落且无异常空白；
7. 答案分布 A 79 / B 90 / C 83 / D 88（合计 340）。

需要重新校验时，可在仓库根目录新建 `check-exam2.mjs` 并运行 `node check-exam2.mjs`：

```js
import { readFileSync } from 'node:fs';

const raw = readFileSync('content/exam/kaoyan2.json');
if (raw[0] === 0xef && raw[1] === 0xbb && raw[2] === 0xbf) throw new Error('BOM found');
const d = JSON.parse(raw.toString('utf8'));
const years = Array.from({ length: 17 }, (_, i) => 2010 + i);
if (JSON.stringify(d.years) !== JSON.stringify(years)) throw new Error("years");
if (d.passages.length !== 68) throw new Error("passage count");

const ids = new Set();
let total = 0;
for (const p of d.passages) {
  if (ids.has(p.id)) throw new Error("duplicate id: " + p.id);
  ids.add(p.id);
  if (p.questions.length !== 5) throw new Error("question count: " + p.id);
  if (p.answers.join(",") !== p.questions.map(q => q.answer).join(",")) throw new Error("answers: " + p.id);
  for (const q of p.questions) {
    total++;
    const i = "ABCD".indexOf(q.answer);
    if (i < 0 || !q.options[i] || !q.options[i].startsWith(q.answer + ".")) throw new Error("answer/option: " + p.id + "-" + q.num);
    if (!q.stem.trim()) throw new Error("empty stem: " + p.id + "-" + q.num);
  }
}
if (total !== 340) throw new Error("total questions");
console.log("OK:", d.passages.length, "passages /", total, "questions");
```

## 五、注意事项

- `kaoyan2.json` 是 App 的唯一数据源，**不要手改字段名/顺序/文件路径**；新增或修正内容后必须同步重算 `stats.json`（题量、分布、`checks`、`encoding.sha256` 等）。
- 保存时保持 **UTF-8 无 BOM、LF 换行、2 空格缩进**；部分编辑器/脚本会自动加 BOM 或转 CRLF，提交前请检查。
- 后续如有内容更新，需重跑全部校验并更新 `extractedAt` 与 `stats.json` 中的校验记录。当前输出 `kaoyan2.json` SHA-256 `1a0b3d9a09766826dca5f36d92512582762098366a184d1afacf51a8fd25b63d`（320802 字节）。
- 2010–2026 年内容按年份标注整理；近年的整理版可能与权威版本在个别标点/拼写上有差异，发现差异请核对权威版本后修正并重跑校验。
- App 判分读取 `questions[].answer`；`answers` 只是冗余速查字段，修改时两处必须保持一致。

---

数据整理：2026-12-07 · 内容文件仅在本目录（`content/exam/`）内维护
