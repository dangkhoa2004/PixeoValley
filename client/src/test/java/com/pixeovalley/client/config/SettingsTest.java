package com.pixeovalley.client.config;

import com.badlogic.gdx.Input;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SettingsTest {

    @Test
    void defaultBindingsMatchActionDefaults() {
        KeyBindings keys = new KeyBindings();
        for (Action a : Action.values()) {
            assertEquals(a.defaultKey(), keys.keyFor(a));
        }
    }

    @Test
    void bindingRoundTripsThroughSerialization() {
        KeyBindings keys = new KeyBindings();
        keys.bind(Action.MOVE_UP, Input.Keys.UP);
        KeyBindings loaded = KeyBindings.deserialize(keys.serialize());
        assertEquals(Input.Keys.UP, loaded.keyFor(Action.MOVE_UP));
        assertEquals(keys.keyFor(Action.PAUSE), loaded.keyFor(Action.PAUSE));
    }

    @Test
    void corruptEntriesFallBackToDefaults() {
        KeyBindings loaded = KeyBindings.deserialize("NOT_AN_ACTION=5;MOVE_UP=abc;MOVE_DOWN=-3;PAUSE");
        assertEquals(Action.MOVE_UP.defaultKey(), loaded.keyFor(Action.MOVE_UP));
        assertEquals(Action.MOVE_DOWN.defaultKey(), loaded.keyFor(Action.MOVE_DOWN));
        assertEquals(Action.PAUSE.defaultKey(), loaded.keyFor(Action.PAUSE));
    }

    @Test
    void nullOrBlankTextGivesDefaults() {
        assertEquals(Action.CONFIRM.defaultKey(), KeyBindings.deserialize(null).keyFor(Action.CONFIRM));
        assertEquals(Action.CONFIRM.defaultKey(), KeyBindings.deserialize("  ").keyFor(Action.CONFIRM));
    }

    @Test
    void bindRejectsNonPositiveKeycode() {
        KeyBindings keys = new KeyBindings();
        assertThrows(IllegalArgumentException.class, () -> keys.bind(Action.MOVE_UP, 0));
    }

    @Test
    void volumeIsClampedAndCombined() {
        GameSettings s = new GameSettings();
        s.setMasterVolume(2.0);
        s.setSfxVolume(-1.0);
        assertEquals(1.0, s.masterVolume());
        assertEquals(0.0, s.sfxVolume());
        s.setSfxVolume(0.5);
        assertEquals(0.5f, s.effectiveSfxVolume(), 1e-6f);
    }

    @Test
    void settingsRoundTripThroughMap() {
        GameSettings s = new GameSettings();
        s.setMasterVolume(0.3);
        s.setSfxVolume(0.7);
        s.setFullscreen(true);
        s.setResolutionIndex(2);
        s.setVsync(false);
        s.setShowFps(true);
        s.setDamageNumbers(false);
        s.setMinimap(false);

        GameSettings loaded = GameSettings.fromMap(s.toMap());
        assertEquals(0.3, loaded.masterVolume(), 1e-9);
        assertEquals(0.7, loaded.sfxVolume(), 1e-9);
        assertTrue(loaded.fullscreen());
        assertEquals(1920, loaded.width());
        assertEquals(1080, loaded.height());
        assertFalse(loaded.vsync());
        assertTrue(loaded.showFps());
        assertFalse(loaded.damageNumbers());
        assertFalse(loaded.minimap());
    }

    @Test
    void invalidStoredValuesFallBackToDefaults() {
        GameSettings s = GameSettings.fromMap(java.util.Map.of(
                "masterVolume", "NaN",
                "sfxVolume", "oops",
                "fullscreen", "yes",
                "resolutionIndex", "x"));
        assertEquals(1.0, s.masterVolume());
        assertEquals(1.0, s.sfxVolume());
        assertFalse(s.fullscreen());
        assertEquals(0, s.resolutionIndex());
        assertTrue(s.damageNumbers());
    }

    @Test
    void resolutionIndexWrapsAround() {
        GameSettings s = new GameSettings();
        s.setResolutionIndex(-1);
        assertEquals(GameSettings.RESOLUTIONS.length - 1, s.resolutionIndex());
        s.setResolutionIndex(GameSettings.RESOLUTIONS.length);
        assertEquals(0, s.resolutionIndex());
    }

    @Test
    void uiScaleDefaultsToMediumAndWraps() {
        GameSettings s = new GameSettings();
        assertEquals(GameSettings.DEFAULT_UI_SCALE_INDEX, s.uiScaleIndex());
        assertEquals(0.75, s.uiScale(), 1e-9);
        assertEquals("Vừa", s.uiScaleLabel());
        s.setUiScaleIndex(-1);
        assertEquals(GameSettings.UI_SCALES.length - 1, s.uiScaleIndex());
        s.setUiScaleIndex(GameSettings.UI_SCALES.length);
        assertEquals(0, s.uiScaleIndex());
    }

    @Test
    void uiScaleRoundTripsAndFallsBackWhenMissing() {
        GameSettings s = new GameSettings();
        s.setUiScaleIndex(0);
        assertEquals(0, GameSettings.fromMap(s.toMap()).uiScaleIndex());
        assertEquals(GameSettings.DEFAULT_UI_SCALE_INDEX,
                GameSettings.fromMap(java.util.Map.of()).uiScaleIndex());
    }
}
