package com.lanyue.tools.client;

import com.lanyue.tools.ModEntities;
import com.lanyue.tools.client.render.AceSniperRenderer;
import com.lanyue.tools.client.render.BloodZombieRenderer;
import com.lanyue.tools.client.render.SkeletonDeadlyRenderer;
import com.lanyue.tools.client.render.SmallSkeletonRenderer;
import com.lanyue.tools.client.render.SoldierZombieRenderer;
import com.lanyue.tools.client.render.ZombieLordRenderer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

public class BetterZ1Client implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		EntityRendererRegistry.register(ModEntities.BLOOD_ZOMBIE, BloodZombieRenderer::new);
		EntityRendererRegistry.register(ModEntities.SOLDIER_ZOMBIE, SoldierZombieRenderer::new);
		EntityRendererRegistry.register(ModEntities.ZOMBIE_LORD, ZombieLordRenderer::new);
		EntityRendererRegistry.register(ModEntities.SKELETON_DEADLY, SkeletonDeadlyRenderer::new);
		EntityRendererRegistry.register(ModEntities.SMALL_SKELETON, SmallSkeletonRenderer::new);
		EntityRendererRegistry.register(ModEntities.ACE_SNIPER, AceSniperRenderer::new);
	}
}

