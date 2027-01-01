#!/usr/bin/env python3
"""AethelZero 贴图重绘：原版/暮色森林式像素风。

方块与物品 16x16，实体 64x64 人形布局。深描边、每种材质三四档明暗、
左上光源、少量抖动。不是高清图缩小，是一张一张按像素画模板重绘。
用法：python3 scripts/redraw_textures.py [--sheet /tmp/sheet.png]
资产许可见 ASSETS_LICENSE.md（保留所有权利）。
"""
import os
import sys

from PIL import Image, ImageDraw, ImageFont

ROOT = os.path.join(os.path.dirname(__file__), "..",
                    "src/main/resources/assets/aethelzero/textures")

# ---- 色板：每种材质 4 档（亮/中/暗/深） ----
MAT = {
    "alloy":  [(216, 232, 255), (143, 179, 232), (90, 127, 188), (62, 88, 140)],
    "copper": [(226, 150, 102), (196, 120, 80), (156, 86, 58), (110, 58, 42)],
    "stone":  [(178, 188, 186), (140, 152, 152), (108, 120, 122), (78, 90, 94)],
    "chrono": [(226, 196, 255), (176, 132, 232), (128, 84, 196), (88, 54, 142)],
    "spore":  [(200, 244, 164), (130, 206, 106), (84, 156, 74), (52, 108, 52)],
    "glow":   [(196, 255, 242), (104, 228, 208), (44, 164, 164), (26, 110, 118)],
    "berry":  [(214, 162, 240), (162, 102, 208), (116, 64, 164), (80, 42, 118)],
    "wood":   [(196, 178, 140), (164, 144, 106), (128, 108, 76), (94, 76, 52)],
    "gold":   [(252, 226, 140), (240, 204, 110), (205, 160, 70), (160, 118, 44)],
    "paper":  [(246, 238, 214), (232, 218, 182), (206, 188, 146), (168, 148, 108)],
    "dark":   [(96, 102, 124), (66, 72, 94), (44, 48, 66), (28, 30, 44)],
}
OUTLINE = (26, 28, 40, 255)
HANDLE = [(140, 98, 62), (110, 74, 44), (80, 52, 30)]
VERDIGRIS = (96, 168, 150, 255)
RED = (214, 64, 56, 255)


def rgba(c):
    return c + (255,) if len(c) == 3 else c


def render(rows, mat, accent="gold"):
    """rows: 16x16 字符图。1-4 材质档，o 描边，G/g 强调色，W/w/V 木柄，. 透明。"""
    pal = {
        ".": (0, 0, 0, 0), "o": OUTLINE,
        "1": rgba(MAT[mat][0]), "2": rgba(MAT[mat][1]),
        "3": rgba(MAT[mat][2]), "4": rgba(MAT[mat][3]),
        "G": rgba(MAT[accent][1]), "g": rgba(MAT[accent][2]),
        "W": rgba(HANDLE[0]), "w": rgba(HANDLE[1]), "V": rgba(HANDLE[2]),
        "u": VERDIGRIS, "R": RED,
    }
    assert len(rows) == 16, rows
    im = Image.new("RGBA", (16, 16))
    for y, r in enumerate(rows):
        assert len(r) == 16, (y, r)
        for x, ch in enumerate(r):
            im.putpixel((x, y), pal[ch])
    return im


# ---- 物品模板（剑刃与护手、把手连成一体，不脱节） ----
SWORD = [
    "..............o.", ".............o1o", "............o12o",
    "...........o1234", "..........o1234.", ".........o1234..",
    "........o1234...", ".......o1234....", "......oG234.....",
    "..o..oGG44......", ".oGoogGoo.......", "oWWoowo.........",
    ".oWWwo..........", "..oWWwo.........", "...oVVo.........",
    "....oo..........",
]
PICKAXE = [
    "....oooooooo....", "..oo11111122oo..", ".o111oooooo223o.",
    ".o11o......o33o.", "..oo...oWWo..oo.", "......oWWo......",
    ".....oWWo.......", "....oWWo........", "...oWWo.........",
    "..oWWo..........", ".oWWo...........", "oWWo............",
    "oVVo............", ".oo.............", "................",
    "................",
]
AXE = [
    "....oooooooo....", "..oo11111111oo..", ".o111122222333o.",
    ".o11122222333o..", "..o12222oWWoo...", "...oo22oWWo.....",
    "......oWWo......", ".....oWWo.......", "....oWWo........",
    "...oWWo.........", "..oWWo..........", ".oWWo...........",
    "oWWo............", "oVVo............", ".oo.............",
    "................",
]
SHOVEL = [
    "..........oooo..", ".........o1111o.", ".........o1122o.",
    "........o11223o.", "........o12233o.", ".......oWoo33o..",
    "......oWWo.oo...", ".....oWWo.......", "....oWWo........",
    "...oWWo.........", "..oWWo..........", ".oWWo...........",
    "oWWo............", "oVVo............", ".oo.............",
    "................",
]
HOE = [
    "....oooooooo....", "...o11111111o...", "...oooooo1223o..",
    ".......oWWo23o..", "......oWWo.o3o..", ".....oWWo...oo..",
    "....oWWo........", "...oWWo.........", "..oWWo..........",
    ".oWWo...........", "oWWo............", "oVVo............",
    ".oo.............", "................", "................",
    "................",
]
HELMET = [
    "................",
    "................",
    ".....oooooo.....",
    "....o1111144o...",
    "...o111GGGG44o..",
    "..o11122222444o.",
    "..o11222222344o.",
    "..o12222223344o.",
    "..o22222223344o.",
    "..o22oooooo44o..",
    "..o22o....o44o..",
    "..o32o....o44o..",
    "...oo......oo...",
    "................",
    "................",
    "................",
]
CHESTPLATE = [
    "................",
    "..ooo......ooo..",
    ".o111oooooo222o.",
    ".o111111112222o.",
    "..o1111222223o..",
    "..o1112222223o..",
    "..o11222GG223o..",
    "..o12222GG233o..",
    "..o2222223333o..",
    "..o2222333333o..",
    "..o2223333334o..",
    "..o2233334444o..",
    "...oooooooooo...",
    "................",
    "................",
    "................",
]
LEGGINGS = [
    "................",
    "..oooooooooooo..",
    ".oGGGGGGGGGGGGGo",
    ".o111122223333o.",
    ".o111122223333o.",
    ".o1111o....o333o",
    ".o111o.....o333o",
    ".o1122o....o334o",
    ".o122o.....o334o",
    ".o122o.....o344o",
    ".o222o.....o444o",
    ".o222o.....o444o",
    "..oooo.....oooo.",
    "................",
    "................",
    "................",
]
BOOTS = [
    "................", "................", "...oooo..oooo...",
    "..o111o.o333o...", "..o111o.o333o...", "..o122o.o334o...",
    "..o122o.o334o...", "..o122o.o334o...", "..o222o.o444o...",
    ".o12222oo33444o.", ".o222222o44444o.", ".oooooooooooooo.",
    "................", "................", "................",
    "................",
]
INGOT = [
    "................",
    "................",
    "................",
    "....oooooooo....",
    "...o111111114o..",
    "..o11GGGGG2244o.",
    ".o111222222334o.",
    "o1122222223334o.",
    "o12222222233344o",
    "o22222222333444o",
    ".oooooooooooooo.",
    "................",
    "................",
    "................",
    "................",
    "................",
]
NUGGET = [
    "................", "................", "................",
    "................", "................", ".....oooo.......",
    "....o1112o......", "...o112223o.....", "...o122233o.....",
    "....o2233o......", ".....oooo.......", "................",
    "................", "................", "................",
    "................",
]
SHARD = [
    ".......oo.......", "......o11o......", "......o112o.....",
    ".....o1112o.....", ".....o1122o.....", "....o111223o....",
    "....o112233o....", "...o1112233o....", "...o1122333o....",
    "...o1223334o....", "....o22334o.....", "....o2334o......",
    ".....o34o.......", "......oo........", "................",
    "................",
]
CORE = [
    ".....oooooo.....",
    "...oo111111oo...",
    "..o1112222223o..",
    ".o111222222333o.",
    ".o11222GG22233o.",
    "o1122GGGGGG233o.",
    "o1222GG11GG333o.",
    "o1222G1111G333o.",
    "o2222G1111G333o.",
    "o2222GGGGGG333o.",
    ".o2222GG22333o..",
    ".o22222222333o..",
    "..o22333333o....",
    "...oo3333oo.....",
    ".....oooooo.....",
    "................",
]
KEY = [
    "...oooo.........", "..o1111o........", ".o11oo11o.......",
    ".o1o..o1o.......", "..o1111o........", "...o22o.........",
    "....o22o........", ".....o22o.......", "......o22o......",
    ".......o22oo....", "........o22o....", ".........o22oo..",
    "..........o2o...", "..........oo....", "................",
    "................",
]
COMPASS = [
    ".....oooooo.....", "...ooGGGGGGoo...", "..oGGooooooGGo..",
    ".oGo11111111oGo.", ".oGo111RR111oGo.", "oGo1111RR111oGo.",
    "oGo11111R111oGo.", "oGo11111oo11oGo.", "oGo1111oWW1oGo..",
    "oGo111oWW111oGo.", ".oGo11oW1111oGo.", ".oGo11111111oGo.",
    "..oGGooooooGGo..", "...ooGGGGGGoo...", ".....oooooo.....",
    "................",
]
BOOK = [
    "................",
    "...ooooooooooo..",
    "..o44411111111o.",
    "..o44o111GG111o.",
    "..o44o11GooG11o.",
    "..o44o11Go1o11o.",
    "..o44o11GooG11o.",
    "..o44o111GG111o.",
    "..o44o11111111o.",
    "..o44o22222222o.",
    "..o44422222222o.",
    "...ooooooooooo..",
    "................",
    "................",
    "................",
    "................",
]
PAGE = [
    "................", "..oooooooooooo..", ".o111111111111o.",
    ".o11GGGGGGGG11o.", ".o111111111111o.", ".o11wwwwwwww11o.",
    ".o111111111111o.", ".o11wwwwww1111o.", ".o111111111111o.",
    ".o11wwwwwwww11o.", ".o111111111111o.", ".o11wwww111111o.",
    ".o111111111111o.", "..oooooooooooo..", "................",
    "................",
]
RELIC = [
    ".......oo.......", "......oGGo......", ".....oGooGo.....",
    "....oo1111oo....", "...o11122221o...", "...o112GG221o...",
    "..o112GGGG221o..", "..o122GGGG221o..", "..o1222GG2221o..",
    "...o22222221o...", "...o22233321o...", "....oo3333oo....",
    ".....oooooo.....", "................", "................",
    "................",
]
STEW = [
    "....o..o..o.....",
    "...o..o..o......",
    "................",
    "..oooooooooooo..",
    ".o111122223333o.",
    ".o1GG2222GG333o.",
    "..oooooooooooo..",
    "..oWWWWWWWWWWo..",
    "...oWwwwwwwwwWo.",
    "...oWwwwwwwwwWo.",
    "....oWwwwwwwWo..",
    ".....oooooooo...",
    "................",
    "................",
    "................",
    "................",
]
FRUIT = [
    ".......oo.......", "......oFFo......", ".....oFffHo.....",
    "....oooffoo.....", "...oo111111oo...", "..o1112222233o..",
    "..o1122222333o..", ".o111222223333o.", ".o112222233333o.",
    ".o12222233333o..", "..o222233333o...", "..oo2233333oo...",
    "....oooooooo....", "................", "................",
    "................",
]
BERRY = [
    ".......oo.......", "......oFFo......", ".....oFffHo.....",
    "....oooffoo.....", "...oo111111oo...", "..o1112222233o..",
    "..o1122222333o..", ".o111222223333o.", ".o112222233333o.",
    ".o12222233333o..", "..o222233333o...", "..oo2233333oo...",
    "....oooooooo....", "................", "................",
    "................",
]
CLUSTER = [
    "................", "....oooo........", "...o1111o..oo...",
    "..o112221o.o11o.", "..o122221oo122o.", "...oooooo.o22o..",
    ".....oWo...oo...", ".....oWo..oWo...", "..oo.oWo..oWo...",
    ".o11ooWo..oWo...", ".o122oWo.oWWo...", "..ooooWWooWWo...",
    "....oWWWWWWo....", "....oooooooo....", "................",
    "................",
]
WARD = [
    ".....oooooo.....", "...oo111111oo...", "..o1112222223o..",
    ".o1112GGGG2233o.", ".o112GGFFGG233o.", "o1122GFFFFG233o.",
    "o1222GFFFFG333o.", "o12222GGGG2333o.", ".o22222222333o..",
    ".o22222222333o..", "..o22233333o....", "..o2233333o.....",
    "...o33333o......", "....o333o.......", ".....ooo........",
    "................",
]
SAP = [
    ".......oo.......", "......o11o......", "......o112o.....",
    ".....o1112o.....", ".....o1122o.....", "....o111223o....",
    "....o112233o....", "...o1112233o....", "...o1122333o....",
    "...o1223333o....", "....o22333o.....", "....oo333oo.....",
    ".....ooooo......", "................", "................",
    "................",
]
BOTTLE = [
    "......oooo......", ".....oWWWWo.....", "......o11o......",
    "......o11o......", ".....oo11oo.....", "....o111111o....",
    "...o11111111o...", "...o12222233o...", "...o12222233o...",
    "...o22222233o...", "...o22223333o...", "...o22233333o...",
    "....o223333o....", "....oooooooo....", "................",
    "................",
]
DISC = [
    ".....oooooo.....", "...ooKKKKKKoo...", "..oKKkkkkkkKKo..",
    ".oKkk......kkKo.", ".oKk..oooo..kKo.", "oKk..o1111o..kKo",
    "oKk..o1221o..kKo", "oKk..o1221o..kKo", "oKk..o1111o..kKo",
    ".oKk..oooo..kKo.", ".oKkk......kkKo.", "..oKKkkkkkkKKo..",
    "...ooKKKKKKoo...", ".....oooooo.....", "................",
    "................",
]
# BERRY/FRUIT/WARD/CLUSTER 里 F/f/H 是孢光绿，单独补进色板
EXTRA = {"F": rgba(MAT["spore"][0]), "f": rgba(MAT["spore"][1]),
         "H": rgba(MAT["spore"][3]), "K": (40, 40, 48, 255),
         "k": (72, 72, 88, 255), "L": (240, 255, 220, 255)}


def render2(rows, mat, accent="gold"):
    im = render(rows, mat, accent) if not any(
        ch in EXTRA for r in rows for ch in r) else None
    if im is not None:
        return im
    pal = {".": (0, 0, 0, 0), "o": OUTLINE,
           "1": rgba(MAT[mat][0]), "2": rgba(MAT[mat][1]),
           "3": rgba(MAT[mat][2]), "4": rgba(MAT[mat][3]),
           "G": rgba(MAT[accent][1]), "g": rgba(MAT[accent][2]),
           "W": rgba(HANDLE[0]), "w": rgba(HANDLE[1]), "V": rgba(HANDLE[2]),
           "u": VERDIGRIS, "R": RED, **EXTRA}
    im = Image.new("RGBA", (16, 16))
    for y, r in enumerate(rows):
        assert len(r) == 16, (y, r)
        for x, ch in enumerate(r):
            im.putpixel((x, y), pal[ch])
    return im


# ---- 方块：结构化像素画（砖缝/板缝/树皮/矿石簇），不是噪点糊图 ----
def block(kind, mat, accent="gold"):
    m = [rgba(c) for c in MAT[mat]]
    a = [rgba(c) for c in MAT[accent]]
    im = Image.new("RGBA", (16, 16))
    px = im.load()
    for y in range(16):
        for x in range(16):
            c = m[1]
            if kind == "stone":
                c = m[1]
                if (x, y) in [(2, 3), (9, 2), (13, 6), (5, 9), (11, 12), (3, 13)]:
                    c = m[0]
                if (x, y) in [(6, 5), (14, 10), (8, 14), (1, 8), (12, 3)]:
                    c = m[2]
                if (x, y) in [(10, 8), (4, 6)]:
                    c = m[3]
            elif kind == "bricks":
                mortar = y % 4 == 3 or ((x + (4 if (y // 4) % 2 else 0)) % 8 == 7)
                c = m[3] if mortar else m[1]
                if not mortar and y % 4 == 0:
                    c = m[0]
                if not mortar and y % 4 == 2:
                    c = m[2]
                if not mortar and (x * 5 + y * 9) % 13 == 0:
                    c = m[0]
            elif kind == "tiles":
                seam = x % 8 == 7 or y % 8 == 7
                c = m[3] if seam else m[1]
                if not seam and (x % 8 == 0 or y % 8 == 0):
                    c = m[0]
                if not seam and (x % 8 == 6 or y % 8 == 6):
                    c = m[2]
            elif kind == "polished":
                c = m[1]
                if x in (0, 15) or y in (0, 15):
                    c = m[2]
                if x == 1 or y == 1:
                    c = m[0]
                if (x, y) in [(7, 7), (8, 7), (7, 8), (8, 8)]:
                    c = m[2]
            elif kind == "chiseled":
                c = m[1]
                if x in (0, 15) or y in (0, 15):
                    c = m[3]
                elif x in (1, 14) or y in (1, 14):
                    c = m[0]
                if abs(x - 7.5) + abs(y - 7.5) <= 3:
                    c = m[2]
                if abs(x - 7.5) + abs(y - 7.5) <= 1:
                    c = a[1]
            elif kind == "metal_block":
                c = m[1]
                if x in (0, 15) or y in (0, 15):
                    c = m[3]
                elif x in (1, 14) or y in (1, 14):
                    c = m[0]
                if (x, y) in [(3, 3), (12, 3), (3, 12), (12, 12)]:
                    c = a[1]
                if (x * 7 + y * 11) % 23 == 0 and 1 < x < 14 and 1 < y < 14:
                    c = m[2]
            elif kind == "ore":
                c = rgba(MAT["stone"][1])
                if (x, y) in [(2, 3), (9, 2), (13, 6), (5, 9), (11, 12)]:
                    c = rgba(MAT["stone"][0])
                if (x, y) in [(6, 5), (14, 10), (8, 14)]:
                    c = rgba(MAT["stone"][2])
                clusters = [(3, 4), (10, 6), (6, 11)] if mat == "copper" else [(3, 3), (11, 5), (6, 11), (12, 12)]
                for cx, cy in clusters:
                    if (x, y) in [(cx, cy), (cx + 1, cy), (cx, cy + 1), (cx + 1, cy + 1)]:
                        c = m[1]
                    if mat == "copper" and (x, y) == (cx + 2, cy + 1):
                        c = m[2]
                    if (x, y) == (cx, cy):
                        c = m[0]
                    if (x, y) == (cx + 1, cy + 1):
                        c = VERDIGRIS if mat == "copper" else m[2]
            elif kind == "glow_block":
                c = m[2]
                if x in (0, 15) or y in (0, 15):
                    c = m[3]
                for cx, cy in [(4, 4), (11, 7), (7, 12)]:
                    if abs(x - cx) + abs(y - cy) <= 2:
                        c = m[1]
                    if (x, y) == (cx, cy):
                        c = m[0]
            elif kind == "glass":
                c = (0, 0, 0, 0)
                if x in (0, 15) or y in (0, 15):
                    c = m[1]
                if (x, y) in [(3, 12), (4, 11), (5, 10), (6, 9),
                              (10, 5), (11, 4), (12, 3)]:
                    c = m[0]
            elif kind == "planks":
                c = m[1]
                if y % 4 == 3:
                    c = m[3]
                elif y % 4 == 0:
                    c = m[0]
                if x in (3, 11) and y % 4 != 3:
                    c = m[2]
                if (x * 3 + y * 7) % 17 == 0 and y % 4 != 3:
                    c = m[0]
            elif kind == "log":
                c = m[2]
                if x % 4 == 0:
                    c = m[3]
                elif x % 4 == 1:
                    c = m[1]
                if (x, y) in [(3, 5), (7, 11), (11, 3), (15, 9)]:
                    c = m[0]
                if (x, y) in [(5, 8), (13, 13)]:
                    c = m[3]
            elif kind == "altar":
                c = m[1]
                if y >= 13:
                    c = m[3]
                elif y == 12:
                    c = m[2]
                if x in (0, 15):
                    c = m[2]
                if 5 <= x <= 10 and 3 <= y <= 8:
                    c = m[2]
                if (x, y) in [(7, 4), (8, 4), (7, 5), (8, 5), (7, 6), (8, 6)]:
                    c = a[0]
                if y == 2 and 4 <= x <= 11:
                    c = m[0]
            elif kind == "lantern":
                return render2(LANTERN, mat, accent)
            px[x, y] = c
    return im


LANTERN = [
    ".......oo.......",
    "......okko......",
    "....oooooooo....",
    "...okooooooko...",
    "...okoffffoko...",
    "...okfFFFFfko...",
    "...okFLLLLFko...",
    "...okFLLLLFko...",
    "...okkkkkkkkko..",
    "...okFLLLLFko...",
    "...okFLLLLFko...",
    "...okfFFFFfko...",
    "...okoffffoko...",
    "....oooooooo....",
    ".....okkkko.....",
    "......oooo......",
]


# ---- 实体：64x64 人形布局（头/躯干/四肢），脸和胸徽单独画 ----
def entity(mat, accent, eye):
    m = [rgba(c) for c in MAT[mat]]
    a = [rgba(c) for c in MAT[accent]]
    im = Image.new("RGBA", (64, 64), m[2])
    px = im.load()
    # 全身底色带明暗：左亮右暗
    for y in range(64):
        for x in range(64):
            px[x, y] = m[1] if x % 16 < 6 else (m[2] if x % 16 < 12 else m[3])
            if (x * 7 + y * 13) % 31 == 0:
                px[x, y] = m[0]
    # 头正面 (8,8)-(15,15)：脸
    for y in range(8, 16):
        for x in range(8, 16):
            px[x, y] = m[1] if x < 12 else m[2]
    for x in range(8, 16):  # 头冠/盔沿
        px[x, 8] = a[1]
        px[x, 9] = a[2]
    px[9, 11] = px[10, 11] = eye
    px[13, 11] = px[14, 11] = eye
    px[11, 14] = px[12, 14] = m[3]  # 嘴
    # 躯干正面 (20,20)-(27,31)：胸徽
    for y in range(20, 32):
        for x in range(20, 28):
            px[x, y] = m[1] if x < 24 else m[2]
    for (x, y) in [(23, 22), (24, 22), (22, 23), (23, 23), (24, 23), (25, 23),
                   (23, 24), (24, 24), (23, 25), (24, 25)]:
        px[x, y] = a[0]
    for x in range(20, 28):
        px[x, 30] = a[2]
        px[x, 31] = a[1]
    # 四肢末端深色（手脚）
    for (ox, oy) in [(40, 16), (4, 16), (20, 48), (32, 48)]:
        for y in range(oy + 12, oy + 16):
            for x in range(ox, ox + 16):
                px[x, y] = m[3]
    return im


def page_variant(n):
    rows = [list(r) for r in PAGE]
    # 每页右下角点数不同，区分残页
    for i in range(n):
        rows[11][10 + i] = "G"
    return render2(["".join(r) for r in rows], "paper", "chrono")


def disc_variant(mat):
    im = render2(DISC, mat)
    # 斜椭圆高光弧（左上到右下的一段反光）
    for (x, y) in [(4, 3), (5, 3), (3, 4), (4, 4), (3, 5), (10, 11), (11, 11), (11, 10), (12, 10)]:
        if im.getpixel((x, y))[3]:
            im.putpixel((x, y), (150, 154, 172, 255))
    return im


ITEMS = {
    # 合金全套
    "aethel_alloy_sword": (SWORD, "alloy"), "aethel_alloy_pickaxe": (PICKAXE, "alloy"),
    "aethel_alloy_axe": (AXE, "alloy"), "aethel_alloy_shovel": (SHOVEL, "alloy"),
    "aethel_alloy_hoe": (HOE, "alloy"), "aethel_alloy_helmet": (HELMET, "alloy"),
    "aethel_alloy_chestplate": (CHESTPLATE, "alloy"),
    "aethel_alloy_leggings": (LEGGINGS, "alloy"), "aethel_alloy_boots": (BOOTS, "alloy"),
    "aethel_alloy_ingot": (INGOT, "alloy"), "aethel_alloy_nugget": (NUGGET, "alloy"),
    # 蚀铜盔甲与材料
    "rusted_copper_helmet": (HELMET, "copper"), "rusted_copper_chestplate": (CHESTPLATE, "copper"),
    "rusted_copper_leggings": (LEGGINGS, "copper"), "rusted_copper_boots": (BOOTS, "copper"),
    "rusted_copper_ingot": (INGOT, "copper"), "rusted_copper_nugget": (NUGGET, "copper"),
    "rusted_key": (KEY, "copper"),
    # 静石工具
    "quiet_stone_sword": (SWORD, "stone"), "quiet_stone_pickaxe": (PICKAXE, "stone"),
    "quiet_stone_axe": (AXE, "stone"), "quiet_stone_shovel": (SHOVEL, "stone"),
    "quiet_stone_hoe": (HOE, "stone"), "quiet_stone_shard": (SHARD, "stone"),
    # 材料与核心
    "chrono_core": (CORE, "chrono"), "chrono_shard": (SHARD, "chrono"),
    "resonance_core": (CORE, "glow"), "glow_crystal": (SHARD, "glow"),
    "refracted_shard": (SHARD, "berry"), "refracted_fruit": (FRUIT, "glow"),
    "spore_berry": (BERRY, "berry"), "spore_cluster": (CLUSTER, "spore"),
    "spore_ward": (WARD, "spore"), "stillwood_sap": (SAP, "wood"),
    "stillwood_sap_bottle": (BOTTLE, "wood"),
    # 典籍与杂项
    "corridor_codex": (BOOK, "chrono"), "corridor_relic": (RELIC, "alloy"),
    "corridor_stew": (STEW, "spore"), "ruin_compass": (COMPASS, "dark"),
}
BLOCKS = {
    "quiet_stone": ("stone", "stone"), "quiet_stone_bricks": ("bricks", "stone"),
    "quiet_stone_tiles": ("tiles", "stone"), "polished_quiet_stone": ("polished", "stone"),
    "chiseled_quiet_stone": ("chiseled", "stone"), "aethel_alloy_block": ("metal_block", "alloy"),
    "rusted_copper_block": ("metal_block", "copper"), "chrono_block": ("metal_block", "chrono"),
    "glow_crystal_block": ("glow_block", "glow"), "glow_crystal_ore": ("ore", "glow"),
    "rusted_copper_ore": ("ore", "copper"), "refracted_glass": ("glass", "glow"),
    "still_wood_planks": ("planks", "wood"), "still_wood_log": ("log", "wood"),
    "corridor_altar": ("altar", "stone"), "spore_lantern": ("lantern", "spore"),
}
DISCS = {
    "music_disc_archive_of_time": "chrono", "music_disc_corridor_sovereign": "alloy",
    "music_disc_fractured_firmament": "dark", "music_disc_mechanical_sentry": "copper",
    "music_disc_quiet_courtyard": "stone", "music_disc_rusted_megastructure": "copper",
    "music_disc_sporeglow_altar": "spore", "music_disc_sporeglow_rift": "berry",
}
ENTITIES = {
    "mechanical_sentry": ("copper", "dark", RED),
    "sporeglow_altar": ("spore", "glow", rgba(MAT["spore"][0])),
    "corridor_sovereign": ("dark", "gold", rgba(MAT["gold"][0])),
}


def main():
    done = []
    for name, (rows, mat) in ITEMS.items():
        im = render2(rows, mat)
        im.save(os.path.join(ROOT, "item", name + ".png"))
        done.append((name, im))
    for i in range(1, 6):
        im = page_variant(i)
        im.save(os.path.join(ROOT, "item", f"codex_page_{i}.png"))
        done.append((f"codex_page_{i}", im))
    for name, mat in DISCS.items():
        im = disc_variant(mat)
        im.save(os.path.join(ROOT, "item", name + ".png"))
        done.append((name, im))
    for name, (kind, mat) in BLOCKS.items():
        im = block(kind, mat)
        im.save(os.path.join(ROOT, "block", name + ".png"))
        done.append((name, im))
    for name, (mat, accent, eye) in ENTITIES.items():
        im = entity(mat, accent, eye)
        im.save(os.path.join(ROOT, "entity", name + ".png"))
        done.append((name, im))
    print(f"redrawn {len(done)} textures")
    if "--sheet" in sys.argv:
        out = sys.argv[sys.argv.index("--sheet") + 1]
        scale, cols = 8, 8
        rows_n = (len(done) + cols - 1) // cols
        cell = 16 * scale + 24
        sheet = Image.new("RGB", (cols * cell + 16, rows_n * cell + 16), (24, 26, 34))
        d = ImageDraw.Draw(sheet)
        try:
            font = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf", 13)
        except Exception:
            font = ImageFont.load_default()
        for i, (name, im) in enumerate(done):
            x, y = 16 + (i % cols) * cell, 16 + (i // cols) * cell
            for cy in range(16):
                for cx in range(16):
                    c = (52, 54, 64) if (cx + cy) % 2 else (38, 40, 50)
                    d.rectangle([x + cx * scale, y + cy * scale,
                                 x + cx * scale + scale - 1, y + cy * scale + scale - 1], fill=c)
            big = im.resize((16 * scale, 16 * scale), Image.NEAREST)
            sheet.paste(big, (x, y), big)
            d.text((x, y + 16 * scale + 4), name[:24], fill=(210, 210, 210), font=font)
        sheet.save(out)
        print("sheet", out, sheet.size)


if __name__ == "__main__":
    main()
