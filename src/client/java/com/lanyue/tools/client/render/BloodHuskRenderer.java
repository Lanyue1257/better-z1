package com.lanyue.tools.client.render;

import com.lanyue.tools.BetterZ1;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HuskRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.monster.Zombie;

/** 血眼尸壳：尸壳模型 + 沙色皮肤，眼睛是血红 */
public class BloodHuskRenderer extends HuskRenderer {
    private static final ResourceLocation TEXTURE = BetterZ1.id("textures/entity/blood_husk.png");

    public BloodHuskRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(Zombie entity) {
        return TEXTURE;
    }
}
