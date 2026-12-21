package com.lanyue.tools.mixin;

import com.lanyue.tools.enchant.ModEnchantments;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 「无法破坏」附魔的生效点：带该附魔的物品走 hurt 时直接拦下，耐久永不下降。
 * 目标 hurt(int, RandomSource, ServerPlayer) 是非 static 方法，回调保持非 static。
 */
@Mixin(ItemStack.class)
public class UnbreakableHurtMixin {

	@Inject(method = "hurt", at = @At("HEAD"), cancellable = true)
	private void betterz1$noDurabilityLoss(int amount, RandomSource random, ServerPlayer player,
										   CallbackInfoReturnable<Boolean> cir) {
		ItemStack self = (ItemStack) (Object) this;
		if (!self.isEmpty() && EnchantmentHelper.getItemEnchantmentLevel(ModEnchantments.UNBREAKABLE, self) > 0) {
			cir.setReturnValue(false);
		}
	}
}
