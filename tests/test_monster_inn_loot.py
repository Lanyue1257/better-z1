import json, gzip, struct
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
RES = ROOT / "src" / "main" / "resources"
LOOT = RES / "data" / "better-z1" / "loot_tables" / "chests" / "monster_inn"

TABLES = ["floor1", "floor2", "floor3", "top_bow", "top_arrows", "basement", "basement_best"]


class MonsterInnLootTests(unittest.TestCase):
    def test_all_tables_exist_and_parse(self):
        for name in TABLES:
            p = LOOT / (name + ".json")
            self.assertTrue(p.is_file(), "缺少战利品表 " + name)
            data = json.loads(p.read_text(encoding="utf-8"))
            self.assertEqual(data["type"], "minecraft:chest")
            self.assertTrue(data["pools"], name + " 没有 pools")

    def test_floor1_is_vanilla_food_and_stuff(self):
        data = json.loads((LOOT / "floor1.json").read_text(encoding="utf-8"))
        pool = data["pools"][0]
        # 一层的奖励要「量大但都是基础货」，每箱 2~3 抽
        self.assertGreaterEqual(pool["rolls"]["min"], 2)
        names = [e["name"] for e in pool["entries"] if e["type"] == "minecraft:item"]
        for n in names:
            self.assertTrue(n.startswith("minecraft:"), "一层不该出现模组高阶物品: " + n)
        # 食物类每格至少能给到 3 个以上
        bread = [e for e in pool["entries"] if e.get("name") == "minecraft:bread"][0]
        count = bread["functions"][0]["count"]
        self.assertGreaterEqual(count["min"], 3)

    def test_top_bow_is_fixed(self):
        data = json.loads((LOOT / "top_bow.json").read_text(encoding="utf-8"))
        e = data["pools"][0]["entries"][0]
        self.assertEqual(e["name"], "minecraft:bow")
        tag = e["functions"][0]["tag"]
        for ench, lvl in (("power", 3), ("unbreaking", 2), ("punch", 1)):
            self.assertIn('id:"minecraft:%s",lvl:%ds' % (ench, lvl), tag)

    def test_basement_best_always_gives_diamond(self):
        data = json.loads((LOOT / "basement_best.json").read_text(encoding="utf-8"))
        self.assertEqual(data["pools"][0]["rolls"], 1)
        names = [e["name"] for e in data["pools"][0]["entries"]]
        self.assertTrue(names)
        for n in names:
            self.assertIn("diamond", n)

    def test_structure_containers_point_at_tables(self):
        raw = gzip.decompress((RES / "data" / "better-z1" / "structures" / "monster_inn.nbt").read_bytes())
        text = raw.decode("latin-1")
        for name in TABLES:
            self.assertIn("chests/monster_inn/" + name, text)
        self.assertNotIn('"Items"', text)

    def test_biome_tag_is_plains_only(self):
        tag = json.loads((RES / "data" / "better-z1" / "tags" / "worldgen" / "biome" / "has_structure" / "monster_inn.json").read_text(encoding="utf-8"))
        self.assertEqual(tag["values"], ["minecraft:plains"])


if __name__ == "__main__":
    unittest.main()
