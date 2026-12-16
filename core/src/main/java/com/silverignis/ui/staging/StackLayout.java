package com.silverignis.ui.staging;

/** FIFO from top to bottom. Only the inspected row expands, without moving the stack bounds. */
public record StackLayout(int count, int expanded) {
    public static final float SCALE = 0.88f;
    public static final float WIDTH = HandLayout.WIDTH * SCALE;
    public static final float HEIGHT = HandLayout.HEIGHT * SCALE;
    public static final float TOP = StagingLayout.BODY_TOP - 0.83f, BOTTOM = StagingLayout.DETAIL_Y + 0.08f;

    public static float x(int slot) { return StagingLayout.STACK_X + (slot + 0.5f) * StagingLayout.COLUMN - WIDTH / 2; }

    public float step() {
        return Math.min(0.47f, (TOP - BOTTOM - HEIGHT) / Math.max(1, count - 1));
    }

    public float y(int depth) {
        if (depth < expanded) return TOP - (depth + 1) * step();
        return TOP - HEIGHT - depth * step();
    }
}
