package com.lanyue.tools.client.render;

import com.lanyue.tools.BetterZ1;
import net.minecraft.client.renderer.entity.CowRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.Cow;

/** 僵尸牛：用原版牛的模型，只换成腐化贴图（身体发绿发灰、眼睛血红） */
public class ZombieCowRenderer extends CowRenderer {
    private static final ResourceLocation TEXTURE = BetterZ1.id("textures/entity/zombie_cow.png");

    public ZombieCowRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(Cow entity) {
        return TEXTURE;
    }
}
