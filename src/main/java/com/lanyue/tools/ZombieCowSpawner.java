package com.lanyue.tools;

import com.lanyue.tools.entity.ZombieCow;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;

/**
 * 杀牛变僵尸牛。
 * 规则：玩家亲手打死原版牛，攒够 KILLS_PER_SPAWN 只，就在玩家身后悄悄生成一只僵尸牛。
 *
 * 注意几个刻意排除的情况：
 * - 只认原版牛（EntityType.COW），僵尸牛自己不算，否则会自己喂自己无限刷
 * - 只认玩家击杀，摔死、烧死、被别的怪咬死都不计数
 * - 只有服务端会执行
 */
public final class ZombieCowSpawner {
    /** 杀 10 只牛生成 1 只僵尸牛 */
    private static final int KILLS_PER_SPAWN = 10;

    public static void register() {
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (!(entity.level() instanceof ServerLevel level)) {
                return;
            }
            if (entity.getType() != EntityType.COW) {
                return;
            }
            if (!(source.getEntity() instanceof ServerPlayer player)) {
                return;
            }

            CowKillData data = CowKillData.get(level);
            data.addKill();
            if (data.getKills() < KILLS_PER_SPAWN) {
                return;
            }
            data.reset();

            ZombieCow cow = ModEntities.ZOMBIE_COW.create(level);
            if (cow == null) {
                return;
            }

            // 玩家视线反方向 3~4.5 格，落在玩家身后
            Vec3 spot = findBehind(level, player);
            cow.moveTo(spot.x, spot.y, spot.z, level.random.nextFloat() * 360.0F, 0.0F);
            level.addFreshEntity(cow);

            // 背后一声低吼，提醒他回头
            level.playSound(null, spot.x, spot.y, spot.z,
                    SoundEvents.ZOMBIE_AMBIENT, SoundSource.HOSTILE,
                    0.9F, 0.75F);
        });
    }

    /**
     * 玩家身后的落点：先按视线反方向取一个坐标，
     * 再从玩家脚的高度上下找一格能站人的空位，避免生成在墙里或悬空。
     */
    private static Vec3 findBehind(ServerLevel level, ServerPlayer player) {
        Vec3 look = player.getLookAngle();
        double dist = 3.0D + level.random.nextDouble() * 1.5D;
        double bx = player.getX() - look.x * dist;
        double bz = player.getZ() - look.z * dist;

        BlockPos base = BlockPos.containing(bx, player.getY(), bz);
        for (int dy = 2; dy >= -4; dy--) {
            BlockPos c = base.offset(0, dy, 0);
            if (level.isEmptyBlock(c)
                    && level.isEmptyBlock(c.above())
                    && !level.isEmptyBlock(c.below())) {
                return new Vec3(c.getX() + 0.5D, c.getY(), c.getZ() + 0.5D);
            }
        }
        // 实在找不到落脚点，就贴着玩家脚边放，别丢到虚空里
        return new Vec3(bx, player.getY(), bz);
    }

    private ZombieCowSpawner() {
    }
}
