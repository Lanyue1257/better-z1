package com.lanyue.tools;

import com.lanyue.tools.entity.BloodZombie;
import com.lanyue.tools.entity.SoldierZombie;
import com.lanyue.tools.entity.AceSniperSkeleton;
import com.lanyue.tools.entity.SkeletonDeadly;
import com.lanyue.tools.entity.SmallSkeleton;
import com.lanyue.tools.entity.ZombieLord;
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

    public static final EntityType<ZombieLord> ZOMBIE_LORD = Registry.register(
            BuiltInRegistries.ENTITY_TYPE,
            BetterZ1.id("zombie_lord"),
            EntityType.Builder.of(ZombieLord::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.95F)
                    .fireImmune()
                    .clientTrackingRange(8)
                    .build("zombie_lord")
    );

    public static final EntityType<SkeletonDeadly> SKELETON_DEADLY = Registry.register(
            BuiltInRegistries.ENTITY_TYPE,
            BetterZ1.id("skeleton_deadly"),
            EntityType.Builder.of(SkeletonDeadly::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.99F)
                    .clientTrackingRange(8)
                    .build("skeleton_deadly")
    );

    public static final EntityType<SmallSkeleton> SMALL_SKELETON = Registry.register(
            BuiltInRegistries.ENTITY_TYPE,
            BetterZ1.id("small_skeleton"),
            EntityType.Builder.of(SmallSkeleton::new, MobCategory.MONSTER)
                    .sized(0.3F, 1.15F)
                    .clientTrackingRange(8)
                    .build("small_skeleton")
    );

    public static final EntityType<AceSniperSkeleton> ACE_SNIPER = Registry.register(
            BuiltInRegistries.ENTITY_TYPE,
            BetterZ1.id("ace_sniper"),
            EntityType.Builder.of(AceSniperSkeleton::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.99F)
                    .clientTrackingRange(8)
                    .build("ace_sniper")
    );

    private ModEntities() {
    }

    public static void register() {
        BetterZ1.LOGGER.info("已注册血眼僵尸：{}", BetterZ1.id("blood_zombie"));
        BetterZ1.LOGGER.info("已注册士兵僵尸：{}", BetterZ1.id("soldier_zombie"));
        BetterZ1.LOGGER.info("已注册僵尸领主：{}", BetterZ1.id("zombie_lord"));
        BetterZ1.LOGGER.info("已注册骷髅死士：{}", BetterZ1.id("skeleton_deadly"));
        BetterZ1.LOGGER.info("已注册小骷髅：{}", BetterZ1.id("small_skeleton"));
        BetterZ1.LOGGER.info("已注册王牌狙击手：{}", BetterZ1.id("ace_sniper"));
    }
}
