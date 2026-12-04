package com.pixeovalley.core.sim;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Trang bị trong túi đồ của kho: id vật phẩm, độ hiếm, cấp rèn, ngọc đã ép và các dòng chỉ số thêm
 * (chạm khắc, cổ ngữ). Đối tượng bất biến.
 *
 * @param gems   id nguyên liệu dùng làm ngọc, tối đa theo {@link Forge.Config#maxSockets()}
 * @param extras dòng chỉ số thêm: mỗi ngọc một dòng {@link Kind#GEM}; mỗi loại chạm khắc và cổ ngữ tối đa một dòng
 */
public record OwnedItem(String itemId, Rarity rarity, int enhance, List<String> gems, List<Bonus> extras) {

    /** Nguồn của một dòng chỉ số thêm. */
    public enum Kind { GEM, ENGRAVING, RUNE }

    /**
     * Một dòng chỉ số thêm.
     *
     * @param source id nguyên liệu (ngọc) hoặc cổ ngữ; với chạm khắc là tên chỉ số
     */
    public record Bonus(Kind kind, String source, Stat stat, double value) {

        public Bonus {
            Objects.requireNonNull(kind, "kind");
            Objects.requireNonNull(stat, "stat");
        }
    }

    public OwnedItem {
        gems = List.copyOf(gems);
        extras = List.copyOf(extras);
        enhance = Math.max(0, enhance);
    }

    /** Dạng cũ không có dòng chỉ số thêm. */
    public OwnedItem(String itemId, Rarity rarity, int enhance, List<String> gems) {
        this(itemId, rarity, enhance, gems, List.of());
    }

    /** Vật phẩm mới chế tạo: cấp rèn 0, chưa có ngọc và dòng thêm. */
    public static OwnedItem of(String itemId, Rarity rarity) {
        return new OwnedItem(itemId, rarity, 0, List.of(), List.of());
    }

    public OwnedItem withEnhance(int level) {
        return new OwnedItem(itemId, rarity, level, gems, extras);
    }

    /** Ép thêm một ngọc: ghi nguyên liệu và dòng chỉ số tương ứng. */
    public OwnedItem withGem(String materialId, Stat stat, double value) {
        List<String> nextGems = new ArrayList<>(gems);
        nextGems.add(materialId);
        List<Bonus> next = new ArrayList<>(extras);
        next.add(new Bonus(Kind.GEM, materialId, stat, value));
        return new OwnedItem(itemId, rarity, enhance, nextGems, next);
    }

    /**
     * Thêm hoặc thay dòng chỉ số của loại {@link Kind#ENGRAVING} hoặc {@link Kind#RUNE}. Dòng cũ cùng loại bị bỏ.
     *
     * @throws IllegalArgumentException nếu loại là {@link Kind#GEM} (ngọc dùng {@link #withGem})
     */
    public OwnedItem withExtra(Bonus bonus) {
        if (bonus.kind() == Kind.GEM) {
            throw new IllegalArgumentException("Ngọc phải ép bằng withGem");
        }
        List<Bonus> next = new ArrayList<>();
        for (Bonus b : extras) {
            if (b.kind() != bonus.kind()) {
                next.add(b);
            }
        }
        next.add(bonus);
        return new OwnedItem(itemId, rarity, enhance, gems, next);
    }

    /** Dòng chỉ số thêm loại {@code kind} (chạm khắc hoặc cổ ngữ), nếu có. */
    public Optional<Bonus> extra(Kind kind) {
        return extras.stream().filter(b -> b.kind() == kind).findFirst();
    }
}
