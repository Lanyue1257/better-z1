package com.lanyue.tools.client.render;

import com.lanyue.tools.BetterZ1;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.SkeletonRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.monster.AbstractSkeleton;

/**
 * 王牌狙击手的渲染器：模型沿用原版骷髅，只换成冷蓝、带裂纹和黑色护目镜的贴图。
 */
public class AceSniperRenderer extends SkeletonRenderer {
    private static final ResourceLocation TEXTURE = BetterZ1.id("textures/entity/ace_sniper.png");

    public AceSniperRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(AbstractSkeleton skeleton) {
        return TEXTURE;
    }
}
