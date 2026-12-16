package com.lanyue.tools.client.render;

import com.lanyue.tools.BetterZ1;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ZombieRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.monster.Zombie;

/** 士兵僵尸：沿用原版僵尸模型，换成军装色的贴图，铁甲由装备层渲染。 */
public class SoldierZombieRenderer extends ZombieRenderer {
    private static final ResourceLocation TEXTURE = BetterZ1.id("textures/entity/soldier_zombie.png");

    public SoldierZombieRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(Zombie entity) {
        return TEXTURE;
    }
}
