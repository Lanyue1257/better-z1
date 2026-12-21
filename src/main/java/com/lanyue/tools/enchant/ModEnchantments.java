package com.lanyue.tools.enchant;

import com.lanyue.tools.BetterZ1;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.enchantment.Enchantment;

/** 自定义附魔登记处 */
public final class ModEnchantments {

	public static final Enchantment KING_PROTECTION = new KingProtectionEnchantment();

	/** 「无法破坏」：耐久永不下降 */
	public static final Enchantment UNBREAKABLE = new UnbreakableEnchantment();

	private ModEnchantments() {
	}

	public static void register() {
		Registry.register(BuiltInRegistries.ENCHANTMENT, BetterZ1.id("king_protection"), KING_PROTECTION);
		Registry.register(BuiltInRegistries.ENCHANTMENT, BetterZ1.id("unbreakable"), UNBREAKABLE);
	}
}
