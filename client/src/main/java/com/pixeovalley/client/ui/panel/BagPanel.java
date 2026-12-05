package com.pixeovalley.client.ui.panel;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.NinePatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Disposable;
import com.pixeovalley.client.asset.AnimatedSprite;
import com.pixeovalley.client.asset.GameAssets;
import com.pixeovalley.client.input.Controls;
import com.pixeovalley.client.ui.Painter;
import com.pixeovalley.client.ui.model.BagView;
import com.pixeovalley.client.ui.model.ItemCompare;
import com.pixeovalley.core.data.GameData;
import com.pixeovalley.core.sim.EquipSlot;
import com.pixeovalley.core.sim.ItemDef;
import com.pixeovalley.core.sim.ItemInstance;
import com.pixeovalley.core.sim.OwnedItem;
import com.pixeovalley.core.sim.Rarity;
import com.pixeovalley.core.sim.Stat;
import com.pixeovalley.core.sim.Vault;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Túi đồ 3 cột cân đối khớp với bag_panel_bg2.png:
 * - Trái: 6 ô trang bị quanh chân dung nhân vật + bảng tổng chỉ số đang mặc.
 * - Giữa: 4 tab lọc (Tất cả, Trang bị, Tiêu hao, Nguyên liệu) + lưới 5 x 4 (20 ô).
 * - Phải: Chi tiết vật phẩm / nguyên liệu (NinePatch chống kéo giãn), so sánh chỉ số và nút thao tác.
 */
public final class BagPanel implements Disposable {

    private sealed interface GridEntry permits BagItemEntry, MaterialEntry {
    }

    private record BagItemEntry(int bagIndex, OwnedItem item) implements GridEntry {
    }

    private record MaterialEntry(String id, int count) implements GridEntry {
    }

    private static final String LOG_TAG = "BagPanel";
    private static final String SKIN_DIR = "assets/ui";

    private static final float SCREEN_MARGIN = 10;
    private static final float PANEL_SCALE_MULTIPLIER = 1.5f;
    static final float DESIGN_W = 1160;
    static final float DESIGN_H = 870;
    private static final float[] DESIGN_RECT = {0, 0, DESIGN_W, DESIGN_H};

    private static final int SMALL_PX = 13;
    private static final int NORMAL_PX = 16;
    private static final int BIG_PX = 32;

    /** Tọa độ lòng đen bên trong viền vàng của bag_panel_bg2.png (tính theo tỉ lệ). */
    private static final float LEFT_X = 0.044f;
    private static final float LEFT_FRAC_W = 0.222f;

    private static final float MID_X = 0.294f;
    private static final float MID_FRAC_W = 0.412f;

    private static final float RIGHT_X = 0.734f;
    private static final float RIGHT_FRAC_W = 0.222f;

    private static final float HEADER_X = 0.072f;
    private static final float HEADER_FRAC_W = 0.856f;
    private static final float HEADER_FRAC = 1f - 0.118f;

    private static final float COLUMN_TOP_FRAC = 0.204f;
    private static final float COLUMN_BOTTOM_FRAC = 0.095f;
    private static final float INNER_PAD = 12;

    // Ngăn giữa: 4 Tab + Lưới 5x4 (20 ô)
    private static final float TAB_H = 42;
    private static final float TAB_GAP = 6;
    private static final float GRID_TOP_GAP = 14;
    private static final float CELL = 82;
    private static final float CELL_GAP = 10;
    private static final float ICON_CELL = 52;
    private static final float EDGE = 2;
    private static final float DOUBLE_CLICK_NANOS = 400_000_000f;

    // Ngăn trái: 6 ô trang bị + Chân dung 96x96
    private static final float SLOT = 56;
    private static final float SLOT_PITCH = 80;
    private static final float SLOT_INSET = 10;
    private static final float SLOT_FIRST_ROW = 38;
    private static final float SLOT_ICON = 40;
    private static final float PORTRAIT = 96;

    // Ngăn phải: Chi tiết & nút hành động
    private static final float ICON_LARGE = 68;
    private static final float GLOW_SIZE = 98;
    private static final float DIVIDER_H = 18;
    private static final float ACTION_H = 38;
    private static final float ACTION_GAP = 8;

    /** Viền 9-slice của detail.png (pixel cố định ở 4 góc/cạnh, chỉ giãn phần lòng giữa). */
    private static final float DETAIL_PAD_X = 20;
    private static final float DETAIL_PAD_Y = 38;

    private static final String NOTICE_DISCARD = "Chưa hỗ trợ vứt bỏ vật phẩm trong túi đồ.";
    private static final String FOOTER_HINT =
            "WASD / Mũi tên: Chọn · Tab: Đổi mục · Enter: Mặc · Esc: Đóng";

    private static final Color BACKDROP_DIM = new Color(0f, 0f, 0f, 0.65f);
    private static final Color BADGE_BG = new Color(0.05f, 0.05f, 0.08f, 0.90f);
    private static final Color BADGE_BORDER = new Color(0.45f, 0.35f, 0.16f, 0.95f);
    private static final Color GOLD_ACTIVE = Color.valueOf("EAB308");
    private static final Color GOLD_BRIGHT = Color.valueOf("FACC15");
    private static final Color MUTED = new Color(0.78f, 0.80f, 0.84f, 1f);
    private static final Color SUBTLE_TEXT = new Color(0.74f, 0.78f, 0.81f, 1f);
    private static final Color DIM = new Color(0.55f, 0.58f, 0.62f, 1f);
    private static final Color GOOD = new Color(0.55f, 1f, 0.62f, 1f);
    private static final Color BAD = new Color(1f, 0.45f, 0.4f, 1f);
    private static final Color CYAN = new Color(0.65f, 0.92f, 1f, 1f);
    private static final Color NOTICE = new Color(1f, 0.85f, 0.4f, 1f);
    private static final Color WHITE_TEXT = new Color(0.95f, 0.96f, 0.98f, 1f);
    private static final Color UNSELECTED_TAB = new Color(0.76f, 0.76f, 0.8f, 1f);
    private static final Color HOVER_TINT = new Color(1f, 0.94f, 0.68f, 1f);
    private static final Color DISABLED_TINT = new Color(0.52f, 0.52f, 0.56f, 1f);
    private static final Color EMPTY_CELL_TINT = new Color(1f, 1f, 1f, 0.78f);

    private final GameAssets assets;
    private final BagUiSkin skin;
    private final boolean ownsSkin;
    private final int maxSockets;
    private final int capacity = BagView.CAPACITY;
    private final GlyphLayout glyphLayout = new GlyphLayout();
    private int useRequest = -1;
    private final Map<String, ItemDef> defs = new HashMap<>();
    private final long startNanos = System.nanoTime();
    private boolean open;
    private BagView.Tab tab = BagView.Tab.ALL;
    private int selected;
    private int scrollRow;
    private String notice = "";
    private int lastClickPos = -1;
    private long lastClickNanos;
    private BitmapFont small;
    private BitmapFont normal;
    private BitmapFont big;
    private float sizeFactor = 1f;

    public BagPanel(GameAssets assets, GameData data, TextureRegion closeIcon) {
        this(assets, data, closeIcon, BagUiSkin.loadFromFolder(SKIN_DIR), true);
    }

    public BagPanel(GameAssets assets, GameData data, TextureRegion closeIcon, BagUiSkin skin, boolean ownsSkin) {
        this.assets = assets;
        this.skin = skin;
        this.ownsSkin = ownsSkin;
        this.maxSockets = data.forge().maxSockets();
        for (ItemDef def : data.items()) {
            defs.put(def.id(), def);
        }
    }

    public void setSizeFactor(float factor) {
        sizeFactor = Math.max(0.3f, Math.min(1f, factor * PANEL_SCALE_MULTIPLIER));
    }

    public boolean isOpen() {
        return open;
    }

    public void open() {
        open = true;
        selected = 0;
        scrollRow = 0;
        tab = BagView.Tab.ALL;
        notice = "";
        lastClickPos = -1;
    }

    void close() {
        open = false;
    }

    @Override
    public void dispose() {
        if (ownsSkin) {
            skin.dispose();
        }
    }

    public boolean update(Controls c, float w, float h, Vault vault) {
        if (!open) {
            return false;
        }
        if (c.cancel) {
            close();
            return false;
        }
        if (c.tab) {
            BagView.Tab[] all = BagView.Tab.values();
            setTab(all[(tab.ordinal() + 1) % all.length]);
        }
        List<GridEntry> entries = buildEntries(vault);
        int count = entries.size();
        selected = clampSelection(selected, count);
        int dx = (c.right ? 1 : 0) - (c.left ? 1 : 0);
        int dy = (c.down ? 1 : 0) - (c.up ? 1 : 0);
        if (dx != 0 || dy != 0) {
            selected = BagView.move(selected, dx, dy, count);
            scrollRow = BagView.scrollFor(selected, scrollRow, count);
            notice = "";
        }
        if (c.wheelSteps != 0) {
            scrollRow = BagView.clampScroll(scrollRow - c.wheelSteps, count);
        }
        boolean changed = false;
        if (c.confirm || c.equip) {
            changed |= equipSelected(vault, entries);
        }
        if (c.unequip) {
            changed |= unequipSelectedSlot(vault, entries);
        }
        if (c.click) {
            changed |= handleClick(w, h, vault, entries);
        }
        return changed;
    }

    public int takeUseRequest() {
        int request = useRequest;
        useRequest = -1;
        return request;
    }

    public void showNotice(String text) {
        notice = text;
    }

    private List<GridEntry> buildEntries(Vault vault) {
        List<GridEntry> entries = new ArrayList<>();
        if (tab != BagView.Tab.MATERIAL) {
            List<OwnedItem> bag = vault.bag();
            for (int idx : BagView.visibleIndices(bag, defs, tab)) {
                entries.add(new BagItemEntry(idx, bag.get(idx)));
            }
        }
        if (tab == BagView.Tab.ALL || tab == BagView.Tab.MATERIAL) {
            Map<String, Integer> sorted = new TreeMap<>(vault.materials());
            for (Map.Entry<String, Integer> e : sorted.entrySet()) {
                entries.add(new MaterialEntry(e.getKey(), e.getValue()));
            }
        }
        return entries;
    }

    private boolean equipSelected(Vault vault, List<GridEntry> entries) {
        if (entries.isEmpty()) {
            return false;
        }
        GridEntry entry = entries.get(selected);
        if (!(entry instanceof BagItemEntry bagEntry)) {
            return false;
        }
        int bagIndex = bagEntry.bagIndex();
        ItemDef def = defs.get(bagEntry.item().itemId());
        if (def == null) {
            return false;
        }
        if (def.isConsumable()) {
            useRequest = bagIndex;
            return false;
        }
        vault.equipFromBag(bagIndex, def.slot());
        notice = "Đã mặc " + def.name() + ".";
        return true;
    }

    private boolean unequipSelectedSlot(Vault vault, List<GridEntry> entries) {
        if (entries.isEmpty()) {
            return false;
        }
        GridEntry entry = entries.get(selected);
        if (!(entry instanceof BagItemEntry bagEntry)) {
            return false;
        }
        ItemDef def = defs.get(bagEntry.item().itemId());
        if (def == null || def.isConsumable()) {
            return false;
        }
        return unequip(vault, def.slot());
    }

    private boolean unequip(Vault vault, EquipSlot slot) {
        ItemDef worn = vault.loadoutItem(slot).map(o -> defs.get(o.itemId())).orElse(null);
        if (!vault.unequipToBag(slot)) {
            notice = "Ô " + slotLabel(slot) + " đang trống.";
            return false;
        }
        notice = "Đã tháo " + (worn == null ? slotLabel(slot) : worn.name()) + " về túi.";
        return true;
    }

    private boolean handleClick(float w, float h, Vault vault, List<GridEntry> entries) {
        int count = entries.size();
        float[] screen = screenRect(w, h, sizeFactor);
        float mx = toDesignX(screen, Controls.mouseX());
        float my = toDesignY(screen, Controls.mouseY(h));
        float[] p = DESIGN_RECT;
        for (int i = 0; i < BagView.Tab.values().length; i++) {
            if (inside(tabRect(p, i), mx, my)) {
                setTab(BagView.Tab.values()[i]);
                return false;
            }
        }
        for (EquipSlot slot : EquipSlot.values()) {
            if (inside(slotRect(p, slot), mx, my) && vault.loadoutItem(slot).isPresent()) {
                return unequip(vault, slot);
            }
        }
        for (int r = 0; r < BagView.ROWS; r++) {
            for (int col = 0; col < BagView.COLS; col++) {
                int pos = (scrollRow + r) * BagView.COLS + col;
                if (pos < count && inside(cellRect(p, r, col), mx, my)) {
                    long now = System.nanoTime();
                    boolean twice = pos == lastClickPos && now - lastClickNanos < DOUBLE_CLICK_NANOS;
                    selected = pos;
                    notice = "";
                    lastClickPos = twice ? -1 : pos;
                    lastClickNanos = now;
                    return twice && equipSelected(vault, entries);
                }
            }
        }
        GridEntry chosen = count > 0 ? entries.get(selected) : null;
        if (chosen instanceof BagItemEntry) {
            if (inside(equipRect(p), mx, my)) {
                return equipSelected(vault, entries);
            }
            if (inside(discardRect(p), mx, my)) {
                notice = NOTICE_DISCARD;
                return false;
            }
        }
        if (!inside(p, mx, my)) {
            close();
        }
        return false;
    }

    private void setTab(BagView.Tab next) {
        tab = next;
        selected = 0;
        scrollRow = 0;
        notice = "";
        lastClickPos = -1;
    }

    public void draw(Painter painter, float w, float h, Vault vault, AnimatedSprite portrait) {
        if (!open) {
            return;
        }
        float[] screen = screenRect(w, h, sizeFactor);
        float scale = screen[2] / DESIGN_W;
        float[] p = DESIGN_RECT;

        List<GridEntry> entries = buildEntries(vault);
        int count = entries.size();

        selected = clampSelection(selected, count);
        scrollRow = BagView.clampScroll(scrollRow, count);

        GridEntry chosen = count > 0 ? entries.get(selected) : null;
        Map<EquipSlot, ItemInstance> worn = worn(vault);

        float mx = toDesignX(screen, Controls.mouseX());
        float my = toDesignY(screen, Controls.mouseY(h));
        Matrix4 previous = painter.batch.getProjectionMatrix().cpy();
        useFonts(scale);
        painter.beginText();

        painter.batch.setColor(BACKDROP_DIM);
        painter.batch.draw(skin.pixel, 0, 0, w, h);
        painter.batch.setColor(Color.WHITE);

        painter.batch.setProjectionMatrix(previous.cpy().translate(screen[0], screen[1], 0).scale(scale, scale, 1));

        painter.batch.draw(skin.panelBg, p[0], p[1], p[2], p[3]);

        drawHeader(painter, p, vault);
        drawPaperdoll(painter, p, worn, portrait, mx, my);

        drawTabs(painter, p, mx, my);
        drawGrid(painter, p, entries, count, mx, my);

        if (chosen instanceof MaterialEntry mat) {
            drawMaterialDetail(painter, p, mat, defs.get(mat.id()));
            drawActions(painter, p, null, mx, my);
        } else if (chosen instanceof BagItemEntry bagEntry) {
            OwnedItem item = bagEntry.item();
            ItemDef def = defs.get(item.itemId());
            ItemInstance equipped = def != null ? worn.get(def.slot()) : null;
            drawDetail(painter, p, entries, item, def, equipped);
            drawActions(painter, p, def, mx, my);
        } else {
            drawDetail(painter, p, entries, null, null, null);
            drawActions(painter, p, null, mx, my);
        }

        String footer = notice.isEmpty() ? FOOTER_HINT : notice;
        painter.centered(small, footer, midX(p) + 12, columnBottom(p) + 36, midW(p) - 24,
                notice.isEmpty() ? MUTED : NOTICE);

        painter.batch.setColor(Color.WHITE);
        painter.endText();
        painter.batch.setProjectionMatrix(previous);
        resetFonts();
    }

    private void useFonts(float scale) {
        small = scaledFont(SMALL_PX, scale);
        normal = scaledFont(NORMAL_PX, scale);
        big = scaledFont(BIG_PX, scale);
    }

    private BitmapFont scaledFont(int px, float scale) {
        int screenPx = Math.max(8, Math.round(px * scale));
        BitmapFont font = assets.font(screenPx);
        font.getData().setScale(px / (float) screenPx);
        return font;
    }

    private void resetFonts() {
        small.getData().setScale(1f);
        normal.getData().setScale(1f);
        big.getData().setScale(1f);
    }

    // ---- Vẽ từng khu vực ----

    private void drawHeader(Painter painter, float[] p, Vault vault) {
        float centerY = p[1] + p[3] * HEADER_FRAC;
        painter.centered(big, "TÚI ĐỒ", p[0], painter.capTop(big, centerY), p[2], Color.GOLD);
        float textY = painter.capTop(normal, centerY);
        float left = headerX(p) + INNER_PAD * 2;
        painter.text(normal, "Vàng: " + vault.gold(), left, textY, 260, Align.left, NOTICE);
        float right = headerX(p) + headerW(p) - INNER_PAD * 2;
        painter.text(normal, "Sức chứa: " + vault.bag().size() + "/" + capacity, right - 260, textY, 260,
                Align.right, WHITE_TEXT);
    }

    private void drawPaperdoll(Painter painter, float[] p, Map<EquipSlot, ItemInstance> worn,
                               AnimatedSprite portrait, float mx, float my) {
        float lx = leftX(p);
        float lw = leftW(p);
        float top = columnTop(p);
        painter.text(normal, "TRANG BỊ", lx, top - 12, lw, Align.center, Color.GOLD);

        for (EquipSlot slot : EquipSlot.values()) {
            float[] r = slotRect(p, slot);
            ItemInstance item = worn.get(slot);
            boolean hovered = inside(r, mx, my) && item != null;

            painter.batch.setColor(hovered ? HOVER_TINT : Color.WHITE);
            painter.batch.draw(skin.slotEquip, r[0] - 2, r[1] - 2, r[2] + 4, r[3] + 4);
            if (item != null) {
                drawInnerEdge(painter, r, hovered ? GOLD_ACTIVE : rarityColor(item.rarity()), 2, 4);
            }

            if (item != null && item.def().icon() != null) {
                float off = (SLOT - SLOT_ICON) / 2;
                painter.batch.setColor(Color.WHITE);
                painter.batch.draw(assets.pixelImage(item.def().icon()), r[0] + off, r[1] + off, SLOT_ICON, SLOT_ICON);
            }

            boolean left = slotColumn(slot) == 0;
            float labelW = SLOT + 24;
            float labelX = left ? r[0] : r[0] + SLOT - labelW;
            painter.text(small, slotLabel(slot), labelX, r[1] - 4, labelW,
                    left ? Align.left : Align.right, MUTED);
        }

        float[] port = portraitRect(p);
        painter.batch.setColor(Color.WHITE);
        painter.batch.draw(skin.portraitFrame, port[0], port[1], port[2], port[3]);
        drawPortrait(painter, port, portrait);

        float divY = top - 288;
        painter.batch.draw(skin.detailDivider, lx + 12, divY - DIVIDER_H / 2, lw - 24, DIVIDER_H);

        float boxTop = divY - 14;
        float minBottom = columnBottom(p) + 12;
        float boxLeft = lx + 12;
        float boxW = lw - 24;

        Map<Stat, Double> total = totalStats(worn);
        int lines = total.isEmpty() ? 3 : Math.min(total.size(), 8);
        float desiredH = DETAIL_PAD_Y * 2 + 24 + lines * 20;
        float maxH = Math.max(110, boxTop - minBottom);
        float boxH = Math.min(maxH, Math.max(136, desiredH));
        float boxBottom = boxTop - boxH;

        painter.batch.setColor(Color.WHITE);
        skin.detailPatch.draw(painter.batch, boxLeft, boxBottom, boxW, boxH);

        float textLeft = boxLeft + DETAIL_PAD_X;
        float textW = boxW - 2 * DETAIL_PAD_X;
        float y = boxTop - DETAIL_PAD_Y;
        float innerBottom = boxBottom + DETAIL_PAD_Y;

        painter.centered(small, "CHỈ SỐ TRANG BỊ", boxLeft, y, boxW, GOLD_ACTIVE);
        y -= 24;
        if (total.isEmpty()) {
            painter.wrappedCentered(small, "Chưa mặc trang bị.\nChọn món trong túi rồi bấm Trang bị.",
                    textLeft, y - 4, textW, SUBTLE_TEXT);
            return;
        }
        for (var e : total.entrySet()) {
            if (y < innerBottom) {
                break;
            }
            painter.text(small, ItemCompare.label(e.getKey()), textLeft, y, textW, Align.left, WHITE_TEXT);
            painter.text(small, ItemCompare.format(e.getKey(), e.getValue()), textLeft, y, textW, Align.right, GOOD);
            y -= 20;
        }
    }

    private void drawPortrait(Painter painter, float[] port, AnimatedSprite portrait) {
        if (portrait == null) {
            return;
        }
        var frame = portrait.animation("Idle").getKeyFrame((System.nanoTime() - startNanos) / 1e9f, true);
        float inner = port[2] - 12;
        float scale = Math.min(inner / portrait.frameWidth(), inner / portrait.frameHeight()) * 1.45f;
        float dw = portrait.frameWidth() * scale;
        float dh = portrait.frameHeight() * scale;
        painter.batch.setColor(Color.WHITE);
        painter.batch.draw(frame, port[0] + (port[2] - dw) / 2, port[1] + (port[3] - dh) / 2, dw, dh);
    }

    private void drawTabs(Painter painter, float[] p, float mx, float my) {
        BagView.Tab[] all = BagView.Tab.values();
        for (int i = 0; i < all.length; i++) {
            float[] r = tabRect(p, i);
            boolean active = all[i] == tab;
            boolean hovered = inside(r, mx, my);
            Color tint = active ? Color.WHITE : (hovered ? HOVER_TINT : UNSELECTED_TAB);
            painter.batch.setColor(tint);
            painter.batch.draw(skin.tabFilter, r[0], r[1], r[2], r[3]);
            if (active) {
                painter.batch.setColor(GOLD_ACTIVE);
                painter.batch.draw(skin.pixel, r[0] + 6, r[1] + 2, r[2] - 12, EDGE);
            }
        }
        painter.batch.setColor(Color.WHITE);
        for (int i = 0; i < all.length; i++) {
            float[] r = tabRect(p, i);
            float centerY = r[1] + r[3] / 2 + 5;
            painter.centered(small, all[i].label, r[0], painter.capTop(small, centerY), r[2],
                    all[i] == tab ? Color.GOLD : WHITE_TEXT);
        }
    }

    private void drawGrid(Painter painter, float[] p, List<GridEntry> entries, int count, float mx, float my) {
        for (int r = 0; r < BagView.ROWS; r++) {
            for (int c = 0; c < BagView.COLS; c++) {
                int pos = (scrollRow + r) * BagView.COLS + c;
                float[] cell = cellRect(p, r, c);

                if (pos >= count) {
                    painter.batch.setColor(EMPTY_CELL_TINT);
                    painter.batch.draw(skin.slotBag, cell[0], cell[1], cell[2], cell[3]);
                    painter.batch.setColor(Color.WHITE);
                    continue;
                }

                GridEntry entry = entries.get(pos);
                boolean active = pos == selected;
                boolean hovered = inside(cell, mx, my);

                painter.batch.setColor(active || hovered ? HOVER_TINT : Color.WHITE);
                painter.batch.draw(skin.slotBag, cell[0], cell[1], cell[2], cell[3]);

                if (entry instanceof BagItemEntry bagEntry) {
                    OwnedItem item = bagEntry.item();
                    drawInnerEdge(painter, cell, active ? GOLD_ACTIVE : rarityColor(item.rarity()), 2, 6);
                    ItemDef def = defs.get(item.itemId());
                    if (def != null && def.icon() != null) {
                        float off = (CELL - ICON_CELL) / 2;
                        painter.batch.setColor(Color.WHITE);
                        painter.batch.draw(assets.pixelImage(def.icon()), cell[0] + off, cell[1] + off,
                                ICON_CELL, ICON_CELL);
                    }
                    if (item.enhance() > 0) {
                        drawCellBadge(painter, cell, "+" + item.enhance(), true, GOLD_BRIGHT);
                    }
                } else if (entry instanceof MaterialEntry mat) {
                    drawInnerEdge(painter, cell, active ? GOLD_ACTIVE : rarityColor(Rarity.COMMON), 2, 6);
                    ItemDef def = defs.get(mat.id());
                    if (def != null && def.icon() != null) {
                        float off = (CELL - ICON_CELL) / 2;
                        painter.batch.setColor(Color.WHITE);
                        painter.batch.draw(assets.pixelImage(def.icon()), cell[0] + off, cell[1] + off,
                                ICON_CELL, ICON_CELL);
                    }
                    drawCellBadge(painter, cell, "x" + mat.count(), false, WHITE_TEXT);
                }
            }
        }
        painter.batch.setColor(Color.WHITE);

        if (count == 0) {
            String msg = switch (tab) {
                case ALL -> "Túi đồ trống. Trang bị và nguyên liệu sẽ hiện tại đây.";
                case EQUIP -> "Chưa có trang bị nào trong túi.";
                case CONSUMABLE -> "Chưa có vật phẩm tiêu hao nào.";
                case MATERIAL -> "Chưa có nguyên liệu chế tạo.";
            };
            painter.centered(small, msg, midX(p) + 12, columnBottom(p) + 64, midW(p) - 24, SUBTLE_TEXT);
        }

        drawPagination(painter, p, count);
    }

    /** Vẽ thẻ nền tối có viền mảnh + bóng chữ để số lượng/cường hóa nổi bật hoàn toàn khỏi khung ô. */
    private void drawCellBadge(Painter painter, float[] cell, String text, boolean topLeft, Color textColor) {
        glyphLayout.setText(small, text);
        float badgeW = Math.max(22, glyphLayout.width + 8);
        float badgeH = 17;
        float inset = 8;

        float bx = topLeft ? cell[0] + inset : cell[0] + cell[2] - inset - badgeW;
        float by = topLeft ? cell[1] + cell[3] - inset - badgeH : cell[1] + inset;

        painter.batch.setColor(BADGE_BORDER);
        painter.batch.draw(skin.pixel, bx - 1, by - 1, badgeW + 2, badgeH + 2);
        painter.batch.setColor(BADGE_BG);
        painter.batch.draw(skin.pixel, bx, by, badgeW, badgeH);
        painter.batch.setColor(Color.WHITE);

        float textTop = painter.capTop(small, by + badgeH / 2f + 1f);
        painter.centered(small, text, bx + 1, textTop - 1, badgeW, Color.BLACK);
        painter.centered(small, text, bx, textTop, badgeW, textColor);
    }

    private void drawPagination(Painter painter, float[] p, int count) {
        int rows = BagView.rowsFor(count);
        if (rows > BagView.ROWS) {
            String page = "Hàng " + (scrollRow + 1) + "-" + Math.min(rows, scrollRow + BagView.ROWS) + " / " + rows;
            painter.centered(small, page, midX(p), columnBottom(p) + 64, midW(p), GOLD_ACTIVE);
        }
    }

    private void drawDetail(Painter painter, float[] p, List<GridEntry> entries, OwnedItem chosen, ItemDef def,
                            ItemInstance equipped) {
        float x = rightX(p);
        float rw = rightW(p);
        float iconY = iconTop(p) - ICON_LARGE;
        float cx = x + rw / 2;
        float sepY = separatorY(p);

        float left = x + 12;
        float width = rw - 24;
        float minBottom = columnBottom(p) + ACTION_H * 2 + ACTION_GAP + 22;
        float statsTop = sepY - 14;
        float maxH = Math.max(110, statsTop - minBottom);

        painter.batch.setColor(chosen == null ? EMPTY_CELL_TINT : Color.WHITE);
        painter.batch.draw(skin.slotEquip, cx - 42, iconY - 8, 84, 84);
        painter.batch.setColor(Color.WHITE);
        painter.batch.draw(skin.detailDivider, x + 12, sepY - DIVIDER_H / 2, rw - 24, DIVIDER_H);

        if (chosen == null) {
            float boxH = Math.min(maxH, 168);
            float boxBottom = statsTop - boxH;
            skin.detailPatch.draw(painter.batch, left, boxBottom, width, boxH);

            painter.centered(normal, "Chưa chọn vật phẩm", x, iconY - 16, rw, MUTED);
            painter.centered(small, "Chi tiết & Chỉ số", x, iconY - 46, rw, GOLD_ACTIVE);
            String msg = entries.isEmpty()
                    ? "Túi đồ đang trống.\nHãy rèn hoặc thu thập vật phẩm để xem chi tiết tại đây."
                    : "Chọn một vật phẩm trong túi để xem thông tin và chỉ số.";
            float textLeft = left + DETAIL_PAD_X;
            float textW = width - 2 * DETAIL_PAD_X;
            float midBoxY = boxBottom + boxH / 2 + 24;
            painter.wrappedCentered(small, msg, textLeft, midBoxY, textW, SUBTLE_TEXT);
            return;
        }

        Color rc = rarityColor(chosen.rarity());
        painter.batch.setColor(rc.r, rc.g, rc.b, 0.85f);
        painter.batch.draw(skin.rarityGlow, cx - GLOW_SIZE / 2, iconY - (GLOW_SIZE - ICON_LARGE) / 2,
                GLOW_SIZE, GLOW_SIZE);
        painter.batch.setColor(Color.WHITE);

        if (def != null && def.icon() != null) {
            painter.batch.draw(assets.pixelImage(def.icon()), cx - ICON_LARGE / 2, iconY, ICON_LARGE, ICON_LARGE);
        }

        String name = itemName(chosen.itemId()) + (chosen.enhance() > 0 ? " +" + chosen.enhance() : "");
        painter.wrappedCentered(normal, name, x + 10, iconY - 14, rw - 20, rc);
        String rarityLine = ItemCompare.rarityLabel(chosen.rarity());
        if (def != null && def.isConsumable()) {
            rarityLine += " · Tiêu hao";
        }
        painter.centered(small, rarityLine, x, iconY - 58, rw, rc);

        ItemInstance candidate = Vault.instantiate(chosen, def);
        int statLines = 0;
        if (candidate != null) {
            for (ItemCompare.Line line : ItemCompare.compare(equipped, candidate)) {
                if (line.current() != 0 || line.candidate() != 0) {
                    statLines++;
                }
            }
            statLines += 1;
        } else if (def != null && def.heal() > 0) {
            statLines = 1;
        }
        if (!chosen.gems().isEmpty()) {
            statLines += 2;
        }

        float desiredH = DETAIL_PAD_Y * 2 + Math.max(2, statLines) * 20;
        float boxH = Math.min(maxH, Math.max(132, desiredH));
        float boxBottom = statsTop - boxH;
        skin.detailPatch.draw(painter.batch, left, boxBottom, width, boxH);

        float textLeft = left + DETAIL_PAD_X;
        float textW = width - 2 * DETAIL_PAD_X;
        float y = statsTop - DETAIL_PAD_Y;
        float innerBottom = boxBottom + DETAIL_PAD_Y;

        if (candidate != null) {
            String note = equipped == null ? "So với: ô trống" : "Đang mặc: " + equipped.def().name();
            painter.text(small, note, textLeft, y, textW, Align.left, GOLD_ACTIVE);
            y -= 24;
            for (ItemCompare.Line line : ItemCompare.compare(equipped, candidate)) {
                if (y < innerBottom) {
                    break;
                }
                if (line.current() == 0 && line.candidate() == 0) {
                    continue;
                }
                painter.text(small, ItemCompare.label(line.stat()), textLeft, y, textW, Align.left, WHITE_TEXT);
                painter.text(small, valueText(line, equipped != null), textLeft, y, textW, Align.right,
                        colorFor(line, equipped != null));
                y -= 20;
            }
        } else if (def != null && def.heal() > 0) {
            painter.text(small, "Hồi máu: +" + Math.round(def.heal()), textLeft, y, textW, Align.left, GOOD);
            y -= 20;
        }
        if (!chosen.gems().isEmpty() && y >= innerBottom) {
            StringBuilder gems = new StringBuilder("Ngọc (" + chosen.gems().size() + "/" + maxSockets + "): ");
            for (String gem : chosen.gems()) {
                gems.append(itemName(gem)).append(" ");
            }
            painter.wrapped(small, gems.toString().trim(), textLeft, y, textW, CYAN);
        }
    }

    private void drawMaterialDetail(Painter painter, float[] p, MaterialEntry mat, ItemDef def) {
        float x = rightX(p);
        float rw = rightW(p);
        float iconY = iconTop(p) - ICON_LARGE;
        float cx = x + rw / 2;
        float sepY = separatorY(p);

        float left = x + 12;
        float width = rw - 24;
        float minBottom = columnBottom(p) + ACTION_H * 2 + ACTION_GAP + 22;
        float statsTop = sepY - 14;
        float maxH = Math.max(110, statsTop - minBottom);

        painter.batch.setColor(Color.WHITE);
        painter.batch.draw(skin.slotEquip, cx - 42, iconY - 8, 84, 84);
        painter.batch.draw(skin.detailDivider, x + 12, sepY - DIVIDER_H / 2, rw - 24, DIVIDER_H);

        Color rc = GOLD_ACTIVE;
        painter.batch.setColor(rc.r, rc.g, rc.b, 0.85f);
        painter.batch.draw(skin.rarityGlow, cx - GLOW_SIZE / 2, iconY - (GLOW_SIZE - ICON_LARGE) / 2,
                GLOW_SIZE, GLOW_SIZE);
        painter.batch.setColor(Color.WHITE);

        if (def != null && def.icon() != null) {
            painter.batch.draw(assets.pixelImage(def.icon()), cx - ICON_LARGE / 2, iconY, ICON_LARGE, ICON_LARGE);
        }

        painter.wrappedCentered(normal, itemName(mat.id()), x + 10, iconY - 14, rw - 20, rc);
        painter.centered(small, "Nguyên liệu chế tạo", x, iconY - 58, rw, MUTED);

        float boxH = Math.min(maxH, 168);
        float boxBottom = statsTop - boxH;
        skin.detailPatch.draw(painter.batch, left, boxBottom, width, boxH);

        float textLeft = left + DETAIL_PAD_X;
        float textW = width - 2 * DETAIL_PAD_X;
        float y = statsTop - DETAIL_PAD_Y;

        painter.text(small, "Số lượng:", textLeft, y, textW, Align.left, WHITE_TEXT);
        painter.text(small, "x" + mat.count(), textLeft, y, textW, Align.right, GOLD_ACTIVE);
        y -= 26;
        painter.wrapped(small, "Dùng để rèn, cường hóa và khảm trang bị tại Lò rèn.",
                textLeft, y, textW, SUBTLE_TEXT);
    }

    private void drawActions(Painter painter, float[] p, ItemDef def, float mx, float my) {
        boolean consumable = def != null && def.isConsumable();
        boolean equipEnabled = def != null && !consumable;

        float[] equip = equipRect(p);
        boolean equipHover = inside(equip, mx, my);
        Color equipTint = !equipEnabled ? DISABLED_TINT : (equipHover ? HOVER_TINT : Color.WHITE);
        painter.batch.setColor(equipTint);
        painter.batch.draw(skin.btnAction, equip[0], equip[1], equip[2], equip[3]);

        float[] discard = discardRect(p);
        boolean discardHover = inside(discard, mx, my);
        painter.batch.setColor(discardHover ? HOVER_TINT : DISABLED_TINT);
        painter.batch.draw(skin.btnAction, discard[0], discard[1], discard[2], discard[3]);
        painter.batch.setColor(Color.WHITE);

        Color equipColor = equipEnabled ? Color.GOLD : DIM;
        painter.centered(normal, consumable ? "SỬ DỤNG" : "TRANG BỊ",
                equip[0], painter.capTop(normal, equip[1] + equip[3] / 2 + 10), equip[2], equipColor);
        painter.centered(normal, "VỨT BỎ",
                discard[0], painter.capTop(normal, discard[1] + discard[3] / 2 + 10), discard[2], DIM);
    }

    private void drawInnerEdge(Painter painter, float[] r, Color color, float t, float inset) {
        float x = r[0] + inset;
        float y = r[1] + inset;
        float w = r[2] - 2 * inset;
        float h = r[3] - 2 * inset;
        painter.batch.setColor(color);
        painter.batch.draw(skin.pixel, x, y, w, t);
        painter.batch.draw(skin.pixel, x, y + h - t, w, t);
        painter.batch.draw(skin.pixel, x, y, t, h);
        painter.batch.draw(skin.pixel, x + w - t, y, t, h);
        painter.batch.setColor(Color.WHITE);
    }

    // ---- Hình học dùng chung cho vẽ và nhận chuột ----

    static float[] screenRect(float w, float h, float sizeFactor) {
        float fit = Math.min((w - 2 * SCREEN_MARGIN) / DESIGN_W, (h - 2 * SCREEN_MARGIN) / DESIGN_H);
        float scale = Math.max(0.1f, fit * sizeFactor);
        float pw = DESIGN_W * scale;
        float ph = DESIGN_H * scale;
        return new float[] {(w - pw) / 2, (h - ph) / 2, pw, ph};
    }

    static float toDesignX(float[] screen, float mx) {
        return (mx - screen[0]) * DESIGN_W / screen[2];
    }

    static float toDesignY(float[] screen, float my) {
        return (my - screen[1]) * DESIGN_H / screen[3];
    }

    private static float headerX(float[] p) {
        return p[0] + p[2] * HEADER_X;
    }

    private static float headerW(float[] p) {
        return p[2] * HEADER_FRAC_W;
    }

    private static float leftX(float[] p) {
        return p[0] + p[2] * LEFT_X;
    }

    private static float leftW(float[] p) {
        return p[2] * LEFT_FRAC_W;
    }

    private static float midX(float[] p) {
        return p[0] + p[2] * MID_X;
    }

    private static float midW(float[] p) {
        return p[2] * MID_FRAC_W;
    }

    private static float rightX(float[] p) {
        return p[0] + p[2] * RIGHT_X;
    }

    private static float rightW(float[] p) {
        return p[2] * RIGHT_FRAC_W;
    }

    private static float columnTop(float[] p) {
        return p[1] + p[3] * (1 - COLUMN_TOP_FRAC);
    }

    private static float columnBottom(float[] p) {
        return p[1] + p[3] * COLUMN_BOTTOM_FRAC;
    }

    private static int slotColumn(EquipSlot slot) {
        return switch (slot) {
            case WEAPON, ARMOR, RING -> 0;
            case HELMET, ACCESSORY, CHARM -> 1;
        };
    }

    private static int slotRow(EquipSlot slot) {
        return switch (slot) {
            case WEAPON, HELMET -> 0;
            case ARMOR, ACCESSORY -> 1;
            case RING, CHARM -> 2;
        };
    }

    static float[] slotRect(float[] p, EquipSlot slot) {
        boolean left = slotColumn(slot) == 0;
        float x = left ? leftX(p) + SLOT_INSET : leftX(p) + leftW(p) - SLOT_INSET - SLOT;
        float y = columnTop(p) - SLOT_FIRST_ROW - SLOT - slotRow(slot) * SLOT_PITCH;
        return new float[] {x, y, SLOT, SLOT};
    }

    static float[] portraitRect(float[] p) {
        float[] first = slotRect(p, EquipSlot.WEAPON);
        float[] last = slotRect(p, EquipSlot.RING);
        float cx = leftX(p) + leftW(p) / 2;
        float cy = (first[1] + last[1] + SLOT) / 2;
        return new float[] {cx - PORTRAIT / 2, cy - PORTRAIT / 2, PORTRAIT, PORTRAIT};
    }

    static float[] tabRect(float[] p, int index) {
        int n = BagView.Tab.values().length;
        float tabW = (midW(p) - 2 * INNER_PAD - TAB_GAP * (n - 1)) / n;
        return new float[] {midX(p) + INNER_PAD + index * (tabW + TAB_GAP), columnTop(p) - INNER_PAD - TAB_H, tabW, TAB_H};
    }

    static float[] cellRect(float[] p, int row, int col) {
        float gridW = BagView.COLS * CELL + (BagView.COLS - 1) * CELL_GAP;
        float gridX = midX(p) + (midW(p) - gridW) / 2;
        float gridTop = columnTop(p) - INNER_PAD - TAB_H - GRID_TOP_GAP;
        return new float[] {gridX + col * (CELL + CELL_GAP), gridTop - (row + 1) * CELL - row * CELL_GAP, CELL, CELL};
    }

    private static float iconTop(float[] p) {
        return columnTop(p) - 18;
    }

    private static float separatorY(float[] p) {
        return iconTop(p) - ICON_LARGE - 70;
    }

    static float[] equipRect(float[] p) {
        return new float[] {rightX(p) + 12, columnBottom(p) + 10 + ACTION_H + ACTION_GAP, rightW(p) - 24, ACTION_H};
    }

    static float[] discardRect(float[] p) {
        return new float[] {rightX(p) + 12, columnBottom(p) + 10, rightW(p) - 24, ACTION_H};
    }

    private static boolean inside(float[] r, float mx, float my) {
        return mx >= r[0] && mx <= r[0] + r[2] && my >= r[1] && my <= r[1] + r[3];
    }

    // ---- Dữ liệu ----

    private Map<EquipSlot, ItemInstance> worn(Vault vault) {
        Map<EquipSlot, ItemInstance> out = new EnumMap<>(EquipSlot.class);
        vault.loadout().forEach((slot, owned) -> {
            ItemInstance inst = Vault.instantiate(owned, defs.get(owned.itemId()));
            if (inst != null) {
                out.put(slot, inst);
            }
        });
        return out;
    }

    private static Map<Stat, Double> totalStats(Map<EquipSlot, ItemInstance> worn) {
        Map<Stat, Double> total = new EnumMap<>(Stat.class);
        for (ItemInstance item : worn.values()) {
            item.stats().forEach((stat, value) -> total.merge(stat, value, Double::sum));
        }
        return total;
    }

    private String itemName(String id) {
        ItemDef def = defs.get(id);
        return def == null ? id : def.name();
    }

    private static String slotLabel(EquipSlot slot) {
        return switch (slot) {
            case WEAPON -> "Vũ khí";
            case ARMOR -> "Giáp";
            case HELMET -> "Mũ";
            case ACCESSORY -> "Phụ kiện";
            case RING -> "Nhẫn";
            case CHARM -> "Bùa";
        };
    }

    private static String valueText(ItemCompare.Line line, boolean hasComparison) {
        String value = ItemCompare.format(line.stat(), line.candidate());
        double delta = line.delta();
        if (!hasComparison || Math.abs(delta) < 1e-9) {
            return value;
        }
        return value + " (" + ItemCompare.signedDelta(line.stat(), delta) + ")";
    }

    private static Color colorFor(ItemCompare.Line line, boolean hasComparison) {
        if (!hasComparison) {
            return WHITE_TEXT;
        }
        double delta = line.delta();
        return delta > 0 ? GOOD : (delta < 0 ? BAD : MUTED);
    }

    private static Color rarityColor(Rarity rarity) {
        return ForgePanel.rarityColor(rarity);
    }

    private static int clampSelection(int selected, int count) {
        if (count <= 0) {
            return 0;
        }
        return Math.max(0, Math.min(selected, count - 1));
    }
}