package com.lanyue.tools.entity;

import com.lanyue.tools.ModBlocks;
import com.lanyue.tools.ModEntities;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/**
 * 凋零TNT 点燃后飞出来的实体：就是核能TNT 实体的皮换成凋零TNT，威力翻倍（10.0，核能是 5.0）。
 * 没有额外的毒雾/凋零效果，纯粹是炸得更狠。
 */
public class WitherPrimedTnt extends NuclearPrimedTnt {
    /** 威力是核能TNT 的两倍 */
    public static final float EXPLOSION_POWER = NuclearPrimedTnt.EXPLOSION_POWER * 2.0F;

    public WitherPrimedTnt(EntityType<? extends WitherPrimedTnt> type, Level level) {
        super(type, level);
    }

    public static WitherPrimedTnt create(Level level, double x, double y, double z, LivingEntity owner) {
        return prepare(new WitherPrimedTnt(ModEntities.WITHER_TNT, level), level, x, y, z, owner);
    }

    @Override
    protected Block renderBlock() {
        return ModBlocks.WITHER_TNT;
    }

    @Override
    protected float explosionPower() {
        return EXPLOSION_POWER;
    }
}
