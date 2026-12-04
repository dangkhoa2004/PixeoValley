package com.pixeovalley.client.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.pixeovalley.core.sim.PlayerProfile;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PlayerProfileStoreTest {

    @TempDir
    File dir;

    @Test
    void missingFileLoadsAsEmpty() {
        PlayerProfileStore store = new PlayerProfileStore(new File(dir, "profile.json"));
        assertFalse(store.load().isPresent());
    }

    @Test
    void saveThenLoadRoundTripsIncludingPosition() {
        PlayerProfileStore store = new PlayerProfileStore(new File(dir, "save/profile.json"));
        store.save(PlayerProfile.newPlayer("Lan \"Mèo\"", "archer").withPosition(1234.5f, 678.25f)
                .withDayHour(19.25f));

        Optional<PlayerProfile> loaded = store.load();
        assertTrue(loaded.isPresent());
        assertEquals("lanmo", loaded.get().name());
        assertEquals("archer", loaded.get().heroId());
        assertEquals(1234.5f, loaded.get().heroX());
        assertEquals(678.25f, loaded.get().heroY());
        assertEquals(19.25f, loaded.get().dayHour());
    }

    @Test
    void newPlayerWithoutPositionKeepsNegativeCoordinates() {
        PlayerProfileStore store = new PlayerProfileStore(new File(dir, "profile.json"));
        store.save(PlayerProfile.newPlayer("Lan", "knight"));
        assertFalse(store.load().get().hasPosition());
    }

    @Test
    void fileWithUtf8ByteOrderMarkStillLoads() throws Exception {
        File file = new File(dir, "profile.json");
        String json = "{\"name\":\"Thu\",\"hero\":\"knight\",\"x\":-1.0,\"y\":-1.0}";
        Files.writeString(file.toPath(), "﻿" + json, StandardCharsets.UTF_8);
        Optional<PlayerProfile> loaded = new PlayerProfileStore(file).load();
        assertTrue(loaded.isPresent());
        assertEquals("thu", loaded.get().name());
    }

    @Test
    void corruptFileLoadsAsEmptyInsteadOfThrowing() throws Exception {
        File file = new File(dir, "profile.json");
        Files.writeString(file.toPath(), "{ không phải json", StandardCharsets.UTF_8);
        assertFalse(new PlayerProfileStore(file).load().isPresent());
    }

    @Test
    void potentialAndProfessionRoundTrip() {
        PlayerProfileStore store = new PlayerProfileStore(new File(dir, "profile.json"));
        com.pixeovalley.core.sim.Progression progression = new com.pixeovalley.core.sim.Progression(7, 12, 1,
                java.util.Map.of("fireball", 2), java.util.Map.of("strength", 3, "agility", 1), "smith");
        store.save(PlayerProfile.newPlayer("Lan", "knight").withProgression(progression));
        com.pixeovalley.core.sim.Progression loaded = store.load().orElseThrow().progression();
        assertEquals(3, loaded.potential("strength"));
        assertEquals(1, loaded.potential("agility"));
        assertEquals("smith", loaded.profession());
        assertEquals(2, loaded.skillLevel("fireball"));
    }
}
