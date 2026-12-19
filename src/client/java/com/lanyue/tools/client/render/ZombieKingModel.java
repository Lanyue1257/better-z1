package com.lanyue.tools.client.render;

import com.lanyue.tools.BetterZ1;
import com.lanyue.tools.entity.ZombieKing;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

/**
 * 僵王的 GeckoLib 模型定义：只负责告诉 GeckoLib 三个文件在哪。
 * 换模型/换贴图/换动画都只需要替换 assets 下的文件，不用改代码。
 */
public class ZombieKingModel extends GeoModel<ZombieKing> {

    @Override
    public ResourceLocation getModelResource(ZombieKing animatable) {
        return BetterZ1.id("geo/zombie_king.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(ZombieKing animatable) {
        return BetterZ1.id("textures/entity/zombie_king.png");
    }

    @Override
    public ResourceLocation getAnimationResource(ZombieKing animatable) {
        return BetterZ1.id("animations/zombie_king.animation.json");
    }
}
