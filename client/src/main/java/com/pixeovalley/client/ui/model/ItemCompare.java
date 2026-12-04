package com.pixeovalley.client.ui.model;

import com.pixeovalley.core.sim.ItemInstance;
import com.pixeovalley.core.sim.Rarity;
import com.pixeovalley.core.sim.Stat;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * So sánh hai trang bị cùng ô: chỉ số của đồ đang mặc và đồ đang rê chuột. Thuần Java, không phụ thuộc libGDX.
 *
 * <p>Cách hiển thị theo quy ước của {@link Stat}: chỉ số "_PERCENT" là phần trăm nguyên; CRIT_CHANCE,
 * CRIT_DAMAGE và LIFE_STEAL lưu dạng phân số (0.1 là 10%).
 */
public final class ItemCompare {

    /** Một dòng so sánh: chỉ số, giá trị của đồ đang mặc và của đồ mới (0 nếu không có). */
    public record Line(Stat stat, double current, double candidate) {

        public double delta() {
            return candidate - current;
        }
    }

    private ItemCompare() {
    }

    /** Các dòng so sánh, sắp theo thứ tự khai báo của {@link Stat}. Đồ null coi như không có chỉ số. */
    public static List<Line> compare(ItemInstance equipped, ItemInstance candidate) {
        Set<Stat> stats = EnumSet.noneOf(Stat.class);
        if (equipped != null) {
            stats.addAll(equipped.stats().keySet());
        }
        if (candidate != null) {
            stats.addAll(candidate.stats().keySet());
        }
        List<Line> lines = new ArrayList<>();
        for (Stat stat : stats) {
            double current = equipped == null ? 0 : equipped.stats().getOrDefault(stat, 0.0);
            double next = candidate == null ? 0 : candidate.stats().getOrDefault(stat, 0.0);
            lines.add(new Line(stat, current, next));
        }
        return lines;
    }

    public static String label(Stat stat) {
        return switch (stat) {
            case ATTACK, ATTACK_PERCENT -> "Tấn công";
            case ATTACK_SPEED_PERCENT -> "Tốc độ đánh";
            case ATTACK_RANGE -> "Tầm đánh";
            case MAX_HP, MAX_HP_PERCENT -> "Máu tối đa";
            case HP_REGEN -> "Hồi máu/giây";
            case CRIT_CHANCE -> "Tỉ lệ chí mạng";
            case CRIT_DAMAGE -> "Sát thương chí mạng";
            case LIFE_STEAL -> "Hút máu";
            case MOVE_SPEED_PERCENT -> "Tốc độ di chuyển";
            case DEFENSE -> "Phòng thủ";
            case DAMAGE_REDUCTION_PERCENT -> "Giảm sát thương";
            case EXP_PERCENT -> "EXP";
            case GOLD_PERCENT -> "Vàng";
        };
    }

    /** Giá trị đã đổi sang cách hiển thị của người chơi (có dấu %). */
    public static String format(Stat stat, double value) {
        return switch (stat) {
            case CRIT_CHANCE, CRIT_DAMAGE, LIFE_STEAL -> String.format(Locale.ROOT, "%.1f%%", value * 100);
            case ATTACK_PERCENT, ATTACK_SPEED_PERCENT, MAX_HP_PERCENT, MOVE_SPEED_PERCENT,
                 DAMAGE_REDUCTION_PERCENT, EXP_PERCENT, GOLD_PERCENT ->
                    String.format(Locale.ROOT, "%.0f%%", value);
            default -> String.format(Locale.ROOT, "%.1f", value);
        };
    }

    /** Chênh lệch có dấu, ví dụ "+3.5" hoặc "-2%". */
    public static String signedDelta(Stat stat, double delta) {
        String text = format(stat, Math.abs(delta));
        return (delta >= 0 ? "+" : "-") + text;
    }

    /** Màu gợi ý của một dòng tooltip; lớp hiển thị đổi thành màu thật. */
    public enum Hue { TITLE, NORMAL, GOOD, BAD, MUTED }

    /** Một dòng tooltip: nội dung và màu gợi ý. */
    public record TipLine(String text, Hue hue) {
    }

    /**
     * Nội dung tooltip của {@code item}. Nếu {@code equipped} không null (đang rê chuột vào đồ trên đất),
     * mỗi chỉ số kèm chênh lệch so với đồ đang mặc: tăng màu tốt, giảm màu xấu.
     */
    public static List<TipLine> tooltip(ItemInstance item, ItemInstance equipped) {
        List<TipLine> lines = new ArrayList<>();
        String title = item.def().name() + (item.enhance() > 0 ? " +" + item.enhance() : "");
        lines.add(new TipLine(title, Hue.TITLE));
        lines.add(new TipLine("Độ hiếm: " + rarityLabel(item), Hue.MUTED));
        for (Line line : compare(equipped, item)) {
            if (line.current() == 0 && line.candidate() == 0) {
                continue;
            }
            if (equipped == null) {
                lines.add(new TipLine(label(line.stat()) + ": " + format(line.stat(), line.candidate()), Hue.NORMAL));
                continue;
            }
            double delta = line.delta();
            Hue hue = delta > 0 ? Hue.GOOD : (delta < 0 ? Hue.BAD : Hue.NORMAL);
            String change = Math.abs(delta) < 1e-9 ? "" : " (" + signedDelta(line.stat(), delta) + ")";
            lines.add(new TipLine(label(line.stat()) + ": " + format(line.stat(), line.candidate()) + change, hue));
        }
        if (equipped != null) {
            lines.add(new TipLine("Đang mặc: " + equipped.def().name()
                    + (equipped.enhance() > 0 ? " +" + equipped.enhance() : ""), Hue.MUTED));
        }
        return lines;
    }

    public static String rarityLabel(ItemInstance item) {
        return rarityLabel(item.rarity());
    }

    public static String rarityLabel(Rarity rarity) {
        return switch (rarity) {
            case COMMON -> "Thường";
            case UNCOMMON -> "Không thường";
            case RARE -> "Hiếm";
            case EPIC -> "Sử thi";
            case LEGENDARY -> "Huyền thoại";
        };
    }
}
