import json
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / "src" / "main" / "java" / "com" / "lanyue" / "tools"
ASSETS = ROOT / "src" / "main" / "resources" / "assets" / "better-z1"
DATA = ROOT / "src" / "main" / "resources" / "data" / "better-z1"


class SpiderExtraTests(unittest.TestCase):
    """【不过如此】挑战、蜘蛛网两条新配方、蜘蛛精的眼睛。"""

    def load_adv(self, name):
        return json.loads((DATA / "advancements" / f"{name}.json").read_text(encoding="utf-8"))

    def load_recipe(self, name):
        return json.loads((DATA / "recipes" / f"{name}.json").read_text(encoding="utf-8"))

    def test_not_that_tough_advancement(self):
        adv = self.load_adv("not_that_tough")
        # 挂在【打吧，全都打！】后面
        self.assertEqual(adv["parent"], "better-z1:fight_them_all")
        self.assertEqual(adv["display"]["frame"], "challenge")
        self.assertEqual(adv["display"]["icon"]["item"], "better-z1:venom_gland")
        crit = adv["criteria"]["kill_giant_venom_spider"]
        self.assertEqual(crit["trigger"], "minecraft:player_killed_entity")
        self.assertEqual(crit["conditions"]["entity"]["type"], "better-z1:giant_venom_spider")

    def test_cobweb_recipe(self):
        recipe = self.load_recipe("cobweb_from_sticky_string")
        self.assertEqual(recipe["type"], "minecraft:crafting_shaped")
        self.assertEqual(recipe["pattern"], ["###", "###", "###"])
        self.assertEqual(recipe["key"]["#"]["item"], "better-z1:sticky_string")
        self.assertEqual(recipe["result"]["item"], "minecraft:cobweb")

    def test_spider_fairy_eye_recipe(self):
        recipe = self.load_recipe("spider_fairy_eye")
        self.assertEqual(recipe["pattern"], ["CGC", "EDE", "CCC"])
        self.assertEqual(recipe["key"]["D"]["item"], "minecraft:diamond")
        self.assertEqual(recipe["key"]["G"]["item"], "better-z1:venom_gland")
        self.assertEqual(recipe["key"]["E"]["item"], "better-z1:crimson_spider_eye")
        self.assertEqual(recipe["key"]["C"]["item"], "minecraft:cobweb")
        self.assertEqual(recipe["result"]["item"], "better-z1:spider_fairy_eye")

    def test_spider_fairy_eye_assets(self):
        self.assertTrue((ASSETS / "textures" / "item" / "spider_fairy_eye.png").exists())
        self.assertTrue((ASSETS / "models" / "item" / "spider_fairy_eye.json").exists())
        items = (JAVA / "ModItems.java").read_text(encoding="utf-8")
        self.assertIn('BetterZ1.id("spider_fairy_eye"), SPIDER_FAIRY_EYE', items)
        self.assertIn("entries.accept(SPIDER_FAIRY_EYE)", items)

    def test_lang(self):
        for name, texts in (
            ("zh_cn", ("蜘蛛精的眼睛", "不过如此", "击杀巨毒蜘蛛")),
            ("en_us", ("Spider Fairy Eye", "That's All?", "Kill a Giant Venom Spider")),
        ):
            raw = (ASSETS / "lang" / f"{name}.json").read_text(encoding="utf-8")
            self.assertIn("item.better-z1.spider_fairy_eye", raw)
            for text in texts:
                self.assertIn(text, raw)


if __name__ == "__main__":
    unittest.main()
