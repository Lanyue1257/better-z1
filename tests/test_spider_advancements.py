import json
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
ADV = ROOT / "src" / "main" / "resources" / "data" / "better-z1" / "advancements"
ASSETS = ROOT / "src" / "main" / "resources" / "assets" / "better-z1"
JAVA = ROOT / "src" / "main" / "java" / "com" / "lanyue" / "tools"


class SpiderAdvancementTests(unittest.TestCase):
    """三条蜘蛛系进度：结构、图标、文案，以及两条代码发牌的占位准则。"""

    def load(self, name):
        return json.loads((ADV / f"{name}.json").read_text(encoding="utf-8"))

    def test_dead_yet(self):
        adv = self.load("dead_yet")
        self.assertEqual(adv["parent"], "better-z1:root")
        self.assertEqual(adv["display"]["icon"]["item"], "better-z1:crimson_spider_eye")
        crit = adv["criteria"]["kill_spider_mother"]
        self.assertEqual(crit["trigger"], "minecraft:player_killed_entity")
        self.assertEqual(crit["conditions"]["entity"]["type"], "better-z1:spider_mother")

    def test_kill_them_all(self):
        adv = self.load("kill_them_all")
        self.assertEqual(adv["parent"], "better-z1:dead_yet")
        self.assertEqual(adv["display"]["frame"], "challenge")
        self.assertEqual(adv["criteria"]["code"]["trigger"], "minecraft:impossible")

    def test_fight_them_all(self):
        adv = self.load("fight_them_all")
        # 和【全给我死！】并列，但只是普通进度，条件就是杀一只大蛛母
        self.assertEqual(adv["parent"], "better-z1:dead_yet")
        self.assertEqual(adv["display"]["frame"], "task")
        crit = adv["criteria"]["kill_great_spider_mother"]
        self.assertEqual(crit["trigger"], "minecraft:player_killed_entity")
        self.assertEqual(crit["conditions"]["entity"]["type"], "better-z1:great_spider_mother")

    def test_code_award_wiring(self):
        helper = (JAVA / "advancement" / "SpiderAdvancements.java").read_text(encoding="utf-8")
        self.assertIn('BetterZ1.id("kill_them_all")', helper)
        self.assertNotIn("fight_them_all", helper)
        self.assertIn("SWEEP_KILL_COUNT = 4", helper)
        self.assertIn("player.getAdvancements().award(advancement, CODE_CRITERION)", helper)
        self.assertIn("instanceof SwordItem", helper)

        small = (JAVA / "entity" / "SmallSpider.java").read_text(encoding="utf-8")
        mother = (JAVA / "entity" / "SpiderMother.java").read_text(encoding="utf-8")
        great = (JAVA / "entity" / "GreatSpiderMother.java").read_text(encoding="utf-8")
        self.assertIn("SpiderAdvancements.onSmallSpiderKilled", small)
        # 大蛛母改回普通进度后，蛛母/大蛛母不再参与代码发牌
        self.assertNotIn("SpiderAdvancements", mother)
        self.assertNotIn("SpiderAdvancements", great)
        self.assertIn("SMALL_SPIDER_COUNT = 8", great)

    def test_lang_keys(self):
        for name in ("dead_yet", "kill_them_all", "fight_them_all"):
            for lang in ("zh_cn", "en_us"):
                raw = (ASSETS / "lang" / f"{lang}.json").read_text(encoding="utf-8")
                self.assertIn(f"advancements.better-z1.{name}.title", raw)
                self.assertIn(f"advancements.better-z1.{name}.description", raw)
        zh = (ASSETS / "lang" / "zh_cn.json").read_text(encoding="utf-8")
        for text in ("死了吗？还没死？", "全给我死！", "打吧，全都打！"):
            self.assertIn(text, zh)

    def test_damage_and_weight(self):
        great = (JAVA / "entity" / "GreatSpiderMother.java").read_text(encoding="utf-8")
        self.assertIn("ATTACK_DAMAGE = 3.5D", great)
        main = (JAVA / "BetterZ1.java").read_text(encoding="utf-8")
        self.assertRegex(main, r"ModEntities\.GREAT_SPIDER_MOTHER,\s*\n\s*15,")
        self.assertIn("Attributes.ATTACK_DAMAGE, GreatSpiderMother.ATTACK_DAMAGE", main)


if __name__ == "__main__":
    unittest.main()
