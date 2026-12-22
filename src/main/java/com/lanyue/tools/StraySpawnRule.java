package com.lanyue.tools;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Stray;
import net.minecraft.world.level.ServerLevelAccessor;

/**
 * 直接复用原版流浪者的生成判定：
 * 走 Stray.checkStraySpawnRules 那套「雪原 + 亮度够暗 + 原生刷怪规则」的判断。
 */
public final class StraySpawnRule {
    private StraySpawnRule() {
    }

    @SuppressWarnings("unchecked")
    public static boolean check(EntityType<? extends Stray> type, ServerLevelAccessor level,
                               MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        return Stray.checkStraySpawnRules((EntityType<Stray>) type, level, spawnType, pos, random);
    }
}
