package com.lanyue.tools.client;

import net.minecraft.util.Mth;

/** 屏幕震动状态（纯客户端）：落地瞬间抖一下，按 tick 衰减 */
public final class ScreenShake {

    private static float amplitude = 0.0F;
    private static int ticks = 0;
    private static int totalTicks = 1;

    private ScreenShake() {
    }

    public static void trigger(float strength) {
        if (strength > amplitude || ticks <= 0) {
            amplitude = strength;
        } else {
            amplitude = Math.max(amplitude, strength);
        }
        ticks = 10;
        totalTicks = 10;
    }

    public static void tick() {
        if (ticks > 0) {
            ticks--;
            if (ticks == 0) {
                amplitude = 0.0F;
            }
        }
    }

    /** 当前应该偏移多少格 */
    public static float current() {
        if (ticks <= 0 || amplitude <= 0.0F) {
            return 0.0F;
        }
        return amplitude * ((float) ticks / (float) totalTicks);
    }

    /** 平滑一点的抖动曲线，避免每帧纯随机那种噪点感 */
    public static double offset(long seed, double phase) {
        return Mth.sin((float) (seed * 1.0E-6 + phase * 3.7)) * 0.6
                + Mth.sin((float) (seed * 2.3E-6 + phase * 11.1)) * 0.4;
    }
}
