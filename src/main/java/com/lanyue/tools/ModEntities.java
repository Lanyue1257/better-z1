package com.lanyue.tools;

import com.lanyue.tools.entity.BloodZombie;
import com.lanyue.tools.entity.GhostCreeper;
import com.lanyue.tools.entity.HellCreeper;
import com.lanyue.tools.entity.NuclearCreeper;
import com.lanyue.tools.entity.NuclearPrimedTnt;
import com.lanyue.tools.entity.WitherPrimedTnt;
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

    /** 地狱苦力怕：尺寸、碰撞和原版苦力怕一致，额外免疫火焰（下界要用） */
    public static final EntityType<HellCreeper> HELL_CREEPER = Registry.register(
            BuiltInRegistries.ENTITY_TYPE,
            BetterZ1.id("hell_creeper"),
            EntityType.Builder.of(HellCreeper::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.7F)
                    .fireImmune()
                    .clientTrackingRange(8)
                    .build("hell_creeper")
    );

    /** 核能苦力怕：尺寸同样沿用原版苦力怕，只是更大威力、会留下毒雾 */
    public static final EntityType<NuclearCreeper> NUCLEAR_CREEPER = Registry.register(
            BuiltInRegistries.ENTITY_TYPE,
            BetterZ1.id("nuclear_creeper"),
            EntityType.Builder.of(NuclearCreeper::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.7F)
                    .clientTrackingRange(8)
                    .build("nuclear_creeper")
    );

    /** 点燃后的核能TNT 实体：换皮 + 威力 5.0（原版是 4.0），尺寸和原版 TNT 实体一样 */
    public static final EntityType<NuclearPrimedTnt> NUCLEAR_TNT = Registry.register(
            BuiltInRegistries.ENTITY_TYPE,
            BetterZ1.id("nuclear_tnt"),
            EntityType.Builder.of(NuclearPrimedTnt::new, MobCategory.MISC)
                    .sized(0.98F, 0.98F)
                    .clientTrackingRange(10)
                    .updateInterval(10)
                    .build("nuclear_tnt")
    );

    /** 鬼怕：领主级苦力怕，尺寸沿用原版苦力怕，血量 50、爆炸威力 6.0、凋零雾半径 10 */
    public static final EntityType<GhostCreeper> GHOST_CREEPER = Registry.register(
            BuiltInRegistries.ENTITY_TYPE,
            BetterZ1.id("ghost_creeper"),
            EntityType.Builder.of(GhostCreeper::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.7F)
                    .clientTrackingRange(8)
                    .build("ghost_creeper")
    );

    /** 点燃后的凋零TNT 实体：换皮 + 威力 10.0（核能TNT 的两倍） */
    public static final EntityType<WitherPrimedTnt> WITHER_TNT = Registry.register(
            BuiltInRegistries.ENTITY_TYPE,
            BetterZ1.id("wither_tnt"),
            EntityType.Builder.of(WitherPrimedTnt::new, MobCategory.MISC)
                    .sized(0.98F, 0.98F)
                    .clientTrackingRange(10)
                    .updateInterval(10)
                    .build("wither_tnt")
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
        BetterZ1.LOGGER.info("已注册地狱苦力怕：{}", BetterZ1.id("hell_creeper"));
        BetterZ1.LOGGER.info("已注册核能苦力怕：{}", BetterZ1.id("nuclear_creeper"));
        BetterZ1.LOGGER.info("已注册核能TNT 实体：{}", BetterZ1.id("nuclear_tnt"));
        BetterZ1.LOGGER.info("已注册鬼怕：{}", BetterZ1.id("ghost_creeper"));
        BetterZ1.LOGGER.info("已注册凋零TNT 实体：{}", BetterZ1.id("wither_tnt"));
    }
}

