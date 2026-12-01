package com.silverignis.skills;

public record FrameData(int startup, int active, int recovery) {
    public FrameData {
        if (startup < 0 || recovery < 0) throw new IllegalArgumentException("negative phase length");
        if (active < 1 ) throw new IllegalArgumentException("active must be at least 1 frame");
    }

    /** Shape defaults matching the pre-refactor timings; null means the cast commits the caster to nothing. */
    static FrameData defaultFor(Skill.Shape shape) {
        return  switch (shape) {
            case STRIKE -> new FrameData(6, 12, 6);
            case BEAM -> new FrameData(12, 42, 0);
            default -> null;
        };
    }
}
