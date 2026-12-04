package com.pixeovalley.core.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;
import org.junit.jupiter.api.Test;

class MonsterScalingTest {

    private static final MonsterDef ORC = new MonsterDef("orc", "Orc", "", 100, 10, 2, 30, 2, 40, 0, 20, 5);
    private static final List<ZoneDef> ZONES = List.of(
            new ZoneDef("easy", "Dễ", ZoneDef.Type.COMBAT, 0, 0, 10, 10, 1.0),
            new ZoneDef("hard", "Khó", ZoneDef.Type.COMBAT, 0, 0, 10, 10, 2.0));

    @Test
    void unitScaleKeepsTheDefinitionUntouched() {
        assertSame(ORC, MonsterScaling.forZone(ORC, ZONES, "easy"));
        assertSame(ORC, MonsterScaling.forZone(ORC, ZONES, "unknown"));
    }

    @Test
    void hpExpAndGoldFollowScaleWhileAttackGrowsLess() {
        MonsterDef hard = MonsterScaling.forZone(ORC, ZONES, "hard");
        assertEquals(200, hard.maxHp(), 1e-9);
        assertEquals(40, hard.exp());
        assertEquals(10, hard.gold());
        double combat = 1 + MonsterScaling.ATTACK_SHARE;
        assertEquals(10 * combat, hard.attack(), 1e-9);
        assertEquals(2 * combat, hard.defense(), 1e-9);
        assertEquals(30, hard.attackRange(), 1e-9);
        assertEquals(40, hard.moveSpeed(), 1e-9);
    }

    @Test
    void zoneScaleMustBePositive() {
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                () -> new ZoneDef("bad", "Hỏng", ZoneDef.Type.COMBAT, 0, 0, 1, 1, 0));
    }
}
