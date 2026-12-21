package com.lanyue.tools;

import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;

/** 自定义粒子：僵王落地砸出来的冲击波环 */
public class ModParticles {

    public static final SimpleParticleType SHOCKWAVE = FabricParticleTypes.simple(true);

    public static void register() {
        Registry.register(BuiltInRegistries.PARTICLE_TYPE, BetterZ1.id("shockwave"), SHOCKWAVE);
    }
}
