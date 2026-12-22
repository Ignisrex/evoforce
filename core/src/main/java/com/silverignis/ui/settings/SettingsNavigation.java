package com.silverignis.ui.settings;

final class SettingsNavigation {
    private float delay;
    private int direction;

    int adjustment(boolean left, boolean right, boolean heldLeft, boolean heldRight, float delta) {
        if (left || right) {
            direction = left ? -1 : 1;
            delay = 0.35f;
            return direction;
        }
        if (direction == 0 || !(direction < 0 ? heldLeft : heldRight)) {
            direction = 0;
            return 0;
        }
        delay -= delta;
        if (delay > 0) return 0;
        delay = 0.08f;
        return direction;
    }
}
