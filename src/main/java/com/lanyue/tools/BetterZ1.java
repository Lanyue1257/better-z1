package com.lanyue.tools;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.monster.Zombie;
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

		ModEntities.register();
		ModBlocks.register();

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

		FabricDefaultAttributeRegistry.register(
				ModEntities.BLOOD_ZOMBIE,
				Zombie.createAttributes().add(Attributes.ATTACK_DAMAGE, 4.0D)
		);
		FabricDefaultAttributeRegistry.register(
				ModEntities.SOLDIER_ZOMBIE,
				Zombie.createAttributes().add(Attributes.ATTACK_DAMAGE, 4.0D)
		);
		FabricDefaultAttributeRegistry.register(
				ModEntities.ZOMBIE_LORD,
				Zombie.createAttributes().add(Attributes.ATTACK_DAMAGE, 6.0D)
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

		// 血眼僵尸（杂兵）：权重 60，约占夜间怪物的 10%，是士兵僵尸的两倍多
		BiomeModifications.addSpawn(
				BiomeSelectors.foundInOverworld(),
				MobCategory.MONSTER,
				ModEntities.BLOOD_ZOMBIE,
				60,
				1,
				3
		);

		// 士兵僵尸（精英）：权重 28，按原版怪物池总量折算约占 5%
		BiomeModifications.addSpawn(
				BiomeSelectors.foundInOverworld(),
				MobCategory.MONSTER,
				ModEntities.SOLDIER_ZOMBIE,
				28,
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

		// 骷髅死士：和血眼僵尸同一档，权重 45（约 7.5%），一次 1–2 只
		BiomeModifications.addSpawn(
				BiomeSelectors.foundInOverworld(),
				MobCategory.MONSTER,
				ModEntities.SKELETON_DEADLY,
				45,
				1,
				2
		);

		// 小骷髅：远程火力猛但只有 15 血，权重 15（约 2.6%），一次 1–2 只
		BiomeModifications.addSpawn(
				BiomeSelectors.foundInOverworld(),
				MobCategory.MONSTER,
				ModEntities.SMALL_SKELETON,
				15,
				1,
				2
		);

		ModItems.register();
		LOGGER.info("Better Z1 已加载");
	}

	public static ResourceLocation id(String path) {
		return new ResourceLocation(MOD_ID, path);
	}
}
