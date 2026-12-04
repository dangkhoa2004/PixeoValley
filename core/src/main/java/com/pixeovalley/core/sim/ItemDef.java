package com.pixeovalley.core.sim;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

/**
 * Định nghĩa một vật phẩm từ items.json. Trang bị có {@code slot} và chỉ số; tiêu hao có {@code slot == null}
 * và {@code heal} lớn hơn 0.
 */
public record ItemDef(
        String id,
        String name,
        EquipSlot slot,
        String icon,
        Map<Stat, Double> stats,
        double heal,
        int weight) {

    public ItemDef {
        EnumMap<Stat, Double> copy = new EnumMap<>(Stat.class);
        copy.putAll(stats);
        stats = Collections.unmodifiableMap(copy);
    }

    public boolean isConsumable() {
        return slot == null;
    }
}
