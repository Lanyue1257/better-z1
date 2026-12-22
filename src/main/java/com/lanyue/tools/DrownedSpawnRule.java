package com.lanyue.tools;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Drowned;
import net.minecraft.world.level.ServerLevelAccessor;

/**
 * 直接复用原版溺尸的生成判定：
 * 必须泡在水里（放置类型 IN_WATER），并走原版 Drowned.checkDrownedSpawnRules
 * 那套「脚下是水 + 亮度够暗 + 原生刷怪规则」的判断。
 */
public final class DrownedSpawnRule {
    private DrownedSpawnRule() {
    }

    @SuppressWarnings("unchecked")
    public static boolean check(EntityType<? extends Drowned> type, ServerLevelAccessor level,
                               MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        return Drowned.checkDrownedSpawnRules((EntityType<Drowned>) type, level, spawnType, pos, random);
    }
}
