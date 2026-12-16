package com.silverignis.ui.components;

/** Round upward so a still-active effect never reads as expired. */
public final class StatusReadout {
    private StatusReadout() {}

    public static int tenths(float seconds) {
        return (int) Math.ceil(Math.max(0f, seconds) * 10);
    }

    public static String time(float seconds) {
        int ticks = tenths(seconds);
        return ticks >= 100 ? (int) Math.ceil(ticks / 10.0) + "s"
            : ticks / 10 + "." + ticks % 10 + "s";
    }
}
