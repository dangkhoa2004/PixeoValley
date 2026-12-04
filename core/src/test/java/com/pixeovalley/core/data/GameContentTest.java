package com.pixeovalley.core.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.pixeovalley.core.sim.NpcDef;
import com.pixeovalley.core.sim.QuestDef;
import com.pixeovalley.core.sim.ZoneDef;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Dữ liệu thế giới chính: 30 NPC, 120 nhiệm vụ chuỗi, và mọi tham chiếu (người giao, mục tiêu, vùng) đều hợp lệ. */
class GameContentTest {

    private static GameData load() {
        return GameData.load(path -> {
            try {
                return Files.readString(Path.of(path));
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
        });
    }

    @Test
    void hasThirtyNpcsAndOneHundredTwentyQuests() {
        GameData data = load();
        assertEquals(30, data.npcs().size());
        assertEquals(120, data.quests().size());
    }

    @Test
    void everyQuestReferencesExistingNpcsAndZones() {
        GameData data = load();
        Set<String> npcIds = new HashSet<>();
        for (NpcDef n : data.npcs()) {
            npcIds.add(n.id());
        }
        Set<String> zoneIds = new HashSet<>();
        for (ZoneDef z : data.zones()) {
            zoneIds.add(z.id());
        }
        Set<String> questIds = new HashSet<>();
        for (QuestDef q : data.quests()) {
            assertTrue(questIds.add(q.id()), "trùng id nhiệm vụ: " + q.id());
            assertTrue(npcIds.contains(q.giver()), "người giao không tồn tại: " + q.giver());
            assertTrue(!q.offer().isEmpty() && !q.done().isEmpty(), "thiếu lời thoại: " + q.id());
            if (q.objective().type() == QuestDef.Objective.Type.TALK) {
                assertTrue(npcIds.contains(q.objective().target()), "NPC mục tiêu không tồn tại: " + q.id());
            } else {
                assertTrue(zoneIds.contains(q.objective().target()), "vùng mục tiêu không tồn tại: " + q.id());
            }
            if (q.objective().type() == QuestDef.Objective.Type.KILL) {
                assertTrue(q.objective().count() >= 1, "số quái phải lớn hơn 0: " + q.id());
                assertEquals(ZoneDef.Type.COMBAT, zoneType(data, q.objective().target()),
                        "nhiệm vụ tiêu diệt phải nằm trong vùng chiến đấu: " + q.id());
            }
            assertTrue(q.exp() > 0, "nhiệm vụ phải có EXP: " + q.id());
        }
    }

    @Test
    void everyNpcHasExistingSprite() {
        for (NpcDef n : load().npcs()) {
            assertTrue(n.sprite() != null, "NPC thiếu sprite: " + n.id());
            assertTrue(Files.exists(Path.of("assets", n.sprite())), "không tìm thấy sprite của " + n.id()
                    + ": " + n.sprite());
        }
    }

    @Test
    void killQuestsExist() {
        long kills = load().quests().stream()
                .filter(q -> q.objective().type() == QuestDef.Objective.Type.KILL).count();
        assertTrue(kills > 0, "phải có nhiệm vụ tiêu diệt quái");
    }

    private static ZoneDef.Type zoneType(GameData data, String zoneId) {
        return data.zones().stream().filter(z -> z.id().equals(zoneId)).findFirst().orElseThrow().type();
    }

    @Test
    void hasTrainingZoneAndCombatZones() {
        long training = load().zones().stream().filter(z -> z.type() == ZoneDef.Type.TRAINING).count();
        long combat = load().zones().stream().filter(z -> z.type() == ZoneDef.Type.COMBAT).count();
        assertEquals(1, training);
        assertTrue(combat >= 1);
    }

    @Test
    void everySoundReferencedByDataExists() {
        GameData data = load();
        List<String> missing = new ArrayList<>();
        for (GameData.HeroDef hero : data.heroes()) {
            if (hero.attackSfx() != null && !Files.exists(Path.of("assets", hero.attackSfx()))) {
                missing.add(hero.id() + ": " + hero.attackSfx());
            }
        }
        for (var skill : data.world().skills()) {
            if (skill.sfx() != null && !Files.exists(Path.of("assets", skill.sfx()))) {
                missing.add(skill.id() + ": " + skill.sfx());
            }
        }
        assertTrue(missing.isEmpty(), "Thiếu file âm thanh: " + missing);
    }

    @Test
    void killQuestTextMatchesRequiredCount() {
        List<String> wrong = new ArrayList<>();
        for (QuestDef q : load().quests()) {
            QuestDef.Objective o = q.objective();
            if (o.type() == QuestDef.Objective.Type.KILL && !o.text().contains(" " + o.count() + " ")) {
                wrong.add(q.id() + ": cần " + o.count() + " nhưng ghi \"" + o.text() + "\"");
            }
        }
        assertTrue(wrong.isEmpty(), "Số quái trong chữ nhiệm vụ phải khớp số yêu cầu: " + wrong);
    }

    /** Hệ số quái tăng dần theo thứ tự vùng chiến sự, và nhiệm vụ không quá nhiều EXP (tránh lên cấp quá nhanh). */
    @Test
    void monsterScaleRisesAcrossCombatZonesAndQuestExpStaysModest() {
        GameData data = load();
        double last = 0;
        for (int i = 1; i <= 8; i++) {
            String id = "zone_0" + i;
            ZoneDef zone = data.zones().stream().filter(z -> z.id().equals(id)).findFirst().orElseThrow();
            assertTrue(zone.monsterScale() > last, "hệ số vùng " + zone.id() + " phải lớn hơn vùng trước");
            last = zone.monsterScale();
        }
        long questExp = data.quests().stream().mapToLong(QuestDef::exp).sum();
        // 20 cấp đầu tốn khoảng 11.400 EXP (60 x cấp); nhiệm vụ không nên đưa người chơi vượt xa mốc đó.
        assertTrue(questExp < 14_000, "EXP nhiệm vụ quá cao: " + questExp);
    }
}
