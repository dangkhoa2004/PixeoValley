package com.pixeovalley.core.sim;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Mã hóa {@link Vault} thành các cặp key-value chuỗi (để lưu vào Preferences) và giải mã ngược lại.
 * Giải mã bỏ qua giá trị hỏng thay vì ném lỗi, để một trường hỏng không làm mất cả kho.
 */
public final class VaultCodec {

    public static final String GOLD = "gold";
    public static final String MATERIALS = "materials";
    public static final String BAG = "bag";
    public static final String LOADOUT = "loadout";
    /** Mọi khóa đang dùng. Khóa của bản cũ (mở khóa, đồ cất, thống kê lượt, thử thách) được bỏ qua khi đọc. */
    public static final List<String> KEYS = List.of(GOLD, MATERIALS, BAG, LOADOUT);

    private VaultCodec() {
    }

    public static Map<String, String> encode(Vault vault) {
        Map<String, String> out = new LinkedHashMap<>();
        out.put(GOLD, Long.toString(vault.gold()));
        out.put(MATERIALS, joinCounts(vault.materials()));
        out.put(BAG, encodeBag(vault.bag()));
        out.put(LOADOUT, encodeLoadout(vault.loadout()));
        return out;
    }

    /** Khôi phục kho từ dữ liệu đã lưu; giá trị thiếu hoặc hỏng được thay bằng mặc định. */
    public static Vault decode(Map<String, String> data) {
        Vault vault = new Vault();
        vault.restore(parseLong(data.get(GOLD), 0), parseCounts(data.get(MATERIALS)));
        vault.restoreBag(parseBag(data.get(BAG)));
        vault.restoreLoadout(parseLoadout(data.get(LOADOUT)));
        return vault;
    }

    /** Mỗi ô đang mặc: SLOT:id|độ hiếm|cấp rèn|ngọc; các ô cách nhau bằng dấu ';'. */
    private static String encodeLoadout(Map<EquipSlot, OwnedItem> items) {
        StringBuilder sb = new StringBuilder();
        items.forEach((slot, item) -> {
            if (sb.length() > 0) {
                sb.append(';');
            }
            sb.append(slot.name()).append(':').append(encodeEntry(item));
        });
        return sb.toString();
    }

    private static Map<EquipSlot, OwnedItem> parseLoadout(String raw) {
        Map<EquipSlot, OwnedItem> items = new java.util.EnumMap<>(EquipSlot.class);
        if (raw == null || raw.isBlank()) {
            return items;
        }
        for (String entry : raw.split(";")) {
            int colon = entry.indexOf(':');
            if (colon <= 0) {
                continue;
            }
            try {
                EquipSlot slot = EquipSlot.valueOf(entry.substring(0, colon));
                OwnedItem item = parseEntry(entry.substring(colon + 1));
                if (item != null) {
                    items.put(slot, item);
                }
            } catch (IllegalArgumentException e) {
                // Bỏ qua ô hỏng, giữ phần còn lại.
            }
        }
        return items;
    }

    /** Mỗi trang bị: id|độ hiếm|cấp rèn|ngọc1+ngọc2; các trang bị cách nhau bằng dấu ';'. */
    private static String encodeBag(List<OwnedItem> items) {
        StringBuilder sb = new StringBuilder();
        for (OwnedItem item : items) {
            if (sb.length() > 0) {
                sb.append(';');
            }
            sb.append(encodeEntry(item));
        }
        return sb.toString();
    }

    /** id|độ hiếm|cấp rèn|ngọc1+ngọc2|nguồn:id:chỉ số:giá trị,... (phần cuối vắng với dữ liệu cũ). */
    private static String encodeEntry(OwnedItem item) {
        StringBuilder extras = new StringBuilder();
        for (OwnedItem.Bonus bonus : item.extras()) {
            if (extras.length() > 0) {
                extras.append(',');
            }
            extras.append(bonus.kind().name()).append(':').append(bonus.source()).append(':')
                    .append(bonus.stat().name()).append(':').append(bonus.value());
        }
        return item.itemId() + "|" + item.rarity().name() + "|" + item.enhance() + "|" + String.join("+", item.gems())
                + "|" + extras;
    }

    private static List<OwnedItem> parseBag(String raw) {
        List<OwnedItem> items = new java.util.ArrayList<>();
        if (raw == null || raw.isBlank()) {
            return items;
        }
        for (String entry : raw.split(";")) {
            OwnedItem item = parseEntry(entry);
            if (item != null) {
                items.add(item);
            }
        }
        return items;
    }

    /** Một trang bị đã mã hóa, hoặc null nếu hỏng. */
    private static OwnedItem parseEntry(String entry) {
        String[] parts = entry.split("\\|", -1);
        if ((parts.length != 4 && parts.length != 5) || parts[0].isBlank()) {
            return null;
        }
        try {
            List<String> gems = parts[3].isEmpty() ? List.of() : List.of(parts[3].split("\\+"));
            List<OwnedItem.Bonus> extras = new java.util.ArrayList<>();
            if (parts.length == 5 && !parts[4].isEmpty()) {
                for (String raw : parts[4].split(",")) {
                    extras.add(parseBonus(raw));
                }
            }
            return new OwnedItem(parts[0], Rarity.valueOf(parts[1]), (int) parseLong(parts[2], 0), gems, extras);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /** Một dòng chỉ số thêm dạng nguồn:id:chỉ số:giá trị. Sai định dạng ném IllegalArgumentException. */
    private static OwnedItem.Bonus parseBonus(String raw) {
        String[] f = raw.split(":", -1);
        if (f.length != 4) {
            throw new IllegalArgumentException("Dòng chỉ số thêm hỏng: " + raw);
        }
        return new OwnedItem.Bonus(OwnedItem.Kind.valueOf(f[0]), f[1], Stat.valueOf(f[2]), Double.parseDouble(f[3]));
    }

    private static String joinCounts(Map<String, Integer> counts) {
        StringBuilder sb = new StringBuilder();
        counts.forEach((id, count) -> {
            if (sb.length() > 0) {
                sb.append(',');
            }
            sb.append(id).append(':').append(count);
        });
        return sb.toString();
    }

    private static Map<String, Integer> parseCounts(String raw) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        if (raw == null || raw.isBlank()) {
            return counts;
        }
        for (String pair : raw.split(",")) {
            int colon = pair.indexOf(':');
            if (colon <= 0) {
                continue;
            }
            int count = (int) parseLong(pair.substring(colon + 1), 0);
            if (count > 0) {
                counts.put(pair.substring(0, colon), count);
            }
        }
        return counts;
    }

    private static long parseLong(String raw, long fallback) {
        if (raw == null) {
            return fallback;
        }
        try {
            return Long.parseLong(raw.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
