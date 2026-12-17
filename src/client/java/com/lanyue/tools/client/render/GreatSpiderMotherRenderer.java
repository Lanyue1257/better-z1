package com.lanyue.tools.client.render;

import com.lanyue.tools.BetterZ1;
import com.lanyue.tools.entity.GreatSpiderMother;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.SpiderRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * 大蛛母渲染：和蛛母一样只有两件事——按变体挑贴图、整体放大，
 * 只是放大倍数从 1.5 变成 3（阴影半径 0.8 × 3 = 2.4，不然地上还是一圈小影子）。
 */
public class GreatSpiderMotherRenderer extends SpiderRenderer<GreatSpiderMother> {
    /** 原版蜘蛛的 3 倍 */
    private static final float BODY_SCALE = 3.0F;
    private static final float VANILLA_SPIDER_SHADOW_RADIUS = 0.8F;
    private static final ResourceLocation[] TEXTURES = {
            BetterZ1.id("textures/entity/small_spider.png"),
            BetterZ1.id("textures/entity/small_spider_red.png"),
            BetterZ1.id("textures/entity/small_spider_green.png"),
    };

    public GreatSpiderMotherRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = VANILLA_SPIDER_SHADOW_RADIUS * BODY_SCALE;
    }

    @Override
    protected void scale(GreatSpiderMother entity, PoseStack poseStack, float partialTick) {
        super.scale(entity, poseStack, partialTick);
        poseStack.scale(BODY_SCALE, BODY_SCALE, BODY_SCALE);
    }

    @Override
    public ResourceLocation getTextureLocation(GreatSpiderMother entity) {
        int variant = entity.getVariant();
        return TEXTURES[Math.floorMod(variant, TEXTURES.length)];
    }
}
