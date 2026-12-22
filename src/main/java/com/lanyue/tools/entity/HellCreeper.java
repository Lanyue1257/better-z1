package com.lanyue.tools.entity;

import com.lanyue.tools.CreeperBlastRules;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.SupportType;

/**
 * 地狱苦力怕：沿用原版苦力怕的全部行为（靠近膨胀、被打退膨胀、闪电充能、爆炸伤害与破坏），
 * 只把贴图换成红黑配色，并在爆炸之后于爆点周围点起火焰、把坑底烧成岩浆块。
 *
 * <p>原版 {@code Creeper#explodeCreeper()} 是 private，没法直接覆写，所以这里用
 * "tick 前后对比"的方式识别爆炸：tick 前还活着、tick 后死了、且膨胀值已经拉满，
 * 三个条件同时成立才认为是自爆（摔死、被打死、远距离自然消失都不会触发）。</p>
 */
public class HellCreeper extends Creeper {
    /** 火焰散布的水平半径 */
    private static final int FIRE_RADIUS = 3;
    /** 判定"确实自爆了"的膨胀阈值，原版爆炸时膨胀值会顶到 maxSwell 之上 */
    private static final float EXPLODED_SWELL = 0.99F;
    /** 坑底岩浆的半径 */
    private static final double MAGMA_RADIUS = 1.5D;

    public HellCreeper(EntityType<? extends HellCreeper> entityType, Level level) {
        super(entityType, level);
        this.xpReward *= 5;
    }

    @Override
    public void tick() {
        boolean aliveBefore = isAlive();
        double x = getX();
        double y = getY();
        double z = getZ();

        super.tick();

        if (level().isClientSide) {
            return;
        }

        if (aliveBefore && !isAlive() && getSwelling(1.0F) >= EXPLODED_SWELL) {
            if (CreeperBlastRules.leavesFire(level())) {
                igniteCrater(x, y, z);
            }
        }
    }

    /** 把爆点周围变成"火焰坑洞"：坑底铺岩浆块，坑边与坑内空地铺火 */
    private void igniteCrater(double centerX, double centerY, double centerZ) {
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

            // 坑底：把裸露的地表换成岩浆块，读起来才像"烧穿的坑"
            if (distance <= MAGMA_RADIUS && level.getBlockState(pos.above()).isAir()
                    && state.isFaceSturdy(level, pos, Direction.UP, SupportType.FULL)
                    && state.getFluidState().isEmpty()) {
                level.setBlockAndUpdate(pos, Blocks.MAGMA_BLOCK.defaultBlockState());
                continue;
            }

            // 火：越靠近爆点越密，外圈稀稀拉拉地烧几处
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
}

