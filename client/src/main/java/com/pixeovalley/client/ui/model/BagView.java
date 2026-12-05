package com.pixeovalley.client.ui.model;

import com.pixeovalley.core.sim.ItemDef;
import com.pixeovalley.core.sim.OwnedItem;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Logic thuần của Túi đồ: lọc theo 4 tab (Tất cả, Trang bị, Tiêu hao, Nguyên liệu), di chuyển con trỏ
 * trong lưới 5 x 4 (20 ô/trang, khớp sức chứa mặc định) và cuộn theo hàng.
 */
public final class BagView {

    public static final int COLS = 5;
    public static final int ROWS = 4;
    public static final int CAPACITY = com.pixeovalley.core.sim.Vault.BAG_CAPACITY;

    /** Tab lọc danh mục, theo thứ tự hiển thị. */
    public enum Tab {
        ALL("Tất cả"),
        EQUIP("Trang bị"),
        CONSUMABLE("Tiêu hao"),
        MATERIAL("Nguyên liệu");

        public final String label;

        Tab(String label) {
            this.label = label;
        }
    }

    private BagView() {
    }

    public static List<Integer> visibleIndices(List<OwnedItem> bag, Map<String, ItemDef> defs, Tab tab) {
        List<Integer> out = new ArrayList<>();
        if (tab == Tab.MATERIAL) {
            return out;
        }
        for (int i = 0; i < bag.size(); i++) {
            ItemDef def = defs.get(bag.get(i).itemId());
            boolean consumable = def != null && def.isConsumable();
            boolean keep = switch (tab) {
                case ALL -> true;
                case EQUIP -> !consumable;
                case CONSUMABLE -> consumable;
                case MATERIAL -> false;
            };
            if (keep) {
                out.add(i);
            }
        }
        return out;
    }

    public static int move(int selected, int dx, int dy, int count) {
        if (count <= 0) {
            return 0;
        }
        int next = selected + dx + dy * COLS;
        return Math.max(0, Math.min(count - 1, next));
    }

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

    public static int clampScroll(int scrollRow, int count) {
        int maxScroll = Math.max(0, rowsFor(count) - ROWS);
        return Math.max(0, Math.min(scrollRow, maxScroll));
    }

    public static int rowsFor(int count) {
        return (Math.max(0, count) + COLS - 1) / COLS;
    }
}