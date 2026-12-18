package com.silverignis.ui.staging;

/** Shared 16:9 stage coordinates. The middle lane holds the targeting preview. */
public final class StagingLayout {
    private StagingLayout() {}

    public static final float WIDTH = 16f, HEIGHT = 9f, EDGE = 0.30f, GAP = 0.20f;
    public static final float HEADER_TOP = HEIGHT - EDGE, HEADER_HEIGHT = 1.35f, SIDE = 4.2f;
    public static final float FOOTER_HEIGHT = 0.48f;
    public static final float CARD_WIDTH = 1.68f, CARD_HEIGHT = 2.10f;
    public static final float HAND_Y = FOOTER_HEIGHT + 0.16f, LIFT = 0.11f;
    public static final float DETAIL_X = EDGE, DETAIL_W = 4.65f;
    public static final float DETAIL_Y = HAND_Y + LIFT + CARD_HEIGHT + 0.17f;
    public static final float BODY_TOP = HEADER_TOP - HEADER_HEIGHT - 0.25f;
    public static final float DETAIL_H = BODY_TOP - DETAIL_Y;
    public static final float PREVIEW_X = DETAIL_X + DETAIL_W + GAP, PREVIEW_W = 3.02f;
    public static final float STACK_X = PREVIEW_X + PREVIEW_W + GAP, STACK_W = WIDTH - EDGE - STACK_X;
    public static final float COLUMN = STACK_W / 3;
}
