package dev.evelinevisuals;

import net.minecraft.client.gui.DrawContext;

import java.util.ArrayList;
import java.util.List;

final class Toasts {
    private Toasts() {}

    private static final class T {
        final String text; final boolean on; final long time;
        T(String text, boolean on, long time) { this.text = text; this.on = on; this.time = time; }
    }

    private static final List<T> LIST = new ArrayList<>();
    private static final int LIFE = 2200;

    static void push(String name, boolean on) {
        if (Modules.TOASTS == null || !Modules.TOASTS.enabled) return;
        LIST.add(new T(name, on, System.currentTimeMillis()));
        if (LIST.size() > 5) LIST.remove(0);
    }

    static void render(DrawContext c, int w, int h) {
        long now = System.currentTimeMillis();
        LIST.removeIf(t -> now - t.time > LIFE);
        int y = 34;
        for (T t : LIST) {
            long age = now - t.time;
            float p = age < 250 ? age / 250f : (age > LIFE - 300 ? (LIFE - age) / 300f : 1f);
            p = Math.max(0f, Math.min(1f, p));
            String s = t.text + "  " + (t.on ? "ON" : "OFF");
            int tw = Gfx.width(s) + 30;
            int x = w / 2 - tw / 2;
            int yy = y - (int) ((1f - p) * 8);
            Gfx.rrect(c, x, yy, tw, 18, 5, Gfx.alpha(Gfx.bg(), p));
            if (p > 0.05f) {
                Gfx.rrect(c, x + 7, yy + 6, 6, 6, 3, Gfx.alpha(t.on ? 0xFF5CFF8A : 0xFFFF5C6C, p));
                if (p > 0.15f) Gfx.text(c, s, x + 19, yy + 5, Gfx.alpha(0xFFFFFFFF, p));
            }
            y += 21;
        }
    }
}
