package com.lanyue.tools.entity;

import com.lanyue.tools.ModBlocks;
import com.lanyue.tools.ModEntities;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/**
 * 本模组自定义 TNT（核能TNT / 凋零TNT）被点燃后掉出来的实体基类。
 *
 * <p>直接继承原版的 PrimedTnt，物理、重力、水里浮动、引信滴答、倒计时闪烁全是原版行为，
 * 只把最后那一下爆炸换掉：原版 {@code PrimedTnt.explode()} 是 private、威力写死 4.0F 没法覆写，
 * 所以这里抢在引信还剩 1 tick 时自己引爆。</p>
 *
 * <p>子类只要覆写 {@link #renderBlock()} 和 {@link #explosionPower()} 就能换皮换威力。</p>
 */
public class NuclearPrimedTnt extends PrimedTnt {
    /** 核能TNT 的爆炸威力：原版 TNT 是 4.0 */
    public static final float EXPLOSION_POWER = 5.0F;

    protected LivingEntity igniteOwner;

    /** 供 {@link #prepare} 里的泛型子类设置 */
    protected void setIgniteOwner(LivingEntity owner) {
        this.igniteOwner = owner;
    }

    public NuclearPrimedTnt(EntityType<? extends NuclearPrimedTnt> type, Level level) {
        super(type, level);
    }

    /** 点燃时创建：位置、初速度、引信 80 tick 都照原版 TNT 实体的构造函数来 */
    public static NuclearPrimedTnt create(Level level, double x, double y, double z, LivingEntity owner) {
        return prepare(new NuclearPrimedTnt(ModEntities.NUCLEAR_TNT, level), level, x, y, z, owner);
    }

    /** 摆位置、给初速度、设引信——子类的 create 也复用这一段 */
    protected static <T extends NuclearPrimedTnt> T prepare(T tnt, Level level, double x, double y, double z,
                                                           LivingEntity owner) {
        tnt.setPos(x, y, z);
        double angle = level.random.nextDouble() * (Math.PI * 2.0D);
        tnt.setDeltaMovement(-Math.sin(angle) * 0.02D, 0.2F, -Math.cos(angle) * 0.02D);
        tnt.setFuse(80);
        tnt.xo = x;
        tnt.yo = y;
        tnt.zo = z;
        tnt.setIgniteOwner(owner);
        return tnt;
    }

    /** 渲染时用哪个方块的模型贴图 */
    protected Block renderBlock() {
        return ModBlocks.NUCLEAR_TNT;
    }

    /** 爆炸威力 */
    protected float explosionPower() {
        return EXPLOSION_POWER;
    }

    public Block getRenderBlock() {
        return renderBlock();
    }

    @Override
    public LivingEntity getOwner() {
        return this.igniteOwner;
    }

    @Override
    public void tick() {
        if (this.getFuse() <= 1) {
            // 原版会在引信归零后用写死的 4.0F 引爆，这里提前一 tick 接管
            this.discard();
            if (!this.level().isClientSide) {
                this.level().explode(
                        this,
                        this.getX(),
                        this.getY(0.0625D),
                        this.getZ(),
                        explosionPower(),
                        Level.ExplosionInteraction.TNT
                );
            }
            return;
        }
        super.tick();
    }
}
