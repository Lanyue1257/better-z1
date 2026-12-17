package com.lanyue.tools.client.render;

import com.lanyue.tools.BetterZ1;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.CreeperRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.monster.Creeper;

/**
 * 核能苦力怕的渲染器：模型、膨胀动画、充能光环全部沿用原版，只换黄绿贴图，
 * 并叠一层 {@link EyesLayer} 让眼睛真正发光（RenderType.eyes 不吃光照，黑夜里也是亮的）。
 */
public class NuclearCreeperRenderer extends CreeperRenderer {
    private static final ResourceLocation TEXTURE = BetterZ1.id("textures/entity/nuclear_creeper.png");
    private static final ResourceLocation EYES = BetterZ1.id("textures/entity/nuclear_creeper_eyes.png");

    public NuclearCreeperRenderer(EntityRendererProvider.Context context) {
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
