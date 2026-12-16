package com.lanyue.tools;

import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;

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
	/** 只作成就图标使用，没有合成表，也不放进创造栏 */
	public static final Item BLOODY_NETHERITE_SWORD = new Item(new Item.Properties());

	private ModItems() {
	}

	public static void register() {
		Registry.register(BuiltInRegistries.ITEM, BetterZ1.id("blood_pearl"), BLOOD_PEARL);
		Registry.register(BuiltInRegistries.ITEM, BetterZ1.id("bloody_iron_ingot"), BLOODY_IRON_INGOT);
		Registry.register(BuiltInRegistries.ITEM, BetterZ1.id("blood_zombie_spawn_egg"), BLOOD_ZOMBIE_SPAWN_EGG);
		Registry.register(BuiltInRegistries.ITEM, BetterZ1.id("soldier_zombie_spawn_egg"), SOLDIER_ZOMBIE_SPAWN_EGG);
		Registry.register(BuiltInRegistries.ITEM, BetterZ1.id("bloody_netherite_sword"), BLOODY_NETHERITE_SWORD);

		ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.INGREDIENTS)
				.register(entries -> {
					entries.accept(BLOOD_PEARL);
					entries.accept(BLOODY_IRON_INGOT);
				});
		ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.SPAWN_EGGS)
				.register(entries -> {
					entries.accept(BLOOD_ZOMBIE_SPAWN_EGG);
					entries.accept(SOLDIER_ZOMBIE_SPAWN_EGG);
				});

		BetterZ1.LOGGER.info("ModItems 已加载");
	}
}
