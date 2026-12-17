package com.lanyue.tools.client.render;

import com.lanyue.tools.BetterZ1;
import net.minecraft.client.renderer.entity.CreeperRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.monster.Creeper;

/**
 * 地狱苦力怕的渲染器：模型、膨胀动画、充能光环全部沿用原版，只换红黑贴图。
 */
public class HellCreeperRenderer extends CreeperRenderer {
    private static final ResourceLocation TEXTURE = BetterZ1.id("textures/entity/hell_creeper.png");

    public HellCreeperRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(Creeper creeper) {
        return TEXTURE;
    }
}
