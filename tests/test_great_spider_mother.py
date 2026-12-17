import json
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / "src" / "main" / "java" / "com" / "lanyue" / "tools"
ASSETS = ROOT / "src" / "main" / "resources" / "assets" / "better-z1"
DATA = ROOT / "src" / "main" / "resources" / "data" / "better-z1"


class GreatSpiderMotherTests(unittest.TestCase):
    """大蛛母：3 倍体型、48 血、3.5 点伤害、权重 15、死放 2 只蛛母 + 8 只小蜘蛛。"""

    def setUp(self):
        self.entity = (JAVA / "entity" / "GreatSpiderMother.java").read_text(encoding="utf-8")
        self.mother = (JAVA / "entity" / "SpiderMother.java").read_text(encoding="utf-8")
        self.mod_entities = (JAVA / "ModEntities.java").read_text(encoding="utf-8")
        self.main = (JAVA / "BetterZ1.java").read_text(encoding="utf-8")
        self.client = (ROOT / "src" / "client" / "java" / "com" / "lanyue" / "tools" / "client"
                       / "BetterZ1Client.java").read_text(encoding="utf-8")
        self.renderer = (ROOT / "src" / "client" / "java" / "com" / "lanyue" / "tools" / "client"
                         / "render" / "GreatSpiderMotherRenderer.java").read_text(encoding="utf-8")

    def test_stats(self):
        self.assertIn("class GreatSpiderMother extends SpiderMother", self.entity)
        self.assertIn("MAX_HEALTH = 48.0D", self.entity)
        self.assertIn("ATTACK_DAMAGE = 3.5D", self.entity)
        self.assertIn("MOTHER_COUNT = 2", self.entity)
        self.assertIn("Attributes.ATTACK_DAMAGE, GreatSpiderMother.ATTACK_DAMAGE", self.main)

    def test_size_is_triple(self):
        # 原版蜘蛛 1.4 × 0.9 的 3 倍
        self.assertIn("sized(4.2F, 2.7F)", self.mod_entities)
        self.assertIn("BODY_SCALE = 3.0F", self.renderer)
        self.assertIn("this.shadowRadius = VANILLA_SPIDER_SHADOW_RADIUS * BODY_SCALE", self.renderer)

    def test_daylight_gate_is_inherited(self):
        self.assertIn("getLightLevelDependentMagicValue() >= DARK_ENOUGH", self.mother)
        # 血量上限走可覆盖的方法，子类才不会被打回 24
        self.assertIn("protected double maxHealth()", self.mother)
        self.assertIn("protected double maxHealth()", self.entity)
        self.assertIn("return MAX_HEALTH;", self.entity)

    def test_death_spawns_two_mothers_and_eight_babies(self):
        self.assertIn("protected void spawnDeathSpawns()", self.entity)
        self.assertIn("ModEntities.SPIDER_MOTHER.create(level())", self.entity)
        self.assertIn("MOTHER_COUNT; i++", self.entity)
        self.assertIn("SMALL_SPIDER_COUNT = 8", self.entity)
        self.assertIn("SMALL_SPIDER_COUNT; i++", self.entity)
        # 蛛母仍然是放 4 只小蜘蛛
        self.assertIn("SmallSpider baby = ModEntities.SMALL_SPIDER.create(level())", self.mother)

    def test_weight_and_spawn_setup(self):
        self.assertRegex(self.main, r"ModEntities\.GREAT_SPIDER_MOTHER,\s*\n\s*15,")
        self.assertIn("SpawnPlacements.register(\n\t\t\t\tModEntities.GREAT_SPIDER_MOTHER", self.main)
        self.assertIn("FabricDefaultAttributeRegistry.register(\n\t\t\t\tModEntities.GREAT_SPIDER_MOTHER", self.main)
        self.assertIn("EntityRendererRegistry.register(ModEntities.GREAT_SPIDER_MOTHER", self.client)

    def test_drops(self):
        loot = json.loads((DATA / "loot_tables" / "entities" / "great_spider_mother.json").read_text(encoding="utf-8"))
        string_pool, eye_pool, cobweb_pool = loot["pools"]

        string_entry = string_pool["entries"][0]
        self.assertEqual(string_entry["name"], "better-z1:sticky_string")
        counts = {f["function"]: f for f in string_entry["functions"]}
        self.assertEqual(counts["minecraft:set_count"]["count"]["min"], 3.0)
        self.assertEqual(counts["minecraft:limit"]["limit"]["max"], 5.0)

        eye_entry = eye_pool["entries"][0]
        self.assertEqual(eye_entry["name"], "better-z1:crimson_spider_eye")
        chance = next(c for c in eye_entry["conditions"]
                      if c["condition"] == "minecraft:random_chance_with_looting")
        # 30% 基础，抢夺每级 +24%，抢夺 III 时必掉
        self.assertAlmostEqual(chance["chance"], 0.3)
        self.assertGreaterEqual(chance["chance"] + chance["looting_multiplier"] * 3, 0.999)

        # 蜘蛛网：低概率掉落
        cobweb_entry = cobweb_pool["entries"][0]
        self.assertEqual(cobweb_entry["name"], "minecraft:cobweb")
        cobweb_chance = next(c for c in cobweb_pool["conditions"]
                             if c["condition"] == "minecraft:random_chance_with_looting")
        self.assertLess(cobweb_chance["chance"], 0.25)

    def test_lang_and_egg(self):
        self.assertTrue((ASSETS / "models" / "item" / "great_spider_mother_spawn_egg.json").exists())
        for name, text in (("zh_cn", "大蛛母"), ("en_us", "Great Spider Mother")):
            raw = (ASSETS / "lang" / f"{name}.json").read_text(encoding="utf-8")
            self.assertIn("entity.better-z1.great_spider_mother", raw)
            self.assertIn("item.better-z1.great_spider_mother_spawn_egg", raw)
            self.assertIn(text, raw)


if __name__ == "__main__":
    unittest.main()
