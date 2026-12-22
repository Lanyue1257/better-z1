package com.lanyue.tools.client.render;

import com.lanyue.tools.BetterZ1;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HuskRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.monster.Zombie;

/** 尸壳领主：尸壳模型，金甲和金剑由装备层渲染 */
public class HuskLordRenderer extends HuskRenderer {
    private static final ResourceLocation TEXTURE = BetterZ1.id("textures/entity/husk_lord.png");

    public HuskLordRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(Zombie entity) {
        return TEXTURE;
    }
}
