package com.lanyue.tools.client.render;

import com.lanyue.tools.BetterZ1;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ZombieRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.monster.Zombie;

/** Uses Minecraft's normal zombie model with a texture whose eyes are red. */
public class BloodZombieRenderer extends ZombieRenderer {
    private static final ResourceLocation TEXTURE = BetterZ1.id("textures/entity/blood_zombie.png");

    public BloodZombieRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(Zombie entity) {
        return TEXTURE;
    }
}
