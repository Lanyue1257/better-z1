package com.lanyue.tools;

import com.lanyue.tools.entity.BloodZombie;
import com.lanyue.tools.entity.SoldierZombie;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

public final class ModEntities {
    public static final EntityType<BloodZombie> BLOOD_ZOMBIE = Registry.register(
            BuiltInRegistries.ENTITY_TYPE,
            BetterZ1.id("blood_zombie"),
            EntityType.Builder.of(BloodZombie::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.95F)
                    .clientTrackingRange(8)
                    .build("blood_zombie")
    );

    public static final EntityType<SoldierZombie> SOLDIER_ZOMBIE = Registry.register(
            BuiltInRegistries.ENTITY_TYPE,
            BetterZ1.id("soldier_zombie"),
            EntityType.Builder.of(SoldierZombie::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.95F)
                    .clientTrackingRange(8)
                    .build("soldier_zombie")
    );

    private ModEntities() {
    }

    public static void register() {
        BetterZ1.LOGGER.info("已注册血眼僵尸：{}", BetterZ1.id("blood_zombie"));
        BetterZ1.LOGGER.info("已注册士兵僵尸：{}", BetterZ1.id("soldier_zombie"));
    }
}
