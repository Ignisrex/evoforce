package com.silverignis.ui.cards;

public record SkillCardStyle(float width, float height, float inset, float promptInset, float promptBottom) {
    public static final SkillCardStyle COMBAT = new SkillCardStyle(0.80f, 0.76f, 0.08f, 0.06f, 0.035f);
    public static final SkillCardStyle LOADED = new SkillCardStyle(0.60f, 0.57f, 0.06f, 0.05f, 0.025f);
}
