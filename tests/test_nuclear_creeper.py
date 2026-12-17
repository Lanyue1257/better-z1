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


def load(path):
    return json.loads(path.read_text(encoding="utf-8"))


class NuclearCreeperTests(unittest.TestCase):
    def test_entity_extends_creeper(self):
        source = (JAVA / "entity" / "NuclearCreeper.java").read_text(encoding="utf-8")
        self.assertIn("extends Creeper", source)
        self.assertIn("public void tick()", source)

    def test_registered_with_vanilla_size(self):
        entities = (JAVA / "ModEntities.java").read_text(encoding="utf-8")
        self.assertIn('BetterZ1.id("nuclear_creeper")', entities)
        self.assertIn("EntityType.Builder.of(NuclearCreeper::new, MobCategory.MONSTER)", entities)
        self.assertIn(".sized(0.6F, 1.7F)", entities)   # 和原版苦力怕同尺寸

    def test_health_is_25(self):
        init = (JAVA / "BetterZ1.java").read_text(encoding="utf-8")
        self.assertIn("ModEntities.NUCLEAR_CREEPER,\n\t\t\t\tCreeper.createAttributes().add(Attributes.MAX_HEALTH, 25.0D)", init)

    def test_explosion_is_bigger_and_preempts_vanilla(self):
        source = (JAVA / "entity" / "NuclearCreeper.java").read_text(encoding="utf-8")
        self.assertIn("EXPLOSION_RADIUS = 4.5F", source)
        self.assertIn("getSwelling(1.0F) >= PRE_EXPLODE_SWELL", source)
        self.assertIn("level.explode(this, x, y, z, power, Level.ExplosionInteraction.MOB)", source)
        self.assertIn("isPowered() ? EXPLOSION_RADIUS * 2.0F", source)
        # 坑要比地狱苦力怕大：火 4 > 3，岩浆 2.0 > 1.5
        self.assertIn("FIRE_RADIUS = 4", source)
        self.assertIn("MAGMA_RADIUS = 2.0D", source)
        hell = (JAVA / "entity" / "HellCreeper.java").read_text(encoding="utf-8")
        self.assertIn("FIRE_RADIUS = 3", hell)
        self.assertIn("MAGMA_RADIUS = 1.5D", hell)

    def test_leaves_poison_cloud(self):
        source = (JAVA / "entity" / "NuclearCreeper.java").read_text(encoding="utf-8")
        self.assertIn("POISON_RADIUS = 5.0D", source)
        self.assertIn("new AreaEffectCloud(level, centerX, centerY, centerZ)", source)
        self.assertIn("cloud.setRadius((float) POISON_RADIUS)", source)
        self.assertIn("cloud.addEffect(new MobEffectInstance(MobEffects.POISON, POISON_DURATION, 0))", source)
        self.assertIn("level.addFreshEntity(cloud)", source)

    def test_spawns_in_overworld(self):
        init = (JAVA / "BetterZ1.java").read_text(encoding="utf-8")
        block = init.split("// 核能苦力怕：只在主世界")[1]
        self.assertIn("BiomeSelectors.foundInOverworld()", block)
        self.assertIn("ModEntities.NUCLEAR_CREEPER,\n\t\t\t\t15,", block)
        self.assertNotIn("foundInTheNether()", block.split("ModItems.register()")[0])

    def test_textures(self):
        body = Image.open(ASSETS / "textures" / "entity" / "nuclear_creeper.png").convert("RGBA")
        self.assertEqual(body.size, (64, 32))
        pixels = [(r, g, b) for r, g, b, a in body.getdata() if a > 0]
        for r, g, b in pixels:
            self.assertGreaterEqual(g, r, msg=f"像素 {r},{g},{b} 不够偏黄绿")
            self.assertGreaterEqual(g, b)
        eyes = Image.open(ASSETS / "textures" / "entity" / "nuclear_creeper_eyes.png").convert("RGBA")
        self.assertEqual(eyes.size, (64, 32))
        lit = [(r, g, b, a) for r, g, b, a in eyes.getdata() if a > 0]
        self.assertEqual(len(lit), 8)          # 两只眼各 2x2
        for r, g, b, a in lit:
            self.assertEqual(a, 255)
            self.assertGreater(g, 200)          # 荧光绿

    def test_renderer_has_glowing_eyes_layer(self):
        renderer = (CLIENT / "render" / "NuclearCreeperRenderer.java").read_text(encoding="utf-8")
        self.assertIn("addLayer(new EyesLayer<>(this)", renderer)
        self.assertIn("RenderType.eyes(EYES)", renderer)
        client = (CLIENT / "BetterZ1Client.java").read_text(encoding="utf-8")
        self.assertIn("EntityRendererRegistry.register(ModEntities.NUCLEAR_CREEPER, NuclearCreeperRenderer::new)", client)

    def test_drops_nuclear_dust(self):
        loot = load(DATA / "loot_tables" / "entities" / "nuclear_creeper.json")
        names = [p["entries"][0]["name"] for p in loot["pools"]]
        self.assertIn("better-z1:nuclear_dust", names)
        pool = next(p for p in loot["pools"] if p["entries"][0]["name"] == "better-z1:nuclear_dust")
        functions = {f["function"]: f for f in pool["entries"][0]["functions"]}
        count = functions["minecraft:set_count"]["count"]
        self.assertEqual((count["min"], count["max"]), (1.0, 3.0))
        self.assertEqual(functions["minecraft:looting_enchant"]["count"]["max"], 5.0)

    def test_dust_item_and_texture(self):
        items = (JAVA / "ModItems.java").read_text(encoding="utf-8")
        self.assertIn('BetterZ1.id("nuclear_dust"), NUCLEAR_DUST', items)
        self.assertIn('BetterZ1.id("nuclear_creeper_spawn_egg"), NUCLEAR_CREEPER_SPAWN_EGG', items)
        self.assertIn("entries.accept(NUCLEAR_DUST)", items)
        self.assertIn("entries.accept(NUCLEAR_CREEPER_SPAWN_EGG)", items)
        tex = Image.open(ASSETS / "textures" / "item" / "nuclear_dust.png").convert("RGBA")
        self.assertEqual(tex.size, (16, 16))
        model = load(ASSETS / "models" / "item" / "nuclear_dust.json")
        self.assertEqual(model["textures"]["layer0"], "better-z1:item/nuclear_dust")
        self.assertTrue((ASSETS / "models" / "item" / "nuclear_creeper_spawn_egg.json").exists())

    def test_advancement_can_this_make_a_nuke(self):
        adv = load(DATA / "advancements" / "can_this_make_a_nuke.json")
        self.assertEqual(adv["parent"], "better-z1:creeper_bang")   # 挂在「苦力怕！！」后面，与「我的领域」同列
        self.assertEqual(adv["display"]["icon"]["item"], "better-z1:nuclear_dust")
        criterion = adv["criteria"]["get_nuclear_dust"]
        self.assertEqual(criterion["trigger"], "minecraft:inventory_changed")
        self.assertEqual(criterion["conditions"]["items"][0]["items"], ["better-z1:nuclear_dust"])
        # 和「我的领域」是兄弟节点
        sibling = load(DATA / "advancements" / "my_domain.json")
        self.assertEqual(sibling["parent"], adv["parent"])

    def test_lang_keys(self):
        for name in ("zh_cn", "en_us"):
            lang = load(ASSETS / "lang" / f"{name}.json")
            for key in (
                "entity.better-z1.nuclear_creeper",
                "item.better-z1.nuclear_dust",
                "item.better-z1.nuclear_creeper_spawn_egg",
                "advancements.better-z1.can_this_make_a_nuke.title",
                "advancements.better-z1.can_this_make_a_nuke.description",
            ):
                self.assertIn(key, lang, msg=f"{name} 缺少 {key}")
        zh = load(ASSETS / "lang" / "zh_cn.json")
        self.assertEqual(zh["entity.better-z1.nuclear_creeper"], "核能苦力怕")
        self.assertEqual(zh["item.better-z1.nuclear_dust"], "核能粉尘")
        self.assertEqual(zh["advancements.better-z1.can_this_make_a_nuke.title"], "这能做核弹吗？")


if __name__ == "__main__":
    unittest.main()
