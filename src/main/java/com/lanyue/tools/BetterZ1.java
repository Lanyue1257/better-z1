package com.lanyue.tools;

import com.lanyue.tools.entity.GhostCreeper;
import com.lanyue.tools.entity.GiantVenomSpider;
import com.lanyue.tools.entity.GreatSpiderMother;
import com.lanyue.tools.entity.SmallSpider;
import com.lanyue.tools.entity.SpiderMother;
import com.lanyue.tools.entity.ZombieKing;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.CaveSpider;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class BetterZ1 implements ModInitializer {
	public static final String MOD_ID = "better-z1";

	// This logger is used to write text to the console and the log file.
	// It is considered best practice to use your mod id as the logger's name.
	// That way, it's clear which mod wrote info, warnings, and errors.
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		// This code runs as soon as Minecraft is in a mod-load-ready state.
		// However, some things (like resources) may still be uninitialized.
		// Proceed with mild caution.

		ModSounds.register();
		ModEntities.register();
		ModBlocks.register();
		ModParticles.register();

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

		// 血眼僵尸（杂兵）：和地狱苦力怕、骷髅死士同一档，权重 45
		BiomeModifications.addSpawn(
				BiomeSelectors.foundInOverworld(),
				MobCategory.MONSTER,
				ModEntities.BLOOD_ZOMBIE,
				45,
				1,
				3
		);

		// 士兵僵尸（精英）：和核能苦力怕、小骷髅同一档，权重 15
		BiomeModifications.addSpawn(
				BiomeSelectors.foundInOverworld(),
				MobCategory.MONSTER,
				ModEntities.SOLDIER_ZOMBIE,
				15,
				1,
				2
		);

		// 僵尸领主：权重 1，再叠加实体内部 50% 的筛选，折算约 0.1%
		BiomeModifications.addSpawn(
				BiomeSelectors.foundInOverworld(),
				MobCategory.MONSTER,
				ModEntities.ZOMBIE_LORD,
				1,
				1,
				1
		);

		// 王牌狙击手：与僵尸领主相同的生成权重，单只生成
		BiomeModifications.addSpawn(
				BiomeSelectors.foundInOverworld(),
				MobCategory.MONSTER,
				ModEntities.ACE_SNIPER,
				1,
				1,
				1
		);

		// 骷髅死士：和血眼僵尸、地狱苦力怕同一档，权重 45，一次 1–2 只
		BiomeModifications.addSpawn(
				BiomeSelectors.foundInOverworld(),
				MobCategory.MONSTER,
				ModEntities.SKELETON_DEADLY,
				45,
				1,
				2
		);

		// 小骷髅：和士兵僵尸、核能苦力怕同一档，权重 15，一次 1–2 只
		BiomeModifications.addSpawn(
				BiomeSelectors.foundInOverworld(),
				MobCategory.MONSTER,
				ModEntities.SMALL_SKELETON,
				15,
				1,
				2
		);

		// 地狱苦力怕：主世界权重 45（与血眼僵尸、骷髅死士同一档），下界权重 45（下界主力苦力怕）
		BiomeModifications.addSpawn(
				BiomeSelectors.foundInOverworld(),
				MobCategory.MONSTER,
				ModEntities.HELL_CREEPER,
				45,
				1,
				1
		);
		BiomeModifications.addSpawn(
				BiomeSelectors.foundInTheNether(),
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
				15,
				1,
				1
		);

		// 鬼怕：与僵尸领主、王牌狙击手同一档，权重 1、单只生成（实体内部再叠 50% 筛选）
		BiomeModifications.addSpawn(
				BiomeSelectors.foundInOverworld(),
				MobCategory.MONSTER,
				ModEntities.GHOST_CREEPER,
				1,
				1,
				1
		);

		// 蛛母：和血眼僵尸、骷髅死士、地狱苦力怕同一档，权重 45，单只生成（死亡还会放 4 只小蜘蛛）
		BiomeModifications.addSpawn(
				BiomeSelectors.foundInOverworld(),
				MobCategory.MONSTER,
				ModEntities.SPIDER_MOTHER,
				45,
				1,
				1
		);

		// 大蛛母：和士兵僵尸、小骷髅、核能苦力怕、小蜘蛛同一档，权重 15，单只生成
		BiomeModifications.addSpawn(
				BiomeSelectors.foundInOverworld(),
				MobCategory.MONSTER,
				ModEntities.GREAT_SPIDER_MOTHER,
				15,
				1,
				1
		);

		// 小蜘蛛：不自然生成（只能刷怪蛋、指令或蛛母死亡时放出），所以这里不加 addSpawn

		// 巨毒蜘蛛：与僵尸领主、王牌狙击手、鬼怕同一档，权重 1、单只生成
		BiomeModifications.addSpawn(
				BiomeSelectors.foundInOverworld(),
				MobCategory.MONSTER,
				ModEntities.GIANT_VENOM_SPIDER,
				1,
				1,
				1
		);

		com.lanyue.tools.enchant.ModEnchantments.register();
		ModItems.register();
		LOGGER.info("Better Z1 已加载");
	}

	public static ResourceLocation id(String path) {
		return new ResourceLocation(MOD_ID, path);
	}
}


