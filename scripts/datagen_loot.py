#!/usr/bin/env python3
"""方块战利品表 Datagen：从 AethelZero.java 注册表生成 loot_table/blocks/*.json。

用法：python3 scripts/datagen_loot.py           # 重新生成
      python3 scripts/datagen_loot.py --check   # CI 校验生成结果与仓库一致
特殊掉落（矿石、台阶双层、门下半）在 SPECIAL 里声明，不手搓 JSON。
"""
import json
import pathlib
import re
import sys

root = pathlib.Path(__file__).resolve().parents[1]
java = (root / "src/main/java/com/aethelzero/AethelZero.java").read_text(encoding="utf-8")
blocks = re.findall(r'registerBlock\("([a-z0-9_]+)"', java)
out_dir = root / "src/main/resources/data/aethelzero/loot_table/blocks"

# 特殊掉落：block -> (掉落物品, 数量, 额外条件)
SPECIAL = {
    "glow_crystal_ore": ("glow_crystal", 2, None),
    "rusted_copper_ore": ("rusted_copper_ingot", 1, None),
}


def loot_for(block):
    item, count, _ = SPECIAL.get(block, (block, 1, None))
    entry = {"type": "minecraft:item", "name": f"aethelzero:{item}"}
    functions = []
    if count != 1:
        functions.append({"function": "minecraft:set_count", "count": count})
    if block.endswith("_slab"):
        functions.append({
            "function": "minecraft:set_count",
            "count": 2,
            "conditions": [{
                "condition": "minecraft:block_state_property",
                "block": f"aethelzero:{block}",
                "properties": {"type": "double"},
            }],
        })
    if functions:
        entry["functions"] = functions
    conditions = [{"condition": "minecraft:survives_explosion"}]
    if block.endswith("_door"):
        # 门只在下半掉落，避免上下两半各掉一个
        conditions.append({
            "condition": "minecraft:block_state_property",
            "block": f"aethelzero:{block}",
            "properties": {"half": "lower"},
        })
    return {
        "type": "minecraft:block",
        "pools": [{"rolls": 1, "entries": [entry], "conditions": conditions}],
    }


def render(block):
    return json.dumps(loot_for(block), indent=2, ensure_ascii=False) + "\n"


def main():
    check = "--check" in sys.argv
    errors = []
    for block in blocks:
        path = out_dir / f"{block}.json"
        expected = render(block)
        if check:
            if not path.exists():
                errors.append(f"缺战利品表 {path.relative_to(root)}（跑 scripts/datagen_loot.py 生成）")
            elif path.read_text(encoding="utf-8") != expected:
                errors.append(f"战利品表与生成结果不一致 {path.relative_to(root)}（跑 scripts/datagen_loot.py 重新生成）")
        else:
            path.parent.mkdir(parents=True, exist_ok=True)
            path.write_text(expected, encoding="utf-8")
    extra = {p.stem for p in out_dir.glob("*.json")} - set(blocks)
    for name in sorted(extra):
        errors.append(f"战利品表无对应注册方块 loot_table/blocks/{name}.json")
    if errors:
        print("\n".join(errors))
        sys.exit(1)
    print(f"战利品表 Datagen {'校验' if check else '生成'}通过（{len(blocks)} 个方块）")


if __name__ == "__main__":
    main()
