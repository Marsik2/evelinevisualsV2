package dev.evelinevisuals;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ClickGuiScreen extends Screen {
    private enum Type { CAT, MODULE, BOOL, NUM, MODE }

    private static final class Hit {
        final Type type; final int x, y, w, h; final Object ref;
        Hit(Type type, int x, int y, int w, int h, Object ref) {
            this.type = type; this.x = x; this.y = y; this.w = w; this.h = h; this.ref = ref;
        }
        boolean in(double mx, double my) { return mx >= x && mx < x + w && my >= y && my < y + h; }
    }

    private final List<Hit> hits = new ArrayList<>();
    private final Module.Category[] cats = Module.Category.values();
    private int cat = 0;
    private float scroll, scrollTarget, maxScroll, open;
    private Setting.Num dragging;
    private Hit dragHit;

    public ClickGuiScreen() { super(Text.literal("EvelineVisuals")); }

    private static String pretty(Module.Category c) {
        if (c == Module.Category.HUD) return "HUD";
        String n = c.name();
        return n.charAt(0) + n.substring(1).toLowerCase(Locale.ROOT);
    }

    private static void sw(DrawContext c, int x, int y, int w, int h, float a, int accent) {
        Gfx.rrect(c, x, y, w, h, h / 2, Gfx.lerp(0xFF34343E, accent, a));
        int k = h - 4;
        Gfx.rrect(c, x + 2 + (int) ((w - k - 4) * a), y + 2, k, k, k / 2, 0xFFFFFFFF);
    }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        open += (1f - open) * 0.18f;
        scroll += (scrollTarget - scroll) * 0.25f;
        hits.clear();

        c.fillGradient(0, 0, width, height, Gfx.alpha(0xFF050508, 0.55f * open), Gfx.alpha(0xFF0A0614, 0.85f * open));

        int ww = Math.min(width - 16, 460), wh = Math.min(height - 16, 280);
        int x = (width - ww) / 2, y = (height - wh) / 2;

        var ms = c.getMatrices();
        float s = 0.92f + 0.08f * open;
        ms.push();
        ms.translate(width / 2f, height / 2f, 0f);
        ms.scale(s, s, 1f);
        ms.translate(-width / 2f, -height / 2f, 0f);

        Gfx.glow(c, x, y, ww, wh, Gfx.accent(0), 1f);
        Gfx.rrect(c, x, y, ww, wh, 8, 0xF2101016);
        int sbw = 100;
        Gfx.rrect(c, x, y, sbw, wh, 8, 0xF20A0A10);
        c.fill(x + sbw - 8, y, x + sbw, y + wh, 0xF20A0A10);
        c.fill(x + sbw, y + 10, x + sbw + 1, y + wh - 10, 0x30FFFFFF);
        Gfx.gtext(c, "EvelineVisuals", x + 10, y + 12);
        Gfx.text(c, "1.21.4 - fabric", x + 10, y + 24, 0xFF777788);

        for (int i = 0; i < cats.length; i++) {
            int cy = y + 46 + i * 24;
            boolean sel = i == cat;
            boolean hov = mx >= x + 6 && mx < x + sbw - 6 && my >= cy && my < cy + 20;
            if (sel || hov) Gfx.rrect(c, x + 6, cy, sbw - 12, 20, 5, sel ? Gfx.alpha(Gfx.accent(i * 30), 0.30f) : 0x18FFFFFF);
            if (sel) c.fill(x + 6, cy + 4, x + 8, cy + 16, Gfx.accent(i * 30));
            Gfx.text(c, pretty(cats[i]), x + 16, cy + 6, sel ? 0xFFFFFFFF : 0xFF9A9AAA);
            hits.add(new Hit(Type.CAT, x + 6, cy, sbw - 12, 20, i));
        }

        int cx = x + sbw + 12, cw = ww - sbw - 24, top = y + 34, bottom = y + wh - 10;
        Gfx.gtext(c, pretty(cats[cat]), cx, y + 14);

        c.enableScissor(cx - 2, top, cx + cw + 2, bottom);
        int base = top - Math.round(scroll);
        int ry = base;
        for (Module m : Modules.ALL) {
            if (m.cat != cats[cat]) continue;
            boolean vis = ry + 24 > top && ry < bottom;
            boolean hov = vis && mx >= cx && mx < cx + cw && my >= ry && my < ry + 24;
            Gfx.rrect(c, cx, ry, cw, 24, 5, hov ? 0x30FFFFFF : 0x1CFFFFFF);
            m.guiAnim += ((m.enabled ? 1f : 0f) - m.guiAnim) * 0.25f;
            if (m.guiAnim > 0.02f) c.fill(cx, ry + 5, cx + 2, ry + 19, Gfx.alpha(Gfx.accent(ry), m.guiAnim));
            Gfx.text(c, m.name, cx + 10, ry + 8, Gfx.lerp(0xFFA0A0B0, 0xFFFFFFFF, m.guiAnim));
            if (m.cat != Module.Category.CLIENT) sw(c, cx + cw - 34, ry + 6, 26, 12, m.guiAnim, Gfx.accent(ry));
            if (!m.settings.isEmpty()) Gfx.text(c, m.expanded ? "v" : ">", cx + cw - 48, ry + 8, 0xFF8888AA);
            if (vis) hits.add(new Hit(Type.MODULE, cx, ry, cw, 24, m));
            ry += 26;

            if (m.expanded) {
                for (Setting st : m.settings) {
                    boolean v2 = ry + 20 > top && ry < bottom;
                    Gfx.rrect(c, cx + 8, ry, cw - 16, 20, 4, 0x14FFFFFF);
                    Gfx.text(c, st.name, cx + 16, ry + 6, 0xFFB8B8C8);
                    if (st instanceof Setting.Bool b) {
                        b.anim += ((b.value ? 1f : 0f) - b.anim) * 0.25f;
                        sw(c, cx + cw - 38, ry + 5, 22, 10, b.anim, Gfx.accent(ry));
                        if (v2) hits.add(new Hit(Type.BOOL, cx + cw - 44, ry, 34, 20, b));
                    } else if (st instanceof Setting.Num n) {
                        int tx = cx + cw - 122, tw = 100;
                        Gfx.rrect(c, tx, ry + 8, tw, 4, 2, 0xFF30303A);
                        int fw = (int) ((n.value - n.min) / (n.max - n.min) * tw);
                        if (fw > 0) Gfx.gline(c, tx, ry + 8, fw, 4, 0f, 1f);
                        Gfx.rrect(c, tx + fw - 3, ry + 6, 6, 8, 3, 0xFFFFFFFF);
                        String val = n.step < 1 ? String.format(Locale.US, "%.2f", n.value) : String.valueOf(n.i());
                        Gfx.text(c, val, tx - 6 - Gfx.width(val), ry + 6, 0xFFFFFFFF);
                        if (v2) hits.add(new Hit(Type.NUM, tx, ry + 2, tw, 16, n));
                    } else if (st instanceof Setting.Mode md) {
                        int bw = 78, bx = cx + cw - 16 - bw;
                        Gfx.rrect(c, bx, ry + 3, bw, 14, 5, Gfx.alpha(Gfx.accent(ry), 0.35f));
                        String t = md.get();
                        Gfx.text(c, t, bx + (bw - Gfx.width(t)) / 2, ry + 6, 0xFFFFFFFF);
                        if (v2) hits.add(new Hit(Type.MODE, bx, ry + 3, bw, 14, md));
                    }
                    ry += 22;
                }
            }
        }
        c.disableScissor();

        int contentH = ry - base;
        maxScroll = Math.max(0, contentH - (bottom - top));
        scrollTarget = Math.max(0, Math.min(maxScroll, scrollTarget));

        ms.pop();
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        for (Hit h : hits) {
            if (!h.in(mx, my)) continue;
            switch (h.type) {
                case CAT -> { cat = (Integer) h.ref; scroll = 0; scrollTarget = 0; }
                case MODULE -> {
                    Module m = (Module) h.ref;
                    if (button == 1) { if (!m.settings.isEmpty()) m.expanded = !m.expanded; }
                    else if (m.cat != Module.Category.CLIENT) m.toggle();
                }
                case BOOL -> { Setting.Bool b = (Setting.Bool) h.ref; b.value = !b.value; }
                case NUM -> { dragging = (Setting.Num) h.ref; dragHit = h; setFromMouse(mx); }
                case MODE -> ((Setting.Mode) h.ref).next();
            }
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    private void setFromMouse(double mx) {
        if (dragging == null || dragHit == null) return;
        double t = Math.max(0, Math.min(1, (mx - dragHit.x) / dragHit.w));
        dragging.set(dragging.min + t * (dragging.max - dragging.min));
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (dragging != null) { setFromMouse(mx); return true; }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        dragging = null;
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double hAmount, double vAmount) {
        scrollTarget = Math.max(0, Math.min(maxScroll, scrollTarget - (float) vAmount * 24f));
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_RIGHT_SHIFT) { close(); return true; }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void removed() { Config.save(); }

    @Override
    public boolean shouldPause() { return false; }
}
