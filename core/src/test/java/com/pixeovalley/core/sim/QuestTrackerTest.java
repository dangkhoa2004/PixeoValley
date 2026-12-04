package com.pixeovalley.core.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class QuestTrackerTest {

    private static QuestDef talkQuest(String id, String giver, String target) {
        return new QuestDef(id, "Hồi I", giver, "Nhiệm vụ " + id, List.of("offer"),
                new QuestDef.Objective(QuestDef.Objective.Type.TALK, target, "Nói chuyện"), List.of("done"), 10);
    }

    private static QuestDef visitQuest(String id, String giver, String zone) {
        return new QuestDef(id, "Hồi I", giver, "Nhiệm vụ " + id, List.of("offer"),
                new QuestDef.Objective(QuestDef.Objective.Type.VISIT, zone, "Đến vùng"), List.of("done"), 10);
    }

    @Test
    void talkQuestRunsOfferObjectiveReadyAndAdvances() {
        QuestTracker t = new QuestTracker(List.of(talkQuest("a", "npc1", "npc2"), talkQuest("b", "npc2", "npc1")),
                0, QuestTracker.PHASE_OFFER);
        assertEquals(QuestTracker.Event.NONE, t.talk("npc2"), "người không phải người giao không nhận nhiệm vụ");
        assertEquals(QuestTracker.Event.ACCEPTED, t.talk("npc1"));
        assertEquals(QuestTracker.PHASE_ACTIVE, t.phase());
        assertEquals(QuestTracker.Event.NONE, t.talk("npc1"), "người giao chưa phải mục tiêu");
        assertEquals(QuestTracker.Event.OBJECTIVE_DONE, t.talk("npc2"));
        assertEquals(QuestTracker.PHASE_READY, t.phase());
        assertEquals(QuestTracker.Event.COMPLETED, t.talk("npc1"));
        assertEquals(1, t.index());
        assertEquals(QuestTracker.PHASE_OFFER, t.phase());
    }

    @Test
    void visitQuestCompletesOnlyInsideTargetZone() {
        QuestTracker t = new QuestTracker(List.of(visitQuest("v", "npc1", "zone_01")), 0, QuestTracker.PHASE_OFFER);
        t.talk("npc1");
        assertEquals(QuestTracker.Event.NONE, t.enterZone("zone_02"));
        assertEquals(QuestTracker.Event.OBJECTIVE_DONE, t.enterZone("zone_01"));
        assertEquals(QuestTracker.Event.COMPLETED, t.talk("npc1"));
        assertTrue(t.allDone());
    }

    @Test
    void zoneBeforeAcceptingDoesNothing() {
        QuestTracker t = new QuestTracker(List.of(visitQuest("v", "npc1", "zone_01")), 0, QuestTracker.PHASE_OFFER);
        assertEquals(QuestTracker.Event.NONE, t.enterZone("zone_01"));
        assertEquals(QuestTracker.PHASE_OFFER, t.phase());
    }

    @Test
    void resumesFromSavedProgress() {
        QuestTracker t = new QuestTracker(List.of(talkQuest("a", "npc1", "npc2"), talkQuest("b", "npc2", "npc1")),
                1, QuestTracker.PHASE_OFFER);
        assertEquals("b", t.current().orElseThrow().id());
        assertEquals(QuestTracker.Event.ACCEPTED, t.talk("npc2"));
    }

    @Test
    void emptyChainReportsAllDone() {
        QuestTracker t = new QuestTracker(List.of(), 0, QuestTracker.PHASE_OFFER);
        assertTrue(t.allDone());
        assertEquals(QuestTracker.Event.NONE, t.talk("npc1"));
    }
}
