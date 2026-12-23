package com.lanyue.tools.entity;

import java.util.EnumSet;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.goal.Goal;

/**
 * 吃面包。
 *
 * 规则：
 * - 一饿（饱食度掉下来）或者身上有伤，就想吃
 * - 必须脱战：当前没有目标，而且距离上次挨打超过 {@link #OUT_OF_COMBAT_TICKS}（5 秒）
 * - 吃的时候站定，一片面包嚼 {@link #EAT_TICKS} tick（和原版面包进食时长一致），
 *   嚼完回血 + 补饱食度，然后面包立刻补满（无限面包）
 * - 吃到不饿且血满了就自动停；中途有怪来了立刻放下面包去打
 */
public class GuardEatGoal extends Goal {
    /** 一片面包要嚼多久（tick），原版面包 useDuration 是 32 */
    private static final int EAT_TICKS = 32;
    /** 脱战判定：离上次受伤至少 5 秒 */
    private static final long OUT_OF_COMBAT_TICKS = 100L;

    private final VillageGuard guard;

    /** 这一片已经嚼了多少 tick */
    private int eatTicks;

    public GuardEatGoal(VillageGuard guard) {
        this.guard = guard;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        return this.canEat();
    }

    @Override
    public boolean canContinueToUse() {
        return this.canEat();
    }

    private boolean canEat() {
        if (this.guard.getTarget() != null) {
            return false;
        }
        if (this.guard.ticksSinceHurt() < OUT_OF_COMBAT_TICKS) {
            return false;
        }
        return this.guard.isHungryOrHurt();
    }

    @Override
    public void start() {
        this.eatTicks = 0;
        this.guard.getNavigation().stop();
        this.guard.setEating(true);
    }

    @Override
    public void stop() {
        this.eatTicks = 0;
        this.guard.stopUsingItem();
        this.guard.setEating(false);
    }

    @Override
    public void tick() {
        // 站着吃，别边走边啃
        this.guard.getNavigation().stop();

        if (!this.guard.isUsingItem()) {
            this.guard.startUsingItem(InteractionHand.OFF_HAND);
        }

        ++this.eatTicks;
        if (this.eatTicks >= EAT_TICKS) {
            this.guard.stopUsingItem();
            this.guard.eatBread();
            this.eatTicks = 0;
        }
    }
}
