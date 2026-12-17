import json
import unittest
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
RES = ROOT / "src" / "main" / "resources"
JAVA = ROOT / "src" / "main" / "java" / "com" / "lanyue" / "tools"
ASSETS = RES / "assets" / "better-z1"
DATA = RES / "data" / "better-z1"


def load(p):
    return json.loads(p.read_text(encoding="utf-8"))


class GhostCreeperTests(unittest.TestCase):
    def test_entity_stats(self):
        src = (JAVA / "entity" / "GhostCreeper.java").read_text(encoding="utf-8")
        self.assertIn("extends Creeper", src)
        self.assertIn("EXPLOSION_RADIUS = 6.0F", src)
        self.assertIn("WITHER_RADIUS = 10.0D", src)
        self.assertIn("MobEffects.WITHER", src)
        self.assertIn("MAX_HEALTH = 50.0D", src)
        self.assertIn("NATURAL_SPAWN_CHANCE = 0.5F", src)
        # 比核能苦力怕（4.5）更狠，不是照抄
        self.assertNotIn("4.5F", src)

    def test_lingering_is_twenty_seconds_with_slowness_two(self):
        src = (JAVA / "entity" / "GhostCreeper.java").read_text(encoding="utf-8")
        self.assertIn("WITHER_DURATION = 400", src)
        self.assertIn("CLOUD_DURATION = 400", src)
        self.assertIn("SLOWNESS_AMPLIFIER = 1", src)
        self.assertIn("MobEffects.MOVEMENT_SLOWDOWN", src)
        # 云和爆点即时效果都要挂上缓慢 II
        self.assertEqual(src.count("MobEffects.MOVEMENT_SLOWDOWN"), 2)

    def test_registration(self):
        entities = (JAVA / "ModEntities.java").read_text(encoding="utf-8")
        self.assertIn('BetterZ1.id("ghost_creeper")', entities)
        self.assertIn("EntityType<GhostCreeper> GHOST_CREEPER", entities)
        main = (JAVA / "BetterZ1.java").read_text(encoding="utf-8")
        self.assertIn("GhostCreeper.maxHealth()", main)
        # 权重 1，和僵尸领主 / 王牌狙击手同档
        self.assertRegex(main, r"ModEntities\.GHOST_CREEPER,\s*1,\s*1,\s*1")
        items = (JAVA / "ModItems.java").read_text(encoding="utf-8")
        self.assertIn('BetterZ1.id("wither_dust")', items)
        self.assertIn("WITHER_DUST", items)
        client = (ROOT / "src" / "client" / "java" / "com" / "lanyue" / "tools" / "client" / "BetterZ1Client.java").read_text(encoding="utf-8")
        self.assertIn("ModEntities.GHOST_CREEPER, GhostCreeperRenderer::new", client)
        renderer = (ROOT / "src" / "client" / "java" / "com" / "lanyue" / "tools" / "client" / "render" / "GhostCreeperRenderer.java").read_text(encoding="utf-8")
        self.assertIn("RenderType.eyes(EYES)", renderer)

    def test_textures(self):
        for name in ("ghost_creeper", "ghost_creeper_eyes"):
            p = ASSETS / "textures" / "entity" / f"{name}.png"
            self.assertTrue(p.exists(), msg=name)
            self.assertEqual(Image.open(p).size, (64, 32))
        body = Image.open(ASSETS / "textures" / "entity" / "ghost_creeper.png").convert("RGBA")
        px = [body.getpixel((x, y)) for y in range(32) for x in range(64) if body.getpixel((x, y))[3] > 0]
        # 紫黑：蓝分量最大、整体偏暗
        avg = tuple(sum(c[i] for c in px) / len(px) for i in range(3))
        self.assertGreater(avg[2], avg[1], msg=f"不够紫: {avg}")
        self.assertGreater(avg[2], avg[0], msg=f"不够紫: {avg}")
        self.assertLess(sum(avg) / 3, 110, msg=f"不够黑: {avg}")

        eyes = Image.open(ASSETS / "textures" / "entity" / "ghost_creeper_eyes.png").convert("RGBA")
        lit = [(x, y) for y in range(32) for x in range(64) if eyes.getpixel((x, y))[3] > 0]
        self.assertEqual(len(lit), 8)
        for x, y in lit:
            r, g, b, _ = eyes.getpixel((x, y))
            self.assertGreater(b, g, msg=f"眼睛不够紫: {(r, g, b)}")

        dust = Image.open(ASSETS / "textures" / "item" / "wither_dust.png")
        self.assertEqual(dust.size, (16, 16))

    def test_loot_capped_at_two(self):
        loot = load(DATA / "loot_tables" / "entities" / "ghost_creeper.json")
        pool = next(p for p in loot["pools"]
                    if p["entries"][0]["name"] == "better-z1:wither_dust")
        funcs = {f["function"]: f for f in pool["entries"][0]["functions"]}
        self.assertEqual(funcs["minecraft:set_count"]["count"]["min"], 1.0)
        self.assertEqual(funcs["minecraft:set_count"]["count"]["max"], 2.0)
        self.assertEqual(funcs["minecraft:limit"]["max"], 2.0)
        self.assertEqual(funcs["minecraft:limit"]["min"], 1.0)
        self.assertEqual(loot["random_sequence"], "better-z1:entities/ghost_creeper")

    def test_advancement(self):
        adv = load(DATA / "advancements" / "run_i_want_to_fight.json")
        self.assertEqual(adv["parent"], "better-z1:can_this_make_a_nuke")
        self.assertEqual(adv["display"]["frame"], "challenge")
        self.assertEqual(adv["display"]["icon"]["item"], "better-z1:wither_dust")
        crit = adv["criteria"]["kill_ghost_creeper_with_sword"]
        self.assertEqual(crit["trigger"], "minecraft:player_killed_entity")
        self.assertEqual(crit["conditions"]["entity"]["type"], "better-z1:ghost_creeper")
        self.assertEqual(
            crit["conditions"]["killing_blow"]["source_entity"]["equipment"]["mainhand"]["tag"],
            "minecraft:swords",
        )

    def test_lang(self):
        zh = load(ASSETS / "lang" / "zh_cn.json")
        en = load(ASSETS / "lang" / "en_us.json")
        self.assertEqual(zh["entity.better-z1.ghost_creeper"], "鬼怕")
        self.assertEqual(zh["item.better-z1.wither_dust"], "凋零粉尘")
        self.assertEqual(zh["advancements.better-z1.run_i_want_to_fight.title"], "跑？我偏要打！")
        self.assertEqual(zh["advancements.better-z1.run_i_want_to_fight.description"], "用剑击杀一只鬼怕")
        self.assertIn("entity.better-z1.ghost_creeper", en)


if __name__ == "__main__":
    unittest.main()
