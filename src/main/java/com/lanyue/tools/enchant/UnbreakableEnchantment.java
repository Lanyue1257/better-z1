package com.lanyue.tools.enchant;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentCategory;

/**
 * 「无法破坏」：专属附魔，只有 1 级。
 * 效果：带此附魔的物品耐久永不下降（在 ItemStack#hurt 入口直接拦截）。
 * 目前由「国王专属保护」书附带发放，将来会单独出一本「无法破坏」附魔书。
 */
public class UnbreakableEnchantment extends Enchantment {

	public UnbreakableEnchantment() {
		super(Rarity.VERY_RARE, EnchantmentCategory.BREAKABLE, EquipmentSlot.values());
	}

	@Override
	public int getMaxLevel() {
		return 1;
	}

	@Override
	public int getMinLevel() {
		return 1;
	}

	@Override
	public boolean isTreasureOnly() {
		return true;
	}

	@Override
	public boolean isCurse() {
		return false;
	}

	@Override
	public boolean canEnchant(ItemStack stack) {
		return stack.getMaxDamage() > 0 || super.canEnchant(stack);
	}
}
