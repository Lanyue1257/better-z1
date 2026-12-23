package com.lanyue.tools.entity;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.phys.AABB;

/**
 * 找"整个村庄"的范围。
 *
 * 原版没有现成的村庄对象可以查，所以用床（HOME 兴趣点）当指标：
 * 把附近所有床收集起来取平均点当村庄中心，最远的床到中心的距离加一点余量当村庄半径。
 *
 * 光有床不算数——玩家自建的小屋、模组结构（比如僵尸小屋）里也摆着床，
 * 只按床判定会把它们误当成村庄。所以还要在范围内真的找到村民，见 {@link #MIN_VILLAGERS}。
 */
public final class VillageLocator {

    /** 一个村庄的中心与半径 */
    public record Village(BlockPos center, int radius) {
    }

    /** 村庄半径的下限（格），防止只有一张床时范围太小 */
    private static final int MIN_RADIUS = 14;
    /** 收集床的数量上限，防止大村子把内存撑爆 */
    private static final int MAX_BEDS = 256;
    /** 范围内至少要有这么多村民，才承认这是村庄 */
    private static final int MIN_VILLAGERS = 2;

    /**
     * 找 {@code near} 附近的村庄。
     *
     * @param near       查询中心（一般是玩家或守卫脚下）
     * @param scanRadius 扫描床的半径
     * @return 没找到床、或者范围内村民不够就返回 empty，表示这儿不是村庄
     */
    public static Optional<Village> find(ServerLevel level, BlockPos near, int scanRadius) {
        return find(level, near, scanRadius, MIN_VILLAGERS);
    }

    /**
     * 同上，但可以自己指定"至少要几个村民才算村庄"。
     * 生成守卫时要求严格（≥{@link #MIN_VILLAGERS}），已经生成出来的守卫巡逻时宽松一点（≥1），
     * 免得村子被屠到只剩一个村民之后，守卫就站着不动了。
     */
    public static Optional<Village> find(ServerLevel level, BlockPos near, int scanRadius, int minVillagers) {
        PoiManager poiManager = level.getPoiManager();
        List<BlockPos> beds = new ArrayList<>();

        try (Stream<BlockPos> stream = poiManager.findAll(
                holder -> holder.is(PoiTypes.HOME),
                pos -> true,
                near,
                scanRadius,
                PoiManager.Occupancy.ANY)) {
            stream.limit(MAX_BEDS).forEach(beds::add);
        }

        if (beds.isEmpty()) {
            return Optional.empty();
        }

        long sumX = 0L;
        long sumY = 0L;
        long sumZ = 0L;
        for (BlockPos bed : beds) {
            sumX += bed.getX();
            sumY += bed.getY();
            sumZ += bed.getZ();
        }
        int count = beds.size();
        BlockPos center = BlockPos.containing(
                (double) sumX / count,
                (double) sumY / count,
                (double) sumZ / count);

        double farthestSqr = 0.0D;
        for (BlockPos bed : beds) {
            farthestSqr = Math.max(farthestSqr, bed.distSqr(center));
        }

        int radius = (int) Math.ceil(Math.sqrt(farthestSqr)) + 6;
        radius = Math.max(MIN_RADIUS, radius);

        // 有床不等于有村庄：僵尸小屋、玩家自建的小卧室都摆着床，但里面没有村民。
        // 必须在村庄范围里真的数到村民，才认这地方是村子。
        AABB box = new AABB(center).inflate(radius + 8, 24.0D, radius + 8);
        int villagers = level.getEntitiesOfClass(Villager.class, box).size();
        if (villagers < minVillagers) {
            return Optional.empty();
        }

        return Optional.of(new Village(center, radius));
    }

    private VillageLocator() {
    }
}
