import json
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
RESOURCES = ROOT / "src" / "main" / "resources"
DATA = RESOURCES / "data" / "better-z1"

STRUCTURE_ID = "better-z1:monster_inn"


def read_json(relative_path):
    return json.loads((RESOURCES / relative_path).read_text(encoding="utf-8"))


class MonsterInnResourceTests(unittest.TestCase):
    def test_structure_nbt_exists(self):
        nbt = DATA / "structures" / "monster_inn.nbt"
        self.assertTrue(nbt.is_file(), "缺少结构文件 structures/monster_inn.nbt")
        self.assertGreater(nbt.stat().st_size, 10000)

    def test_jigsaw_structure_points_to_pool_biome_and_heightmap(self):
        structure = read_json("data/better-z1/worldgen/structure/monster_inn.json")
        self.assertEqual(structure["type"], "minecraft:jigsaw")
        self.assertEqual(structure["start_pool"], STRUCTURE_ID + "/start_pool")
        self.assertEqual(structure["biomes"], "#better-z1:has_structure/monster_inn")
        self.assertEqual(structure["project_start_to_heightmap"], "WORLD_SURFACE_WG")
        # 结构里已删掉全部空气块，不会再挖地形，也就无需 beard 修补
        self.assertEqual(structure["terrain_adaptation"], "none")
        self.assertEqual(structure["start_height"], {"absolute": -4})
        self.assertEqual(structure["step"], "top_layer_modification")

    def test_template_pool_loads_the_saved_nbt(self):
        pool = read_json("data/better-z1/worldgen/template_pool/monster_inn/start_pool.json")
        self.assertEqual(pool["name"], STRUCTURE_ID + "/start_pool")
        locations = [element["element"]["location"] for element in pool["elements"]]
        self.assertEqual(locations, [STRUCTURE_ID])

    def test_structure_set_is_rarer_than_the_zombie_hut(self):
        inn = read_json("data/better-z1/worldgen/structure_set/monster_inn.json")
        hut = read_json("data/better-z1/worldgen/structure_set/zombie_hut.json")
        self.assertEqual([e["structure"] for e in inn["structures"]], [STRUCTURE_ID])
        self.assertGreater(inn["placement"]["spacing"], inn["placement"]["separation"])
        self.assertGreater(inn["placement"]["spacing"], hut["placement"]["spacing"])
        self.assertNotEqual(inn["placement"]["salt"], hut["placement"]["salt"])

    def test_biome_tag_limits_generation_to_flat_plains(self):
        tag = read_json("data/better-z1/tags/worldgen/biome/has_structure/monster_inn.json")
        # 只在平坦生物群系生成，避开山地 / 斜坡，防止建筑悬空
        self.assertNotIn("#minecraft:is_overworld", tag["values"])
        self.assertIn("minecraft:plains", tag["values"])
        forbidden = {
            "#minecraft:is_mountain",
            "#minecraft:is_hill",
            "minecraft:jagged_peaks",
            "minecraft:stony_peaks",
            "minecraft:windswept_hills",
        }
        self.assertFalse(forbidden & set(tag["values"]))

    def test_no_structure_block_left_in_nbt_bytes(self):
        # structure_block 的方块实体 id 会以明文出现在 nbt 里，粗筛一下防止存档时误把结构方块存进去
        raw = (DATA / "structures" / "monster_inn.nbt").read_bytes()
        self.assertNotIn(b"structure_block", raw)


if __name__ == "__main__":
    unittest.main()
