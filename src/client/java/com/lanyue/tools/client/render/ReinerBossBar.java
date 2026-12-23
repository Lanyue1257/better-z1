package com.lanyue.tools.client.render;

import com.lanyue.tools.entity.ZombieKing;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

/**
 * 莱纳布朗（Reiner Braun）的自定义 Boss 血条。
 * 纯客户端渲染：血量直接读实体（服务端已同步），不需要任何网络包。
 *
 * 贴图 720x221，渲染时整体缩小一半 -> GUI 上 360x110。
 * 血槽在贴图里的横坐标范围是 SLOT_X1 ~ SLOT_X2，掉血从右往左缩。
 */
public final class ReinerBossBar {

    private static final ResourceLocation TEX_FULL =
            new ResourceLocation("better-z1", "textures/gui/reiner_bar_full.png");
    private static final ResourceLocation TEX_EMPTY =
            new ResourceLocation("better-z1", "textures/gui/reiner_bar_empty.png");

    private static final int TEX_W = 720;
    private static final int TEX_H = 221;
    /** GUI 上显示多宽（原版原版 boss 条是 182，这里略宽一点） */
    private static final int BAR_W = 140;
    private static final float SCALE = BAR_W / (float) TEX_W;
    private static final int BAR_H = Math.round(TEX_H * SCALE);   // ~58

    /** 血槽内区（贴图坐标） */
    private static final int SLOT_X1 = 97;
    private static final int SLOT_X2 = 620;
    private static final int SLOT_Y1 = 86;
    private static final int SLOT_Y2 = 122;

    /** 顶部留白：血条整体贴屏幕顶部，尽量别挡视线 */
    private static final int BAR_Y = 6;
    /**
     * 原版 Boss 血条（凋零、末影龙…）每帧显示了几条，由 BossHealthOverlayMixin 每帧写入。
     * 原版从 y=12 开始，每条高 19；只要场上有原版 Boss，我们就把自己的血条让到它们下面。
     */
    private static int vanillaBossCount = 0;
    /** 名字颜色：朱红 #FF6B5A，不带任何阴影 */
    private static final int NAME_COLOR = 0xFFFF6B5A;
    private static final Component NAME =
            Component.literal("莱纳 布朗").withStyle(ChatFormatting.BOLD);

    /** 残影用的滞后血量 */
    private static float lag = 1.0F;
    private static int lastEntityId = -1;

    private ReinerBossBar() {
    }

    public static void register() {
        HudRenderCallback.EVENT.register(ReinerBossBar::onHudRender);
    }

    /** 每帧由 BossHealthOverlayMixin 写入：屏幕顶部当前有几条原版 Boss 血条 */
    public static void setVanillaBossCount(int count) {
        vanillaBossCount = count;
    }

    private static void onHudRender(GuiGraphics gui, float tickDelta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.options.hideGui) {
            return;
        }

        ZombieKing king = findKing(mc);
        if (king == null) {
            lastEntityId = -1;
            lag = 1.0F;
            return;
        }

        float progress = Mth.clamp(king.getHealth() / king.getMaxHealth(), 0.0F, 1.0F);

        if (king.getId() != lastEntityId) {
            lastEntityId = king.getId();
            lag = progress;
        }
        // 残影缓慢回落
        lag = Math.max(progress, lag - 0.006F);

        int screenW = gui.guiWidth();
        int x = (screenW - BAR_W) / 2;
        // 原版 Boss（凋零/末影龙）习惯性霸占顶部，这里给它让位，避免两条血条叠在一起
        int y = vanillaBossCount > 0 ? 12 + 19 * vanillaBossCount + 4 : BAR_Y;

        // 残血整条轻微颤抖
        if (progress <= 0.25F) {
            double t = (System.currentTimeMillis() % 100000L) / 55.0;
            x += (int) Math.round(Math.sin(t) * 1.5);
        }

        drawBar(gui, x, y, progress, lag);

        // 名字：始终居中于屏幕（也就是血条中心），不跟着颤抖抖
        int nameW = mc.font.width(NAME);
        gui.drawString(mc.font, NAME, (screenW - nameW) / 2, y + 1, NAME_COLOR, false);

        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private static void drawBar(GuiGraphics gui, int x, int y, float progress, float lag) {
        PoseStack pose = gui.pose();
        pose.pushPose();
        pose.translate(x, y, 0.0F);
        pose.scale(SCALE, SCALE, 1.0F);

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();

        // 槽底
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        gui.blit(TEX_EMPTY, 0, 0, 0, 0, TEX_W, TEX_H, TEX_W, TEX_H);
        int span = SLOT_X2 - SLOT_X1;
        int fillX = SLOT_X1 + Math.round(span * progress);
        int lagX = SLOT_X1 + Math.round(span * lag);

        // 掉血残影：只画在血槽内部那一条，不要盖到上下的金框
        if (lagX > fillX) {
            RenderSystem.setShaderColor(0.34F, 0.07F, 0.12F, 0.85F);
            gui.blit(TEX_FULL, fillX, SLOT_Y1, fillX, SLOT_Y1,
                    lagX - fillX, SLOT_Y2 - SLOT_Y1, TEX_W, TEX_H);
        }

        // 血条本体
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        gui.blit(TEX_FULL, 0, 0, 0, 0, fillX, TEX_H, TEX_W, TEX_H);

        pose.popPose();
        RenderSystem.disableBlend();
    }

    private static ZombieKing findKing(Minecraft mc) {
        ZombieKing best = null;
        double bestDist = Double.MAX_VALUE;
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (entity instanceof ZombieKing king && king.isAlive()) {
                double d = entity.distanceToSqr(mc.player);
                if (d < bestDist) {
                    bestDist = d;
                    best = king;
                }
            }
        }
        return best;
    }
}

