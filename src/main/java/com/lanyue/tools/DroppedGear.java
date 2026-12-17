package com.lanyue.tools;

import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * 怪物掉落装备时的"磨损"处理：统一把剩余耐久压在同一个低区间里。
 *
 * <p>原版掉落是满耐久掉的，直接被玩家拿去当新装备用，等于刷装备机。
 * 这里改成掉落时随机磨损，剩余耐久固定落在 {@link #MIN_REMAINING}~{@link #MAX_REMAINING} 点，
 * 不管是皮帽（55）、金剑（32）还是钻石头（363），掉的都是"还能用一阵、但撑不了太久"的状态。</p>
 */
public final class DroppedGear {
    /** 掉落物最少剩多少耐久 */
    private static final int MIN_REMAINING = 15;
    /** 掉落物最多剩多少耐久 */
    private static final int MAX_REMAINING = 40;

    private DroppedGear() {
    }

    /** 把一件装备磨到统一区间；不可损坏的物品原样返回。 */
    public static ItemStack worn(ItemStack stack, RandomSource random) {
        if (!stack.isDamageableItem()) {
            return stack;
        }
        int maxDamage = stack.getMaxDamage();
        int remaining = MIN_REMAINING + random.nextInt(MAX_REMAINING - MIN_REMAINING + 1);
        stack.setDamageValue(Math.max(0, maxDamage - Math.min(remaining, maxDamage - 1)));
        return stack;
    }

    /** 磨好之后丢在地上。 */
    public static void spawnWorn(LivingEntity entity, ItemStack stack) {
        entity.spawnAtLocation(worn(stack, entity.getRandom()));
    }
}
