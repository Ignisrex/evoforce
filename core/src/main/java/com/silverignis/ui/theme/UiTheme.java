package com.silverignis.ui.theme;

import com.badlogic.gdx.graphics.Color;

/**
 * Shared "Neural Link OS" palette + metrics — one set of numbers for the
 * staging overlay and the battle HUDs, so a tweak here moves everything
 * together.
 */
public final class UiTheme {

    private UiTheme() {}

    // ── palette ─────────────────────────────────────────────────────────────
    public static final Color CYAN      = rgb(0x00, 0xdb, 0xe7);
    public static final Color CYAN_HI   = rgb(0x00, 0xf2, 0xff);
    public static final Color GOLD      = rgb(0xff, 0xd8, 0x1d);
    public static final Color DEBT = rgb(0xc4, 0x97, 0xff);
    public static final Color WARNING = rgb(0xff, 0x85, 0x52);
    public static final Color CRITICAL = rgb(0xff, 0x64, 0x71);
    public static final Color RECOVERY = rgb(0x66, 0xf4, 0xc5);
    public static final Color MANA = rgb(0x3d, 0x8b, 0xff);
    public static final Color TEXT      = rgb(0xdf, 0xe2, 0xeb);
    public static final Color TEXT_DIM  = rgb(0xb9, 0xca, 0xcb);
    public static final Color SLOT_EDGE = withA(TEXT_DIM, 0.22f);
    public static final Color BENEFIT   = rgb(0x40, 0xd9, 0x4d);
    public static final Color DETRIMENT = rgb(0xf2, 0x40, 0x33);
    public static final Color OUTLINE   = rgb(0x84, 0x94, 0x95);
    public static final Color OUTLINE_V = rgb(0x3a, 0x49, 0x4b);
    public static final Color PANEL     = rgba(0x18, 0x1c, 0x22, 0.86f);
    public static final Color CARD      = rgba(0x26, 0x2a, 0x31, 0.90f);
    public static final Color CARD_HI   = rgb(0x31, 0x35, 0x3c);
    public static final Color SURF_LOW  = rgba(0x0a, 0x0e, 0x14, 0.85f);
    public static final Color GLOSS     = rgba(0x12, 0x16, 0x1c, 0.97f); // glossary modals: near-opaque so text reads over anything
    public static final Color STATBOX   = rgba(0x1c, 0x20, 0x26, 0.9f);
    public static final Color DIM       = rgba(0x00, 0x00, 0x00, 0.45f);

    public static final Color CYAN_45      = withA(CYAN, 0.45f);
    public static final Color OUTLINE_80   = withA(OUTLINE, 0.8f);
    public static final Color OUTLINE_60   = withA(OUTLINE, 0.6f);
    public static final Color OUTLINE_V_60 = withA(OUTLINE_V, 0.6f);
    public static final Color CARD_70      = withA(CARD, 0.7f);

    // ── metrics (world units) ───────────────────────────────────────────────
    public static final float BORDER        = 0.02f;
    public static final float BORDER_THIN   = BORDER * 0.4f;  // dividers, stat boxes, charge bar
    public static final float BORDER_HEAVY  = BORDER * 0.8f;  // corner brackets, cursor
    public static final float CORNER_RADIUS = 0.07f;          // rounded corners on panels/cards/boxes
    public static final float GLOW_WIDTH    = 0.10f;          // neon spill past panel/card borders

    public static Color rgb(int r, int g, int b) { return new Color(r / 255f, g / 255f, b / 255f, 1f); }
    public static Color rgba(int r, int g, int b, float a) { return new Color(r / 255f, g / 255f, b / 255f, a); }
    public static Color withA(Color c, float a) { return new Color(c.r, c.g, c.b, a); }
}
