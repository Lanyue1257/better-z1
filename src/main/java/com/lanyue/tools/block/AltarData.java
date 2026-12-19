package com.lanyue.tools.block;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * 祭坛的持久化状态（每个维度一份，存在世界存档里，重启游戏不丢）。
 *
 * <ul>
 *   <li>{@link #lastUsed}：坐标 → 上次点击的 gameTime，用来算冷却；</li>
 *   <li>{@link #pending}：已点击、还等着 2 秒后真正召唤的坐标。</li>
 * </ul>
 */
public class AltarData extends SavedData {
    public static final String NAME = "better_z1_altar";

    public final Map<Long, Long> lastUsed = new HashMap<>();
    public final Set<Long> pending = new HashSet<>();

    public AltarData() {
    }

    public AltarData(CompoundTag tag) {
        long[] pos = tag.getLongArray("used_pos");
        long[] time = tag.getLongArray("used_time");
        for (int i = 0; i < Math.min(pos.length, time.length); i++) {
            lastUsed.put(pos[i], time[i]);
        }
        for (long p : tag.getLongArray("pending")) {
            pending.add(p);
        }
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        long[] pos = new long[lastUsed.size()];
        long[] time = new long[lastUsed.size()];
        int i = 0;
        for (Map.Entry<Long, Long> e : lastUsed.entrySet()) {
            pos[i] = e.getKey();
            time[i] = e.getValue();
            i++;
        }
        tag.putLongArray("used_pos", pos);
        tag.putLongArray("used_time", time);

        long[] pend = new long[pending.size()];
        int j = 0;
        for (long p : pending) {
            pend[j++] = p;
        }
        tag.putLongArray("pending", pend);
        return tag;
    }

    public boolean isEmpty() {
        return lastUsed.isEmpty() && pending.isEmpty();
    }

    public static AltarData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(AltarData::new, AltarData::new, NAME);
    }
}
