#!/usr/bin/env python3
"""模组资源检查：JSON/YAML 能解析、资源命名合规、语言文件对齐、模型贴图引用存在。

设计阶段没有 src/ 时直接通过并说明，不假装检查了不存在的资源。
"""
import json
import pathlib
import re
import sys

root = pathlib.Path(__file__).resolve().parents[2]
errors = []
warnings = []

def rel(p):
    return p.relative_to(root)

# 1. 所有 JSON 能解析（lang、data、models、blockstates 等都在内）
json_files = [p for p in sorted(root.rglob("*.json")) if ".git" not in p.parts]
parsed = {}
for p in json_files:
    try:
        parsed[p] = json.loads(p.read_text(encoding="utf-8"))
    except Exception as e:
        errors.append(f"{rel(p)}: JSON 解析失败 {e}")

# 2. 所有 YAML 能解析（工作流、议题模板等）
try:
    import yaml
except ImportError:
    yaml = None
yaml_files = [p for p in sorted(root.rglob("*.yml")) + sorted(root.rglob("*.yaml"))
              if ".git" not in p.parts]
if yaml_files and yaml is None:
    errors.append("缺少 PyYAML，无法校验 YAML（CI 里先 pip install pyyaml）")
else:
    for p in yaml_files:
        try:
            yaml.safe_load(p.read_text(encoding="utf-8"))
        except Exception as e:
            errors.append(f"{rel(p)}: YAML 解析失败 {e}")

# 3. 资源命名：assets/ 与 data/ 下路径必须全小写，只用字母数字下划线连字符点斜杠
#    Minecraft 资源路径大写或带空格在部分平台会直接找不到文件。
name_re = re.compile(r"^[a-z0-9_.\-/]+$")
res_root = root / "src" / "main" / "resources"
if res_root.is_dir():
    for p in sorted(res_root.rglob("*")):
        if p.is_file():
            rp = p.relative_to(res_root).as_posix()
            if not name_re.match(rp):
                errors.append(f"{rel(p)}: 资源路径必须全小写且不含空格等字符")
    # 命名空间目录提醒：assets/<modid>/、data/<modid>/
    for kind in ("assets", "data"):
        d = res_root / kind
        if d.is_dir():
            for ns in sorted(d.iterdir()):
                if ns.is_dir() and not re.match(r"^[a-z0-9_.\-]+$", ns.name):
                    errors.append(f"{rel(ns)}: 命名空间不合规")
else:
    print("暂无 src/main/resources，跳过资源命名检查（M1 工程骨架待落地）")

# 4. 语言文件：值必须是字符串；en_us 与 zh_cn 键对齐（缺键只警告，允许先写一种语言）
lang_dirs = list(root.rglob("assets/*/lang"))
for lang_dir in lang_dirs:
    langs = {}
    for p in sorted(lang_dir.glob("*.json")):
        data = parsed.get(p)
        if isinstance(data, dict):
            langs[p.stem] = set(data)
            for k, v in data.items():
                if not isinstance(v, str):
                    errors.append(f"{rel(p)}: 语言键 {k} 的值不是字符串")
    if "en_us" in langs and "zh_cn" in langs:
        for missing in sorted(langs["en_us"] - langs["zh_cn"]):
            warnings.append(f"{rel(lang_dir)}: zh_cn 缺键 {missing}")
        for missing in sorted(langs["zh_cn"] - langs["en_us"]):
            warnings.append(f"{rel(lang_dir)}: en_us 缺键 {missing}")

# 5. 模型贴图引用：aethelzero 命名空间的贴图文件必须存在
for p, data in parsed.items():
    if "/models/" not in p.as_posix() or not isinstance(data, dict):
        continue
    textures = data.get("textures")
    if not isinstance(textures, dict):
        continue
    for key, value in textures.items():
        if not isinstance(value, str) or value.startswith("#"):
            continue
        if ":" in value:
            ns, path = value.split(":", 1)
        else:
            ns, path = "minecraft", value
        if ns != "aethelzero":
            continue
        tex = res_root / "assets" / ns / "textures" / (path + ".png")
        if not tex.exists():
            errors.append(f"{rel(p)}: 贴图引用不存在 {value}（{key}）")

for w in warnings:
    print(f"::warning::{w}")
if errors:
    print("\n".join(errors))
    sys.exit(1)
print(f"资源检查通过（JSON {len(json_files)} 个，YAML {len(yaml_files)} 个）")
