package com.lanyue.tools.client.render;

import com.lanyue.tools.BetterZ1;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.SkeletonRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.monster.AbstractSkeleton;

/**
 * 骷髅死士的渲染器：模型和贴图尺寸都沿用原版骷髅，只把贴图换成偏青蓝、带裂纹的版本。
 */
public class SkeletonDeadlyRenderer extends SkeletonRenderer {
    private static final ResourceLocation TEXTURE = BetterZ1.id("textures/entity/skeleton_deadly.png");

    public SkeletonDeadlyRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(AbstractSkeleton skeleton) {
        return TEXTURE;
    }
}
