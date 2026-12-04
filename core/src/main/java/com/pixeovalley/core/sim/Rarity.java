package com.pixeovalley.core.sim;

import java.util.Random;

/** Độ hiếm của vật phẩm: nhân chỉ số và quyết định xác suất rơi. */
public enum Rarity {
    COMMON(1.0, 60),
    UNCOMMON(1.2, 25),
    RARE(1.45, 10),
    EPIC(1.75, 4),
    LEGENDARY(2.1, 1);

    private final double multiplier;
    private final int weight;

    Rarity(double multiplier, int weight) {
        this.multiplier = multiplier;
        this.weight = weight;
    }

    public double multiplier() {
        return multiplier;
    }

    public static Rarity roll(Random rng) {
        int total = 0;
        for (Rarity r : values()) {
            total += r.weight;
        }
        int roll = rng.nextInt(total);
        for (Rarity r : values()) {
            roll -= r.weight;
            if (roll < 0) {
                return r;
            }
        }
        return COMMON;
    }
}
