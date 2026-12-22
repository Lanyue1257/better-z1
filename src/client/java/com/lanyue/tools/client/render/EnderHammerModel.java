package com.lanyue.tools.client.render;

import com.lanyue.tools.BetterZ1;
import com.lanyue.tools.entity.EnderHammer;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

/**
 * 末影重锤的 GeckoLib 模型定义：只告诉 GeckoLib 三个文件在哪。
 * 换模型 / 换贴图 / 换动画都只替换 assets 下的文件，不用改代码。
 */
public class EnderHammerModel extends GeoModel<EnderHammer> {

    @Override
    public ResourceLocation getModelResource(EnderHammer animatable) {
        return BetterZ1.id("geo/ender_hammer.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(EnderHammer animatable) {
        return BetterZ1.id("textures/entity/ender_hammer.png");
    }

    @Override
    public ResourceLocation getAnimationResource(EnderHammer animatable) {
        return BetterZ1.id("animations/ender_hammer.animation.json");
    }
}
