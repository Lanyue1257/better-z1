package com.lanyue.tools.client.render;

import com.lanyue.tools.BetterZ1;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/**
 * 王牌焦骸的渲染器：沿用焦骸的渲染骨架，
 * 本体换成焦褐发黑的干骨、眼窝一点暗红，缠布也压暗一档。
 */
public class AceParchedRenderer extends ParchedDeadlyRenderer {
    private static final ResourceLocation TEXTURE = BetterZ1.id("textures/entity/ace_parched.png");
    private static final ResourceLocation CLOTH = BetterZ1.id("textures/entity/ace_parched_cloth.png");

    public AceParchedRenderer(EntityRendererProvider.Context context) {
        super(context, TEXTURE, CLOTH);
    }
}
