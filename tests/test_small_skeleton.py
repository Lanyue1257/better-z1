import json
import unittest
from collections import Counter
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
RESOURCES = ROOT / "src" / "main" / "resources"
JAVA = ROOT / "src" / "main" / "java" / "com" / "lanyue" / "tools"


class SmallSkeletonTests(unittest.TestCase):
    def test_entity_spawn_egg_and_small_renderer_are_wired(self):
        entities = (JAVA / "ModEntities.java").read_text(encoding="utf-8")
        items = (JAVA / "ModItems.java").read_text(encoding="utf-8")
        client = (ROOT / "src/client/java/com/lanyue/tools/client/BetterZ1Client.java").read_text(encoding="utf-8")
        zh = json.loads((RESOURCES / "assets/better-z1/lang/zh_cn.json").read_text(encoding="utf-8"))
        self.assertIn('BetterZ1.id("small_skeleton")', entities)
        self.assertIn('BetterZ1.id("small_skeleton_spawn_egg")', items)
        self.assertIn("SmallSkeletonRenderer::new", client)
        self.assertEqual(zh["entity.better-z1.small_skeleton"], "小骷髅")
        self.assertEqual(zh["item.better-z1.small_skeleton_spawn_egg"], "小骷髅刷怪蛋")

    def test_half_size_and_baby_zombie_speed_and_health(self):
        entity = (JAVA / "entity" / "SmallSkeleton.java").read_text(encoding="utf-8")
        renderer = (ROOT / "src/client/java/com/lanyue/tools/client/render/SmallSkeletonRenderer.java").read_text(encoding="utf-8")
        entities = (JAVA / "ModEntities.java").read_text(encoding="utf-8")
        self.assertIn("extends Skeleton", entity)
        self.assertIn("MAX_HEALTH = 15.0D", entity)
        self.assertIn("BABY_ZOMBIE_MOVEMENT_SPEED = 0.345D", entity)
        self.assertIn(".sized(0.3F, 1.15F)", entities)
        self.assertIn("BODY_SCALE = 0.5F", renderer)
        self.assertIn("HEAD_SCALE = 1.7F", renderer)
        self.assertIn("model.head.visible = false", renderer)
        self.assertIn("model.renderToBuffer(poseStack, vertexConsumer", renderer)
        self.assertIn("ModelLayers.SKELETON_OUTER_ARMOR", renderer)
        self.assertIn("this.setupRotations(entity, poseStack, bob, bodyRot, partialTick);", renderer)
        self.assertIn("armorCutoutNoCull", renderer)
        self.assertIn("_layer_1.png", renderer)

    def test_guaranteed_enchanted_equipment_and_low_chance_drops(self):
        entity = (JAVA / "entity" / "SmallSkeleton.java").read_text(encoding="utf-8")
        for expected in (
            "PROJECTILE_PROTECTION, 4",
            "PROTECTION, 2",
            "POWER_ARROWS, 2",
            "PUNCH_ARROWS, 1",
            "FLAMING_ARROWS, 1",
            "CHESTPLATE_EQUIP_CHANCE = 1.0F / 3.0F",
            "CHESTPLATE_DROP_CHANCE = 0.1F",
            "BOW_DROP_CHANCE = 0.1F",
        ):
            self.assertIn(expected, entity)
        self.assertIn("HELMET_DROP_CHANCE = 0.085F", entity)
        self.assertIn("if (!recentlyHit)", entity)

    def test_natural_spawn_weight_matches_soldier_tier(self):
        initializer = (JAVA / "BetterZ1.java").read_text(encoding="utf-8")
        self.assertIn("ModEntities.SMALL_SKELETON", initializer)
        # 小骷髅与士兵僵尸、核能苦力怕同属第二档，权重都是 15
        self.assertIn("MobCategory.MONSTER,\n\t\t\t\tModEntities.SMALL_SKELETON,\n\t\t\t\t15,", initializer)
        self.assertIn("ModEntities.SOLDIER_ZOMBIE,\n\t\t\t\t15,", initializer)
        loot = json.loads((RESOURCES / "data/better-z1/loot_tables/entities/small_skeleton.json").read_text(encoding="utf-8"))
        drops = Counter(entry["name"] for pool in loot["pools"] for entry in pool["entries"])
        self.assertEqual(drops, Counter({"minecraft:arrow": 1, "minecraft:bone": 1, "better-z1:frost_bone": 1}))


if __name__ == "__main__":
    unittest.main()





