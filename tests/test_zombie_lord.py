import json
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
RESOURCES = ROOT / "src" / "main" / "resources"
JAVA = ROOT / "src" / "main" / "java" / "com" / "lanyue" / "tools"


class ZombieLordTests(unittest.TestCase):
    def test_boss_and_spawn_egg_are_registered_and_translated(self):
        entities = (JAVA / "ModEntities.java").read_text(encoding="utf-8")
        items = (JAVA / "ModItems.java").read_text(encoding="utf-8")
        zh = json.loads((RESOURCES / "assets/better-z1/lang/zh_cn.json").read_text(encoding="utf-8"))
        en = json.loads((RESOURCES / "assets/better-z1/lang/en_us.json").read_text(encoding="utf-8"))
        self.assertIn('BetterZ1.id("zombie_lord")', entities)
        self.assertIn('BetterZ1.id("zombie_lord_spawn_egg")', items)
        self.assertEqual(zh["entity.better-z1.zombie_lord"], "僵尸领主")
        self.assertEqual(zh["item.better-z1.zombie_lord_spawn_egg"], "僵尸领主刷怪蛋")
        self.assertEqual(en["item.better-z1.lord_blood"], "Zombie Lord's Blood")

    def test_lord_gear_and_health_match_the_requested_levels(self):
        source = (JAVA / "entity" / "ZombieLord.java").read_text(encoding="utf-8")
        for expected in (
            "MAX_HEALTH = 30.0D",
            "SWORD_ENCHANTMENT_LEVEL = 5",
            "ARMOR_PROTECTION_LEVEL = 3",
            "ARMOR_UNBREAKING_LEVEL = 3",
            "Items.GOLDEN_SWORD",
            "Items.GOLDEN_HELMET",
            "Items.GOLDEN_CHESTPLATE",
            "Items.GOLDEN_LEGGINGS",
            "Items.GOLDEN_BOOTS",
        ):
            self.assertIn(expected, source)

    def test_damage_summons_three_blood_zombies_every_seven_health_lost(self):
        source = (JAVA / "entity" / "ZombieLord.java").read_text(encoding="utf-8")
        self.assertIn("DAMAGE_PER_SUMMON = 7.0F", source)
        self.assertIn("MINIONS_PER_SUMMON = 3", source)
        self.assertIn("damageSinceLastSummon >= DAMAGE_PER_SUMMON", source)
        self.assertIn("ModEntities.BLOOD_ZOMBIE", source)

    def test_summon_is_capped_at_three_waves(self):
        source = (JAVA / "entity" / "ZombieLord.java").read_text(encoding="utf-8")
        self.assertIn("MAX_SUMMONS_PER_LIFE = 3", source)
        self.assertIn("summonCount < MAX_SUMMONS_PER_LIFE", source)
        self.assertIn("summonCount++;", source)
        self.assertIn("tag.putInt(SUMMON_COUNT_TAG, summonCount);", source)

    def test_lord_death_guarantees_worn_sword_two_books_and_lord_blood(self):
        source = (JAVA / "entity" / "ZombieLord.java").read_text(encoding="utf-8")
        self.assertIn("DroppedGear.spawnWorn(this, wornGoldenSword)", source)
        self.assertIn("GOLDEN_SWORD", source)
        self.assertIn("Enchantments.ALL_DAMAGE_PROTECTION, ARMOR_PROTECTION_LEVEL", source)
        self.assertIn("Enchantments.UNBREAKING, ARMOR_UNBREAKING_LEVEL", source)
        self.assertIn("spawnAtLocation(new ItemStack(ModItems.LORD_BLOOD))", source)

    def test_lord_blood_has_its_own_droplet_texture(self):
        model = json.loads((RESOURCES / "assets/better-z1/models/item/lord_blood.json").read_text(encoding="utf-8"))
        self.assertEqual(model["parent"], "minecraft:item/generated")
        self.assertEqual(model["textures"]["layer0"], "better-z1:item/lord_blood")
        texture = RESOURCES / "assets/better-z1/textures/item/lord_blood.png"
        self.assertTrue(texture.is_file())

    def test_lord_is_fire_immune_but_despawns_like_a_regular_mob(self):
        lord = (JAVA / "entity" / "ZombieLord.java").read_text(encoding="utf-8")
        entities = (JAVA / "ModEntities.java").read_text(encoding="utf-8")
        self.assertIn(".fireImmune()", entities)
        self.assertNotIn("setPersistenceRequired();", lord)

    def test_lord_only_spawns_naturally_in_the_dark_and_rarely(self):
        lord = (JAVA / "entity" / "ZombieLord.java").read_text(encoding="utf-8")
        mod = (JAVA / "BetterZ1.java").read_text(encoding="utf-8")
        self.assertIn("NATURAL_SPAWN_CHANCE = 0.5F", lord)
        self.assertIn("spawnType == MobSpawnType.NATURAL", lord)
        self.assertIn("ModEntities.ZOMBIE_LORD,\n\t\t\t\tSpawnPlacements.Type.ON_GROUND", mod)
        self.assertIn("ModEntities.ZOMBIE_LORD,\n\t\t\t\t1,", mod)

    def test_lord_advancement_follows_the_soldier_branch(self):
        adv = json.loads((RESOURCES / "data/better-z1/advancements/zombie_lord.json").read_text(encoding="utf-8"))
        self.assertEqual(adv["parent"], "better-z1:soldier_zombie")
        self.assertEqual(adv["display"]["frame"], "challenge")
        self.assertEqual(adv["display"]["icon"]["item"], "better-z1:lord_blood")
        self.assertEqual(
            adv["criteria"]["kill_zombie_lord"]["conditions"]["entity"]["type"],
            "better-z1:zombie_lord",
        )
        zh = json.loads((RESOURCES / "assets/better-z1/lang/zh_cn.json").read_text(encoding="utf-8"))
        self.assertEqual(zh["advancements.better-z1.zombie_lord.title"], "区区领主")

    def test_lethal_hit_does_not_summon_and_each_hit_caps_at_one_wave(self):
        lord = (JAVA / "entity" / "ZombieLord.java").read_text(encoding="utf-8")
        self.assertIn("isAlive()", lord)
        self.assertNotIn("while (damageSinceLastSummon >= DAMAGE_PER_SUMMON)", lord)
        self.assertIn("if (damageSinceLastSummon >= DAMAGE_PER_SUMMON) {", lord)

    def test_lord_uses_its_own_renderer_texture(self):
        renderer = (ROOT / "src/client/java/com/lanyue/tools/client/render/ZombieLordRenderer.java").read_text(encoding="utf-8")
        self.assertIn('BetterZ1.id("textures/entity/zombie_lord.png")', renderer)
        texture = RESOURCES / "assets/better-z1/textures/entity/zombie_lord.png"
        self.assertTrue(texture.is_file())

    def test_zombie_king_eye_recipe_uses_three_blocks_diamond_and_blood(self):
        recipe = json.loads((RESOURCES / "data/better-z1/recipes/zombie_king_eye.json").read_text(encoding="utf-8"))
        self.assertEqual(recipe["type"], "minecraft:crafting_shaped")
        self.assertEqual(recipe["pattern"], [" L ", "BDB", " B "])
        self.assertEqual(recipe["key"]["L"]["item"], "better-z1:lord_blood")
        self.assertEqual(recipe["key"]["D"]["item"], "minecraft:diamond")
        self.assertEqual(recipe["key"]["B"]["item"], "better-z1:bloody_iron_block")
        self.assertEqual(recipe["result"]["item"], "better-z1:zombie_king_eye")
        model = json.loads((RESOURCES / "assets/better-z1/models/item/zombie_king_eye.json").read_text(encoding="utf-8"))
        self.assertEqual(model["textures"]["layer0"], "better-z1:item/zombie_king_eye")
        self.assertTrue((RESOURCES / "assets/better-z1/textures/item/zombie_king_eye.png").is_file())


if __name__ == "__main__":
    unittest.main()
