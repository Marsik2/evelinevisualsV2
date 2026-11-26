package dev.evelinevisuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.Entity;

import java.util.ArrayList;
import java.util.List;

public abstract class Module {
    public enum Category { INFO, HUD, EFFECTS, WORLD, CLIENT }

    public final String name;
    public final Category cat;
    public boolean enabled;
    public float anim, guiAnim;
    public boolean expanded;
    public final List<Setting> settings = new ArrayList<>();

    protected Module(String name, Category cat) { this.name = name; this.cat = cat; }

    protected static MinecraftClient mc() { return MinecraftClient.getInstance(); }

    protected Setting.Bool bool(String n, boolean v) { Setting.Bool s = new Setting.Bool(n, v); settings.add(s); return s; }
    protected Setting.Num num(String n, double v, double min, double max, double step) {
        Setting.Num s = new Setting.Num(n, v, min, max, step); settings.add(s); return s;
    }
    protected Setting.Mode mode(String n, String... modes) { Setting.Mode s = new Setting.Mode(n, modes); settings.add(s); return s; }

    public void toggle() { setEnabled(!enabled); }
    public void setEnabled(boolean v) {
        if (v == enabled) return;
        enabled = v;
        if (v) onEnable(); else onDisable();
        if (mc().player != null) Toasts.push(name, v);
    }

    public void onEnable() {}
    public void onDisable() {}
    public void tick() {}
    public void render(DrawContext c, int w, int h) {}
    public void onAttack(Entity target) {}
}
