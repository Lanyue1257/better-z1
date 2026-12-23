package com.lanyue.tools.client.render;

import com.lanyue.tools.BetterZ1;
import com.lanyue.tools.entity.VillageGuard;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.UseAnim;

/**
 * 村庄守卫的渲染：村民比例的玩家骨架（VillageGuardModel）+ 身上的锁链甲 + 手持的剑 / 弓。
 */
public class VillageGuardRenderer extends LivingEntityRenderer<VillageGuard, VillageGuardModel> {
    private static final ResourceLocation TEXTURE = BetterZ1.id("textures/entity/village_guard.png");

    public VillageGuardRenderer(EntityRendererProvider.Context context) {
        super(context, new VillageGuardModel(context.bakeLayer(VillageGuardModel.LAYER)), 0.5F);
        // 身上的盔甲（锁链套）
        this.addLayer(new HumanoidArmorLayer<>(this,
                new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR)),
                new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR)),
                context.getModelManager()));
        // 手持的剑 / 弓
        this.addLayer(new ItemInHandLayer<>(this, context.getItemInHandRenderer()));
    }

    @Override
    public void render(VillageGuard entity, float entityYaw, float partialTicks, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight) {
        VillageGuardModel model = this.getModel();
        // 正在拉弓 → 原版弓手姿势；平时 → 原版持物姿势（挥剑由 attackAnim 自己叠上去）
        model.rightArmPose = entity.isUsingItem() && entity.getUseItem().getUseAnimation() == UseAnim.BOW
                ? VillageGuardModel.ArmPose.BOW_AND_ARROW
                : VillageGuardModel.ArmPose.ITEM;
        super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(VillageGuard entity) {
        return TEXTURE;
    }

    /** 顶部名字标签一律不画 */
    @Override
    protected void renderNameTag(VillageGuard entity, net.minecraft.network.chat.Component component,
                                 PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        // 空实现：任何情况下都不显示名字
    }
}
