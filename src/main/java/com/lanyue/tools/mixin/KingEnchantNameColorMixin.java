package com.lanyue.tools.mixin;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/**
 * 自定义附魔名的颜色：
 *  - 「国王保护 / King's Protection」→ 金色
 *  - 「无法破坏 / Unbreakable」→ 红色（诅咒附魔那种红）
 *  - 其余附魔保持原版灰
 * 目标 appendEnchantmentNames 是 static，回调也必须是 static，且第二参数是 ListTag。
 */
@Mixin(ItemStack.class)
public class KingEnchantNameColorMixin {

	private static final String KING_NAME = "国王保护";
	private static final String KING_NAME_EN = "King's Protection";
	private static final String UNBREAK_NAME = "无法破坏";
	private static final String UNBREAK_NAME_EN = "Unbreakable";

	@Inject(method = "appendEnchantmentNames", at = @At("TAIL"))
	private static void betterz1$colorEnchantNames(List<Component> tooltip, ListTag enchantments, CallbackInfo ci) {
		for (int i = 0; i < tooltip.size(); i++) {
			String text = tooltip.get(i).getString();
			if (text == null || text.isEmpty()) {
				continue;
			}
			boolean king = text.contains(KING_NAME) || text.contains(KING_NAME_EN);
			boolean unbreak = text.contains(UNBREAK_NAME) || text.contains(UNBREAK_NAME_EN);
			if (!king && !unbreak) {
				continue;
			}
			tooltip.set(i, rebuild(text));
		}
	}

	/** 按 ", " 拆分原行，逐段上色，其余段保留默认灰。 */
	private static Component rebuild(String text) {
		String[] parts = text.split(", ");
		MutableComponent line = Component.empty();
		for (int k = 0; k < parts.length; k++) {
			if (k > 0) {
				line.append(Component.literal(", ").withStyle(ChatFormatting.GRAY));
			}
			boolean isKing = parts[k].startsWith(KING_NAME) || parts[k].startsWith(KING_NAME_EN);
			boolean isUnbreak = parts[k].startsWith(UNBREAK_NAME) || parts[k].startsWith(UNBREAK_NAME_EN);
			ChatFormatting color = isKing ? ChatFormatting.GOLD
					: isUnbreak ? ChatFormatting.RED
					: ChatFormatting.GRAY;
			line.append(Component.literal(parts[k]).withStyle(color));
		}
		return line;
	}
}
