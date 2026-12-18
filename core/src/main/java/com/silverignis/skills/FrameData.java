package com.silverignis.skills;

public record FrameData(int startup, int active, int recovery) {
    public FrameData {
        if (startup < 0 || recovery < 0) throw new IllegalArgumentException("negative phase length");
        if (active < 1 ) throw new IllegalArgumentException("active must be at least 1 frame");
    }

    static FrameData defaultFor(Skill.Shape shape, boolean lob) {
        if (lob) return new FrameData(8, 1, 12);
        return switch (shape) {
            case STRIKE -> new FrameData(8, 12, 6);
            case BEAM -> new FrameData(13, 42, 7);
            case PROJECTILE -> new FrameData(9, 1, 12);
            case AURA, ZONE -> new FrameData(6, 1, 6);
        };
    }
}
