import json
import re
import unittest
from collections import Counter
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
RESOURCES = ROOT / "src" / "main" / "resources"
JAVA = ROOT / "src" / "main" / "java" / "com" / "lanyue" / "tools"
ASSETS = RESOURCES / "assets" / "better-z1"
DATA = RESOURCES / "data" / "better-z1"


class AceSniperTests(unittest.TestCase):
    def test_entity_spawn_egg_renderer_and_localization_are_registered(self):
        entities = (JAVA / "ModEntities.java").read_text(encoding="utf-8")
        items = (JAVA / "ModItems.java").read_text(encoding="utf-8")
        client = (ROOT / "src/client/java/com/lanyue/tools/client/BetterZ1Client.java").read_text(encoding="utf-8")
        zh = json.loads((ASSETS / "lang/zh_cn.json").read_text(encoding="utf-8"))
        en = json.loads((ASSETS / "lang/en_us.json").read_text(encoding="utf-8"))
        self.assertIn('BetterZ1.id("ace_sniper")', entities)
        self.assertIn('BetterZ1.id("ace_sniper_spawn_egg")', items)
        self.assertIn("AceSniperRenderer::new", client)
        self.assertEqual(zh["entity.better-z1.ace_sniper"], "王牌狙击手")
        self.assertEqual(zh["item.better-z1.ace_sniper_spawn_egg"], "王牌狙击手刷怪蛋")
        self.assertEqual(en["entity.better-z1.ace_sniper"], "Ace Sniper")

    def test_custom_texture_is_blue_with_goggles(self):
        renderer = (ROOT / "src/client/java/com/lanyue/tools/client/render/AceSniperRenderer.java").read_text(
            encoding="utf-8")
        self.assertIn("textures/entity/ace_sniper.png", renderer)
        png = ASSETS / "textures/entity/ace_sniper.png"
        self.assertTrue(png.exists(), png)
        with Image.open(png) as im:
            self.assertEqual(im.size, (64, 32))
            im = im.convert("RGBA")
            px = im.load()
            bones = [(r, g, b) for x in range(64) for y in range(32) for r, g, b, a in [px[x, y]] if a > 0]
        avg_r = sum(p[0] for p in bones) / len(bones)
        avg_b = sum(p[2] for p in bones) / len(bones)
        self.assertGreater(avg_b, avg_r + 30, (avg_r, avg_b))
        # 护目镜：正面 y=11 应是一整条暗色镜片
        lens_row = [px[x, 11] for x in range(8, 16)]
        self.assertTrue(all(max(c[:3]) < 150 for c in lens_row), lens_row)
        self.assertGreaterEqual(sum(1 for c in lens_row if max(c[:3]) < 30), 4, lens_row)

    def test_health_follow_range_and_permanent_speed_one_effect(self):
        source = (JAVA / "entity" / "AceSniperSkeleton.java").read_text(encoding="utf-8")
        self.assertIn("extends Skeleton", source)
        self.assertIn("MAX_HEALTH = 25.0D", source)
        self.assertIn("FOLLOW_RANGE = 24.0D", source)
        self.assertIn("Attributes.FOLLOW_RANGE", source)
        self.assertIn("MobEffects.MOVEMENT_SPEED", source)
        self.assertIn("MobEffectInstance.INFINITE_DURATION", source)

    def test_equipment_is_fixed_not_random(self):
        source = (JAVA / "entity" / "AceSniperSkeleton.java").read_text(encoding="utf-8")
        for expected in (
            "IRON_PROTECTION_LEVEL = 3",
            "PROJECTILE_PROTECTION, 4",
            "ALL_DAMAGE_PROTECTION, protectionLevel",
            "POWER_ARROWS, 3",
            "PUNCH_ARROWS, 2",
            "FLAMING_ARROWS, 1",
        ):
            self.assertIn(expected, source)
        # 铁甲固定穿衣服、裤子、鞋子；头盔永远走钻石头盔
        for piece in ("IRON_CHESTPLATE", "IRON_LEGGINGS", "IRON_BOOTS", "DIAMOND_HELMET"):
            self.assertIn(piece, source)
        self.assertNotIn("EquipmentSlot.HEAD, Items.IRON_HELMET", source)
        # 随机钻石甲那套设定已经取消
        self.assertNotIn("IRON_SET_CHANCE", source)
        self.assertNotIn("DIAMOND_GEAR_CHANCE", source)
        self.assertNotIn("diamondPieceFor", source)
        self.assertNotIn("DIAMOND_CHESTPLATE", source)

    def test_ace_advancement_is_a_challenge(self):
        adv = json.loads((DATA / "advancements/i_am_the_ace.json").read_text(encoding="utf-8"))
        lord = json.loads((DATA / "advancements/zombie_lord.json").read_text(encoding="utf-8"))
        self.assertEqual(adv["display"]["frame"], "challenge")
        self.assertEqual(adv["display"]["frame"], lord["display"]["frame"])

    def test_slowness_arrow_lasts_ten_seconds(self):
        source = (JAVA / "entity" / "AceSniperSkeleton.java").read_text(encoding="utf-8")
        self.assertIn("SLOWNESS_ARROW_DURATION = 200", source)
        self.assertIn("getArrow(ItemStack bow, float velocity)", source)
        self.assertIn("MobEffects.MOVEMENT_SLOWDOWN", source)

    def test_equipment_only_drops_when_killed_by_player(self):
        source = (JAVA / "entity" / "AceSniperSkeleton.java").read_text(encoding="utf-8")
        self.assertIn("dropCustomDeathLoot(DamageSource source, int lootingLevel, boolean recentlyHit)", source)
        self.assertIn("if (!recentlyHit)", source)
        self.assertIn("DroppedGear.spawnWorn(this, equipped.copy())", source)
        # 关掉原版自动掉落，否则装备不看击杀方式也会掉
        self.assertIn("setDropChance(slot, 0.0F)", source)

    def test_natural_spawn_rolls_extra_fifty_percent_and_vanilla_drops_remain(self):
        source = (JAVA / "entity" / "AceSniperSkeleton.java").read_text(encoding="utf-8")
        self.assertIn("NATURAL_SPAWN_CHANCE = 0.5F", source)
        self.assertIn("spawnType == MobSpawnType.NATURAL", source)
        init = (JAVA / "BetterZ1.java").read_text(encoding="utf-8")
        spawn_weights = re.findall(r"ModEntities\.(?:ZOMBIE_LORD|ACE_SNIPER),\s*(?:\n\s*[^,]+,){2}\s*(\d+)", init)
        self.assertEqual(spawn_weights, ["1", "1"])
        loot = json.loads((RESOURCES / "data/better-z1/loot_tables/entities/ace_sniper.json").read_text(encoding="utf-8"))
        drops = Counter(entry["name"] for pool in loot["pools"] for entry in pool["entries"])
        self.assertEqual(
            drops, Counter({"minecraft:arrow": 1, "minecraft:bone": 1, "better-z1:bone_needle": 1})
        )


if __name__ == "__main__":
    unittest.main()

