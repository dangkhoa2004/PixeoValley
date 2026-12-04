package com.pixeovalley.client.persistence;

import java.util.LinkedHashMap;
import java.util.Map;
import com.pixeovalley.client.config.GameSettings;
import com.pixeovalley.client.config.KeyBindings;

/**
 * Đọc và ghi {@link GameSettings} cùng {@link KeyBindings} qua một {@link SettingsStorage}.
 * Mỗi cài đặt có khóa riêng dạng {@code settings.<tên>}; phím tắt là một chuỗi duy nhất.
 * Thiếu khóa nào thì dùng mặc định của khóa đó.
 */
public final class SettingsStore {

    private static final String SETTINGS_PREFIX = "settings.";
    private static final String KEYS_KEY = "keybindings";

    private final SettingsStorage storage;
    private final GameSettings settings;
    private final KeyBindings keys;

    public SettingsStore(SettingsStorage storage) {
        this.storage = storage;
        Map<String, String> loaded = new LinkedHashMap<>();
        for (Map.Entry<String, String> entry : new GameSettings().toMap().entrySet()) {
            String stored = storage.get(SETTINGS_PREFIX + entry.getKey());
            loaded.put(entry.getKey(), stored != null ? stored : entry.getValue());
        }
        this.settings = GameSettings.fromMap(loaded);
        this.keys = KeyBindings.deserialize(storage.get(KEYS_KEY));
    }

    /** Đối tượng cài đặt sống: sửa trực tiếp rồi gọi {@link #save()} để ghi xuống. */
    public GameSettings settings() {
        return settings;
    }

    public KeyBindings keys() {
        return keys;
    }

    public void save() {
        for (Map.Entry<String, String> entry : settings.toMap().entrySet()) {
            storage.put(SETTINGS_PREFIX + entry.getKey(), entry.getValue());
        }
        storage.put(KEYS_KEY, keys.serialize());
        storage.flush();
    }
}
