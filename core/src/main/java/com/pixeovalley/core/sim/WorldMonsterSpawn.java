package com.pixeovalley.core.sim;

/**
 * Một điểm đặt monster trên thế giới chính, đọc từ nhóm Entities của overworld.tmx.
 *
 * @param monsterId id loại monster trong monsters.json
 * @param zoneId    vùng chiến sự chứa điểm này
 * @param x         tâm điểm theo pixel bản đồ (gốc dưới-trái)
 * @param y         như {@code x}
 */
public record WorldMonsterSpawn(String monsterId, String zoneId, float x, float y) {
}
