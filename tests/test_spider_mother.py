import json
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / "src" / "main" / "java" / "com" / "lanyue" / "tools"
ASSETS = ROOT / "src" / "main" / "resources" / "assets" / "better-z1"
DATA = ROOT / "src" / "main" / "resources" / "data" / "better-z1"


class SpiderMotherTests(unittest.TestCase):
    """蛛母：1.5 倍体型、24 血、权重 45、白天不打人、死亡放 4 只小蜘蛛、两件掉落物。"""

    def setUp(self):
        self.entity = (JAVA / "entity" / "SpiderMother.java").read_text(encoding="utf-8")
        self.small = (JAVA / "entity" / "SmallSpider.java").read_text(encoding="utf-8")
        self.mod_entities = (JAVA / "ModEntities.java").read_text(encoding="utf-8")
        self.mod_items = (JAVA / "ModItems.java").read_text(encoding="utf-8")
        self.main = (JAVA / "BetterZ1.java").read_text(encoding="utf-8")
        self.client = (ROOT / "src" / "client" / "java" / "com" / "lanyue" / "tools" / "client"
                       / "BetterZ1Client.java").read_text(encoding="utf-8")
        self.renderer = (ROOT / "src" / "client" / "java" / "com" / "lanyue" / "tools" / "client"
                         / "render" / "SpiderMotherRenderer.java").read_text(encoding="utf-8")

    def test_stats(self):
        self.assertIn("class SpiderMother extends Spider", self.entity)
        self.assertIn("MAX_HEALTH = 24.0D", self.entity)
        self.assertIn("BABY_COUNT = 4", self.entity)
        self.assertIn("VARIANT_COUNT = 3", self.entity)
        # 伤害不动：属性注册里只有血量
        self.assertIn("Spider.createAttributes()", self.main)
        self.assertNotIn("ATTACK_DAMAGE, SpiderMother", self.main)

    def test_size_is_one_and_a_half(self):
        # 原版蜘蛛 1.4 × 0.9 的 1.5 倍
        self.assertIn("sized(2.1F, 1.35F)", self.mod_entities)
        self.assertIn("BODY_SCALE = 1.5F", self.renderer)
        self.assertIn("this.shadowRadius = VANILLA_SPIDER_SHADOW_RADIUS * BODY_SCALE", self.renderer)

    def test_daylight_gate_and_babies(self):
        self.assertIn("getLightLevelDependentMagicValue() >= DARK_ENOUGH", self.entity)
        self.assertIn("setTarget(null)", self.entity)
        self.assertIn("ModEntities.SMALL_SPIDER.create(level())", self.entity)

    def test_small_spider_always_hostile(self):
        self.assertIn("targetSelector.removeAllGoals(goal -> true)", self.small)
        self.assertIn("new NearestAttackableTargetGoal<>(this, Player.class, true)", self.small)

    def test_weight_matches_common_tier(self):
        self.assertRegex(self.main, r"ModEntities\.SPIDER_MOTHER,\s*\n\s*45,")
        self.assertIn("SpawnPlacements.register(\n\t\t\t\tModEntities.SPIDER_MOTHER", self.main)
        self.assertIn("FabricDefaultAttributeRegistry.register(\n\t\t\t\tModEntities.SPIDER_MOTHER", self.main)

    def test_drops(self):
        loot = json.loads((DATA / "loot_tables" / "entities" / "spider_mother.json").read_text(encoding="utf-8"))
        chances = {}
        for pool in loot["pools"]:
            entry = pool["entries"][0]
            chance = next(c["chance"] for c in entry["conditions"] if c["condition"] == "minecraft:random_chance")
            chances[entry["name"]] = chance
        self.assertAlmostEqual(chances["better-z1:sticky_string"], 0.3)
        self.assertAlmostEqual(chances["better-z1:crimson_spider_eye"], 0.1)
        # 原版线和蜘蛛眼只能从原版蜘蛛身上掉，模组怪不许掉
        self.assertNotIn("minecraft:string", chances)
        self.assertNotIn("minecraft:spider_eye", chances)
        for item in ("sticky_string", "crimson_spider_eye"):
            self.assertTrue((ASSETS / "textures" / "item" / f"{item}.png").exists(), msg=item)
            self.assertTrue((ASSETS / "models" / "item" / f"{item}.json").exists(), msg=item)
            self.assertIn(f'BetterZ1.id("{item}")', self.mod_items)

    def test_crimson_eye_is_black_red(self):
        from PIL import Image
        img = Image.open(ASSETS / "textures" / "item" / "crimson_spider_eye.png").convert("RGBA")
        pixels = [p for p in img.getdata() if p[3] > 0]
        avg_r = sum(p[0] for p in pixels) / len(pixels)
        avg_g = sum(p[1] for p in pixels) / len(pixels)
        avg_b = sum(p[2] for p in pixels) / len(pixels)
        # 黑红：整体偏红，蓝绿压得很低
        self.assertGreater(avg_r, avg_g + 20)
        self.assertGreater(avg_r, avg_b + 20)
        self.assertLess(avg_g, 110)

    def test_crimson_eye_shares_spider_eye_recipes(self):
        recipe = json.loads((DATA / "recipes" / "fermented_spider_eye.json").read_text(encoding="utf-8"))
        self.assertEqual(recipe["type"], "minecraft:crafting_shapeless")
        items = {i["item"] for i in recipe["ingredients"]}
        self.assertEqual(items, {"better-z1:crimson_spider_eye", "minecraft:brown_mushroom", "minecraft:sugar"})
        self.assertEqual(recipe["result"]["item"], "minecraft:fermented_spider_eye")

    def test_registration_and_lang(self):
        self.assertIn("EntityRendererRegistry.register(ModEntities.SPIDER_MOTHER", self.client)
        self.assertTrue((ASSETS / "models" / "item" / "spider_mother_spawn_egg.json").exists())
        for name, text in (("zh_cn", "蛛母"), ("en_us", "Spider Mother")):
            raw = (ASSETS / "lang" / f"{name}.json").read_text(encoding="utf-8")
            self.assertIn("entity.better-z1.spider_mother", raw)
            self.assertIn("item.better-z1.sticky_string", raw)
            self.assertIn("item.better-z1.crimson_spider_eye", raw)
            self.assertIn(text, raw)


if __name__ == "__main__":
    unittest.main()
