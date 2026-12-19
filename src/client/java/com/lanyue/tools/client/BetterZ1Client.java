package com.lanyue.tools.client;

import com.lanyue.tools.ModEntities;
import com.lanyue.tools.client.render.AceSniperRenderer;
import com.lanyue.tools.client.render.BloodZombieRenderer;
import com.lanyue.tools.client.render.GhostCreeperRenderer;
import com.lanyue.tools.client.render.GiantVenomSpiderRenderer;
import com.lanyue.tools.client.render.GreatSpiderMotherRenderer;
import com.lanyue.tools.client.render.HellCreeperRenderer;
import com.lanyue.tools.client.render.NuclearCreeperRenderer;
import com.lanyue.tools.client.render.NuclearTntRenderer;
import com.lanyue.tools.client.render.SkeletonDeadlyRenderer;
import com.lanyue.tools.client.render.SmallSkeletonRenderer;
import com.lanyue.tools.client.render.SmallSpiderRenderer;
import com.lanyue.tools.client.render.SpiderMotherRenderer;
import com.lanyue.tools.client.render.SoldierZombieRenderer;
import com.lanyue.tools.client.render.ZombieKingRenderer;
import com.lanyue.tools.client.render.ZombieLordRenderer;
import com.lanyue.tools.client.render.WitherTntRenderer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

public class BetterZ1Client implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		EntityRendererRegistry.register(ModEntities.BLOOD_ZOMBIE, BloodZombieRenderer::new);
		EntityRendererRegistry.register(ModEntities.SOLDIER_ZOMBIE, SoldierZombieRenderer::new);
		EntityRendererRegistry.register(ModEntities.ZOMBIE_LORD, ZombieLordRenderer::new);
		EntityRendererRegistry.register(ModEntities.ZOMBIE_KING, ZombieKingRenderer::new);
		EntityRendererRegistry.register(ModEntities.SKELETON_DEADLY, SkeletonDeadlyRenderer::new);
		EntityRendererRegistry.register(ModEntities.SMALL_SKELETON, SmallSkeletonRenderer::new);
		EntityRendererRegistry.register(ModEntities.ACE_SNIPER, AceSniperRenderer::new);
		EntityRendererRegistry.register(ModEntities.HELL_CREEPER, HellCreeperRenderer::new);
		EntityRendererRegistry.register(ModEntities.NUCLEAR_CREEPER, NuclearCreeperRenderer::new);
		EntityRendererRegistry.register(ModEntities.NUCLEAR_TNT, NuclearTntRenderer::new);
		EntityRendererRegistry.register(ModEntities.WITHER_TNT, WitherTntRenderer::new);
		EntityRendererRegistry.register(ModEntities.GHOST_CREEPER, GhostCreeperRenderer::new);
		EntityRendererRegistry.register(ModEntities.SMALL_SPIDER, SmallSpiderRenderer::new);
		EntityRendererRegistry.register(ModEntities.SPIDER_MOTHER, SpiderMotherRenderer::new);
		EntityRendererRegistry.register(ModEntities.GREAT_SPIDER_MOTHER, GreatSpiderMotherRenderer::new);
		EntityRendererRegistry.register(ModEntities.GIANT_VENOM_SPIDER, GiantVenomSpiderRenderer::new);
	}
}



