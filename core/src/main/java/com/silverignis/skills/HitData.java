package com.silverignis.skills;

public record HitData(int hitstun, int hitstop) {
    public HitData {
        if (hitstun < 0 || hitstop < 0) throw new IllegalArgumentException("negative hit data");
    }

    static HitData defaultFor(Skill.Shape shape, boolean lob) {
        if (lob) return new HitData(20, 4);
        return switch (shape) {
            case STRIKE -> new HitData(24, 6);
            case PROJECTILE -> new HitData(12, 3);
            case BEAM -> new HitData(20, 4);
            case AURA, ZONE -> new HitData(0,0);
        };
    }
}
