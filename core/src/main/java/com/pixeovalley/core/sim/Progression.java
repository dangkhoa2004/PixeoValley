package com.pixeovalley.core.sim;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * Tiến trình phát triển của hero: cấp, EXP, điểm kỹ năng và cấp của từng kỹ năng.
 *
 * <p>Đối tượng bất biến: mỗi thay đổi trả về một {@code Progression} mới. Đường cong EXP là
 * {@code expPerLevel x cấp hiện tại} (lấy từ world.json), được truyền vào khi cần.
 */
public final class Progression {

    private final int level;
    private final long exp;
    private final int skillPoints;
    private final Map<String, Integer> skillLevels;

    public Progression(int level, long exp, int skillPoints, Map<String, Integer> skillLevels) {
        if (level < 1 || exp < 0 || skillPoints < 0) {
            throw new IllegalArgumentException("Tiến trình không hợp lệ");
        }
        this.level = level;
        this.exp = exp;
        this.skillPoints = skillPoints;
        this.skillLevels = Collections.unmodifiableMap(new HashMap<>(skillLevels));
    }

    /** Hero mới: cấp 1, không EXP, không điểm kỹ năng, mọi kỹ năng chưa học. */
    public static Progression fresh() {
        return new Progression(1, 0, 0, Map.of());
    }

    public int level() {
        return level;
    }

    public long exp() {
        return exp;
    }

    public int skillPoints() {
        return skillPoints;
    }

    /** EXP cần để lên cấp tiếp theo. */
    public long expToNext(int expPerLevel) {
        return (long) expPerLevel * level;
    }

    /** Cộng EXP, lên cấp nhiều lần nếu đủ; mỗi cấp cho một điểm kỹ năng. */
    public Progression gainExp(long amount, int expPerLevel) {
        if (amount <= 0) {
            return this;
        }
        int newLevel = level;
        long remaining = exp + amount;
        long need = (long) expPerLevel * newLevel;
        while (remaining >= need) {
            remaining -= need;
            newLevel++;
            need = (long) expPerLevel * newLevel;
        }
        return new Progression(newLevel, remaining, skillPoints + (newLevel - level), skillLevels);
    }

    /** Cấp hiện tại của kỹ năng {@code skillId}; 0 nghĩa là chưa học. */
    public int skillLevel(String skillId) {
        return skillLevels.getOrDefault(skillId, 0);
    }

    public Map<String, Integer> skillLevels() {
        return skillLevels;
    }

    /** Học hoặc nâng cấp kỹ năng (tốn một điểm), không vượt quá {@code maxLevel}. */
    public boolean canLearn(String skillId, int maxLevel) {
        return skillLevel(skillId) < maxLevel && skillPoints >= learnCost(skillId);
    }

    /**
     * Số điểm kỹ năng để nâng kỹ năng lên cấp kế tiếp: bằng chính cấp đích (cấp 1 tốn 1, cấp 2 tốn 2, ...).
     * Nhờ vậy cây kỹ năng cần nhiều điểm hơn và lấp đầy theo thời gian chơi, không phải theo số cấp.
     */
    public int learnCost(String skillId) {
        return skillLevel(skillId) + 1;
    }

    /** Trả về tiến trình sau khi học/nâng cấp; ném lỗi nếu không đủ điều kiện. */
    public Progression learn(String skillId, int maxLevel) {
        if (!canLearn(skillId, maxLevel)) {
            throw new IllegalStateException("Không thể học " + skillId);
        }
        Map<String, Integer> next = new HashMap<>(skillLevels);
        next.put(skillId, skillLevel(skillId) + 1);
        return new Progression(level, exp, skillPoints - learnCost(skillId), next);
    }
}
