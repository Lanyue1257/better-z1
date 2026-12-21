package com.lanyue.tools.mixin;

import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;

/**
 * 铁砧防空子：如果结果上出现了这件装备本身不该有的附魔
 * （例如头盔被打上亡灵杀手），直接让结果消失。
 */
@Mixin(AnvilMenu.class)
public class AnvilSanitizeMixin {

	@Inject(method = "createResult", at = @At("TAIL"))
	private void betterz1$sanitizeEnchants(CallbackInfo ci) {
		AnvilMenu self = (AnvilMenu) (Object) this;
		ItemStack input = self.getSlot(0).getItem();
		ItemStack output = self.getSlot(2).getItem();
		if (input.isEmpty() || output.isEmpty()) {
			return;
		}
		// 书 + 书（洗等级）属于正常玩法，不拦
		if (input.is(net.minecraft.world.item.Items.ENCHANTED_BOOK)
				|| input.is(net.minecraft.world.item.Items.BOOK)) {
			return;
		}

		Map<Enchantment, Integer> enchants = EnchantmentHelper.getEnchantments(output);
		for (Enchantment enchantment : enchants.keySet()) {
			if (enchantment != null && !enchantment.canEnchant(input)) {
				self.getSlot(2).set(ItemStack.EMPTY);
				return;
			}
		}
	}
}
