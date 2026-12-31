#!/usr/bin/env python3
"""检查 Markdown 内部链接与基本格式。"""
import pathlib
import re
import sys

root = pathlib.Path(__file__).resolve().parents[2]
errors = []

for md in sorted(root.rglob("*.md")):
    if ".git" in md.parts:
        continue
    text = md.read_text(encoding="utf-8")
    rel = md.relative_to(root)
    for target in re.findall(r"\[[^\]]*\]\(([^)]+)\)", text):
        target = target.strip().strip("<>").split("#")[0].split(" ")[0]
        if not target or target.startswith(("http://", "https://", "mailto:")):
            continue
        if not (md.parent / target).exists():
            errors.append(f"{rel}: 链接不存在 {target}")
    if text and not text.endswith("\n"):
        errors.append(f"{rel}: 文件末尾缺换行")
    for i, line in enumerate(text.splitlines(), 1):
        if line.rstrip() != line:
            errors.append(f"{rel}:{i}: 行尾有空格")

if errors:
    print("\n".join(errors))
    sys.exit(1)
print("文档检查通过")
