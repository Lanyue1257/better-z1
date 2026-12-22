package com.lanyue.tools.client.render;

import com.lanyue.tools.BetterZ1;
import com.lanyue.tools.entity.AngelEnderman;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

/**
 * 天使末影人的 GeckoLib 模型定义：只告诉 GeckoLib 三个文件在哪。
 * 换模型 / 换贴图 / 换动画都只替换 assets 下的文件，不用改代码。
 */
public class AngelEndermanModel extends GeoModel<AngelEnderman> {

    @Override
    public ResourceLocation getModelResource(AngelEnderman animatable) {
        return BetterZ1.id("geo/angel_enderman.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(AngelEnderman animatable) {
        return BetterZ1.id("textures/entity/angel_enderman.png");
    }

    @Override
    public ResourceLocation getAnimationResource(AngelEnderman animatable) {
        return BetterZ1.id("animations/angel_enderman.animation.json");
    }
}
