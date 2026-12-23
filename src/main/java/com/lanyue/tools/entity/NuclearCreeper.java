package com.lanyue.tools.entity;

import com.lanyue.tools.BetterZ1;
import com.lanyue.tools.CreeperBlastRules;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SupportType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * 核能苦力怕：行为逻辑沿用原版苦力怕（追踪、膨胀、被打退膨胀、闪电充能、被点燃），
 * 只是贴图换成黄绿荧光、血量 25，并且爆炸更狠：威力更大、坑更大，中心还会留下一团半径 5 格的中毒 I 毒雾。
 *
 * <p>原版 {@code Creeper#explodeCreeper()} 与 {@code explosionRadius} 都是 private，
 * 没办法直接改半径，所以在它自爆前的最后一两 tick 抢先自己炸：</p>
 *
 * <p>膨胀值 {@code getSwelling(1.0F)} 一旦到 1.0（约等于 swell 攒到 28，原版是 30 才炸），
 * 我们就用 {@link Level#explode} 按自己的威力炸一次，然后正常死亡（掉落照常走战利品表）。</p>
 */
public class NuclearCreeper extends Creeper {
    /** 爆炸威力：原版苦力怕是 3，这里放大到 4.5 */
    private static final float EXPLOSION_RADIUS = 4.5F;
    /** 抢先自爆的膨胀阈值：0.85 约等于 swell 攒到 24，离原版的 30 还有 6 tick，足够抢在前面 */
    private static final float PRE_EXPLODE_SWELL = 0.85F;
    /** 火焰散布的水平半径，比地狱苦力怕（3）大一圈 */
    private static final int FIRE_RADIUS = 4;
    /** 坑底岩浆的半径，比地狱苦力怕（1.5）大一圈 */
    private static final double MAGMA_RADIUS = 2.0D;
    /** 毒雾半径与持续时间（10 秒） */
    private static final double POISON_RADIUS = 5.0D;
    private static final int POISON_DURATION = 200;
    private static final int CLOUD_DURATION = 200;
    /** 毒雾粒子颜色：黄绿 */
    private static final int POISON_COLOR = 0x9BD12A;
    /** 自己自爆而死（不是玩家击杀）时，整份战利品都不发 */
    private boolean selfDestructed;

    public NuclearCreeper(EntityType<? extends NuclearCreeper> entityType, Level level) {
        super(entityType, level);
        this.xpReward = 50;
    }

    @Override
    protected void dropAllDeathLoot(net.minecraft.world.damagesource.DamageSource source) {
        if (this.selfDestructed) {
            return;
        }
        super.dropAllDeathLoot(source);
    }

    @Override
    public void tick() {
        double x = getX();
        double y = getY();
        double z = getZ();
        boolean aliveBefore = isAlive();

        // 服务端在它自爆前抢先接管：自己按 4.5 的威力炸，再挖坑、放毒雾，然后正常死亡
        if (!level().isClientSide && aliveBefore && getSwelling(1.0F) >= PRE_EXPLODE_SWELL) {
            nuclearBlast();
            return;
        }

        super.tick();

        // 兜底：万一没抢到（比如别的模组干预了膨胀），爆炸已经由原版完成，
        // 这里至少把坑洞和毒雾补上，保证效果不会"什么都没有"
        if (!level().isClientSide && aliveBefore && !isAlive()
                && getSwelling(1.0F) >= PRE_EXPLODE_SWELL) {
            if (CreeperBlastRules.leavesFire(level())) {
                scorchCrater(x, y, z);
            }
            if (CreeperBlastRules.leavesCloud(level())) {
                poisonCloud(x, y, z);
            }
        }
    }

    /** 自己炸一次：更大威力 + 更大的坑 + 半径 5 格的中毒 I */
    private void nuclearBlast() {
        // 自爆死亡不算玩家击杀：不给任何掉落
        this.selfDestructed = true;
        // 和原版苦力怕一样：引爆瞬间直接消失，不播倒地动画
        this.dead = true;
        Level level = level();
        double x = getX();
        double y = getY();
        double z = getZ();
        float power = isPowered() ? EXPLOSION_RADIUS * 2.0F : EXPLOSION_RADIUS;

        // 简单/普通只伤人不拆家，困难照旧
        level.explode(this, x, y, z, power, CreeperBlastRules.explosionInteraction(level));
        if (CreeperBlastRules.leavesFire(level)) {
            scorchCrater(x, y, z);
        }
        if (CreeperBlastRules.leavesCloud(level)) {
            poisonCloud(x, y, z);
        }
        BetterZ1.LOGGER.info("核能苦力怕在 {} 自爆，威力 {}", blockPosition(), power);

        // 不再走 kill()：kill 会播死亡动画（尸体侧倒），原版苦力怕是炸完直接消失
        this.discard();
    }

    /** 坑洞：坑底铺岩浆块，坑内和坑边点起火，范围比地狱苦力怕大一圈 */
    private void scorchCrater(double centerX, double centerY, double centerZ) {
        Level level = level();
        BlockPos origin = BlockPos.containing(centerX, centerY, centerZ);
        RandomSource random = getRandom();

        for (BlockPos pos : BlockPos.betweenClosed(
                origin.offset(-FIRE_RADIUS, -3, -FIRE_RADIUS),
                origin.offset(FIRE_RADIUS, 2, FIRE_RADIUS))) {
            double dx = pos.getX() + 0.5D - centerX;
            double dz = pos.getZ() + 0.5D - centerZ;
            double distance = Math.sqrt(dx * dx + dz * dz);
            if (distance > FIRE_RADIUS) {
                continue;
            }

            BlockState state = level.getBlockState(pos);

            if (distance <= MAGMA_RADIUS && level.getBlockState(pos.above()).isAir()
                    && state.isFaceSturdy(level, pos, Direction.UP, SupportType.FULL)
                    && state.getFluidState().isEmpty()) {
                level.setBlockAndUpdate(pos, Blocks.MAGMA_BLOCK.defaultBlockState());
                continue;
            }

            if (!state.isAir()) {
                continue;
            }
            float keepChance = (float) (1.0D - distance / (FIRE_RADIUS + 1.0D));
            if (random.nextFloat() > keepChance) {
                continue;
            }
            if (BaseFireBlock.canBePlacedAt(level, pos, Direction.UP)) {
                level.setBlockAndUpdate(pos, Blocks.FIRE.defaultBlockState());
            }
        }
    }

    /** 半径 5 格、持续 10 秒的毒雾：站在原地里的生物持续吃中毒 I */
    private void poisonCloud(double centerX, double centerY, double centerZ) {
        Level level = level();

        AreaEffectCloud cloud = new AreaEffectCloud(level, centerX, centerY, centerZ);
        cloud.setRadius((float) POISON_RADIUS);
        cloud.setDuration(CLOUD_DURATION);
        cloud.setWaitTime(10);
        cloud.setParticle(ParticleTypes.ENTITY_EFFECT);
        cloud.setFixedColor(POISON_COLOR);
        cloud.addEffect(new MobEffectInstance(MobEffects.POISON, POISON_DURATION, 0));
        level.addFreshEntity(cloud);

        // 爆点当场的目标立刻吃一发，不用等云的等待时间
        if (level instanceof ServerLevel) {
            AABB area = new AABB(centerX - POISON_RADIUS, centerY - POISON_RADIUS, centerZ - POISON_RADIUS,
                    centerX + POISON_RADIUS, centerY + POISON_RADIUS, centerZ + POISON_RADIUS);
            for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area)) {
                if (target == this) {
                    continue;
                }
                target.addEffect(new MobEffectInstance(MobEffects.POISON, POISON_DURATION, 0), this);
            }
        }
    }
}
