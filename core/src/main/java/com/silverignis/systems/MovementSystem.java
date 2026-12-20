package com.silverignis.systems;

import com.badlogic.gdx.math.GridPoint2;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.silverignis.animation.ActionPose;
import com.silverignis.components.*;
import com.silverignis.entities.Battlefield;
import com.silverignis.systems.combat.Combatant;
import com.silverignis.systems.combat.Trigger;
import com.silverignis.systems.combat.TriggerBus;
import com.silverignis.systems.combat.event.TriggerEvent;

import java.util.HashMap;
import java.util.Map;

/**
 * Sole owner of entity position writes. Input steps go through
 * {@link #tryGridStep} (action commitment, movement-blocking status, per-entity
 * {@link GridBounds}); skill-driven dashes go through
 * {@link #forceGridTeleport}, which clamps only to the global grid edge so a
 * Strike's HIT phase can drive the caster into enemy territory.
 *
 * Knows nothing about the camera: it hands the animation controller tiles, and
 * the render pass turns those into screen positions.
 */
public final class MovementSystem {

    private final BattleState battleState;
    private final TriggerBus triggerBus;

    private final Map<Combatant, GridPoint2> home = new HashMap<>();

    public MovementSystem(BattleState battleState, TriggerBus triggerBus) {
        this.battleState = battleState;
        this.triggerBus = triggerBus;
    }

    public boolean tryGridStep(Combatant combatant, Direction dir) {
        if (!combatant.canMove()) return false;
        if (combatant.getStatusContainer().consumeMoveAttempt()) {
            triggerBus.fire(new TriggerEvent(Trigger.ON_GRAVITY_CONSUMED, combatant, null));
            return false;
        }

        GridMovement gridMovement = combatant.getGridMovement();
        GridBounds bounds = gridMovement.getBounds();
        GridPosition pos = gridMovement.getPosition();

        int fromCol = pos.getCol();
        int fromRow = pos.getRow();
        // Only a skill moves a combatant outside its own tiles, and a step cannot be taken from there.
        if (!inOwnTiles(combatant)) return false;

        int newCol = MathUtils.clamp(fromCol + dir.dCol, bounds.minCol, bounds.maxCol);
        int newRow = MathUtils.clamp(fromRow + dir.dRow, bounds.minRow, bounds.maxRow);
        if (newCol == fromCol && newRow == fromRow) return false;

        if (battleState.tilesOccupied(newCol, newRow)) return false;

        gridMovement.stepTo(newCol, newRow);
        combatant.getActionController().begin(ActionController.STEP, ActionPose.MOVE);
        // Stepping away ends the combo anchor: the new tile is where the combatant now lives.
        home.remove(combatant);
        triggerBus.fire(new TriggerEvent(Trigger.ON_MOVE, combatant, null));
        return true;
    }

    public void forceGridTeleport(Combatant combatant, int col, int row){
        int c = MathUtils.clamp(col, 0, Battlefield.COLS - 1);
        int r = MathUtils.clamp(row, 0, Battlefield.ROWS - 1);
        combatant.getGridMovement().teleportTo(c, r);
    }

    /** A strike may stay in place, but cannot cross a newly occupied tile. */
    public boolean dash(Combatant combatant, int col, int row) {
        int fromCol = combatant.getCol(), fromRow = combatant.getRow();
        if (row != fromRow || col < 0 || col >= Battlefield.COLS) return false;
        if (col == fromCol) return true;
        int dir = Integer.compare(col, fromCol);
        for (int c = fromCol; c != col; c += dir) {
            if (battleState.tilesOccupied(c + dir, row)) return false;
        }
        forceGridTeleport(combatant, col, row);
        home.putIfAbsent(combatant, new GridPoint2(fromCol, fromRow));
        triggerBus.fire(new TriggerEvent(Trigger.ON_MOVE, combatant, null));
        return true;
    }

    public void returnHome(Combatant combatant) {
        GridPoint2 h = home.remove(combatant);
        if (h!=null) forceGridTeleport(combatant, h.x, h.y);
    }

    void forgetHome(Combatant combatant) {
        home.remove(combatant);
    }

    void recoilHome(Combatant combatant) {
        GridPoint2 origin = home.remove(combatant);
        if (origin == null) return;
        combatant.getGridMovement().recoilTo(origin.x, origin.y,
            combatant.getActionController().remainingHitstun());
    }

    /** A pull or push stops at the edge of the victim's own tiles, and leaves a dashed-out combatant alone. */
    public void applyDisplacement(Combatant combatant, int tiles, Direction dir) {
        if (!inOwnTiles(combatant)) return;
        GridBounds bounds = combatant.getGridMovement().getBounds();
        GridPosition pos = combatant.getGridMovement().getPosition();
        int newCol = MathUtils.clamp(pos.getCol() + dir.dCol * tiles, bounds.minCol, bounds.maxCol);
        int newRow = MathUtils.clamp(pos.getRow() + dir.dRow * tiles, bounds.minRow, bounds.maxRow);
        if (newCol == pos.getCol() && newRow == pos.getRow()) return;
        if (combatant.getActionController().isStunned()) forgetHome(combatant);
        combatant.getGridMovement().teleportTo(newCol, newRow);
    }

    private static boolean inOwnTiles(Combatant combatant) {
        GridBounds bounds = combatant.getGridMovement().getBounds();
        int col = combatant.getCol(), row = combatant.getRow();
        return col >= bounds.minCol && col <= bounds.maxCol && row >= bounds.minRow && row <= bounds.maxRow;
    }

    /** Free (non-grid) movement — the overworld avatar. Static because it touches
     *  no battle state: there is no roster to collide with out there. */
    public static void applyFreeInput(FreePosition free, float dx, float dy, float delta) {
        Rectangle b = free.getBounds();
        float nx = MathUtils.clamp(free.getX() + dx * free.getSpeed() * delta, b.x, b.x + b.width);
        float ny = MathUtils.clamp(free.getY() + dy * free.getSpeed() * delta, b.y, b.y + b.height);
        free.set(nx, ny);
    }
}
