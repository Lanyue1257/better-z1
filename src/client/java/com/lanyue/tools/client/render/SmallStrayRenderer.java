package com.lanyue.tools.client.render;

import com.lanyue.tools.BetterZ1;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.SkeletonModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;

/**
 * 小流浪者渲染：整体缩到一半，再把头绕脖子放大，做出"头大身子小"的幼体比例。
 *
 * <p>缩放流程与小骷髅完全一致（三遍画法：藏头画身体 → 单独放大画头 → 单独放大画头盔），
 * 只是本体和破布外衣换成小流浪者自己的冰色贴图。</p>
 */
public class SmallStrayRenderer extends StrayDeadlyRenderer {
    private static final ResourceLocation TEXTURE = BetterZ1.id("textures/entity/small_stray.png");
    private static final ResourceLocation CLOTH = BetterZ1.id("textures/entity/small_stray_cloth.png");

    /** 整体缩小倍数（和原版小僵尸一致） */
    private static final float BODY_SCALE = 0.5F;
    /** 原版 HumanoidMobRenderer 自带的 0.9375 缩放 */
    private static final float BASE_SCALE = 0.9375F;
    /** 原版 render 里把模型压到脚着地的位移 */
    private static final float MODEL_OFFSET_Y = 1.501F;
    /** 头部放大倍数（绕脖子，也就是模型原点） */
    private static final float HEAD_SCALE = 1.7F;

    /** 只用来单独画放大的头盔，几何取自骷髅的护甲模型，比玩家模型更贴合骨骼 */
    private final HumanoidModel<AbstractSkeleton> helmetModel;

    public SmallStrayRenderer(EntityRendererProvider.Context context) {
        super(context, TEXTURE, CLOTH);
        this.helmetModel = new HumanoidModel<>(context.bakeLayer(ModelLayers.SKELETON_OUTER_ARMOR));
    }

    @Override
    protected void scale(AbstractSkeleton entity, PoseStack poseStack, float partialTick) {
        super.scale(entity, poseStack, partialTick);
        poseStack.scale(BODY_SCALE, BODY_SCALE, BODY_SCALE);
    }

    @Override
    public void render(AbstractSkeleton entity, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource bufferSource, int packedLight) {
        SkeletonModel<AbstractSkeleton> model = this.getModel();

        boolean headWasVisible = model.head.visible;
        boolean hatWasVisible = model.hat.visible;

        // 第一遍：藏头，身体按半尺寸正常走原版流程（护甲层、手持物也走这一遍）
        model.head.visible = false;
        model.hat.visible = false;
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);

        // 第二遍：只留头，复刻原版变换后绕脖子放大画一次
        model.head.visible = headWasVisible;
        model.hat.visible = hatWasVisible;
        model.body.visible = false;
        model.rightArm.visible = false;
        model.leftArm.visible = false;
        model.rightLeg.visible = false;
        model.leftLeg.visible = false;

        this.applyHeadTransform(entity, partialTick, poseStack);
        VertexConsumer vertexConsumer = bufferSource.getBuffer(
                RenderType.entityCutoutNoCull(this.getTextureLocation(entity)));
        model.renderToBuffer(poseStack, vertexConsumer, packedLight,
                getOverlayCoords(entity, this.getWhiteOverlayProgress(entity, partialTick)),
                1.0F, 1.0F, 1.0F, 1.0F);
        poseStack.popPose();

        // 第三遍：头盔跟着头一起放大，不然头骨会把半尺寸的头盔整个包住
        this.renderScaledHelmet(entity, partialTick, poseStack, bufferSource, packedLight);

        // 复原，免得这一帧的状态留到下一次渲染
        model.body.visible = true;
        model.rightArm.visible = true;
        model.leftArm.visible = true;
        model.rightLeg.visible = true;
        model.leftLeg.visible = true;
    }

    /**
     * 压入和头完全相同的变换：原版 setupRotations + 三段 + 绕脖子放大。调用方负责 popPose。
     *
     * <p>setupRotations 不能漏：模型自身只存"相对身体"的偏航角，身体朝向全靠它转；
     * 漏掉就会变成"身体转了、头朝世界正北"，看上去就是头歪向侧面或后方。</p>
     */
    private void applyHeadTransform(AbstractSkeleton entity, float partialTick, PoseStack poseStack) {
        poseStack.pushPose();
        float bob = this.getBob(entity, partialTick);
        float bodyRot = Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot);
        this.setupRotations(entity, poseStack, bob, bodyRot, partialTick);
        poseStack.scale(-1.0F, -1.0F, 1.0F);
        float body = BASE_SCALE * BODY_SCALE;
        poseStack.scale(body, body, body);
        poseStack.translate(0.0F, -MODEL_OFFSET_Y, 0.0F);
        poseStack.scale(HEAD_SCALE, HEAD_SCALE, HEAD_SCALE);
    }

    private void renderScaledHelmet(AbstractSkeleton entity, float partialTick, PoseStack poseStack,
                                    MultiBufferSource bufferSource, int packedLight) {
        ItemStack helmet = entity.getItemBySlot(EquipmentSlot.HEAD);
        if (helmet.isEmpty() || !(helmet.getItem() instanceof ArmorItem armorItem)) {
            return;
        }
        ResourceLocation texture = new ResourceLocation("minecraft",
                "textures/models/armor/" + armorItem.getMaterial().getName() + "_layer_1.png");

        // 把主模型的头部旋转/姿势复制过来，只留头部件可见
        this.getModel().copyPropertiesTo(this.helmetModel);
        this.helmetModel.setAllVisible(false);
        this.helmetModel.head.visible = true;
        this.helmetModel.hat.visible = true;

        this.applyHeadTransform(entity, partialTick, poseStack);
        VertexConsumer vertexConsumer = bufferSource.getBuffer(RenderType.armorCutoutNoCull(texture));
        this.helmetModel.renderToBuffer(poseStack, vertexConsumer, packedLight,
                getOverlayCoords(entity, this.getWhiteOverlayProgress(entity, partialTick)),
                1.0F, 1.0F, 1.0F, 1.0F);
        poseStack.popPose();
    }
}
