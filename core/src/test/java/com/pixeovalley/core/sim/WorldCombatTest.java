package com.pixeovalley.core.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.pixeovalley.core.data.GameData;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import org.junit.jupiter.api.Test;

/** Đánh thường và kỹ năng của hero ở thế giới chính. */
class WorldCombatTest {

    private static final LandCheck ALL_LAND = (x, y) -> true;

    private static GameData data() {
        return GameData.load(path -> {
            try {
                return Files.readString(Path.of(path));
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
        });
    }

    private static MonsterDef slime() {
        return data().monsters().stream().filter(m -> m.id().equals("slime")).findFirst().orElseThrow();
    }

    /** Hero 100 tấn công, 1 đòn/giây, không chí mạng, tầm 30 px, phòng thủ 0, 100 máu. */
    private static WorldHero hero(WorldConfig config) {
        return new WorldHero(config, 100, 1.0, 0, 2, 30, 0, 100);
    }

    private static WorldConfig config() {
        return data().world();
    }

    /** Tiến trình có đủ sáu kỹ năng đã học ở cấp 1. */
    private static Progression allLearned(WorldConfig config) {
        Map<String, Integer> levels = new HashMap<>();
        for (WorldSkillDef def : config.skills()) {
            levels.put(def.id(), 1);
        }
        return new Progression(5, 0, 0, levels);
    }

    @Test
    void basicAttackDamagesNearestMonsterAndStartsCooldown() {
        WorldConfig config = config();
        WorldHero hero = hero(config);
        WorldCombat combat = new WorldCombat(hero, config, new Random(1));
        WorldMonster m = new WorldMonster(slime(), 1000, 1000, ALL_LAND);
        WorldCombat.Cast first = combat.basicAttack(List.of(m), 1010, 1000);
        assertTrue(first.performed());
        assertEquals(1, first.hits().size());
        assertEquals(Math.max(0, slime().maxHp() - first.hits().get(0).amount()), m.hp(), 1e-9);
        assertEquals(WorldCombat.Result.COOLDOWN, combat.basicAttack(List.of(m), 1010, 1000).result());
        hero.tick(1.1f, false);
        // Đòn đầu đã hạ quái; sau khi hồi chiêu đánh con quái mới trong tầm.
        WorldMonster fresh = new WorldMonster(slime(), 1000, 1000, ALL_LAND);
        assertTrue(combat.basicAttack(List.of(fresh), 1010, 1000).performed());
    }

    @Test
    void basicAttackReportsKillsForExp() {
        WorldConfig config = config();
        WorldHero hero = hero(config);
        WorldCombat combat = new WorldCombat(hero, config, new Random(1));
        WorldMonster weak = new WorldMonster(slime(), 1000, 1000, ALL_LAND);
        weak.takeDamage(slime().maxHp() - 1);
        WorldCombat.Cast cast = combat.basicAttack(List.of(weak), 1010, 1000);
        assertTrue(cast.performed());
        assertEquals(1, cast.kills().size());
        assertTrue(cast.kills().get(0) == weak);
    }

    @Test
    void basicAttackReportsNoTargetOutOfRange() {
        WorldConfig config = config();
        WorldCombat combat = new WorldCombat(hero(config), config, new Random(1));
        WorldMonster m = new WorldMonster(slime(), 1000, 1000, ALL_LAND);
        assertEquals(WorldCombat.Result.NO_TARGET, combat.basicAttack(List.of(m), 1500, 1000).result());
    }

    @Test
    void unlearnedSkillIsLockedAndSpendsNothing() {
        WorldConfig config = config();
        WorldHero hero = hero(config);
        WorldCombat combat = new WorldCombat(hero, config, new Random(1));
        WorldMonster m = new WorldMonster(slime(), 1000, 1000, ALL_LAND);
        double mpBefore = hero.mp();
        assertEquals(WorldCombat.Result.LOCKED,
                combat.skill(0, new Progression(1, 0, 0, Map.of()), List.of(m), 1010, 1000).result());
        assertEquals(mpBefore, hero.mp());
        assertTrue(hero.skillReady(0));
    }

    @Test
    void skillNeedsManaAndDoesNotSpendCooldownWhenFailing() {
        WorldConfig config = config();
        WorldHero hero = hero(config);
        WorldCombat combat = new WorldCombat(hero, config, new Random(1));
        WorldMonster m = new WorldMonster(slime(), 1000, 1000, ALL_LAND);
        // Cầu Lửa (ô 1) cần MP; hết MP thì không dùng được và không bắt đầu hồi chiêu.
        while (hero.spendMana(1)) {
            // tiêu hết MP
        }
        assertEquals(WorldCombat.Result.NO_MANA,
                combat.skill(0, allLearned(config), List.of(m), 1010, 1000).result());
        assertTrue(hero.skillReady(0));
    }

    @Test
    void skillWithoutTargetDoesNotSpendMana() {
        WorldConfig config = config();
        WorldHero hero = hero(config);
        WorldCombat combat = new WorldCombat(hero, config, new Random(1));
        double before = hero.mp();
        assertEquals(WorldCombat.Result.NO_TARGET,
                combat.skill(0, allLearned(config), List.of(), 1000, 1000).result());
        assertEquals(before, hero.mp());
    }

    @Test
    void healSkillRestoresHealthWithoutTarget() {
        WorldConfig config = config();
        WorldHero hero = hero(config);
        WorldCombat combat = new WorldCombat(hero, config, new Random(1));
        hero.takeDamage(50);
        WorldCombat.Cast cast = combat.skill(2, allLearned(config), List.of(), 1000, 1000);
        assertTrue(cast.performed());
        assertEquals(80.0, hero.hp(), 1e-6); // 50 + 30% của 100 máu
        assertEquals(WorldHit.Kind.HEAL, cast.hits().get(0).kind());
        assertFalse(hero.skillReady(2));
    }

    @Test
    void lifestealHealsHeroFromDamage() {
        WorldConfig config = config();
        WorldHero hero = hero(config);
        WorldCombat combat = new WorldCombat(hero, config, new Random(1));
        hero.takeDamage(40);
        WorldMonster m = new WorldMonster(slime(), 1000, 1000, ALL_LAND);
        WorldCombat.Cast cast = combat.skill(5, allLearned(config), List.of(m), 1010, 1000);
        assertTrue(cast.performed());
        assertTrue(hero.hp() > 60, "Hút Máu phải hồi máu cho hero: " + hero.hp());
    }

    @Test
    void rageIncreasesAttackPowerForItsDuration() {
        WorldConfig config = config();
        WorldHero hero = hero(config);
        WorldCombat combat = new WorldCombat(hero, config, new Random(1));
        assertEquals(100, hero.attackPower());
        assertTrue(combat.skill(4, allLearned(config), List.of(), 0, 0).performed());
        assertEquals(150, hero.attackPower(), 1e-6);
        hero.tick(9f, false);
        assertEquals(100, hero.attackPower(), 1e-6);
    }

    @Test
    void deadMonsterIsNotTargetedAndRespawnsAfterDelay() {
        MonsterDef def = slime();
        WorldConfig config = config();
        WorldCombat combat = new WorldCombat(hero(config), config, new Random(1));
        WorldMonster m = new WorldMonster(def, 1000, 1000, ALL_LAND);
        m.takeDamage(def.maxHp() + 10);
        assertFalse(m.isAlive());
        assertEquals(WorldCombat.Result.NO_TARGET, combat.basicAttack(List.of(m), 1010, 1000).result());
        m.update(WorldMonster.RESPAWN_SECONDS / 2, 1010, 1000);
        assertFalse(m.isAlive());
        m.update(WorldMonster.RESPAWN_SECONDS, 1010, 1000);
        assertTrue(m.isAlive());
        assertEquals(def.maxHp(), m.hp());
    }
}
