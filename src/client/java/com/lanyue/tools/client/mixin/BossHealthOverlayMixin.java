package com.lanyue.tools.client.mixin;

import java.util.Map;
import java.util.UUID;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.lanyue.tools.client.render.ReinerBossBar;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.BossHealthOverlay;
import net.minecraft.client.gui.components.LerpingBossEvent;

/**
 * 让莱纳布朗的血条知道顶部有没有原版 Boss 血条（凋零、末影龙…）。
 *
 * 原版 BossHealthOverlay 没有对外暴露"当前显示几条"，
 * 所以在它每帧渲染前把内部 events 的数量丢给 ReinerBossBar，
 * 由后者把自己的血条往下让，避免两条摞在一起。
 */
@Mixin(BossHealthOverlay.class)
public class BossHealthOverlayMixin {

    @Shadow
    @Final
    private Map<UUID, LerpingBossEvent> events;

    @Inject(method = "render", at = @At("HEAD"))
    private void betterz1$trackVanillaBossCount(GuiGraphics gui, CallbackInfo ci) {
        ReinerBossBar.setVanillaBossCount(this.events.size());
    }
}
