package com.pixeovalley.client.persistence;

import com.badlogic.gdx.Preferences;

/** Lưu cài đặt vào libGDX Preferences (cùng file với tiến trình vàng). */
public final class PreferencesStorage implements SettingsStorage {

    private final Preferences prefs;

    public PreferencesStorage(Preferences prefs) {
        this.prefs = prefs;
    }

    @Override
    public String get(String key) {
        return prefs.contains(key) ? prefs.getString(key) : null;
    }

    @Override
    public void put(String key, String value) {
        prefs.putString(key, value);
    }

    @Override
    public void flush() {
        prefs.flush();
    }
}
