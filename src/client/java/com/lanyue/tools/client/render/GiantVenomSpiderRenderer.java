package com.lanyue.tools.client.render;

import com.lanyue.tools.BetterZ1;
import com.lanyue.tools.entity.GiantVenomSpider;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.SpiderRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * 巨毒蜘蛛渲染：模型、爬行姿势、腿部动画沿用原版蜘蛛，整体放大到 1.05 倍
 * （原版洞穴蜘蛛自己是 0.7 倍，1.5 倍洞穴蜘蛛 = 0.7 × 1.5 = 1.05）。
 *
 * <p>阴影半径同样是写死的 0.8，跟着缩放一起放大，避免"身子大了影子还是小蜘蛛"。</p>
 */
public class GiantVenomSpiderRenderer extends SpiderRenderer<GiantVenomSpider> {
    /** 原版洞穴蜘蛛 0.7 倍 × 1.5 */
    private static final float BODY_SCALE = 1.05F;
    private static final float VANILLA_SPIDER_SHADOW_RADIUS = 0.8F;
    private static final ResourceLocation TEXTURE = BetterZ1.id("textures/entity/giant_venom_spider.png");

    public GiantVenomSpiderRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = VANILLA_SPIDER_SHADOW_RADIUS * BODY_SCALE;
    }

    @Override
    protected void scale(GiantVenomSpider entity, PoseStack poseStack, float partialTick) {
        super.scale(entity, poseStack, partialTick);
        poseStack.scale(BODY_SCALE, BODY_SCALE, BODY_SCALE);
    }

    @Override
    public ResourceLocation getTextureLocation(GiantVenomSpider entity) {
        return TEXTURE;
    }
}
