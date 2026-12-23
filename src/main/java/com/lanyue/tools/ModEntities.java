package com.lanyue.tools;

import com.lanyue.tools.entity.BloodDrowned;
import com.lanyue.tools.entity.BloodHusk;
import com.lanyue.tools.entity.BloodZombie;
import com.lanyue.tools.entity.DrownedLord;
import com.lanyue.tools.entity.SoldierDrowned;
import com.lanyue.tools.entity.GhostCreeper;
import com.lanyue.tools.entity.GiantVenomSpider;
import com.lanyue.tools.entity.GreatSpiderMother;
import com.lanyue.tools.entity.HellCreeper;
import com.lanyue.tools.entity.NuclearCreeper;
import com.lanyue.tools.entity.NuclearPrimedTnt;
import com.lanyue.tools.entity.WitherPrimedTnt;
import com.lanyue.tools.entity.HuskLord;
import com.lanyue.tools.entity.SoldierHusk;
import com.lanyue.tools.entity.SoldierZombie;
import com.lanyue.tools.entity.AceSniperSkeleton;
import com.lanyue.tools.entity.AceParched;
import com.lanyue.tools.entity.AceStray;
import com.lanyue.tools.entity.ParchedDeadly;
import com.lanyue.tools.entity.SkeletonDeadly;
import com.lanyue.tools.entity.SmallParched;
import com.lanyue.tools.entity.SmallSkeleton;
import com.lanyue.tools.entity.SmallStray;
import com.lanyue.tools.entity.StrayDeadly;
import com.lanyue.tools.entity.SmallSpider;
import com.lanyue.tools.entity.SpiderMother;
import com.lanyue.tools.entity.ZombieKing;
import com.lanyue.tools.entity.ZombieCow;
import com.lanyue.tools.entity.EnderHammer;
import com.lanyue.tools.entity.AngelEnderman;
import com.lanyue.tools.entity.VillageGuard;
import com.lanyue.tools.entity.HolyOrb;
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

    /** 血眼尸壳：血眼僵尸的尸壳版，数值一致 */
    public static final EntityType<BloodHusk> BLOOD_HUSK = Registry.register(
            BuiltInRegistries.ENTITY_TYPE,
            BetterZ1.id("blood_husk"),
            EntityType.Builder.of(BloodHusk::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.95F)
                    .clientTrackingRange(8)
                    .build("blood_husk")
    );

    /** 士兵尸壳：士兵僵尸的尸壳版，数值一致 */
    public static final EntityType<SoldierHusk> SOLDIER_HUSK = Registry.register(
            BuiltInRegistries.ENTITY_TYPE,
            BetterZ1.id("soldier_husk"),
            EntityType.Builder.of(SoldierHusk::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.95F)
                    .clientTrackingRange(8)
                    .build("soldier_husk")
    );

    /** 尸壳领主：僵尸领主的尸壳版，数值一致 */
    public static final EntityType<HuskLord> HUSK_LORD = Registry.register(
            BuiltInRegistries.ENTITY_TYPE,
            BetterZ1.id("husk_lord"),
            EntityType.Builder.of(HuskLord::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.95F)
                    .fireImmune()
                    .clientTrackingRange(8)
                    .build("husk_lord")
    );

    /** 血眼溺尸：血眼僵尸的溺尸版，数值一致 */
    public static final EntityType<BloodDrowned> BLOOD_DROWNED = Registry.register(
            BuiltInRegistries.ENTITY_TYPE,
            BetterZ1.id("blood_drowned"),
            EntityType.Builder.of(BloodDrowned::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.95F)
                    .clientTrackingRange(8)
                    .build("blood_drowned")
    );

    /** 士兵溺尸：士兵僵尸的溺尸版，数值一致，武器换成三叉戟 */
    public static final EntityType<SoldierDrowned> SOLDIER_DROWNED = Registry.register(
            BuiltInRegistries.ENTITY_TYPE,
            BetterZ1.id("soldier_drowned"),
            EntityType.Builder.of(SoldierDrowned::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.95F)
                    .clientTrackingRange(8)
                    .build("soldier_drowned")
    );

    /** 溺尸领主：僵尸领主的溺尸版，数值一致，武器换成三叉戟 */
    public static final EntityType<DrownedLord> DROWNED_LORD = Registry.register(
            BuiltInRegistries.ENTITY_TYPE,
            BetterZ1.id("drowned_lord"),
            EntityType.Builder.of(DrownedLord::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.95F)
                    .fireImmune()
                    .clientTrackingRange(8)
                    .build("drowned_lord")
    );

    /** 王者史蒂夫：竞技场 Boss，模型三格高，碰撞箱 1.1 × 3.0，免疫火焰，不自然生成 */
    public static final EntityType<ZombieKing> ZOMBIE_KING = Registry.register(
            BuiltInRegistries.ENTITY_TYPE,
            BetterZ1.id("zombie_king"),
            EntityType.Builder.of(ZombieKing::new, MobCategory.MONSTER)
                    .sized(0.8F, 3.0F)
                    .fireImmune()
                    .clientTrackingRange(10)
                    .build("zombie_king")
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

    /** 流浪死士：骷髅死士的流浪者版，尺寸一致，箭带迟缓 */
    public static final EntityType<StrayDeadly> STRAY_DEADLY = Registry.register(
            BuiltInRegistries.ENTITY_TYPE,
            BetterZ1.id("stray_deadly"),
            EntityType.Builder.of(StrayDeadly::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.99F)
                    .clientTrackingRange(8)
                    .build("stray_deadly")
    );

    /** 小流浪者：小骷髅的流浪者版，小体型，箭带迟缓 */
    public static final EntityType<SmallStray> SMALL_STRAY = Registry.register(
            BuiltInRegistries.ENTITY_TYPE,
            BetterZ1.id("small_stray"),
            EntityType.Builder.of(SmallStray::new, MobCategory.MONSTER)
                    .sized(0.3F, 1.15F)
                    .clientTrackingRange(8)
                    .build("small_stray")
    );

    /** 王牌流浪者：王牌狙击手的流浪者版，尺寸一致，箭带迟缓 */
    public static final EntityType<AceStray> ACE_STRAY = Registry.register(
            BuiltInRegistries.ENTITY_TYPE,
            BetterZ1.id("ace_stray"),
            EntityType.Builder.of(AceStray::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.99F)
                    .clientTrackingRange(8)
                    .build("ace_stray")
    );

    /** 焦骸死士：骷髅死士的沙漠版，尺寸一致，箭带 30 秒虚弱 */
    public static final EntityType<ParchedDeadly> PARCHED_DEADLY = Registry.register(
            BuiltInRegistries.ENTITY_TYPE,
            BetterZ1.id("parched_deadly"),
            EntityType.Builder.of(ParchedDeadly::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.99F)
                    .clientTrackingRange(8)
                    .build("parched_deadly")
    );

    /** 小焦骸：小骷髅的沙漠版，小体型，箭带 30 秒虚弱 */
    public static final EntityType<SmallParched> SMALL_PARCHED = Registry.register(
            BuiltInRegistries.ENTITY_TYPE,
            BetterZ1.id("small_parched"),
            EntityType.Builder.of(SmallParched::new, MobCategory.MONSTER)
                    .sized(0.3F, 1.15F)
                    .clientTrackingRange(8)
                    .build("small_parched")
    );

    /** 王牌焦骸：王牌狙击手的沙漠版，尺寸一致，箭带 30 秒虚弱 */
    public static final EntityType<AceParched> ACE_PARCHED = Registry.register(
            BuiltInRegistries.ENTITY_TYPE,
            BetterZ1.id("ace_parched"),
            EntityType.Builder.of(AceParched::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.99F)
                    .clientTrackingRange(8)
                    .build("ace_parched")
    );

    /** 地狱苦力怕：尺寸、碰撞和原版苦力怕一致，额外免疫火焰（下界要用） */    public static final EntityType<HellCreeper> HELL_CREEPER = Registry.register(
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

    /** 小蜘蛛：命中箱缩到原版蜘蛛的三分之一（1.4×0.9 → 0.47×0.3），血 3、伤害 1、活 15 秒 */
    public static final EntityType<SmallSpider> SMALL_SPIDER = Registry.register(
            BuiltInRegistries.ENTITY_TYPE,
            BetterZ1.id("small_spider"),
            EntityType.Builder.of(SmallSpider::new, MobCategory.MONSTER)
                    .sized(0.47F, 0.3F)
                    .clientTrackingRange(8)
                    .build("small_spider")
    );

    /** 蛛母：原版蜘蛛的 1.5 倍体型（2.1×1.35），30 血、3.5 伤害、2 点护甲，死亡放 4 只小蜘蛛 */
    public static final EntityType<SpiderMother> SPIDER_MOTHER = Registry.register(
            BuiltInRegistries.ENTITY_TYPE,
            BetterZ1.id("spider_mother"),
            EntityType.Builder.of(SpiderMother::new, MobCategory.MONSTER)
                    .sized(2.1F, 1.35F)
                    .clientTrackingRange(10)
                    .build("spider_mother")
    );

    /** 大蛛母：蛛母的 3 倍体型（4.2×2.7），血 48、伤害 4.5、护甲 4，死亡放 2 只蛛母 + 8 只小蜘蛛 */
    public static final EntityType<GreatSpiderMother> GREAT_SPIDER_MOTHER = Registry.register(
            BuiltInRegistries.ENTITY_TYPE,
            BetterZ1.id("great_spider_mother"),
            EntityType.Builder.of(GreatSpiderMother::new, MobCategory.MONSTER)
                    .sized(4.2F, 2.7F)
                    .clientTrackingRange(12)
                    .build("great_spider_mother")
    );

    /** 巨毒蜘蛛：原版洞穴蜘蛛的 1.5 倍（0.7×0.5 → 1.05×0.75），血 34、伤害 5、护甲 12 */
    public static final EntityType<GiantVenomSpider> GIANT_VENOM_SPIDER = Registry.register(
            BuiltInRegistries.ENTITY_TYPE,
            BetterZ1.id("giant_venom_spider"),
            EntityType.Builder.of(GiantVenomSpider::new, MobCategory.MONSTER)
                    .sized(1.05F, 0.75F)
                    .clientTrackingRange(10)
                    .build("giant_venom_spider")
    );

    /** 僵尸牛：套原版牛的模型和碰撞箱，腐化贴图 + 血红眼睛，会主动追人。前期小威胁，不自然生成 */
    public static final EntityType<ZombieCow> ZOMBIE_COW = Registry.register(
            BuiltInRegistries.ENTITY_TYPE,
            BetterZ1.id("zombie_cow"),
            EntityType.Builder.of(ZombieCow::new, MobCategory.MONSTER)
                    .sized(0.9F, 1.4F)
                    .clientTrackingRange(8)
                    .build("zombie_cow")
    );

    /** 末影重锤：末影人的重型变体，模型 50 像素高（约 3.1 格），碰撞箱 1.0 × 3.0 */
    public static final EntityType<EnderHammer> ENDER_HAMMER = Registry.register(
            BuiltInRegistries.ENTITY_TYPE,
            BetterZ1.id("ender_hammer"),
            EntityType.Builder.of(EnderHammer::new, MobCategory.MONSTER)
                    .sized(1.0F, 3.0F)
                    .clientTrackingRange(10)
                    .build("ender_hammer")
    );

    /** 天使末影人：领主级末影人，模型 64 像素高（4 格），碰撞箱 1.2 × 3.9 */
    public static final EntityType<AngelEnderman> ANGEL_ENDERMAN = Registry.register(
            BuiltInRegistries.ENTITY_TYPE,
            BetterZ1.id("angel_enderman"),
            EntityType.Builder.of(AngelEnderman::new, MobCategory.MONSTER)
                    .sized(1.2F, 3.9F)
                    .clientTrackingRange(12)
                    .build("angel_enderman")
    );

    /** 天使末影人的光球：远程攻击投射物，无重力直线飞行 */
    public static final EntityType<HolyOrb> HOLY_ORB = Registry.register(
            BuiltInRegistries.ENTITY_TYPE,
            BetterZ1.id("holy_orb"),
            EntityType.Builder.<HolyOrb>of(HolyOrb::new, MobCategory.MISC)
                    .sized(0.6F, 0.6F)
                    .clientTrackingRange(8)
                    .updateInterval(2)
                    .build("holy_orb")
    );

    /** 村庄守卫：村民的守夜人，玩家骨架（会挥剑、会拉弓），只在村庄里刷，不自然生成 */
    public static final EntityType<VillageGuard> VILLAGE_GUARD = Registry.register(
            BuiltInRegistries.ENTITY_TYPE,
            BetterZ1.id("village_guard"),
            EntityType.Builder.of(VillageGuard::new, MobCategory.CREATURE)
                    .sized(0.6F, 1.95F)
                    .clientTrackingRange(10)
                    .build("village_guard")
    );

    private ModEntities() {
    }

    public static void register() {
        BetterZ1.LOGGER.info("已注册血眼僵尸：{}", BetterZ1.id("blood_zombie"));
        BetterZ1.LOGGER.info("已注册士兵僵尸：{}", BetterZ1.id("soldier_zombie"));
        BetterZ1.LOGGER.info("已注册僵尸领主：{}", BetterZ1.id("zombie_lord"));
        BetterZ1.LOGGER.info("已注册僵王：{}", BetterZ1.id("zombie_king"));
        BetterZ1.LOGGER.info("已注册骷髅死士：{}", BetterZ1.id("skeleton_deadly"));
        BetterZ1.LOGGER.info("已注册小骷髅：{}", BetterZ1.id("small_skeleton"));
        BetterZ1.LOGGER.info("已注册王牌狙击手：{}", BetterZ1.id("ace_sniper"));
        BetterZ1.LOGGER.info("已注册流浪死士：{}", BetterZ1.id("stray_deadly"));
        BetterZ1.LOGGER.info("已注册小流浪者：{}", BetterZ1.id("small_stray"));
        BetterZ1.LOGGER.info("已注册王牌流浪者：{}", BetterZ1.id("ace_stray"));
        BetterZ1.LOGGER.info("已注册焦骸死士：{}", BetterZ1.id("parched_deadly"));
        BetterZ1.LOGGER.info("已注册小焦骸：{}", BetterZ1.id("small_parched"));
        BetterZ1.LOGGER.info("已注册王牌焦骸：{}", BetterZ1.id("ace_parched"));
        BetterZ1.LOGGER.info("已注册地狱苦力怕：{}", BetterZ1.id("hell_creeper"));
        BetterZ1.LOGGER.info("已注册核能苦力怕：{}", BetterZ1.id("nuclear_creeper"));
        BetterZ1.LOGGER.info("已注册核能TNT 实体：{}", BetterZ1.id("nuclear_tnt"));
        BetterZ1.LOGGER.info("已注册鬼怕：{}", BetterZ1.id("ghost_creeper"));
        BetterZ1.LOGGER.info("已注册凋零TNT 实体：{}", BetterZ1.id("wither_tnt"));
        BetterZ1.LOGGER.info("已注册小蜘蛛：{}", BetterZ1.id("small_spider"));
        BetterZ1.LOGGER.info("已注册蛛母：{}", BetterZ1.id("spider_mother"));
        BetterZ1.LOGGER.info("已注册大蛛母：{}", BetterZ1.id("great_spider_mother"));
        BetterZ1.LOGGER.info("已注册巨毒蜘蛛：{}", BetterZ1.id("giant_venom_spider"));
        BetterZ1.LOGGER.info("已注册僵尸牛：{}", BetterZ1.id("zombie_cow"));
        BetterZ1.LOGGER.info("已注册末影重锤：{}", BetterZ1.id("ender_hammer"));
        BetterZ1.LOGGER.info("已注册天使末影人：{}", BetterZ1.id("angel_enderman"));
        BetterZ1.LOGGER.info("已注册村庄守卫：{}", BetterZ1.id("village_guard"));
    }
}

