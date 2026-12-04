package com.pixeovalley.core.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PlayerProfileTest {

    @Test
    void cleanNameKeepsOnlyLowercaseLettersAndDigits() {
        assertEquals("annguyen9", PlayerProfile.cleanName("  An  Nguyen-9!  "));
        assertEquals("abc", PlayerProfile.cleanName("AB c"));
        assertEquals("ngkhoa", PlayerProfile.cleanName("Đăng Khoa"));
        assertEquals("", PlayerProfile.cleanName("   !@# "));
        assertEquals("", PlayerProfile.cleanName(null));
    }

    @Test
    void cleanNameLimitsLength() {
        String longName = "a".repeat(40);
        assertEquals(PlayerProfile.MAX_NAME_LENGTH, PlayerProfile.cleanName(longName).length());
    }

    @Test
    void newPlayerStartsWithoutPosition() {
        PlayerProfile p = PlayerProfile.newPlayer("Lan", "knight");
        assertEquals("lan", p.name());
        assertEquals("knight", p.heroId());
        assertFalse(p.hasPosition());
    }

    @Test
    void withPositionKeepsIdentity() {
        PlayerProfile p = PlayerProfile.newPlayer("Lan", "knight").withPosition(120f, 340f);
        assertTrue(p.hasPosition());
        assertEquals(120f, p.heroX());
        assertEquals(340f, p.heroY());
        assertEquals("lan", p.name());
    }

    @Test
    void rejectsBlankNameOrHero() {
        assertThrows(IllegalArgumentException.class, () -> PlayerProfile.newPlayer("   ", "knight"));
        assertThrows(IllegalArgumentException.class, () -> PlayerProfile.newPlayer("Lan", " "));
    }
}
