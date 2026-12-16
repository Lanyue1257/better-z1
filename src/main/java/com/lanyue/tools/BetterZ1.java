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

		FabricDefaultAttributeRegistry.register(
				ModEntities.BLOOD_ZOMBIE,
				Zombie.createAttributes().add(Attributes.ATTACK_DAMAGE, 4.0D)
		);
		FabricDefaultAttributeRegistry.register(
				ModEntities.SOLDIER_ZOMBIE,
				Zombie.createAttributes().add(Attributes.ATTACK_DAMAGE, 4.0D)
		);

		// 血眼僵尸（杂兵）：权重 12，约占夜间怪物的 2.5%
		BiomeModifications.addSpawn(
				BiomeSelectors.foundInOverworld(),
				MobCategory.MONSTER,
				ModEntities.BLOOD_ZOMBIE,
				12,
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

		ModItems.register();
		LOGGER.info("Better Z1 已加载");
	}

	public static ResourceLocation id(String path) {
		return new ResourceLocation(MOD_ID, path);
	}
}
