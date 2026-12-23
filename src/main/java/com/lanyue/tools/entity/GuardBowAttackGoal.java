package com.lanyue.tools.entity;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.RangedAttackMob;

/**
 * 守卫的拉弓 AI。
 *
 * 和原版骷髅的区别：这里是真的"用"弓（startUsingItem），所以拉弓那一下手臂会越拉越开，
 * 拉满 {@link #DRAW_TICKS} 之后才放箭，放完有 {@link #SHOOT_INTERVAL} 的间隔再重新拉。
 *
 * 只负责 6 格以外的目标，6 格以内交给近战的 MeleeAttackGoal。
 */
public class GuardBowAttackGoal<T extends PathfinderMob & RangedAttackMob> extends Goal {
    /** 拉满弓需要的 tick，原版弓满弦是 20 */
    private static final int DRAW_TICKS = 20;
    /** 放箭后的间隔，这段时间不会重新拉弦 */
    private static final int SHOOT_INTERVAL = 5;
    /** 目标进到这个距离以内就不射了（默认值） */
    private static final double DEFAULT_MIN_RANGE = 6.0D;

    private final T mob;
    private final double speedModifier;
    private final double maxRange;
    private final double minRange;

    /** 刚射完的冷却 */
    private int cooldownTicks;

    public GuardBowAttackGoal(T mob, double speedModifier, double maxRange) {
        this(mob, speedModifier, maxRange, DEFAULT_MIN_RANGE);
    }

    /**
     * @param minRange 目标近于这个距离就不射。专职弓手传很小的值，站桩对射不换武器
     */
    public GuardBowAttackGoal(T mob, double speedModifier, double maxRange, double minRange) {
        this.mob = mob;
        this.speedModifier = speedModifier;
        this.maxRange = maxRange;
        this.minRange = minRange;
        this.setFlags(java.util.EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        return canKeepShooting();
    }

    @Override
    public boolean canContinueToUse() {
        return canKeepShooting();
    }

    private boolean canKeepShooting() {
        LivingEntity target = this.mob.getTarget();
        if (target == null || !target.isAlive()) {
            return false;
        }
        double distSqr = this.mob.distanceToSqr(target);
        // 贴身太近不射，避免箭从脚下穿过去
        if (distSqr < this.minRange * this.minRange) {
            return false;
        }
        // 超出射程也要继续这个 Goal：tick 里会先走过去。
        // 以前这里直接返回 false，目标一过 12 格弓手就既不能射也不动，原地发呆。
        if (distSqr > this.maxRange * this.maxRange) {
            return true;
        }
        // 射程内不再要求视线：挨打被击退、目标在墙后晃一下都会让视线短暂断开，
        // 一断就停会打断拉弓、重新从 0 开始数 20 tick，看起来就是"被打了一下就不射了"。
        return true;
    }

    @Override
    public void start() {
        // 武器在出生时就定好了，这里不再换手
        this.cooldownTicks = 0;
        // 进战斗姿态，走动时不会把手垂下来
        if (this.mob instanceof VillageGuard guard) {
            guard.setAggressive(true);
        }
    }

    @Override
    public void stop() {
        this.mob.stopUsingItem();
        this.cooldownTicks = 0;
        if (this.mob instanceof VillageGuard guard) {
            guard.setAggressive(false);
        }
    }

    @Override
    public void tick() {
        LivingEntity target = this.mob.getTarget();
        if (target == null) {
            return;
        }
        // 头一直跟着目标，射出去的箭才不会歪
        this.mob.getLookControl().setLookAt(target, 30.0F, 30.0F);

        // 距离不够就先走近一点
        double distSqr = this.mob.distanceToSqr(target);
        if (distSqr > this.maxRange * this.maxRange) {
            this.mob.getNavigation().moveTo(target, this.speedModifier);
            return;
        }
        // 到位了，站定拉弓
        this.mob.getNavigation().stop();

        if (this.cooldownTicks > 0) {
            --this.cooldownTicks;
            return;
        }

        // 用实体自己记的"已经拉了多久"，而不是另起一个计数器。
        // 自己计数会在 startUsingItem 还没真正生效时就开始加，导致第一箭一秒不拉就飞出去。
        if (this.mob.isUsingItem()) {
            if (this.mob.getTicksUsingItem() >= DRAW_TICKS) {
                this.mob.releaseUsingItem();
                this.mob.performRangedAttack(target, 1.0F);
                this.cooldownTicks = SHOOT_INTERVAL;
            }
        } else {
            this.mob.startUsingItem(InteractionHand.MAIN_HAND);
        }
    }
}

