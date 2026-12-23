package com.ashencrown.game;

import static org.junit.Assert.assertEquals;
import org.junit.Test;

public class RpgRulesTest {
    @Test
    public void xpRequirementGrowsWithLevel() {
        assertEquals(115, RpgRules.xpToNextLevel(1));
        assertEquals(150, RpgRules.xpToNextLevel(2));
    }

    @Test
    public void damageNeverFallsBelowOne() {
        assertEquals(1, RpgRules.damage(2, 20, false));
    }

    @Test
    public void heavyAttackAddsEightDamage() {
        assertEquals(16, RpgRules.damage(10, 2, true));
    }

    @Test
    public void clampKeepsValueInBounds() {
        assertEquals(0f, RpgRules.clamp(-2f, 0f, 1f), 0.001f);
        assertEquals(1f, RpgRules.clamp(2f, 0f, 1f), 0.001f);
    }
}
