package com.lanyue.tools.client.render;

import com.lanyue.tools.BetterZ1;
import com.lanyue.tools.entity.VillageGuard;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * 村庄守卫的模型。
 *
 * 骨架仍然是 HumanoidModel（所以挥剑、拉弓、走路全是原版人形动作，不用写动画），
 * 但每个部件的比例改成村民那一套，这样看起来才是村民而不是"穿绿衣服的玩家"：
 *
 * - 头 8×10×8（玩家是 8×8×8），往上抬 1 格，村民的头更大更方
 * - 大鼻子是独立方块 2×4×2，往前凸 4 格
 * - 身体 8×12×4，不加膨胀，顶面与头底严丝合缝
 * - 手臂 4×12×4，肩点下移到 y=2，微微塌肩
 * - 腿 4×12×4，左右各偏 1.9，两条腿并拢（村民站姿）
 *
 * 贴图 128×128，UV 布局就是下面这些 texOffs，画皮肤的时候要严格按它来。
 * 思路参考 Guard Villagers 的 GuardModel。
 */
public class VillageGuardModel extends HumanoidModel<VillageGuard> {
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(BetterZ1.id("village_guard"), "main");

    /** 追击时举武器的手臂角度（高位斜举） */
    private static final float RAISED_ARM_ANGLE = -1.8F;
    /** 劈砍到底时的角度：从举剑位置往下甩到身前 */
    private static final float SWING_DOWN_ANGLE = -0.15F;
    /** 吃东西时左臂抬起的手臂角度 */
    private static final float EATING_ARM_ANGLE = -1.45F;

    public final ModelPart nose;

    public VillageGuardModel(ModelPart root) {
        super(root);
        this.nose = this.head.getChild("nose");
        // 帽子层用不上（帽子直接画在头的贴图上），关掉免得它盖住头顶
        this.hat.visible = false;
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
        PartDefinition root = mesh.getRoot();

        // 身体：贴身长袍（texOffs 52,50 → 占 x52..76, y50..66）
        // 不加膨胀：膨胀会把身体顶面顶到 -0.25，和头底(0)之间留出一道空缝
        PartDefinition body = root.addOrReplaceChild("body",
                CubeListBuilder.create().texOffs(52, 50)
                        .addBox(-4.0F, 0.0F, -2.0F, 8, 12, 4),
                PartPose.offset(0.0F, 0.0F, 0.0F));

        // 头：村民的大头（texOffs 49,99 → 占 x49..81, y99..117）
        // 轴心放在头底（pivot y=0，盒子 y 从 -10 到 0），转头时底面才不会从身体顶上翘起来露缝。
        // 之前写 offset(0,1,0) + 盒子 -11..-1，世界位置虽然一样，但旋转中心高了一格，一低头就裂一条缝。
        PartDefinition head = root.addOrReplaceChild("head",
                CubeListBuilder.create().texOffs(49, 99)
                        .addBox(-4.0F, -10.0F, -4.0F, 8, 10, 8),
                PartPose.offset(0.0F, 0.0F, 0.0F));

        // 大鼻子（texOffs 54,0 → 占 x54..62, y0..6），抬到脸的中下部，别掉到下巴外面
        // 头的轴心下移了一格，这里的 -2 是补回来的，鼻子世界坐标仍是 y -3..1
        head.addOrReplaceChild("nose",
                CubeListBuilder.create().texOffs(54, 0)
                        .addBox(-1.0F, -1.0F, -2.0F, 2, 4, 2),
                PartPose.offset(0.0F, -2.0F, -4.0F));

        // 右臂（texOffs 32,75 → 占 x32..48, y75..91）
        PartDefinition rightArm = root.addOrReplaceChild("right_arm",
                CubeListBuilder.create().texOffs(32, 75).mirror()
                        .addBox(-3.0F, -2.0F, -2.0F, 4, 12, 4),
                PartPose.offset(-5.0F, 2.0F, 0.0F));

        // 左臂（texOffs 33,48 → 占 x33..49, y48..64）
        PartDefinition leftArm = root.addOrReplaceChild("left_arm",
                CubeListBuilder.create().texOffs(33, 48)
                        .addBox(-1.0F, -2.0F, -2.0F, 4, 12, 4),
                PartPose.offset(5.0F, 2.0F, 0.0F));

        // 右腿（texOffs 16,48 → 占 x16..32, y48..60）
        root.addOrReplaceChild("right_leg",
                CubeListBuilder.create().texOffs(16, 48).mirror()
                        .addBox(-2.0F, 0.0F, -2.0F, 4, 12, 4),
                PartPose.offset(-1.9F, 12.0F, 0.0F));

        // 左腿（texOffs 16,28 → 占 x16..32, y28..40）
        root.addOrReplaceChild("left_leg",
                CubeListBuilder.create().texOffs(16, 28)
                        .addBox(-2.0F, 0.0F, -2.0F, 4, 12, 4),
                PartPose.offset(1.9F, 12.0F, 0.0F));

        // 背后的箭袋已移除

        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public void setupAnim(VillageGuard entity, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {
        super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);

        // 举剑 / 劈砍：右手持剑追击时把手臂举高；挥砍那几 tick 自己算角度，
        // 从举剑位置一路甩到身前。原版生物的挥臂只有 6 tick 且方向是往上抬，
        // 在举剑的基础上再抬会翻到背后，所以完全不用它。
        boolean swordOut = entity.isAggressive()
                && !entity.holdingBow()
                && !entity.getMainHandItem().isEmpty();
        if (swordOut) {
            int swingLeft = entity.swingProgress();
            if (swingLeft > 0) {
                // 0 → 1 的进度，sin 成 0→1→0，手臂跟着劈出去再收回来
                float progress = 1.0F - (float) swingLeft / (float) VillageGuard.SWING_TICKS;
                float arc = Mth.sin(progress * Mth.PI);
                this.rightArm.xRot = RAISED_ARM_ANGLE + (SWING_DOWN_ANGLE - RAISED_ARM_ANGLE) * arc;
            } else {
                this.rightArm.xRot = RAISED_ARM_ANGLE;
            }
            this.rightArm.yRot = 0.0F;
        }

        // 吃面包：副手（左臂）抬到嘴边，脑袋轻轻低下去
        if (entity.isEating()) {
            this.leftArm.xRot = EATING_ARM_ANGLE;
            this.leftArm.yRot = 0.35F;
            this.leftArm.zRot = 0.0F;
            this.head.xRot = Math.min(this.head.xRot, 0.3F);
            this.head.yRot = 0.0F;
        }
    }
}
