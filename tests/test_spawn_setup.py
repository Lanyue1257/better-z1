import re
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / "src" / "main" / "java" / "com" / "lanyue" / "tools"
CLIENT = ROOT / "src" / "client" / "java" / "com" / "lanyue" / "tools" / "client"

MOBS = [
    "BLOOD_ZOMBIE", "SOLDIER_ZOMBIE", "ZOMBIE_LORD", "SKELETON_DEADLY", "SMALL_SKELETON",
    "ACE_SNIPER", "HELL_CREEPER", "NUCLEAR_CREEPER", "GHOST_CREEPER",
]


class SpawnSetupTests(unittest.TestCase):
    """主线回归：放进生成表的怪，必须同时有刷怪位置约束、默认属性和渲染器。"""

    def setUp(self):
        self.main = (JAVA / "BetterZ1.java").read_text(encoding="utf-8")
        self.client = (CLIENT / "BetterZ1Client.java").read_text(encoding="utf-8")

    def test_every_spawned_mob_has_spawn_placement(self):
        placed = set(re.findall(r"SpawnPlacements\.register\(\s*ModEntities\.(\w+)", self.main))
        for mob in MOBS:
            self.assertIn(mob, placed, msg=f"{mob} 没有 SpawnPlacements，会不分昼夜刷出")

    def test_every_spawned_mob_has_attributes(self):
        attrs = set(re.findall(r"FabricDefaultAttributeRegistry\.register\(\s*ModEntities\.(\w+)", self.main))
        for mob in MOBS:
            self.assertIn(mob, attrs, msg=f"{mob} 没有默认属性")

    def test_every_entity_has_renderer(self):
        renderers = set(re.findall(r"EntityRendererRegistry\.register\(ModEntities\.(\w+)", self.client))
        entities = (JAVA / "ModEntities.java").read_text(encoding="utf-8")
        consts = set(re.findall(r"EntityType<[\w.]+>\s+(\w+)\s*=", entities))
        for const in consts:
            self.assertIn(const, renderers, msg=f"{const} 没有注册渲染器")

    def test_overworld_weights_are_in_three_tiers(self):
        weights = dict(re.findall(
            r"BiomeSelectors\.foundInOverworld\(\),\s*MobCategory\.MONSTER,\s*ModEntities\.(\w+),\s*(\d+),",
            self.main))
        common = {"BLOOD_ZOMBIE", "SKELETON_DEADLY", "HELL_CREEPER"}
        elite = {"SOLDIER_ZOMBIE", "SMALL_SKELETON", "NUCLEAR_CREEPER"}
        rare = {"ZOMBIE_LORD", "ACE_SNIPER", "GHOST_CREEPER"}
        for mob in common:
            self.assertEqual(weights[mob], "45", msg=mob)
        for mob in elite:
            self.assertEqual(weights[mob], "15", msg=mob)
        for mob in rare:
            self.assertEqual(weights[mob], "1", msg=mob)


if __name__ == "__main__":
    unittest.main()
