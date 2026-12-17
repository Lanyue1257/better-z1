package com.lanyue.tools.client.render;

import com.lanyue.tools.BetterZ1;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.CreeperRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.monster.Creeper;

/**
 * 鬼怕的渲染器：模型和膨胀动画沿用原版苦力怕，贴图换成紫黑，
 * 再叠一层 EyesLayer 让眼睛真正发紫光。
 */
public class GhostCreeperRenderer extends CreeperRenderer {
    private static final ResourceLocation TEXTURE = BetterZ1.id("textures/entity/ghost_creeper.png");
    private static final ResourceLocation EYES = BetterZ1.id("textures/entity/ghost_creeper_eyes.png");

    public GhostCreeperRenderer(EntityRendererProvider.Context context) {
        super(context);
        addLayer(new EyesLayer<>(this) {
            @Override
            public RenderType renderType() {
                return RenderType.eyes(EYES);
            }
        });
    }

    @Override
    public ResourceLocation getTextureLocation(Creeper creeper) {
        return TEXTURE;
    }
}
