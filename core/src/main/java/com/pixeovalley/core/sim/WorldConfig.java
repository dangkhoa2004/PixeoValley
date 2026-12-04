package com.pixeovalley.core.sim;

import java.util.List;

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
 */
public record WorldConfig(int expPerLevel, double manaBase, double manaPerMaxHp, double manaRegenCombat,
                          double manaRegenPeace, double hpRegenDelay, double hpRegenPercent,
                          double killGoldMultiplier, List<WorldSkillDef> skills) {

    /** Vàng nhận được khi hạ một quái có {@code monsterGold} vàng. */
    public int goldForKill(int monsterGold) {
        return Math.max(1, (int) Math.round(monsterGold * killGoldMultiplier));
    }

    public static final int SKILL_SLOTS = 6;

    public WorldConfig {
        skills = List.copyOf(skills);
        if (skills.size() != SKILL_SLOTS) {
            throw new IllegalArgumentException("Cần đúng " + SKILL_SLOTS + " kỹ năng thế giới, có " + skills.size());
        }
    }
}
