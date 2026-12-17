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


class WitherTntTests(unittest.TestCase):
    def test_block_is_obsidian_hard_and_silk_only(self):
        blocks = (JAVA / "ModBlocks.java").read_text(encoding="utf-8")
        self.assertIn("new PoweredTntBlock(BlockBehaviour.Properties.copy(Blocks.OBSIDIAN), WitherPrimedTnt::create)", blocks)
        self.assertIn("new BlockItem(WITHER_TNT, new Item.Properties())", blocks)
        self.assertIn("entries.accept(WITHER_TNT_ITEM)", blocks)

        tool_tag = load(RES / "data" / "minecraft" / "tags" / "blocks" / "needs_diamond_tool.json")
        self.assertIn("better-z1:wither_tnt", tool_tag["values"])
        mineable = load(RES / "data" / "minecraft" / "tags" / "blocks" / "mineable" / "pickaxe.json")
        self.assertIn("better-z1:wither_tnt", mineable["values"])

        loot = load(DATA / "loot_tables" / "blocks" / "wither_tnt.json")
        conds = loot["pools"][0]["conditions"]
        self.assertTrue(any(c["condition"] == "minecraft:match_tool" for c in conds))
        tool = next(c for c in conds if c["condition"] == "minecraft:match_tool")
        self.assertEqual(tool["predicate"]["enchantments"][0]["enchantment"], "minecraft:silk_touch")
        self.assertEqual(tool["predicate"]["enchantments"][0]["levels"]["min"], 1)
        self.assertEqual(loot["pools"][0]["entries"][0]["name"], "better-z1:wither_tnt")

    def test_power_is_double_nuclear(self):
        entity = (JAVA / "entity" / "WitherPrimedTnt.java").read_text(encoding="utf-8")
        self.assertIn("extends NuclearPrimedTnt", entity)
        self.assertIn("NuclearPrimedTnt.EXPLOSION_POWER * 2.0F", entity)
        base = (JAVA / "entity" / "NuclearPrimedTnt.java").read_text(encoding="utf-8")
        self.assertIn("EXPLOSION_POWER = 5.0F", base)
        self.assertIn("protected float explosionPower()", base)

    def test_registration_and_renderer(self):
        entities = (JAVA / "ModEntities.java").read_text(encoding="utf-8")
        self.assertIn("EntityType<WitherPrimedTnt> WITHER_TNT", entities)
        client = (ROOT / "src" / "client" / "java" / "com" / "lanyue" / "tools" / "client" / "BetterZ1Client.java").read_text(encoding="utf-8")
        self.assertIn("ModEntities.WITHER_TNT, WitherTntRenderer::new", client)
        renderer = (ROOT / "src" / "client" / "java" / "com" / "lanyue" / "tools" / "client" / "render" / "NuclearTntRenderer.java").read_text(encoding="utf-8")
        self.assertIn("entity.getRenderBlock().defaultBlockState()", renderer)

    def test_recipe(self):
        recipe = load(DATA / "recipes" / "wither_tnt.json")
        self.assertEqual(recipe["type"], "minecraft:crafting_shaped")
        self.assertEqual(recipe["pattern"], ["NWN", "TDT", "TTT"])
        self.assertEqual(recipe["key"]["N"]["item"], "better-z1:nuclear_tnt")
        self.assertEqual(recipe["key"]["W"]["item"], "better-z1:wither_dust")
        self.assertEqual(recipe["key"]["D"]["item"], "minecraft:diamond")
        self.assertEqual(recipe["key"]["T"]["item"], "minecraft:tnt")
        self.assertEqual(recipe["result"]["item"], "better-z1:wither_tnt")

    def test_textures_look_purple_with_blue_text(self):
        side = Image.open(ASSETS / "textures" / "block" / "wither_tnt_side.png").convert("RGBA")
        self.assertEqual(side.size, (16, 16))
        for name in ("top", "bottom"):
            p = ASSETS / "textures" / "block" / f"wither_tnt_{name}.png"
            self.assertTrue(p.exists(), msg=name)
            self.assertEqual(Image.open(p).size, (16, 16))

        body = [side.getpixel((x, y)) for y in range(16) for x in range(16)
                if y < 5 or y > 10]
        avg = tuple(sum(c[i] for c in body) / len(body) for i in range(3))
        self.assertGreater(avg[2], avg[1], msg=f"本体不够紫: {avg}")
        self.assertLess(sum(avg) / 3, 100, msg=f"本体不够黑: {avg}")

        # 绑带里的字：蓝分量明显高、且整体偏亮（钻石蓝）
        band = [side.getpixel((x, y)) for y in range(6, 10) for x in range(16)]
        blue = [c for c in band if c[2] > 180 and c[1] > 150]
        self.assertGreater(len(blue), 20, msg="绑带上没有明显的蓝字")

    def test_lang(self):
        self.assertEqual(load(ASSETS / "lang" / "zh_cn.json")["block.better-z1.wither_tnt"], "凋零TNT")
        self.assertEqual(load(ASSETS / "lang" / "en_us.json")["block.better-z1.wither_tnt"], "Wither TNT")


if __name__ == "__main__":
    unittest.main()
