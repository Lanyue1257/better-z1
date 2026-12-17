import json
import re
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / "src" / "main" / "java" / "com" / "lanyue" / "tools"
ASSETS = ROOT / "src" / "main" / "resources" / "assets" / "better-z1"
DATA = ROOT / "src" / "main" / "resources" / "data" / "better-z1"


class SmallSpiderTests(unittest.TestCase):
    """小蜘蛛：体型 1/3、3 血、1 伤、活 15 秒、三种配色。"""

    def setUp(self):
        self.entity = (JAVA / "entity" / "SmallSpider.java").read_text(encoding="utf-8")
        self.mod_entities = (JAVA / "ModEntities.java").read_text(encoding="utf-8")
        self.main = (JAVA / "BetterZ1.java").read_text(encoding="utf-8")
        self.client = (ROOT / "src" / "client" / "java" / "com" / "lanyue" / "tools" / "client"
                       / "BetterZ1Client.java").read_text(encoding="utf-8")
        self.renderer = (ROOT / "src" / "client" / "java" / "com" / "lanyue" / "tools" / "client"
                         / "render" / "SmallSpiderRenderer.java").read_text(encoding="utf-8")

    def test_stats(self):
        self.assertIn("MAX_HEALTH = 3.0D", self.entity)
        self.assertIn("ATTACK_DAMAGE = 1.0D", self.entity)
        self.assertIn("LIFETIME_TICKS = 20 * 15", self.entity)
        self.assertIn("VARIANT_COUNT = 3", self.entity)

    def test_extends_vanilla_spider(self):
        self.assertIn("class SmallSpider extends Spider", self.entity)
        self.assertIn("Spider.createAttributes()", self.main)

    def test_hitbox_is_a_third(self):
        # 原版蜘蛛 1.4 × 0.9，三分之一
        self.assertIn("sized(0.47F, 0.3F)", self.mod_entities)

    def test_renderer_scales_and_picks_textures(self):
        self.assertIn("extends SpiderRenderer<SmallSpider>", self.renderer)
        self.assertIn("BODY_SCALE = 1.0F / 3.0F", self.renderer)
        # 影子也要跟着缩，否则地上会留一圈大影子
        self.assertIn("VANILLA_SPIDER_SHADOW_RADIUS = 0.8F", self.renderer)
        self.assertIn("this.shadowRadius = VANILLA_SPIDER_SHADOW_RADIUS * BODY_SCALE", self.renderer)
        self.assertIn("EntityRendererRegistry.register(ModEntities.SMALL_SPIDER", self.client)
        for tex in ("small_spider.png", "small_spider_red.png", "small_spider_green.png"):
            self.assertTrue((ASSETS / "textures" / "entity" / tex).exists(), msg=tex)

    def test_no_natural_spawn(self):
        self.assertNotRegex(self.main, r"ModEntities\.SMALL_SPIDER,\s*\n\s*\d+,")

    def test_spawn_setup(self):
        self.assertIn("SpawnPlacements.register(\n\t\t\t\tModEntities.SMALL_SPIDER", self.main)
        self.assertIn("FabricDefaultAttributeRegistry.register(\n\t\t\t\tModEntities.SMALL_SPIDER", self.main)

    def test_drops_nothing(self):
        loot = json.loads((DATA / "loot_tables" / "entities" / "small_spider.json").read_text(encoding="utf-8"))
        self.assertEqual(loot["pools"], [])
        self.assertTrue((ASSETS / "models" / "item" / "small_spider_spawn_egg.json").exists())

    def test_lang_keys(self):
        for name, text in (("zh_cn", "小蜘蛛"), ("en_us", "Small Spider")):
            raw = (ASSETS / "lang" / f"{name}.json").read_text(encoding="utf-8")
            self.assertIn("entity.better-z1.small_spider", raw)
            self.assertIn("item.better-z1.small_spider_spawn_egg", raw)
            self.assertIn(text, raw)


if __name__ == "__main__":
    unittest.main()
