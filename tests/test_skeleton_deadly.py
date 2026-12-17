import json
import unittest
from collections import Counter
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
RESOURCES = ROOT / "src" / "main" / "resources"
JAVA = ROOT / "src" / "main" / "java" / "com" / "lanyue" / "tools"


class SkeletonDeadlyTests(unittest.TestCase):
    def test_entity_spawn_egg_and_renderer_are_registered(self):
        entities = (JAVA / "ModEntities.java").read_text(encoding="utf-8")
        items = (JAVA / "ModItems.java").read_text(encoding="utf-8")
        client = (ROOT / "src/client/java/com/lanyue/tools/client/BetterZ1Client.java").read_text(encoding="utf-8")
        zh = json.loads((RESOURCES / "assets/better-z1/lang/zh_cn.json").read_text(encoding="utf-8"))
        en = json.loads((RESOURCES / "assets/better-z1/lang/en_us.json").read_text(encoding="utf-8"))
        self.assertIn('BetterZ1.id("skeleton_deadly")', entities)
        self.assertIn('BetterZ1.id("skeleton_deadly_spawn_egg")', items)
        self.assertIn("SkeletonDeadlyRenderer::new", client)
        self.assertEqual(zh["entity.better-z1.skeleton_deadly"], "骷髅死士")
        self.assertEqual(zh["item.better-z1.skeleton_deadly_spawn_egg"], "骷髅死士刷怪蛋")
        self.assertEqual(en["item.better-z1.skeleton_deadly_spawn_egg"], "Elite Skeleton Spawn Egg")

    def test_skeleton_variant_has_modest_stats_and_power_one_bow(self):
        source = (JAVA / "entity" / "SkeletonDeadly.java").read_text(encoding="utf-8")
        self.assertIn("extends Skeleton", source)
        self.assertIn("MAX_HEALTH = 22.0D", source)
        self.assertIn("MOVEMENT_SPEED = 0.26D", source)
        self.assertIn("Enchantments.POWER_ARROWS, 1", source)

    def test_bow_drop_chance_is_one_third_and_low_durability(self):
        source = (JAVA / "entity" / "SkeletonDeadly.java").read_text(encoding="utf-8")
        self.assertIn("BOW_DROP_CHANCE = 1.0F / 3.0F", source)
        self.assertIn("DroppedGear.spawnWorn(this, wornBow)", source)
        self.assertIn("getRandom().nextFloat() < BOW_DROP_CHANCE", source)
        self.assertIn("Items.BOW", source)

    def test_original_skeleton_drops_remain_bones_and_arrows(self):
        loot = json.loads((RESOURCES / "data/better-z1/loot_tables/entities/skeleton_deadly.json").read_text(encoding="utf-8"))
        items = Counter(entry["name"] for pool in loot["pools"] for entry in pool["entries"])
        self.assertEqual(items, Counter({"minecraft:arrow": 1, "minecraft:bone": 1, "better-z1:frost_marrow": 1}))

    def test_bow_only_drops_when_killed_by_player(self):
        source = (JAVA / "entity" / "SkeletonDeadly.java").read_text(encoding="utf-8")
        self.assertIn("recentlyHit && getRandom().nextFloat() < BOW_DROP_CHANCE", source)

    def test_helmet_is_always_worn_and_never_dropped(self):
        source = (JAVA / "entity" / "SkeletonDeadly.java").read_text(encoding="utf-8")
        self.assertIn("equipRandomHelmet();", source)
        self.assertIn("Items.LEATHER_HELMET", source)
        self.assertIn("Items.GOLDEN_HELMET", source)
        self.assertIn("Items.IRON_HELMET", source)
        self.assertIn("setDropChance(EquipmentSlot.HEAD, 0.0F)", source)

    def test_spawns_naturally_alongside_blood_zombies(self):
        mod = (JAVA / "BetterZ1.java").read_text(encoding="utf-8")
        self.assertIn("ModEntities.SKELETON_DEADLY,\n\t\t\t\tSpawnPlacements.Type.ON_GROUND", mod)
        self.assertIn("ModEntities.SKELETON_DEADLY,\n\t\t\t\t45,", mod)

    def test_has_own_tinted_cracked_texture_with_vanilla_layout(self):
        from PIL import Image
        renderer = (ROOT / "src/client/java/com/lanyue/tools/client/render/SkeletonDeadlyRenderer.java").read_text(encoding="utf-8")
        self.assertIn("SkeletonRenderer", renderer)
        self.assertIn('BetterZ1.id("textures/entity/skeleton_deadly.png")', renderer)
        tex = Image.open(RESOURCES / "assets/better-z1/textures/entity/skeleton_deadly.png").convert("RGBA")
        self.assertEqual(tex.size, (64, 32))
        pixels = list(tex.get_flattened_data())
        opaque = [p for p in pixels if p[3] > 0]
        bluish = [p for p in opaque if p[2] > p[0] + 20]
        self.assertGreater(len(bluish) / len(opaque), 0.8)
        dark = [p for p in opaque if p[0] < 120 and p[2] < 130]
        self.assertGreater(len(dark), 20)


if __name__ == "__main__":    unittest.main()



