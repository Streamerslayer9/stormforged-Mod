package com.stormforged.client;

import com.mojang.math.Axis;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

/** Small 2D drawing helpers on top of GuiGraphics (circles, rings, rotated lines, easing, colour math). */
final class GfxUtil {
    private GfxUtil() {}

    // ---------------------------------------------------------------- colour

    /** Combines an RGB colour with an alpha in 0..1 into an ARGB int. */
    static int argb(int rgb, float alpha) {
        return ((int) (Mth.clamp(alpha, 0.0F, 1.0F) * 255.0F + 0.5F) << 24) | (rgb & 0xFFFFFF);
    }

    static int mix(int rgbA, int rgbB, float t) {
        t = Mth.clamp(t, 0.0F, 1.0F);
        int r = (int) Mth.lerp(t, (rgbA >> 16) & 255, (rgbB >> 16) & 255);
        int g = (int) Mth.lerp(t, (rgbA >> 8) & 255, (rgbB >> 8) & 255);
        int b = (int) Mth.lerp(t, rgbA & 255, rgbB & 255);
        return (r << 16) | (g << 8) | b;
    }

    static int scale(int rgb, float f) {
        int r = Mth.clamp((int) (((rgb >> 16) & 255) * f), 0, 255);
        int g = Mth.clamp((int) (((rgb >> 8) & 255) * f), 0, 255);
        int b = Mth.clamp((int) ((rgb & 255) * f), 0, 255);
        return (r << 16) | (g << 8) | b;
    }

    // ---------------------------------------------------------------- easing

    static float clamp01(float v) {
        return Mth.clamp(v, 0.0F, 1.0F);
    }

    static float easeOutCubic(float t) {
        float u = 1.0F - clamp01(t);
        return 1.0F - u * u * u;
    }

    static float easeOutBack(float t) {
        t = clamp01(t);
        float c1 = 1.70158F;
        float c3 = c1 + 1.0F;
        float u = t - 1.0F;
        return 1.0F + c3 * u * u * u + c1 * u * u;
    }

    // ---------------------------------------------------------------- shapes

    static void rect(GuiGraphics g, float x0, float y0, float x1, float y1, int argb) {
        g.fill(Math.round(x0), Math.round(y0), Math.round(x1), Math.round(y1), argb);
    }

    static void fillCircle(GuiGraphics g, float cx, float cy, float radius, int argb) {
        if (radius <= 0.3F) {
            return;
        }
        int r = (int) Math.ceil(radius);
        int cyi = Math.round(cy);
        for (int dy = -r; dy <= r; dy++) {
            float dx = (float) Math.sqrt(Math.max(0.0F, radius * radius - dy * dy));
            if (dx < 0.5F && Math.abs(dy) > radius - 0.5F) {
                continue;
            }
            g.fill(Math.round(cx - dx), cyi + dy, Math.round(cx + dx), cyi + dy + 1, argb);
        }
    }

    static void ring(GuiGraphics g, float cx, float cy, float outer, float inner, int argb) {
        if (outer <= 0.3F) {
            return;
        }
        inner = Math.max(0.0F, inner);
        int r = (int) Math.ceil(outer);
        int cyi = Math.round(cy);
        for (int dy = -r; dy <= r; dy++) {
            float dxo = (float) Math.sqrt(Math.max(0.0F, outer * outer - dy * dy));
            if (dxo < 0.5F) {
                continue;
            }
            if (Math.abs(dy) < inner) {
                float dxi = (float) Math.sqrt(Math.max(0.0F, inner * inner - dy * dy));
                g.fill(Math.round(cx - dxo), cyi + dy, Math.round(cx - dxi), cyi + dy + 1, argb);
                g.fill(Math.round(cx + dxi), cyi + dy, Math.round(cx + dxo), cyi + dy + 1, argb);
            } else {
                g.fill(Math.round(cx - dxo), cyi + dy, Math.round(cx + dxo), cyi + dy + 1, argb);
            }
        }
    }

    /** Draws a straight line of the given pixel thickness by rotating a filled rectangle. */
    static void line(GuiGraphics g, float x1, float y1, float x2, float y2, int thickness, int argb) {
        float dx = x2 - x1;
        float dy = y2 - y1;
        float len = (float) Math.sqrt(dx * dx + dy * dy);
        if (len < 0.5F) {
            return;
        }
        g.pose().pushPose();
        g.pose().translate(x1, y1, 0.0F);
        g.pose().mulPose(Axis.ZP.rotation((float) Math.atan2(dy, dx)));
        int half = thickness / 2;
        g.fill(0, -half, Math.round(len), thickness - half, argb);
        g.pose().popPose();
    }

    static void zPush(GuiGraphics g, float z) {
        g.pose().pushPose();
        g.pose().translate(0.0F, 0.0F, z);
    }

    static void zPop(GuiGraphics g) {
        g.pose().popPose();
    }
}
