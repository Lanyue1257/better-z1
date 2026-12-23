package com.lanyue.tools;

import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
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
	/** 血眼尸壳刷怪蛋：配色照血眼僵尸 */
	public static final Item BLOOD_HUSK_SPAWN_EGG = new SpawnEggItem(
			ModEntities.BLOOD_HUSK, 0x26040A, 0xBE1B2E, new Item.Properties()
	);
	/** 士兵尸壳刷怪蛋：配色照士兵僵尸 */
	public static final Item SOLDIER_HUSK_SPAWN_EGG = new SpawnEggItem(
			ModEntities.SOLDIER_HUSK, 0x2C2F34, 0x7C1010, new Item.Properties()
	);
	/** 尸壳领主刷怪蛋：配色照僵尸领主 */
	public static final Item HUSK_LORD_SPAWN_EGG = new SpawnEggItem(
			ModEntities.HUSK_LORD, 0x0E0509, 0x9C1240, new Item.Properties()
	);
	/** 血眼溺尸刷怪蛋：深海青黑底 + 血红斑点 */
	public static final Item BLOOD_DROWNED_SPAWN_EGG = new SpawnEggItem(
			ModEntities.BLOOD_DROWNED, 0x0A2A30, 0xA81B2B, new Item.Properties()
	);
	/** 士兵溺尸刷怪蛋：暗青灰底 + 暗血斑点 */
	public static final Item SOLDIER_DROWNED_SPAWN_EGG = new SpawnEggItem(
			ModEntities.SOLDIER_DROWNED, 0x24363C, 0x8A1212, new Item.Properties()
	);
	/** 溺尸领主刷怪蛋：近黑青底 + 暗酒红斑点 */
	public static final Item DROWNED_LORD_SPAWN_EGG = new SpawnEggItem(
			ModEntities.DROWNED_LORD, 0x051318, 0x9E1230, new Item.Properties()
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
	/** 流浪者三兄弟的刷怪蛋：冰蓝 / 雪白 / 荧光青三套反色，背包里一眼能分开 */
	public static final Item STRAY_DEADLY_SPAWN_EGG = new SpawnEggItem(
			ModEntities.STRAY_DEADLY, 0x9FCEDD, 0x26404E, new Item.Properties()
	);
	public static final Item SMALL_STRAY_SPAWN_EGG = new SpawnEggItem(
			ModEntities.SMALL_STRAY, 0xE4F2F7, 0x3D6B7D, new Item.Properties()
	);
	public static final Item ACE_STRAY_SPAWN_EGG = new SpawnEggItem(
			ModEntities.ACE_STRAY, 0x22404F, 0x7FE0F5, new Item.Properties()
	);
	/** 焦骸家族刷怪蛋：沙黄底 + 焦褐斑 / 浅沙底 + 暗红眼斑 / 焦褐底 + 亮沙斑 */
	public static final Item PARCHED_DEADLY_SPAWN_EGG = new SpawnEggItem(
			ModEntities.PARCHED_DEADLY, 0xD9B072, 0x6B4A2A, new Item.Properties()
	);
	public static final Item SMALL_PARCHED_SPAWN_EGG = new SpawnEggItem(
			ModEntities.SMALL_PARCHED, 0xEFDFB4, 0x8A3A28, new Item.Properties()
	);
	public static final Item ACE_PARCHED_SPAWN_EGG = new SpawnEggItem(
			ModEntities.ACE_PARCHED, 0x5A3A1E, 0xE8C88A, new Item.Properties()
	);
	/** 僵尸牛掉落：僵尸牛肉，数值照腐肉做（4 营养 / 0.1 饱和 / 80% 概率 30 秒饥饿） */
	public static final Item ZOMBIE_BEEF = new Item(new Item.Properties().food(
			new FoodProperties.Builder()
					.nutrition(4)
					.saturationMod(0.1F)
					.effect(new MobEffectInstance(MobEffects.HUNGER, 600, 0), 0.8F)
					.build()
	));
	/** 僵尸牛的刷怪蛋：腐绿底 + 血红斑点 */
	public static final Item ZOMBIE_COW_SPAWN_EGG = new SpawnEggItem(
			ModEntities.ZOMBIE_COW, 0x7E9440, 0xFF3030, new Item.Properties()
	);
	/** 末影重锤的刷怪蛋：末影黑紫底 + 紫色高光 */
	public static final Item ENDER_HAMMER_SPAWN_EGG = new SpawnEggItem(
			ModEntities.ENDER_HAMMER, 0x0E0A14, 0xA45CE8, new Item.Properties()
	);
	/** 天使末影人的刷怪蛋：羽白底 + 恶魔红点 */
	public static final Item ANGEL_ENDERMAN_SPAWN_EGG = new SpawnEggItem(
			ModEntities.ANGEL_ENDERMAN, 0xEDE9F2, 0xC0303A, new Item.Properties()
	);
	/** 村民士兵的刷怪蛋：村民灰袍底 + 肤色斑点 */
	public static final Item VILLAGE_GUARD_SPAWN_EGG = new SpawnEggItem(
			ModEntities.VILLAGE_GUARD, 0x6E6B66, 0xC09070, new Item.Properties()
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
	/** 专属附魔书：保护 V（右键给另一只手的装备打上，绕过原版铁砧上限） */
	public static final Item PROTECTION_V_BOOK = new com.lanyue.tools.item.ProtectionBookItem(
			new Item.Properties().stacksTo(16).rarity(net.minecraft.world.item.Rarity.RARE)
	);
	/** 专属附魔书：无法破坏（右键给另一只手的有耐久物品打上「无法破坏」） */
	public static final Item UNBREAKABLE_BOOK = new com.lanyue.tools.item.UnbreakableBookItem(
			new Item.Properties().stacksTo(16).rarity(net.minecraft.world.item.Rarity.EPIC)
	);
	/** 末影重锤掉落：重锤碎块（深紫金属残片，崩口边缘 + 紫色高光） */
	public static final Item HAMMER_SHARD = new Item(new Item.Properties());
	/** 天使末影人掉落：恶魔之羽（暗红羽轴 + 亮红羽枝） */
	public static final Item DEMON_FEATHER = new Item(new Item.Properties().rarity(net.minecraft.world.item.Rarity.UNCOMMON));
	/** 天使末影人掉落：恶魔珍珠（投掷传送，永不消耗，15 秒冷却） */
	public static final Item DEMON_PEARL = new com.lanyue.tools.item.DemonPearlItem(
			new Item.Properties().rarity(net.minecraft.world.item.Rarity.RARE)
	);
	/** 僵王掉落：真正的下界合金剑（数值与下界合金剑一致，3 附加伤害 / 1.6 攻速），永不磨损 */
	public static final Item BLOODY_NETHERITE_SWORD = new com.lanyue.tools.item.UnbreakableSwordItem(
			Tiers.NETHERITE, 3, -2.4F, new Item.Properties()
	);

	private ModItems() {
	}

	public static void register() {
		Registry.register(BuiltInRegistries.ITEM, BetterZ1.id("blood_pearl"), BLOOD_PEARL);
		Registry.register(BuiltInRegistries.ITEM, BetterZ1.id("bloody_iron_ingot"), BLOODY_IRON_INGOT);
		Registry.register(BuiltInRegistries.ITEM, BetterZ1.id("blood_zombie_spawn_egg"), BLOOD_ZOMBIE_SPAWN_EGG);
		Registry.register(BuiltInRegistries.ITEM, BetterZ1.id("blood_husk_spawn_egg"), BLOOD_HUSK_SPAWN_EGG);
		Registry.register(BuiltInRegistries.ITEM, BetterZ1.id("soldier_zombie_spawn_egg"), SOLDIER_ZOMBIE_SPAWN_EGG);
		Registry.register(BuiltInRegistries.ITEM, BetterZ1.id("soldier_husk_spawn_egg"), SOLDIER_HUSK_SPAWN_EGG);
		Registry.register(BuiltInRegistries.ITEM, BetterZ1.id("husk_lord_spawn_egg"), HUSK_LORD_SPAWN_EGG);
		Registry.register(BuiltInRegistries.ITEM, BetterZ1.id("blood_drowned_spawn_egg"), BLOOD_DROWNED_SPAWN_EGG);
		Registry.register(BuiltInRegistries.ITEM, BetterZ1.id("soldier_drowned_spawn_egg"), SOLDIER_DROWNED_SPAWN_EGG);
		Registry.register(BuiltInRegistries.ITEM, BetterZ1.id("drowned_lord_spawn_egg"), DROWNED_LORD_SPAWN_EGG);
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
		Registry.register(BuiltInRegistries.ITEM, BetterZ1.id("stray_deadly_spawn_egg"), STRAY_DEADLY_SPAWN_EGG);
		Registry.register(BuiltInRegistries.ITEM, BetterZ1.id("small_stray_spawn_egg"), SMALL_STRAY_SPAWN_EGG);
		Registry.register(BuiltInRegistries.ITEM, BetterZ1.id("ace_stray_spawn_egg"), ACE_STRAY_SPAWN_EGG);
		Registry.register(BuiltInRegistries.ITEM, BetterZ1.id("parched_deadly_spawn_egg"), PARCHED_DEADLY_SPAWN_EGG);
		Registry.register(BuiltInRegistries.ITEM, BetterZ1.id("small_parched_spawn_egg"), SMALL_PARCHED_SPAWN_EGG);
		Registry.register(BuiltInRegistries.ITEM, BetterZ1.id("ace_parched_spawn_egg"), ACE_PARCHED_SPAWN_EGG);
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
		Registry.register(BuiltInRegistries.ITEM, BetterZ1.id("zombie_beef"), ZOMBIE_BEEF);
		Registry.register(BuiltInRegistries.ITEM, BetterZ1.id("zombie_cow_spawn_egg"), ZOMBIE_COW_SPAWN_EGG);
		Registry.register(BuiltInRegistries.ITEM, BetterZ1.id("ender_hammer_spawn_egg"), ENDER_HAMMER_SPAWN_EGG);
		Registry.register(BuiltInRegistries.ITEM, BetterZ1.id("angel_enderman_spawn_egg"), ANGEL_ENDERMAN_SPAWN_EGG);
		Registry.register(BuiltInRegistries.ITEM, BetterZ1.id("spider_fairy_eye"), SPIDER_FAIRY_EYE);
		Registry.register(BuiltInRegistries.ITEM, BetterZ1.id("bloody_netherite_sword"), BLOODY_NETHERITE_SWORD);
		Registry.register(BuiltInRegistries.ITEM, BetterZ1.id("protection_v_book"), PROTECTION_V_BOOK);
		Registry.register(BuiltInRegistries.ITEM, BetterZ1.id("unbreakable_book"), UNBREAKABLE_BOOK);
		Registry.register(BuiltInRegistries.ITEM, BetterZ1.id("hammer_shard"), HAMMER_SHARD);
		Registry.register(BuiltInRegistries.ITEM, BetterZ1.id("demon_feather"), DEMON_FEATHER);
		Registry.register(BuiltInRegistries.ITEM, BetterZ1.id("demon_pearl"), DEMON_PEARL);
		Registry.register(BuiltInRegistries.ITEM, BetterZ1.id("village_guard_spawn_egg"), VILLAGE_GUARD_SPAWN_EGG);

		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, BetterZ1.id("z1"), FabricItemGroup.builder()
				.title(Component.translatable("itemGroup.better-z1.z1"))
				.icon(() -> new ItemStack(BLOODY_NETHERITE_SWORD))
				.displayItems((params, out) -> {
					out.accept(BLOODY_NETHERITE_SWORD);
					out.accept(PROTECTION_V_BOOK);
					out.accept(UNBREAKABLE_BOOK);
					out.accept(BLOOD_PEARL);
					out.accept(BLOODY_IRON_INGOT);
					out.accept(FROST_MARROW);
					out.accept(FROST_BONE);
					out.accept(BONE_NEEDLE);
					out.accept(FAR_BONE);
					out.accept(ADVANCED_GUNPOWDER);
					out.accept(NUCLEAR_DUST);
					out.accept(WITHER_DUST);
					out.accept(STICKY_STRING);
					out.accept(CRIMSON_SPIDER_EYE);
					out.accept(VENOM_GLAND);
					out.accept(SPIDER_FAIRY_EYE);
					out.accept(LORD_BLOOD);
					out.accept(ZOMBIE_KING_EYE);
					out.accept(ModBlocks.BLOODY_IRON_BLOCK_ITEM);
					out.accept(ModBlocks.FROST_GIANT_BONE_ITEM);
					out.accept(ModBlocks.ZOMBIE_ALTAR_ITEM);
					out.accept(ModBlocks.NUCLEAR_TNT_ITEM);
					out.accept(ModBlocks.WITHER_TNT_ITEM);
					out.accept(BLOOD_ZOMBIE_SPAWN_EGG);
					out.accept(BLOOD_HUSK_SPAWN_EGG);
					out.accept(SOLDIER_ZOMBIE_SPAWN_EGG);
					out.accept(SOLDIER_HUSK_SPAWN_EGG);
					out.accept(HUSK_LORD_SPAWN_EGG);
		out.accept(BLOOD_DROWNED_SPAWN_EGG);
		out.accept(SOLDIER_DROWNED_SPAWN_EGG);
		out.accept(DROWNED_LORD_SPAWN_EGG);
					out.accept(ZOMBIE_KING_SPAWN_EGG);
					out.accept(ZOMBIE_LORD_SPAWN_EGG);
					out.accept(SKELETON_DEADLY_SPAWN_EGG);
					out.accept(SMALL_SKELETON_SPAWN_EGG);
					out.accept(ACE_SNIPER_SPAWN_EGG);
					out.accept(STRAY_DEADLY_SPAWN_EGG);
					out.accept(SMALL_STRAY_SPAWN_EGG);
					out.accept(ACE_STRAY_SPAWN_EGG);
					out.accept(PARCHED_DEADLY_SPAWN_EGG);
					out.accept(SMALL_PARCHED_SPAWN_EGG);
					out.accept(ACE_PARCHED_SPAWN_EGG);
					out.accept(HELL_CREEPER_SPAWN_EGG);
					out.accept(NUCLEAR_CREEPER_SPAWN_EGG);
					out.accept(GHOST_CREEPER_SPAWN_EGG);
					out.accept(SMALL_SPIDER_SPAWN_EGG);
					out.accept(SPIDER_MOTHER_SPAWN_EGG);
					out.accept(GREAT_SPIDER_MOTHER_SPAWN_EGG);
					out.accept(GIANT_VENOM_SPIDER_SPAWN_EGG);
					out.accept(ZOMBIE_BEEF);
					out.accept(ZOMBIE_COW_SPAWN_EGG);
					out.accept(ENDER_HAMMER_SPAWN_EGG);
					out.accept(ANGEL_ENDERMAN_SPAWN_EGG);
					out.accept(HAMMER_SHARD);
					out.accept(DEMON_FEATHER);
					out.accept(DEMON_PEARL);
					out.accept(VILLAGE_GUARD_SPAWN_EGG);
				})
				.build());

		BetterZ1.LOGGER.info("ModItems 已加载");
	}
}



