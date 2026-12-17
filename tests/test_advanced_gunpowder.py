import json
import unittest
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
RESOURCES = ROOT / "src" / "main" / "resources"
JAVA = ROOT / "src" / "main" / "java" / "com" / "lanyue" / "tools"
ASSETS = RESOURCES / "assets" / "better-z1"
DATA = RESOURCES / "data" / "better-z1"


def load(path):
    return json.loads(path.read_text(encoding="utf-8"))


class AdvancedGunpowderTests(unittest.TestCase):
    def test_item_registered(self):
        items = (JAVA / "ModItems.java").read_text(encoding="utf-8")
        self.assertIn("public static final Item ADVANCED_GUNPOWDER", items)
        self.assertIn('BetterZ1.id("advanced_gunpowder"), ADVANCED_GUNPOWDER', items)
        self.assertIn("entries.accept(ADVANCED_GUNPOWDER)", items)

    def test_texture_and_model_exist(self):
        tex = ASSETS / "textures" / "item" / "advanced_gunpowder.png"
        self.assertTrue(tex.exists())
        self.assertEqual(Image.open(tex).size, (16, 16))
        model = load(ASSETS / "models" / "item" / "advanced_gunpowder.json")
        self.assertEqual(model["parent"], "minecraft:item/generated")
        self.assertEqual(model["textures"]["layer0"], "better-z1:item/advanced_gunpowder")

    def test_texture_is_red_black(self):
        im = Image.open(ASSETS / "textures" / "item" / "advanced_gunpowder.png").convert("RGBA")
        pixels = [(r, g, b) for r, g, b, a in im.getdata() if a > 0]
        self.assertTrue(pixels)
        for r, g, b in pixels:
            self.assertGreater(r, g, msg=f"像素 {r},{g},{b} 不够红")
            self.assertGreater(r, b)

    def test_dropped_by_hell_creeper(self):
        loot = load(DATA / "loot_tables" / "entities" / "hell_creeper.json")
        names = [p["entries"][0]["name"] for p in loot["pools"]]
        self.assertIn("better-z1:advanced_gunpowder", names)
        pool = next(p for p in loot["pools"] if p["entries"][0]["name"] == "better-z1:advanced_gunpowder")
        count = pool["entries"][0]["functions"][0]["count"]
        self.assertEqual((count["min"], count["max"]), (1.0, 3.0))
        self.assertIn("minecraft:looting_enchant", [f["function"] for f in pool["entries"][0]["functions"]])

    def test_creeper_bang_advancement(self):
        adv = load(DATA / "advancements" / "creeper_bang.json")
        self.assertEqual(adv["parent"], "better-z1:root")
        self.assertEqual(adv["display"]["icon"]["item"], "better-z1:advanced_gunpowder")
        criterion = adv["criteria"]["kill_hell_creeper"]
        self.assertEqual(criterion["trigger"], "minecraft:player_killed_entity")
        self.assertEqual(criterion["conditions"]["entity"]["type"], "better-z1:hell_creeper")

    def test_my_domain_advancement(self):
        adv = load(DATA / "advancements" / "my_domain.json")
        self.assertEqual(adv["parent"], "better-z1:creeper_bang")
        self.assertEqual(adv["display"]["icon"]["item"], "minecraft:netherrack")
        criterion = adv["criteria"]["kill_hell_creeper_in_nether"]
        self.assertEqual(criterion["trigger"], "minecraft:player_killed_entity")
        entity = criterion["conditions"]["entity"]
        self.assertEqual(entity["type"], "better-z1:hell_creeper")
        self.assertEqual(entity["location"]["dimension"], "minecraft:the_nether")

    def test_near_entity_trigger_removed(self):
        # 「看一眼」已取消，改成击杀触发；自定义准则类与注册都不应再存在
        self.assertFalse((JAVA / "advancement" / "NearEntityTrigger.java").exists())
        init = (JAVA / "BetterZ1.java").read_text(encoding="utf-8")
        self.assertNotIn("NearEntityTrigger", init)
        creeper = (JAVA / "entity" / "HellCreeper.java").read_text(encoding="utf-8")
        self.assertNotIn("NearEntityTrigger", creeper)
        self.assertNotIn("NEAR_RADIUS", creeper)
        for path in (DATA / "advancements").glob("*.json"):
            self.assertNotIn("better-z1:near_entity", path.read_text(encoding="utf-8"), msg=path.name)

    def test_lang_keys(self):
        for name in ("zh_cn", "en_us"):
            lang = load(ASSETS / "lang" / f"{name}.json")
            for key in (
                "item.better-z1.advanced_gunpowder",
                "advancements.better-z1.creeper_bang.title",
                "advancements.better-z1.creeper_bang.description",
                "advancements.better-z1.my_domain.title",
                "advancements.better-z1.my_domain.description",
            ):
                self.assertIn(key, lang, msg=f"{name} 缺少 {key}")
        zh = load(ASSETS / "lang" / "zh_cn.json")
        self.assertEqual(zh["item.better-z1.advanced_gunpowder"], "高级火药")
        self.assertEqual(zh["advancements.better-z1.creeper_bang.title"], "苦力怕！！")
        self.assertEqual(zh["advancements.better-z1.my_domain.title"], "我的领域")


if __name__ == "__main__":
    unittest.main()
