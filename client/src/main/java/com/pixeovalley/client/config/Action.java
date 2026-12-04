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
    POTION_1("Bình thuốc 1", Input.Keys.NUM_4),
    POTION_2("Bình thuốc 2", Input.Keys.NUM_5),
    POTION_3("Bình thuốc 3", Input.Keys.NUM_6),
    CHOICE_1("Lựa chọn 1", Input.Keys.NUM_1),
    CHOICE_2("Lựa chọn 2", Input.Keys.NUM_2),
    CHOICE_3("Lựa chọn 3", Input.Keys.NUM_3),
    FORGE("Mở cái đe", Input.Keys.C),
    MAP("Bản đồ", Input.Keys.TAB),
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
