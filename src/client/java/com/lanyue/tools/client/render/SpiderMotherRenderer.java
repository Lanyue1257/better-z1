package com.lanyue.tools.client.render;

import com.lanyue.tools.BetterZ1;
import com.lanyue.tools.entity.SpiderMother;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.SpiderRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * 蛛母渲染：模型、爬行姿势、腿部动画沿用原版蜘蛛，整体放大到 1.5 倍，
 * 三套配色和小蜘蛛共用同一组贴图（同一套色板，家族感更强）。
 *
 * <p>阴影半径是渲染器上写死的值（原版蜘蛛 0.8），放大模型的同时也要放大它，
 * 否则会出现"身体变大了、地上的影子还是原版蜘蛛那么大"。</p>
 */
public class SpiderMotherRenderer extends SpiderRenderer<SpiderMother> {
    /** 原版蜘蛛的 1.5 倍 */
    private static final float BODY_SCALE = 1.5F;
    private static final float VANILLA_SPIDER_SHADOW_RADIUS = 0.8F;
    private static final ResourceLocation[] TEXTURES = {
            BetterZ1.id("textures/entity/small_spider.png"),
            BetterZ1.id("textures/entity/small_spider_red.png"),
            BetterZ1.id("textures/entity/small_spider_green.png"),
    };

    public SpiderMotherRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = VANILLA_SPIDER_SHADOW_RADIUS * BODY_SCALE;
    }

    @Override
    protected void scale(SpiderMother entity, PoseStack poseStack, float partialTick) {
        super.scale(entity, poseStack, partialTick);
        poseStack.scale(BODY_SCALE, BODY_SCALE, BODY_SCALE);
    }

    @Override
    public ResourceLocation getTextureLocation(SpiderMother entity) {
        int variant = entity.getVariant();
        return TEXTURES[Math.floorMod(variant, TEXTURES.length)];
    }
}
