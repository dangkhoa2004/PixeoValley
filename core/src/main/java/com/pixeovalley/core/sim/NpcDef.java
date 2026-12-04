package com.pixeovalley.core.sim;

/**
 * Một NPC trên thế giới chính. {@code x}, {@code y} là vị trí chân theo pixel bản đồ (gốc dưới-trái).
 * {@code sprite} là đường dẫn file .aseprite tương đối với {@code assets/}, hoặc null để dùng sprite mặc định.
 */
public record NpcDef(String id, String name, String role, float x, float y, String idle, String sprite) {
}
