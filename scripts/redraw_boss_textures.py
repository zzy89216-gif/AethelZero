#!/usr/bin/env python3
# 原创 Boss 实体贴图 64x64 人形布局：深色金属质感+发光核心/眼+描边明暗，不抄任何模组资产。
import random
from PIL import Image

# (底色暗, 底色亮, 描边, 装饰/镶边, 发光)
PALETTES = {
    "mechanical_sentry": ((58,52,48),(104,94,82),(28,24,22),(176,124,62),(255,170,60)),
    "sporeglow_altar":   ((34,48,40),(66,96,74),(16,26,20),(120,160,96),(140,255,170)),
    "corridor_sovereign":((40,36,58),(78,70,110),(20,18,32),(196,164,92),(190,150,255)),
    "stillwood_ancient": ((52,44,34),(96,82,58),(26,20,14),(110,150,80),(170,255,140)),
    "refract_warden":    ((36,54,66),(72,110,128),(18,30,38),(150,210,225),(160,240,255)),
}

def lerp(a,b,t): return tuple(int(a[i]+(b[i]-a[i])*t) for i in range(3))

def draw(name, pal):
    dark, light, edge, trim, glow = pal
    rng = random.Random(name)
    img = Image.new("RGBA",(64,64),(0,0,0,0)); px = img.load()
    # 全身底：纵向渐变+噪点+斜向擦痕，左上光
    for y in range(64):
        for x in range(64):
            t = max(0,min(1,(x+y)/110))
            c = lerp(light,dark,t)
            n = rng.randint(-9,9)
            px[x,y] = tuple(max(0,min(255,v+n)) for v in c)+(255,)
    def rect(x0,y0,x1,y1,c):
        for y in range(y0,y1):
            for x in range(x0,x1): px[x,y]=c+(255,)
    def frame(x0,y0,x1,y1,c):
        for x in range(x0,x1): px[x,y0]=c+(255,); px[x,y1-1]=c+(255,)
        for y in range(y0,y1): px[x0,y]=c+(255,); px[x1-1,y]=c+(255,)
    # 头盔面甲：脸 8,8 8x8，深面+发光眼+镶边额饰
    rect(8,8,16,16,lerp(dark,edge,0.4))
    rect(8,8,16,10,trim); rect(11,8,13,10,glow)
    rect(9,12,11,13,glow); rect(13,12,15,13,glow)          # 双眼
    rect(10,14,14,15,edge)                                  # 面甲缝
    frame(0,0,32,16,edge)
    # 躯干正面 20,20 8x12：胸甲镶边+发光核心菱形
    frame(20,20,28,32,trim)
    for dy,row in enumerate([(23,25),(22,26),(23,25)]):
        rect(row[0],23+dy,row[1],24+dy,glow)
    rect(20,29,28,30,trim)
    frame(16,16,40,32,edge)
    # 手臂/腿甲片横纹
    for (x0,y0) in [(40,16),(32,48),(4,16),(20,48)]:
        for i in range(3): rect(x0,y0+4+i*4,x0+16,y0+5+i*4,trim)
        frame(x0,y0,x0+16,y0+16,edge)
    # 发光裂纹（随机短线）
    for _ in range(14):
        x,y = rng.randint(2,60),rng.randint(18,60)
        for i in range(rng.randint(2,4)):
            if x+i<64: px[x+i,y]=glow+(255,)
    img.save(f"src/main/resources/assets/aethelzero/textures/entity/{name}.png")
    return img

imgs=[draw(n,p) for n,p in PALETTES.items()]
sheet=Image.new("RGBA",(5*72,72),(30,30,30,255))
for i,im in enumerate(imgs):
    sheet.paste(im.resize((64,64),Image.NEAREST),(4+i*72,4))
sheet.resize((sheet.width*3,sheet.height*3),Image.NEAREST).save("/home/hatch/workspace/aethelzero-boss-sheet.png")
print("done", list(PALETTES))
