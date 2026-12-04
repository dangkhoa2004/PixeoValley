package com.pixeovalley.core.sim;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Kho vĩnh viễn của người chơi: vàng, nguyên liệu, túi đồ và trang bị đang mặc. Thuần Java; việc lưu xuống đĩa
 * do lớp persistence đảm nhiệm qua {@link VaultCodec}.
 */
public final class Vault {

    /** Số trang bị tối đa trong túi; đồ rơi khi túi đầy được bán ngay lấy vàng. */
    public static final int BAG_CAPACITY = 20;

    /** Túi đồ: trang bị đã chế tạo, chờ rèn, ép ngọc hoặc trang bị. */
    private final List<OwnedItem> bag = new ArrayList<>();
    private final Map<String, Integer> materials = new LinkedHashMap<>();
    /** Trang bị đang mặc, mỗi ô tối đa một món. Món ở đây không nằm trong túi. */
    private final Map<EquipSlot, OwnedItem> loadout = new EnumMap<>(EquipSlot.class);
    private long gold;

    public long gold() {
        return gold;
    }

    public Map<String, Integer> materials() {
        return Map.copyOf(materials);
    }

    /** Cộng vàng từ phần thưởng nhiệm vụ. Số âm bị bỏ qua. */
    public void addGold(long amount) {
        gold += Math.max(0, amount);
    }

    /** Túi còn chỗ cho thêm trang bị không. */
    public boolean bagHasRoom() {
        return bag.size() < BAG_CAPACITY;
    }

    /** Túi đồ hiện có (bản sao, chỉ đọc). */
    public List<OwnedItem> bag() {
        return List.copyOf(bag);
    }

    /** Trang bị thứ {@code index} trong túi, hoặc rỗng nếu chỉ số không hợp lệ. */
    public Optional<OwnedItem> bagItem(int index) {
        return index >= 0 && index < bag.size() ? Optional.of(bag.get(index)) : Optional.empty();
    }

    /** Trang bị đang mặc, theo ô (bản sao, chỉ đọc). */
    public Map<EquipSlot, OwnedItem> loadout() {
        return Collections.unmodifiableMap(new EnumMap<>(loadout));
    }

    /** Trang bị đang mặc ở ô {@code slot}, hoặc rỗng. */
    public Optional<OwnedItem> loadoutItem(EquipSlot slot) {
        return Optional.ofNullable(loadout.get(slot));
    }

    /**
     * Mặc trang bị thứ {@code index} trong túi vào ô {@code slot}. Món đang mặc ở ô đó (nếu có) quay về túi.
     * Trả về false nếu chỉ số không hợp lệ. Người gọi chịu trách nhiệm để {@code slot} khớp với loại trang bị.
     */
    public boolean equipFromBag(int index, EquipSlot slot) {
        if (index < 0 || index >= bag.size()) {
            return false;
        }
        OwnedItem item = bag.remove(index);
        OwnedItem previous = loadout.put(slot, item);
        if (previous != null) {
            bag.add(previous);
        }
        return true;
    }

    /** Tháo trang bị ở ô {@code slot} về túi. Trả về false nếu ô trống. */
    public boolean unequipToBag(EquipSlot slot) {
        OwnedItem item = loadout.remove(slot);
        if (item == null) {
            return false;
        }
        bag.add(item);
        return true;
    }

    /**
     * Dựng trang bị có chỉ số từ một món trong túi, giữ độ hiếm và cấp rèn. Trả về null nếu định nghĩa
     * không tồn tại hoặc là vật phẩm tiêu hao.
     */
    public static ItemInstance instantiate(OwnedItem item, ItemDef def) {
        if (def == null || def.isConsumable()) {
            return null;
        }
        ItemInstance inst = ItemInstance.of(def, item.rarity());
        for (int i = 0; i < item.enhance(); i++) {
            inst = inst.enhanced();
        }
        if (item.extras().isEmpty()) {
            return inst;
        }
        // Dòng ngọc, chạm khắc và cổ ngữ cộng thẳng vào chỉ số sau khi rèn, không nhân theo độ hiếm.
        EnumMap<Stat, Double> merged = new EnumMap<>(Stat.class);
        merged.putAll(inst.stats());
        for (OwnedItem.Bonus bonus : item.extras()) {
            merged.merge(bonus.stat(), bonus.value(), Double::sum);
        }
        return new ItemInstance(def, inst.rarity(), merged, inst.enhance());
    }

    /** Dùng cho lớp mã hóa để khôi phục trang bị đang mặc. */
    void restoreLoadout(Map<EquipSlot, OwnedItem> items) {
        loadout.clear();
        loadout.putAll(items);
    }

    public void addToBag(OwnedItem item) {
        bag.add(item);
    }

    /** Bỏ trang bị thứ {@code index} khỏi túi (dùng khi giải trừ). Trả về món đã bỏ, hoặc rỗng nếu không hợp lệ. */
    public Optional<OwnedItem> removeBagItem(int index) {
        return index >= 0 && index < bag.size() ? Optional.of(bag.remove(index)) : Optional.empty();
    }

    /** Cộng nguyên liệu vào kho (phần thu hồi, sản phẩm giả kim). Số không dương bị bỏ qua. */
    public void addMaterials(Map<String, Integer> gained) {
        gained.forEach((id, n) -> {
            if (n > 0) {
                materials.merge(id, n, Integer::sum);
            }
        });
    }

    /** Thay trang bị ở vị trí {@code index} (dùng khi rèn hoặc ép ngọc). Bỏ qua nếu chỉ số không hợp lệ. */
    public void replaceBagItem(int index, OwnedItem item) {
        if (index >= 0 && index < bag.size()) {
            bag.set(index, item);
        }
    }

    /** Có đủ toàn bộ nguyên liệu không. */
    public boolean hasMaterials(Map<String, Integer> needed) {
        return needed.entrySet().stream().allMatch(e -> materials.getOrDefault(e.getKey(), 0) >= e.getValue());
    }

    /**
     * Trừ nguyên liệu và vàng cùng lúc. Trả về false và không trừ gì nếu thiếu bất kỳ thứ nào.
     */
    public boolean spend(Map<String, Integer> needed, long goldCost) {
        if (gold < goldCost || !hasMaterials(needed)) {
            return false;
        }
        gold -= goldCost;
        needed.forEach((id, n) -> {
            int left = materials.getOrDefault(id, 0) - n;
            if (left > 0) {
                materials.put(id, left);
            } else {
                materials.remove(id);
            }
        });
        return true;
    }

    /** Dùng cho lớp mã hóa để khôi phục túi đồ đã lưu. */
    void restoreBag(List<OwnedItem> items) {
        bag.clear();
        bag.addAll(items);
    }

    /** Dùng cho lớp mã hóa để khôi phục vàng và nguyên liệu đã lưu. */
    void restore(long gold, Map<String, Integer> materials) {
        this.gold = Math.max(0, gold);
        this.materials.clear();
        materials.forEach((id, count) -> {
            if (count > 0) {
                this.materials.put(id, count);
            }
        });
    }
}
