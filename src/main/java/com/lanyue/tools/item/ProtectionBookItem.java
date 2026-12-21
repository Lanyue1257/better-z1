package com.lanyue.tools.item;

import com.lanyue.tools.enchant.KingProtectionEnchantment;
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
 * 「国王专属保护」：专属附魔书。
 * 原版铁砧把保护上限卡在 4，所以不走铁砧——右键直接给另一只手上的防具
 * 打上自定义附魔「国王保护 V」，并且清掉原有的四种保护（互斥）。
 */
public class ProtectionBookItem extends Item {

	public ProtectionBookItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		ItemStack book = player.getItemInHand(hand);

		ItemStack target = player.getItemInHand(
				hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);

		if (!(target.getItem() instanceof net.minecraft.world.item.ArmorItem)) {
			if (!level.isClientSide) {
				player.displayClientMessage(
						Component.translatable("item.better-z1.protection_v_book.hint").withStyle(ChatFormatting.GRAY),
						true);
			}
			return InteractionResultHolder.pass(book);
		}

		Map<Enchantment, Integer> enchants = EnchantmentHelper.getEnchantments(target);
		int current = enchants.getOrDefault(ModEnchantments.KING_PROTECTION, 0);
		boolean alreadyUnbreakable = enchants.getOrDefault(ModEnchantments.UNBREAKABLE, 0) > 0;
		if (current >= 5 && alreadyUnbreakable) {
			if (!level.isClientSide) {
				player.displayClientMessage(
						Component.translatable("item.better-z1.protection_v_book.full").withStyle(ChatFormatting.RED),
						true);
			}
			return InteractionResultHolder.fail(book);
		}

		if (!level.isClientSide) {
			// 先清掉这件装备本来就不该有的附魔（例如出现在头盔上的亡灵杀手）
			enchants.keySet().removeIf(e -> !e.canEnchant(target));
			// 互斥：四种原版保护全部拿掉，再打上国王保护
			enchants.keySet().removeIf(KingProtectionEnchantment::isProtectionFamily);
			enchants.put(ModEnchantments.KING_PROTECTION, 5);
			// 第二附魔：无法破坏（耐久永不下降）
			enchants.put(ModEnchantments.UNBREAKABLE, 1);
			EnchantmentHelper.setEnchantments(enchants, target);

			if (!player.getAbilities().instabuild) {
				book.shrink(1);
			}

			level.playSound(null, player.getX(), player.getY(), player.getZ(),
					SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1.0F, 1.2F);

			if (level instanceof ServerLevel serverLevel) {
				serverLevel.sendParticles(ParticleTypes.ENCHANT,
						player.getX(), player.getY() + 1.0, player.getZ(),
						40, 0.4, 0.6, 0.4, 0.6);
			}
		}

		return InteractionResultHolder.success(book);
	}

	@Override
	public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
		// 名称下面依次是：国王保护 V（金）→ 无法破坏（红）→ 用法
		tooltip.add(Component.literal("国王保护 V").withStyle(ChatFormatting.GOLD));
		tooltip.add(Component.literal("无法破坏").withStyle(ChatFormatting.RED));
		tooltip.add(Component.translatable("item.better-z1.protection_v_book.usage")
				.withStyle(ChatFormatting.GRAY));
	}

	@Override
	public boolean isFoil(ItemStack stack) {
		return true;
	}
}
