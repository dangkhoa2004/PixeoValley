package com.pixeovalley.core.sim;

/**
 * Chỉ số gốc của một loại monster, nạp từ monsters.json. Tầm đánh, tốc độ và tốc độ đạn tính theo đơn vị dữ liệu
 * (ô 32 px); thế giới chính nhân với {@link WorldMonster#UNIT}.
 *
 * @param projectileSpeed tốc độ đạn nếu là quái tầm xa; 0 nghĩa là cận chiến
 * @param exp             EXP người chơi nhận khi hạ quái
 * @param gold            vàng gốc; vàng thực nhận theo {@link WorldConfig#goldForKill}
 */
public record MonsterDef(
        String id,
        String name,
        String sprite,
        double maxHp,
        double attack,
        double defense,
        double attackRange,
        double attackCooldown,
        double moveSpeed,
        double projectileSpeed,
        int exp,
        int gold) {

    public boolean isRanged() {
        return projectileSpeed > 0;
    }
}
