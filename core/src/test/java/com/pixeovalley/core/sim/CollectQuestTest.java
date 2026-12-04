package com.pixeovalley.core.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Nhiệm vụ thu thập: đủ nguyên liệu trong kho là xong, không tiêu hao khi nộp. */
class CollectQuestTest {

    private static QuestTracker tracker(int count, int phase) {
        QuestDef q = new QuestDef("c", "Hồi I", "npc1", "Thu thập", List.of("offer"),
                new QuestDef.Objective(QuestDef.Objective.Type.COLLECT, "ember_shard", count, "Gom mảnh lửa"),
                List.of("done"), 10, 50);
        return new QuestTracker(List.of(q), 0, phase);
    }

    @Test
    void progressTracksHeldMaterialsThenCompletesWhenEnough() {
        QuestTracker t = tracker(3, QuestTracker.PHASE_ACTIVE);
        assertEquals(QuestTracker.Event.NONE, t.onMaterials(Map.of("ore_iron", 9)));
        assertEquals(QuestTracker.Event.PROGRESS, t.onMaterials(Map.of("ember_shard", 1)));
        assertEquals(1, t.progress());
        assertEquals(QuestTracker.Event.NONE, t.onMaterials(Map.of("ember_shard", 1)));
        assertEquals(QuestTracker.Event.OBJECTIVE_DONE, t.onMaterials(Map.of("ember_shard", 3)));
        assertEquals(QuestTracker.PHASE_READY, t.phase());
    }

    @Test
    void lostMaterialsAfterReadyDoNotUndoObjective() {
        QuestTracker t = tracker(2, QuestTracker.PHASE_ACTIVE);
        t.onMaterials(Map.of("ember_shard", 2));
        assertEquals(QuestTracker.Event.NONE, t.onMaterials(Map.of()));
        assertEquals(QuestTracker.PHASE_READY, t.phase());
    }

    @Test
    void ignoredBeforeAcceptedAndForOtherObjectives() {
        assertEquals(QuestTracker.Event.NONE, tracker(1, QuestTracker.PHASE_OFFER).onMaterials(Map.of("ember_shard", 5)));
        QuestTracker kill = new QuestTracker(List.of(new QuestDef("k", "Hồi I", "npc1", "Diệt", List.of("o"),
                new QuestDef.Objective(QuestDef.Objective.Type.KILL, "zone_01", 2, "Diệt"), List.of("d"), 1, 1)),
                0, QuestTracker.PHASE_ACTIVE);
        assertEquals(QuestTracker.Event.NONE, kill.onMaterials(Map.of("ember_shard", 9)));
    }
}
