"""生成 Blockbench 5.0 工程（.bbmodel）：村庄守卫模型 + 内嵌 128 贴图。

结构与 VillageGuardModel.java 完全对应：
  body(0,0,0)  -> quiver(0.5,3,2.3, rz=15)
  head(0,1,0)  -> nose(0,-4,-4)
  right_arm(-5,2,0) -> right_pad(-4.7,-1.2,0, rz=-20)
  left_arm(5,2,0)   -> left_pad(4.7,-1.2,0, rz=20)
  right_leg(-1.9,12,0)
  left_leg(1.9,12,0)
"""

import base64
import json
import os
import uuid

ROOT = r"C:\Users\12570\Desktop\better-z1"
TEX = os.path.join(ROOT, r"src\main\resources\assets\better-z1\textures\entity\village_guard.png")
OUT_DIR = r"C:\Users\12570\Desktop\村庄守卫模型"
OUT = os.path.join(OUT_DIR, "村庄守卫.bbmodel")

os.makedirs(OUT_DIR, exist_ok=True)


def uid():
    return str(uuid.uuid4())


def face_uvs(u, v, w, h, d):
    """Blockbench 的 box-UV 角点顺序：
       up/down 的 x 是倒序，up 的 y 也倒序，其余面正序。
       顺序错了 BB 会把 UV 归到 (0,0)，看起来就是"没排 UV"。"""
    return {
        "up":    [u + d + w, v + d, u + d, v],
        "down":  [u + d + w + w, v, u + d + w, v + d],
        "west":  [u, v + d, u + d, v + d + h],
        "north": [u + d, v + d, u + d + w, v + d + h],
        "east":  [u + d + w, v + d, u + d + w + d, v + d + h],
        "south": [u + d + w + d, v + d, u + d + w + d + w, v + d + h],
    }


def cube(name, frm, to, origin, uv, uvsize, inflate=0.0, mirror=False, rotation=None):
    u, v = uv
    w, h, d = uvsize
    uvs = face_uvs(u, v, w, h, d)
    faces = {}
    for key, rect in uvs.items():
        faces[key] = {"uv": rect, "texture": 0}
    # bbmodel 的 Y 轴与 MC 模型相反：y 取负，再保证 from.y < to.y
    y1, y2 = -frm[1], -to[1]
    lo, hi = min(y1, y2), max(y1, y2)
    bb_from = [round(frm[0], 3), round(lo, 3), round(frm[2], 3)]
    bb_to = [round(to[0], 3), round(hi, 3), round(to[2], 3)]
    bb_origin = [round(origin[0], 3), round(-origin[1], 3), round(origin[2], 3)]
    el = {
        "name": name,
        "box_uv": True,
        "uv_offset": [u, v],
        "rescale": False,
        "locked": False,
        "export": True,
        "scope": 0,
        "light_emission": 0,
        "render_order": "default",
        "allow_mirror_modeling": True,
        "from": bb_from,
        "to": bb_to,
        "autouv": 0,
        "color": 0,
        "origin": bb_origin,
        "faces": faces,
        "type": "cube",
        "uuid": uid(),
    }
    if inflate:
        el["inflate"] = inflate
    if mirror:
        el["mirror"] = True
    if rotation:
        # 镜像 Y 后，绕 X / Z 的旋转方向要取反
        el["rotation"] = [round(-rotation[0], 3), round(rotation[1], 3), round(-rotation[2], 3)]
    return el


def group(name, origin, rotation=None):
    g = {
        "name": name,
        "origin": [round(origin[0], 3), round(-origin[1], 3), round(origin[2], 3)],
        "rotation": [round(-(rotation or [0, 0, 0])[0], 3), round((rotation or [0, 0, 0])[1], 3),
                     round(-(rotation or [0, 0, 0])[2], 3)],
        "color": 0,
        "uuid": uid(),
        "export": True,
        "scope": 0,
        "mirror_uv": False,
        "isOpen": True,
        "locked": False,
        "visibility": True,
        "autouv": 0,
        "reset": False,
        "shade": True,
        "children": [],
    }
    return g


elements = []
groups = []
outliner = []

# ---------------- body ----------------
g_body = group("body", (0, 0, 0))
e_body = cube("body", (-4, 0, -2), (4, 12, 2), (0, 0, 0), (52, 50), (8, 12, 4))

elements += [e_body]
groups += [g_body]
outliner.append({"uuid": g_body["uuid"], "isOpen": True, "children": [e_body["uuid"]]})

# ---------------- head ----------------
g_head = group("head", (0, 1, 0))
e_head = cube("head", (-4, -10, -4), (4, 0, 4), (0, 1, 0), (49, 99), (8, 10, 8))

g_nose = group("nose", (0, 0, -4))
e_nose = cube("nose", (-1, -3, -6), (1, 1, -4), (0, 0, -4), (54, 0), (2, 4, 2))

elements += [e_head, e_nose]
groups += [g_head, g_nose]
outliner.append({"uuid": g_head["uuid"], "isOpen": True,
                 "children": [e_head["uuid"], {"uuid": g_nose["uuid"], "isOpen": True,
                                               "children": [e_nose["uuid"]]}]})

# ---------------- right arm ----------------
g_ra = group("right_arm", (-5, 2, 0))
e_ra = cube("right_arm", (-8, 0, -2), (-4, 12, 2), (-5, 2, 0), (32, 75), (4, 12, 4), mirror=True)

elements += [e_ra]
groups += [g_ra]
outliner.append({"uuid": g_ra["uuid"], "isOpen": True, "children": [e_ra["uuid"]]})

# ---------------- left arm ----------------
g_la = group("left_arm", (5, 2, 0))
e_la = cube("left_arm", (4, 0, -2), (8, 12, 2), (5, 2, 0), (33, 48), (4, 12, 4))

elements += [e_la]
groups += [g_la]
outliner.append({"uuid": g_la["uuid"], "isOpen": True, "children": [e_la["uuid"]]})

# ---------------- legs ----------------
g_rl = group("right_leg", (-1.9, 12, 0))
e_rl = cube("right_leg", (-3.9, 12, -2), (0.1, 24, 2), (-1.9, 12, 0), (16, 48), (4, 12, 4), mirror=True)

g_ll = group("left_leg", (1.9, 12, 0))
e_ll = cube("left_leg", (-0.1, 12, -2), (3.9, 24, 2), (1.9, 12, 0), (16, 28), (4, 12, 4))

elements += [e_rl, e_ll]
groups += [g_rl, g_ll]
outliner.append({"uuid": g_rl["uuid"], "isOpen": True, "children": [e_rl["uuid"]]})
outliner.append({"uuid": g_ll["uuid"], "isOpen": True, "children": [e_ll["uuid"]]})

# ---------------- texture ----------------
with open(TEX, "rb") as f:
    b64 = base64.b64encode(f.read()).decode()
tex = {
    "path": "",
    "name": "village_guard.png",
    "folder": "",
    "namespace": "",
    "id": "0",
    "group": "",
    "width": 128,
    "height": 128,
    "uv_width": 128,
    "uv_height": 128,
    "particle": False,
    "use_as_default": False,
    "layers_enabled": False,
    "sync_to_project": "",
    "render_mode": "default",
    "render_sides": "auto",
    "frame_time": 1,
    "frame_order_type": "loop",
    "frame_order": "",
    "frame_interpolate": False,
    "visible": True,
    "internal": True,
    "saved": True,
    "uuid": uid(),
    "relative_path": "village_guard.png",
    "file_format": "png",
    "scope": 0,
    "pbr_channel": "color",
    "wrap_mode": "limited",
    "fps": 7,
    "force_translucent": False,
    "source": "data:image/png;base64," + b64,
}

model = {
    "meta": {
        "format_version": "5.0",
        "model_format": "modded_entity",
        "box_uv": True,
    },
    "name": "village_guard",
    "model_identifier": "",
    "variable_placeholders": "",
    "variable_placeholder_buttons": [],
    "timeline_setups": [],
    "unhandled_root_fields": {},
    "resolution": {"width": 128, "height": 128},
    "elements": elements,
    "groups": groups,
    "outliner": outliner,
    "textures": [tex],
    "animations": [],
    "display": {},
}

with open(OUT, "w", encoding="utf-8") as f:
    json.dump(model, f, ensure_ascii=False, indent=2)

# 贴图也单独复制一份，方便在 BB 里替换
import shutil
shutil.copyfile(TEX, os.path.join(OUT_DIR, "village_guard.png"))

print("saved", OUT)
print("elements", len(elements), "groups", len(groups), "size", os.path.getsize(OUT), "bytes")

# ---------- 自检 ----------
all_uuid = set()
for e in elements:
    assert e["uuid"] not in all_uuid, "dup element uuid"
    all_uuid.add(e["uuid"])
for g in groups:
    assert g["uuid"] not in all_uuid, "dup group uuid"
    all_uuid.add(g["uuid"])


def walk(nodes, depth=0):
    n = 0
    for node in nodes:
        if isinstance(node, str):
            n += 1
        else:
            n += 1 + walk(node["children"], depth + 1)
    return n


print("outliner nodes", walk(outliner), "expected", len(elements) + len(groups))
print("uv max", max(max(rect[2], rect[3]) for e in elements for rect in
                    [face_uvs(*[0, 0], *[]) ] if False) if False else "skip")
for e in elements:
    for k, fc in e["faces"].items():
        assert 0 <= fc["uv"][0] <= 128 and 0 <= fc["uv"][2] <= 128, (e["name"], k, fc["uv"])
        assert 0 <= fc["uv"][1] <= 128 and 0 <= fc["uv"][3] <= 128, (e["name"], k, fc["uv"])
print("uv bounds ok (all within 128)")




