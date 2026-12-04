package com.pixeovalley.core.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

/** Nhiệm vụ tiêu diệt quái: đếm quái trong đúng vùng, hoàn thành khi đủ số lượng. */
class KillQuestTest {

    private static QuestDef killQuest(String id, String zone, int count) {
        return new QuestDef(id, "Hồi I", "npc1", "Diệt quái " + id, List.of("offer"),
                new QuestDef.Objective(QuestDef.Objective.Type.KILL, zone, count, "Tiêu diệt quái"),
                List.of("done"), 10, 50);
    }

    @Test
    void killsInTheRightZoneCountUpThenComplete() {
        QuestTracker t = new QuestTracker(List.of(killQuest("k", "zone_01", 2)), 0, QuestTracker.PHASE_ACTIVE);
        assertEquals(QuestTracker.Event.PROGRESS, t.onKill("zone_01"));
        assertEquals(1, t.progress());
        assertEquals(QuestTracker.Event.OBJECTIVE_DONE, t.onKill("zone_01"));
        assertEquals(QuestTracker.PHASE_READY, t.phase());
    }

    @Test
    void killsInOtherZoneDoNotCount() {
        QuestTracker t = new QuestTracker(List.of(killQuest("k", "zone_01", 2)), 0, QuestTracker.PHASE_ACTIVE);
        assertEquals(QuestTracker.Event.NONE, t.onKill("zone_02"));
        assertEquals(0, t.progress());
    }

    @Test
    void killsBeforeAcceptingDoNotCount() {
        QuestTracker t = new QuestTracker(List.of(killQuest("k", "zone_01", 2)), 0, QuestTracker.PHASE_OFFER);
        assertEquals(QuestTracker.Event.NONE, t.onKill("zone_01"));
        assertEquals(0, t.progress());
    }

    @Test
    void savedProgressIsRestored() {
        QuestTracker t = new QuestTracker(List.of(killQuest("k", "zone_01", 3)), 0, QuestTracker.PHASE_ACTIVE, 2);
        assertEquals(2, t.progress());
        assertEquals(QuestTracker.Event.OBJECTIVE_DONE, t.onKill("zone_01"));
    }

    @Test
    void completingKillQuestResetsProgressForNextQuest() {
        QuestTracker t = new QuestTracker(List.of(killQuest("k", "zone_01", 1), killQuest("k2", "zone_02", 5)), 0,
                QuestTracker.PHASE_ACTIVE);
        assertEquals(QuestTracker.Event.OBJECTIVE_DONE, t.onKill("zone_01"));
        assertEquals(QuestTracker.Event.COMPLETED, t.talk("npc1"));
        assertEquals(0, t.progress());
    }
}
