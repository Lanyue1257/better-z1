import json
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / "src" / "main" / "java" / "com" / "lanyue" / "tools"
CLIENT = ROOT / "src" / "client" / "java" / "com" / "lanyue" / "tools" / "client"
ASSETS = ROOT / "src" / "main" / "resources" / "assets" / "better-z1"
DATA = ROOT / "src" / "main" / "resources" / "data" / "better-z1"


class GiantVenomSpiderTests(unittest.TestCase):
    """巨毒蜘蛛：洞穴蜘蛛血统、24 血 / 10 护甲 / 3 伤害、中毒 II + 虚弱 II、权重 1、死放 4 只洞穴蜘蛛。"""

    def setUp(self):
        self.entity = (JAVA / "entity" / "GiantVenomSpider.java").read_text(encoding="utf-8")
        self.mod_entities = (JAVA / "ModEntities.java").read_text(encoding="utf-8")
        self.main = (JAVA / "BetterZ1.java").read_text(encoding="utf-8")
        self.items = (JAVA / "ModItems.java").read_text(encoding="utf-8")
        self.client = (CLIENT / "BetterZ1Client.java").read_text(encoding="utf-8")
        self.renderer = (CLIENT / "render" / "GiantVenomSpiderRenderer.java").read_text(encoding="utf-8")

    def test_stats(self):
        self.assertIn("class GiantVenomSpider extends CaveSpider", self.entity)
        self.assertIn("MAX_HEALTH = 34.0D", self.entity)
        self.assertIn("ATTACK_DAMAGE = 3.0D", self.entity)
        self.assertIn("ARMOR = 10.0D", self.entity)
        self.assertIn("Attributes.ARMOR, GiantVenomSpider.ARMOR", self.main)
        self.assertIn("Attributes.ATTACK_DAMAGE, GiantVenomSpider.ATTACK_DAMAGE", self.main)

    def test_effects(self):
        self.assertIn("MobEffects.POISON, EFFECT_TICKS, 1", self.entity)
        self.assertIn("MobEffects.WEAKNESS, EFFECT_TICKS, 1", self.entity)
        self.assertIn("EFFECT_TICKS = 20 * 10", self.entity)

    def test_size_is_one_and_a_half(self):
        # 原版洞穴蜘蛛 0.7×0.5 → 1.05×0.75
        self.assertIn("sized(1.05F, 0.75F)", self.mod_entities)
        # 原版洞穴蜘蛛渲染时自己缩放 0.7，乘 1.5 = 1.05
        self.assertIn("BODY_SCALE = 1.05F", self.renderer)
        self.assertIn("this.shadowRadius = VANILLA_SPIDER_SHADOW_RADIUS * BODY_SCALE", self.renderer)

    def test_always_hostile(self):
        self.assertIn("this.targetSelector.removeAllGoals(goal -> true)", self.entity)
        self.assertIn("NearestAttackableTargetGoal<>(this, Player.class, true)", self.entity)

    def test_death_spawns_vanilla_cave_spiders(self):
        self.assertIn("EntityType.CAVE_SPIDER.create(level())", self.entity)
        self.assertIn("CAVE_SPIDER_COUNT = 4", self.entity)

    def test_weight_and_spawn_setup(self):
        self.assertRegex(self.main, r"ModEntities\.GIANT_VENOM_SPIDER,\s*\n\s*1,")
        self.assertIn("SpawnPlacements.register(\n\t\t\t\tModEntities.GIANT_VENOM_SPIDER", self.main)
        self.assertIn("FabricDefaultAttributeRegistry.register(\n\t\t\t\tModEntities.GIANT_VENOM_SPIDER", self.main)
        self.assertIn("EntityRendererRegistry.register(ModEntities.GIANT_VENOM_SPIDER", self.client)

    def test_drops(self):
        loot = json.loads((DATA / "loot_tables" / "entities" / "giant_venom_spider.json").read_text(encoding="utf-8"))
        entry = loot["pools"][0]["entries"][0]
        self.assertEqual(entry["name"], "better-z1:venom_gland")
        count = next(f for f in entry["functions"] if f["function"] == "minecraft:set_count")
        self.assertEqual(count["count"]["min"], 1.0)
        self.assertEqual(count["count"]["max"], 2.0)
        # 抢夺不提升数量
        self.assertNotIn("minecraft:looting_enchant", json.dumps(loot))

    def test_assets_and_lang(self):
        self.assertTrue((ASSETS / "textures" / "entity" / "giant_venom_spider.png").exists())
        self.assertTrue((ASSETS / "textures" / "item" / "venom_gland.png").exists())
        self.assertTrue((ASSETS / "models" / "item" / "venom_gland.json").exists())
        self.assertTrue((ASSETS / "models" / "item" / "giant_venom_spider_spawn_egg.json").exists())
        for name, text in (("zh_cn", "巨毒蜘蛛"), ("en_us", "Giant Venom Spider")):
            raw = (ASSETS / "lang" / f"{name}.json").read_text(encoding="utf-8")
            self.assertIn("entity.better-z1.giant_venom_spider", raw)
            self.assertIn("item.better-z1.venom_gland", raw)
            self.assertIn(text, raw)
        assert "VENOM_GLAND" in self.items and "GIANT_VENOM_SPIDER_SPAWN_EGG" in self.items


if __name__ == "__main__":
    unittest.main()
