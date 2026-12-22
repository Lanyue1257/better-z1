package com.lanyue.tools.client.render;

import com.lanyue.tools.BetterZ1;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/**
 * 王牌流浪者的渲染器：沿用流浪者的渲染骨架，
 * 本体换成冷冽的深冰蓝、带黑色护目镜的贴图，外衣也压暗一档。
 */
public class AceStrayRenderer extends StrayDeadlyRenderer {
    private static final ResourceLocation TEXTURE = BetterZ1.id("textures/entity/ace_stray.png");
    private static final ResourceLocation CLOTH = BetterZ1.id("textures/entity/ace_stray_cloth.png");

    public AceStrayRenderer(EntityRendererProvider.Context context) {
        super(context, TEXTURE, CLOTH);
    }
}
