package com.lanyue.tools.advancement;

import com.lanyue.tools.BetterZ1;
import net.minecraft.advancements.Advancement;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.ServerAdvancementManager;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.SwordItem;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 【全给我死！】这条"原版准则表达不出来"的进度，改成代码发牌。
 *
 * <p>原版准则只能判断"杀了什么"，判断不了"同一刻杀了几个"，
 * 而且 {@code CriteriaTriggers.register} 在 1.20.1 是 private static，模组注册不了自定义准则。
 * 所以这条进度的 JSON 里放一个 {@code minecraft:impossible} 的占位准则，
 * 由这里在条件达成的瞬间直接调用 {@code PlayerAdvancements#award} 点亮它。</p>
 *
 * <p>判定：同一个游戏刻内、手持剑、连续击杀 4 只小蜘蛛
 * （横扫之刃一刀扫死一片正好是这个情况）。</p>
 *
 * <p>只在服务端主线程调用，所以直接用了不带锁的 HashMap。</p>
 */
public final class SpiderAdvancements {
    public static final ResourceLocation KILL_THEM_ALL = BetterZ1.id("kill_them_all");
    /** JSON 里那个占位准则的名字，发牌时按这个名字点亮 */
    private static final String CODE_CRITERION = "code";
    /** 一剑（一个游戏刻内）要击杀的数量 */
    private static final int SWEEP_KILL_COUNT = 4;

    private static final Map<UUID, SweepState> SWEEPS = new HashMap<>();

    private SpiderAdvancements() {
    }

    /** 小蜘蛛被玩家击杀时调用 */
    public static void onSmallSpiderKilled(ServerPlayer player, long gameTime) {
        if (!(player.getMainHandItem().getItem() instanceof SwordItem)) {
            SWEEPS.remove(player.getUUID());
            return;
        }
        SweepState state = SWEEPS.get(player.getUUID());
        if (state == null || state.gameTime != gameTime) {
            state = new SweepState(gameTime);
            SWEEPS.put(player.getUUID(), state);
        }
        if (++state.count >= SWEEP_KILL_COUNT) {
            award(player, KILL_THEM_ALL);
            SWEEPS.remove(player.getUUID());
        }
    }

    private static void award(ServerPlayer player, ResourceLocation id) {
        MinecraftServer server = player.getServer();
        if (server == null) {
            return;
        }
        ServerAdvancementManager manager = server.getAdvancements();
        Advancement advancement = manager.getAdvancement(id);
        if (advancement == null) {
            return;
        }
        player.getAdvancements().award(advancement, CODE_CRITERION);
    }

    private static final class SweepState {
        private final long gameTime;
        private int count;

        private SweepState(long gameTime) {
            this.gameTime = gameTime;
        }
    }
}
