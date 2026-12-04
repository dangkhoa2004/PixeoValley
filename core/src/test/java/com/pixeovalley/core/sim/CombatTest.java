package com.pixeovalley.core.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.Random;
import org.junit.jupiter.api.Test;

class CombatTest {

    @Test
    void scaleMultipliesAttackWhenNoCrit() {
        Combat.Damage d = Combat.roll(10, 0, 2.0, 3.0, new Random(1));
        assertEquals(30, d.amount(), 1e-9);
        assertFalse(d.crit());
    }

    @Test
    void critUsesCritMultiplierOnTopOfScale() {
        Combat.Damage d = Combat.roll(10, 1.0, 2.0, 3.0, new Random(1));
        assertEquals(60, d.amount(), 1e-9);
        assertTrue(d.crit());
    }

    @Test
    void defenseNeverReducesDamageBelowMinimum() {
        assertEquals(Combat.MIN_DAMAGE, Combat.afterDefense(5, 50), 1e-9);
        assertEquals(20, Combat.afterDefense(30, 10), 1e-9);
    }

    @Test
    void damageTakenAppliesReductionBeforeDefense() {
        Hero hero = new Hero(new Hero.HeroStats("t", "T", 100, 10, 1, 40, 100, 0, 2.0, 0, 5, 0));
        assertEquals(15, Combat.damageTaken(hero, 20), 1e-9);
        ItemDef ward = new ItemDef("ward", "Bùa", EquipSlot.ACCESSORY, "",
                Map.of(Stat.DAMAGE_REDUCTION_PERCENT, 50.0), 0, 1);
        hero.equip(new ItemInstance(ward, Rarity.COMMON, ward.stats()));
        // 20 x 50% = 10, trừ 5 phòng thủ.
        assertEquals(5, Combat.damageTaken(hero, 20), 1e-9);
    }
}
