package com.pixeovalley.core.sim;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Đồ rơi khi hạ quái ở thế giới chính, theo assets/data/loot.json. Thuần Java.
 *
 * <ul>
 *   <li>Nguyên liệu: rơi với xác suất {@code materialChance}, chọn theo trọng số và số lượng trong khoảng.</li>
 *   <li>Trang bị: rơi với xác suất {@code equipmentChance}, chọn theo {@code weight} trong items.json (0 là chỉ
 *       rèn ra được, không rơi); độ hiếm chọn theo trọng số của {@link Rarity}.</li>
 *   <li>Quái càng nhiều EXP thì cả hai xác suất càng cao: mỗi {@code expPerChanceStep} EXP trên quái yếu nhất
 *       cộng thêm một lần xác suất gốc, tối đa {@code maxChanceMultiplier} lần.</li>
 * </ul>
 */
public final class LootTable {

    /** Một loại nguyên liệu có thể rơi: trọng số và số lượng [min, max]. */
    public record MaterialDrop(String id, int weight, int min, int max) {
        public MaterialDrop {
            if (weight <= 0 || min < 1 || max < min) {
                throw new IllegalArgumentException("Nguyên liệu rơi không hợp lệ: " + id);
            }
        }
    }

    /** Luật rơi đồ, nạp từ loot.json. */
    public record Rules(double materialChance, double equipmentChance, double expPerChanceStep,
                       double maxChanceMultiplier, List<MaterialDrop> materials) {
        public Rules {
            materials = List.copyOf(materials);
            if (expPerChanceStep <= 0 || maxChanceMultiplier < 1) {
                throw new IllegalArgumentException("expPerChanceStep phải > 0 và maxChanceMultiplier >= 1");
            }
        }
    }

    /** Đồ rơi của một con quái: nguyên liệu (id, số lượng) và trang bị mới. */
    public record Drop(Map<String, Integer> materials, List<OwnedItem> equipment) {
        public static final Drop NONE = new Drop(Map.of(), List.of());

        public Drop {
            materials = Map.copyOf(materials);
            equipment = List.copyOf(equipment);
        }

        public boolean isEmpty() {
            return materials.isEmpty() && equipment.isEmpty();
        }
    }

    private final Rules rules;
    private final List<ItemDef> equipmentPool = new ArrayList<>();
    private final Map<String, ItemDef> equipmentById = new HashMap<>();
    private final int equipmentWeight;
    private final int materialWeight;
    private final int minMonsterExp;

    /**
     * @param items        mọi vật phẩm; trang bị có {@code weight > 0} được đưa vào bể rơi
     * @param monsterExpMin EXP của loại quái yếu nhất, làm mốc tính độ khó
     */
    public LootTable(Rules rules, List<ItemDef> items, int monsterExpMin) {
        this.rules = rules;
        int total = 0;
        for (ItemDef def : items) {
            if (def.slot() != null) {
                equipmentById.put(def.id(), def);
            }
            if (def.slot() != null && def.weight() > 0) {
                equipmentPool.add(def);
                total += def.weight();
            }
        }
        this.equipmentWeight = total;
        this.materialWeight = rules.materials().stream().mapToInt(MaterialDrop::weight).sum();
        this.minMonsterExp = Math.max(0, monsterExpMin);
    }

    /** Giá bán ngay của một trang bị rơi ra (dùng khi túi đầy), cùng công thức với {@link ItemInstance#sellValue()}. */
    public int sellValue(OwnedItem item) {
        ItemDef def = equipmentById.get(item.itemId());
        return def == null ? 0 : ItemInstance.of(def, item.rarity()).sellValue();
    }

    /** Hệ số nhân xác suất rơi của một loại quái, trong [1, maxChanceMultiplier]. */
    public double chanceMultiplier(MonsterDef monster) {
        double steps = Math.max(0, monster.exp() - minMonsterExp) / rules.expPerChanceStep();
        return Math.min(rules.maxChanceMultiplier(), 1 + steps);
    }

    /** Tung đồ rơi khi hạ {@code monster}. */
    public Drop roll(MonsterDef monster, Random rng) {
        double mul = chanceMultiplier(monster);
        Map<String, Integer> materials = new LinkedHashMap<>();
        if (materialWeight > 0 && rng.nextDouble() < rules.materialChance() * mul) {
            MaterialDrop pick = pickMaterial(rng);
            int count = pick.min() + rng.nextInt(pick.max() - pick.min() + 1);
            materials.put(pick.id(), count);
        }
        List<OwnedItem> equipment = new ArrayList<>();
        if (equipmentWeight > 0 && rng.nextDouble() < rules.equipmentChance() * mul) {
            equipment.add(OwnedItem.of(pickEquipment(rng).id(), Rarity.roll(rng)));
        }
        return materials.isEmpty() && equipment.isEmpty() ? Drop.NONE : new Drop(materials, equipment);
    }

    private MaterialDrop pickMaterial(Random rng) {
        int roll = rng.nextInt(materialWeight);
        for (MaterialDrop m : rules.materials()) {
            roll -= m.weight();
            if (roll < 0) {
                return m;
            }
        }
        return rules.materials().get(rules.materials().size() - 1);
    }

    private ItemDef pickEquipment(Random rng) {
        int roll = rng.nextInt(equipmentWeight);
        for (ItemDef def : equipmentPool) {
            roll -= def.weight();
            if (roll < 0) {
                return def;
            }
        }
        return equipmentPool.get(equipmentPool.size() - 1);
    }
}
