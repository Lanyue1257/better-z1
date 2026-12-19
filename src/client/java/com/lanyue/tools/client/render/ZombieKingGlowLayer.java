package com.lanyue.tools.client.render;

import com.lanyue.tools.entity.ZombieKing;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

/**
 * 僵王发光层：用一张只有眼睛不透明的 glow 贴图，以 RenderType.eyes 全亮度渲染，
 * 让眼睛在黑暗里也发蓝光。
 */
public class ZombieKingGlowLayer extends GeoRenderLayer<ZombieKing> {
    private static final ResourceLocation GLOW =
            new ResourceLocation("better-z1", "textures/entity/zombie_king_glow.png");

    public ZombieKingGlowLayer(GeoRenderer<ZombieKing> renderer) {
        super(renderer);
    }

    @Override
    public void render(PoseStack poseStack, ZombieKing animatable, BakedGeoModel model,
                       RenderType renderType, MultiBufferSource bufferSource,
                       VertexConsumer buffer, float partialTick, int packedLight, int packedOverlay) {
        RenderType glowType = RenderType.eyes(GLOW);
        VertexConsumer glowBuffer = bufferSource.getBuffer(glowType);
        getRenderer().reRender(model, poseStack, bufferSource, animatable, glowType, glowBuffer,
                partialTick, packedLight, packedOverlay, 1F, 1F, 1F, 1F);
    }
}
