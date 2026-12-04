package com.pixeovalley.core.sim;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

/**
 * Một trang bị cụ thể: đã roll độ hiếm và có cấp cường hóa. Chỉ số = chỉ số gốc x độ hiếm x (1 + ENHANCE_STEP x cấp).
 */
public record ItemInstance(ItemDef def, Rarity rarity, Map<Stat, Double> stats, int enhance) {

    /** Mỗi cấp cường hóa tăng 15% chỉ số gốc. */
    public static final double ENHANCE_STEP = 0.15;

    public ItemInstance {
        EnumMap<Stat, Double> copy = new EnumMap<>(Stat.class);
        copy.putAll(stats);
        stats = Collections.unmodifiableMap(copy);
        if (enhance < 0) {
            throw new IllegalArgumentException("Cấp cường hóa không được âm");
        }
    }

    public ItemInstance(ItemDef def, Rarity rarity, Map<Stat, Double> stats) {
        this(def, rarity, stats, 0);
    }

    public static ItemInstance of(ItemDef def, Rarity rarity) {
        return build(def, rarity, 0);
    }

    private static ItemInstance build(ItemDef def, Rarity rarity, int enhance) {
        double factor = rarity.multiplier() * (1 + ENHANCE_STEP * enhance);
        EnumMap<Stat, Double> scaled = new EnumMap<>(Stat.class);
        def.stats().forEach((stat, value) -> scaled.put(stat, value * factor));
        return new ItemInstance(def, rarity, scaled, enhance);
    }

    /** Bản sao được cường hóa thêm một cấp. */
    public ItemInstance enhanced() {
        return build(def, rarity, enhance + 1);
    }

    /** Điểm dùng để so sánh hai trang bị cùng ô. */
    public double score() {
        double total = 0;
        for (Map.Entry<Stat, Double> e : stats.entrySet()) {
            total += e.getValue() * e.getKey().scoreWeight();
        }
        return total;
    }

    /** Giá bán khi trang bị không dùng được nữa (đổi ra vàng); trang bị cường hóa đáng giá hơn. */
    public int sellValue() {
        return 6 + rarity.ordinal() * 10 + enhance * 8;
    }
}
