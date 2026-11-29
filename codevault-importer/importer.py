import json
import re
import sys

import requests

from sources import API_BASE, SOURCES


def fetch_markdown(url: str) -> str:
    """下载 markdown 原文 带简单重试

    失败时抛异常交给上层决定是否继续
    """
    headers = {"User-Agent": "codevault-importer/1.0"}
    for attempt in range(3):
        try:
            resp = requests.get(url, headers=headers, timeout=30)
            resp.raise_for_status()
            return resp.text
        except requests.RequestException as exc:
            if attempt == 2:
                raise exc
    return ""


def extract_note_from_comment(line: str, lang: str) -> str | None:
    """从代码注释行提取注解文本

    只认行首注释 剔除 shebang 与编码声明
    """
    stripped = line.strip()
    if lang == "python":
        if stripped.startswith("#"):
            note = stripped.lstrip("#").strip()
            if note and not note.startswith("!") and not note.startswith("-*-"):
                return note
    else:
        if stripped.startswith("//"):
            note = stripped.lstrip("/").strip()
            if note:
                return note
    return None


def parse_markdown(text: str, lang: str, source: str, source_url: str, default_category: str) -> list[dict]:
    """解析 markdown 为片段列表

    标题作为片段标题 一级标题作为分类 代码块作为内容
    代码里的注释行自动生成行注解
    """
    snippets = []
    lines = text.split("\n")
    current_title = ""
    current_category = default_category
    desc_lines: list[str] = []
    in_code = False
    code_lines: list[str] = []

    def flush_snippet(title: str, category: str, description: str) -> None:
        content = "\n".join(code_lines).rstrip()
        if len(content) < 10 or len(content) > 8000:
            return
        if not title:
            return
        line_notes = []
        for idx, code_line in enumerate(code_lines):
            note = extract_note_from_comment(code_line, lang)
            if note and len(note) <= 500:
                line_notes.append({"lineNo": idx + 1, "note": note})
        snippets.append({
            "title": title.strip()[:120],
            "lang": lang,
            "category": category.strip()[:50],
            "description": description.strip()[:500],
            "content": content,
            "tags": "",
            "source": source,
            "sourceUrl": source_url,
            "lines": line_notes,
        })

    for line in lines:
        if line.strip().startswith("```"):
            if in_code:
                flush_snippet(current_title, current_category, " ".join(desc_lines))
                in_code = False
                code_lines = []
                desc_lines = []
            else:
                in_code = True
                code_lines = []
            continue
        if in_code:
            code_lines.append(line)
            continue
        if line.startswith("#"):
            heading = line.lstrip("#").strip()
            if not heading:
                continue
            level = len(line) - len(line.lstrip("#"))
            if level == 1:
                # 一级标题与语言同名时归到默认分类 避免出现 python/Python
                if heading.lower() == lang:
                    current_category = default_category
                else:
                    current_category = heading
                current_title = heading
            else:
                current_title = heading
            desc_lines = []
            continue
        if line.strip():
            desc_lines.append(line.strip())

    return snippets


def post_snippets(snippets: list[dict]) -> dict:
    """分批上传到后端 每批 200 条"""
    total_inserted = 0
    total_skipped = 0
    batch = 200
    for i in range(0, len(snippets), batch):
        chunk = snippets[i:i + batch]
        resp = requests.post(
            url=f"{API_BASE}/snippet/import",
            json=chunk,
            headers={"Content-Type": "application/json"},
            timeout=60,
        )
        resp.raise_for_status()
        body = resp.json()
        if body.get("code") != 0:
            print(f"导入失败 {body.get('message')}")
            sys.exit(1)
        data = body.get("data", {})
        total_inserted += data.get("inserted", 0)
        total_skipped += data.get("skipped", 0)
        print(f"已提交 {min(i + batch, len(snippets))}/{len(snippets)} 新增 {total_inserted} 跳过 {total_skipped}")
    return {"inserted": total_inserted, "skipped": total_skipped, "total": len(snippets)}


def main() -> None:
    """主流程 逐个数据源抓取解析上传"""
    print("CodeVault 数据导入器 开始")
    grand_total = 0
    grand_inserted = 0
    for source in SOURCES:
        lang = source["lang"]
        print(f"抓取 {source['source']} ({lang})")
        text = fetch_markdown(source["url"])
        snippets = parse_markdown(
            text=text,
            lang=lang,
            source=source["source"],
            source_url=source["url"],
            default_category=source["default_category"],
        )
        print(f"解析出 {len(snippets)} 个片段")
        result = post_snippets(snippets)
        grand_total += result["total"]
        grand_inserted += result["inserted"]
    print(f"完成 共 {grand_total} 条 新增 {grand_inserted} 条")


if __name__ == "__main__":
    main()
