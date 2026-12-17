package com.lanyue.tools.block;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.TntBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;

/**
 * 本模组自定义 TNT 方块的通用实现（核能TNT、凋零TNT 都用它）。
 *
 * <p>点燃逻辑和原版 TNT 完全一样：红石信号、打火石、火焰弹、燃烧的箭、被别的爆炸波及，
 * 五种入口全部接管，掉出来的是构造时传进来的那个自定义实体（换皮 + 自定义威力），
 * 而不是原版那个白色的 PrimedTnt。</p>
 */
public class PoweredTntBlock extends TntBlock {
    /** 点燃时怎么造实体，由方块自己决定 */
    @FunctionalInterface
    public interface Spawner {
        PrimedTnt create(Level level, double x, double y, double z, LivingEntity igniter);
    }

    private final Spawner spawner;

    public PoweredTntBlock(Properties properties, Spawner spawner) {
        super(properties);
        this.spawner = spawner;
    }

    private void prime(Level level, BlockPos pos, LivingEntity igniter) {
        if (level.isClientSide) {
            return;
        }
        PrimedTnt tnt = spawner.create(level,
                (double) pos.getX() + 0.5D,
                (double) pos.getY(),
                (double) pos.getZ() + 0.5D,
                igniter);
        level.addFreshEntity(tnt);
        level.playSound(null, tnt.getX(), tnt.getY(), tnt.getZ(),
                SoundEvents.TNT_PRIMED, SoundSource.BLOCKS, 1.0F, 1.0F);
        level.gameEvent(igniter, GameEvent.PRIME_FUSE, pos);
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        if (oldState.is(this)) {
            return;
        }
        if (level.hasNeighborSignal(pos)) {
            prime(level, pos, null);
            level.removeBlock(pos, false);
        }
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbor,
                                BlockPos neighborPos, boolean movedByPiston) {
        if (level.hasNeighborSignal(pos)) {
            prime(level, pos, null);
            level.removeBlock(pos, false);
        }
    }

    @Override
    public void wasExploded(Level level, BlockPos pos, Explosion explosion) {
        // 被别的爆炸波及：和原版一样随机缩短引信
        if (level.isClientSide) {
            return;
        }
        PrimedTnt tnt = spawner.create(level,
                (double) pos.getX() + 0.5D,
                (double) pos.getY(),
                (double) pos.getZ() + 0.5D,
                explosion.getIndirectSourceEntity());
        int fuse = tnt.getFuse();
        tnt.setFuse(level.random.nextInt(fuse / 4) + fuse / 8);
        level.addFreshEntity(tnt);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        ItemStack stack = player.getItemInHand(hand);
        if (!stack.is(Items.FLINT_AND_STEEL) && !stack.is(Items.FIRE_CHARGE)) {
            return super.use(state, level, pos, player, hand, hit);
        }
        prime(level, pos, player);
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 11);
        Item item = stack.getItem();
        if (!player.isCreative()) {
            if (stack.is(Items.FLINT_AND_STEEL)) {
                stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
            } else {
                stack.shrink(1);
            }
        }
        player.awardStat(Stats.ITEM_USED.get(item));
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void onProjectileHit(Level level, BlockState state, BlockHitResult hit, Projectile projectile) {
        if (level.isClientSide) {
            return;
        }
        BlockPos pos = hit.getBlockPos();
        if (projectile.isOnFire() && projectile.mayInteract(level, pos)) {
            prime(level, pos, projectile.getOwner() instanceof LivingEntity living ? living : null);
            level.removeBlock(pos, false);
        }
    }

    @Override
    public boolean dropFromExplosion(Explosion explosion) {
        return false;
    }
}
