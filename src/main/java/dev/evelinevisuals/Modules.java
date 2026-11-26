package dev.evelinevisuals;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class Modules {
    public static final List<Module> ALL = new ArrayList<>();
    static Module FRIENDS, TOASTS;
    static Setting.Mode THEME;
    static Setting.Num HUD_ALPHA;

    private static <T extends Module> T add(T m) { ALL.add(m); return m; }

    private static final EquipmentSlot[] ARMOR = {
        EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET };

    public static void init() {
        // INFO
        add(new Watermark()); add(new ModList()); add(new Coordinates()); add(new Biome());
        add(new FpsPing()); add(new Speed()); add(new Direction()); add(new Cps());
        add(new Combo()); add(new Dist()); add(new DeathPoint());
        TOASTS = add(new ToastsModule());
        // HUD
        add(new ArmorHud()); add(new PotionHud()); add(new TargetHud()); add(new TotemCounter());
        add(new ItemCounters()); add(new PearlCooldown()); add(new Keystrokes());
        add(new DurabilityWarning()); add(new LowHealth()); add(new AimDots());
        // EFFECTS
        add(new HitParticles()); add(new CritEffect()); add(new KillEffect());
        add(new HitSound()); add(new Trails()); add(new JumpCircles()); add(new Halo());
        // WORLD
        add(new GlowEsp()); add(new Hitboxes()); add(new Fullbright()); add(new Zoom());
        add(new ClearWeather()); add(new AutoSprint());
        FRIENDS = add(new FriendProtect());
        // CLIENT
        add(new Interface());
    }

    public static void renderAll(DrawContext c, int w, int h) {
        for (Module m : ALL) m.anim += ((m.enabled ? 1f : 0f) - m.anim) * 0.18f;
        for (Module m : ALL) if (m.enabled) m.render(c, w, h);
        renderInfo(c);
        if (TOASTS != null && TOASTS.enabled) Toasts.render(c, w, h);
    }

    private static void renderInfo(DrawContext c) {
        List<Info> rows = new ArrayList<>();
        for (Module m : ALL) if (m.enabled && m instanceof Info i && i.value() != null) rows.add(i);
        if (rows.isEmpty()) return;
        int lw = 0, vw = 0;
        for (Info i : rows) { lw = Math.max(lw, Gfx.width(i.label)); vw = Math.max(vw, Gfx.width(i.value())); }
        int x = 6, y = 28, pw = lw + vw + 26, ph = rows.size() * 12 + 8;
        Gfx.panel(c, x, y, pw, ph);
        for (int n = 0; n < rows.size(); n++) {
            Info i = rows.get(n);
            int ry = y + 5 + n * 12;
            Gfx.text(c, i.label, x + 8, ry, Gfx.grad(n / (float) Math.max(1, rows.size() - 1)));
            Gfx.text(c, i.value(), x + 8 + lw + 10, ry, 0xFFFFFFFF);
        }
    }

    private static boolean fullbrightOn() {
        for (Module m : ALL) if (m instanceof Fullbright) return m.enabled;
        return false;
    }

    // ---------------------------------------------------------------- INFO
    static abstract class Info extends Module {
        final String label;
        Info(String n, String label) { super(n, Category.INFO); this.label = label; }
        abstract String value();
    }

    static class Watermark extends Module {
        Watermark() { super("Watermark", Category.INFO); }
        @Override public void render(DrawContext c, int w, int h) {
            String rest = "  |  " + mc().player.getName().getString() + "  |  " + mc().getCurrentFps() + " fps";
            int tw = Gfx.width("EvelineVisuals") + Gfx.width(rest);
            Gfx.glow(c, 6, 6, tw + 16, 16, Gfx.accent(0), 0.6f);
            Gfx.panel(c, 6, 6, tw + 16, 16);
            Gfx.gtext(c, "EvelineVisuals", 14, 10);
            Gfx.text(c, rest, 14 + Gfx.width("EvelineVisuals"), 10, 0xFFB4B4C4);
        }
    }

    static class ModList extends Module {
        ModList() { super("ModList", Category.INFO); }
        @Override public void render(DrawContext c, int w, int h) {
            List<Module> l = new ArrayList<>();
            for (Module m : ALL) if (m != this && m.cat != Category.CLIENT && m.anim > 0.02f) l.add(m);
            l.sort((a, b) -> Gfx.width(b.name) - Gfx.width(a.name));
            int y = 4, i = 0;
            for (Module m : l) {
                float p = Math.min(1f, m.anim);
                int ew = Gfx.width(m.name) + 14;
                int x = w - 4 - (int) (ew * p);
                int col = Gfx.accent(i * 14);
                Gfx.rrect(c, x, y, ew, 12, 3, Gfx.alpha(Gfx.bg(), p));
                c.fill(x + ew - 2, y + 2, x + ew, y + 10, Gfx.alpha(col, p));
                if (p > 0.15f) Gfx.text(c, m.name, x + 5, y + 2, Gfx.alpha(col, p));
                y += Math.round(13 * p);
                i++;
            }
        }
    }

    static class Coordinates extends Info {
        Coordinates() { super("Coordinates", "XYZ"); }
        @Override String value() {
            var p = mc().player;
            String s = String.format(Locale.US, "%.0f  %.0f  %.0f", p.getX(), p.getY(), p.getZ());
            if (mc().world.getRegistryKey() == World.OVERWORLD)
                s += String.format(Locale.US, "  (N %.0f %.0f)", p.getX() / 8, p.getZ() / 8);
            return s;
        }
    }

    static class Biome extends Info {
        Biome() { super("Biome", "Biome"); }
        @Override String value() {
            return mc().world.getBiome(mc().player.getBlockPos()).getKey()
                .map(k -> k.getValue().getPath()).orElse("?");
        }
    }

    static class FpsPing extends Info {
        FpsPing() { super("FpsPing", "FPS"); }
        @Override String value() {
            int ping = 0;
            var h = mc().getNetworkHandler();
            if (h != null) {
                var e = h.getPlayerListEntry(mc().player.getUuid());
                if (e != null) ping = e.getLatency();
            }
            return mc().getCurrentFps() + "  |  " + ping + " ms";
        }
    }

    static class Speed extends Info {
        Speed() { super("Speed", "Speed"); }
        @Override String value() { return String.format(Locale.US, "%.1f b/s", State.speed); }
    }

    static class Direction extends Info {
        Direction() { super("Direction", "Facing"); }
        @Override String value() {
            return mc().player.getHorizontalFacing().asString()
                + String.format(Locale.US, " (%.0f)", net.minecraft.util.math.MathHelper.wrapDegrees(mc().player.getYaw()));
        }
    }

    static class Cps extends Info {
        Cps() { super("CPS", "CPS"); }
        @Override String value() { return String.valueOf(State.cps()); }
    }

    static class Combo extends Info {
        Combo() { super("Combo", "Combo"); }
        @Override String value() { return State.combo > 1 ? "x" + State.combo : null; }
    }

    static class Dist extends Info {
        Dist() { super("HitDistance", "Hit dist"); }
        @Override String value() {
            if (System.currentTimeMillis() - State.lastHitTime > 5000) return null;
            return String.format(Locale.US, "%.2f", State.lastReach);
        }
    }

    static class DeathPoint extends Info {
        DeathPoint() { super("DeathPoint", "Death"); }
        @Override String value() {
            var d = State.deathPos;
            return d == null ? null : String.format(Locale.US, "%.0f  %.0f  %.0f", d.x, d.y, d.z);
        }
    }

    static class ToastsModule extends Module {
        ToastsModule() { super("Toasts", Category.INFO); }
    }

    // ----------------------------------------------------------------- HUD
    static class ArmorHud extends Module {
        ArmorHud() { super("ArmorHud", Category.HUD); }
        @Override public void render(DrawContext c, int w, int h) {
            int x = 6, y = h / 2 - 50;
            Gfx.panel(c, x, y, 66, 4 * 20 + 6);
            int ry = y + 3;
            for (EquipmentSlot s : ARMOR) {
                ItemStack st = mc().player.getEquippedStack(s);
                if (!st.isEmpty()) {
                    c.drawItem(st, x + 5, ry);
                    if (st.isDamageable()) {
                        int max = st.getMaxDamage();
                        int pct = 100 * (max - st.getDamage()) / Math.max(1, max);
                        int col = java.awt.Color.HSBtoRGB(pct / 100f * 0.33f, 0.7f, 1f) | 0xFF000000;
                        Gfx.text(c, pct + "%", x + 26, ry + 1, col);
                        Gfx.rrect(c, x + 26, ry + 11, 34, 3, 1, 0xFF2A2A34);
                        Gfx.rrect(c, x + 26, ry + 11, Math.max(1, 34 * pct / 100), 3, 1, col);
                    }
                }
                ry += 20;
            }
        }
    }

    static class PotionHud extends Module {
        static final Map<String, Integer> MAX = new HashMap<>();
        PotionHud() { super("PotionHud", Category.HUD); }
        @Override public void render(DrawContext c, int w, int h) {
            Set<String> active = new HashSet<>();
            int y = h / 2 + 40;
            for (StatusEffectInstance i : mc().player.getStatusEffects()) {
                if (i.getEffectType().equals(StatusEffects.NIGHT_VISION) && fullbrightOn()) continue;
                String nm = i.getEffectType().value().getName().getString();
                active.add(nm);
                int d = i.getDuration();
                int mx = MAX.merge(nm, d, Math::max);
                String t = i.isInfinite() ? "inf" : String.format(Locale.US, "%d:%02d", d / 1200, (d / 20) % 60);
                int pw = 122;
                Gfx.panel(c, 6, y, pw, 20);
                boolean good = i.getEffectType().value().isBeneficial();
                Gfx.text(c, nm + " " + (i.getAmplifier() + 1), 13, y + 4, good ? 0xFF9CFFB0 : 0xFFFF9C9C);
                Gfx.text(c, t, 6 + pw - 8 - Gfx.width(t), y + 4, 0xFFFFFFFF);
                float p = i.isInfinite() ? 1f : Math.min(1f, d / (float) Math.max(1, mx));
                c.fill(10, y + 15, 10 + (int) ((pw - 8) * p), y + 17, Gfx.accent(y));
                y += 23;
            }
            MAX.keySet().retainAll(active);
        }
    }

    static class TargetHud extends Module {
        float shown;
        final Setting.Bool items = bool("Items", true);
        TargetHud() { super("TargetHud", Category.HUD); }
        @Override public void render(DrawContext c, int w, int h) {
            LivingEntity t = State.hudTarget();
            if (t == null) return;
            float hp = t.getHealth() + t.getAbsorptionAmount();
            float max = Math.max(1f, t.getMaxHealth());
            shown += (hp - shown) * 0.15f;
            if (Math.abs(hp - shown) < 0.05f) shown = hp;
            int x = w / 2 + 30, y = h / 2 + 10, pw = 150, ph = items.value ? 58 : 38;
            Gfx.glow(c, x, y, pw, ph, Gfx.accent(0), 0.5f);
            Gfx.panel(c, x, y, pw, ph);
            Gfx.text(c, t.getName().getString(), x + 8, y + 6, 0xFFFFFFFF);
            String hs = String.format(Locale.US, "%.1f", hp);
            Gfx.text(c, hs, x + pw - 8 - Gfx.width(hs), y + 6, 0xFFFFFFFF);
            float f = Math.max(0f, Math.min(1f, shown / max));
            Gfx.rrect(c, x + 8, y + 20, pw - 16, 6, 3, 0xFF262630);
            int col = java.awt.Color.HSBtoRGB(f * 0.33f, 0.65f, 1f) | 0xFF000000;
            int fw = (int) ((pw - 16) * f);
            if (fw > 1) Gfx.rrect(c, x + 8, y + 20, fw, 6, 3, col);
            if (items.value) {
                ItemStack[] it = { t.getMainHandStack(), t.getEquippedStack(EquipmentSlot.HEAD),
                    t.getEquippedStack(EquipmentSlot.CHEST), t.getEquippedStack(EquipmentSlot.LEGS),
                    t.getEquippedStack(EquipmentSlot.FEET) };
                for (int i = 0; i < it.length; i++) c.drawItem(it[i], x + 8 + i * 20, y + 33);
            }
        }
    }

    static class TotemCounter extends Module {
        ItemStack st;
        TotemCounter() { super("TotemCounter", Category.HUD); }
        @Override public void render(DrawContext c, int w, int h) {
            if (st == null) st = new ItemStack(Items.TOTEM_OF_UNDYING);
            int n = mc().player.getInventory().count(Items.TOTEM_OF_UNDYING);
            Gfx.panel(c, w / 2 - 20, h / 2 + 16, 40, 22);
            c.drawItem(st, w / 2 - 16, h / 2 + 19);
            Gfx.text(c, String.valueOf(n), w / 2 + 6, h / 2 + 23, n == 0 ? 0xFFFF5C6C : 0xFFFFFFFF);
        }
    }

    static class ItemCounters extends Module {
        ItemStack[] st;
        ItemCounters() { super("ItemCounters", Category.HUD); }
        @Override public void render(DrawContext c, int w, int h) {
            if (st == null) st = new ItemStack[] {
                new ItemStack(Items.GOLDEN_APPLE), new ItemStack(Items.ENCHANTED_GOLDEN_APPLE),
                new ItemStack(Items.ENDER_PEARL), new ItemStack(Items.END_CRYSTAL),
                new ItemStack(Items.EXPERIENCE_BOTTLE) };
            int x = w - 54, y = h / 2 - 52;
            Gfx.panel(c, x, y, 50, st.length * 20 + 6);
            int ry = y + 3;
            for (ItemStack s : st) {
                Item it = s.getItem();
                int n = mc().player.getInventory().count(it);
                c.drawItem(s, x + 4, ry);
                String t = String.valueOf(n);
                Gfx.text(c, t, x + 46 - Gfx.width(t), ry + 4, n == 0 ? 0xFF77778A : 0xFFFFFFFF);
                ry += 20;
            }
        }
    }

    static class PearlCooldown extends Module {
        ItemStack st;
        PearlCooldown() { super("PearlCooldown", Category.HUD); }
        @Override public void render(DrawContext c, int w, int h) {
            if (st == null) st = new ItemStack(Items.ENDER_PEARL);
            float p = mc().player.getItemCooldownManager().getCooldownProgress(st, 0f);
            if (p <= 0f) return;
            int x = w / 2 - 26, y = h / 2 + 44;
            Gfx.rrect(c, x, y, 52, 6, 3, Gfx.bg());
            Gfx.rrect(c, x + 1, y + 1, Math.max(2, (int) (50 * p)), 4, 2, Gfx.accent(0));
        }
    }

    static class Keystrokes extends Module {
        final float[] k = new float[4];
        Keystrokes() { super("Keystrokes", Category.HUD); }
        private void key(DrawContext c, String s, int x, int y, float a) {
            Gfx.rrect(c, x, y, 18, 18, 4, Gfx.lerp(Gfx.bg(), Gfx.alpha(Gfx.accent(x + y), 0.85f), a));
            Gfx.text(c, s, x + 6, y + 5, 0xFFFFFFFF);
        }
        @Override public void render(DrawContext c, int w, int h) {
            var o = mc().options;
            boolean[] d = { o.forwardKey.isPressed(), o.leftKey.isPressed(), o.backKey.isPressed(), o.rightKey.isPressed() };
            for (int i = 0; i < 4; i++) k[i] += ((d[i] ? 1f : 0f) - k[i]) * 0.3f;
            int x = w - 62, y = h - 64;
            key(c, "W", x + 20, y, k[0]);
            key(c, "A", x, y + 20, k[1]);
            key(c, "S", x + 20, y + 20, k[2]);
            key(c, "D", x + 40, y + 20, k[3]);
        }
    }

    static class DurabilityWarning extends Module {
        DurabilityWarning() { super("DurabilityWarning", Category.HUD); }
        @Override public void render(DrawContext c, int w, int h) {
            boolean low = false;
            for (EquipmentSlot s : ARMOR) {
                ItemStack st = mc().player.getEquippedStack(s);
                if (st.isDamageable() && st.getMaxDamage() - st.getDamage() < st.getMaxDamage() * 0.15) low = true;
            }
            if (!low || System.currentTimeMillis() % 1000 >= 650) return;
            String t = "Броня почти сломана!";
            int tw = Gfx.width(t) + 18;
            Gfx.panel(c, w / 2 - tw / 2, h / 2 - 60, tw, 18);
            Gfx.text(c, t, w / 2 - tw / 2 + 9, h / 2 - 55, 0xFFFF6C7C);
        }
    }

    static class LowHealth extends Module {
        LowHealth() { super("LowHealth", Category.HUD); }
        @Override public void render(DrawContext c, int w, int h) {
            if (mc().player.getHealth() > 6) return;
            double pulse = 0.6 + 0.4 * Math.sin(System.currentTimeMillis() / 180.0);
            int a = (int) (95 * pulse);
            int full = (a << 24) | 0xFF0030, none = 0x00FF0030;
            c.fillGradient(0, 0, w, 40, full, none);
            c.fillGradient(0, h - 40, w, h, none, full);
            for (int i = 0; i < 20; i++) {
                int ai = (int) (a * (1f - i / 20f));
                int col = (ai << 24) | 0xFF0030;
                c.fill(i * 2, 40, i * 2 + 2, h - 40, col);
                c.fill(w - i * 2 - 2, 40, w - i * 2, h - 40, col);
            }
        }
    }

    static class AimDots extends Module {
        AimDots() { super("AimDots", Category.HUD); }
        @Override public void render(DrawContext c, int w, int h) {
            boolean on = mc().targetedEntity instanceof LivingEntity;
            int col = on ? 0xFFFF4D6D : Gfx.accent(0);
            int cx = w / 2, cy = h / 2, r = 7;
            Gfx.rrect(c, cx - r - 1, cy - r - 1, 3, 3, 1, col);
            Gfx.rrect(c, cx + r - 1, cy - r - 1, 3, 3, 1, col);
            Gfx.rrect(c, cx - r - 1, cy + r - 1, 3, 3, 1, col);
            Gfx.rrect(c, cx + r - 1, cy + r - 1, 3, 3, 1, col);
        }
    }

    // ------------------------------------------------------------- EFFECTS
    static class HitParticles extends Module {
        final Setting.Num count = num("Particles", 14, 4, 40, 2);
        HitParticles() { super("HitParticles", Category.EFFECTS); }
        @Override public void onAttack(Entity e) {
            Gfx.burst(e, ParticleTypes.FIREWORK, count.i(), 0.3);
            Gfx.ring(e.getX(), e.getY() + 0.1, e.getZ(), ParticleTypes.END_ROD, 20, 0.5, 0.06);
        }
    }

    static class CritEffect extends Module {
        CritEffect() { super("CritEffect", Category.EFFECTS); }
        @Override public void onAttack(Entity e) {
            Gfx.burst(e, ParticleTypes.CRIT, 20, 0.6);
            Gfx.burst(e, ParticleTypes.ENCHANTED_HIT, 10, 0.4);
        }
    }

    static class KillEffect extends Module {
        KillEffect() { super("KillEffect", Category.EFFECTS); }
        @Override public void tick() {
            LivingEntity t = State.lastTarget;
            if (t == null || State.killDone) return;
            if (System.currentTimeMillis() - State.lastHitTime > 3000) { State.killDone = true; return; }
            if (t.isDead() || t.getHealth() <= 0 || t.isRemoved()) {
                State.killDone = true;
                Gfx.burst(t, ParticleTypes.TOTEM_OF_UNDYING, 50, 0.8);
                Gfx.ring(t.getX(), t.getY() + 0.1, t.getZ(), ParticleTypes.END_ROD, 32, 0.9, 0.1);
                mc().getSoundManager().play(PositionedSoundInstance.master(SoundEvents.ENTITY_PLAYER_LEVELUP, 1f, 0.6f));
            }
        }
    }

    static class HitSound extends Module {
        final Setting.Mode snd = mode("Sound", "Orb", "Arrow", "Chime", "Crit");
        HitSound() { super("HitSound", Category.EFFECTS); }
        @Override public void onAttack(Entity e) {
            SoundEvent s = switch (snd.idx) {
                case 1 -> SoundEvents.ENTITY_ARROW_HIT_PLAYER;
                case 2 -> SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME;
                case 3 -> SoundEvents.ENTITY_PLAYER_ATTACK_CRIT;
                default -> SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP;
            };
            mc().getSoundManager().play(PositionedSoundInstance.master(s, snd.idx == 0 ? 1.6f : 1.2f, 0.6f));
        }
    }

    static class Trails extends Module {
        final Setting.Mode style = mode("Style", "Glow", "Spark", "Magic");
        Trails() { super("Trails", Category.EFFECTS); }
        @Override public void tick() {
            var p = mc().player;
            if (State.speed < 1.0) return;
            ParticleEffect pe = style.idx == 1 ? ParticleTypes.ELECTRIC_SPARK
                : style.idx == 2 ? ParticleTypes.ENCHANT : ParticleTypes.END_ROD;
            mc().world.addParticle(pe, p.getX() + Gfx.r() * 0.3, p.getY() + 0.1,
                p.getZ() + Gfx.r() * 0.3, 0, 0.01, 0);
        }
    }

    static class JumpCircles extends Module {
        boolean wasGround = true;
        JumpCircles() { super("JumpCircles", Category.EFFECTS); }
        @Override public void tick() {
            var p = mc().player;
            if (wasGround && !p.isOnGround() && p.getVelocity().y > 0) {
                Gfx.ring(p.getX(), p.getY() + 0.05, p.getZ(), ParticleTypes.END_ROD, 36, 0.3, 0.15);
                Gfx.ring(p.getX(), p.getY() + 0.05, p.getZ(), ParticleTypes.END_ROD, 24, 0.5, 0.08);
            }
            wasGround = p.isOnGround();
        }
    }

    static class Halo extends Module {
        double a;
        Halo() { super("Halo", Category.EFFECTS); }
        @Override public void tick() {
            var p = mc().player;
            if (mc().options.getPerspective().isFirstPerson()) return;
            a += 0.45;
            for (int i = 0; i < 2; i++) {
                double ang = a + i * Math.PI;
                mc().world.addParticle(ParticleTypes.END_ROD, p.getX() + Math.cos(ang) * 0.4,
                    p.getY() + p.getHeight() + 0.2, p.getZ() + Math.sin(ang) * 0.4, 0, 0, 0);
            }
        }
    }

    // --------------------------------------------------------------- WORLD
    static class GlowEsp extends Module {
        GlowEsp() { super("GlowESP", Category.WORLD); }
        @Override public void tick() {
            for (var e : mc().world.getPlayers())
                if (e != mc().player) e.setGlowing(!Friends.is(e.getName().getString()));
        }
        @Override public void onDisable() {
            if (mc().world == null) return;
            for (var e : mc().world.getPlayers()) e.setGlowing(false);
        }
    }

    static class Hitboxes extends Module {
        Hitboxes() { super("Hitboxes", Category.WORLD); }
        @Override public void tick() { mc().getEntityRenderDispatcher().setRenderHitboxes(true); }
        @Override public void onDisable() { mc().getEntityRenderDispatcher().setRenderHitboxes(false); }
    }

    static class Fullbright extends Module {
        Fullbright() { super("Fullbright", Category.WORLD); }
        @Override public void tick() {
            var p = mc().player;
            var i = p.getStatusEffect(StatusEffects.NIGHT_VISION);
            if (i == null || i.getDuration() < 600)
                p.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 1200, 0, false, false, false));
        }
        @Override public void onDisable() {
            if (mc().player != null) mc().player.removeStatusEffect(StatusEffects.NIGHT_VISION);
        }
    }

    static class Zoom extends Module {
        Integer old;
        final Setting.Num fov = num("FOV", 30, 30, 70, 5);
        Zoom() { super("Zoom", Category.WORLD); }
        @Override public void tick() {
            var opt = mc().options.getFov();
            if (EvelineClient.zoomKey.isPressed()) {
                if (old == null) old = opt.getValue();
                opt.setValue(fov.i());
            } else if (old != null) {
                opt.setValue(old);
                old = null;
            }
        }
        @Override public void onDisable() {
            if (old != null) { mc().options.getFov().setValue(old); old = null; }
        }
    }

    static class ClearWeather extends Module {
        ClearWeather() { super("ClearWeather", Category.WORLD); }
        @Override public void tick() {
            mc().world.setRainGradient(0f);
            mc().world.setThunderGradient(0f);
        }
    }

    static class AutoSprint extends Module {
        AutoSprint() { super("AutoSprint", Category.WORLD); }
        @Override public void tick() {
            var p = mc().player;
            if (mc().options.forwardKey.isPressed() && !p.horizontalCollision && !p.isSneaking()
                && p.getHungerManager().getFoodLevel() > 6) p.setSprinting(true);
        }
    }

    static class FriendProtect extends Module {
        FriendProtect() { super("FriendProtect", Category.WORLD); }
    }

    // -------------------------------------------------------------- CLIENT
    static class Interface extends Module {
        Interface() {
            super("Interface", Category.CLIENT);
            enabled = true;
            THEME = mode("Theme", "Pulse", "Ocean", "Sunset", "Mint", "Rainbow");
            HUD_ALPHA = num("HUD opacity", 0.75, 0.3, 1.0, 0.05);
        }
        @Override public void setEnabled(boolean v) {}
    }
}
