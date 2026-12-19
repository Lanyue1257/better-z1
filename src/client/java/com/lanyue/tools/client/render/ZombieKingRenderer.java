package com.lanyue.tools.client.render;

import com.lanyue.tools.entity.ZombieKing;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/**
 * 僵王渲染：GeckoLib 骨骼模型 + 专属贴图。
 * 模型本体（脚底 y=0 到王冠尖角 y=30）共 30 像素高，× 1.6 ≈ 48 像素 = 3 格高。
 */
public class ZombieKingRenderer extends GeoEntityRenderer<ZombieKing> {
    /** 模型含王冠共 30 像素高，× 1.6 ≈ 48 像素 = 3 格 */
    private static final float MODEL_SCALE = 1.6F;

    public ZombieKingRenderer(EntityRendererProvider.Context context) {
        super(context, new ZombieKingModel());
        this.withScale(MODEL_SCALE);
        this.shadowRadius = 0.6F;
        this.addRenderLayer(new ZombieKingGlowLayer(this));
    }
}
