package com.silverignis.ui.staging;

/** Stage coordinates for a fixed-size hand. Scroll by whole cards at the visible edges. */
public record HandLayout(int size, int first) {
    public static final int VISIBLE = 6;
    public static final float WIDTH = StagingLayout.CARD_WIDTH, HEIGHT = StagingLayout.CARD_HEIGHT, STEP = WIDTH + 0.24f;
    public static final float Y = StagingLayout.HAND_Y, LIFT = StagingLayout.LIFT, CENTER = StagingLayout.WIDTH / 2;
    public static final float MARGIN = CENTER - VISIBLE * STEP / 2, INDICATOR = MARGIN - 0.42f;

    public static HandLayout follow(int size, int selected, int previousFirst) {
        int focus = Math.clamp(selected, 0, Math.max(0, size - 1));
        int first = Math.clamp(previousFirst, Math.max(0, focus - VISIBLE + 1),
            Math.min(focus, Math.max(0, size - VISIBLE)));
        return new HandLayout(size, first);
    }

    public float x(int index) {
        return CENTER - WIDTH / 2f + (index - first - (Math.min(size, VISIBLE) - 1) / 2f) * STEP;
    }

    public int hiddenRight() { return Math.max(0, size - first - VISIBLE); }
}
