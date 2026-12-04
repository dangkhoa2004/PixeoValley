package com.pixeovalley.core.sim;

/**
 * Vùng trên thế giới chính: an toàn, khu luyện tập hoặc vùng chiến sự. Tọa độ theo pixel bản đồ, gốc dưới-trái.
 *
 * @param monsterScale hệ số sức mạnh quái sinh trong vùng (máu, EXP, vàng nhân theo; tấn công tăng nhẹ hơn);
 *                     1 là quái gốc trong monsters.json
 */
public record ZoneDef(String id, String name, Type type, float x, float y, float w, float h, double monsterScale) {

    public enum Type { SAFE, TRAINING, COMBAT }

    public ZoneDef {
        if (monsterScale <= 0) {
            throw new IllegalArgumentException("monsterScale phải dương: " + id);
        }
    }

    public ZoneDef(String id, String name, Type type, float x, float y, float w, float h) {
        this(id, name, type, x, y, w, h, 1.0);
    }

    public boolean contains(float px, float py) {
        return px >= x && px < x + w && py >= y && py < y + h;
    }

    /** Khu luyện tập và vùng chiến sự đều bật thanh kỹ năng và bình máu, mana. */
    public boolean hasCombatHud() {
        return type == Type.TRAINING || type == Type.COMBAT;
    }
}
