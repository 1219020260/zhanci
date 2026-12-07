#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""斩词仓库轻量校验（push / PR 时由 .github/workflows/repository-checks.yml 调用）。

只做静态、离线、无副作用的校验，不构建 APK（构建依赖本地 Windows 工具链）：

1. 安全：被跟踪文件中不得出现签名密钥、keystore、密码文件、手写原图、本地工具链目录。
2. JSON：仓库内所有被跟踪的 .json 文件必须能被解析。
3. 词库：校验 content/final/deck.json 与 app/src/main/assets/deck.json 的结构与词条数，
   content/workbook/deck.json 入仓后自动纳入校验（37 页 / 2920 词）。
4. 隐私政策：docs/privacy-policy.html 必须存在且是完整 HTML（用于 GitHub Pages 公网 URL）。
5. 文档链接：README.md 中的相对链接必须指向仓库内真实存在的文件。
6. 卫生：跟踪文件体积提醒、.gitignore 敏感文件规则检查。

本地运行：python .github/scripts/validate_repo.py（Windows 可用仓库外的 Python 3）。
退出码：0 通过；1 存在致命问题。
"""

import json
import os
import re
import subprocess
import sys
from pathlib import Path
from urllib.parse import unquote

ROOT = Path(__file__).resolve().parents[2]

ERRORS = []
WARNINGS = []
PASSED = []


def ok(msg):
    PASSED.append(msg)
    print("[OK]   " + msg)


def warn(msg):
    WARNINGS.append(msg)
    print("[WARN] " + msg)


def fail(msg):
    ERRORS.append(msg)
    print("[FAIL] " + msg)


def tracked_files():
    try:
        out = subprocess.run(
            ["git", "ls-files", "-z"],
            cwd=str(ROOT),
            check=True,
            capture_output=True,
        )
    except (OSError, subprocess.CalledProcessError) as exc:
        fail("无法读取被跟踪文件列表（git ls-files 失败）：%s" % exc)
        return []
    return [p for p in out.stdout.decode("utf-8", "replace").split("\0") if p]


def read_text(rel_path):
    return (ROOT / rel_path).read_text(encoding="utf-8")


# ---------------------------------------------------------------- 1. 安全审计

SECRET_SUFFIXES = {".jks", ".keystore", ".bks", ".p12", ".pfx", ".pem", ".key"}
FORBIDDEN_TOP_DIRS = {"keystore", "单词", ".toolchain", "work", "build"}
IMAGE_SUFFIXES = {".png", ".jpg", ".jpeg", ".webp", ".heic", ".bmp", ".gif"}
ALLOWED_IMAGE_PREFIXES = ("app/src/main/res/", "dist/", "docs/")
LARGE_FILE_BYTES = 5 * 1024 * 1024
PRIVATE_KEY_MARKERS = (
    "BEGIN RSA PRIVATE KEY",
    "BEGIN PRIVATE KEY",
    "BEGIN OPENSSH PRIVATE KEY",
    "BEGIN EC PRIVATE KEY",
)


def check_tracked_files(files):
    if not files:
        fail("被跟踪文件列表为空，无法审计")
        return
    ok("被跟踪文件 %d 个" % len(files))

    secret_hits = []
    image_hits = []
    large = []
    for rel in files:
        parts = rel.split("/")
        suffix = Path(rel).suffix.lower()
        if suffix in SECRET_SUFFIXES:
            secret_hits.append(rel)
        if "keystore" in rel.lower() and rel not in (".gitignore",):
            secret_hits.append(rel)
        if parts[0] in FORBIDDEN_TOP_DIRS:
            secret_hits.append(rel)
        if suffix in IMAGE_SUFFIXES and not rel.startswith(ALLOWED_IMAGE_PREFIXES):
            image_hits.append(rel)
        try:
            size = (ROOT / rel).stat().st_size
        except OSError:
            continue
        if size > LARGE_FILE_BYTES:
            large.append("%s (%.1f MB)" % (rel, size / 1024.0 / 1024.0))

    if secret_hits:
        fail("发现疑似密钥/私有目录文件：%s" % ", ".join(secret_hits[:10]))
    else:
        ok("未发现 keystore / 私钥 / .toolchain / work / 手写原图目录")

    if image_hits:
        fail(
            "图片文件必须位于 app/src/main/res/、dist/ 或 docs/ 下，疑似私人图片：%s"
            % ", ".join(image_hits[:10])
        )
    else:
        ok("图片仅出现在应用资源 / dist / docs 允许目录")

    if large:
        warn("超过 5 MB 的被跟踪文件：%s" % ", ".join(large))

    # 文本文件中不得出现私钥块（仅扫描 < 2 MB 的常见文本后缀）
    text_suffixes = {".md", ".txt", ".json", ".yml", ".yaml", ".xml", ".java", ".ps1", ".py", ".html", ".gitignore"}
    key_hits = []
    for rel in files:
        # 本脚本源码包含待检测关键字本身，跳过以免误报
        if rel == ".github/scripts/validate_repo.py":
            continue
        suffix = Path(rel).suffix.lower()
        if suffix and suffix not in text_suffixes:
            continue
        try:
            if (ROOT / rel).stat().st_size > 2 * 1024 * 1024:
                continue
            text = read_text(rel)
        except (OSError, UnicodeDecodeError):
            continue
        for marker in PRIVATE_KEY_MARKERS:
            if marker in text:
                key_hits.append("%s (%s)" % (rel, marker))
    if key_hits:
        fail("文本文件中出现私钥块：%s" % ", ".join(key_hits[:5]))
    else:
        ok("文本文件中未发现私钥块")

    # 敏感文件忽略规则（防止下次误提交）
    try:
        ignore = read_text(".gitignore")
    except OSError:
        ignore = ""
    missing_rules = [rule for rule in ("*.jks", "keystore/", ".toolchain/", "work/", "单词/") if rule not in ignore]
    if missing_rules:
        warn(".gitignore 缺少敏感路径规则：%s" % ", ".join(missing_rules))
    else:
        ok(".gitignore 已覆盖 keystore / .toolchain / work / 手写原图目录")


# ---------------------------------------------------------------- 2. JSON 解析

def check_json(files):
    json_files = [f for f in files if f.lower().endswith(".json")]
    broken = []
    for rel in json_files:
        try:
            json.loads(read_text(rel))
        except json.JSONDecodeError as exc:
            broken.append("%s（第 %d 行第 %d 列：%s）" % (rel, exc.lineno, exc.colno, exc.msg))
        except (OSError, UnicodeDecodeError) as exc:
            broken.append("%s（读取失败：%s）" % (rel, exc))
    if broken:
        fail("JSON 解析失败：%s" % "；".join(broken[:10]))
    else:
        ok("全部 %d 个被跟踪 JSON 文件可解析" % len(json_files))


# ---------------------------------------------------------------- 3. 词库校验

def load_deck(rel_path):
    try:
        data = json.loads(read_text(rel_path))
    except FileNotFoundError:
        fail("词库文件缺失：%s" % rel_path)
        return None
    except (json.JSONDecodeError, UnicodeDecodeError) as exc:
        fail("词库文件无法解析：%s（%s）" % (rel_path, exc))
        return None
    if not isinstance(data, dict):
        fail("词库文件顶层必须是 JSON 对象：%s" % rel_path)
        return None
    return data


def validate_deck(rel_path, label, min_words, page_range, require_kind=False):
    data = load_deck(rel_path)
    if data is None:
        return

    if not isinstance(data.get("id"), str) or not data["id"].strip():
        fail("%s：缺少非空字符串字段 id" % label)
    if not isinstance(data.get("name"), str) or not data["name"].strip():
        fail("%s：缺少非空字符串字段 name" % label)

    words = data.get("words")
    if not isinstance(words, list) or not words:
        fail("%s：words 必须是非空数组" % label)
        return
    if len(words) < min_words:
        fail("%s：词条数 %d 低于预期下限 %d" % (label, len(words), min_words))

    bad = []
    kinds = {}
    pages = set()
    lessons = set()
    for index, word in enumerate(words):
        if not isinstance(word, dict):
            bad.append("#%d 不是对象" % index)
            continue
        term = word.get("term")
        meaning = word.get("meaning")
        if not isinstance(term, str) or not term.strip():
            bad.append("#%d term 缺失或为空" % index)
        if not isinstance(meaning, str) or not meaning.strip():
            bad.append("#%d meaning 缺失或为空" % index)
        kind = word.get("kind")
        if kind is not None:
            kinds[kind] = kinds.get(kind, 0) + 1
        if require_kind and kind not in ("word", "phrase"):
            bad.append("#%d kind 非法：%r" % (index, kind))
        page = word.get("page")
        if page is not None:
            pages.add(page)
            if page_range is not None:
                low, high = page_range
                if isinstance(page, bool) or not isinstance(page, int) or not (low <= page <= high):
                    bad.append("#%d page 非法：%r" % (index, page))
        lesson = word.get("lesson")
        if isinstance(lesson, str) and lesson.strip():
            lessons.add(lesson)

    if len(bad) > 5:
        fail("%s：%d 条记录结构异常（示例：%s）" % (label, len(bad), "；".join(bad[:5])))
    elif bad:
        fail("%s：%d 条记录结构异常（%s）" % (label, len(bad), "；".join(bad)))
    else:
        ok("%s：%d 条词条，结构完整" % (label, len(words)))

    summary = "    - %s：共 %d 条" % (label, len(words))
    if kinds:
        summary += "，类型 " + "、".join("%s %d" % (k, v) for k, v in sorted(kinds.items()))
    if pages:
        valid_pages = [p for p in pages if isinstance(p, int) and not isinstance(p, bool)]
        if valid_pages:
            summary += "，页码 %d–%d（%d 页）" % (min(valid_pages), max(valid_pages), len(set(valid_pages)))
    if lessons:
        summary += "，%d 个 Lesson" % len(lessons)
    print(summary)


def check_decks(files):
    final_deck = "content/final/deck.json"
    asset_deck = "app/src/main/assets/deck.json"
    workbook_deck = "content/workbook/deck.json"

    if final_deck not in files:
        fail("缺少最终词库 %s" % final_deck)
    validate_deck(final_deck, "content/final/deck.json", min_words=900, page_range=(1, 32), require_kind=True)

    if asset_deck not in files:
        fail("缺少打包用词库 %s（构建脚本会从 content/final/deck.json 复制）" % asset_deck)
    validate_deck(asset_deck, "app/src/main/assets/deck.json", min_words=900, page_range=(1, 32), require_kind=True)

    # 打包词库应与最终词库一致（build.ps1 构建时自动 Copy-Item）
    try:
        final_bytes = (ROOT / final_deck).read_bytes()
        asset_bytes = (ROOT / asset_deck).read_bytes()
        if final_bytes == asset_bytes:
            ok("assets/deck.json 与 content/final/deck.json 完全一致")
        else:
            warn("assets/deck.json 与 content/final/deck.json 不一致；请用构建脚本重新生成或确认是否遗漏复制")
    except OSError:
        pass

    if (ROOT / workbook_deck).exists():
        validate_deck(workbook_deck, "content/workbook/deck.json", min_words=2800, page_range=(1, 37))
    else:
        warn("content/workbook/deck.json 尚未入仓，第二词书暂不参与校验（入仓后自动生效）")


# ---------------------------------------------------------------- 4. 隐私政策

def check_privacy_policy():
    rel_path = "docs/privacy-policy.html"
    if not (ROOT / rel_path).exists():
        fail("缺少隐私政策静态页 %s（GitHub Pages 公网 URL 依赖它）" % rel_path)
        return
    try:
        text = read_text(rel_path)
    except (OSError, UnicodeDecodeError) as exc:
        fail("隐私政策无法读取：%s" % exc)
        return
    problems = []
    if "<!doctype html" not in text.lower() and "<html" not in text.lower():
        problems.append("不是完整 HTML")
    if "</html>" not in text.lower():
        problems.append("缺少 </html> 结束标签")
    if "隐私政策" not in text:
        problems.append("正文缺少“隐私政策”标题")
    if len(text) < 500:
        problems.append("内容过短（%d 字符）" % len(text))
    if problems:
        fail("隐私政策静态页异常：%s" % "，".join(problems))
    else:
        ok("隐私政策静态页完整（%d 字符）" % len(text))

    internal_refs = re.findall(r'(?:href|src)\s*=\s*"(?!#|https?://|mailto:|data:)([^"]+)"', text)
    if internal_refs:
        warn("隐私政策引用了相对路径资源，发布到 GitHub Pages 后可能失效：%s" % ", ".join(internal_refs[:5]))


# ---------------------------------------------------------------- 5. README 链接

def check_readme_links():
    rel_path = "README.md"
    if not (ROOT / rel_path).exists():
        fail("缺少 README.md")
        return
    text = read_text(rel_path)
    targets = re.findall(r"!?\[[^\]]*\]\(([^)\s]+)\)", text)
    checked = 0
    broken = []
    for target in targets:
        target = target.strip().strip("<>")
        if target.startswith(("http://", "https://", "mailto:", "#")):
            continue
        path_part = unquote(target.split("#")[0].split("?")[0])
        if not path_part:
            continue
        checked += 1
        if not (ROOT / path_part).exists():
            broken.append(target)
    if broken:
        fail("README.md 中 %d 个相对链接失效：%s" % (len(broken), ", ".join(broken[:10])))
    else:
        ok("README.md 的 %d 个相对链接全部有效" % checked)


# ---------------------------------------------------------------- 汇总

def main():
    print("== 斩词仓库校验（%s）==" % ROOT)
    files = tracked_files()
    check_tracked_files(files)
    check_json(files)
    check_decks(files)
    check_privacy_policy()
    check_readme_links()

    print("")
    print("== 结果：通过 %d 项，警告 %d 项，失败 %d 项 ==" % (len(PASSED), len(WARNINGS), len(ERRORS)))

    summary_path = os.environ.get("GITHUB_STEP_SUMMARY")
    if summary_path:
        lines = ["## 斩词仓库校验", ""]
        lines.append("- 通过：%d 项" % len(PASSED))
        lines.append("- 警告：%d 项" % len(WARNINGS))
        lines.append("- 失败：%d 项" % len(ERRORS))
        if WARNINGS:
            lines.append("")
            lines.append("### 警告")
            lines.extend("- " + item for item in WARNINGS)
        if ERRORS:
            lines.append("")
            lines.append("### 失败")
            lines.extend("- " + item for item in ERRORS)
        try:
            with open(summary_path, "a", encoding="utf-8") as handle:
                handle.write("\n".join(lines) + "\n")
        except OSError:
            pass

    if ERRORS:
        print("[FAIL] 存在 %d 项致命问题，请修复后重新提交。" % len(ERRORS))
        return 1
    print("[OK] 全部校验通过。")
    return 0


if __name__ == "__main__":
    sys.exit(main())
