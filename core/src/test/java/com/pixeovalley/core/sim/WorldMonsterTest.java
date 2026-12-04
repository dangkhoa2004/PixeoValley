package com.pixeovalley.core.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.pixeovalley.core.data.GameData;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/** Quái thế giới chính: đuổi và đánh trong 80 ô, chỉ đi trên đất liền, đi xa quá thì về điểm cũ và hồi máu. */
class WorldMonsterTest {

    private static final LandCheck ALL_LAND = (x, y) -> true;

    private static MonsterDef slime() {
        return GameData.load(path -> {
            try {
                return Files.readString(Path.of(path));
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
        }).monsters().stream().filter(m -> m.id().equals("slime")).findFirst().orElseThrow();
    }

    @Test
    void attacksWhenAdjacentAndWaitsForCooldown() {
        MonsterDef def = slime();
        WorldMonster m = new WorldMonster(def, 1000, 1000, ALL_LAND);
        assertEquals(def.attack(), m.update(0.1f, 1005, 1000));
        assertEquals(0, m.update(0.1f, 1005, 1000));
    }

    @Test
    void chasesHeroInsideEightyTiles() {
        WorldMonster m = new WorldMonster(slime(), 1000, 1000, ALL_LAND);
        m.update(1f, 1000 + 600, 1000);
        assertTrue(m.x() > 1000, "quái phải đuổi về phía hero");
    }

    @Test
    void ignoresHeroBeyondEightyTiles() {
        WorldMonster m = new WorldMonster(slime(), 1000, 1000, ALL_LAND);
        double damage = m.update(1f, 1000 + WorldMonster.RANGE + 100, 1000);
        assertEquals(0, damage);
        assertEquals(1000f, m.x());
    }

    @Test
    void doesNotStepIntoWater() {
        LandCheck coastline = (x, y) -> x <= 1010;
        WorldMonster m = new WorldMonster(slime(), 1000, 1000, coastline);
        for (int i = 0; i < 200; i++) {
            m.update(0.1f, 1500, 1000);
        }
        assertTrue(m.x() <= 1010, "quái không được vào vùng nước: x=" + m.x());
    }

    @Test
    void teleportsBackAndHealsWhenFarFromSpawn() {
        MonsterDef def = slime();
        WorldMonster m = new WorldMonster(def, 1000, 1000, ALL_LAND);
        m.takeDamage(10);
        // Kéo quái đi xa dần: hero luôn cách quái 1000 px về phía trước.
        for (int i = 0; i < 200 && m.x() - 1000 <= WorldMonster.RANGE; i++) {
            m.update(1f, m.x() + 1000, 1000);
        }
        m.update(0.1f, m.x() + 1000, 1000);
        assertEquals(1000f, m.x());
        assertEquals(1000f, m.y());
        assertEquals(def.maxHp(), m.hp());
    }
}
