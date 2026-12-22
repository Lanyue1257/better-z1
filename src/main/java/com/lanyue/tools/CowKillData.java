package com.lanyue.tools;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * 存档级的「杀牛计数」。
 * 跟着存档走，退出重进不会清零；换维度共用同一份数据。
 */
public class CowKillData extends SavedData {
    private static final String DATA_NAME = "better_z1_cow_kills";

    private int kills;

    public static CowKillData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(CowKillData::load, CowKillData::new, DATA_NAME);
    }

    public static CowKillData load(CompoundTag tag) {
        CowKillData data = new CowKillData();
        data.kills = tag.getInt("kills");
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putInt("kills", kills);
        return tag;
    }

    public int getKills() {
        return kills;
    }

    public void addKill() {
        kills++;
        setDirty();
    }

    public void reset() {
        kills = 0;
        setDirty();
    }
}
