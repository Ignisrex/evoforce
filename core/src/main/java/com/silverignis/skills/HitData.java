package com.silverignis.skills;

public record HitData(int hitstun, int hitstop) {
    public HitData {
        if (hitstun < 0 || hitstop < 0) throw new IllegalArgumentException("negative hit data");
    }

    static HitData defaultFor(Skill.Shape shape, boolean lob) {
        if (lob) return new HitData(27, 4);
        return switch (shape) {
            case STRIKE -> new HitData(32, 10);
            case PROJECTILE -> new HitData(16, 3);
            case BEAM -> new HitData(27, 4);
            case AURA, ZONE -> new HitData(0,0);
        };
    }
}
