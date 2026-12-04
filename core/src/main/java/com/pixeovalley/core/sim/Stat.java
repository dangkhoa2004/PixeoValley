package com.pixeovalley.core.sim;

/**
 * Các chỉ số có thể được cộng bởi kỹ năng và trang bị. Tên khớp với trường "stat" trong JSON.
 * Quy ước: chỉ số "_PERCENT" tính theo phần trăm nguyên (12 nghĩa là +12%).
 * DAMAGE_REDUCTION_PERCENT dương là giảm sát thương nhận vào.
 */
public enum Stat {
    ATTACK(1.0),
    ATTACK_PERCENT(3.0),
    ATTACK_SPEED_PERCENT(10.0),
    ATTACK_RANGE(0.2),
    MAX_HP(0.1),
    MAX_HP_PERCENT(0.5),
    HP_REGEN(15.0),
    CRIT_CHANCE(20.0),
    CRIT_DAMAGE(40.0),
    LIFE_STEAL(25.0),
    MOVE_SPEED_PERCENT(5.0),
    DEFENSE(1.5),
    DAMAGE_REDUCTION_PERCENT(4.0),
    EXP_PERCENT(0.5),
    GOLD_PERCENT(0.5);

    private final double scoreWeight;

    Stat(double scoreWeight) {
        this.scoreWeight = scoreWeight;
    }

    /** Trọng số khi so sánh hai trang bị (đổi các chỉ số về cùng thang đo gần đúng). */
    public double scoreWeight() {
        return scoreWeight;
    }
}
