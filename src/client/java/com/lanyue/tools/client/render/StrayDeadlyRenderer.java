package com.lanyue.tools.client.render;

import com.lanyue.tools.BetterZ1;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.SkeletonRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.monster.AbstractSkeleton;

/**
 * 流浪者三兄弟共用的渲染骨架：模型沿用原版骷髅，
 * 本体贴图换成自己的配色版，外面再套一层各自的破布外衣。
 *
 * <p>三个子类只需要在构造器里把两张贴图传进来，其余一律复用；
 * 贴图走字段而不是编译期常量，子类才能换皮而不必重写渲染流程。</p>
 */
public class StrayDeadlyRenderer extends SkeletonRenderer {
    private static final ResourceLocation TEXTURE = BetterZ1.id("textures/entity/stray_deadly.png");
    private static final ResourceLocation CLOTH = BetterZ1.id("textures/entity/stray_deadly_cloth.png");

    private final ResourceLocation texture;

    public StrayDeadlyRenderer(EntityRendererProvider.Context context) {
        this(context, TEXTURE, CLOTH);
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    protected StrayDeadlyRenderer(EntityRendererProvider.Context context, ResourceLocation texture, ResourceLocation cloth) {
        super(context);
        this.texture = texture;
        this.addLayer(new StrayClothingTintLayer(this, context.getModelSet(), cloth));
    }

    @Override
    public ResourceLocation getTextureLocation(AbstractSkeleton skeleton) {
        return this.texture;
    }
}
