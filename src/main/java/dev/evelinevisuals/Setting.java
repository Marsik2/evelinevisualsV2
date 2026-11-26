package dev.evelinevisuals;

public abstract class Setting {
    public final String name;
    protected Setting(String name) { this.name = name; }
    public abstract String save();
    public abstract void load(String s);

    public static class Bool extends Setting {
        public boolean value;
        public float anim;
        public Bool(String n, boolean v) { super(n); value = v; anim = v ? 1f : 0f; }
        @Override public String save() { return String.valueOf(value); }
        @Override public void load(String s) { value = Boolean.parseBoolean(s); anim = value ? 1f : 0f; }
    }

    public static class Num extends Setting {
        public final double min, max, step;
        public double value;
        public Num(String n, double v, double min, double max, double step) {
            super(n); this.min = min; this.max = max; this.step = step; set(v);
        }
        public int i() { return (int) Math.round(value); }
        public void set(double v) {
            v = Math.max(min, Math.min(max, v));
            if (step > 0) v = Math.round(v / step) * step;
            value = Math.max(min, Math.min(max, v));
        }
        @Override public String save() { return String.valueOf(value); }
        @Override public void load(String s) { try { set(Double.parseDouble(s)); } catch (Exception ignored) {} }
    }

    public static class Mode extends Setting {
        public final String[] modes;
        public int idx;
        public Mode(String n, String... modes) { super(n); this.modes = modes; }
        public String get() { return modes[idx]; }
        public void next() { idx = (idx + 1) % modes.length; }
        @Override public String save() { return String.valueOf(idx); }
        @Override public void load(String s) {
            try { idx = Math.max(0, Math.min(modes.length - 1, Integer.parseInt(s.trim()))); } catch (Exception ignored) {}
        }
    }
}
