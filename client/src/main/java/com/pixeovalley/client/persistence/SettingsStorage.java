package com.pixeovalley.client.persistence;

/**
 * Nơi cất cài đặt dạng chuỗi key-value. Bản chạy thật dùng libGDX Preferences (xem PreferencesStorage);
 * test dùng bản trong bộ nhớ.
 */
public interface SettingsStorage {

    /** Giá trị đã lưu, hoặc null nếu chưa có. */
    String get(String key);

    void put(String key, String value);

    /** Ghi xuống đĩa. */
    void flush();
}
