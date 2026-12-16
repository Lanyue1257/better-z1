package com.lanyue.tools;

import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;

public final class ModItems {

	public static final Item TEST_GEM = new Item(new Item.Properties());

	private ModItems() {
	}

	public static void register() {
		Registry.register(BuiltInRegistries.ITEM, BetterZ1.id("test_gem"), TEST_GEM);

		ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES)
				.register(entries -> entries.accept(TEST_GEM));

		BetterZ1.LOGGER.info("已注册物品：{}", BetterZ1.id("test_gem"));
	}
}