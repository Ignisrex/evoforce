package com.silverignis.skills;

import com.silverignis.components.ActionController;
import org.junit.jupiter.api.Test;

import static com.silverignis.skills.Skill.Shape.*;
import static org.junit.jupiter.api.Assertions.*;

class ComboTimingTest {
    @Test void lobUsesItsOwnStartupAndKeepsProjectileRecovery() {
        assertEquals(new FrameData(8, 1, 12), FrameData.defaultFor(PROJECTILE, true));
        assertEquals(new FrameData(9, 1, 12), FrameData.defaultFor(PROJECTILE, false));
        assertEquals(new FrameData(6, 1, 6), FrameData.defaultFor(AURA, false));
        assertEquals(new FrameData(6, 1, 6), FrameData.defaultFor(ZONE, false));
        assertEquals(0, HitData.defaultFor(AURA, false).hitstun());
        assertEquals(0, HitData.defaultFor(ZONE, false).hitstun());
    }

    @Test void dashAndBeamKeepOriginalHitstunWithShorterWindups() {
        assertEquals(new FrameData(8, 12, 6), FrameData.defaultFor(STRIKE, false));
        assertEquals(new FrameData(13, 42, 7), FrameData.defaultFor(BEAM, false));
        assertEquals(32, HitData.defaultFor(STRIKE, false).hitstun());
        assertEquals(27, HitData.defaultFor(BEAM, false).hitstun());
        assertEquals(27, HitData.defaultFor(PROJECTILE, true).hitstun());
        assertEquals(16, HitData.defaultFor(PROJECTILE, false).hitstun());
    }

    @Test void firstActiveFrameStrikeLeavesSevenPossibleBeamStarts() {
        var caster = new ActionController();
        var target = new ActionController();
        var frames = FrameData.defaultFor(STRIKE, false);
        var hit = HitData.defaultFor(STRIKE, false);
        caster.begin(frames);
        for (int i = 0; i < frames.startup(); i++) caster.advance();
        target.stun(hit.hitstun());
        target.hitstop(hit.hitstop());
        if (hit.freezesCaster()) caster.hitstop(hit.hitstop());
        while (!caster.canChain()) {
            caster.advance();
            target.advance();
        }
        int remaining = 0;
        while (target.isStunned()) {
            remaining++;
            target.advance();
        }
        assertEquals(7, remaining - FrameData.defaultFor(BEAM, false).startup());
    }

    @Test void projectileToBeamAtPointBlankHasSevenPossibleStarts() {
        var hit = HitData.defaultFor(PROJECTILE, false);
        int firstFree = hit.hitstun() + hit.hitstop();
        int beamHit = FrameData.defaultFor(PROJECTILE, false).active()
            + FrameData.defaultFor(BEAM, false).startup();
        assertEquals(7, firstFree - beamHit);
    }
}
