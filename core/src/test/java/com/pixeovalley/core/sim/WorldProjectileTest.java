package com.pixeovalley.core.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Đạn của quái tầm xa: trúng hero thì gây sát thương, hết thời gian thì biến mất. */
class WorldProjectileTest {

    @Test
    void hitsHeroWhenReachingItAndStops() {
        WorldProjectile shot = new WorldProjectile(0, 0, 100, 0, 100, 12, 3, "skeleton_archer");
        double total = 0;
        for (int i = 0; i < 200 && !shot.done(); i++) {
            total += shot.advance(0.05f, 100, 0);
        }
        assertEquals(12, total, 1e-9);
        assertTrue(shot.done());
    }

    @Test
    void missesWhenHeroMovedAwayAndExpires() {
        WorldProjectile shot = new WorldProjectile(0, 0, 100, 0, 100, 12, 1, "necromancer");
        double total = 0;
        for (int i = 0; i < 100 && !shot.done(); i++) {
            total += shot.advance(0.05f, 100, 500);
        }
        assertEquals(0, total, 1e-9);
        assertTrue(shot.done());
    }
}
