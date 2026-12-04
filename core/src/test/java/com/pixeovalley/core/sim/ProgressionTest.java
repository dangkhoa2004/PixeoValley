package com.pixeovalley.core.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** EXP, lên cấp, điểm kỹ năng và học kỹ năng. */
class ProgressionTest {

    @Test
    void expBelowThresholdDoesNotLevelUp() {
        Progression p = Progression.fresh().gainExp(60, 100);
        assertEquals(1, p.level());
        assertEquals(60, p.exp());
        assertEquals(0, p.skillPoints());
    }

    @Test
    void reachingThresholdLevelsUpAndGrantsSkillPoint() {
        Progression p = Progression.fresh().gainExp(100, 100);
        assertEquals(2, p.level());
        assertEquals(0, p.exp());
        assertEquals(1, p.skillPoints());
    }

    @Test
    void overflowExpCarriesIntoNextLevel() {
        Progression p = Progression.fresh().gainExp(250, 100);
        // Cấp 1 → 2 tốn 100, cấp 2 → 3 tốn 200: 250 EXP đủ lên cấp 2, còn 150 dưới ngưỡng cấp 3.
        assertEquals(2, p.level());
        assertEquals(150, p.exp());
        assertEquals(1, p.skillPoints());
    }

    @Test
    void learningSpendsSkillPointsAndRespectsMaxLevel() {
        Progression p = Progression.fresh().gainExp(100, 100).gainExp(200, 100).gainExp(300, 100);
        assertEquals(3, p.skillPoints());
        assertTrue(p.canLearn("fireball", 2));
        p = p.learn("fireball", 2);
        assertEquals(1, p.skillLevel("fireball"));
        assertEquals(2, p.skillPoints());
        p = p.learn("fireball", 2);
        assertEquals(2, p.skillLevel("fireball"));
        assertEquals(0, p.skillPoints());
        Progression maxed = p;
        assertFalse(maxed.canLearn("fireball", 2));
        assertThrows(IllegalStateException.class, () -> maxed.learn("fireball", 2));
    }

    @Test
    void upgradeCostsPointsEqualToTargetLevel() {
        Progression p = Progression.fresh().gainExp(100, 100);
        assertEquals(1, p.skillPoints());
        assertEquals(1, p.learnCost("fireball"));
        Progression learned = p.learn("fireball", 5);
        // Cấp 2 tốn 2 điểm, nhưng hero chỉ còn 0 điểm.
        assertEquals(2, learned.learnCost("fireball"));
        assertFalse(learned.canLearn("fireball", 5));
        assertThrows(IllegalStateException.class, () -> learned.learn("fireball", 5));
    }

    @Test
    void cannotLearnWithoutSkillPoints() {
        Progression p = Progression.fresh();
        assertFalse(p.canLearn("fireball", 3));
        assertThrows(IllegalStateException.class, () -> p.learn("fireball", 3));
    }

    @Test
    void gainingNothingKeepsSameProgression() {
        Progression p = Progression.fresh();
        assertEquals(p, p.gainExp(0, 100));
    }
}
