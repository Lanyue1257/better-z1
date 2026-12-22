package com.lanyue.tools.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.SkeletonModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.monster.AbstractSkeleton;

/**
 * 流浪者的破布外衣层。
 * 渲染逻辑照抄原版 StrayClothingLayer（同一个外扩模型层、同一套动画同步），
 * 唯一区别是贴图可以换成各自的配色版本。
 */
public class StrayClothingTintLayer<T extends AbstractSkeleton> extends RenderLayer<T, SkeletonModel<T>> {
    private final SkeletonModel<T> model;
    private final ResourceLocation texture;

    public StrayClothingTintLayer(RenderLayerParent<T, SkeletonModel<T>> parent, EntityModelSet modelSet,
                                  ResourceLocation texture) {
        super(parent);
        this.model = new SkeletonModel<>(modelSet.bakeLayer(ModelLayers.STRAY_OUTER_LAYER));
        this.texture = texture;
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, T entity,
                       float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                       float netHeadYaw, float headPitch) {
        this.getParentModel().copyPropertiesTo(this.model);
        this.model.prepareMobModel(entity, limbSwing, limbSwingAmount, partialTick);
        this.model.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        VertexConsumer consumer = buffer.getBuffer(RenderType.entityCutoutNoCull(this.texture));
        this.model.renderToBuffer(poseStack, consumer, packedLight, OverlayTexture.NO_OVERLAY,
                1.0F, 1.0F, 1.0F, 1.0F);
    }
}
