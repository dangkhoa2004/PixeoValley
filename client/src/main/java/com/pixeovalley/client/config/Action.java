package com.pixeovalley.client.config;

import com.badlogic.gdx.Input;

/** Các hành động có thể gán phím. Mỗi hành động có một phím mặc định. */
public enum Action {
    MOVE_UP("Di chuyển lên", Input.Keys.W),
    MOVE_DOWN("Di chuyển xuống", Input.Keys.S),
    MOVE_LEFT("Di chuyển trái", Input.Keys.A),
    MOVE_RIGHT("Di chuyển phải", Input.Keys.D),
    /** Tạm dừng khi chơi; quay lại khi đang ở menu. */
    PAUSE("Tạm dừng / quay lại", Input.Keys.ESCAPE),
    SKILL_1("Kỹ năng 1", Input.Keys.NUM_1),
    SKILL_2("Kỹ năng 2", Input.Keys.NUM_2),
    SKILL_3("Kỹ năng 3", Input.Keys.NUM_3),
    SKILL_4("Kỹ năng 4", Input.Keys.NUM_4),
    SKILL_5("Kỹ năng 5", Input.Keys.NUM_5),
    SKILL_6("Kỹ năng 6", Input.Keys.NUM_6),
    /** Uống bình máu hợp nhất trong túi. */
    POTION("Uống bình máu", Input.Keys.Q),
    FORGE("Mở lò rèn", Input.Keys.C),
    MAP("Bản đồ", Input.Keys.TAB),
    /** Mở ô chat; khi đang chat, phím này chỉ gõ chữ T. */
    CHAT("Mở chat", Input.Keys.T),
    CONFIRM("Xác nhận", Input.Keys.ENTER);

    private final String label;
    private final int defaultKey;

    Action(String label, int defaultKey) {
        this.label = label;
        this.defaultKey = defaultKey;
    }

    public String label() {
        return label;
    }

    public int defaultKey() {
        return defaultKey;
    }
}
