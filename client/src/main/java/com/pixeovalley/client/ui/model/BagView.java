package com.pixeovalley.client.ui.model;

import com.pixeovalley.core.sim.ItemDef;
import com.pixeovalley.core.sim.OwnedItem;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Logic thuần của Túi đồ: lọc theo tab, di chuyển con trỏ trong lưới và cuộn theo hàng. Không phụ thuộc libGDX,
 * nên kiểm thử được bằng JUnit. Lưới hiển thị {@link #COLS} x {@link #ROWS} ô; {@link #CAPACITY} là sức chứa danh
 * hiển thị trên đầu bảng, lấy từ {@code Vault.BAG_CAPACITY} (đồ rơi khi túi đầy được bán ngay).
 */
public final class BagView {

    public static final int COLS = 4;
    public static final int ROWS = 5;
    public static final int CAPACITY = com.pixeovalley.core.sim.Vault.BAG_CAPACITY;

    /** Tab lọc danh mục, theo thứ tự hiển thị. */
    public enum Tab {
        ALL("Tất cả"), EQUIP("Trang bị"), CONSUMABLE("Tiêu hao");

        public final String label;

        Tab(String label) {
            this.label = label;
        }
    }

    private BagView() {
    }

    /**
     * Chỉ số trong túi (không phải vị trí hiển thị) của các món thuộc {@code tab}, giữ nguyên thứ tự túi.
     * Món không tìm thấy định nghĩa được coi là trang bị, vì chỉ vật phẩm tiêu hao mới có {@code isConsumable()}.
     */
    public static List<Integer> visibleIndices(List<OwnedItem> bag, Map<String, ItemDef> defs, Tab tab) {
        List<Integer> out = new ArrayList<>();
        for (int i = 0; i < bag.size(); i++) {
            ItemDef def = defs.get(bag.get(i).itemId());
            boolean consumable = def != null && def.isConsumable();
            boolean keep = switch (tab) {
                case ALL -> true;
                case EQUIP -> !consumable;
                case CONSUMABLE -> consumable;
            };
            if (keep) {
                out.add(i);
            }
        }
        return out;
    }

    /**
     * Con trỏ sau khi di chuyển {@code dx} cột và {@code dy} hàng, kẹp trong [0, count - 1]. Khi không có món nào thì
     * trả về 0.
     */
    public static int move(int selected, int dx, int dy, int count) {
        if (count <= 0) {
            return 0;
        }
        int next = selected + dx + dy * COLS;
        return Math.max(0, Math.min(count - 1, next));
    }

    /** Hàng đầu tiên đang hiển thị sao cho con trỏ luôn nằm trong cửa sổ {@link #ROWS} hàng. */
    public static int scrollFor(int selected, int scrollRow, int count) {
        int totalRows = rowsFor(count);
        int maxScroll = Math.max(0, totalRows - ROWS);
        int row = Math.max(0, selected) / COLS;
        int scroll = Math.max(0, Math.min(scrollRow, maxScroll));
        if (row < scroll) {
            scroll = row;
        } else if (row >= scroll + ROWS) {
            scroll = row - ROWS + 1;
        }
        return Math.max(0, Math.min(scroll, maxScroll));
    }

    /** Kẹp hàng đầu đang hiển thị trong [0, số hàng - ROWS]; dùng cho bánh xe chuột, không kéo con trỏ theo. */
    public static int clampScroll(int scrollRow, int count) {
        int maxScroll = Math.max(0, rowsFor(count) - ROWS);
        return Math.max(0, Math.min(scrollRow, maxScroll));
    }

    /** Số hàng cần để chứa {@code count} món. */
    public static int rowsFor(int count) {
        return (Math.max(0, count) + COLS - 1) / COLS;
    }
}
