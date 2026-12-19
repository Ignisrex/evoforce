package com.silverignis.systems.combat.status;

import com.silverignis.entities.Battlefield;
import com.silverignis.particles.Anchor;
import com.silverignis.particles.Channel;
import com.silverignis.particles.Drive;
import com.silverignis.particles.Vfx;
import com.silverignis.systems.combat.*;

public class CombustionStatus extends TimedStatus {

    public static final int DETONATE_THRESHOLD = 2;
    public static final float STACK_LIFETIME = 4f;
    public static final int EXPLOSION_DMG = 50;

    private int stacks;

    public CombustionStatus(int stacks) {
        super(StatusType.COMBUSTION, STACK_LIFETIME, 0.1f);
        this.stacks = stacks;
    }

    @Override
    public void mergeFrom(Status incoming) {
        stacks += incoming.stacks();
        resetDuration(STACK_LIFETIME);
    }

    @Override
    public int stacks() {
        return stacks;
    }

    @Override
    protected void onTick(StatusContext ctx) {
        if (stacks < DETONATE_THRESHOLD) return;
        stacks = 0;
        expire();
        int col = ctx.owner().getCol(), row = ctx.owner().getRow();
        ctx.damageOwner(type, EXPLOSION_DMG);
        ctx.battlefield().setPanel(col, row, Battlefield.PanelType.FIRE);
        Vfx.combustionExplosion().play(ctx.particles(),
            Anchor.at(Battlefield.floorX(col), 0.50f, Battlefield.floorZ(row)),
            Drive.FULL, Channel.COMBAT);
    }
}
