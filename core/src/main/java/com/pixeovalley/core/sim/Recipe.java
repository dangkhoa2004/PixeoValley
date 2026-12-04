package com.pixeovalley.core.sim;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Công thức rèn trang bị mới từ nguyên liệu (nạp từ recipes.json).
 *
 * @param outputId id trang bị được tạo ra (định nghĩa trong items.json)
 * @param rarity   độ hiếm của trang bị tạo ra
 * @param inputs   nguyên liệu cần: id -> số lượng
 * @param gold     vàng cần thêm
 */
public record Recipe(String id, String name, String outputId, Rarity rarity, Map<String, Integer> inputs,
                     int gold) {

    public Recipe {
        inputs = Collections.unmodifiableMap(new LinkedHashMap<>(inputs));
        if (gold < 0) {
            throw new IllegalArgumentException("Vàng của công thức không được âm: " + id);
        }
        for (Map.Entry<String, Integer> e : inputs.entrySet()) {
            if (e.getValue() <= 0) {
                throw new IllegalArgumentException("Số lượng nguyên liệu phải dương: " + id + "/" + e.getKey());
            }
        }
    }
}
