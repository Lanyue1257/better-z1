package com.lanyue.tools.item;

import com.lanyue.tools.enchant.ModEnchantments;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Map;

/**
 * 「无法破坏」专属附魔书。
 * 与「国王专属保护」书同一套做法：右键直接把附魔打到另一只手上的物品上，
 * 不走铁砧（铁砧上没有这条附魔）。区别是只发「无法破坏」这一条，原有附魔全部保留。
 */
public class UnbreakableBookItem extends Item {

	public UnbreakableBookItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		ItemStack book = player.getItemInHand(hand);
		ItemStack target = player.getItemInHand(
				hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);

		// 只能给有耐久的物品附魔（工具、武器、盔甲、盾……）
		if (target.isEmpty() || target.getMaxDamage() <= 0 || !ModEnchantments.UNBREAKABLE.canEnchant(target)) {
			if (!level.isClientSide) {
				player.displayClientMessage(
						Component.translatable("item.better-z1.unbreakable_book.hint").withStyle(ChatFormatting.GRAY),
						true);
			}
			return InteractionResultHolder.pass(book);
		}

		Map<Enchantment, Integer> enchants = EnchantmentHelper.getEnchantments(target);
		if (enchants.getOrDefault(ModEnchantments.UNBREAKABLE, 0) > 0) {
			if (!level.isClientSide) {
				player.displayClientMessage(
						Component.translatable("item.better-z1.unbreakable_book.full").withStyle(ChatFormatting.RED),
						true);
			}
			return InteractionResultHolder.fail(book);
		}

		if (!level.isClientSide) {
			enchants.put(ModEnchantments.UNBREAKABLE, 1);
			EnchantmentHelper.setEnchantments(enchants, target);

			if (!player.getAbilities().instabuild) {
				book.shrink(1);
			}

			level.playSound(null, player.getX(), player.getY(), player.getZ(),
					SoundEvents.ANVIL_USE, SoundSource.PLAYERS, 0.9F, 1.4F);

			if (level instanceof ServerLevel serverLevel) {
				serverLevel.sendParticles(ParticleTypes.ENCHANT,
						player.getX(), player.getY() + 1.0, player.getZ(),
						30, 0.4, 0.6, 0.4, 0.5);
			}
		}

		return InteractionResultHolder.success(book);
	}

	@Override
	public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
		tooltip.add(Component.translatable("item.better-z1.unbreakable_book.effect").withStyle(ChatFormatting.RED));
		tooltip.add(Component.translatable("item.better-z1.unbreakable_book.usage").withStyle(ChatFormatting.GRAY));
	}

	@Override
	public boolean isFoil(ItemStack stack) {
		return true;
	}
}
