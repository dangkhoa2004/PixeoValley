package com.pixeovalley.core.sim;

import java.util.List;
import java.util.Map;

/**
 * Cấu hình thế giới chính, nạp từ assets/data/world.json.
 *
 * @param expPerLevel    EXP cần cho mỗi cấp (nhân với cấp hiện tại)
 * @param manaBase        MP tối đa cơ bản
 * @param manaPerMaxHp    MP tối đa cộng thêm theo mỗi điểm máu tối đa
 * @param manaRegenCombat MP hồi mỗi giây khi đứng ngoài vùng hòa bình
 * @param manaRegenPeace  MP hồi mỗi giây khi đứng trong vùng hòa bình
 * @param hpRegenDelay    số giây không bị đánh trước khi máu bắt đầu hồi
 * @param hpRegenPercent  phần trăm máu tối đa hồi mỗi giây
 * @param killGoldMultiplier vàng nhận khi hạ một quái ngoài thế giới = vàng của quái × hệ số này (tối thiểu 1)
 * @param skills          đúng sáu kỹ năng cho phím 1-6
 * @param levelGrowth     chỉ số cộng thêm cho mỗi cấp trên cấp 1 (ví dụ MAX_HP 12 nghĩa là +12 máu mỗi cấp)
 */
public record WorldConfig(int expPerLevel, double manaBase, double manaPerMaxHp, double manaRegenCombat,
                          double manaRegenPeace, double hpRegenDelay, double hpRegenPercent,
                          double killGoldMultiplier, List<WorldSkillDef> skills, Map<Stat, Double> levelGrowth) {

    /** Vàng nhận được khi hạ một quái có {@code monsterGold} vàng. */
    public int goldForKill(int monsterGold) {
        return Math.max(1, (int) Math.round(monsterGold * killGoldMultiplier));
    }

    public static final int SKILL_SLOTS = 6;

    /** Tổng chỉ số cộng thêm ở cấp {@code level} (cấp 1 không cộng gì). */
    public Map<Stat, Double> levelBonus(int level) {
        int steps = Math.max(0, level - 1);
        Map<Stat, Double> out = new java.util.EnumMap<>(Stat.class);
        levelGrowth.forEach((stat, perLevel) -> out.put(stat, perLevel * steps));
        return out;
    }

    public WorldConfig {
        skills = List.copyOf(skills);
        levelGrowth = Map.copyOf(levelGrowth);
        if (skills.size() != SKILL_SLOTS) {
            throw new IllegalArgumentException("Cần đúng " + SKILL_SLOTS + " kỹ năng thế giới, có " + skills.size());
        }
    }
}
