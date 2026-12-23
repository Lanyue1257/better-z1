package com.lanyue.tools;

import com.lanyue.tools.entity.GhostCreeper;
import com.lanyue.tools.entity.GiantVenomSpider;
import com.lanyue.tools.entity.GreatSpiderMother;
import com.lanyue.tools.entity.SmallSpider;
import com.lanyue.tools.entity.SpiderMother;
import com.lanyue.tools.entity.ZombieKing;
import com.lanyue.tools.entity.ZombieCow;
import com.lanyue.tools.entity.EnderHammer;
import com.lanyue.tools.entity.AngelEnderman;
import java.util.function.Predicate;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.biome.v1.BiomeModification;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectionContext;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.biome.v1.ModificationPhase;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.CaveSpider;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.monster.Stray;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.monster.Drowned;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.levelgen.Heightmap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class BetterZ1 implements ModInitializer {
	public static final String MOD_ID = "better-z1";

	// This logger is used to write text to the console and the log file.
	// It is considered best practice to use your mod id as the logger's name.
	// That way, it's clear which mod wrote info, warnings, and errors.
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
	// 原版尸壳的老家：沙漠 + 三种恶地（恶地、侵蚀恶地、疏林恶地）
	private static final Predicate<BiomeSelectionContext> DESERT_OR_BADLANDS =
			ctx -> ctx.getBiomeKey().equals(Biomes.DESERT) || ctx.hasTag(BiomeTags.IS_BADLANDS);
	// 主世界里除沙漠 / 恶地之外的地方：僵尸版的地盘，沙漠恶地让给尸壳
	private static final Predicate<BiomeSelectionContext> OVERWORLD_WITHOUT_DESERT_OR_BADLANDS =
			BiomeSelectors.foundInOverworld().and(DESERT_OR_BADLANDS.negate());
	// 原版溺尸的老家：9 个海洋群系 + 河流 / 冻河 + 滴水石洞
	private static final Predicate<BiomeSelectionContext> DROWNED_BIOMES =
			BiomeSelectors.tag(BiomeTags.IS_OCEAN)
					.or(BiomeSelectors.tag(BiomeTags.IS_RIVER))
					.or(BiomeSelectors.includeByKey(Biomes.DRIPSTONE_CAVES));
	// 流浪者的老家：所有雪地类陆地群系
	// 雪原 snowy_plains、冰原/雪林 snowy_taiga、雪山 snowy_slopes 与 jagged_peaks/frozen_peaks、
	// 冰刺平原 ice_spikes、雪滩 snowy_beach、雪林 grove —— 全都会被下面这条温度判据收进来
	// 判据用「基础温度 ≤ 0.05」而不是逐个列 key，这样任何雪地变种都不会漏；
	// 海洋和河流除外，免得在冰洋面上、结冰河道里冒出一群骷髅
	private static final Predicate<BiomeSelectionContext> STRAY_BIOMES =
			ctx -> ctx.getBiome().getBaseTemperature() <= 0.05F
					&& !ctx.hasTag(BiomeTags.IS_OCEAN)
					&& !ctx.hasTag(BiomeTags.IS_RIVER);
	// 焦骸的老家：沙漠 + 三种恶地，和原版尸壳同一片地盘
	private static final Predicate<BiomeSelectionContext> PARCHED_BIOMES = DESERT_OR_BADLANDS;

	@Override
	public void onInitialize() {
		// This code runs as soon as Minecraft is in a mod-load-ready state.
		// However, some things (like resources) may still be uninitialized.
		// Proceed with mild caution.

		ModSounds.register();
		ModEntities.register();
		ModBlocks.register();
		ModParticles.register();

		// 杀牛变僵尸牛：玩家亲手杀满 5 只原版牛，就在原地生成一只僵尸牛
		ZombieCowSpawner.register();

		// 祭坛的召唤延迟与冷却睁眼都靠这个每 tick 检查（状态存在 AltarData 里，重启不丢）
		ServerTickEvents.START_SERVER_TICK.register(com.lanyue.tools.block.ZombieAltarBlock::onServerTick);

		// 刷怪位置约束：只在地面上、且沿用原版怪物的黑暗/难度判定，避免白天刷出
		SpawnPlacements.register(
				ModEntities.BLOOD_ZOMBIE,
				SpawnPlacements.Type.ON_GROUND,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
				Monster::checkMonsterSpawnRules
		);
		SpawnPlacements.register(
				ModEntities.SOLDIER_ZOMBIE,
				SpawnPlacements.Type.ON_GROUND,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
				Monster::checkMonsterSpawnRules
		);
		// 领主：同样只在黑暗处（夜晚或洞穴）生成，额外的筛选概率在实体内部做
		SpawnPlacements.register(
				ModEntities.ZOMBIE_LORD,
				SpawnPlacements.Type.ON_GROUND,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
				Monster::checkMonsterSpawnRules
		);
		SpawnPlacements.register(
				ModEntities.SKELETON_DEADLY,
				SpawnPlacements.Type.ON_GROUND,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
				Monster::checkMonsterSpawnRules
		);
		SpawnPlacements.register(
				ModEntities.SMALL_SKELETON,
				SpawnPlacements.Type.ON_GROUND,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
				Monster::checkMonsterSpawnRules
		);
		SpawnPlacements.register(
				ModEntities.ACE_SNIPER,
				SpawnPlacements.Type.ON_GROUND,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
				Monster::checkMonsterSpawnRules
		);
		// 三个流浪者：只生成在雪原 / 冰刺平原，判定直接复用原版 Stray.checkStraySpawnRules
		SpawnPlacements.register(
				ModEntities.STRAY_DEADLY,
				SpawnPlacements.Type.ON_GROUND,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
				(type, level, spawnType, pos, random) -> StraySpawnRule.check(type, level, spawnType, pos, random)
		);
		SpawnPlacements.register(
				ModEntities.SMALL_STRAY,
				SpawnPlacements.Type.ON_GROUND,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
				(type, level, spawnType, pos, random) -> StraySpawnRule.check(type, level, spawnType, pos, random)
		);
		SpawnPlacements.register(
				ModEntities.ACE_STRAY,
				SpawnPlacements.Type.ON_GROUND,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
				(type, level, spawnType, pos, random) -> StraySpawnRule.check(type, level, spawnType, pos, random)
		);
		// 三个焦骸：沙漠版骷髅，判定沿用原版骷髅的黑暗判定（白天晒不死，但生成仍需暗处）
		SpawnPlacements.register(
				ModEntities.PARCHED_DEADLY,
				SpawnPlacements.Type.ON_GROUND,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
				Monster::checkMonsterSpawnRules
		);
		SpawnPlacements.register(
				ModEntities.SMALL_PARCHED,
				SpawnPlacements.Type.ON_GROUND,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
				Monster::checkMonsterSpawnRules
		);
		SpawnPlacements.register(
				ModEntities.ACE_PARCHED,
				SpawnPlacements.Type.ON_GROUND,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
				Monster::checkMonsterSpawnRules
		);
		// 地狱苦力怕：主世界沿用原版怪物的黑暗判定；下界没有天空光，改用"任意光照"判定（和僵尸猪灵同一套）
		SpawnPlacements.register(
				ModEntities.HELL_CREEPER,
				SpawnPlacements.Type.ON_GROUND,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
				(type, level, spawnType, pos, random) -> level.getLevel().dimension() == Level.NETHER
						? Monster.checkAnyLightMonsterSpawnRules(type, level, spawnType, pos, random)
						: Monster.checkMonsterSpawnRules(type, level, spawnType, pos, random)
		);
		// 核能苦力怕：和原版苦力怕一样只在暗处（夜晚 / 洞穴）生成
		SpawnPlacements.register(
				ModEntities.NUCLEAR_CREEPER,
				SpawnPlacements.Type.ON_GROUND,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
				Monster::checkMonsterSpawnRules
		);
		// 鬼怕：同上，只在暗处生成；额外的 50% 稀有筛选在实体内部做
		SpawnPlacements.register(
				ModEntities.GHOST_CREEPER,
				SpawnPlacements.Type.ON_GROUND,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
				Monster::checkMonsterSpawnRules
		);

		// 小蜘蛛：和原版蜘蛛一样只在暗处生成
		SpawnPlacements.register(
				ModEntities.SMALL_SPIDER,
				SpawnPlacements.Type.ON_GROUND,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
				Monster::checkMonsterSpawnRules
		);

		// 蛛母：和原版蜘蛛一样只在暗处生成
		SpawnPlacements.register(
				ModEntities.SPIDER_MOTHER,
				SpawnPlacements.Type.ON_GROUND,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
				Monster::checkMonsterSpawnRules
		);

		// 大蛛母：同样只在暗处生成
		SpawnPlacements.register(
				ModEntities.GREAT_SPIDER_MOTHER,
				SpawnPlacements.Type.ON_GROUND,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
				Monster::checkMonsterSpawnRules
		);

		// 巨毒蜘蛛：和原版蜘蛛一样只在暗处（夜晚 / 洞穴）生成
		SpawnPlacements.register(
				ModEntities.GIANT_VENOM_SPIDER,
				SpawnPlacements.Type.ON_GROUND,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
				Monster::checkMonsterSpawnRules
		);
		// 三个尸壳：照原版尸壳的路子，只在地面上、只在暗处（夜里 / 洞穴）生成，白天不自燃
		SpawnPlacements.register(
				ModEntities.BLOOD_HUSK,
				SpawnPlacements.Type.ON_GROUND,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
				Monster::checkMonsterSpawnRules
		);
		SpawnPlacements.register(
				ModEntities.SOLDIER_HUSK,
				SpawnPlacements.Type.ON_GROUND,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
				Monster::checkMonsterSpawnRules
		);
		SpawnPlacements.register(
				ModEntities.HUSK_LORD,
				SpawnPlacements.Type.ON_GROUND,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
				Monster::checkMonsterSpawnRules
		);
		// 三个溺尸：完全照原版溺尸，只在水方块里生成，判定也直接复用原版
		SpawnPlacements.register(
				ModEntities.BLOOD_DROWNED,
				SpawnPlacements.Type.IN_WATER,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
				(type, level, spawnType, pos, random) -> DrownedSpawnRule.check(type, level, spawnType, pos, random)
		);
		SpawnPlacements.register(
				ModEntities.SOLDIER_DROWNED,
				SpawnPlacements.Type.IN_WATER,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
				(type, level, spawnType, pos, random) -> DrownedSpawnRule.check(type, level, spawnType, pos, random)
		);
		SpawnPlacements.register(
				ModEntities.DROWNED_LORD,
				SpawnPlacements.Type.IN_WATER,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
				(type, level, spawnType, pos, random) -> DrownedSpawnRule.check(type, level, spawnType, pos, random)
		);
		// 末影重锤：和原版末影人一样走地表的暗处刷怪规则
		SpawnPlacements.register(
				ModEntities.ENDER_HAMMER,
				SpawnPlacements.Type.ON_GROUND,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
				Monster::checkMonsterSpawnRules
		);
		// 天使末影人：末地没有昼夜，光照判定用「任意光照」那套，和原版末影人在末地一样
		SpawnPlacements.register(
				ModEntities.ANGEL_ENDERMAN,
				SpawnPlacements.Type.ON_GROUND,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
				(type, level, spawnType, pos, random) -> {
					var dim = level.getLevel().dimension();
					// 末地和下界都没有昼夜，光照不构成限制；主世界照常要求暗处
					if (dim == Level.END || dim == Level.NETHER) {
						return Monster.checkAnyLightMonsterSpawnRules(type, level, spawnType, pos, random);
					}
					return Monster.checkMonsterSpawnRules(type, level, spawnType, pos, random);
				}
		);

		FabricDefaultAttributeRegistry.register(
				ModEntities.BLOOD_ZOMBIE,
				Zombie.createAttributes()
						.add(Attributes.MAX_HEALTH, 25.0D)
						.add(Attributes.ATTACK_DAMAGE, 5.0D)
						.add(Attributes.ARMOR, 3.0D)
		);
		FabricDefaultAttributeRegistry.register(
				ModEntities.SOLDIER_ZOMBIE,
				Zombie.createAttributes().add(Attributes.ATTACK_DAMAGE, 4.0D)
		);
		FabricDefaultAttributeRegistry.register(
				ModEntities.ZOMBIE_LORD,
				Zombie.createAttributes().add(Attributes.ATTACK_DAMAGE, 6.0D)
		);
		// 三个尸壳：数值和对应的僵尸完全一致，只是属性基底换成 Husk
		FabricDefaultAttributeRegistry.register(
				ModEntities.BLOOD_HUSK,
				Husk.createAttributes()
						.add(Attributes.MAX_HEALTH, 25.0D)
						.add(Attributes.ATTACK_DAMAGE, 5.0D)
						.add(Attributes.ARMOR, 3.0D)
		);
		FabricDefaultAttributeRegistry.register(
				ModEntities.SOLDIER_HUSK,
				Husk.createAttributes().add(Attributes.ATTACK_DAMAGE, 4.0D)
		);
		FabricDefaultAttributeRegistry.register(
				ModEntities.HUSK_LORD,
				Husk.createAttributes().add(Attributes.ATTACK_DAMAGE, 6.0D)
		);
		// 三个溺尸：数值同样照抄，属性基底换成 Drowned（和 Zombie 的基础值一样）
		FabricDefaultAttributeRegistry.register(
				ModEntities.BLOOD_DROWNED,
				Drowned.createAttributes()
						.add(Attributes.MAX_HEALTH, 25.0D)
						.add(Attributes.ATTACK_DAMAGE, 5.0D)
						.add(Attributes.ARMOR, 3.0D)
		);
		FabricDefaultAttributeRegistry.register(
				ModEntities.SOLDIER_DROWNED,
				Drowned.createAttributes().add(Attributes.ATTACK_DAMAGE, 4.0D)
		);
		FabricDefaultAttributeRegistry.register(
				ModEntities.DROWNED_LORD,
				Drowned.createAttributes().add(Attributes.ATTACK_DAMAGE, 6.0D)
		);
		// 僵王：300 血、16.2 点伤害、10 点护甲、100% 击退抗性
		FabricDefaultAttributeRegistry.register(
				ModEntities.ZOMBIE_KING,
				Zombie.createAttributes()
						.add(Attributes.MAX_HEALTH, ZombieKing.MAX_HEALTH)
						.add(Attributes.ATTACK_DAMAGE, ZombieKing.ATTACK_DAMAGE)
						.add(Attributes.ARMOR, ZombieKing.ARMOR)
						.add(Attributes.KNOCKBACK_RESISTANCE, ZombieKing.KNOCKBACK_RESISTANCE)
						.add(Attributes.MOVEMENT_SPEED, ZombieKing.MOVEMENT_SPEED)
		);
		FabricDefaultAttributeRegistry.register(
				ModEntities.SMALL_SPIDER,
				Spider.createAttributes()
						.add(Attributes.MAX_HEALTH, SmallSpider.MAX_HEALTH)
						.add(Attributes.ATTACK_DAMAGE, SmallSpider.ATTACK_DAMAGE)
		);
		// 蛛母：30 血、3.5 点伤害、2 点护甲
		FabricDefaultAttributeRegistry.register(
				ModEntities.SPIDER_MOTHER,
				Spider.createAttributes()
						.add(Attributes.MAX_HEALTH, SpiderMother.MAX_HEALTH)
						.add(Attributes.ATTACK_DAMAGE, SpiderMother.ATTACK_DAMAGE)
						.add(Attributes.ARMOR, SpiderMother.ARMOR)
		);
		// 大蛛母：48 血、4.5 点伤害、4 点护甲
		FabricDefaultAttributeRegistry.register(
				ModEntities.GREAT_SPIDER_MOTHER,
				Spider.createAttributes()
						.add(Attributes.MAX_HEALTH, GreatSpiderMother.MAX_HEALTH)
						.add(Attributes.ATTACK_DAMAGE, GreatSpiderMother.ATTACK_DAMAGE)
						.add(Attributes.ARMOR, GreatSpiderMother.ARMOR)
		);
		// 巨毒蜘蛛：34 血、5 点伤害、12 点护甲
		FabricDefaultAttributeRegistry.register(
				ModEntities.GIANT_VENOM_SPIDER,
				CaveSpider.createAttributes()
						.add(Attributes.MAX_HEALTH, GiantVenomSpider.MAX_HEALTH)
						.add(Attributes.ATTACK_DAMAGE, GiantVenomSpider.ATTACK_DAMAGE)
						.add(Attributes.ARMOR, GiantVenomSpider.ARMOR)
		);
		FabricDefaultAttributeRegistry.register(
				ModEntities.SKELETON_DEADLY,
				Skeleton.createAttributes()
		);
		FabricDefaultAttributeRegistry.register(
				ModEntities.SMALL_SKELETON,
				Skeleton.createAttributes()
		);
		FabricDefaultAttributeRegistry.register(
				ModEntities.ACE_SNIPER,
				Skeleton.createAttributes()
		);
		// 三个流浪者：属性基底换成 Stray（和 Skeleton 的基础值一样）
		FabricDefaultAttributeRegistry.register(
				ModEntities.STRAY_DEADLY,
				Stray.createAttributes()
		);
		FabricDefaultAttributeRegistry.register(
				ModEntities.SMALL_STRAY,
				Stray.createAttributes()
		);
		FabricDefaultAttributeRegistry.register(
				ModEntities.ACE_STRAY,
				Stray.createAttributes()
		);
		// 三个焦骸：属性基底沿用 Skeleton（和 Stray 的基础值一样）
		FabricDefaultAttributeRegistry.register(
				ModEntities.PARCHED_DEADLY,
				Skeleton.createAttributes()
		);
		FabricDefaultAttributeRegistry.register(
				ModEntities.SMALL_PARCHED,
				Skeleton.createAttributes()
		);
		FabricDefaultAttributeRegistry.register(
				ModEntities.ACE_PARCHED,
				Skeleton.createAttributes()
		);
		FabricDefaultAttributeRegistry.register(
				ModEntities.HELL_CREEPER,
				Creeper.createAttributes()
		);
		// 核能苦力怕：血量 25，其余沿用苦力怕（爆炸威力在实体里自己调大）
		FabricDefaultAttributeRegistry.register(
				ModEntities.NUCLEAR_CREEPER,
				Creeper.createAttributes().add(Attributes.MAX_HEALTH, 25.0D)
		);
		// 鬼怕：领主级，血量 50，其余沿用苦力怕（爆炸威力 6.0 在实体里自己定）
		FabricDefaultAttributeRegistry.register(
				ModEntities.GHOST_CREEPER,
				Creeper.createAttributes().add(Attributes.MAX_HEALTH, GhostCreeper.maxHealth())
		);
		// 僵尸牛：12 血、3 点伤害、移速 0.27，其余沿用原版牛（前期小威胁，不自然生成）
		FabricDefaultAttributeRegistry.register(
				ModEntities.ZOMBIE_COW,
				Cow.createAttributes()
						.add(Attributes.MAX_HEALTH, ZombieCow.MAX_HEALTH)
						.add(Attributes.ATTACK_DAMAGE, ZombieCow.ATTACK_DAMAGE)
						.add(Attributes.MOVEMENT_SPEED, ZombieCow.MOVEMENT_SPEED)
		);
		// 末影重锤：B 级，血 70、攻 20、护甲 6、击退抗性 0.3、移速 0.26
		FabricDefaultAttributeRegistry.register(
				ModEntities.ENDER_HAMMER,
				EnderHammer.createAttributes()
		);
		// 天使末影人：领主，血 100、攻 10、护甲 20、击退抗性 0.5、移速 0.3
		FabricDefaultAttributeRegistry.register(
				ModEntities.ANGEL_ENDERMAN,
				AngelEnderman.createAttributes()
		);
		// 村庄守卫：血 30、攻 5、护甲 4、移速 0.30、索敌 32 格
		FabricDefaultAttributeRegistry.register(
				ModEntities.VILLAGE_GUARD,
				com.lanyue.tools.entity.VillageGuard.createAttributes()
		);
		// 守卫不进原版刷怪表，改成"村庄里按床补人"（见 VillageGuardSpawner）
		com.lanyue.tools.VillageGuardSpawner.register();

		// 血眼僵尸（杂兵）：和地狱苦力怕、骷髅死士同一档，权重 45
		BiomeModifications.addSpawn(
				OVERWORLD_WITHOUT_DESERT_OR_BADLANDS,
				MobCategory.MONSTER,
				ModEntities.BLOOD_ZOMBIE,
				60,
				1,
				3
		);

		// 士兵僵尸（精英）：和核能苦力怕、小骷髅同一档，权重 15
		BiomeModifications.addSpawn(
				OVERWORLD_WITHOUT_DESERT_OR_BADLANDS,
				MobCategory.MONSTER,
				ModEntities.SOLDIER_ZOMBIE,
				20,
				1,
				2
		);

		// 僵尸领主：权重 1，再叠加实体内部 50% 的筛选，折算约 0.1%
		BiomeModifications.addSpawn(
				OVERWORLD_WITHOUT_DESERT_OR_BADLANDS,
				MobCategory.MONSTER,
				ModEntities.ZOMBIE_LORD,
				4,
				1,
				1
		);
		// 三个尸壳：照原版尸壳的老家，只在沙漠 / 恶地生成；权重和数量跟对应的僵尸版一模一样
		BiomeModifications.addSpawn(
				DESERT_OR_BADLANDS,
				MobCategory.MONSTER,
				ModEntities.BLOOD_HUSK,
				45,
				1,
				3
		);
		BiomeModifications.addSpawn(
				DESERT_OR_BADLANDS,
				MobCategory.MONSTER,
				ModEntities.SOLDIER_HUSK,
				15,
				1,
				2
		);
		BiomeModifications.addSpawn(
				DESERT_OR_BADLANDS,
				MobCategory.MONSTER,
				ModEntities.HUSK_LORD,
				4,
				1,
				1
		);
		// 三个溺尸：地盘照原版溺尸（9 个海洋 + 河流 / 冻河 + 滴水石洞）
		// 海里实测太密，权重 45/15 下调到 15/5：约为原来的三分之一，海洋里溺尸系占比约 3.9%
		BiomeModifications.addSpawn(
				DROWNED_BIOMES,
				MobCategory.MONSTER,
				ModEntities.BLOOD_DROWNED,
				15,
				1,
				3
		);
		BiomeModifications.addSpawn(
				DROWNED_BIOMES,
				MobCategory.MONSTER,
				ModEntities.SOLDIER_DROWNED,
				5,
				1,
				2
		);
		BiomeModifications.addSpawn(
				DROWNED_BIOMES,
				MobCategory.MONSTER,
				ModEntities.DROWNED_LORD,
				4,
				1,
				1
		);

		// 王牌狙击手：与僵尸领主相同的生成权重，单只生成；沙漠让给王牌焦骸
		BiomeModifications.addSpawn(
				OVERWORLD_WITHOUT_DESERT_OR_BADLANDS,
				MobCategory.MONSTER,
				ModEntities.ACE_SNIPER,
				4,
				1,
				1
		);

		// 骷髅死士：和血眼僵尸、地狱苦力怕同一档，权重 45，一次 1–2 只；沙漠让给焦骸死士
		BiomeModifications.addSpawn(
				OVERWORLD_WITHOUT_DESERT_OR_BADLANDS,
				MobCategory.MONSTER,
				ModEntities.SKELETON_DEADLY,
				60,
				1,
				2
		);

		// 小骷髅：和士兵僵尸、核能苦力怕同一档，权重 15，一次 1–2 只；沙漠让给小焦骸
		BiomeModifications.addSpawn(
				OVERWORLD_WITHOUT_DESERT_OR_BADLANDS,
				MobCategory.MONSTER,
				ModEntities.SMALL_SKELETON,
				20,
				1,
				2
		);

		// 三个流浪者：地盘 = 全部雪地类陆地群系（雪原、冰原、雪山、冰刺平原…）
		// 权重 15/5/1（和下调后的溺尸同一档）：雪原原本就有 stray 80 权重、一次 4 只，这里不宜再加满档
		BiomeModifications.addSpawn(
				STRAY_BIOMES,
				MobCategory.MONSTER,
				ModEntities.STRAY_DEADLY,
				15,
				1,
				2
		);
		BiomeModifications.addSpawn(
				STRAY_BIOMES,
				MobCategory.MONSTER,
				ModEntities.SMALL_STRAY,
				5,
				1,
				2
		);
		BiomeModifications.addSpawn(
				STRAY_BIOMES,
				MobCategory.MONSTER,
				ModEntities.ACE_STRAY,
				4,
				1,
				1
		);

		// 三个焦骸：沙漠 + 恶地里骷髅系的唯一继承人
		// 先把原版骷髅整个从沙漠 / 恶地的生成表里摘掉，再把我们的骷髅三兄弟从这两片地盘排除，
		// 空出来的生态位由焦骸接手。权重 70 / 25 / 1，比原骷髅三兄弟那档高一些，
		// 大致抵掉被删掉的原版骷髅 100 权重
		BiomeModifications.create(BetterZ1.id("desert_skeleton_removal"))
				.add(ModificationPhase.REMOVALS, PARCHED_BIOMES,
						(selection, ctx) -> ctx.getSpawnSettings()
								.removeSpawnsOfEntityType(EntityType.SKELETON));
		// 恶地原版只有普通僵尸（权重 95）、没有尸壳。这里只把普通僵尸摘掉，
		// 不再补原版尸壳 80(4-4)——补了之后一次刷 4 只的普通尸壳会把血眼尸壳 45(1-3) 彻底盖住，
		// 实测恶地只看得到普通尸壳。摘掉僵尸后，恶地的尸壳位由模组三兄弟接手。
		BiomeModifications.create(BetterZ1.id("badlands_husk"))
				.add(ModificationPhase.REMOVALS, BiomeSelectors.tag(BiomeTags.IS_BADLANDS),
						(selection, ctx) -> ctx.getSpawnSettings()
								.removeSpawnsOfEntityType(EntityType.ZOMBIE));
		BiomeModifications.addSpawn(
				PARCHED_BIOMES,
				MobCategory.MONSTER,
				ModEntities.PARCHED_DEADLY,
				70,
				1,
				3
		);
		BiomeModifications.addSpawn(
				PARCHED_BIOMES,
				MobCategory.MONSTER,
				ModEntities.SMALL_PARCHED,
				25,
				1,
				2
		);
		BiomeModifications.addSpawn(
				PARCHED_BIOMES,
				MobCategory.MONSTER,
				ModEntities.ACE_PARCHED,
				4,
				1,
				1
		);

		// 地狱苦力怕：主世界权重 45（与血眼僵尸、骷髅死士同一档），下界权重 45（下界主力苦力怕）
		BiomeModifications.addSpawn(
				BiomeSelectors.foundInOverworld(),
				MobCategory.MONSTER,
				ModEntities.HELL_CREEPER,
				60,
				1,
				1
		);
		// 地狱苦力怕在下界只去下界荒地，别把诡异森林/绯红森林/灵魂沙峡谷塞满
		BiomeModifications.addSpawn(
				BiomeSelectors.includeByKey(Biomes.NETHER_WASTES),
				MobCategory.MONSTER,
				ModEntities.HELL_CREEPER,
				45,
				1,
				2
		);

		// 核能苦力怕：只在主世界，权重 15（与士兵僵尸、小骷髅同一档），一次 1 只
		BiomeModifications.addSpawn(
				BiomeSelectors.foundInOverworld(),
				MobCategory.MONSTER,
				ModEntities.NUCLEAR_CREEPER,
				20,
				1,
				1
		);

		// 鬼怕：与僵尸领主、王牌狙击手同一档，权重 1、单只生成（实体内部再叠 50% 筛选）
		BiomeModifications.addSpawn(
				BiomeSelectors.foundInOverworld(),
				MobCategory.MONSTER,
				ModEntities.GHOST_CREEPER,
				4,
				1,
				1
		);

		// 蛛母：和血眼僵尸、骷髅死士、地狱苦力怕同一档，权重 45，单只生成（死亡还会放 4 只小蜘蛛）
		BiomeModifications.addSpawn(
				BiomeSelectors.foundInOverworld(),
				MobCategory.MONSTER,
				ModEntities.SPIDER_MOTHER,
				60,
				1,
				1
		);

		// 大蛛母：和士兵僵尸、小骷髅、核能苦力怕、小蜘蛛同一档，权重 15，单只生成
		BiomeModifications.addSpawn(
				BiomeSelectors.foundInOverworld(),
				MobCategory.MONSTER,
				ModEntities.GREAT_SPIDER_MOTHER,
				20,
				1,
				1
		);

		// 小蜘蛛：不自然生成（只能刷怪蛋、指令或蛛母死亡时放出），所以这里不加 addSpawn

		// 巨毒蜘蛛：与僵尸领主、王牌狙击手、鬼怕同一档，权重 1、单只生成
		BiomeModifications.addSpawn(
				BiomeSelectors.foundInOverworld(),
				MobCategory.MONSTER,
				ModEntities.GIANT_VENOM_SPIDER,
				4,
				1,
				1
		);

		// 末影重锤：权重照原版末影人（10），一次 1~2 只——它比末影人硬，别成群
		// 末影重锤：主世界 + 末地 + 下界诡异森林
		BiomeModifications.addSpawn(
				BiomeSelectors.foundInOverworld(),
				MobCategory.MONSTER,
				ModEntities.ENDER_HAMMER,
				10,
				1,
				2
		);
		// 末地：末影重锤 8，仍明显高于天使末影人的 2
		BiomeModifications.addSpawn(
				BiomeSelectors.foundInTheEnd(),
				MobCategory.MONSTER,
				ModEntities.ENDER_HAMMER,
				8,
				1,
				2
		);
		// 下界：只在诡异森林，和末影重锤同一个老家；重锤这里 10 斤过重，降到 4
		BiomeModifications.addSpawn(
				BiomeSelectors.includeByKey(Biomes.WARPED_FOREST),
				MobCategory.MONSTER,
				ModEntities.ENDER_HAMMER,
				4,
				1,
				2
		);

		// 天使末影人：末地是老家，权重 1（末地怪物组末影人 10 + 重锤 8 + 它 1）
		// 原本是 2，实测一整片末地主岛能同时站 3 只，太密了，砍半
		// 再叠加实体内部按维度区分的骰子，末地 60%，主世界与下界 15%
		BiomeModifications.addSpawn(
				BiomeSelectors.foundInTheEnd(),
				MobCategory.MONSTER,
				ModEntities.ANGEL_ENDERMAN,
				1,
				1,
				1
		);
		// 主世界：权重同为 1，但主世界怪物组基数大，实际比末地稀得多
		BiomeModifications.addSpawn(
				BiomeSelectors.foundInOverworld(),
				MobCategory.MONSTER,
				ModEntities.ANGEL_ENDERMAN,
				1,
				1,
				1
		);
		// 主世界：原版末影人权重只有 10（怪物总权 515，占 1.9%），平原逛半天才一两只。
		// 抬到 16，实际密度约为原来的 1.6 倍，占比 3.1%。
		// 蘑菇岛、深暗之域、虚空本来就刷不出末影人，排除掉，避免凭空多出刷怪点；
		// 下界的权重（下界荒地 1、灵魂沙峡谷 1、诡异森林另有一套）一律不动。
		BiomeModifications.create(BetterZ1.id("overworld_enderman_weight"))				.add(ModificationPhase.REMOVALS,
						BiomeSelectors.foundInOverworld()
								.and(BiomeSelectors.excludeByKey(
										Biomes.MUSHROOM_FIELDS, Biomes.DEEP_DARK, Biomes.THE_VOID)),
						(selection, ctx) -> ctx.getSpawnSettings()
								.removeSpawnsOfEntityType(EntityType.ENDERMAN))
				.add(ModificationPhase.ADDITIONS,
						BiomeSelectors.foundInOverworld()
								.and(BiomeSelectors.excludeByKey(
										Biomes.MUSHROOM_FIELDS, Biomes.DEEP_DARK, Biomes.THE_VOID)),
						(selection, ctx) -> ctx.getSpawnSettings()
								.addSpawn(MobCategory.MONSTER,
										new MobSpawnSettings.SpawnerData(EntityType.ENDERMAN, 16, 1, 4)));
		// 诡异森林：原版末影人权重只有 1，重锤 4 会占掉大半，所以把末影人抬到 8 当主角
		BiomeModifications.create(BetterZ1.id("warped_enderman_weight"))
				.add(ModificationPhase.REMOVALS, BiomeSelectors.includeByKey(Biomes.WARPED_FOREST),
						(selection, ctx) -> ctx.getSpawnSettings()
								.removeSpawnsOfEntityType(EntityType.ENDERMAN))
				.add(ModificationPhase.ADDITIONS, BiomeSelectors.includeByKey(Biomes.WARPED_FOREST),
						(selection, ctx) -> ctx.getSpawnSettings()
								.addSpawn(MobCategory.MONSTER,
										new MobSpawnSettings.SpawnerData(EntityType.ENDERMAN, 8, 4, 4)));
		// 诡异森林：末影人 8 + 重锤 4 + 天使 1，天使占比本就很低，再过 15% 骰子约 1%
		BiomeModifications.addSpawn(
				BiomeSelectors.includeByKey(Biomes.WARPED_FOREST),
				MobCategory.MONSTER,
				ModEntities.ANGEL_ENDERMAN,
				1,
				1,
				1
		);

		com.lanyue.tools.enchant.ModEnchantments.register();
		ModItems.register();
		// 建造辅助：/scanstructure 把任意大小的区域扫成结构文件
		com.lanyue.tools.command.ScanStructureCommand.register();
		LOGGER.info("Better Z1 已加载");
	}

	public static ResourceLocation id(String path) {
		return new ResourceLocation(MOD_ID, path);
	}
}


