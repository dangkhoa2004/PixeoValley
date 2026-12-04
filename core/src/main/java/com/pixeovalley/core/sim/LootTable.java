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
 *   <li>Bình máu: rơi với xác suất {@code potionChance}, chọn theo {@code weight} trong mục consumables.</li>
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
    public record Rules(double materialChance, double equipmentChance, double potionChance, double expPerChanceStep,
                       double maxChanceMultiplier, List<MaterialDrop> materials) {
        public Rules {
            materials = List.copyOf(materials);
            if (expPerChanceStep <= 0 || maxChanceMultiplier < 1) {
                throw new IllegalArgumentException("expPerChanceStep phải > 0 và maxChanceMultiplier >= 1");
            }
        }
    }

    /** Đồ rơi của một con quái: nguyên liệu (id, số lượng) và các món vào túi (trang bị, bình máu). */
    public record Drop(Map<String, Integer> materials, List<OwnedItem> items) {
        public static final Drop NONE = new Drop(Map.of(), List.of());

        public Drop {
            materials = Map.copyOf(materials);
            items = List.copyOf(items);
        }

        public boolean isEmpty() {
            return materials.isEmpty() && items.isEmpty();
        }
    }

    private final Rules rules;
    private final List<ItemDef> equipmentPool = new ArrayList<>();
    private final Map<String, ItemDef> itemsById = new HashMap<>();
    private final List<ItemDef> potionPool = new ArrayList<>();
    private final int potionWeight;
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
        int potions = 0;
        for (ItemDef def : items) {
            itemsById.put(def.id(), def);
            if (def.slot() != null && def.weight() > 0) {
                equipmentPool.add(def);
                total += def.weight();
            } else if (def.isConsumable() && def.heal() > 0 && def.weight() > 0) {
                potionPool.add(def);
                potions += def.weight();
            }
        }
        this.equipmentWeight = total;
        this.potionWeight = potions;
        this.materialWeight = rules.materials().stream().mapToInt(MaterialDrop::weight).sum();
        this.minMonsterExp = Math.max(0, monsterExpMin);
    }

    /** Giá bán ngay của một trang bị rơi ra (dùng khi túi đầy), cùng công thức với {@link ItemInstance#sellValue()}. */
    public int sellValue(OwnedItem item) {
        ItemDef def = itemsById.get(item.itemId());
        return def == null ? 0 : ItemInstance.of(def, item.rarity()).sellValue();
    }

    /** Định nghĩa vật phẩm theo id (mọi loại), hoặc null. */
    public ItemDef item(String id) {
        return itemsById.get(id);
    }

    /** Hệ số nhân xác suất rơi của một loại quái, trong [1, maxChanceMultiplier]. */
    public double chanceMultiplier(MonsterDef monster) {
        double steps = Math.max(0, monster.exp() - minMonsterExp) / rules.expPerChanceStep();
        return Math.min(rules.maxChanceMultiplier(), 1 + steps);
    }

    /** Tung đồ rơi khi hạ {@code monster}, không có hiệu ứng nghề. */
    public Drop roll(MonsterDef monster, Random rng) {
        return roll(monster, rng, CharacterRules.Effects.NONE);
    }

    /** Tung đồ rơi khi hạ {@code monster}, có hiệu ứng nghề (Thợ Săn, Khai Khoáng). */
    public Drop roll(MonsterDef monster, Random rng, CharacterRules.Effects bonus) {
        double mul = chanceMultiplier(monster);
        double itemMul = mul * (1 + bonus.itemDropBonus());
        Map<String, Integer> materials = new LinkedHashMap<>();
        if (materialWeight > 0 && rng.nextDouble() < rules.materialChance() * mul * (1 + bonus.materialDropBonus())) {
            MaterialDrop pick = pickMaterial(rng);
            int count = pick.min() + rng.nextInt(pick.max() - pick.min() + 1) + bonus.materialExtra();
            materials.put(pick.id(), count);
        }
        List<OwnedItem> items = new ArrayList<>();
        if (equipmentWeight > 0 && rng.nextDouble() < rules.equipmentChance() * itemMul) {
            items.add(OwnedItem.of(pick(equipmentPool, equipmentWeight, rng).id(), Rarity.roll(rng)));
        }
        if (potionWeight > 0 && rng.nextDouble() < rules.potionChance() * itemMul) {
            items.add(OwnedItem.of(pick(potionPool, potionWeight, rng).id(), Rarity.COMMON));
        }
        return materials.isEmpty() && items.isEmpty() ? Drop.NONE : new Drop(materials, items);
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

    /** Chọn một vật phẩm trong {@code pool} theo {@code weight} của nó. */
    private static ItemDef pick(List<ItemDef> pool, int totalWeight, Random rng) {
        int roll = rng.nextInt(totalWeight);
        for (ItemDef def : pool) {
            roll -= def.weight();
            if (roll < 0) {
                return def;
            }
        }
        return pool.get(pool.size() - 1);
    }
}
