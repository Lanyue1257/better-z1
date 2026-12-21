package com.lanyue.tools.client.render;

import com.lanyue.tools.entity.ZombieKing;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/**
 * 僵王渲染：GeckoLib 骨骼模型 + 专属贴图。
 * 模型本体（脚底 y=0 到王冠尖角 y=30）共 30 像素高，× 1.6 ≈ 48 像素 = 3 格高。
 */
public class ZombieKingRenderer extends GeoEntityRenderer<ZombieKing> {
    /** 模型含王冠共 30 像素高，× 1.6 ≈ 48 像素 = 3 格 */
    private static final float MODEL_SCALE = 1.6F;

    public ZombieKingRenderer(EntityRendererProvider.Context context) {
        super(context, new ZombieKingModel());
        this.withScale(MODEL_SCALE);
        this.shadowRadius = 0.6F;
        this.addRenderLayer(new ZombieKingGlowLayer(this));
    }

    /** 回旋斩期间模型不可见，视觉上只剩那团黄色旋风 */
    @Override
    public void render(ZombieKing entity, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource bufferSource, int packedLight) {
        if (entity.isWhirling()) {
            return;
        }
        float fade = entity.deathFadeProgress(partialTick);
        if (fade <= 0.0F) {
            super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
            return;
        }
        // 淡出的同时缓缓往下沉一点，看起来像被地面吞掉
        poseStack.pushPose();
        poseStack.translate(0.0D, -0.55D * fade, 0.0D);
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
        poseStack.popPose();
    }

    /** 死亡淡出必须走半透明渲染层，否则 alpha 不生效 */
    @Override
    public RenderType getRenderType(ZombieKing animatable, ResourceLocation texture,
                                    MultiBufferSource bufferSource, float partialTick) {
        return RenderType.entityTranslucentCull(texture);
    }

    /** 尸体慢慢变透明 */
    @Override
    public software.bernie.geckolib.core.object.Color getRenderColor(ZombieKing animatable, float partialTick,
                                                                    int packedLight) {
        float fade = animatable.deathFadeProgress(partialTick);
        if (fade <= 0.0F) {
            return software.bernie.geckolib.core.object.Color.WHITE;
        }
        return software.bernie.geckolib.core.object.Color.ofRGBA(1.0F, 1.0F, 1.0F, 1.0F - fade);
    }
}
