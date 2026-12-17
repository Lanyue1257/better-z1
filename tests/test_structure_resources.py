import json
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
RESOURCES = ROOT / "src" / "main" / "resources"
DATA = RESOURCES / "data" / "better-z1"

STRUCTURE_ID = "better-z1:zombie_hut"
LOOT_ID = "better-z1:chests/zombie_hut"


def read_json(relative_path):
    return json.loads((RESOURCES / relative_path).read_text(encoding="utf-8"))


class ZombieHutResourceTests(unittest.TestCase):
    def test_structure_nbt_exists(self):
        nbt = DATA / "structures" / "zombie_hut.nbt"
        self.assertTrue(nbt.is_file(), "缺少结构文件 structures/zombie_hut.nbt")
        self.assertGreater(nbt.stat().st_size, 0)

    def test_jigsaw_structure_points_to_pool_biome_and_heightmap(self):
        structure = read_json("data/better-z1/worldgen/structure/zombie_hut.json")
        self.assertEqual(structure["type"], "minecraft:jigsaw")
        self.assertEqual(structure["start_pool"], STRUCTURE_ID + "/start_pool")
        self.assertEqual(structure["biomes"], "#better-z1:has_structure/zombie_hut")
        self.assertEqual(structure["project_start_to_heightmap"], "WORLD_SURFACE_WG")

    def test_template_pool_loads_the_saved_nbt(self):
        pool = read_json("data/better-z1/worldgen/template_pool/zombie_hut/start_pool.json")
        self.assertEqual(pool["name"], STRUCTURE_ID + "/start_pool")
        locations = [element["element"]["location"] for element in pool["elements"]]
        self.assertEqual(locations, [STRUCTURE_ID])

    def test_structure_set_references_the_structure(self):
        structure_set = read_json("data/better-z1/worldgen/structure_set/zombie_hut.json")
        ids = [entry["structure"] for entry in structure_set["structures"]]
        self.assertEqual(ids, [STRUCTURE_ID])
        self.assertGreater(structure_set["placement"]["spacing"], structure_set["placement"]["separation"])

    def test_biome_tag_allows_overworld(self):
        tag = read_json("data/better-z1/tags/worldgen/biome/has_structure/zombie_hut.json")
        self.assertIn("#minecraft:is_overworld", tag["values"])

    def test_chest_loot_table_has_mod_items(self):
        loot = read_json("data/better-z1/loot_tables/chests/zombie_hut.json")
        self.assertEqual(loot["type"], "minecraft:chest")
        names = {entry["name"] for pool in loot["pools"] for entry in pool["entries"]}
        self.assertIn("better-z1:bloody_iron_ingot", names)
        self.assertIn("better-z1:blood_pearl", names)

    def test_zombie_hut_advancement_triggers_on_entering_structure(self):
        adv = read_json("data/better-z1/advancements/zombie_hut.json")
        self.assertEqual(adv["parent"], "better-z1:strange_eyes")
        criterion = adv["criteria"]["enter_zombie_hut"]
        self.assertEqual(criterion["trigger"], "minecraft:location")
        self.assertEqual(criterion["conditions"]["player"]["location"]["structure"], STRUCTURE_ID)

    def test_advancement_graph_is_one_line_with_two_branches(self):
        parent_of = {}
        for path in (DATA / "advancements").glob("*.json"):
            data = json.loads(path.read_text(encoding="utf-8"))
            parent_of[path.stem] = data.get("parent")
        self.assertEqual(parent_of["strange_eyes"], "better-z1:root")
        self.assertEqual(parent_of["soldier_zombie"], "better-z1:strange_eyes")
        self.assertEqual(parent_of["zombie_hut"], "better-z1:strange_eyes")

    def test_saved_nbt_has_no_stray_structure_block_and_chests_have_loot(self):
        try:
            import nbtlib
        except ImportError:
            self.skipTest("未安装 nbtlib，跳过 nbt 内容校验")

        root = nbtlib.load(str(DATA / "structures" / "zombie_hut.nbt"))
        block_entity_ids = [str(b["nbt"].get("id", "")) for b in root["blocks"] if "nbt" in b]
        self.assertNotIn("minecraft:structure_block", block_entity_ids)

        chests = [b for b in root["blocks"] if "nbt" in b and str(b["nbt"].get("id", "")) == "minecraft:chest"]
        self.assertTrue(chests)
        for chest in chests:
            self.assertEqual(str(chest["nbt"].get("LootTable")), LOOT_ID)

        spawners = [b for b in root["blocks"] if "nbt" in b and str(b["nbt"].get("id", "")) == "minecraft:mob_spawner"]
        self.assertTrue(spawners)
        for spawner in spawners:
            entity_id = str(spawner["nbt"]["SpawnData"]["entity"]["id"])
            self.assertTrue(entity_id.startswith("better-z1:"), entity_id)


if __name__ == "__main__":
    unittest.main()
