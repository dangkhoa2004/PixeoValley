package com.pixeovalley.core.sim;

import java.util.List;
import java.util.Map;

/** Sự kiện do {@link OverworldRun} phát ra để lớp hiển thị vẽ số bay lên, hiệu ứng và thông báo. */
public sealed interface OverworldEvent {

    /** Số sát thương hoặc hồi máu tại một vị trí (pixel bản đồ). */
    record Hit(WorldHit hit) implements OverworldEvent {
    }

    /** Quái bị hạ: EXP và vàng đã cộng (sau hệ số từ trang bị). */
    record Killed(WorldMonster monster, int exp, int gold) implements OverworldEvent {
    }

    /**
     * Đồ rơi khi hạ quái, đã vào kho: nguyên liệu (id, số lượng), các món vào túi (trang bị, bình máu), và vàng từ
     * các món bị bán ngay vì túi đầy.
     */
    record Looted(WorldMonster monster, Map<String, Integer> materials, List<OwnedItem> items, int soldGold) implements OverworldEvent {
    }

    /** Hero vừa đánh (tự động hoặc bấm) hoặc dùng kỹ năng thành công; {@code skillId} là null với đánh thường. */
    record HeroAttack(String skillId) implements OverworldEvent {
    }

    /** Hero lên cấp mới (nhận thêm điểm kỹ năng). */
    record LevelUp(int level) implements OverworldEvent {
    }

    /** Nhiệm vụ hiện tại có tiến triển ({@code PROGRESS}) hoặc vừa xong mục tiêu ({@code OBJECTIVE_DONE}). */
    record QuestUpdate(QuestTracker.Event event) implements OverworldEvent {
    }

    /** Hero gục ngã và đã hồi sinh ở giữa bản đồ. */
    record Revived() implements OverworldEvent {
    }
}
