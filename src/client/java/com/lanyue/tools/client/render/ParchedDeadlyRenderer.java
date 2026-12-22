package com.lanyue.tools.client.render;

import com.lanyue.tools.BetterZ1;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.SkeletonRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.monster.AbstractSkeleton;

/**
 * 焦骸三兄弟共用的渲染骨架：模型沿用原版骷髅，
 * 本体贴图换成沙化配色，外面再套一层各自的破烂缠布。
 *
 * <p>和流浪者那套一模一样，只是换了一组贴图；破布层直接复用
 * {@link StrayClothingTintLayer}（骨骼几何相同，只有贴图不同）。</p>
 */
public class ParchedDeadlyRenderer extends SkeletonRenderer {
    private static final ResourceLocation TEXTURE = BetterZ1.id("textures/entity/parched_deadly.png");
    private static final ResourceLocation CLOTH = BetterZ1.id("textures/entity/parched_deadly_cloth.png");

    private final ResourceLocation texture;

    public ParchedDeadlyRenderer(EntityRendererProvider.Context context) {
        this(context, TEXTURE, CLOTH);
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    protected ParchedDeadlyRenderer(EntityRendererProvider.Context context, ResourceLocation texture, ResourceLocation cloth) {
        super(context);
        this.texture = texture;
        this.addLayer(new StrayClothingTintLayer(this, context.getModelSet(), cloth));
    }

    @Override
    public ResourceLocation getTextureLocation(AbstractSkeleton skeleton) {
        return this.texture;
    }
}
