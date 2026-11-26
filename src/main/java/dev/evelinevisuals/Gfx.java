package dev.evelinevisuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.Entity;
import net.minecraft.particle.ParticleEffect;

final class Gfx {
    private Gfx() {}

    static final int[][] PAL = {
        {0xFF8B5CFF, 0xFFFF5CC8},
        {0xFF4FC3F7, 0xFF7C4DFF},
        {0xFFFF9A5C, 0xFFFF4D8D},
        {0xFF5CFFB0, 0xFF4D9DFF}
    };

    static int theme() { return Modules.THEME == null ? 0 : Modules.THEME.idx; }

    static int lerp(int a, int b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int a0 = (a >>> 24) & 255, r0 = (a >> 16) & 255, g0 = (a >> 8) & 255, b0 = a & 255;
        int a1 = (b >>> 24) & 255, r1 = (b >> 16) & 255, g1 = (b >> 8) & 255, b1 = b & 255;
        return ((int) (a0 + (a1 - a0) * t) << 24) | ((int) (r0 + (r1 - r0) * t) << 16)
            | ((int) (g0 + (g1 - g0) * t) << 8) | (int) (b0 + (b1 - b0) * t);
    }

    static int alpha(int col, float a) {
        a = Math.max(0f, Math.min(1f, a));
        return ((int) (((col >>> 24) & 255) * a) << 24) | (col & 0xFFFFFF);
    }

    static int grad(float t) {
        t = Math.max(0f, Math.min(1f, t));
        int th = theme();
        if (th >= 4) {
            float hue = (float) (((System.currentTimeMillis() / 30.0) % 360.0) / 360.0) + t * 0.25f;
            return java.awt.Color.HSBtoRGB(hue, 0.6f, 1f) | 0xFF000000;
        }
        return lerp(PAL[th][0], PAL[th][1], t);
    }

    static int accent(int off) {
        double t = (Math.sin(System.currentTimeMillis() / 700.0 + off * 0.03) + 1.0) / 2.0;
        return grad((float) t);
    }

    static int bg() {
        float a = Modules.HUD_ALPHA == null ? 0.75f : (float) Modules.HUD_ALPHA.value;
        return alpha(0xFF0E0E14, a);
    }

    static void rrect(DrawContext c, int x, int y, int w, int h, int r, int col) {
        r = Math.min(r, Math.min(w, h) / 2);
        if (r <= 0) { c.fill(x, y, x + w, y + h, col); return; }
        c.fill(x, y + r, x + w, y + h - r, col);
        for (int i = 0; i < r; i++) {
            double dy = r - i - 0.5;
            int inset = (int) Math.round(r - Math.sqrt(r * r - dy * dy));
            c.fill(x + inset, y + i, x + w - inset, y + i + 1, col);
            c.fill(x + inset, y + h - i - 1, x + w - inset, y + h - i, col);
        }
    }

    static void gline(DrawContext c, int x, int y, int w, int h, float t0, float t1) {
        for (int i = 0; i < w; i += 3) {
            int sw = Math.min(3, w - i);
            c.fill(x + i, y, x + i + sw, y + h, grad(t0 + (t1 - t0) * i / (float) Math.max(1, w)));
        }
    }

    static void glow(DrawContext c, int x, int y, int w, int h, int col, float a) {
        for (int i = 5; i >= 1; i--) rrect(c, x - i, y - i, w + i * 2, h + i * 2, 6 + i, alpha(col, a * 0.07f));
    }

    static void panel(DrawContext c, int x, int y, int w, int h) {
        rrect(c, x, y, w, h, 4, bg());
        gline(c, x + 3, y, w - 6, 1, 0f, 1f);
    }

    static void text(DrawContext c, String s, int x, int y, int col) {
        c.drawTextWithShadow(MinecraftClient.getInstance().textRenderer, s, x, y, col);
    }

    static void gtext(DrawContext c, String s, int x, int y) {
        var tr = MinecraftClient.getInstance().textRenderer;
        int cx = x, n = Math.max(1, s.length());
        for (int i = 0; i < s.length(); i++) {
            String ch = String.valueOf(s.charAt(i));
            c.drawTextWithShadow(tr, ch, cx, y, grad(i / (float) n));
            cx += tr.getWidth(ch);
        }
    }

    static int width(String s) { return MinecraftClient.getInstance().textRenderer.getWidth(s); }

    static double r() { return Math.random() - 0.5; }

    static void burst(Entity e, ParticleEffect p, int n, double speed) {
        var w = MinecraftClient.getInstance().world;
        if (w == null || e == null) return;
        for (int i = 0; i < n; i++) {
            w.addParticle(p,
                e.getX() + r() * e.getWidth(),
                e.getBodyY(0.5) + r() * e.getHeight() * 0.8,
                e.getZ() + r() * e.getWidth(),
                r() * speed, r() * speed, r() * speed);
        }
    }

    static void ring(double x, double y, double z, ParticleEffect p, int n, double radius, double speed) {
        var w = MinecraftClient.getInstance().world;
        if (w == null) return;
        for (int i = 0; i < n; i++) {
            double a = i * Math.PI * 2 / n;
            w.addParticle(p, x + Math.cos(a) * radius, y, z + Math.sin(a) * radius,
                Math.cos(a) * speed, 0.02, Math.sin(a) * speed);
        }
    }
}
