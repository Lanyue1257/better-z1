package com.lanyue.tools;

import net.minecraft.world.Difficulty;
import net.minecraft.world.level.Level;

/**
 * 苦力怕系爆炸的地形破坏规则，按难度分三档：
 *
 * <ul>
 *     <li>简单：不炸方块、不留火焰与岩浆、不放毒雾/凋零雾</li>
 *     <li>普通：不炸方块、不留火焰与岩浆，但保留毒雾/凋零雾（那是伤害机制）</li>
 *     <li>困难：一切照旧，该炸的炸、该烧的烧</li>
 * </ul>
 *
 * <p>注意：伤害本身永远按距离算，低难度只是不拆地形，不是变弱。</p>
 */
public final class CreeperBlastRules {
    private CreeperBlastRules() {
    }

    /** 简单、普通不破坏方块，只有困难会炸出坑 */
    public static boolean breaksBlocks(Level level) {
        return level.getDifficulty() == Difficulty.HARD;
    }

    /** 只有困难才留火和坑底岩浆，否则地面干干净净 */
    public static boolean leavesFire(Level level) {
        return level.getDifficulty() == Difficulty.HARD;
    }

    /** 简单难度连毒雾、凋零雾都不放，普通和困难照放 */
    public static boolean leavesCloud(Level level) {
        return level.getDifficulty() != Difficulty.EASY;
    }

    /** 供 level.explode 使用的破坏方式 */
    public static Level.ExplosionInteraction explosionInteraction(Level level) {
        return breaksBlocks(level)
                ? Level.ExplosionInteraction.MOB
                : Level.ExplosionInteraction.NONE;
    }
}
