package com.pixeovalley.core.sim;

import java.util.Random;

/**
 * Công thức sát thương dùng chung ({@link WorldCombat}, {@link WorldHero}). Cân bằng sát thương, chí mạng
 * hay phòng thủ chỉ cần sửa ở đây.
 */
public final class Combat {

    /** Sát thương tối thiểu luôn lớn hơn 0 để trận đấu không bị kẹt. */
    public static final double MIN_DAMAGE = 1.0;

    private Combat() {
    }

    public record Damage(double amount, boolean crit) {
    }

    /**
     * Sát thương gốc = {@code attack} x {@code scale}, chí mạng với xác suất {@code critChance} thì nhân thêm
     * {@code critMultiplier}. Chưa trừ phòng thủ mục tiêu.
     */
    public static Damage roll(double attack, double critChance, double critMultiplier, double scale, Random rng) {
        boolean crit = rng.nextDouble() < critChance;
        double amount = attack * scale * (crit ? critMultiplier : 1.0);
        return new Damage(amount, crit);
    }

    /** Trừ phòng thủ; sát thương không bao giờ xuống dưới MIN_DAMAGE. */
    public static double afterDefense(double raw, double defense) {
        return Math.max(MIN_DAMAGE, raw - defense);
    }

    /** Sát thương người chơi thực nhận: giảm theo chỉ số giảm sát thương, rồi trừ phòng thủ. */
    public static double damageTaken(Hero hero, double raw) {
        return afterDefense(raw * hero.damageTakenMultiplier(), hero.defense());
    }
}
