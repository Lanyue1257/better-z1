package com.lanyue.tools.block;

import com.lanyue.tools.ModEntities;
import com.lanyue.tools.ModItems;
import com.lanyue.tools.entity.ZombieKing;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 召唤祭坛：手持「僵王之眼」右键，扣 1 个眼，播放召唤演出，
 * 2 秒后在祭坛上方生成「王者史蒂夫」；从召唤那一刻起祭坛闭眼，冷却 5 分钟后自动睁开。
 *
 * <p>所有计时都记在 {@link AltarData}（存档持久化），由 {@link #onServerTick} 每 tick 检查。
 * 不用 {@link ServerLevel#scheduleTick}，因为它只存在内存里，退出游戏就丢了——
 * 那正是"祭坛闭眼后不自己睁开"的原因。</p>
 */
public class ZombieAltarBlock extends Block {
    /** 每座祭坛的冷却：5 分钟 */
    public static final int COOLDOWN_TICKS = 20 * 60 * 5;

    /** 从点击到 boss 出现的延迟：5 秒 */
    public static final int AWAKEN_DELAY = 20 * 5;

    /** 整套召唤演出（粒子）持续时间：10 秒，boss 在第 5 秒出现，粒子还会再飘 5 秒 */
    public static final int RITUAL_TICKS = 20 * 10;

    /** 是否处于闭眼状态：召唤后为 true，冷却结束自动变回 false */
    public static final BooleanProperty SUMMONED = BooleanProperty.create("summoned");

    public ZombieAltarBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(SUMMONED, Boolean.FALSE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(SUMMONED);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        ItemStack stack = player.getItemInHand(hand);
        if (!stack.is(ModItems.ZOMBIE_KING_EYE)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (!(level instanceof ServerLevel server)) {
            return InteractionResult.SUCCESS;
        }

        AltarData data = AltarData.get(server);
        long now = level.getGameTime();
        long key = pos.asLong();
        Long last = data.lastUsed.get(key);
        if (last != null && now - last < COOLDOWN_TICKS) {
            long left = (COOLDOWN_TICKS - (now - last)) / 20L;
            player.displayClientMessage(
                    Component.translatable("block.better-z1.zombie_altar.cooling", left), true);
            return InteractionResult.FAIL;
        }

        // 上方得留够 3 格，否则 boss 会被卡在方块里
        if (!hasRoomAbove(level, pos)) {
            player.displayClientMessage(
                    Component.translatable("block.better-z1.zombie_altar.no_space"), true);
            return InteractionResult.FAIL;
        }

        // 扣祭品（创造模式不扣）
        if (!player.isCreative()) {
            stack.shrink(1);
        }
        data.lastUsed.put(key, now);
        data.pending.add(key);
        data.setDirty();

        // 召唤演出
        level.playSound(null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.0F, 0.55F);
        level.playSound(null, pos, SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.BLOCKS, 1.0F, 0.7F);
        double cx = pos.getX() + 0.5D;
        double cy = pos.getY() + 1.0D;
        double cz = pos.getZ() + 0.5D;
        server.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, cx, cy, cz, 60, 0.6D, 0.9D, 0.6D, 0.02D);
        server.sendParticles(ParticleTypes.END_ROD, cx, cy + 0.6D, cz, 30, 0.35D, 1.2D, 0.35D, 0.01D);
        server.sendParticles(ParticleTypes.SMOKE, cx, cy, cz, 25, 0.7D, 0.4D, 0.7D, 0.01D);

        player.displayClientMessage(
                Component.translatable("block.better-z1.zombie_altar.awakening"), true);
        return InteractionResult.SUCCESS;
    }

    // ------------------------------------------------------------------
    // 全局每 tick 检查：既负责"2 秒后召唤"，也负责"冷却结束睁眼"
    // ------------------------------------------------------------------

    /** 在 {@code BetterZ1} 里注册到 {@code ServerTickEvents.START_SERVER_TICK} */
    public static void onServerTick(MinecraftServer server) {
        for (ServerLevel level : server.getAllLevels()) {
            AltarData data = AltarData.get(level);
            if (data.isEmpty()) {
                continue;
            }
            long now = level.getGameTime();
            boolean dirty = false;

            // ---- 到点的召唤 ----
            for (long key : new ArrayList<>(data.pending)) {
                Long used = data.lastUsed.get(key);
                if (used == null || now - used < AWAKEN_DELAY) {
                    continue;
                }
                BlockPos pos = BlockPos.of(key);
                if (!level.isLoaded(pos)) {
                    continue;   // 区块没加载，下个 tick 再看
                }
                data.pending.remove(key);
                dirty = true;
                summonBoss(level, pos);
                BlockState st = level.getBlockState(pos);
                if (st.getBlock() instanceof ZombieAltarBlock) {
                    level.setBlockAndUpdate(pos, st.setValue(SUMMONED, Boolean.TRUE));
                }
            }

            // ---- 冷却结束：睁眼 ----
            List<Long> done = new ArrayList<>();
            for (Map.Entry<Long, Long> e : data.lastUsed.entrySet()) {
                long elapsed = now - e.getValue();

                // 前 10 秒是召唤演出：持续从祭坛往上冒粒子
                if (elapsed < RITUAL_TICKS) {
                    if (elapsed % 4 == 0 && level.isLoaded(BlockPos.of(e.getKey()))) {
                        emitRitualParticles(level, BlockPos.of(e.getKey()), elapsed);
                    }
                    continue;
                }

                if (elapsed < COOLDOWN_TICKS) {
                    continue;
                }
                if (data.pending.contains(e.getKey())) {
                    continue;
                }
                BlockPos pos = BlockPos.of(e.getKey());
                if (!level.isLoaded(pos)) {
                    continue;
                }
                done.add(e.getKey());
                BlockState st = level.getBlockState(pos);
                if (!(st.getBlock() instanceof ZombieAltarBlock)) {
                    continue;
                }
                if (st.getValue(SUMMONED)) {
                    level.setBlockAndUpdate(pos, st.setValue(SUMMONED, Boolean.FALSE));
                    level.playSound(null, pos, SoundEvents.ENDER_EYE_LAUNCH, SoundSource.BLOCKS, 0.6F, 1.4F);
                }
            }
            if (!done.isEmpty()) {
                for (long key : done) {
                    data.lastUsed.remove(key);
                }
                dirty = true;
            }
            if (dirty) {
                data.setDirty();
            }
        }
    }

    /**
     * 召唤演出的持续粒子：从祭坛中心盘旋上升，前 5 秒蓄势，boss 出场后 5 秒渐渐散尽。
     * 每 4 tick 调一次（{@code elapsed} 是点击后经过的 tick 数）。
     */
    private static void emitRitualParticles(ServerLevel level, BlockPos pos, long elapsed) {
        double cx = pos.getX() + 0.5D;
        double cy = pos.getY() + 1.0D;
        double cz = pos.getZ() + 0.5D;
        double t = elapsed / 20.0D;                       // 秒
        double radius = 0.55D + Math.min(1.15D, t * 0.13D);
        double spin = t * 1.7D;

        // 两颗灵魂火在祭坛上方绕圈上升
        for (int i = 0; i < 2; i++) {
            double a = spin + i * Math.PI;
            double px = cx + Math.cos(a) * radius;
            double pz = cz + Math.sin(a) * radius;
            double py = cy + 0.15D + ((elapsed % 50L) / 50.0D) * 2.1D;
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, px, py, pz, 1, 0.015D, 0.05D, 0.015D, 0.0D);
        }
        // 中间一道上升的末地烛
        level.sendParticles(ParticleTypes.END_ROD, cx, cy + 0.2D, cz, 1, 0.35D, 1.5D, 0.35D, 0.01D);

        // 每 0.4 秒一股贴地烟雾
        if (elapsed % 8 == 0) {
            level.sendParticles(ParticleTypes.SMOKE, cx, cy + 0.05D, cz, 3, 0.65D, 0.2D, 0.65D, 0.012D);
        }
        // boss 出场后多加一层灵魂，让余韵更明显
        if (elapsed >= AWAKEN_DELAY && elapsed % 12 == 0) {
            level.sendParticles(ParticleTypes.SOUL, cx, cy + 0.9D, cz, 2, 0.5D, 1.1D, 0.5D, 0.02D);
        }
    }

    private static void summonBoss(ServerLevel level, BlockPos pos) {
        ZombieKing king = ModEntities.ZOMBIE_KING.create(level);
        if (king == null) {
            return;
        }

        double cx = pos.getX() + 0.5D;
        double cy = pos.getY() + 1.0D;
        double cz = pos.getZ() + 0.5D;

        king.moveTo(cx, cy, cz, level.random.nextFloat() * 360.0F, 0.0F);
        king.finalizeSpawn(level, level.getCurrentDifficultyAt(pos),
                MobSpawnType.MOB_SUMMONED, null, null);
        king.setPersistenceRequired();
        king.setHome(pos.above());          // 家 = 祭坛正上方，跑远了会自己回来
        level.addFreshEntity(king);

        // 破土而出的表现
        level.playSound(null, pos, SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 1.0F, 0.65F);
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, cx, cy + 0.9D, cz, 2, 0.4D, 0.7D, 0.4D, 0.0D);
        level.sendParticles(ParticleTypes.SOUL, cx, cy + 0.8D, cz, 90, 0.6D, 1.2D, 0.6D, 0.03D);
        level.sendParticles(ParticleTypes.SMOKE, cx, cy + 0.4D, cz, 40, 0.9D, 0.5D, 0.9D, 0.02D);

        for (ServerPlayer p : level.getPlayers(p -> p.distanceToSqr(cx, cy, cz) < 48.0D * 48.0D)) {
            p.displayClientMessage(
                    Component.translatable("block.better-z1.zombie_altar.summoned"), true);
        }
    }

    /** 祭坛上方 3 格必须是可替换的空位 */
    private static boolean hasRoomAbove(Level level, BlockPos pos) {
        for (int i = 1; i <= 3; i++) {
            if (!level.getBlockState(pos.above(i)).canBeReplaced()) {
                return false;
            }
        }
        return true;
    }
}
