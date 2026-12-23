package com.lanyue.tools.item;

import com.lanyue.tools.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrownEnderpearl;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;

import java.util.List;

/**
 * 恶魔珍珠：投掷出去落地传送，行为沿用原版末影珍珠（同样的 5 点落地伤害、同样的传送判定），
 * 区别只有两点——用完不消耗（永不损坏），以及 15 秒冷却。
 */
public class DemonPearlItem extends Item {

	/** 10 秒 */
	private static final int COOLDOWN_TICKS = 20 * 10;

	public DemonPearlItem(Item.Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (player.getCooldowns().isOnCooldown(this)) {
			return InteractionResultHolder.fail(stack);
		}
		level.playSound(null, player.getX(), player.getY(), player.getZ(),
				SoundEvents.ENDER_PEARL_THROW, SoundSource.NEUTRAL, 0.5F,
				0.4F / (level.getRandom().nextFloat() * 0.4F + 0.8F));
		player.gameEvent(GameEvent.ITEM_INTERACT_START);
		player.awardStat(Stats.ITEM_USED.get(this));
		player.getCooldowns().addCooldown(this, COOLDOWN_TICKS);
		if (!level.isClientSide) {
			ThrownEnderpearl pearl = new ThrownEnderpearl(level, player);
			// 换上恶魔珍珠的物品形态，客户端就会按这颗珍珠的贴图渲染飞行中的弹体
			pearl.setItem(new ItemStack(ModItems.DEMON_PEARL));
			pearl.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, 1.5F, 1.0F);
			level.addFreshEntity(pearl);
		}
		return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
	}

	@Override
	public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
		super.appendHoverText(stack, level, tooltip, flag);
		tooltip.add(Component.translatable("item.better-z1.demon_pearl.tip").withStyle(ChatFormatting.LIGHT_PURPLE));
		tooltip.add(Component.translatable("item.better-z1.unbreakable").withStyle(ChatFormatting.BLUE));
	}
}
