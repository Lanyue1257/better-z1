package com.lanyue.tools.client.render;

import com.lanyue.tools.BetterZ1;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HuskRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.monster.Zombie;

/** 士兵尸壳：尸壳模型，铁甲和铁剑由装备层渲染 */
public class SoldierHuskRenderer extends HuskRenderer {
    private static final ResourceLocation TEXTURE = BetterZ1.id("textures/entity/soldier_husk.png");

    public SoldierHuskRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(Zombie entity) {
        return TEXTURE;
    }
}
