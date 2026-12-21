package com.lanyue.tools.client.particle;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * 贴地扩散的冲击波环：水平四边形，加色混合，中心固定不动、半径随时间长大并淡出。
 */
public class ShockwaveParticle extends Particle {

    private static final ResourceLocation TEX =
            new ResourceLocation("better-z1", "textures/particle/shockwave.png");

    /** 自定义渲染：加色混合 + 关深度写入 + 关背面剔除，光照全亮 */
    public static final ParticleRenderType RENDER_TYPE = new ParticleRenderType() {
        @Override
        public void begin(BufferBuilder buffer, TextureManager textureManager) {
            RenderSystem.depthMask(false);
            RenderSystem.enableBlend();
            RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
            RenderSystem.disableCull();
            RenderSystem.setShader(GameRenderer::getPositionColorTexLightmapShader);
            RenderSystem.setShaderTexture(0, TEX);
            buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP);
        }

        @Override
        public void end(Tesselator tesselator) {
            tesselator.end();
            RenderSystem.enableCull();
            RenderSystem.depthMask(true);
            RenderSystem.disableBlend();
            RenderSystem.defaultBlendFunc();
        }
    };

    private final float maxRadius;

    private ShockwaveParticle(ClientLevel level, double x, double y, double z, float maxRadius, int life) {
        super(level, x, y, z);
        this.maxRadius = maxRadius;
        this.lifetime = life;
        this.gravity = 0.0F;
        this.xd = 0.0D;
        this.yd = 0.0D;
        this.zd = 0.0D;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return RENDER_TYPE;
    }

    @Override
    public void render(VertexConsumer vc, Camera camera, float partialTick) {
        float t = Mth.clamp(((float) this.age + partialTick) / (float) this.lifetime, 0.0F, 1.0F);
        float radius = this.maxRadius * (0.12F + 0.88F * t);
        float alpha = (1.0F - t) * (1.0F - t);
        if (alpha <= 0.01F) {
            return;
        }
        float px = (float) (Mth.lerp(partialTick, this.xo, this.x) - camera.getPosition().x);
        float py = (float) (Mth.lerp(partialTick, this.yo, this.y) - camera.getPosition().y);
        float pz = (float) (Mth.lerp(partialTick, this.zo, this.z) - camera.getPosition().z);

        float r = 1.0F;
        float g = 0.26F;
        float b = 0.18F;
        int light = 0xF000F0;

        vc.vertex(px - radius, py, pz - radius).color(r, g, b, alpha).uv(0.0F, 0.0F).uv2(light).endVertex();
        vc.vertex(px + radius, py, pz - radius).color(r, g, b, alpha).uv(1.0F, 0.0F).uv2(light).endVertex();
        vc.vertex(px + radius, py, pz + radius).color(r, g, b, alpha).uv(1.0F, 1.0F).uv2(light).endVertex();
        vc.vertex(px - radius, py, pz + radius).color(r, g, b, alpha).uv(0.0F, 1.0F).uv2(light).endVertex();
    }

    public static class Provider implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level,
                                       double x, double y, double z,
                                       double dx, double dy, double dz) {
            float radius = 3.6F + (float) (level.random.nextDouble() * 1.6D);
            int life = 18 + level.random.nextInt(8);
            return new ShockwaveParticle(level, x, y, z, radius, life);
        }
    }
}
