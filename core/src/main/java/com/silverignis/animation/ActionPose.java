package com.silverignis.animation;

public enum ActionPose {
    ATTACK(AnimState.ATTACK_WINDUP, AnimState.ATTACK_RELEASE),
    CAST(AnimState.CAST_WINDUP, AnimState.CAST_RELEASE);

    public final AnimState windup, release;

    ActionPose(AnimState windup, AnimState release) {
        this.windup = windup;
        this.release = release;
    }

}
