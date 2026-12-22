package com.lanyue.tools.client.render;

import com.lanyue.tools.BetterZ1;
import com.lanyue.tools.entity.BloodDrowned;
import net.minecraft.client.model.DrownedModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.AbstractZombieRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.monster.Zombie;

/**
 * 血眼溺尸：溺尸模型 + 溺尸的破外衣层，
 * 身体贴图和外衣贴图都换成自己的配色版。
 */
public class BloodDrownedRenderer extends AbstractZombieRenderer<BloodDrowned, DrownedModel<BloodDrowned>> {
    private static final ResourceLocation TEXTURE = BetterZ1.id("textures/entity/blood_drowned.png");
    private static final ResourceLocation OUTER_TEXTURE = new ResourceLocation("minecraft", "textures/entity/zombie/drowned_outer_layer.png");

    public BloodDrownedRenderer(EntityRendererProvider.Context context) {
        super(context,
                new DrownedModel<>(context.bakeLayer(ModelLayers.DROWNED)),
                new DrownedModel<>(context.bakeLayer(ModelLayers.DROWNED_INNER_ARMOR)),
                new DrownedModel<>(context.bakeLayer(ModelLayers.DROWNED_OUTER_ARMOR)));
        this.addLayer(new DrownedOuterTintLayer<>(this, context.getModelSet(), OUTER_TEXTURE));
    }

    @Override
    public ResourceLocation getTextureLocation(Zombie entity) {
        return TEXTURE;
    }
}
