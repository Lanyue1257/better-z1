package com.lanyue.tools.client.render;

import com.lanyue.tools.entity.WitherPrimedTnt;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

/** 凋零TNT 实体的渲染器：逻辑全在父类，只是绑定到凋零TNT 实体上 */
public class WitherTntRenderer extends NuclearTntRenderer<WitherPrimedTnt> {
    public WitherTntRenderer(EntityRendererProvider.Context context) {
        super(context);
    }
}
