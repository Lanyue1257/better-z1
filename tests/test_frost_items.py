import json
import unittest
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
RESOURCES = ROOT / "src" / "main" / "resources"
JAVA = ROOT / "src" / "main" / "java" / "com" / "lanyue" / "tools"
ASSETS = RESOURCES / "assets" / "better-z1"
DATA = RESOURCES / "data" / "better-z1"


class FrostItemTests(unittest.TestCase):
    def test_items_are_registered_and_localized(self):
        items = (JAVA / "ModItems.java").read_text(encoding="utf-8")
        zh = json.loads((ASSETS / "lang/zh_cn.json").read_text(encoding="utf-8"))
        en = json.loads((ASSETS / "lang/en_us.json").read_text(encoding="utf-8"))
        for key in ("frost_marrow", "frost_bone"):
            self.assertIn(f'BetterZ1.id("{key}")', items)
            self.assertIn(f"item.better-z1.{key}", zh)
            self.assertIn(f"item.better-z1.{key}", en)
        self.assertEqual(zh["item.better-z1.frost_marrow"], "寒冰骨髓")
        self.assertEqual(zh["item.better-z1.frost_bone"], "寒冰骨")
        self.assertEqual(en["item.better-z1.frost_marrow"], "Frost Marrow")
        self.assertEqual(en["item.better-z1.frost_bone"], "Frost Bone")

    def test_item_models_and_textures_exist_and_are_blue(self):
        for key in ("frost_marrow", "frost_bone"):
            model = json.loads((ASSETS / f"models/item/{key}.json").read_text(encoding="utf-8"))
            self.assertEqual(model["textures"]["layer0"], f"better-z1:item/{key}")
            png = ASSETS / f"textures/item/{key}.png"
            self.assertTrue(png.exists(), png)
            with Image.open(png) as im:
                self.assertEqual(im.size, (16, 16))
                im = im.convert("RGBA")
                px = [(r, g, b) for r, g, b, a in im.getdata() if a > 0]
            # 冷色调：蓝分量整体高于红分量
            avg_r = sum(p[0] for p in px) / len(px)
            avg_b = sum(p[2] for p in px) / len(px)
            self.assertGreater(avg_b, avg_r + 10, (avg_r, avg_b))

    def test_drops_are_one_to_two(self):
        for entity, item in (("skeleton_deadly", "better-z1:frost_marrow"), ("small_skeleton", "better-z1:frost_bone")):
            loot = json.loads((DATA / f"loot_tables/entities/{entity}.json").read_text(encoding="utf-8"))
            pool = next(p for p in loot["pools"] if any(e["name"] == item for e in p["entries"]))
            entry = next(e for e in pool["entries"] if e["name"] == item)
            count = next(f for f in entry["functions"] if f["function"] == "minecraft:set_count")["count"]
            self.assertEqual((count["min"], count["max"]), (1.0, 2.0))

    def test_frost_marrow_is_boosted_by_looting_up_to_five(self):
        loot = json.loads((DATA / "loot_tables/entities/skeleton_deadly.json").read_text(encoding="utf-8"))
        entry = next(
            e for p in loot["pools"] for e in p["entries"] if e["name"] == "better-z1:frost_marrow"
        )
        looting = next(f for f in entry["functions"] if f["function"] == "minecraft:looting_enchant")
        # 抢夺每次加 1~3 个，总量封顶 5 → 无抢夺 1~2，有抢夺 2~5
        self.assertEqual((looting["count"]["min"], looting["count"]["max"]), (1.0, 3.0))
        self.assertEqual(looting["limit"], 5)

    def test_advancements_hang_off_root_and_chain(self):
        zh = json.loads((ASSETS / "lang/zh_cn.json").read_text(encoding="utf-8"))
        blue = json.loads((DATA / "advancements/blue_skeleton.json").read_text(encoding="utf-8"))
        swift = json.loads((DATA / "advancements/swift_accurate_ruthless.json").read_text(encoding="utf-8"))
        self.assertEqual(blue["parent"], "better-z1:root")
        self.assertEqual(blue["display"]["icon"]["item"], "better-z1:frost_marrow")
        self.assertEqual(
            blue["criteria"]["kill_skeleton_deadly"]["conditions"]["entity"]["type"],
            "better-z1:skeleton_deadly",
        )
        self.assertEqual(swift["parent"], "better-z1:blue_skeleton")
        self.assertEqual(swift["display"]["icon"]["item"], "better-z1:frost_bone")
        self.assertEqual(
            swift["criteria"]["kill_small_skeleton"]["conditions"]["entity"]["type"],
            "better-z1:small_skeleton",
        )
        self.assertEqual(zh["advancements.better-z1.blue_skeleton.title"], "蓝色的骷髅")
        self.assertEqual(zh["advancements.better-z1.swift_accurate_ruthless.title"], "快、准、狠")

    def test_marrow_to_bone_recipe_uses_seven_marrow_and_mirror(self):
        for name, missing in (("frost_bone", {(0, 0), (2, 2)}), ("frost_bone_mirrored", {(0, 2), (2, 0)})):
            recipe = json.loads((DATA / f"recipes/{name}.json").read_text(encoding="utf-8"))
            grid = recipe["pattern"]
            self.assertEqual(len(grid), 3)
            self.assertTrue(all(len(row) == 3 for row in grid), grid)
            cells = {(r, c) for r, row in enumerate(grid) for c, ch in enumerate(row) if ch != " "}
            self.assertEqual(len(cells), 7)
            self.assertEqual({(r, c) for r, row in enumerate(grid) for c, ch in enumerate(row) if ch == " "}, missing)
            self.assertEqual(set(recipe["key"]), {"M"})
            self.assertEqual(recipe["key"]["M"]["item"], "better-z1:frost_marrow")
            self.assertEqual(recipe["result"], {"item": "better-z1:frost_bone", "count": 1})


if __name__ == "__main__":
    unittest.main()


