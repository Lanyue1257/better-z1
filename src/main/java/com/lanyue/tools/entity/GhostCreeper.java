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
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SupportType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * 鬼怕：领主级的苦力怕变种（紫黑配色、紫光眼、血量 50）。
 *
 * <p>行为和原版苦力怕一致（追踪、膨胀、充能、被点燃），只是爆炸更狠：
 * 威力 6.0（原版 3.0、核能 4.5）、坑更大，爆完在原地留下半径 10 格的凋零 I 雾。</p>
 *
 * <p>原版 {@code Creeper#explodeCreeper()} 的威力和 {@code explosionRadius} 都是 private，
 * 所以照核能苦力怕的办法，在膨胀到 0.85 时抢先自己炸。</p>
 */
public class GhostCreeper extends Creeper {
    /** 爆炸威力：原版苦力怕 3.0，核能苦力怕 4.5，鬼怕 6.0 */
    private static final float EXPLOSION_RADIUS = 6.0F;
    /** 抢先自爆的膨胀阈值 */
    private static final float PRE_EXPLODE_SWELL = 0.85F;
    /** 火焰散布的水平半径 */
    private static final int FIRE_RADIUS = 6;
    /** 坑底岩浆的半径 */
    private static final double MAGMA_RADIUS = 3.0D;
    /** 凋零雾半径 10 格；凋零 I + 缓慢 II 各持续 20 秒，雾本身也滞留 20 秒 */
    private static final double WITHER_RADIUS = 10.0D;
    private static final int WITHER_DURATION = 400;
    private static final int SLOWNESS_AMPLIFIER = 1;
    private static final int CLOUD_DURATION = 400;
    /** 凋零雾粒子颜色：紫黑 */
    private static final int WITHER_COLOR = 0x5A2A86;
    private static final double MAX_HEALTH = 50.0D;
    /** 和僵尸领主、王牌狙击手一样，自然生成时再额外筛一次 */
    private static final float NATURAL_SPAWN_CHANCE = 0.5F;
    /** 自己自爆而死（不是玩家击杀）时，整份战利品都不发 */
    private boolean selfDestructed;

    public GhostCreeper(EntityType<? extends GhostCreeper> entityType, Level level) {
        super(entityType, level);
        this.xpReward = 100;
    }

    @Override
    protected void dropAllDeathLoot(net.minecraft.world.damagesource.DamageSource source) {
        if (this.selfDestructed) {
            return;
        }
        super.dropAllDeathLoot(source);
    }

    @Override
    public boolean checkSpawnRules(LevelAccessor level, MobSpawnType spawnType) {
        // 刷怪蛋、刷怪笼不受影响，只有自然生成才额外掷一次骰子
        if (spawnType == MobSpawnType.NATURAL
                && getRandom().nextFloat() >= NATURAL_SPAWN_CHANCE) {
            return false;
        }
        return super.checkSpawnRules(level, spawnType);
    }

    @Override
    public void tick() {
        double x = getX();
        double y = getY();
        double z = getZ();
        boolean aliveBefore = isAlive();

        if (!level().isClientSide && aliveBefore && getSwelling(1.0F) >= PRE_EXPLODE_SWELL) {
            ghostBlast();
            return;
        }

        super.tick();

        // 兜底：万一没抢到，原版已经炸完了，这里至少把坑和凋零雾补上
        if (!level().isClientSide && aliveBefore && !isAlive()
                && getSwelling(1.0F) >= PRE_EXPLODE_SWELL) {
            if (CreeperBlastRules.leavesFire(level())) {
                scorchCrater(x, y, z);
            }
            if (CreeperBlastRules.leavesCloud(level())) {
                witherCloud(x, y, z);
            }
        }
    }

    /** 自己炸一次：威力 6.0 + 大坑 + 半径 10 格凋零 I */
    private void ghostBlast() {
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
            witherCloud(x, y, z);
        }
        BetterZ1.LOGGER.info("鬼怕在 {} 自爆，威力 {}", blockPosition(), power);

        // 不再走 kill()：kill 会播死亡动画（尸体侧倒），原版苦力怕是炸完直接消失
        this.discard();
    }

    /** 坑洞：坑底铺岩浆块、坑内点火，比核能苦力怕再大一圈 */
    private void scorchCrater(double centerX, double centerY, double centerZ) {
        Level level = level();
        BlockPos origin = BlockPos.containing(centerX, centerY, centerZ);
        RandomSource random = getRandom();

        for (BlockPos pos : BlockPos.betweenClosed(
                origin.offset(-FIRE_RADIUS, -4, -FIRE_RADIUS),
                origin.offset(FIRE_RADIUS, 3, FIRE_RADIUS))) {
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

    /** 半径 10 格的凋零 I + 缓慢 II 雾，持续 20 秒 */
    private void witherCloud(double centerX, double centerY, double centerZ) {
        Level level = level();

        AreaEffectCloud cloud = new AreaEffectCloud(level, centerX, centerY, centerZ);
        cloud.setRadius((float) WITHER_RADIUS);
        cloud.setDuration(CLOUD_DURATION);
        cloud.setWaitTime(10);
        cloud.setParticle(ParticleTypes.ENTITY_EFFECT);
        cloud.setFixedColor(WITHER_COLOR);
        cloud.addEffect(new MobEffectInstance(MobEffects.WITHER, WITHER_DURATION, 0));
        cloud.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, WITHER_DURATION, SLOWNESS_AMPLIFIER));
        level.addFreshEntity(cloud);

        if (level instanceof ServerLevel) {
            AABB area = new AABB(
                    centerX - WITHER_RADIUS, centerY - WITHER_RADIUS, centerZ - WITHER_RADIUS,
                    centerX + WITHER_RADIUS, centerY + WITHER_RADIUS, centerZ + WITHER_RADIUS);
            for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area)) {
                if (target == this) {
                    continue;
                }
                target.addEffect(new MobEffectInstance(MobEffects.WITHER, WITHER_DURATION, 0), this);
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, WITHER_DURATION,
                        SLOWNESS_AMPLIFIER), this);
            }
        }
    }

    /** 血量上限，供注册属性时复用 */
    public static double maxHealth() {
        return MAX_HEALTH;
    }
}
