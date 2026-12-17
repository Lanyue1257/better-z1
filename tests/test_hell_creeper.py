import json
import unittest
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
RESOURCES = ROOT / "src" / "main" / "resources"
JAVA = ROOT / "src" / "main" / "java" / "com" / "lanyue" / "tools"
CLIENT = ROOT / "src" / "client" / "java" / "com" / "lanyue" / "tools" / "client"
ASSETS = RESOURCES / "assets" / "better-z1"
DATA = RESOURCES / "data" / "better-z1"


class HellCreeperTests(unittest.TestCase):
    def test_entity_extends_vanilla_creeper_and_is_fire_immune(self):
        source = (JAVA / "entity" / "HellCreeper.java").read_text(encoding="utf-8")
        self.assertIn("extends Creeper", source)
        entities = (JAVA / "ModEntities.java").read_text(encoding="utf-8")
        self.assertIn('BetterZ1.id("hell_creeper")', entities)
        self.assertIn("EntityType.Builder.of(HellCreeper::new, MobCategory.MONSTER)", entities)
        self.assertIn(".sized(0.6F, 1.7F)", entities)   # 和原版苦力怕同尺寸
        self.assertIn(".fireImmune()", entities)

    def test_attributes_reuse_creeper_defaults(self):
        init = (JAVA / "BetterZ1.java").read_text(encoding="utf-8")
        self.assertIn("ModEntities.HELL_CREEPER,\n\t\t\t\tCreeper.createAttributes()", init)

    def test_spawns_in_overworld_and_nether(self):
        init = (JAVA / "BetterZ1.java").read_text(encoding="utf-8")
        self.assertIn("BiomeSelectors.foundInTheNether()", init)
        overworld_block = init.split("// 地狱苦力怕：主世界权重")[1]
        self.assertIn("BiomeSelectors.foundInOverworld()", overworld_block)
        self.assertEqual(overworld_block.count("ModEntities.HELL_CREEPER"), 2)
        # 与血眼僵尸、骷髅死士同一档：主世界与下界都是 45
        self.assertEqual(overworld_block.count("ModEntities.HELL_CREEPER,\n\t\t\t\t45,"), 2)
        # 下界用"任意光照"判定，主世界仍要求黑暗
        self.assertIn("Level.NETHER", init)
        self.assertIn("Monster.checkAnyLightMonsterSpawnRules", init)
        self.assertIn("Monster.checkMonsterSpawnRules(type, level, spawnType, pos, random)", init)

    def test_explosion_leaves_fire_crater(self):
        source = (JAVA / "entity" / "HellCreeper.java").read_text(encoding="utf-8")
        self.assertIn("public void tick()", source)
        self.assertIn("getSwelling(1.0F) >= EXPLODED_SWELL", source)
        self.assertIn("Blocks.FIRE.defaultBlockState()", source)
        self.assertIn("Blocks.MAGMA_BLOCK.defaultBlockState()", source)
        self.assertIn("BaseFireBlock.canBePlacedAt", source)
        # 不能误判成被打死/摔死：必须有"tick 前活着"的前置条件
        self.assertIn("aliveBefore && !isAlive()", source)

    def test_texture_is_red_and_black_only(self):
        im = Image.open(ASSETS / "textures/entity/hell_creeper.png").convert("RGBA")
        self.assertEqual(im.size, (64, 32))
        colors = [(r, g, b) for r, g, b, a in im.getdata() if a > 0]
        self.assertTrue(colors)
        # 红色通道恒强于绿色，整张图不该再有绿色像素
        self.assertTrue(all(r >= g for r, g, b in colors))
        self.assertTrue(all(r >= b for r, g, b in colors))
        self.assertGreater(max(r for r, g, b in colors), 180)

    def test_renderer_uses_vanilla_creeper_renderer_with_custom_texture(self):
        renderer = (CLIENT / "render" / "HellCreeperRenderer.java").read_text(encoding="utf-8")
        self.assertIn("extends CreeperRenderer", renderer)
        self.assertIn('BetterZ1.id("textures/entity/hell_creeper.png")', renderer)
        client = (CLIENT / "BetterZ1Client.java").read_text(encoding="utf-8")
        self.assertIn("ModEntities.HELL_CREEPER, HellCreeperRenderer::new", client)

    def test_loot_matches_vanilla_creeper_gunpowder(self):
        loot = json.loads((DATA / "loot_tables/entities/hell_creeper.json").read_text(encoding="utf-8"))
        self.assertEqual(loot["type"], "minecraft:entity")
        pool = loot["pools"][0]
        self.assertEqual(pool["entries"][0]["name"], "minecraft:gunpowder")
        count = next(f for f in pool["entries"][0]["functions"]
                     if f["function"] == "minecraft:set_count")["count"]
        self.assertEqual((count["min"], count["max"]), (0.0, 2.0))

    def test_spawn_egg_and_names(self):
        items = (JAVA / "ModItems.java").read_text(encoding="utf-8")
        self.assertIn("HELL_CREEPER_SPAWN_EGG", items)
        self.assertIn('BetterZ1.id("hell_creeper_spawn_egg")', items)
        model = json.loads((ASSETS / "models/item/hell_creeper_spawn_egg.json").read_text(encoding="utf-8"))
        self.assertEqual(model["parent"], "minecraft:item/template_spawn_egg")
        zh = json.loads((ASSETS / "lang/zh_cn.json").read_text(encoding="utf-8"))
        en = json.loads((ASSETS / "lang/en_us.json").read_text(encoding="utf-8"))
        self.assertEqual(zh["entity.better-z1.hell_creeper"], "地狱苦力怕")
        self.assertEqual(en["entity.better-z1.hell_creeper"], "Hell Creeper")
        self.assertEqual(zh["item.better-z1.hell_creeper_spawn_egg"], "地狱苦力怕刷怪蛋")


if __name__ == "__main__":
    unittest.main()
