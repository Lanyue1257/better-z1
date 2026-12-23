package com.lanyue.tools.client;

import com.lanyue.tools.ModEntities;
import com.lanyue.tools.client.render.AceSniperRenderer;
import com.lanyue.tools.client.render.AceStrayRenderer;
import com.lanyue.tools.client.render.AceParchedRenderer;
import com.lanyue.tools.client.render.ParchedDeadlyRenderer;
import com.lanyue.tools.client.render.SmallParchedRenderer;
import com.lanyue.tools.client.render.SmallStrayRenderer;
import com.lanyue.tools.client.render.StrayDeadlyRenderer;
import com.lanyue.tools.client.render.BloodHuskRenderer;
import com.lanyue.tools.client.render.BloodZombieRenderer;
import com.lanyue.tools.client.render.HuskLordRenderer;
import com.lanyue.tools.client.render.BloodDrownedRenderer;
import com.lanyue.tools.client.render.SoldierDrownedRenderer;
import com.lanyue.tools.client.render.DrownedLordRenderer;
import com.lanyue.tools.client.render.SoldierHuskRenderer;
import com.lanyue.tools.client.render.GhostCreeperRenderer;
import com.lanyue.tools.client.render.GiantVenomSpiderRenderer;
import com.lanyue.tools.client.render.GreatSpiderMotherRenderer;
import com.lanyue.tools.client.render.HellCreeperRenderer;
import com.lanyue.tools.client.render.NuclearCreeperRenderer;
import com.lanyue.tools.client.render.NuclearTntRenderer;
import com.lanyue.tools.client.render.ReinerBossBar;
import com.lanyue.tools.client.render.SkeletonDeadlyRenderer;
import com.lanyue.tools.client.render.SmallSkeletonRenderer;
import com.lanyue.tools.client.render.SmallSpiderRenderer;
import com.lanyue.tools.client.render.SpiderMotherRenderer;
import com.lanyue.tools.client.render.SoldierHuskRenderer;
import com.lanyue.tools.client.render.SoldierZombieRenderer;
import com.lanyue.tools.client.render.ZombieKingRenderer;
import com.lanyue.tools.client.render.ZombieCowRenderer;
import com.lanyue.tools.client.render.EnderHammerRenderer;
import com.lanyue.tools.client.render.AngelEndermanRenderer;
import com.lanyue.tools.client.render.HolyOrbRenderer;
import com.lanyue.tools.client.render.ZombieLordRenderer;
import com.lanyue.tools.client.render.WitherTntRenderer;
import com.lanyue.tools.client.render.VillageGuardModel;
import com.lanyue.tools.client.render.VillageGuardRenderer;
import com.lanyue.tools.client.particle.ShockwaveParticle;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;

public class BetterZ1Client implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		EntityRendererRegistry.register(ModEntities.BLOOD_ZOMBIE, BloodZombieRenderer::new);
		EntityRendererRegistry.register(ModEntities.BLOOD_HUSK, BloodHuskRenderer::new);
		EntityRendererRegistry.register(ModEntities.SOLDIER_ZOMBIE, SoldierZombieRenderer::new);
		EntityRendererRegistry.register(ModEntities.SOLDIER_HUSK, SoldierHuskRenderer::new);
		EntityRendererRegistry.register(ModEntities.ZOMBIE_LORD, ZombieLordRenderer::new);
		EntityRendererRegistry.register(ModEntities.HUSK_LORD, HuskLordRenderer::new);
		EntityRendererRegistry.register(ModEntities.BLOOD_DROWNED, BloodDrownedRenderer::new);
		EntityRendererRegistry.register(ModEntities.SOLDIER_DROWNED, SoldierDrownedRenderer::new);
		EntityRendererRegistry.register(ModEntities.DROWNED_LORD, DrownedLordRenderer::new);
		EntityRendererRegistry.register(ModEntities.ZOMBIE_KING, ZombieKingRenderer::new);
		EntityRendererRegistry.register(ModEntities.SKELETON_DEADLY, SkeletonDeadlyRenderer::new);
		EntityRendererRegistry.register(ModEntities.SMALL_SKELETON, SmallSkeletonRenderer::new);
		EntityRendererRegistry.register(ModEntities.ACE_SNIPER, AceSniperRenderer::new);
		EntityRendererRegistry.register(ModEntities.STRAY_DEADLY, StrayDeadlyRenderer::new);
		EntityRendererRegistry.register(ModEntities.SMALL_STRAY, SmallStrayRenderer::new);
		EntityRendererRegistry.register(ModEntities.ACE_STRAY, AceStrayRenderer::new);
		EntityRendererRegistry.register(ModEntities.PARCHED_DEADLY, ParchedDeadlyRenderer::new);
		EntityRendererRegistry.register(ModEntities.SMALL_PARCHED, SmallParchedRenderer::new);
		EntityRendererRegistry.register(ModEntities.ACE_PARCHED, AceParchedRenderer::new);
		EntityRendererRegistry.register(ModEntities.HELL_CREEPER, HellCreeperRenderer::new);
		EntityRendererRegistry.register(ModEntities.NUCLEAR_CREEPER, NuclearCreeperRenderer::new);
		EntityRendererRegistry.register(ModEntities.NUCLEAR_TNT, NuclearTntRenderer::new);
		EntityRendererRegistry.register(ModEntities.WITHER_TNT, WitherTntRenderer::new);
		EntityRendererRegistry.register(ModEntities.GHOST_CREEPER, GhostCreeperRenderer::new);
		EntityRendererRegistry.register(ModEntities.SMALL_SPIDER, SmallSpiderRenderer::new);
		EntityRendererRegistry.register(ModEntities.SPIDER_MOTHER, SpiderMotherRenderer::new);
		EntityRendererRegistry.register(ModEntities.GREAT_SPIDER_MOTHER, GreatSpiderMotherRenderer::new);
		EntityRendererRegistry.register(ModEntities.GIANT_VENOM_SPIDER, GiantVenomSpiderRenderer::new);
		EntityRendererRegistry.register(ModEntities.ZOMBIE_COW, ZombieCowRenderer::new);
		EntityRendererRegistry.register(ModEntities.ENDER_HAMMER, EnderHammerRenderer::new);
		EntityRendererRegistry.register(ModEntities.ANGEL_ENDERMAN, AngelEndermanRenderer::new);
		EntityRendererRegistry.register(ModEntities.HOLY_ORB, HolyOrbRenderer::new);
		// 村庄守卫：自己排的村民比例模型，得先登记这一层
		EntityModelLayerRegistry.registerModelLayer(VillageGuardModel.LAYER, VillageGuardModel::createBodyLayer);
		EntityRendererRegistry.register(ModEntities.VILLAGE_GUARD, VillageGuardRenderer::new);

		ReinerBossBar.register();

		// 冲击波粒子
		ParticleFactoryRegistry.getInstance().register(
				com.lanyue.tools.ModParticles.SHOCKWAVE, new ShockwaveParticle.Provider());

		// 跃起下劈落地瞬间震屏
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			ScreenShake.tick();
			if (client.level == null || client.player == null) {
				return;
			}
			for (net.minecraft.world.entity.Entity e : client.level.entitiesForRendering()) {
				if (!(e instanceof com.lanyue.tools.entity.ZombieKing king)) {
					continue;
				}
				int left = king.getSkillTicks();
				if (left >= 26 && left <= 30 && "leap_slam".equals(king.getSkillAnim())) {
					double dist = king.distanceTo(client.player);
					if (dist < 20.0D) {
						ScreenShake.trigger((float) (0.32D * (1.0D - dist / 20.0D)));
					}
				}
			}
		});
	}
}



