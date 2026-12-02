package com.example.warpyellow;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2fStack;

import java.util.Random;

/** Full-screen yellow tint, white flash, strobing and radial speed-lines while warping. */
public final class WarpOverlay {
    private static final long DURATION_MS = 1700;
    private static long startMs = -1;

    private WarpOverlay() {}

    public static void trigger() { startMs = System.currentTimeMillis(); }

    public static void register() {
        HudElementRegistry.attachElementBefore(
                VanillaHudElements.CHAT,
                Identifier.fromNamespaceAndPath(WarpYellow.MOD_ID, "warp_overlay"),
                WarpOverlay::extract);
    }

    private static int argb(float alpha, int rgb) {
        int a = (int) (Math.max(0f, Math.min(1f, alpha)) * 255f);
        return (a << 24) | (rgb & 0xFFFFFF);
    }

    private static void extract(GuiGraphicsExtractor g, DeltaTracker delta) {
        if (startMs < 0) return;
        float t = (System.currentTimeMillis() - startMs) / (float) DURATION_MS;
        if (t >= 1f) { startMs = -1; return; }

        int w = Minecraft.getInstance().getWindow().getGuiScaledWidth();
        int h = Minecraft.getInstance().getWindow().getGuiScaledHeight();
        float inv = 1f - t;

        // 1) Blinding opening flash
        float flash = Math.max(0f, 1f - t * 7f);
        if (flash > 0.01f) g.fill(0, 0, w, h, argb(flash * flash * 0.95f, 0xFFFFC8));

        // 2) Strobing flashes
        if (t > 0.08f && t < 0.75f && Math.sin(t * 95f) > 0.35f) {
            g.fill(0, 0, w, h, argb(0.30f * inv, 0xFFF2A0));
        }

        // 3) Yellow tint over everything
        g.fill(0, 0, w, h, argb(0.28f * (float) Math.pow(inv, 1.3), 0xFFD800));

        // 4) Pulsing yellow vignette
        float pulse = 0.75f + 0.25f * (float) Math.sin(t * 40f);
        float vAlpha = 0.65f * inv * pulse;
        int strips = 24;
        int edgeW = (int) (w * 0.22f), edgeH = (int) (h * 0.30f);
        for (int i = 0; i < strips; i++) {
            float fall = 1f - i / (float) strips;
            int col = argb(vAlpha * fall * fall, 0xFFE600);
            int x0 = edgeW * i / strips, x1 = edgeW * (i + 1) / strips;
            int y0 = edgeH * i / strips, y1 = edgeH * (i + 1) / strips;
            g.fill(x0, 0, x1, h, col);               // left
            g.fill(w - x1, 0, w - x0, h, col);       // right
            g.fill(0, y0, w, y1, col);               // top
            g.fill(0, h - y1, w, h - y0, col);       // bottom
        }

        // 5) Radial warp speed-lines
        if (t < 0.7f) {
            Random r = new Random(startMs ^ (long) (t * 28f));
            float base = Math.min(w, h) * (0.08f + 0.55f * t);
            Matrix3x2fStack pose = g.pose();
            pose.pushMatrix();
            pose.translate(w / 2f, h / 2f);
            for (int i = 0; i < 42; i++) {
                float angle = (float) Math.toRadians(r.nextFloat() * 360f);
                float inner = base + r.nextFloat() * 30f;
                float len = Math.min(w, h) * (0.15f + r.nextFloat() * 0.5f);
                int col = argb((0.7f - t) * (0.5f + r.nextFloat() * 0.5f), r.nextBoolean() ? 0xFFF59A : 0xFFD000);
                pose.pushMatrix();
                pose.rotate(angle);
                g.fill((int) inner, -1, (int) (inner + len), 1, col);
                pose.popMatrix();
            }
            pose.popMatrix();
        }
    }
}
