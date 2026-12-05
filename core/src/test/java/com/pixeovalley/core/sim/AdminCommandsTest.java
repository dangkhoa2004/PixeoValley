package com.pixeovalley.core.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.pixeovalley.core.data.GameData;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

/** Lệnh chat: quyền admin, /tp, /summon, /heal, /gold, /exp, /killall. */
class AdminCommandsTest {

    private static final float MAP_W = 2000;
    private static final float MAP_H = 1600;
    /** 2000 x 1600 px = 125 x 100 ô. */
    private static final int TILES_W = 125;
    private static final int TILES_H = 100;
    private static final LandCheck LAND = (x, y) -> true;
    /** Bù nhìn: 10 máu, đứng yên. */
    private static final MonsterDef DUMMY = new MonsterDef("dummy", "Bù nhìn", "", 10, 5, 0, 20, 1, 0, 0, 50, 10);

    private static final AdminCommands COMMANDS = new AdminCommands(List.of(DUMMY));

    private static WorldConfig config() {
        return GameData.load(path -> {
            try {
                return Files.readString(Path.of(path));
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
        }).world();
    }

    private static WorldHero hero(WorldConfig config) {
        Hero.HeroStats stats = new Hero.HeroStats("t", "T", 100, 100, 1, 60, 100, 0, 2, 0, 0, 0);
        return new WorldHero(config, new Hero(stats), WorldMonster.UNIT);
    }

    private static OverworldRun run(WorldConfig config, WorldHero hero, List<WorldMonster> monsters, Vault vault) {
        QuestTracker quests = new QuestTracker(List.of(), 0, QuestTracker.PHASE_ACTIVE, 0);
        OverworldRun.World world = new OverworldRun.World(MAP_W, MAP_H, LAND, monsters, List.of(), List.of());
        LootTable noLoot = new LootTable(new LootTable.Rules(0, 0, 0, 25, 1, List.of()), List.of(), 0);
        return new OverworldRun(config, world, hero, Progression.fresh(), quests, vault, noLoot,
                CharacterRules.NONE, new Random(1), 500, 500);
    }

    @Test
    void envVariableEnablesAdminOnlyForKnownValues() {
        assertTrue(AdminCommands.enabled("1"));
        assertTrue(AdminCommands.enabled(" TRUE "));
        assertTrue(AdminCommands.enabled("yes"));
        assertFalse(AdminCommands.enabled(null));
        assertFalse(AdminCommands.enabled(""));
        assertFalse(AdminCommands.enabled("0"));
        assertFalse(AdminCommands.enabled("nope"));
    }

    @Test
    void chatLinesStartingWithSlashAreCommands() {
        assertTrue(AdminCommands.isCommand("/tp 1 2"));
        assertTrue(AdminCommands.isCommand("  /help"));
        assertFalse(AdminCommands.isCommand("xin chào /tp"));
        assertFalse(AdminCommands.isCommand(null));
    }

    @Test
    void helpWorksForEveryoneAndUnknownCommandFails() {
        OverworldRun run = run(config(), hero(config()), List.of(), new Vault());
        assertTrue(COMMANDS.execute("/help", run, false).ok());
        AdminCommands.Reply unknown = COMMANDS.execute("/nope", run, true);
        assertFalse(unknown.ok());
        assertTrue(unknown.text().contains("/nope"));
    }

    @Test
    void adminCommandsAreRefusedForPlayers() {
        OverworldRun run = run(config(), hero(config()), List.of(), new Vault());
        AdminCommands.Reply reply = COMMANDS.execute("/tp 10 10", run, false);
        assertFalse(reply.ok());
        assertEquals(500, run.heroX());
        assertEquals(500, run.heroY());
    }

    @Test
    void teleportUsesHudTileCoordinatesWithYFromTop() {
        OverworldRun run = run(config(), hero(config()), List.of(), new Vault());
        AdminCommands.Reply reply = COMMANDS.execute("/tp 10 20", run, true);
        assertTrue(reply.ok());
        // Ô X=10 có tâm tại 10.5 * 16; Y=20 tính từ trên nên đếm từ dưới là 100 - 1 - 20 = 79.
        assertEquals(10.5f * 16, run.heroX(), 0.01f);
        assertEquals((TILES_H - 1 - 20 + 0.5f) * 16, run.heroY(), 0.01f);
    }

    @Test
    void teleportRejectsBadInput() {
        OverworldRun run = run(config(), hero(config()), List.of(), new Vault());
        assertFalse(COMMANDS.execute("/tp 10", run, true).ok());
        assertFalse(COMMANDS.execute("/tp a b", run, true).ok());
        assertFalse(COMMANDS.execute("/tp -1 5", run, true).ok());
        assertFalse(COMMANDS.execute("/tp " + TILES_W + " 5", run, true).ok());
        assertFalse(COMMANDS.execute("/tp 5 " + TILES_H, run, true).ok());
        assertEquals(500, run.heroX());
    }

    @Test
    void summonSpawnsCountAndClampsToLimit() {
        List<WorldMonster> monsters = new ArrayList<>();
        OverworldRun run = run(config(), hero(config()), monsters, new Vault());
        assertTrue(COMMANDS.execute("/summon dummy 3", run, true).ok());
        assertEquals(3, run.monsters().size());

        AdminCommands.Reply many = COMMANDS.execute("/summon dummy 500", run, true);
        assertTrue(many.ok());
        assertEquals(3 + OverworldRun.MAX_SUMMON, run.monsters().size());
    }

    @Test
    void summonRejectsUnknownMonsterAndBadCount() {
        OverworldRun run = run(config(), hero(config()), new ArrayList<>(), new Vault());
        assertFalse(COMMANDS.execute("/summon rong", run, true).ok());
        assertFalse(COMMANDS.execute("/summon dummy 0", run, true).ok());
        assertFalse(COMMANDS.execute("/summon", run, true).ok());
        assertEquals(0, run.monsters().size());
    }

    @Test
    void healRestoresHeroHp() {
        WorldHero hero = hero(config());
        OverworldRun run = run(config(), hero, List.of(), new Vault());
        hero.takeDamage(60);
        assertTrue(COMMANDS.execute("/heal", run, true).ok());
        assertEquals(hero.maxHp(), hero.hp(), 0.001);
    }

    @Test
    void goldAddsToVault() {
        Vault vault = new Vault();
        OverworldRun run = run(config(), hero(config()), List.of(), vault);
        assertTrue(COMMANDS.execute("/gold 250", run, true).ok());
        assertEquals(250, vault.gold());
        assertFalse(COMMANDS.execute("/gold -5", run, true).ok());
        assertFalse(COMMANDS.execute("/gold abc", run, true).ok());
        assertEquals(250, vault.gold());
    }

    @Test
    void expAddsProgression() {
        OverworldRun run = run(config(), hero(config()), List.of(), new Vault());
        assertTrue(COMMANDS.execute("/exp 30", run, true).ok());
        assertTrue(run.progression().exp() > 0 || run.progression().level() > 1);
        assertFalse(COMMANDS.execute("/exp 0", run, true).ok());
    }

    @Test
    void killAllDropsMonstersWithoutRewards() {
        List<WorldMonster> monsters = new ArrayList<>(List.of(
                new WorldMonster(DUMMY, 520, 500, LAND), new WorldMonster(DUMMY, 540, 500, LAND)));
        Vault vault = new Vault();
        OverworldRun run = run(config(), hero(config()), monsters, vault);
        AdminCommands.Reply reply = COMMANDS.execute("/killall", run, true);
        assertTrue(reply.ok());
        assertTrue(reply.text().startsWith("Đã hạ 2"));
        assertTrue(run.monsters().stream().noneMatch(WorldMonster::isAlive));
        assertEquals(0, vault.gold());
    }
}
