"""给结构 nbt 做两件事：清掉保存时被一起存进去的结构方块、给空箱子挂战利品表。

用法：
    python tests/patch_structure.py <nbt路径> <战利品表 id> [--spawner 实体id]
"""
import sys
import nbtlib
from nbtlib import Byte, Compound, Int, String


def block_entry(root, pos):
    for b in root["blocks"]:
        if [int(v) for v in b["pos"]] == list(pos):
            return b
    return None


def main():
    path = sys.argv[1]
    loot_id = sys.argv[2]
    entity_override = None
    if "--spawner" in sys.argv:
        entity_override = sys.argv[sys.argv.index("--spawner") + 1]

    nbt = nbtlib.load(path)
    root = nbt
    palette = root["palette"]
    changes = []

    def set_state(entry, name):
        for idx, p in enumerate(palette):
            if str(p["Name"]) == name:
                entry["state"] = Int(idx)
                return
        palette.append(Compound({"Name": String(name)}))
        entry["state"] = Int(len(palette) - 1)

    # 1) 结构方块：保存时它自己也被框进去了，换成地面方块
    for b in list(root["blocks"]):
        nbt_data = b.get("nbt")
        if nbt_data is not None and str(nbt_data.get("id", "")) in ("minecraft:structure_block", "minecraft:jigsaw"):
            pos = [int(v) for v in b["pos"]]
            set_state(b, "minecraft:grass_block")
            del b["nbt"]
            changes.append("(%d,%d,%d) 结构方块 → 草方块" % tuple(pos))

    # 2) 箱子挂战利品表；刷怪笼可选改刷怪实体
    for b in root["blocks"]:
        be = b.get("nbt")
        if be is None:
            continue
        bid = str(be.get("id", ""))
        pos = [int(v) for v in b["pos"]]
        if bid == "minecraft:chest":
            be["LootTable"] = String(loot_id)
            changes.append("(%d,%d,%d) 箱子挂上 %s" % (tuple(pos) + (loot_id,)))
        elif bid == "minecraft:mob_spawner" and entity_override:
            be["SpawnData"]["entity"]["id"] = String(entity_override)
            changes.append("(%d,%d,%d) 刷怪笼改为 %s" % (tuple(pos) + (entity_override,)))

    nbt.save()
    print("改动 %d 处：" % len(changes))
    for c in changes:
        print("  -", c)


if __name__ == "__main__":
    main()
