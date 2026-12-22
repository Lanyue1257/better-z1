package com.lanyue.tools.entity;

import com.lanyue.tools.ModEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * 天使末影人的光球：直线飞行，不带重力，命中扣 {@value #DAMAGE} 点伤害。
 *
 * <p>贴图是自制的径向发光球，渲染时走 emissive，所以暗处也亮。
 * 飞行途中有 END_ROD 拖尾，命中炸一圈 END_ROD + ENCHANT。</p>
 */
public class HolyOrb extends ThrowableProjectile {

    /** 命中伤害。保护 IV 全套挡 64%，满甲实吃 4.3 点（约 2.2 颗心） */
    public static final float DAMAGE = 12.0F;
    /** 飞行速度（格/tick）：1.2 时 10 格约 8 tick 到达 */
    public static final double SPEED = 1.2D;

    /**
     * 成型后、脱手前：球实体先出现在主人手心，一路跟着手推出去。
     * 这段期间不做碰撞、不受重力，只跟着主人走 —— 目的是让「凝聚成型」这件事
     * 在游戏里是真实可见的实体，而不是靠时间戳去对动画。
     */
    private boolean held;

    public void setHeld(boolean held) {
        this.held = held;
    }

    public HolyOrb(EntityType<? extends HolyOrb> type, Level level) {
        super(type, level);
    }

    public HolyOrb(Level level, LivingEntity shooter) {
        super(ModEntities.HOLY_ORB, shooter, level);
    }

    @Override
    protected void defineSynchedData() {
        // 无额外同步字段
    }

    @Override
    protected float getGravity() {
        return 0.0F;
    }

    /** 绝不打自己：出手点离身体很近，不排除 owner 会当场自爆 */
    @Override
    protected boolean canHitEntity(Entity target) {
        return target != this.getOwner() && super.canHitEntity(target);
    }

    @Override
    public void tick() {
        if (this.held) {
            // 粘在主人手心上：位置由主人每 tick 按动画手心曲线喂过来，
            // 不跑父类 tick，避免被方块/实体碰撞提前吃掉
            if (!this.level().isClientSide && this.getOwner() instanceof AngelEnderman angel) {
                double[] palm = angel.orbPalmPos();
                this.setPos(palm[0], palm[1], palm[2]);
            }
            return;
        }
        super.tick();
        if (this.level().isClientSide) {
            this.level().addParticle(ParticleTypes.END_ROD,
                    this.getX(), this.getY(), this.getZ(), 0.0D, 0.0D, 0.0D);
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        Entity hit = result.getEntity();
        Entity owner = this.getOwner();
        hit.hurt(this.damageSources().indirectMagic(this, owner), DAMAGE);
        if (hit instanceof LivingEntity living && owner instanceof LivingEntity ownerLiving) {
            living.setLastHurtByMob(ownerLiving);
        }
        this.burst();
        this.discard();
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (!this.level().isClientSide) {
            this.burst();
            this.discard();
        }
    }

    private void burst() {
        if (this.level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.END_ROD, this.getX(), this.getY(), this.getZ(),
                    26, 0.35D, 0.35D, 0.35D, 0.08D);
            server.sendParticles(ParticleTypes.ENCHANT, this.getX(), this.getY(), this.getZ(),
                    18, 0.45D, 0.45D, 0.45D, 0.05D);
            server.sendParticles(ParticleTypes.ELECTRIC_SPARK, this.getX(), this.getY(), this.getZ(),
                    10, 0.3D, 0.3D, 0.3D, 0.06D);
        }
    }
}
