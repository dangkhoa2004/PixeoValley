package com.pixeovalley.core.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.pixeovalley.core.data.GameData;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/** Máu, MP và hồi chiêu của hero ở thế giới chính. */
class WorldHeroTest {

    private static WorldConfig config() {
        return GameData.load(path -> {
            try {
                return Files.readString(Path.of(path));
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
        }).world();
    }

    @Test
    void manaScalesWithMaxHpAndRegeneratesFasterInPeace() {
        WorldConfig c = config();
        WorldHero hero = new WorldHero(c, 10, 1, 0, 2, 30, 0, 100);
        assertEquals(c.manaBase() + c.manaPerMaxHp() * 100, hero.maxMp());
        hero.spendMana(hero.maxMp());
        hero.tick(1f, false);
        double combatRegen = hero.mp();
        WorldHero peace = new WorldHero(c, 10, 1, 0, 2, 30, 0, 100);
        peace.spendMana(peace.maxMp());
        peace.tick(1f, true);
        assertTrue(peace.mp() > combatRegen);
    }

    @Test
    void healthRegeneratesOnlyAfterDelayWithoutBeingHit() {
        WorldConfig c = config();
        WorldHero hero = new WorldHero(c, 10, 1, 0, 2, 30, 0, 100);
        hero.takeDamage(50);
        hero.tick((float) (c.hpRegenDelay() - 0.5), false);
        assertEquals(50, hero.hp(), 1e-6);
        hero.tick(1f, false);
        assertTrue(hero.hp() > 50);
        hero.takeDamage(10);
        hero.tick(1f, false);
        assertTrue(hero.hp() < 50 + 2, "vừa bị đánh thì chưa hồi");
    }

    @Test
    void defenseReducesDamageWithMinimumOne() {
        WorldConfig c = config();
        WorldHero hero = new WorldHero(c, 10, 1, 0, 2, 30, 4, 100);
        assertEquals(6, hero.takeDamage(10), 1e-6);
        assertEquals(1, hero.takeDamage(2), 1e-6);
    }

    @Test
    void reviveRestoresHealthAndMana() {
        WorldConfig c = config();
        WorldHero hero = new WorldHero(c, 10, 1, 0, 2, 30, 0, 100);
        hero.takeDamage(1000);
        assertTrue(hero.isDead());
        hero.revive();
        assertEquals(hero.maxHp(), hero.hp());
        assertEquals(hero.maxMp(), hero.mp());
        assertTrue(hero.basicReady());
    }
}
