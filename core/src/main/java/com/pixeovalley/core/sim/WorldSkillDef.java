package com.pixeovalley.core.sim;

/**
 * Kỹ năng ở thế giới chính (phím 1-6). Chỉ số đo theo pixel bản đồ (ô 16 px).
 *
 * @param multiplier hệ số sát thương theo tấn công của hero
 * @param radius     bán kính (pixel) với kỹ năng diện rộng
 * @param maxTargets số mục tiêu tối đa với kỹ năng nảy chuỗi
 * @param amount     với HEAL là tỉ lệ máu tối đa hồi; với BUFF_ATTACK là tỉ lệ tăng tấn công; với LIFESTEAL là tỉ lệ
 *                   sát thương được hồi lại
 * @param duration   thời gian hiệu lực (giây) của hiệu ứng tăng
 * @param sfx        âm thanh khi dùng (đường dẫn trong assets/), hoặc null nếu không có
 */
public record WorldSkillDef(String id, String name, String description, Kind kind, double mpCost, double cooldown,
                            double range, double multiplier, double radius, int maxTargets, double amount,
                            double duration, int maxLevel, String sfx) {

    public WorldSkillDef {
        if (maxLevel < 1) {
            throw new IllegalArgumentException("maxLevel phải tối thiểu là 1: " + id);
        }
    }

    public enum Kind { SINGLE_DAMAGE, AREA_DAMAGE, CHAIN_DAMAGE, LIFESTEAL, HEAL, BUFF_ATTACK }
}
