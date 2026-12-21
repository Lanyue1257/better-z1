package com.lanyue.tools;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;

/**
 * 自定义音效登记处。
 * 音效文件放在 assets/better-z1/sounds/ 下，由 assets/better-z1/sounds.json 做映射。
 */
public final class ModSounds {

    /** 僵王受击：低沉的僵尸低吼（素材来自 Freesound，见 CREDITS.txt） */
    public static final SoundEvent ZOMBIE_KING_HURT = SoundEvent.createVariableRangeEvent(
            new ResourceLocation(BetterZ1.MOD_ID, "entity.zombieking.hurt"));

    /** 僵王待机：平时拖长音的低吟 */
    public static final SoundEvent ZOMBIE_KING_AMBIENT = SoundEvent.createVariableRangeEvent(
            new ResourceLocation(BetterZ1.MOD_ID, "entity.zombieking.ambient"));

    /** 僵王死亡：倒下时的长吼 */
    public static final SoundEvent ZOMBIE_KING_DEATH = SoundEvent.createVariableRangeEvent(
            new ResourceLocation(BetterZ1.MOD_ID, "entity.zombieking.death"));

    /** 僵王半血怒吼：大招起手那一声咆哮 */
    public static final SoundEvent ZOMBIE_KING_ROAR = SoundEvent.createVariableRangeEvent(
            new ResourceLocation(BetterZ1.MOD_ID, "entity.zombieking.roar"));

    private ModSounds() {
    }

    public static void register() {
        Registry.register(BuiltInRegistries.SOUND_EVENT,
                new ResourceLocation(BetterZ1.MOD_ID, "entity.zombieking.hurt"), ZOMBIE_KING_HURT);
        Registry.register(BuiltInRegistries.SOUND_EVENT,
                new ResourceLocation(BetterZ1.MOD_ID, "entity.zombieking.ambient"), ZOMBIE_KING_AMBIENT);
        Registry.register(BuiltInRegistries.SOUND_EVENT,
                new ResourceLocation(BetterZ1.MOD_ID, "entity.zombieking.death"), ZOMBIE_KING_DEATH);
        Registry.register(BuiltInRegistries.SOUND_EVENT,
                new ResourceLocation(BetterZ1.MOD_ID, "entity.zombieking.roar"), ZOMBIE_KING_ROAR);
    }
}
