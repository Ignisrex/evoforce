package com.silverignis.skills;

public record FrameData(int startup, int active, int recovery) {
    public FrameData {
        if (startup < 0 || recovery < 0) throw new IllegalArgumentException("negative phase length");
        if (active < 1 ) throw new IllegalArgumentException("active must be at least 1 frame");
    }

    static FrameData defaultFor(Skill.Shape shape) {
        return switch (shape) {
            case STRIKE -> new FrameData(6, 12, 6);
            case BEAM -> new FrameData(12, 42, 10);
            case PROJECTILE -> new FrameData(6, 1, 12);
            case AURA, ZONE -> new FrameData(4, 1, 6);
        };
    }
}
