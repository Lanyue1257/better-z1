package com.lanyue.tools;

import java.util.List;

import com.lanyue.tools.entity.VillageGuard;
import com.lanyue.tools.entity.VillageLocator;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

/**
 * 村民士兵的生成器：只在村庄里出现，而且铺满整个村子。
 *
 * 判据用"床"这一组兴趣点算出村庄的中心与半径（见 {@link VillageLocator}），
 * 然后在村庄圆盘里随机挑点、要求离已有守卫至少十几格，这样三只守卫会分散在村里
 * 不同的房子和路口，而不是挤在同一间屋前。
 *
 * 不放进原版刷怪表，所以荒野、洞穴、其他维度都不会冒出来，也不占生物群系刷新权重。
 */
public final class VillageGuardSpawner {
    /** 多久检查一次（tick），10 秒 */
    private static final int CHECK_INTERVAL = 200;
    /** 以玩家为中心扫床的半径 */
    private static final int VILLAGE_SCAN_RADIUS = 64;
    /** 一个村子最多几只守卫 */
    private static final int MAX_PER_VILLAGE = 3;
    /** 两只守卫之间希望隔开的最小距离（格），依次放宽 */
    private static final double[] SPREAD_STEPS = {16.0D, 12.0D, 8.0D, 5.0D};
    /** 每次挑点的尝试次数 */
    private static final int PLACE_ATTEMPTS = 48;

    public static void register() {
        ServerTickEvents.END_WORLD_TICK.register(VillageGuardSpawner::onWorldTick);
    }

    private static void onWorldTick(ServerLevel level) {
        if (level.dimension() != Level.OVERWORLD) {
            return;
        }
        if (level.getGameTime() % CHECK_INTERVAL != 0L) {
            return;
        }
        for (ServerPlayer player : level.players()) {
            trySpawnNearVillage(level, player);
        }
    }

    private static void trySpawnNearVillage(ServerLevel level, ServerPlayer player) {
        VillageLocator.Village village = VillageLocator
                .find(level, player.blockPosition(), VILLAGE_SCAN_RADIUS)
                .orElse(null);
        if (village == null) {
            return;
        }

        // 统计这个村子里的守卫。范围按村庄半径放宽一点，边缘巡逻的也算进来
        List<VillageGuard> existing = level.getEntitiesOfClass(
                VillageGuard.class,
                new AABB(village.center()).inflate(village.radius() + 8.0D));
        if (existing.size() >= MAX_PER_VILLAGE) {
            return;
        }

        BlockPos spot = findScatteredSpot(level, village, existing);
        if (spot == null) {
            return;
        }

        VillageGuard guard = ModEntities.VILLAGE_GUARD.create(level);
        if (guard == null) {
            return;
        }
        guard.moveTo(spot.getX() + 0.5D, spot.getY(), spot.getZ() + 0.5D,
                level.random.nextFloat() * 360.0F, 0.0F);

        // 弓手还是剑士，出生时定死，之后不再切换
        guard.setArcher(level.random.nextFloat() < 0.5F);
        guard.equipArmor();
        guard.equipLoadout();

        level.addFreshEntity(guard);
    }

    /**
     * 在村庄圆盘里找一个能站人、且离已有守卫足够远的点。
     * 先试大间距，放不下再逐步放宽，保证村小人少时也能补上。
     */
    private static BlockPos findScatteredSpot(ServerLevel level, VillageLocator.Village village,
                                               List<VillageGuard> existing) {
        for (double spread : SPREAD_STEPS) {
            for (int attempt = 0; attempt < PLACE_ATTEMPTS; attempt++) {
                BlockPos candidate = randomPointInVillage(level, village);
                if (candidate == null) {
                    continue;
                }
                if (tooCloseToGuard(candidate, existing, spread)) {
                    continue;
                }
                return candidate;
            }
        }
        return null;
    }

    /** 在圆盘内均匀取一点，并校验那里站得下人 */
    private static BlockPos randomPointInVillage(ServerLevel level, VillageLocator.Village village) {
        double angle = level.random.nextDouble() * Math.PI * 2.0D;
        // sqrt 让点在圆盘内均匀分布，不然会全挤在中心
        double distance = Math.sqrt(level.random.nextDouble()) * village.radius();
        int dx = (int) Math.round(Math.cos(angle) * distance);
        int dz = (int) Math.round(Math.sin(angle) * distance);
        int dy = level.random.nextInt(9) - 4;

        BlockPos candidate = village.center().offset(dx, dy, dz);
        return isStandable(level, candidate) ? candidate : null;
    }

    private static boolean tooCloseToGuard(BlockPos pos, List<VillageGuard> existing, double minDistance) {
        double minSqr = minDistance * minDistance;
        for (VillageGuard guard : existing) {
            if (guard.blockPosition().distSqr(pos) < minSqr) {
                return true;
            }
        }
        return false;
    }

    /** 脚下是实心方块、自身和头上一格都是空的 */
    private static boolean isStandable(ServerLevel level, BlockPos pos) {
        if (!level.isEmptyBlock(pos) || !level.isEmptyBlock(pos.above())) {
            return false;
        }
        BlockPos ground = pos.below();
        return !level.isEmptyBlock(ground) && level.getFluidState(ground).isEmpty();
    }

    private VillageGuardSpawner() {
    }
}
