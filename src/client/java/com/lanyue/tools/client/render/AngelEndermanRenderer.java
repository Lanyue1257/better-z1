package com.lanyue.tools.client.render;

import com.lanyue.tools.entity.AngelEnderman;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/**
 * 天使末影人的渲染器：模型本身 64 像素高（≈4 格），按 1:1 渲染，
 * 影子放大到 0.9 匹配 1.2 宽的碰撞箱。
 *
 * <p>另挂一层自发光层，读取 textures/entity/angel_enderman_glowmask.png，
 * 让紫眼睛在暗处也亮（遮罩里只有眼睛那 6 个像素是实心的）。</p>
 */
public class AngelEndermanRenderer extends GeoEntityRenderer<AngelEnderman> {

    public AngelEndermanRenderer(EntityRendererProvider.Context context) {
        super(context, new AngelEndermanModel());
        this.withScale(1.0F);
        this.shadowRadius = 0.9F;
        this.addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }
}
