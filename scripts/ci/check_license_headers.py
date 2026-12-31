#!/usr/bin/env python3
"""许可证头检查（可选、只警告不拦截）：Java 源文件建议带 SPDX 标识。

代码 LGPL-3.0。没有 Java 文件时直接通过。
"""
import pathlib

root = pathlib.Path(__file__).resolve().parents[2]
java_files = [p for p in sorted(root.rglob("*.java")) if ".git" not in p.parts]
missing = []
for p in java_files:
    head = p.read_text(encoding="utf-8", errors="ignore")[:2000]
    if "SPDX-License-Identifier" not in head and "LGPL" not in head:
        missing.append(p.relative_to(root))

for p in missing:
    print(f"::warning file={p}::缺许可证头，建议加 // SPDX-License-Identifier: LGPL-3.0-only")
print(f"许可证头检查完成（Java 文件 {len(java_files)} 个，缺头 {len(missing)} 个，只警告）")
