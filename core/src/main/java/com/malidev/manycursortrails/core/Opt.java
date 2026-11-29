package com.malidev.manycursortrails.core;

import java.util.Locale;

/** One setting: its value, its limits and how the settings screen shows it. */
public final class Opt {
    public enum Kind { BOOL, INT, FLOAT, ENUM, COLOR }

    public final String key, label, tip, page, section, unit;
    public final Kind kind;
    public final double min, max, step, def;
    public final String[] choices;
    boolean basic;
    private Opt parent;
    private int[] parentValues;
    private double value;

    Opt(String page, String section, String key, String label, String tip, Kind kind, double def, double min, double max, double step, String unit, String[] choices) {
        this.page = page;
        this.section = section;
        this.key = key;
        this.label = label;
        this.tip = tip;
        this.kind = kind;
        this.def = def;
        this.min = min;
        this.max = max;
        this.step = step;
        this.unit = unit;
        this.choices = choices;
        this.value = def;
    }

    /** Also listed on the Basic page. */
    Opt basic() {
        basic = true;
        return this;
    }

    /** Shown only while {@code other} is not zero or, with {@code values} given, holds one of them. */
    Opt when(Opt other, int... values) {
        parent = other;
        parentValues = values;
        return this;
    }

    public boolean visible() {
        if (parent == null) return true;
        if (!parent.visible()) return false;
        if (parentValues.length == 0) return parent.on();
        for (int v : parentValues) if (v == parent.i()) return true;
        return false;
    }

    public double get() { return value; }
    public float f() { return (float) value; }
    public int i() { return (int) Math.round(value); }
    public boolean on() { return value != 0; }
    /** The value as a share: a setting shown in percent, read as 0..1. */
    public float pct() { return (float) (value * 0.01); }
    public boolean isDefault() { return value == def; }

    /** Stores a value after forcing it into the setting's range and onto its step. */
    public boolean set(double v) {
        if (kind == Kind.COLOR) v = (double) (int) (long) v;
        else if (kind == Kind.BOOL) v = v != 0 ? 1 : 0;
        else {
            if (Double.isNaN(v)) v = def;
            if (step > 0) v = min + Math.round((v - min) / step) * step;
            v = Math.max(min, Math.min(max, v));
        }
        if (v == value) return false;
        value = v;
        return true;
    }

    public void reset() { value = def; }

    /** The value as the settings screen prints it. */
    public String text() { return text(value); }

    /** The default, printed the same way. */
    public String defaultText() { return text(def); }

    private String text(double v) {
        switch (kind) {
            case BOOL: return v != 0 ? "ON" : "OFF";
            case ENUM: return choices[Math.max(0, Math.min(choices.length - 1, (int) Math.round(v)))];
            case COLOR: return String.format(Locale.ROOT, "#%06X", (int) (long) v & 0xFFFFFF);
            default: return number(v) + (unit.isEmpty() ? "" : " " + unit);
        }
    }

    private String number(double v) {
        if (kind == Kind.INT || step >= 1) return Long.toString(Math.round(v));
        return String.format(Locale.ROOT, step >= 0.1 ? "%.1f" : "%.2f", v);
    }

    /** The value as the config file and the clipboard carry it. */
    public String encode() {
        if (kind == Kind.COLOR) return String.format(Locale.ROOT, "%08X", i());
        if (kind == Kind.ENUM) return choices[Math.max(0, Math.min(choices.length - 1, i()))];
        if (kind == Kind.BOOL) return on() ? "true" : "false";
        return number(value);
    }

    /** Reads what {@link #encode} wrote; anything unreadable leaves the value alone. */
    public void decode(String s) {
        try {
            if (kind == Kind.COLOR) set((int) Long.parseLong(s.replace("#", ""), 16));
            else if (kind == Kind.BOOL) set("true".equalsIgnoreCase(s) ? 1 : 0);
            else if (kind == Kind.ENUM) {
                for (int n = 0; n < choices.length; n++) if (choices[n].equalsIgnoreCase(s)) set(n);
            } else set(Double.parseDouble(s));
        } catch (NumberFormatException ignored) {
        }
    }
}
