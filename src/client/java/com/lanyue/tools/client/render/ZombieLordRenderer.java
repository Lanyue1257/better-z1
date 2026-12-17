package com.lanyue.tools.client.render;

import com.lanyue.tools.BetterZ1;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ZombieRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.monster.Zombie;

/**
 * 僵尸领主的渲染器：沿用原版僵尸模型，只把贴图换成专属的深色版本。
 */
public class ZombieLordRenderer extends ZombieRenderer {
    private static final ResourceLocation TEXTURE = BetterZ1.id("textures/entity/zombie_lord.png");

    public ZombieLordRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(Zombie zombie) {
        return TEXTURE;
    }
}
