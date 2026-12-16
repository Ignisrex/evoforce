package com.silverignis.environment.panels.nature;

import com.silverignis.entities.Battlefield;

/** Render time only. Positive values grow, negative values wilt, magnitude is visible height. */
public final class NatureMotion {
    static final float GROW_SECONDS = .42f;
    static final float WILT_SECONDS = .24f;
    private final float[] heights = new float[Battlefield.COLS * Battlefield.ROWS];
    private boolean initialized;

    static int index(int col, int row) {
        return col * Battlefield.ROWS + row;
    }

    public float[] heights() { return heights; }

    boolean wilting(int col, int row) {
        return heights[index(col, row)] < 0;
    }

    /** True when a retiring tile must be removed from the batch, including interrupted wilts. */
    public boolean update(Battlefield board, float dt) {
        boolean expired = false;
        for (int c = 0; c < Battlefield.COLS; c++) {
            for (int r = 0; r < Battlefield.ROWS; r++) {
                int i = index(c, r);
                float h = Math.abs(heights[i]);
                heights[i] = switch (board.getPanel(c, r)) {
                    case NATURE -> initialized ? Math.min(1, h + dt / GROW_SECONDS) : 1;
                    case NORMAL -> -Math.max(0, h - dt / WILT_SECONDS);
                    default -> 0;
                };
                if (h > 0 && heights[i] == 0) expired = true;
            }
        }
        initialized = true;
        return expired;
    }
}
