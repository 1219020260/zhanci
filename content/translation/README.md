# 考研翻译 · 易混词与同义替换

「词芽」（原词芽）App 新增题型「句子翻译四选一」的题库，共 **60 题**。每题给出 1 句考研阅读/翻译风格的英文，配 4 个中文译文选项，只有一项准确完整；重点训练**易混词辨析**、**同义替换短语**和**常见翻译陷阱**（否定、比较、虚拟、倒装、让步、指代、时态）。

## 文件说明

- `items.json`：题库，唯一数据源（App 判分与解析都从这里取）。
- `stats.json`：题数、话题分布、易混/同义点覆盖、答案位置分布、自检结果与 10 题抽样复核记录。
- `README.md`：本说明。

本目录只放内容文件，不含脚本、构建产物或 App 代码；不要在这里改动任何 App/UI/版本/git 文件。

## 数据格式

顶层结构：

```json
{
  "id": "kaoyan-translation",
  "name": "考研翻译 · 易混词与同义替换",
  "items": [ /* 题目数组，按 id 升序 */ ]
}
```

每条题目的字段（**字段名与顺序固定，不要增删**）：

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `id` | string | `tr` + 三位序号，全局唯一、连续（tr001–tr060） |
| `sentence` | string | 英文原句，1–2 句、20–55 词，考研语境（学术/社会/经济/教育/科技/环境），不口语化 |
| `answer` | string | 准确、通顺、无漏译、无增译的中文译文 |
| `options` | string[4] | 4 个中文选项；`answer` **恰好出现 1 次**，其余 3 项是针对性误译，选项之间不重复 |
| `explanation` | string | 1–3 句中文解析，点明易混词/同义替换/语法点/翻译陷阱 |
| `tags` | string[1–3] | `tags[0]` 为主考点；必须含 1 个话题标签：`学术`/`社会`/`经济`/`教育`/`科技`/`环境`；可选第 3 个语法/逻辑标签 |
| `level` | string | 固定为 `考研` |

示例（tr013）：

```json
{
  "id": "tr013",
  "sentence": "The old factory lies abandoned near the river, where waste has lain untouched for years, and residents now demand that the company lay out a credible plan for cleanup.",
  "answer": "这座旧工厂弃置在河边，那里的废弃物多年来一直无人处理，居民们现在要求公司制定一份可信的清理方案。",
  "options": [
    "这座旧工厂位于河边的废弃地，废弃物多年无人触碰，居民现在要求公司摆放出一份可信的清理计划。",
    "这座旧工厂弃置在河边，废弃物多年来一直堆在那里无人处理，居民如今要求公司铺设一份可信的清理方案。",
    "这座旧工厂位于河边，废弃物多年来一直无人处理，而居民现在要求公司隐瞒一份可信的清理方案。",
    "这座旧工厂弃置在河边，那里的废弃物多年来一直无人处理，居民们现在要求公司制定一份可信的清理方案。"
  ],
  "explanation": "lie 作“位于、处于（某状态）”解时过去式 lay、过去分词 lain；lay 是及物动词“放置、制定”，过去式与过去分词均为 laid。lies abandoned、has lain untouched、lay out a plan 三处分别对应，不能混用。",
  "tags": ["lie/lay", "环境", "定语从句"],
  "level": "考研"
}
```

## 内容概况

- **60 题**，id 为 tr001–tr060；正确答案在 A/B/C/D 四个位置各 15 题，无固定位置规律。
- 句子 21–34 词（平均 24.8 词），1 句为主，全部为考研阅读/翻译风格的长难句，无四六级口语化句子。
- 覆盖 **60 个主考点**：14 组核心易混词全部覆盖（affect/effect、adapt/adopt、principal/principle、imply/infer、economic/economical、historic/historical、considerable/considerate、alternate/alternative、comprehensive/comprehensible、respectable/respectful/respective、sensible/sensitive、rise/raise、lie/lay、assure/ensure/insure），另含 accept/except、compliment/complement、moral/morale、personal/personnel、credible/credulous/creditable、industrial/industrious、effective/efficient、uninterested/disinterested、access/excess、conscience/conscious、incident/incidence、precede/proceed、source/resource、neglect/ignore/overlook、amount/number、favorable/favorite、continual/continuous 等易混组。
- 同义替换/短语/语法点：account for/attribute to、give rise to/result from、be subject to/be subjected to、in terms of/with regard to、rather than/other than、anything but/nothing but、let alone、cannot...too、the last + 名词、not until 倒装、much as 让步、provided that/unless、not so much A as B、no less than/no more than、otherwise 虚拟、but for 虚拟、at the expense of、lose sight of、take...for granted、in the light of、be bound to/be liable to、distinguish A from B、comply with/conform to、in that、while 让步、if anything、on the grounds that、more than + 形容词、as such 等。完整清单与对应题号见 `stats.json` 的 `pointCoverage`。
- 话题分布：学术 11、社会 16、经济 9、教育 9、科技 9、环境 6。
- 干扰项设计原则：每题 3 个错误项分别对应目标易混词误用、同义短语方向/搭配混淆、否定/比较/时态/逻辑连接误读中的不同错误；均保持与正确项相近的长度与语域，不做无依据乱写。

## 如何新增题目

1. 在 `items.json` 的 `items` 数组末尾追加一条（不要改已有题目的 id 或顺序）。
2. `id` 顺延：当前 60 题，下一条为 `tr061`；保持唯一且连续。
3. 写 `sentence`：1–2 句、20–55 词；语法与拼写必须正确；让目标易混词/短语在句中自然出现，避免为了考词而硬造句子。
4. 写 `answer`：先保证忠实（不增译、不漏译、时态/否定/比较关系准确），再润色为通顺中文。
5. 写 3 个干扰项：分别为目标点设计可解释的错误（例如把 effect 当动词、把 result from 译反、漏掉 hardly/never、把比较对象对调）；避免明显乱写或与正确项仅差标点。
6. 写 `explanation`：第 1 句说明考点（易混词/同义替换/语法），第 2 句点出本句的具体陷阱；不超过 3 句。
7. 写 `tags`：`tags[0]` 用 `词A/词B` 或简短考点名；必须加一个话题标签（学术/社会/经济/教育/科技/环境）；可选第 3 个语法或逻辑标签。
8. 自查后在 `stats.json` 中更新题数、话题分布、`pointCoverage`、`checks` 等字段，并在 `sampleReview` 中记录抽样复核。

## 校验规则

新增后逐条核对：

- 顶层 `id`/`name` 保持不变；`items` 数量与 `stats.json` 一致。
- `id` 唯一、连续、形如 `trNNN`；`sentence` 全局不重复。
- `sentence` 20–55 词、以大写字母开头、以 `.`/`!`/`?` 结尾。
- `options` 恰好 4 项且互不重复；`answer` 在 `options` 中恰好出现 1 次。
- `tags` 1–3 个且含 1 个话题标签；`explanation` 1–3 句；`level` 均为 `考研`。
- 文件为 UTF-8 无 BOM，JSON 可被标准解析器解析。

可用下面的 Node 脚本快速自查（在仓库根目录执行；不要把它保存进本目录）：

```bash
node -e "const fs=require("fs");const d=JSON.parse(fs.readFileSync("content/translation/items.json","utf8"));const w=s=>s.trim().split(/\s+/).filter(Boolean).length;const e=[];const ids=new Set(),ss=new Set();d.items.forEach((x,i)=>{if(ids.has(x.id))e.push(x.id+" id重复");ids.add(x.id);if(ss.has(x.sentence))e.push(x.id+" 句子重复");ss.add(x.sentence);const n=w(x.sentence);if(n<20||n>55)e.push(x.id+" 词数"+n);if(x.options.length!==4||new Set(x.options).size!==4)e.push(x.id+" 选项");if(x.options.filter(o=>o===x.answer).length!==1)e.push(x.id+" 答案次数");if(x.tags.length<1||x.tags.length>3)e.push(x.id+" 标签");});console.log(e.length?e.join("\n"):"OK "+d.items.length+" items");"
```

## 自检记录

- 自动化校验：**60/60 通过（0 错误）**；id 连续唯一、句子唯一、选项均 4 项且答案恰好 1 次、解析句数合规、话题标签齐全、UTF-8 无 BOM、JSON 可解析。
- 抽样人工复核 10 题：`tr001`、`tr008`、`tr012`、`tr014`、`tr019`、`tr023`、`tr025`、`tr030`、`tr037`、`tr058`，逐题核对 sentence / answer / options / explanation，**10/10 通过**。
- 复核中改进：重写 `tr012`、`tr014`、`tr025`、`tr046` 的部分干扰项表述，使错误更明确、避免可被误读为正确。
- 明细见 `stats.json` 的 `checks`、`sampleReview`、`pointCoverage`、`topicDistribution` 字段。

## 边界

- 仅维护 `content/translation/` 下的 `items.json`、`README.md`、`stats.json`；不改 App/UI/构建/版本/git/README/docs/dist。
- App 接入时按 `options` 顺序展示即可：`answer` 用于判分，`explanation` 用于反馈，`tags` 可用于专题筛选或错题归因。