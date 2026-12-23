"""村庄守卫皮肤：直接搬原版村民贴图（villager.png + type/plains.png）的像素。

思路：村民的 head 是 8x10x8、nose 是 2x4x2、leg 是 4x12x4，跟我们的模型完全同尺寸，
所以这三块可以 1:1 整块搬；body 原版是 8x12x6，我们 8x12x4，正/背面 1:1 搬，
左右侧面按深度裁中间 4 列，顶/底面裁中间 4 行。
只有手臂（原版村民手臂是横向交叠的一整块）和箭袋、肩甲是手绘。

UV 布局与 VillageGuardModel.java 的 texOffs 严格一致（128 空间，MC 标准 Box-UV）：
  body   (52,50) 8x12x4      head  (49,99) 8x10x8      nose (54,0) 2x4x2
  rarm   (32,75) 4x12x4      larm  (33,48) 4x12x4
  rleg   (16,48) 4x12x4      lleg  (16,28) 4x12x4
  quiver (100,0) 5x10x5      pad   (72,33) 4x3x5
"""

from PIL import Image, ImageDraw
import os
import random

random.seed(20261223)

ROOT = r"C:\Users\12570\Desktop\better-z1"
REF = os.path.join(ROOT, "_ref")
S = 128

img = Image.new("RGBA", (S, S), (0, 0, 0, 0))

# ---------- 1. 原版村民底图（整张照搬，不加任何职业层，避免 UV 对不上） ----------
base = Image.open(os.path.join(REF, "villager_vanilla.png")).convert("RGBA")
src = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
src.alpha_composite(base)
src.save(os.path.join(REF, "composed.png"))


def faces(u, v, w, h, dep):
    """MC 标准 Box-UV 六面矩形"""
    return {
        "up":    (u + dep, v, w, dep),
        "down":  (u + dep + w, v, w, dep),
        "west":  (u, v + dep, dep, h),
        "north": (u + dep, v + dep, w, h),
        "east":  (u + dep + w, v + dep, dep, h),
        "south": (u + dep + w + dep, v + dep, w, h),
    }


def copy_face(suv, duv, key, sw, sh, sdw, dw, dh, ddw, crop=None):
    """把源盒某一面搬到目标盒的同一面。crop=(dx,dy,w,h) 在源面坐标内裁剪"""
    sf = faces(suv[0], suv[1], sw, sh, sdw)[key]
    df = faces(duv[0], duv[1], dw, dh, ddw)[key]
    sx, sy, www, hhh = sf
    if crop:
        cx, cy, cw, ch = crop
        sx, sy, www, hhh = sx + cx, sy + cy, cw, ch
    piece = src.crop((sx, sy, sx + www, sy + hhh))
    dx, dy, dww, dhh = df
    if piece.size != (dww, dhh):
        piece = piece.resize((dww, dhh), Image.NEAREST)
    img.alpha_composite(piece, (dx, dy))


def copy_box(suv, duv, sw, sh, sdw, dw, dh, ddw, scale_side=None):
    """整盒搬。scale_side: 源(面宽,面高) 与目标不同时的裁剪规则 'side'/'top'"""
    for key in ("up", "down", "west", "north", "east", "south"):
        crop = None
        if key in ("west", "east") and sw != dw:
            # 深度 6 -> 4，取中间 4 列
            crop = ((sdw - ddw) // 2, 0, ddw, sh)
        if key in ("up", "down") and sdw != ddw:
            # 深度 6 -> 4，取中间 4 行
            crop = (0, (sdw - ddw) // 2, sw, ddw)
        copy_face(suv, duv, key, sw, sh, sdw, dw, dh, ddw, crop)


# ---------- 2. 头 8x10x8：整块 1:1 搬 ----------
copy_box((0, 0), (49, 99), 8, 10, 8, 8, 10, 8)

# ---------- 3. 鼻子 2x4x2：整块 1:1 搬 ----------
copy_box((24, 0), (54, 0), 2, 4, 2, 2, 4, 2)

# ---------- 4. 身体 8x12x6 -> 8x12x4 ----------
copy_box((16, 20), (52, 50), 8, 12, 6, 8, 12, 4)

# ---------- 5. 腿 4x12x4：同一块搬两次 ----------
copy_box((0, 22), (16, 48), 4, 12, 4, 4, 12, 4)
copy_box((0, 22), (16, 28), 4, 12, 4, 4, 12, 4)
# ---------- 6. 从村民贴图采样颜色，给手臂/箭袋/肩甲用 ----------
def pick(x, y):
    r, g, b, a = src.getpixel((x, y))
    return (r, g, b)


SKIN = pick(11, 10)        # 脸
SKIN_D = pick(11, 15)      # 下巴阴影
ROBE = pick(26, 30)        # 袍子
ROBE_D = tuple(max(0, c - 18) for c in ROBE)
ROBE_L = tuple(min(255, c + 14) for c in ROBE)
HAND = pick(19, 26)        # 手
LEATH = (96, 66, 40)
LEATH_L = (122, 88, 54)
LEATH_D = (72, 48, 28)
METAL = (118, 124, 132)
METAL_L = (162, 168, 176)
METAL_D = (86, 92, 100)
ARROW = (176, 146, 96)
FEATH = (208, 208, 204)
BAND = (78, 54, 34)

d = ImageDraw.Draw(img)


def rect(x, y, w, h, c):
    if w <= 0 or h <= 0:
        return
    d.rectangle([x, y, x + w - 1, y + h - 1], fill=tuple(c) + (255,))


def px(x, y, c):
    d.point((x, y), fill=tuple(c) + (255,))


def jitter(x, y, w, h, amp=3):
    for i in range(x, x + w):
        for j in range(y, y + h):
            if not (0 <= i < S and 0 <= j < S):
                continue
            r, g, b, a = img.getpixel((i, j))
            if a == 0:
                continue
            k = random.randint(-amp, amp)
            img.putpixel((i, j), (max(0, min(255, r + k)), max(0, min(255, g + k)),
                                  max(0, min(255, b + k)), a))


# ---------- 7. 手臂 4x12x4：村民袖子 + 手 ----------
def arm(u, v):
    f = faces(u, v, 4, 12, 4)
    for key in ("north", "south", "west", "east"):
        x, y, w, h = f[key]
        rect(x, y, w, h, ROBE)
        rect(x, y, w, 8, ROBE_L if key == "north" else ROBE)
        rect(x, y + 4, w, 1, ROBE_D)
        rect(x, y + 8, w, 1, BAND)          # 袖口束带
        rect(x, y + 9, w, 3, HAND)          # 手
        rect(x, y + h - 1, w, 1, SKIN_D)
    x, y, w, h = f["up"]
    rect(x, y, w, h, ROBE_D)
    x, y, w, h = f["down"]
    rect(x, y, w, h, HAND)


arm(32, 75)
arm(33, 48)

# ---------- 8. 箭袋 5x10x5 ----------
f = faces(100, 0, 5, 10, 5)
for key in ("north", "south", "west", "east"):
    x, y, w, h = f[key]
    rect(x, y, w, h, LEATH)
    rect(x, y, w, 2, LEATH_D)
    rect(x, y + 5, w, 1, BAND)
x, y, w, h = f["north"]
rect(x + 1, y, 1, 2, ARROW)
rect(x + 3, y, 1, 2, ARROW)
rect(x + 1, y + 1, 1, 1, FEATH)
rect(x + 3, y + 1, 1, 1, FEATH)
rect(x, y + 6, w, 1, LEATH_L)
x, y, w, h = f["up"]
rect(x, y, w, h, LEATH_D)
x, y, w, h = f["down"]
rect(x, y, w, h, LEATH_D)

# ---------- 9. 肩甲 4x3x5 ----------
f = faces(72, 33, 4, 3, 5)
for key in ("north", "south", "west", "east"):
    x, y, w, h = f[key]
    rect(x, y, w, h, METAL)
    rect(x, y, w, 1, METAL_L)
    rect(x, y + h - 1, w, 1, METAL_D)
x, y, w, h = f["up"]
rect(x, y, w, h, METAL_L)
x, y, w, h = f["down"]
rect(x, y, w, h, METAL_D)

# ---------- 10. 守卫标识：护额 + 皮护腿（其余像素保持原版村民不动） ----------
STEEL = (148, 150, 154)
STEEL_D = (106, 108, 112)
STEEL_L = (182, 184, 188)
LEATH = (94, 64, 40)
LEATH_D = (72, 48, 28)
LEATH_L = (120, 86, 52)
BUCKLE = (188, 152, 76)

# 护额：绕头一圈的两行银带，压在眉毛上方
fh = faces(49, 99, 8, 10, 8)
for key in ("north", "west", "east", "south"):
    x, y, w, h = fh[key]
    rect(x, y + 2, w, 1, STEEL)
    rect(x, y + 3, w, 1, STEEL_D)
    if key == "north":
        px(x + 1, y + 2, STEEL_L)
        px(x + 5, y + 2, STEEL_L)
        rect(x + 3, y + 2, 2, 2, BUCKLE)     # 额心的小铜扣
x, y, w, h = fh["up"]
rect(x, y, w, 1, STEEL_D)                     # 头顶前沿压一道

# 皮护腿：盖住小腿上段，脚踝和鞋露出原版像素
def thigh(u, v):
    f = faces(u, v, 4, 12, 4)
    for key in ("north", "south", "west", "east"):
        x, y, w, h = f[key]
        rect(x, y, w, 9, LEATH)
        rect(x, y, w, 1, LEATH_L)             # 上沿高光
        rect(x, y + 9, w, 1, LEATH_D)         # 下沿阴影
        if key == "north":
            rect(x + 1, y + 4, 2, 1, LEATH_D) # 绑带
            rect(x + 1, y + 7, 2, 1, LEATH_D)


thigh(16, 48)
thigh(16, 28)

jitter(0, 0, S, S, amp=2)

out_png = os.path.join(ROOT, r"src\main\resources\assets\better-z1\textures\entity\village_guard.png")
img.save(out_png)
print("saved", out_png)

# ================= 预览：正交三视图 =================
U = 14
Y_TOP, Y_BOT = -12, 25
BOXES = [
    ("body",   -4.0,  0.0, -2.0, 8, 12, 4, (52, 50)),
    ("rleg",   -3.9, 12.0, -2.0, 4, 12, 4, (16, 48)),
    ("lleg",   -0.1, 12.0, -2.0, 4, 12, 4, (16, 28)),
    ("rarm",   -8.0,  0.0, -2.0, 4, 12, 4, (32, 75)),
    ("larm",    4.0,  0.0, -2.0, 4, 12, 4, (33, 48)),
    ("head",   -4.0, -10.0, -4.0, 8, 10, 8, (49, 99)),
    ("nose",   -1.0, -3.0, -6.0, 2, 4, 2, (54, 0)),
]

FRONT_W = 22
SIDE_W = 18
HEIGHT = Y_BOT - Y_TOP


def draw_view(axis, width_units, face_key):
    cw = int(width_units * U)
    chh = int(HEIGHT * U) + 10
    canvas = Image.new("RGBA", (cw, chh), (22, 24, 28, 255))
    if axis == "x":
        order = sorted(BOXES, key=lambda b: -(b[2] + b[6] / 2))   # 从远(z 大)到近
    else:
        order = sorted(BOXES, key=lambda b: b[1])                  # 侧视：x 小的先画
    for name, x0, y0, z0, w, h, dep, uv in order:
        fx, fy, fw, fh = faces(uv[0], uv[1], w, h, dep)[face_key]
        quad = img.crop((fx, fy, fx + fw, fy + fh))
        pw = int((w if axis == "x" else dep) * U)
        ph = int(h * U)
        quad = quad.resize((max(1, pw), max(1, ph)), Image.NEAREST)
        sx = int(cw / 2 + (x0 if axis == "x" else z0) * U)
        sy = int((y0 - Y_TOP) * U)
        canvas.paste(quad, (sx, sy), quad)
    d2 = ImageDraw.Draw(canvas)
    d2.line([0, int((Y_BOT - Y_TOP) * U), cw, int((Y_BOT - Y_TOP) * U)], fill=(76, 82, 92, 255))
    return canvas


front = draw_view("x", FRONT_W, "north")
side = draw_view("z", SIDE_W, "east")
back = draw_view("x", FRONT_W, "south")

combo = Image.new("RGBA", (front.width + side.width + back.width + 24, front.height), (14, 16, 19, 255))
combo.paste(front, (0, 0))
combo.paste(side, (front.width + 12, 0))
combo.paste(back, (front.width + side.width + 24, 0))
combo.save(os.path.join(ROOT, "守卫模型预览.png"))
print("preview saved", combo.size)

img.resize((S * 2, S * 2), Image.NEAREST).save(os.path.join(ROOT, "守卫皮肤预览.png"))
print("skin preview saved")

# 采样色打印，方便核对
print("SKIN", SKIN, "ROBE", ROBE, "HAND", HAND)

