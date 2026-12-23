package com.lanyue.tools.entity;

import java.util.EnumSet;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;

/**
 * 巡逻村庄。
 *
 * 思路照 Guard Villagers：守卫不站桩，也不像村民那样逛街逛到村外去，
 * 而是以村子（用床当锚点）为中心，在半径内挑一个落脚点走过去，到了站一会儿再换下一个点。
 *
 * 只在没打架的时候巡逻；打起来就交给近战/拉弓的 Goal，打完冷却一下再继续走。
 */
public class GuardPatrolGoal extends Goal {
    /** 找村子的扫描半径（格） */
    private static final int VILLAGE_RADIUS = 40;
    /** 巡逻点离村庄中心的最大半径（格）；真实半径取村庄半径和这个值的较小者 */
    private static final int PATROL_RADIUS = 20;
    /** 到达后原地站多久（tick） */
    private static final int STAY_MIN = 40;
    private static final int STAY_MAX = 110;
    /** 一趟最多走多久（tick），防止卡在墙角死磕 */
    private static final int WALK_TIMEOUT = 400;
    /** 两个巡逻点之间的冷却（tick） */
    private static final int COOLDOWN = 60;

    private final VillageGuard guard;
    private final double speed;

    private BlockPos waypoint;
    private int stayTicks;
    private int ticks;

    public GuardPatrolGoal(VillageGuard guard, double speed) {
        this.guard = guard;
        this.speed = speed;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        // 有敌人优先打架
        if (this.guard.getTarget() != null) {
            return false;
        }
        // 低频率触发，别每 tick 都去查 POI
        if (this.guard.getRandom().nextInt(30) != 0) {
            return false;
        }
        return this.pickWaypoint();
    }

    @Override
    public void start() {
        this.ticks = 0;
        this.stayTicks = 0;
        this.guard.getNavigation().moveTo(
                this.waypoint.getX() + 0.5D, this.waypoint.getY(), this.waypoint.getZ() + 0.5D, this.speed);
    }

    @Override
    public boolean canContinueToUse() {
        if (this.guard.getTarget() != null) {
            return false;
        }
        return this.ticks < WALK_TIMEOUT;
    }

    @Override
    public void tick() {
        this.ticks++;

        // 走到了：原地站岗一小会儿，站满就走完这趟
        if (this.guard.getNavigation().isDone()) {
            if (this.stayTicks == 0) {
                this.stayTicks = STAY_MIN + this.guard.getRandom().nextInt(STAY_MAX - STAY_MIN + 1);
            }
            this.stayTicks--;
            if (this.stayTicks <= 0) {
                this.ticks = WALK_TIMEOUT;
            }
        }
    }

    @Override
    public void stop() {
        this.guard.getNavigation().stop();
        this.waypoint = null;
        this.guard.getLookControl().setLookAt(
                this.guard.getX() + this.guard.getRandom().nextInt(21) - 10.0D,
                this.guard.getY() + this.guard.getRandom().nextInt(11) - 5.0D,
                this.guard.getZ() + this.guard.getRandom().nextInt(21) - 10.0D);
    }

    /** 以整个村庄的中心为锚点，在村里均匀挑一个能站人的点 */
    private boolean pickWaypoint() {
        if (!(this.guard.level() instanceof ServerLevel level)) {
            return false;
        }
        // 巡逻放宽到"至少 1 个村民"：村子被屠了大半也别让守卫傻站着
        VillageLocator.Village village = VillageLocator
                .find(level, this.guard.blockPosition(), VILLAGE_RADIUS, 1)
                .orElse(null);
        if (village == null) {
            return false; // 附近没有村子，不巡逻
        }

        int radius = Math.min(village.radius(), PATROL_RADIUS);
        for (int attempt = 0; attempt < 20; attempt++) {
            double angle = this.guard.getRandom().nextDouble() * Math.PI * 2.0D;
            double distance = Math.sqrt(this.guard.getRandom().nextDouble()) * radius;
            int dx = (int) Math.round(Math.cos(angle) * distance);
            int dz = (int) Math.round(Math.sin(angle) * distance);
            int dy = this.guard.getRandom().nextInt(9) - 4;

            BlockPos candidate = village.center().offset(dx, dy, dz);
            if (!level.isEmptyBlock(candidate) || !level.isEmptyBlock(candidate.above())) {
                continue;
            }
            BlockPos ground = candidate.below();
            if (level.isEmptyBlock(ground) || !level.getFluidState(ground).isEmpty()) {
                continue;
            }
            // 别挑太远的点，走路时间会拖得很长
            if (this.guard.blockPosition().distSqr(candidate) > 34.0D * 34.0D) {
                continue;
            }
            this.waypoint = candidate;
            return true;
        }
        return false;
    }
}
