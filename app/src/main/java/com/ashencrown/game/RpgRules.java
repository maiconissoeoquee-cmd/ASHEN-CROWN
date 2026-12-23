package com.ashencrown.game;

public final class RpgRules {
    private RpgRules() { }

    public static int xpToNextLevel(int level) {
        return 80 + Math.max(1, level) * 35;
    }

    public static int damage(int attack, int defence, boolean heavy) {
        int raw = attack + (heavy ? 8 : 0) - Math.max(0, defence);
        return Math.max(1, raw);
    }

    public static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }
}
