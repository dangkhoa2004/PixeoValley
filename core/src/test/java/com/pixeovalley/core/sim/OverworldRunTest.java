package com.pixeovalley.core.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.pixeovalley.core.data.GameData;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Random;
import org.junit.jupiter.api.Test;

/** Luật chơi của thế giới chính: di chuyển, chiến đấu, thưởng, nhiệm vụ, vùng, hồi sinh và trang bị. */
class OverworldRunTest {

    private static final float MAP_W = 2000;
    private static final float MAP_H = 2000;
    /** Đất liền ở nửa trái bản đồ (x < 1500), nước ở nửa phải. */
    private static final LandCheck LEFT_LAND = (x, y) -> x < 1500;
    private static final ZoneDef SAFE = new ZoneDef("town", "Làng", ZoneDef.Type.SAFE, 0, 0, 200, 200);
    private static final ZoneDef FIELD = new ZoneDef("field", "Cánh đồng", ZoneDef.Type.COMBAT, 800, 800, 400, 400);
    private static final NpcDef GIVER = new NpcDef("npc1", "Trưởng làng", "", 100, 100, "Xin chào.", null);
    /** Quái đứng yên (tốc độ 0), 10 máu, 50 EXP, 10 vàng. */
    private static final MonsterDef DUMMY = new MonsterDef("dummy", "Bù nhìn", "", 10, 5, 0, 20, 1, 0, 0,
            50, 10);
    private static final QuestDef KILL_TWO = new QuestDef("q1", "Hồi I", "npc1", "Dọn cánh đồng", List.of("Đi đi."),
            new QuestDef.Objective(QuestDef.Objective.Type.KILL, "field", 2, "Hạ 2 quái"), List.of("Tốt lắm."),
            40, 30);

    /** Kiếm rơi được (weight 1) và giáp chỉ rèn ra (weight 0). */
    private static final ItemDef LOOT_SWORD = new ItemDef("sword", "Kiếm", EquipSlot.WEAPON, "",
            Map.of(Stat.ATTACK, 5.0), 0, 1);
    private static final ItemDef CRAFT_ONLY = new ItemDef("plate", "Giáp rèn", EquipSlot.ARMOR, "",
            Map.of(Stat.DEFENSE, 5.0), 0, 0);
    /** Bình máu nhỏ hồi 20, bình lớn hồi 80. */
    private static final ItemDef SMALL_POTION = new ItemDef("small", "Bình nhỏ", null, "", Map.of(), 20, 1);
    private static final ItemDef BIG_POTION = new ItemDef("big", "Bình lớn", null, "", Map.of(), 80, 1);
    /** Không bao giờ rơi gì; vẫn biết hai loại bình máu để thử uống. */
    private static final LootTable NO_LOOT = new LootTable(new LootTable.Rules(0, 0, 0, 25, 1, List.of()),
            List.of(SMALL_POTION, BIG_POTION), 0);
    /** Lần nào cũng rơi 2 quặng sắt và một thanh kiếm. */
    private static final LootTable ALWAYS_LOOT = new LootTable(new LootTable.Rules(1, 1, 0, 25, 1,
            List.of(new LootTable.MaterialDrop("ore_iron", 1, 2, 2))), List.of(LOOT_SWORD, CRAFT_ONLY), 0);

    private static WorldConfig config() {
        return GameData.load(path -> {
            try {
                return Files.readString(Path.of(path));
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
        }).world();
    }

    /** Hero 100 máu, 100 tấn công, 1 đòn/giây, không chí mạng, tầm 60 và tốc độ 100 (đơn vị dữ liệu). */
    private static Hero.HeroStats stats(double lifeSteal) {
        return new Hero.HeroStats("t", "T", 100, 100, 1, 60, 100, 0, 2, lifeSteal, 0, 0);
    }

    private static WorldHero hero(WorldConfig config, double lifeSteal) {
        return new WorldHero(config, new Hero(stats(lifeSteal)), WorldMonster.UNIT);
    }

    private static OverworldRun run(WorldConfig config, WorldHero hero, List<WorldMonster> monsters, Vault vault,
                                    QuestTracker quests, float x, float y) {
        return run(config, hero, monsters, vault, quests, NO_LOOT, x, y);
    }

    private static OverworldRun run(WorldConfig config, WorldHero hero, List<WorldMonster> monsters, Vault vault,
                                    QuestTracker quests, LootTable loot, float x, float y) {
        OverworldRun.World world = new OverworldRun.World(MAP_W, MAP_H, LEFT_LAND, monsters, List.of(SAFE, FIELD),
                List.of(GIVER));
        return new OverworldRun(config, world, hero, Progression.fresh(), quests, vault, loot, CharacterRules.NONE,
                new Random(1), x, y);
    }

    private static QuestTracker activeKillQuest() {
        return new QuestTracker(List.of(KILL_TWO), 0, QuestTracker.PHASE_ACTIVE, 0);
    }

    @Test
    void movesWithHeroSpeedInMapUnitsAndNormalizesDiagonal() {
        WorldConfig config = config();
        OverworldRun run = run(config, hero(config, 0), List.of(), new Vault(), activeKillQuest(), 500, 500);
        run.update(1f, 1f, 0f, false);
        // Tốc độ 100 đơn vị dữ liệu x UNIT 0.5 = 50 pixel bản đồ mỗi giây.
        assertEquals(550, run.heroX(), 1e-3);
        assertTrue(run.moving());
        assertTrue(run.facingRight());
        run.update(1f, -1f, 1f, false);
        assertEquals(550 - 50 / Math.sqrt(2), run.heroX(), 1e-3);
        assertEquals(500 + 50 / Math.sqrt(2), run.heroY(), 1e-3);
        assertFalse(run.facingRight());
    }

    @Test
    void doesNotWalkIntoWaterButSlidesAlongShore() {
        WorldConfig config = config();
        OverworldRun run = run(config, hero(config, 0), List.of(), new Vault(), activeKillQuest(), 1490, 500);
        run.update(1f, 1f, 1f, false);
        assertEquals(1490, run.heroX(), 1e-3);
        assertTrue(run.heroY() > 500);
    }

    @Test
    void lockedControlsKeepHeroStill() {
        WorldConfig config = config();
        OverworldRun run = run(config, hero(config, 0), List.of(), new Vault(), activeKillQuest(), 500, 500);
        run.update(1f, 1f, 0f, true);
        assertEquals(500, run.heroX(), 1e-3);
        assertFalse(run.moving());
    }

    @Test
    void autoAttackKillGrantsExpGoldQuestProgressAndRequestsSave() {
        WorldConfig config = config();
        Vault vault = new Vault();
        WorldMonster dummy = new WorldMonster(DUMMY, 1000, 1000, LEFT_LAND, "field");
        OverworldRun run = run(config, hero(config, 0), List.of(dummy), vault, activeKillQuest(), 1020, 1000);
        run.update(0.016f, 0, 0, false);

        assertFalse(dummy.isAlive());
        List<OverworldEvent> events = run.drainEvents();
        OverworldEvent.Killed killed = events.stream().filter(e -> e instanceof OverworldEvent.Killed)
                .map(e -> (OverworldEvent.Killed) e).findFirst().orElseThrow();
        int gold = config.goldForKill(DUMMY.gold());
        assertEquals(50, killed.exp());
        assertEquals(gold, killed.gold());
        assertEquals(gold, vault.gold());
        Progression expected = Progression.fresh().gainExp(50, config.expPerLevel());
        assertEquals(expected.level(), run.progression().level());
        assertEquals(expected.exp(), run.progression().exp());
        assertTrue(events.contains(new OverworldEvent.QuestUpdate(QuestTracker.Event.PROGRESS)));
        assertEquals(1, run.quests().progress());
        assertTrue(run.consumeSaveRequest());
        assertFalse(run.consumeSaveRequest());
    }

    @Test
    void peacefulZoneStopsMonstersAndAutoAttack() {
        WorldConfig config = config();
        WorldMonster dummy = new WorldMonster(DUMMY, 105, 100, LEFT_LAND, "town");
        OverworldRun run = run(config, hero(config, 0), List.of(dummy), new Vault(), activeKillQuest(), 100,
                100);
        // Vùng hòa bình có hiệu lực ngay từ bước đầu: hero không tự đánh quái đứng cạnh.
        assertTrue(run.isPeaceful());
        run.update(0.016f, 0, 0, false);
        run.update(1f, 0, 0, false);
        assertTrue(dummy.isAlive());
        assertTrue(run.drainEvents().isEmpty());
    }

    @Test
    void startingInsideVisitTargetCompletesObjectiveOnFirstStep() {
        WorldConfig config = config();
        QuestDef visit = new QuestDef("q2", "Hồi I", "npc1", "Ra đồng", List.of("Đi đi."),
                new QuestDef.Objective(QuestDef.Objective.Type.VISIT, "field", 1, "Đến cánh đồng"), List.of("Tốt."),
                0, 0);
        QuestTracker quests = new QuestTracker(List.of(visit), 0, QuestTracker.PHASE_ACTIVE, 0);
        OverworldRun run = run(config, hero(config, 0), List.of(), new Vault(), quests, 1000, 1000);
        run.update(0.016f, 0, 0, false);
        assertEquals(QuestTracker.PHASE_READY, quests.phase());
        assertTrue(run.drainEvents().contains(new OverworldEvent.QuestUpdate(QuestTracker.Event.OBJECTIVE_DONE)));
    }

    @Test
    void deadHeroRevivesAtMapCenterWithFullHealth() {
        WorldConfig config = config();
        WorldHero hero = hero(config, 0);
        OverworldRun run = run(config, hero, List.of(), new Vault(), activeKillQuest(), 500, 500);
        hero.takeDamage(10_000);
        run.update(0.016f, 0, 0, false);
        assertEquals(MAP_W / 2, run.heroX(), 1e-3);
        assertEquals(MAP_H / 2, run.heroY(), 1e-3);
        assertEquals(hero.maxHp(), hero.hp(), 1e-9);
        assertTrue(run.drainEvents().contains(new OverworldEvent.Revived()));
        assertTrue(run.consumeSaveRequest());
    }

    @Test
    void completingQuestByTalkingGrantsRewards() {
        WorldConfig config = config();
        Vault vault = new Vault();
        QuestTracker ready = new QuestTracker(List.of(KILL_TWO), 0, QuestTracker.PHASE_READY, 2);
        OverworldRun run = run(config, hero(config, 0), List.of(), vault, ready, 100, 100);
        assertTrue(run.nearestNpc().isPresent());
        OverworldRun.Talk talk = run.talkTo(GIVER);
        assertEquals(QuestTracker.Event.COMPLETED, talk.event());
        assertEquals(KILL_TWO, talk.quest());
        assertEquals(40, vault.gold());
        assertEquals(Progression.fresh().gainExp(30, config.expPerLevel()).exp(), run.progression().exp());
        assertTrue(run.consumeSaveRequest());
    }

    @Test
    void equipmentFromVaultAppliesToOverworldStats() {
        WorldConfig config = config();
        WorldHero hero = hero(config, 0);
        OverworldRun run = run(config, hero, List.of(), new Vault(), activeKillQuest(), 500, 500);
        ItemDef sword = new ItemDef("sword", "Kiếm", EquipSlot.WEAPON, "", Map.of(Stat.ATTACK, 20.0), 0, 1);
        ItemDef armor = new ItemDef("armor", "Giáp", EquipSlot.ARMOR, "", Map.of(Stat.MAX_HP, 50.0), 0, 1);
        hero.takeDamage(30);
        run.setEquipment(List.of(new ItemInstance(sword, Rarity.COMMON, sword.stats()),
                new ItemInstance(armor, Rarity.COMMON, armor.stats())));
        assertEquals(120, hero.attackPower(), 1e-9);
        assertEquals(150, hero.maxHp(), 1e-9);
        // Mặc lại đồ không hồi máu miễn phí.
        assertEquals(70, hero.hp(), 1e-9);
        run.setEquipment(List.of());
        assertEquals(100, hero.attackPower(), 1e-9);
        assertEquals(70, hero.hp(), 1e-9);
    }

    @Test
    void lifeStealHealsOnHit() {
        WorldConfig config = config();
        WorldHero hero = hero(config, 0.1);
        hero.takeDamage(50);
        double before = hero.hp();
        WorldMonster tank = new WorldMonster(new MonsterDef("tank", "Bia", "", 1000, 0, 0, 20, 1, 0, 0, 1, 1), 1000, 1000, LEFT_LAND, "field");
        OverworldRun run = run(config, hero, List.of(tank), new Vault(), activeKillQuest(), 1020, 1000);
        run.update(0.016f, 0, 0, false);
        // 100 sát thương x 10% hút máu.
        assertEquals(before + 10, hero.hp(), 1e-9);
    }

    @Test
    void heroDamageUsesSharedCombatFormula() {
        WorldConfig config = config();
        Hero shared = new Hero(new Hero.HeroStats("t", "T", 100, 10, 1, 60, 100, 0, 2, 0, 4, 0));
        WorldHero hero = new WorldHero(config, shared, WorldMonster.UNIT);
        double expected = Combat.damageTaken(shared, 10);
        assertEquals(expected, hero.takeDamage(10), 1e-9);
        assertEquals(6, expected, 1e-9);
    }

    @Test
    void killDropsMaterialsAndEquipmentIntoTheVault() {
        WorldConfig config = config();
        Vault vault = new Vault();
        WorldMonster dummy = new WorldMonster(DUMMY, 1000, 1000, LEFT_LAND, "field");
        OverworldRun run = run(config, hero(config, 0), List.of(dummy), vault, activeKillQuest(), ALWAYS_LOOT,
                1020, 1000);
        run.update(0.016f, 0, 0, false);
        assertEquals(Map.of("ore_iron", 2), vault.materials());
        assertEquals(1, vault.bag().size());
        assertEquals("sword", vault.bag().get(0).itemId());
        OverworldEvent.Looted looted = run.drainEvents().stream().filter(e -> e instanceof OverworldEvent.Looted)
                .map(e -> (OverworldEvent.Looted) e).findFirst().orElseThrow();
        assertEquals(0, looted.soldGold());
    }

    @Test
    void equipmentDroppedIntoAFullBagIsSoldForGold() {
        WorldConfig config = config();
        Vault vault = new Vault();
        for (int i = 0; i < Vault.BAG_CAPACITY; i++) {
            vault.addToBag(OwnedItem.of("sword", Rarity.COMMON));
        }
        WorldMonster dummy = new WorldMonster(DUMMY, 1000, 1000, LEFT_LAND, "field");
        OverworldRun run = run(config, hero(config, 0), List.of(dummy), vault, activeKillQuest(), ALWAYS_LOOT,
                1020, 1000);
        run.update(0.016f, 0, 0, false);
        assertEquals(Vault.BAG_CAPACITY, vault.bag().size());
        OverworldEvent.Looted looted = run.drainEvents().stream().filter(e -> e instanceof OverworldEvent.Looted)
                .map(e -> (OverworldEvent.Looted) e).findFirst().orElseThrow();
        assertTrue(looted.soldGold() > 0);
        assertEquals(config.goldForKill(DUMMY.gold()) + looted.soldGold(), vault.gold());
    }

    @Test
    void attacksAreReportedForSoundAndEffects() {
        WorldConfig config = config();
        WorldMonster dummy = new WorldMonster(DUMMY, 1000, 1000, LEFT_LAND, "field");
        OverworldRun run = run(config, hero(config, 0), List.of(dummy), new Vault(), activeKillQuest(), 1020, 1000);
        run.update(0.016f, 0, 0, false);
        assertTrue(run.drainEvents().contains(new OverworldEvent.HeroAttack(null)), "tự đánh thường phải được báo");
        run.update(0.016f, 0, 0, false);
        assertFalse(run.drainEvents().stream().anyMatch(e -> e instanceof OverworldEvent.HeroAttack),
                "không có mục tiêu thì không báo đòn đánh");
    }

    @Test
    void levelUpRaisesStatsFromWorldConfig() {
        WorldConfig config = config();
        WorldHero hero = hero(config, 0);
        double hpBefore = hero.maxHp();
        double attackBefore = hero.attackPower();
        // Còn thiếu 1 EXP là lên cấp 2; hạ bù nhìn (50 EXP) sẽ lên cấp.
        Progression almost = new Progression(1, config.expPerLevel() - 1, 0, Map.of());
        WorldMonster dummy = new WorldMonster(DUMMY, 1000, 1000, LEFT_LAND, "field");
        OverworldRun.World world = new OverworldRun.World(MAP_W, MAP_H, LEFT_LAND, List.of(dummy),
                List.of(SAFE, FIELD), List.of(GIVER));
        OverworldRun run = new OverworldRun(config, world, hero, almost, activeKillQuest(), new Vault(), NO_LOOT,
                CharacterRules.NONE, new Random(1), 1020, 1000);
        run.update(0.016f, 0, 0, false);
        assertEquals(2, run.progression().level());
        Map<Stat, Double> growth = config.levelBonus(2);
        assertEquals(hpBefore + growth.getOrDefault(Stat.MAX_HP, 0.0), hero.maxHp(), 1e-9);
        assertEquals(attackBefore + growth.getOrDefault(Stat.ATTACK, 0.0), hero.attackPower(), 1e-9);
        assertEquals(hero.maxHp(), hero.hp(), 1e-9, "máu tăng thêm khi lên cấp được cộng vào máu hiện tại");
        assertTrue(run.drainEvents().contains(new OverworldEvent.LevelUp(2)));
    }

    @Test
    void loadingAHigherLevelProfileAppliesItsStats() {
        WorldConfig config = config();
        WorldHero hero = hero(config, 0);
        double base = hero.maxHp();
        OverworldRun.World world = new OverworldRun.World(MAP_W, MAP_H, LEFT_LAND, List.of(), List.of(SAFE, FIELD),
                List.of(GIVER));
        new OverworldRun(config, world, hero, new Progression(10, 0, 0, Map.of()), activeKillQuest(), new Vault(),
                NO_LOOT, CharacterRules.NONE, new Random(1), 500, 500);
        assertEquals(base + config.levelBonus(10).getOrDefault(Stat.MAX_HP, 0.0), hero.maxHp(), 1e-9);
    }

    @Test
    void quickPotionPicksTheSmallestPotionThatCoversMissingHealth() {
        WorldConfig config = config();
        Vault vault = new Vault();
        vault.addToBag(OwnedItem.of("big", Rarity.COMMON));
        vault.addToBag(OwnedItem.of("small", Rarity.COMMON));
        WorldHero hero = hero(config, 0);
        OverworldRun run = run(config, hero, List.of(), vault, activeKillQuest(), 500, 500);
        hero.takeDamage(15);
        assertEquals(OverworldRun.PotionResult.OK, run.quickPotion());
        assertEquals(hero.maxHp(), hero.hp(), 1e-9);
        assertEquals("big", vault.bag().get(0).itemId(), "bình nhỏ đủ bù 15 máu nên bình lớn được giữ lại");
        assertTrue(run.drainEvents().stream().anyMatch(e -> e instanceof OverworldEvent.Hit h
                && h.hit().kind() == WorldHit.Kind.HEAL));
        assertTrue(run.consumeSaveRequest());
    }

    @Test
    void potionUseIsRefusedWhenFullOnCooldownOrMissing() {
        WorldConfig config = config();
        Vault vault = new Vault();
        vault.addToBag(OwnedItem.of("small", Rarity.COMMON));
        vault.addToBag(OwnedItem.of("small", Rarity.COMMON));
        WorldHero hero = hero(config, 0);
        OverworldRun run = run(config, hero, List.of(), vault, activeKillQuest(), 500, 500);
        assertEquals(OverworldRun.PotionResult.FULL_HP, run.quickPotion());
        hero.takeDamage(60);
        assertEquals(OverworldRun.PotionResult.OK, run.quickPotion());
        assertEquals(OverworldRun.PotionResult.COOLDOWN, run.quickPotion());
        run.update(OverworldRun.POTION_COOLDOWN + 0.1f, 0, 0, false);
        assertEquals(OverworldRun.PotionResult.OK, run.usePotion(0));
        assertEquals(OverworldRun.PotionResult.NO_POTION, run.quickPotion());
        assertEquals(OverworldRun.PotionResult.NOT_A_POTION, run.usePotion(0));
    }

    /** Một thuộc tính +10 tấn công mỗi điểm, 2 điểm mỗi cấp; nghề "brewer" (cấp 3, bình máu +100%) và "digger". */
    private static final CharacterRules RULES = new CharacterRules(2,
            List.of(new CharacterRules.Attribute("strength", "Sức mạnh", "", Map.of(Stat.ATTACK, 10.0))), 100,
            List.of(new CharacterRules.Profession("brewer", "Pha chế", 3, "",
                            new CharacterRules.Effects(0, 1.0, 0, 0, 0, 0)),
                    new CharacterRules.Profession("digger", "Đào", 1, "",
                            new CharacterRules.Effects(0, 0, 0, 0, 0, 2))));

    private static OverworldRun runWithRules(WorldHero hero, Progression progression, Vault vault,
                                             List<WorldMonster> monsters, LootTable loot) {
        OverworldRun.World world = new OverworldRun.World(MAP_W, MAP_H, LEFT_LAND, monsters, List.of(SAFE, FIELD),
                List.of(GIVER));
        return new OverworldRun(config(), world, hero, progression, activeKillQuest(), vault, loot, RULES,
                new Random(1), 1020, 1000);
    }

    @Test
    void potentialPointsRaiseStatsAndRunOut() {
        WorldHero hero = hero(config(), 0);
        double attack = hero.attackPower();
        // Cấp 2: được 2 điểm tiềm năng.
        OverworldRun run = runWithRules(hero, new Progression(2, 0, 0, Map.of()), new Vault(), List.of(), NO_LOOT);
        double withLevel = hero.attackPower();
        assertEquals(OverworldRun.PotentialResult.OK, run.addPotential("strength"));
        assertEquals(OverworldRun.PotentialResult.OK, run.addPotential("strength"));
        assertEquals(OverworldRun.PotentialResult.NO_POINTS, run.addPotential("strength"));
        assertEquals(OverworldRun.PotentialResult.UNKNOWN, run.addPotential("luck"));
        assertEquals(withLevel + 20, hero.attackPower(), 1e-9);
        assertTrue(withLevel >= attack);
        assertEquals(2, run.progression().potential("strength"));
        assertTrue(run.consumeSaveRequest());
    }

    @Test
    void professionUnlocksByLevelAndSwitchingCostsGold() {
        Vault vault = new Vault();
        OverworldRun run = runWithRules(hero(config(), 0), new Progression(2, 0, 0, Map.of()), vault, List.of(),
                NO_LOOT);
        assertEquals(OverworldRun.ProfessionResult.LOCKED, run.chooseProfession("brewer"));
        assertEquals(OverworldRun.ProfessionResult.OK, run.chooseProfession("digger"));
        assertEquals(OverworldRun.ProfessionResult.ALREADY, run.chooseProfession("digger"));
        assertEquals("digger", run.progression().profession());

        OverworldRun later = runWithRules(hero(config(), 0),
                new Progression(5, 0, 0, Map.of(), Map.of(), "digger"), vault, List.of(), NO_LOOT);
        assertEquals(OverworldRun.ProfessionResult.NOT_ENOUGH_GOLD, later.chooseProfession("brewer"));
        vault.addGold(150);
        assertEquals(OverworldRun.ProfessionResult.OK, later.chooseProfession("brewer"));
        assertEquals(50, vault.gold());
    }

    @Test
    void professionEffectsApplyToPotionsAndMaterials() {
        Vault vault = new Vault();
        vault.addToBag(OwnedItem.of("small", Rarity.COMMON));
        WorldHero hero = hero(config(), 0);
        OverworldRun brewer = runWithRules(hero, new Progression(3, 0, 0, Map.of(), Map.of(), "brewer"), vault,
                List.of(), NO_LOOT);
        hero.takeDamage(60);
        double before = hero.hp();
        assertEquals(OverworldRun.PotionResult.OK, brewer.quickPotion());
        // Bình nhỏ hồi 20, Pha chế hồi gấp đôi.
        assertEquals(before + 40, hero.hp(), 1e-9);

        Vault mine = new Vault();
        WorldMonster dummy = new WorldMonster(DUMMY, 1000, 1000, LEFT_LAND, "field");
        OverworldRun digger = runWithRules(hero(config(), 0), new Progression(1, 0, 0, Map.of(), Map.of(), "digger"),
                mine, List.of(dummy), ALWAYS_LOOT);
        digger.update(0.016f, 0, 0, false);
        // ALWAYS_LOOT rơi 2 quặng, Đào thêm 2.
        assertEquals(Map.of("ore_iron", 4), mine.materials());
    }
}
