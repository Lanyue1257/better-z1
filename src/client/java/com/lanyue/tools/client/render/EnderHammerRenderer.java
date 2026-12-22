package com.lanyue.tools.client.render;

import com.lanyue.tools.entity.EnderHammer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/**
 * 末影重锤渲染：GeckoLib 骨骼模型 + 专属贴图。
 * 模型 50 像素高（脚底 y=0 到角尖 y=50），× 1.0 = 50/16 ≈ 3.1 格，比末影人略高一点。
 */
public class EnderHammerRenderer extends GeoEntityRenderer<EnderHammer> {

    public EnderHammerRenderer(EntityRendererProvider.Context context) {
        super(context, new EnderHammerModel());
        this.withScale(1.0F);
        this.shadowRadius = 0.75F;
    }
}
