package com.lanyue.tools.client.render;

import com.lanyue.tools.BetterZ1;
import com.lanyue.tools.entity.SmallSpider;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.SpiderRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * 小蜘蛛渲染：模型、爬行姿势、腿部动画全部沿用原版蜘蛛，只做两件事——
 * 整体缩到三分之一（命中箱也同步缩了，视觉和碰撞才对得上），
 * 以及按实体的变体换一张贴图。
 *
 * <p>缩放放在 {@code scale()} 里是安全的：原版在 scale 之后才做 translate(0,-1.501,0)，
 * 这段位移会跟着缩放一起缩，脚底依然贴着地面，不会浮空也不会陷进方块。</p>
 *
 * <p>原版蜘蛛自带一层发光红眼，这里直接继承下来，三套配色都有夜里的红眼，辨识度更好。</p>
 */
public class SmallSpiderRenderer extends SpiderRenderer<SmallSpider> {
    /** 原版蜘蛛的三分之一 */
    private static final float BODY_SCALE = 1.0F / 3.0F;
    /** 原版蜘蛛渲染器写死的阴影半径是 0.8，这里同样缩到三分之一，影子才跟身体一起小 */
    private static final float VANILLA_SPIDER_SHADOW_RADIUS = 0.8F;
    private static final ResourceLocation[] TEXTURES = {
            BetterZ1.id("textures/entity/small_spider.png"),
            BetterZ1.id("textures/entity/small_spider_red.png"),
            BetterZ1.id("textures/entity/small_spider_green.png"),
    };

    public SmallSpiderRenderer(EntityRendererProvider.Context context) {
        super(context);
        // 阴影半径是渲染器上的固定值（跟碰撞箱无关），光缩模型不缩它，地上就会留一圈大影子
        this.shadowRadius = VANILLA_SPIDER_SHADOW_RADIUS * BODY_SCALE;
    }

    @Override
    protected void scale(SmallSpider entity, PoseStack poseStack, float partialTick) {
        super.scale(entity, poseStack, partialTick);
        poseStack.scale(BODY_SCALE, BODY_SCALE, BODY_SCALE);
    }

    @Override
    public ResourceLocation getTextureLocation(SmallSpider entity) {
        int variant = entity.getVariant();
        return TEXTURES[Math.floorMod(variant, TEXTURES.length)];
    }
}
