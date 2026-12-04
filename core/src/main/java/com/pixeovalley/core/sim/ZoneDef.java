package com.pixeovalley.core.sim;

/** Vùng trên thế giới chính: an toàn, khu luyện tập hoặc vùng chiến sự. Tọa độ theo pixel bản đồ, gốc dưới-trái. */
public record ZoneDef(String id, String name, Type type, float x, float y, float w, float h) {

    public enum Type { SAFE, TRAINING, COMBAT }

    public boolean contains(float px, float py) {
        return px >= x && px < x + w && py >= y && py < y + h;
    }

    /** Khu luyện tập và vùng chiến sự đều bật thanh kỹ năng và bình máu, mana. */
    public boolean hasCombatHud() {
        return type == Type.TRAINING || type == Type.COMBAT;
    }
}
