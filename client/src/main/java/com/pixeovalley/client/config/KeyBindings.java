package com.pixeovalley.client.config;

import java.util.EnumMap;
import java.util.Map;

/**
 * Bảng gán phím cho từng {@link Action}. Mã phím là mã của libGDX ({@code Input.Keys}).
 *
 * <p>Mỗi phím chỉ thuộc về một hành động tại một thời điểm: gán phím đang dùng cho hành động khác
 * sẽ đổi chỗ hai hành động, nên không bao giờ có hai hành động trùng phím.
 */
public final class KeyBindings {

    private final Map<Action, Integer> keys = new EnumMap<>(Action.class);

    public KeyBindings() {
        resetToDefaults();
    }

    public int keyFor(Action action) {
        return keys.get(action);
    }

    /**
     * Gán phím cho hành động. Nếu phím đó đang thuộc hành động khác thì hai bên đổi phím cho nhau.
     */
    public void bind(Action action, int keycode) {
        if (keycode <= 0) {
            throw new IllegalArgumentException("Mã phím không hợp lệ: " + keycode);
        }
        int previous = keys.get(action);
        for (Map.Entry<Action, Integer> entry : keys.entrySet()) {
            if (entry.getKey() != action && entry.getValue() == keycode) {
                entry.setValue(previous);
            }
        }
        keys.put(action, keycode);
    }

    public void resetToDefaults() {
        for (Action a : Action.values()) {
            keys.put(a, a.defaultKey());
        }
    }

    /** Chuỗi lưu: {@code MOVE_UP=51;MOVE_DOWN=47;...}. */
    public String serialize() {
        StringBuilder sb = new StringBuilder();
        for (Action a : Action.values()) {
            if (sb.length() > 0) {
                sb.append(';');
            }
            sb.append(a.name()).append('=').append(keys.get(a));
        }
        return sb.toString();
    }

    /**
     * Đọc lại chuỗi đã lưu. Hành động thiếu hoặc lỗi thì giữ phím mặc định. Nếu chuỗi làm hai hành động
     * trùng phím (file bị sửa tay), hành động sau sẽ được đưa về mặc định.
     */
    public static KeyBindings deserialize(String text) {
        KeyBindings bindings = new KeyBindings();
        if (text == null || text.isBlank()) {
            return bindings;
        }
        for (String part : text.split(";")) {
            String[] kv = part.split("=", 2);
            if (kv.length != 2) {
                continue;
            }
            try {
                Action action = Action.valueOf(kv[0].trim());
                int code = Integer.parseInt(kv[1].trim());
                if (code > 0) {
                    bindings.keys.put(action, code);
                }
            } catch (IllegalArgumentException ignored) {
                // Tên hành động hoặc mã phím không hợp lệ: bỏ qua, giữ mặc định.
            }
        }
        bindings.repairDuplicates();
        return bindings;
    }

    /**
     * Sửa phím trùng từ file đã lưu: hành động trùng với hành động đứng trước được đưa về mặc định.
     * Nếu vẫn còn trùng (mặc định cũng bị chiếm) thì khôi phục toàn bộ về mặc định.
     */
    private void repairDuplicates() {
        for (Action a : Action.values()) {
            for (Action b : Action.values()) {
                if (b.ordinal() < a.ordinal() && keys.get(b) == keys.get(a)) {
                    keys.put(a, a.defaultKey());
                    break;
                }
            }
        }
        if (hasDuplicates()) {
            resetToDefaults();
        }
    }

    private boolean hasDuplicates() {
        for (Action a : Action.values()) {
            for (Action b : Action.values()) {
                if (a != b && keys.get(a).equals(keys.get(b))) {
                    return true;
                }
            }
        }
        return false;
    }
}
