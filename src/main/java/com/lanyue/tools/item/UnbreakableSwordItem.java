package com.lanyue.tools.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * 永不磨损的剑：直接宣告不可损坏，耐久不参与任何计算。
 * 用于僵王掉落的「染血的下界合金剑」。
 */
public class UnbreakableSwordItem extends SwordItem {

	public UnbreakableSwordItem(Tier tier, int attackDamage, float attackSpeed, Properties properties) {
		super(tier, attackDamage, attackSpeed, properties);
	}

	@Override
	public boolean canBeDepleted() {
		return false;
	}

	@Override
	public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
		super.appendHoverText(stack, level, tooltip, flag);
		tooltip.add(Component.translatable("item.better-z1.unbreakable").withStyle(ChatFormatting.BLUE));
	}
}
