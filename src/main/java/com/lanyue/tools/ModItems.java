package com.lanyue.tools;

import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;

/**
 * 所有物品都在这里登记。
 * 加一个新物品只要动三处：字段 + register() 里的注册 + 创造栏那一行。
 */
public final class ModItems {

	// ===== 物品字段 =====
	public static final Item BLOOD_PEARL = new Item(new Item.Properties());
	public static final Item BLOODY_IRON_INGOT = new Item(new Item.Properties());
	public static final Item BLOOD_ZOMBIE_SPAWN_EGG = new SpawnEggItem(
			ModEntities.BLOOD_ZOMBIE, 0x3A0710, 0xD92535, new Item.Properties()
	);
	public static final Item SOLDIER_ZOMBIE_SPAWN_EGG = new SpawnEggItem(
			ModEntities.SOLDIER_ZOMBIE, 0x4A4D53, 0xB01818, new Item.Properties()
	);
	public static final Item FROST_MARROW = new Item(new Item.Properties());
	public static final Item FROST_BONE = new Item(new Item.Properties());
	/** 寒冰巨骨是方块（可放置），物品形态用方块自己的 BlockItem */
	public static final Item FROST_GIANT_BONE = ModBlocks.FROST_GIANT_BONE_ITEM;
	public static final Item BONE_NEEDLE = new Item(new Item.Properties());
	public static final Item FAR_BONE = new Item(new Item.Properties());
	/** 地狱苦力怕掉落的高级火药，原版火药的换色版 */
	public static final Item ADVANCED_GUNPOWDER = new Item(new Item.Properties());
	public static final Item LORD_BLOOD = new Item(new Item.Properties());
	public static final Item ZOMBIE_KING_EYE = new Item(new Item.Properties());
	/** 王者史蒂夫的刷怪蛋：墨绿皮肤 + 金色王冠 */
	public static final Item ZOMBIE_KING_SPAWN_EGG = new SpawnEggItem(
			ModEntities.ZOMBIE_KING, 0x2C4A22, 0xD8C22C, new Item.Properties()
	);
	public static final Item ZOMBIE_LORD_SPAWN_EGG = new SpawnEggItem(
			ModEntities.ZOMBIE_LORD, 0x26151A, 0xC51E3A, new Item.Properties()
	);
	public static final Item SKELETON_DEADLY_SPAWN_EGG = new SpawnEggItem(
			ModEntities.SKELETON_DEADLY, 0x343435, 0xD7C9A3, new Item.Properties()
	);
	public static final Item SMALL_SKELETON_SPAWN_EGG = new SpawnEggItem(
			ModEntities.SMALL_SKELETON, 0x343435, 0x8E9AA9, new Item.Properties()
	);
	public static final Item ACE_SNIPER_SPAWN_EGG = new SpawnEggItem(
			ModEntities.ACE_SNIPER, 0x343435, 0xD8E0ED, new Item.Properties()
	);
	public static final Item HELL_CREEPER_SPAWN_EGG = new SpawnEggItem(
			ModEntities.HELL_CREEPER, 0x6E0F0C, 0x1A0605, new Item.Properties()
	);
	/** 核能苦力怕掉落的核能粉尘，原版火药的黄绿换色版 */
	public static final Item NUCLEAR_DUST = new Item(new Item.Properties());
	public static final Item NUCLEAR_CREEPER_SPAWN_EGG = new SpawnEggItem(
			ModEntities.NUCLEAR_CREEPER, 0x9BD13A, 0x2B3A08, new Item.Properties()
	);
	/** 鬼怕掉落的凋零粉尘，原版火药的紫黑换色版 */
	public static final Item WITHER_DUST = new Item(new Item.Properties());
	public static final Item GHOST_CREEPER_SPAWN_EGG = new SpawnEggItem(
			ModEntities.GHOST_CREEPER, 0x2A1236, 0xB06CFF, new Item.Properties()
	);
	public static final Item SMALL_SPIDER_SPAWN_EGG = new SpawnEggItem(
			ModEntities.SMALL_SPIDER, 0x0B0B0D, 0xB01818, new Item.Properties()
	);
	public static final Item SPIDER_MOTHER_SPAWN_EGG = new SpawnEggItem(
			ModEntities.SPIDER_MOTHER, 0x0B0B0D, 0x7A1010, new Item.Properties()
	);
	public static final Item GREAT_SPIDER_MOTHER_SPAWN_EGG = new SpawnEggItem(
			ModEntities.GREAT_SPIDER_MOTHER, 0x070708, 0x5C0C0C, new Item.Properties()
	);
	/** 蛛母掉落：粘稠的线（原版线模糊 + 反转）、猩红蜘蛛眼（原版蜘蛛眼模糊 + 反转） */
	public static final Item STICKY_STRING = new Item(new Item.Properties());
	public static final Item CRIMSON_SPIDER_EYE = new Item(new Item.Properties());
	/** 巨毒蜘蛛掉落：毒腺（原版领主血液的深绿换色版） */
	public static final Item VENOM_GLAND = new Item(new Item.Properties());
	public static final Item GIANT_VENOM_SPIDER_SPAWN_EGG = new SpawnEggItem(
			ModEntities.GIANT_VENOM_SPIDER, 0x0A120C, 0x6FAE5A, new Item.Properties()
	);
	/** 蜘蛛精的眼睛：末影之眼的换色版（中心蓝 / 内圈黑白 / 外圈绿） */
	public static final Item SPIDER_FAIRY_EYE = new Item(new Item.Properties());
	/** 僵王掉落：真正的下界合金剑（数值与下界合金剑一致，3 附加伤害 / 1.6 攻速） */
	public static final Item BLOODY_NETHERITE_SWORD = new SwordItem(
			Tiers.NETHERITE, 3, -2.4F, new Item.Properties()
	);

	private ModItems() {
	}

	public static void register() {
		Registry.register(BuiltInRegistries.ITEM, BetterZ1.id("blood_pearl"), BLOOD_PEARL);
		Registry.register(BuiltInRegistries.ITEM, BetterZ1.id("bloody_iron_ingot"), BLOODY_IRON_INGOT);
		Registry.register(BuiltInRegistries.ITEM, BetterZ1.id("blood_zombie_spawn_egg"), BLOOD_ZOMBIE_SPAWN_EGG);
		Registry.register(BuiltInRegistries.ITEM, BetterZ1.id("soldier_zombie_spawn_egg"), SOLDIER_ZOMBIE_SPAWN_EGG);
		Registry.register(BuiltInRegistries.ITEM, BetterZ1.id("frost_marrow"), FROST_MARROW);
		Registry.register(BuiltInRegistries.ITEM, BetterZ1.id("frost_bone"), FROST_BONE);
		Registry.register(BuiltInRegistries.ITEM, BetterZ1.id("bone_needle"), BONE_NEEDLE);
		Registry.register(BuiltInRegistries.ITEM, BetterZ1.id("far_bone"), FAR_BONE);
		Registry.register(BuiltInRegistries.ITEM, BetterZ1.id("advanced_gunpowder"), ADVANCED_GUNPOWDER);
		Registry.register(BuiltInRegistries.ITEM, BetterZ1.id("lord_blood"), LORD_BLOOD);
		Registry.register(BuiltInRegistries.ITEM, BetterZ1.id("zombie_king_eye"), ZOMBIE_KING_EYE);
		Registry.register(BuiltInRegistries.ITEM, BetterZ1.id("zombie_king_spawn_egg"), ZOMBIE_KING_SPAWN_EGG);
		Registry.register(BuiltInRegistries.ITEM, BetterZ1.id("zombie_lord_spawn_egg"), ZOMBIE_LORD_SPAWN_EGG);
		Registry.register(BuiltInRegistries.ITEM, BetterZ1.id("skeleton_deadly_spawn_egg"), SKELETON_DEADLY_SPAWN_EGG);
		Registry.register(BuiltInRegistries.ITEM, BetterZ1.id("small_skeleton_spawn_egg"), SMALL_SKELETON_SPAWN_EGG);
		Registry.register(BuiltInRegistries.ITEM, BetterZ1.id("ace_sniper_spawn_egg"), ACE_SNIPER_SPAWN_EGG);
		Registry.register(BuiltInRegistries.ITEM, BetterZ1.id("hell_creeper_spawn_egg"), HELL_CREEPER_SPAWN_EGG);
		Registry.register(BuiltInRegistries.ITEM, BetterZ1.id("nuclear_dust"), NUCLEAR_DUST);
		Registry.register(BuiltInRegistries.ITEM, BetterZ1.id("nuclear_creeper_spawn_egg"), NUCLEAR_CREEPER_SPAWN_EGG);
		Registry.register(BuiltInRegistries.ITEM, BetterZ1.id("wither_dust"), WITHER_DUST);
		Registry.register(BuiltInRegistries.ITEM, BetterZ1.id("ghost_creeper_spawn_egg"), GHOST_CREEPER_SPAWN_EGG);
		Registry.register(BuiltInRegistries.ITEM, BetterZ1.id("small_spider_spawn_egg"), SMALL_SPIDER_SPAWN_EGG);
		Registry.register(BuiltInRegistries.ITEM, BetterZ1.id("spider_mother_spawn_egg"), SPIDER_MOTHER_SPAWN_EGG);
		Registry.register(BuiltInRegistries.ITEM, BetterZ1.id("great_spider_mother_spawn_egg"), GREAT_SPIDER_MOTHER_SPAWN_EGG);
		Registry.register(BuiltInRegistries.ITEM, BetterZ1.id("sticky_string"), STICKY_STRING);
		Registry.register(BuiltInRegistries.ITEM, BetterZ1.id("crimson_spider_eye"), CRIMSON_SPIDER_EYE);
		Registry.register(BuiltInRegistries.ITEM, BetterZ1.id("venom_gland"), VENOM_GLAND);
		Registry.register(BuiltInRegistries.ITEM, BetterZ1.id("giant_venom_spider_spawn_egg"), GIANT_VENOM_SPIDER_SPAWN_EGG);
		Registry.register(BuiltInRegistries.ITEM, BetterZ1.id("spider_fairy_eye"), SPIDER_FAIRY_EYE);
		Registry.register(BuiltInRegistries.ITEM, BetterZ1.id("bloody_netherite_sword"), BLOODY_NETHERITE_SWORD);

		ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.INGREDIENTS)
				.register(entries -> {
					entries.accept(BLOOD_PEARL);
					entries.accept(BLOODY_IRON_INGOT);
					entries.accept(FROST_MARROW);
					entries.accept(FROST_BONE);
					entries.accept(BONE_NEEDLE);
					entries.accept(FAR_BONE);
					entries.accept(ADVANCED_GUNPOWDER);
					entries.accept(NUCLEAR_DUST);
					entries.accept(WITHER_DUST);
					entries.accept(STICKY_STRING);
					entries.accept(CRIMSON_SPIDER_EYE);
					entries.accept(VENOM_GLAND);
					entries.accept(SPIDER_FAIRY_EYE);
					entries.accept(LORD_BLOOD);
					entries.accept(ZOMBIE_KING_EYE);
				});
		ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.SPAWN_EGGS)
				.register(entries -> {
					entries.accept(BLOOD_ZOMBIE_SPAWN_EGG);
					entries.accept(SOLDIER_ZOMBIE_SPAWN_EGG);
					entries.accept(ZOMBIE_LORD_SPAWN_EGG);
					entries.accept(SKELETON_DEADLY_SPAWN_EGG);
					entries.accept(SMALL_SKELETON_SPAWN_EGG);
					entries.accept(ACE_SNIPER_SPAWN_EGG);
					entries.accept(HELL_CREEPER_SPAWN_EGG);
					entries.accept(NUCLEAR_CREEPER_SPAWN_EGG);
					entries.accept(GHOST_CREEPER_SPAWN_EGG);
					entries.accept(SMALL_SPIDER_SPAWN_EGG);
					entries.accept(SPIDER_MOTHER_SPAWN_EGG);
					entries.accept(GREAT_SPIDER_MOTHER_SPAWN_EGG);
					entries.accept(GIANT_VENOM_SPIDER_SPAWN_EGG);
					entries.accept(ZOMBIE_KING_SPAWN_EGG);
				});

		BetterZ1.LOGGER.info("ModItems 已加载");
	}
}



