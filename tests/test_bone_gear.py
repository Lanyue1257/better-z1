import json
import unittest
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
RESOURCES = ROOT / "src" / "main" / "resources"
JAVA = ROOT / "src" / "main" / "java" / "com" / "lanyue" / "tools"
ASSETS = RESOURCES / "assets" / "better-z1"
DATA = RESOURCES / "data" / "better-z1"
DATA_MC = RESOURCES / "data" / "minecraft"

NEW_ITEMS = ("bone_needle", "frost_giant_bone", "far_bone")


class BoneGearTests(unittest.TestCase):
    def test_new_items_are_registered_with_models_textures_and_names(self):
        items = (JAVA / "ModItems.java").read_text(encoding="utf-8")
        zh = json.loads((ASSETS / "lang/zh_cn.json").read_text(encoding="utf-8"))
        en = json.loads((ASSETS / "lang/en_us.json").read_text(encoding="utf-8"))
        blocks = (JAVA / "ModBlocks.java").read_text(encoding="utf-8")
        for key in NEW_ITEMS:
            if key == "frost_giant_bone":
                self.assertIn(f'BetterZ1.id("{key}")', blocks)
            else:
                self.assertIn(f'BetterZ1.id("{key}")', items)
            model = json.loads((ASSETS / f"models/item/{key}.json").read_text(encoding="utf-8"))
            if key == "frost_giant_bone":
                # 寒冰巨骨是方块，物品模型直接继承方块模型
                self.assertEqual(model, {"parent": "better-z1:block/frost_giant_bone"})
            else:
                self.assertEqual(model["textures"]["layer0"], f"better-z1:item/{key}")
                self.assertTrue((ASSETS / f"textures/item/{key}.png").exists(), key)
            self.assertIn(f"item.better-z1.{key}", zh)
            self.assertIn(f"item.better-z1.{key}", en)
            if key == "frost_giant_bone":        # BlockItem 显示名走 block.* 键
                self.assertEqual(zh[f"block.better-z1.{key}"], "寒冰巨骨")
                self.assertEqual(en[f"block.better-z1.{key}"], "Frost Giant Bone")
        self.assertEqual(zh["item.better-z1.bone_needle"], "骨针")
        self.assertEqual(zh["item.better-z1.frost_giant_bone"], "寒冰巨骨")
        self.assertEqual(zh["item.better-z1.far_bone"], "远骨")
        self.assertEqual(en["item.better-z1.bone_needle"], "Bone Needle")
        self.assertEqual(en["item.better-z1.frost_giant_bone"], "Frost Giant Bone")
        self.assertEqual(en["item.better-z1.far_bone"], "Far Bone")

    def test_bone_needle_follows_ace_sniper_palette(self):
        ace = Image.open(ASSETS / "textures/entity/ace_sniper.png").convert("RGBA")
        needle = Image.open(ASSETS / "textures/item/bone_needle.png").convert("RGBA")
        self.assertEqual(needle.size, (16, 16))
        ace_px = [(r, g, b) for r, g, b, a in ace.getdata() if a > 0]
        needle_px = [(r, g, b) for r, g, b, a in needle.getdata() if a > 0]
        self.assertTrue(needle_px)
        ace_r = sum(p[0] for p in ace_px) / len(ace_px)
        ace_b = sum(p[2] for p in ace_px) / len(ace_px)
        needle_r = sum(p[0] for p in needle_px) / len(needle_px)
        needle_b = sum(p[2] for p in needle_px) / len(needle_px)
        # 色偏方向与王牌狙击手一致（偏蓝），且亮度层级接近
        self.assertGreater(needle_b, needle_r)
        self.assertLess(abs((ace_b - ace_r) - (needle_b - needle_r)), 60)

    def test_far_bone_is_a_bigger_and_deeper_bone(self):
        frost = Image.open(ASSETS / "textures/item/frost_bone.png").convert("RGBA")
        far_sheet = Image.open(ASSETS / "textures/item/far_bone.png").convert("RGBA")
        # 远骨是动画贴图：宽 16，高为 16 的整数倍，且必须有 mcmeta
        self.assertEqual(far_sheet.size[0], 16)
        self.assertEqual(far_sheet.size[1] % 16, 0)
        if far_sheet.size[1] > 16:
            meta = ASSETS / "textures/item/far_bone.png.mcmeta"
            self.assertTrue(meta.exists())
            anim = json.loads(meta.read_text(encoding="utf-8"))["animation"]
            self.assertGreaterEqual(anim["frametime"], 1)
        far = far_sheet.crop((0, 0, 16, 16))

        def opaque(im):
            return sum(1 for r, g, b, a in im.getdata() if a > 0)

        # 远骨仍是比寒冰骨更粗更长的一根（按实际着墨像素算，动画贴图只看首帧）
        self.assertGreater(opaque(far), opaque(frost) * 1.2)
        far_px = [(r, g, b) for r, g, b, a in far.getdata() if a > 0]
        frost_px = [(r, g, b) for r, g, b, a in frost.getdata() if a > 0]

        def blueness(px):
            return sum(p[2] - p[0] for p in px) / len(px)

        def luma(px):
            return sum(p[0] * 0.299 + p[1] * 0.587 + p[2] * 0.114 for p in px) / len(px)

        # 更深的蓝：蓝比更足（色偏更蓝），整体更暗
        self.assertGreater(blueness(far_px), blueness(frost_px))
        self.assertLess(luma(far_px), luma(frost_px))

    def test_giant_bone_crafts_from_and_back_to_nine_bones(self):
        forward = json.loads((DATA / "recipes/frost_giant_bone.json").read_text(encoding="utf-8"))
        self.assertEqual(forward["type"], "minecraft:crafting_shaped")
        self.assertEqual(forward["pattern"], ["BBB", "BBB", "BBB"])
        self.assertEqual(forward["key"]["B"]["item"], "better-z1:frost_bone")
        self.assertEqual(forward["result"], {"item": "better-z1:frost_giant_bone", "count": 1})

        backward = json.loads((DATA / "recipes/frost_bone_from_giant_bone.json").read_text(encoding="utf-8"))
        self.assertEqual(backward["type"], "minecraft:crafting_shapeless")
        self.assertEqual(backward["ingredients"], [{"item": "better-z1:frost_giant_bone"}])
        self.assertEqual(backward["result"], {"item": "better-z1:frost_bone", "count": 9})

    def test_far_bone_recipe_matches_zombie_king_eye_shape(self):
        eye = json.loads((DATA / "recipes/zombie_king_eye.json").read_text(encoding="utf-8"))
        far = json.loads((DATA / "recipes/far_bone.json").read_text(encoding="utf-8"))
        self.assertEqual(far["type"], "minecraft:crafting_shaped")
        self.assertEqual(far["pattern"], [" N ", "GDG", " G "])
        self.assertEqual(far["key"]["N"]["item"], "better-z1:bone_needle")
        self.assertEqual(far["key"]["G"]["item"], "better-z1:frost_giant_bone")
        self.assertEqual(far["key"]["D"]["item"], "minecraft:diamond")
        self.assertEqual(far["result"], {"item": "better-z1:far_bone", "count": 1})
        # 骨架和僵王之眼同款：上中一个特殊料，中排"料-钻石-料"，下中一个料
        self.assertEqual(eye["pattern"][1][1], far["pattern"][1][1])
        self.assertEqual(far["pattern"][1][0], far["pattern"][1][2])
        self.assertEqual(far["pattern"][2][1], far["pattern"][1][0])

    def test_ace_sniper_drops_bone_needle(self):
        loot = json.loads((DATA / "loot_tables/entities/ace_sniper.json").read_text(encoding="utf-8"))
        pool = next(p for p in loot["pools"]
                    if any(e["name"] == "better-z1:bone_needle" for e in p["entries"]))
        entry = pool["entries"][0]
        count = next(f for f in entry["functions"] if f["function"] == "minecraft:set_count")["count"]
        self.assertEqual((count["min"], count["max"]), (1.0, 2.0))

    def test_ace_advancement_chains_after_small_skeleton_one(self):
        zh = json.loads((ASSETS / "lang/zh_cn.json").read_text(encoding="utf-8"))
        ace = json.loads((DATA / "advancements/i_am_the_ace.json").read_text(encoding="utf-8"))
        self.assertEqual(ace["parent"], "better-z1:swift_accurate_ruthless")
        self.assertEqual(ace["display"]["icon"]["item"], "better-z1:bone_needle")
        self.assertEqual(ace["criteria"]["kill_ace_sniper"]["conditions"]["entity"]["type"],
                         "better-z1:ace_sniper")
        self.assertEqual(zh["advancements.better-z1.i_am_the_ace.title"], "我才是王牌")
        self.assertEqual(zh["advancements.better-z1.i_am_the_ace.description"], "击杀一只王牌狙击手")


class DroppedGearTests(unittest.TestCase):
    def test_shared_wear_window(self):
        source = (JAVA / "DroppedGear.java").read_text(encoding="utf-8")
        self.assertIn("MIN_REMAINING = 15", source)
        self.assertIn("MAX_REMAINING = 40", source)
        self.assertIn("isDamageableItem()", source)
        self.assertIn("setDamageValue", source)

    def test_every_dropping_mob_uses_worn_drops(self):
        expected = {
            "AceSniperSkeleton.java": 1,
            "SmallSkeleton.java": 3,
            "SkeletonDeadly.java": 1,
            "SoldierZombie.java": 2,   # 剑掉落 + 穿上时就磨损
            "ZombieLord.java": 1,
            "BloodZombie.java": 1,     # 穿上时就磨损
        }
        for name, count in expected.items():
            source = (JAVA / "entity" / name).read_text(encoding="utf-8")
            self.assertEqual(source.count("DroppedGear."), count, name)


class FrostGiantBoneBlockTests(unittest.TestCase):
    """寒冰巨骨是正经方块：可放置、可挖、属性和原版骨块一模一样，只换颜色。"""

    def test_block_copies_vanilla_bone_block_properties(self):
        blocks = (JAVA / "ModBlocks.java").read_text(encoding="utf-8")
        self.assertIn("RotatedPillarBlock(BlockBehaviour.Properties.copy(Blocks.BONE_BLOCK))", blocks)
        self.assertIn('BetterZ1.id("frost_giant_bone")', blocks)
        self.assertIn("new BlockItem(FROST_GIANT_BONE, new Item.Properties())", blocks)
        # 物品形态就是方块的 BlockItem
        items = (JAVA / "ModItems.java").read_text(encoding="utf-8")
        self.assertIn("FROST_GIANT_BONE = ModBlocks.FROST_GIANT_BONE_ITEM", items)

    def test_blockstate_rotates_like_vanilla(self):
        state = json.loads((ASSETS / "blockstates/frost_giant_bone.json").read_text(encoding="utf-8"))
        self.assertEqual(set(state["variants"]), {"axis=x", "axis=y", "axis=z"})
        self.assertEqual(state["variants"]["axis=y"]["model"], "better-z1:block/frost_giant_bone")
        self.assertEqual(state["variants"]["axis=x"]["x"], 90)
        self.assertEqual(state["variants"]["axis=x"]["y"], 90)
        self.assertEqual(state["variants"]["axis=z"]["x"], 90)

    def test_block_model_uses_side_and_end_textures(self):
        model = json.loads((ASSETS / "models/block/frost_giant_bone.json").read_text(encoding="utf-8"))
        self.assertEqual(model["parent"], "minecraft:block/cube_column")
        self.assertEqual(model["textures"]["side"], "better-z1:block/frost_giant_bone_side")
        self.assertEqual(model["textures"]["end"], "better-z1:block/frost_giant_bone_top")
        for name, expect_colors in (("side", 4), ("top", 5)):
            tex = ASSETS / f"textures/block/frost_giant_bone_{name}.png"
            im = Image.open(tex).convert("RGBA")
            self.assertEqual(im.size, (16, 16))
            colors = [c for c in im.getcolors(999) if c[1][3] > 0]
            self.assertTrue(colors, name)
            # 结构像素数不变，只是换成蓝色系
            self.assertGreaterEqual(len(colors), expect_colors - 1)
            for _, (r, g, b, a) in colors:
                self.assertGreater(b, r, (name, r, g, b))

    def test_loot_table_drops_itself_and_survives_explosion(self):
        loot = json.loads((DATA / "loot_tables/blocks/frost_giant_bone.json").read_text(encoding="utf-8"))
        self.assertEqual(loot["type"], "minecraft:block")
        pool = loot["pools"][0]
        self.assertEqual(pool["conditions"], [{"condition": "minecraft:survives_explosion"}])
        self.assertEqual(pool["entries"], [{"type": "minecraft:item", "name": "better-z1:frost_giant_bone"}])

    def test_harvest_level_matches_vanilla_bone_block(self):
        pickaxe = json.loads((DATA_MC / "tags/blocks/mineable/pickaxe.json").read_text(encoding="utf-8"))
        self.assertIn("better-z1:frost_giant_bone", pickaxe["values"])
        # 原版骨块只在 mineable/pickaxe，不要求石镐以上
        for tag in ("needs_stone_tool", "needs_iron_tool", "needs_diamond_tool"):
            path = DATA_MC / f"tags/blocks/{tag}.json"
            values = json.loads(path.read_text(encoding="utf-8"))["values"] if path.exists() else []
            self.assertNotIn("better-z1:frost_giant_bone", values, tag)


if __name__ == "__main__":
    unittest.main()
