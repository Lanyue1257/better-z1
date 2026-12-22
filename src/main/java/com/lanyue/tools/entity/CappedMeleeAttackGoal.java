package com.lanyue.tools.entity;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;

/**
 * 带"最远够到距离"上限的近战 AI。
 *
 * <p>原版 {@link MeleeAttackGoal#getAttackReachSqr} 是拿<b>碰撞箱宽度</b>算的：{@code (宽度 × 2)² + 目标宽度}。
 * 蛛母的碰撞箱按模型放大到了 2.1 宽、大蛛母到 4.2 宽，套进这个公式会算出 4.3 格和 <b>8.4 格</b>，
 * 于是它们站在老远的地方就开始撕咬——判定通过了，视觉上却根本没碰到人。</p>
 *
 * <p>这里给距离加上限，让"开咬的位置"重新回到前肢真正够得到的地方。</p>
 */
public class CappedMeleeAttackGoal extends MeleeAttackGoal {
    private final double maxReach;

    public CappedMeleeAttackGoal(PathfinderMob mob, double speedModifier,
                                 boolean followingTargetEvenIfNotSeen, double maxReach) {
        super(mob, speedModifier, followingTargetEvenIfNotSeen);
        this.maxReach = maxReach;
    }

    @Override
    protected double getAttackReachSqr(LivingEntity target) {
        double reach = Math.min(Math.sqrt(super.getAttackReachSqr(target)), maxReach);
        return reach * reach;
    }
}
