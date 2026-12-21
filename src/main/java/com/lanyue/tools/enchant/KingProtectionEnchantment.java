package com.lanyue.tools.enchant;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentCategory;
import net.minecraft.world.item.enchantment.Enchantments;

/**
 * 「国王保护」：专属附魔，只能通过「国王专属保护」这本书获得。
 * 效果等同于原版保护（数值随等级走），但上限是 5 级；
 * 并且与四种原版保护互斥，不能同时存在。
 */
public class KingProtectionEnchantment extends Enchantment {

	public KingProtectionEnchantment() {
		super(Rarity.RARE, EnchantmentCategory.ARMOR,
				new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET});
	}

	@Override
	public int getMaxLevel() {
		return 5;
	}

	@Override
	public int getMinLevel() {
		return 1;
	}

	/** 保护数值照抄原版「保护」，只是等级能到 5 */
	@Override
	public int getDamageProtection(int level, DamageSource source) {
		return Enchantments.ALL_DAMAGE_PROTECTION.getDamageProtection(level, source);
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
		if (super.canEnchant(stack)) {
			return true;
		}
		return stack.getItem() instanceof net.minecraft.world.item.ArmorItem;
	}

	/** 和四种原版保护互相排斥 */
	@Override
	protected boolean checkCompatibility(Enchantment other) {
		if (other != this && (
				other == Enchantments.ALL_DAMAGE_PROTECTION
						|| other == Enchantments.FIRE_PROTECTION
						|| other == Enchantments.BLAST_PROTECTION
						|| other == Enchantments.PROJECTILE_PROTECTION)) {
			return false;
		}
		return super.checkCompatibility(other);
	}

	/** 和其他保护类附魔判定为冲突 */
	public static boolean isProtectionFamily(Enchantment enchantment) {
		return enchantment == Enchantments.ALL_DAMAGE_PROTECTION
				|| enchantment == Enchantments.FIRE_PROTECTION
				|| enchantment == Enchantments.BLAST_PROTECTION
				|| enchantment == Enchantments.PROJECTILE_PROTECTION;
	}
}

