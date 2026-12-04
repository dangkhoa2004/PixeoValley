package com.pixeovalley.client.persistence;

import com.badlogic.gdx.Input;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import com.pixeovalley.client.config.Action;
import com.pixeovalley.client.config.KeyBindings;

class SettingsStoreTest {

    /** Bộ nhớ giả: ghi xong đọc lại được, và đếm số lần flush. */
    private static final class MemoryStorage implements SettingsStorage {
        final Map<String, String> data = new HashMap<>();
        int flushes;

        @Override
        public String get(String key) {
            return data.get(key);
        }

        @Override
        public void put(String key, String value) {
            data.put(key, value);
        }

        @Override
        public void flush() {
            flushes++;
        }
    }

    @Test
    void defaultKeysHaveNoDuplicates() {
        KeyBindings keys = new KeyBindings();
        for (Action a : Action.values()) {
            for (Action b : Action.values()) {
                if (a != b) {
                    assertNotEquals(keys.keyFor(a), keys.keyFor(b), a + " trùng phím với " + b);
                }
            }
        }
    }

    @Test
    void bindingAnUsedKeySwapsWithTheOwner() {
        KeyBindings keys = new KeyBindings();
        int oldUp = keys.keyFor(Action.MOVE_UP);
        int downKey = keys.keyFor(Action.MOVE_DOWN);
        keys.bind(Action.MOVE_UP, downKey);
        assertEquals(downKey, keys.keyFor(Action.MOVE_UP));
        assertEquals(oldUp, keys.keyFor(Action.MOVE_DOWN));
    }

    @Test
    void storeSavesAndReloadsSettingsAndKeys() {
        MemoryStorage storage = new MemoryStorage();
        SettingsStore first = new SettingsStore(storage);
        first.settings().setSfxVolume(0.25);
        first.settings().setShowFps(true);
        first.keys().bind(Action.FORGE, Input.Keys.F);
        first.save();

        assertEquals(1, storage.flushes);
        SettingsStore second = new SettingsStore(storage);
        assertEquals(0.25, second.settings().sfxVolume(), 1e-9);
        assertTrue(second.settings().showFps());
        assertEquals(Input.Keys.F, second.keys().keyFor(Action.FORGE));
    }

    @Test
    void emptyStorageGivesDefaults() {
        SettingsStore store = new SettingsStore(new MemoryStorage());
        assertEquals(1.0, store.settings().masterVolume());
        assertEquals(Action.FORGE.defaultKey(), store.keys().keyFor(Action.FORGE));
    }

    @Test
    void duplicateKeysInSavedTextAreRepaired() {
        int esc = Input.Keys.ESCAPE;
        String text = "PAUSE=" + esc + ";MOVE_UP=" + esc;
        KeyBindings keys = KeyBindings.deserialize(text);
        assertEquals(esc, keys.keyFor(Action.PAUSE));
        assertEquals(Action.MOVE_UP.defaultKey(), keys.keyFor(Action.MOVE_UP));
    }
}
