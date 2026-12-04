package com.pixeovalley.core.data;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Đọc quái từ monsters.json. */
class GameDataMonstersTest {

    private static String monster(String id, String extra) {
        return "{\"id\":\"" + id + "\",\"name\":\"" + id + "\",\"sprite\":\"x.aseprite\",\"maxHp\":10,"
                + "\"attack\":1,\"attackRange\":10,\"attackCooldown\":1,\"moveSpeed\":10,"
                + "\"exp\":1,\"gold\":1" + extra + "}";
    }

    @Test
    void projectilePathsAreCollectedPerMonster() {
        Map<String, String> projectiles = new HashMap<>();
        JsonNode array = JsonNode.parse("[" + monster("slime", "")
                + ",{\"id\":\"archer\",\"name\":\"archer\",\"sprite\":\"x.aseprite\",\"maxHp\":10,"
                + "\"attack\":1,\"attackRange\":10,\"attackCooldown\":1,\"moveSpeed\":10,"
                + "\"exp\":1,\"gold\":1,\"projectileSpeed\":200,\"projectile\":\"arrow.png\"}]");
        GameData.parseMonsters(array, projectiles);
        assertEquals(Map.of("archer", "arrow.png"), projectiles);
    }

    @Test
    void parsesStatsWithOptionalDefaults() {
        var defs = GameData.parseMonsters(JsonNode.parse("[" + monster("slime", "") + "]"), new HashMap<>());
        assertEquals(1, defs.size());
        assertEquals("slime", defs.get(0).id());
        assertEquals(0, defs.get(0).defense());
        assertFalse(defs.get(0).isRanged());
    }
}
