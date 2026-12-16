package com.silverignis.render;

import java.util.Set;

/** Declaration order defines the quality cycle. Off is always available. */
public enum MsaaMode {
    OFF(0), X4(4), X8(8);

    public final int samples;
    public final String label;

    MsaaMode(int samples) {
        this.samples = samples;
        label = samples == 0 ? "off" : samples + "x";
    }

    public static MsaaMode parse(String value) {
        if ("false".equalsIgnoreCase(value)) return OFF;
        for (MsaaMode mode : values()) {
            if (mode.label.equalsIgnoreCase(value) || Integer.toString(mode.samples).equals(value)) return mode;
        }
        return X4;
    }

    public MsaaMode next(Set<MsaaMode> supported) {
        for (MsaaMode mode : values()) {
            if (mode.samples > samples && supported.contains(mode)) return mode;
        }
        return OFF;
    }

    public MsaaMode bestAvailable(Set<MsaaMode> supported) {
        MsaaMode best = OFF;
        for (MsaaMode mode : values()) {
            if (mode.samples <= samples && supported.contains(mode)) best = mode;
        }
        return best;
    }
}
