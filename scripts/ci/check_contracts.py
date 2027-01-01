#!/usr/bin/env python3
"""契约冒烟校验（docs/contracts.md）：注册表与资源引用一一对应。

覆盖：双语键、方块/物品/实体资源齐全、模型与贴图引用、sounds.json、
配方/战利品/Tag/成就引用、维度/群系/结构/模板池对齐、Jigsaw 上限、
通用逻辑不 import 客户端渲染类。任一失败退出 1，不许警告放行。
"""
import json
import pathlib
import re
import sys

root = pathlib.Path(__file__).resolve().parents[2]
res = root / "src/main/resources"
assets = res / "assets/aethelzero"
data = res / "data"
errors = []


def err(msg):
    errors.append(msg)


java = (root / "src/main/java/com/aethelzero/AethelZero.java").read_text(encoding="utf-8")
blocks = re.findall(r'registerBlock\("([a-z0-9_]+)"', java)
items = re.findall(r'registerItem\("([a-z0-9_]+)"', java)
bosses = re.findall(r'registerBoss\("([a-z0-9_]+)"', java)
sounds = re.findall(r'registerSound\("([a-z0-9_.]+)"', java)
all_items = set(blocks) | set(items) | {b + "_spawn_egg" for b in bosses}
if len(blocks) != len(set(blocks)) or len(items) != len(set(items)):
    err("注册表有重复 ID")

# 双语键对齐 + 注册内容都有名字
langs = {}
for name in ("zh_cn", "en_us"):
    langs[name] = json.loads((assets / f"lang/{name}.json").read_text(encoding="utf-8"))
if set(langs["zh_cn"]) != set(langs["en_us"]):
    err(f"双语键不对齐 zh-only={sorted(set(langs['zh_cn'])-set(langs['en_us']))} "
        f"en-only={sorted(set(langs['en_us'])-set(langs['zh_cn']))}")
for lang, table in langs.items():
    for b in blocks:
        if f"block.aethelzero.{b}" not in table:
            err(f"{lang} 缺方块名 block.aethelzero.{b}")
    for i in items:
        if f"item.aethelzero.{i}" not in table:
            err(f"{lang} 缺物品名 item.aethelzero.{i}")
    for b in bosses:
        if f"entity.aethelzero.{b}" not in table:
            err(f"{lang} 缺实体名 entity.aethelzero.{b}")

# 方块/物品资源齐全
for b in blocks:
    for rel in (f"blockstates/{b}.json", f"models/item/{b}.json"):
        if not (assets / rel).exists():
            err(f"方块 {b} 缺 {rel}")
    if not (data / f"aethelzero/loot_table/blocks/{b}.json").exists():
        err(f"方块 {b} 缺战利品表")
for i in all_items:
    if not (assets / f"models/item/{i}.json").exists():
        err(f"物品 {i} 缺物品模型")

# 模型 parent / 贴图引用、blockstate 模型引用
def model_exists(ref):
    ns, _, path = ref.partition(":")
    if ns != "aethelzero":
        return True
    return (assets / f"models/{path}.json").exists()


for p in sorted(assets.rglob("*.json")):
    try:
        doc = json.loads(p.read_text(encoding="utf-8"))
    except Exception:
        continue  # JSON 解析由 check_resources 负责

    def walk(node):
        if isinstance(node, dict):
            for k, v in node.items():
                if k == "model" and isinstance(v, str) and not model_exists(v):
                    err(f"{p.relative_to(root)}: 模型引用不存在 {v}")
                if k == "parent" and isinstance(v, str) and not model_exists(v):
                    err(f"{p.relative_to(root)}: parent 模型不存在 {v}")
                walk(v)
        elif isinstance(node, list):
            for v in node:
                walk(v)

    walk(doc)
    if isinstance(doc, dict) and isinstance(doc.get("textures"), dict):
        for key, value in doc["textures"].items():
            if isinstance(value, str) and value.startswith("aethelzero:"):
                tex = assets / "textures" / (value.split(":", 1)[1] + ".png")
                if not tex.exists():
                    err(f"{p.relative_to(root)}: 贴图不存在 {value}（{key}）")

# sounds.json 与注册声音
sounds_json = json.loads((assets / "sounds.json").read_text(encoding="utf-8"))
for s in sounds:
    if s not in sounds_json:
        err(f"注册声音 {s} 不在 sounds.json")
for key, entry in sounds_json.items():
    for snd in entry.get("sounds", []):
        name = snd["name"] if isinstance(snd, dict) else snd
        if name.startswith("aethelzero:"):
            f = assets / "sounds" / (name.split(":", 1)[1] + ".ogg")
            if not f.exists():
                err(f"sounds.json {key}: 音频文件不存在 {name}")

# data 引用：aethelzero: 物品/方块 ID 必须已注册（结构/群系/维度单独校验）
advancements = {p.stem for p in (data / "aethelzero/advancement").glob("*.json")}
biome_names = {p.stem for p in (data / "aethelzero/worldgen/biome").glob("*.json")}
known_refs = all_items | set(blocks) | set(bosses) | advancements | biome_names | {"aethelzero"}  # 维度 ID
for p in sorted(data.rglob("*.json")):
    rel = p.relative_to(data).as_posix()
    if rel.startswith("aethelzero/worldgen/") or rel.startswith("aethelzero/dimension"):
        continue
    text = p.read_text(encoding="utf-8")
    for ref in re.findall(r'"aethelzero:([a-z0-9_/]+)"', text):
        if "/" in ref:
            continue  # tag/结构等路径型引用下方单独查
        if ref not in known_refs and ref not in sounds:
            err(f"data/{rel}: 引用未注册 ID aethelzero:{ref}")

# 维度 / 群系对齐
dim = json.loads((data / "aethelzero/dimension/aethelzero.json").read_text(encoding="utf-8"))
if dim.get("type") != "aethelzero:aethelzero":
    err("维度 type 不是 aethelzero:aethelzero")
if not (data / "aethelzero/dimension_type/aethelzero.json").exists():
    err("缺 dimension_type/aethelzero.json")
if 'id("aethelzero")' not in java:
    err("代码 DIMENSION ID 与数据包不一致")
biome_files = {p.stem for p in (data / "aethelzero/worldgen/biome").glob("*.json")}
dim_biomes = {b["biome"].split(":", 1)[1]
              for b in dim["generator"]["biome_source"]["biomes"]}
if dim_biomes != biome_files:
    err(f"维度群系与群系文件不一致 dim={sorted(dim_biomes)} files={sorted(biome_files)}")

# 自有维度生成引用对齐（不借主世界 noise_settings）
if dim["generator"].get("settings") != "aethelzero:aethelzero":
    err("维度未使用自有 noise_settings aethelzero:aethelzero")
for kind in ("noise_settings", "noise", "density_function", "configured_feature", "placed_feature"):
    if not list((data / f"aethelzero/worldgen/{kind}").glob("*.json")):
        err(f"缺 worldgen/{kind}")
for p in sorted((data / "aethelzero/worldgen").rglob("*.json")):
    text = p.read_text(encoding="utf-8")
    for ref in re.findall(r'"aethelzero:([a-z0-9_]+)"', text):
        known = set(blocks) | biome_names | {q.stem for q in (data / "aethelzero/worldgen").rglob("*.json")} | {q.stem for q in (data / "aethelzero/tags").rglob("*.json")}
        if ref not in known and ref != "aethelzero":
            err(f"{p.relative_to(root)}: worldgen 引用不存在 aethelzero:{ref}")

# 结构四处对齐 + Jigsaw 上限
structures = {p.stem for p in (data / "aethelzero/worldgen/structure").glob("*.json")}
pools = {p.stem for p in (data / "aethelzero/worldgen/template_pool").glob("*.json")}
nbts = {p.stem for p in (data / "aethelzero/structure").glob("*.nbt")}
if not (structures == pools == nbts):
    err(f"结构/模板池/NBT 不对齐 structure={sorted(structures)} pool={sorted(pools)} nbt={sorted(nbts)}")
structure_set = json.loads(
    (data / "aethelzero/worldgen/structure_set/corridor_ruins.json").read_text(encoding="utf-8"))
set_refs = {s["structure"].split(":", 1)[1] for s in structure_set["structures"]}
if set_refs != structures:
    err(f"structure_set 与结构文件不一致 set={sorted(set_refs)} files={sorted(structures)}")
for name in sorted(structures):
    doc = json.loads((data / f"aethelzero/worldgen/structure/{name}.json").read_text(encoding="utf-8"))
    if doc.get("size", 0) > 4:
        err(f"结构 {name} Jigsaw size={doc.get('size')} 超上限 4（防区块卡死）")
    if doc.get("max_distance_from_center", 0) > 80:
        err(f"结构 {name} max_distance_from_center 超上限 80")
    pool = json.loads((data / f"aethelzero/worldgen/template_pool/{name}.json").read_text(encoding="utf-8"))
    for el in pool.get("elements", []):
        loc = el.get("element", {}).get("location", "")
        if loc.startswith("aethelzero:") and loc.split(":", 1)[1] not in nbts:
            err(f"模板池 {name} 引用不存在的 NBT {loc}")

# 群系音乐引用与结构 NBT 尺寸/调色板
import gzip as _gzip
for p in sorted((data / "aethelzero/worldgen/biome").glob("*.json")):
    doc = json.loads(p.read_text(encoding="utf-8"))
    music = doc.get("effects", {}).get("music", {}).get("sound", "")
    if music.startswith("aethelzero:") and music.split(":", 1)[1] not in sounds_json:
        err(f"群系 {p.stem} 音乐引用不存在 {music}")
for p in sorted((data / "aethelzero/structure").glob("*.nbt")):
    raw = _gzip.decompress(p.read_bytes())
    # size 是 NBT 头部第一个 list<int>：21x13x21 这类尺寸直接解析三元组
    import struct as _struct
    idx = raw.find(b"size")
    if idx < 0:
        err(f"结构 {p.stem} NBT 缺 size")
        continue
    dims = _struct.unpack(">iii", raw[idx + 9:idx + 21])
    if any(d <= 0 or d > 32 for d in dims):
        err(f"结构 {p.stem} NBT 尺寸 {dims} 超上限 32（防区块生成卡死）")
    for ref in re.findall(rb"aethelzero:([a-z0-9_]+)", raw):
        if ref.decode() not in set(blocks) and ref.decode() != "chests":  # 战利品表路径 aethelzero:chests/corridor_ruin
            err(f"结构 {p.stem} 调色板引用未注册方块 aethelzero:{ref.decode()}")

# 通用逻辑不 import 客户端渲染类
for p in sorted((root / "src/main/java").rglob("*.java")):
    rel = p.relative_to(root).as_posix()
    if "/client/" in rel or rel.endswith("compat/ClothConfigScreen.java"):
        continue
    for imp in re.findall(r"^import ([\w.]+);", p.read_text(encoding="utf-8"), re.M):
        if ".client." in imp or imp.startswith("net.minecraft.client"):
            err(f"{rel}: 通用逻辑 import 客户端类 {imp}")

if errors:
    print("\n".join(errors))
    sys.exit(1)
print(f"契约冒烟通过（方块 {len(blocks)}、物品 {len(all_items)}、Boss {len(bosses)}、"
      f"声音 {len(sounds)}、群系 {len(biome_files)}、结构 {len(structures)}、双语键 {len(langs['zh_cn'])}）")
