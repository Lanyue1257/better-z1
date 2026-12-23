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
 * <p>贴图结构照抄灾变斯库拉那套<b>两层</b>：{@code reiner_bar_bg} 是装饰框 + 空槽底
 * （256x32，整张不裁切），{@code reiner_bar_fill} 是同尺寸的纯血槽层。
 * 先铺 bg 再按血量比例裁切 fill，掉血时中间的金冠和两端结晶不会被切坏。</p>
 */
public final class ReinerBossBar {

    private static final ResourceLocation TEX_TRACK =
            new ResourceLocation("better-z1", "textures/gui/reiner_bar_track.png");
    private static final ResourceLocation TEX_FILL =
            new ResourceLocation("better-z1", "textures/gui/reiner_bar_fill.png");
    private static final ResourceLocation TEX_DECO =
            new ResourceLocation("better-z1", "textures/gui/reiner_bar_deco.png");

    private static final int TEX_W = 194;
    private static final int TEX_H = 28;
    /** GUI 上血槽多宽（与原版 Boss 条一致，1:1 不缩放） */
    private static final int BAR_W = 194;
    private static final float SCALE = 1.0F;

    /** 血槽内区（贴图坐标） */
    private static final int SLOT_X1 = 4;
    private static final int SLOT_X2 = 189;
    private static final int SLOT_Y1 = 11;
    private static final int SLOT_Y2 = 14;
    private static final int SLOT_H = SLOT_Y2 - SLOT_Y1 + 1;

    /** 圆润胶囊框，整张贴图居中即可 */
    private static final int X_SHIFT = 0;

    /** 顶部留白：给条上方的名字留出一行 */
    private static final int BAR_Y = 12;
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
        int x = (screenW - BAR_W) / 2 + X_SHIFT;
        // 原版 Boss（凋零/末影龙）习惯性霸占顶部，这里给它让位，避免两条血条叠在一起
        int y = vanillaBossCount > 0 ? 12 + 19 * vanillaBossCount + 4 : BAR_Y;

        // 残血整条轻微颤抖
        if (progress <= 0.25F) {
            double t = (System.currentTimeMillis() % 100000L) / 55.0;
            x += (int) Math.round(Math.sin(t) * 1.5);
        }

        drawBar(gui, x, y, progress, lag);

        // 名字：居中于屏幕，画在条的正上方（不压血条）
        int nameW = mc.font.width(NAME);
        gui.drawString(mc.font, NAME, (screenW - nameW) / 2, y - 10, NAME_COLOR, false);

        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private static void drawBar(GuiGraphics gui, int x, int y, float progress, float lag) {
        PoseStack pose = gui.pose();
        pose.pushPose();
        pose.translate(x, y, 0.0F);
        pose.scale(SCALE, SCALE, 1.0F);

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();

        // 第一层：空槽底 + 暗红框料，整张铺满，不随血量裁切
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        gui.blit(TEX_TRACK, 0, 0, 0, 0, TEX_W, TEX_H, TEX_W, TEX_H);

        int span = SLOT_X2 - SLOT_X1;
        int fillX = SLOT_X1 + Math.round(span * progress);
        int lagX = SLOT_X1 + Math.round(span * lag);

        // 掉血残影：只画血槽那几行，不要盖到上下的金框
        if (lagX > fillX) {
            RenderSystem.setShaderColor(0.34F, 0.07F, 0.12F, 0.85F);
            gui.blit(TEX_FILL, fillX, SLOT_Y1, fillX, SLOT_Y1,
                    lagX - fillX, SLOT_H, TEX_W, TEX_H);
        }

        // 第二层：血槽，按血量比例裁切
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        gui.blit(TEX_FILL, SLOT_X1, SLOT_Y1, SLOT_X1, SLOT_Y1,
                fillX - SLOT_X1, SLOT_H, TEX_W, TEX_H);

        // 第三层：装饰（两端锚形 / 中央金冠 / 藤蔓），盖在最上，不随血量裁切
        gui.blit(TEX_DECO, 0, 0, 0, 0, TEX_W, TEX_H, TEX_W, TEX_H);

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
