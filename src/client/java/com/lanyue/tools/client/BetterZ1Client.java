package com.lanyue.tools.client;

import com.lanyue.tools.ModEntities;
import com.lanyue.tools.client.render.BloodZombieRenderer;
import com.lanyue.tools.client.render.SoldierZombieRenderer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

public class BetterZ1Client implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		EntityRendererRegistry.register(ModEntities.BLOOD_ZOMBIE, BloodZombieRenderer::new);
		EntityRendererRegistry.register(ModEntities.SOLDIER_ZOMBIE, SoldierZombieRenderer::new);
	}
}
