package com.silverignis.skills;

import com.badlogic.gdx.math.MathUtils;
import com.silverignis.skills.slots.SkillSlots;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.function.Predicate;

/** Per-caster skill membership and sampling. The caster supplies battle-specific exclusions. */
public final class SkillDeck {
    private final Set<Skill> skills = new LinkedHashSet<>();

    public void add(Skill skill)     { if (skill != null) skills.add(skill); }
    public void remove(Skill skill)  { skills.remove(skill); }
    public boolean contains(Skill s) { return skills.contains(s); }
    public int size()                 { return skills.size(); }
    public Collection<Skill> all()   { return Collections.unmodifiableCollection(skills); }

    /** Draw without replacement, excluding staged skills and other reserved or unavailable cards. */
    public List<Skill> drawHand(int n, SkillSlots slots, Predicate<Skill> excluded) {
        List<Skill> eligible = new ArrayList<>(skills.size());
        for (Skill s : skills) {
            if (slots.contains(s) || excluded.test(s)) continue;
            eligible.add(s);
        }
        Collections.shuffle(eligible, new Random(MathUtils.random.nextLong()));
        return eligible.subList(0, Math.min(n, eligible.size()));
    }
}
