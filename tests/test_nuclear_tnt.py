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


class NuclearTntTests(unittest.TestCase):
    def test_block_uses_custom_tnt_block(self):
        blocks = (JAVA / "ModBlocks.java").read_text(encoding="utf-8")
        self.assertIn("new PoweredTntBlock(BlockBehaviour.Properties.copy(Blocks.TNT), NuclearPrimedTnt::create)", blocks)
        self.assertIn('BetterZ1.id("nuclear_tnt")', blocks)
        self.assertIn("new BlockItem(NUCLEAR_TNT, new Item.Properties())", blocks)
        self.assertIn("entries.accept(NUCLEAR_TNT_ITEM)", blocks)

    def test_custom_block_overrides_every_ignition_path(self):
        src = (ROOT / "src" / "main" / "java" / "com" / "lanyue" / "tools" / "block" / "PoweredTntBlock.java").read_text(encoding="utf-8")
        self.assertIn("extends TntBlock", src)
        for method in ("onPlace", "neighborChanged", "wasExploded", "use(", "onProjectileHit", "dropFromExplosion"):
            self.assertIn(method, src, msg=method)
        self.assertIn("spawner.create(", src)

    def test_primed_tnt_entity_power_and_registration(self):
        entity = (JAVA / "entity" / "NuclearPrimedTnt.java").read_text(encoding="utf-8")
        self.assertIn("extends PrimedTnt", entity)
        self.assertIn("EXPLOSION_POWER = 5.0F", entity)
        self.assertIn("ExplosionInteraction.TNT", entity)
        entities = (JAVA / "ModEntities.java").read_text(encoding="utf-8")
        self.assertIn("EntityType<NuclearPrimedTnt> NUCLEAR_TNT", entities)
        self.assertIn("MobCategory.MISC", entities)
        client = (ROOT / "src" / "client" / "java" / "com" / "lanyue" / "tools" / "client" / "BetterZ1Client.java").read_text(encoding="utf-8")
        self.assertIn("ModEntities.NUCLEAR_TNT, NuclearTntRenderer::new", client)
        renderer = (ROOT / "src" / "client" / "java" / "com" / "lanyue" / "tools" / "client" / "render" / "NuclearTntRenderer.java").read_text(encoding="utf-8")
        self.assertIn("entity.getRenderBlock().defaultBlockState()", renderer)

    def test_blockstate_and_models(self):
        state = load(ASSETS / "blockstates" / "nuclear_tnt.json")
        self.assertEqual(state["variants"][""]["model"], "better-z1:block/nuclear_tnt")
        model = load(ASSETS / "models" / "block" / "nuclear_tnt.json")
        self.assertEqual(model["parent"], "minecraft:block/cube_bottom_top")
        self.assertEqual(model["textures"]["side"], "better-z1:block/nuclear_tnt_side")
        self.assertEqual(load(ASSETS / "models" / "item" / "nuclear_tnt.json")["parent"], "better-z1:block/nuclear_tnt")

    def test_textures_exist_and_are_colored(self):
        for name in ("side", "top", "bottom"):
            p = ASSETS / "textures" / "block" / f"nuclear_tnt_{name}.png"
            self.assertTrue(p.exists(), msg=name)
            self.assertEqual(Image.open(p).size, (16, 16))

        side = Image.open(ASSETS / "textures" / "block" / "nuclear_tnt_side.png").convert("RGBA")

        def avg(rows):
            px = [side.getpixel((x, y))[:3] for y in rows for x in range(16)]
            n = len(px)
            return tuple(sum(c[i] for c in px) / n for i in range(3))

        top_band, mid_band, bottom_band = avg(range(0, 5)), avg(range(5, 11)), avg(range(11, 16))
        # 上下两带偏黄绿（绿分量最大），中间那一带偏红（红分量最大）
        for band in (top_band, bottom_band):
            self.assertGreater(band[1], band[0], msg=f"上/下带不够黄绿: {band}")
            self.assertGreater(band[1], band[2], msg=f"上/下带不够黄绿: {band}")
        self.assertGreater(mid_band[0], mid_band[1] + 40, msg=f"中间带不够红: {mid_band}")

    def test_nine_advanced_gunpowder_makes_tnt(self):
        recipe = load(DATA / "recipes" / "tnt_from_advanced_gunpowder.json")
        self.assertEqual(recipe["type"], "minecraft:crafting_shaped")
        self.assertEqual(recipe["pattern"], ["GGG", "GGG", "GGG"])
        self.assertEqual(recipe["key"]["G"]["item"], "better-z1:advanced_gunpowder")
        self.assertEqual(recipe["result"]["item"], "minecraft:tnt")
        self.assertEqual(recipe["result"]["count"], 1)

    def test_nuclear_tnt_recipe(self):
        recipe = load(DATA / "recipes" / "nuclear_tnt.json")
        self.assertEqual(recipe["type"], "minecraft:crafting_shaped")
        self.assertEqual(recipe["pattern"], ["NNN", "GGG", "NNN"])
        self.assertEqual(recipe["key"]["N"]["item"], "better-z1:nuclear_dust")
        self.assertEqual(recipe["key"]["G"]["item"], "better-z1:advanced_gunpowder")
        self.assertEqual(recipe["result"]["item"], "better-z1:nuclear_tnt")

    def test_loot_table_drops_itself(self):
        loot = load(DATA / "loot_tables" / "blocks" / "nuclear_tnt.json")
        self.assertEqual(loot["type"], "minecraft:block")
        pool = loot["pools"][0]
        self.assertEqual(pool["entries"][0]["name"], "better-z1:nuclear_tnt")
        self.assertEqual(pool["rolls"], 1.0)
        self.assertEqual(loot["random_sequence"], "better-z1:blocks/nuclear_tnt")

    def test_lang_key(self):
        self.assertEqual(load(ASSETS / "lang" / "zh_cn.json")["block.better-z1.nuclear_tnt"], "核能TNT")
        self.assertEqual(load(ASSETS / "lang" / "en_us.json")["block.better-z1.nuclear_tnt"], "Nuclear TNT")


if __name__ == "__main__":
    unittest.main()
