package com.pixeovalley.client.ui.panel;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Disposable;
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
import com.pixeovalley.client.asset.AnimatedSprite;
import com.pixeovalley.client.asset.GameAssets;
import com.pixeovalley.client.input.Controls;
import com.pixeovalley.client.ui.Painter;
import com.pixeovalley.client.ui.model.BagView;
import com.pixeovalley.client.ui.model.ItemCompare;

/**
 * Túi đồ theo bố cục 3 cột: trái là 6 ô trang bị đang mặc quanh chân dung nhân vật, giữa là kho vật phẩm (tab lọc,
 * lưới 4 x 5, cuộn theo hàng), phải là chi tiết và so sánh chỉ số. Dưới cùng là dải nguyên liệu.
 *
 * <p>Giao diện vẽ bằng mỗi ảnh một khung (không cắt frame). Trạng thái (đang chọn, vô hiệu, di chuột) đổi bằng
 * màu nhân lên ảnh; viền độ hiếm vẽ bằng nét màu đặc quanh ô.
 */
public final class BagPanel implements Disposable {

    private static final String LOG_TAG = "BagPanel";
    /** Thư mục ảnh giao diện, tính từ gốc dự án như mọi ảnh khác trong game. */
    private static final String SKIN_DIR = "assets/ui";

    /** Khoảng cách từ mép màn hình tới khung túi đồ khi mở toàn màn hình. */
    private static final float SCREEN_MARGIN = 16;
    /**
     * Toàn bộ túi đồ được bố trí trong hệ tọa độ chuẩn DESIGN_W x DESIGN_H (cùng tỉ lệ với bag_panel_bg.png
     * 1448 x 1086), rồi phóng đều lên màn hình. Nhờ vậy ô, chữ và nút to lên cùng khung, không bị lệch ngăn.
     */
    static final float DESIGN_W = 1100;
    static final float DESIGN_H = 825;
    private static final float[] DESIGN_RECT = {0, 0, DESIGN_W, DESIGN_H};
    /** Cỡ chữ gốc (theo hệ tọa độ chuẩn) của các font trong túi đồ. */
    private static final int SMALL_PX = 14;
    private static final int NORMAL_PX = 18;
    private static final int BIG_PX = 40;

    /**
     * Vị trí các ngăn trong bag_panel_bg.png, theo tỉ lệ so với khung (x từ trái, y từ đỉnh/đáy). Đo trên ảnh gốc
     * để nội dung nằm trong đúng ngăn, không đè lên viền.
     */
    // Đo trên ảnh gốc 1448 x 1086: trái x 118-340, giữa x 405-985, phải x 1047-1330, ba cột y 240-785
    // (từ đỉnh); dải tiêu đề x 100-1345, y 90-195; ngăn nguyên liệu x 103-1345, y 828-962.
    private static final float LEFT_X = 118f / 1448;
    private static final float LEFT_FRAC_W = 222f / 1448;
    private static final float MID_X = 405f / 1448;
    private static final float MID_FRAC_W = 580f / 1448;
    private static final float RIGHT_X = 1047f / 1448;
    private static final float RIGHT_FRAC_W = 283f / 1448;
    private static final float CONTENT_X = 103f / 1448;
    private static final float CONTENT_FRAC_W = 1242f / 1448;
    /** Đỉnh và đáy của ba ngăn cột: đỉnh tính từ đỉnh khung xuống, đáy tính từ đáy khung lên. */
    private static final float COLUMN_TOP_FRAC = 240f / 1086;
    private static final float COLUMN_BOTTOM_FRAC = (1086f - 785) / 1086;
    /** Ngăn vật liệu ở đáy khung, tính từ đáy lên. */
    private static final float MATS_BOTTOM_FRAC = (1086f - 962) / 1086;
    private static final float MATS_H_FRAC = (962f - 828) / 1086;
    /** Tâm dải tiêu đề, tính từ đáy lên. */
    private static final float HEADER_FRAC = 1 - 142.5f / 1086;
    /** Khoảng đệm bên trong mỗi ngăn, để chữ không chạm viền vàng. */
    private static final float INNER_PAD = 12;

    private static final float TAB_H = 36;
    private static final float TAB_GAP = 4;
    private static final float GRID_TOP_GAP = 10;
    private static final float CELL = 60;
    private static final float CELL_GAP = 8;
    private static final float ICON_CELL = 44;
    private static final float EDGE = 2;
    private static final float DOUBLE_CLICK_NANOS = 400_000_000f;

    private static final float SLOT = 44;
    private static final float SLOT_PITCH = 66;
    private static final float SLOT_INSET = 8;
    private static final float SLOT_FIRST_ROW = 36;
    private static final float SLOT_ICON = 34;
    private static final float PORTRAIT = 56;
    private static final float CLOSE_SIZE = 32;

    private static final float ICON_LARGE = 64;
    private static final float GLOW_SIZE = 88;
    private static final float DIVIDER_H = 20;
    private static final float ACTION_H = 30;
    private static final float ACTION_GAP = 6;
    private static final float ICON_MATERIAL = 28;
    private static final int MAT_COLS = 6;

    private static final String NOTICE_DISCARD = "Chưa hỗ trợ vứt bỏ vật phẩm trong túi đồ.";
    private static final String FOOTER_HINT =
            "WASD hoặc mũi tên di chuyển · Tab đổi tab · Enter hoặc E mặc · Backspace tháo · Esc đóng";

    private static final Color GOLD_ACTIVE = Color.valueOf("EAB308");
    private static final Color MUTED = new Color(0.7f, 0.7f, 0.75f, 1f);
    private static final Color DIM = new Color(0.45f, 0.45f, 0.5f, 1f);
    private static final Color GOOD = new Color(0.6f, 1f, 0.65f, 1f);
    private static final Color BAD = new Color(1f, 0.45f, 0.4f, 1f);
    private static final Color CYAN = new Color(0.7f, 0.9f, 1f, 1f);
    private static final Color NOTICE = new Color(1f, 0.85f, 0.4f, 1f);
    private static final Color WHITE_TEXT = new Color(0.92f, 0.92f, 0.95f, 1f);
    private static final Color UNSELECTED_TAB = new Color(0.72f, 0.72f, 0.75f, 1f);
    private static final Color HOVER_TINT = new Color(1f, 0.92f, 0.6f, 1f);
    private static final Color DISABLED_TINT = new Color(0.5f, 0.5f, 0.55f, 1f);
    private static final Color EMPTY_CELL_TINT = new Color(1f, 1f, 1f, 0.6f);

    /** Ảnh giao diện, mỗi ảnh một khung. Thiếu file thì dùng khung tạm cùng kích thước. */
    static final class UiSkin implements Disposable {
        final TextureRegion panelBg;
        final TextureRegion portraitFrame;
        final TextureRegion slotEquip;
        final TextureRegion slotBag;
        final TextureRegion tabFilter;
        final TextureRegion rarityGlow;
        final TextureRegion detailDivider;
        final TextureRegion btnAction;
        /** Ô 1x1 trắng, dùng để vẽ nét viền màu. */
        final TextureRegion pixel;
        private final List<Texture> ownedTextures;

        private UiSkin(TextureRegion panelBg, TextureRegion portraitFrame, TextureRegion slotEquip,
                       TextureRegion slotBag, TextureRegion tabFilter, TextureRegion rarityGlow,
                       TextureRegion detailDivider, TextureRegion btnAction, TextureRegion pixel,
                       List<Texture> ownedTextures) {
            this.panelBg = panelBg;
            this.portraitFrame = portraitFrame;
            this.slotEquip = slotEquip;
            this.slotBag = slotBag;
            this.tabFilter = tabFilter;
            this.rarityGlow = rarityGlow;
            this.detailDivider = detailDivider;
            this.btnAction = btnAction;
            this.pixel = pixel;
            this.ownedTextures = ownedTextures;
        }

        static UiSkin loadFromFolder(String dir) {
            String base = dir.endsWith("/") ? dir : dir + "/";
            List<Texture> textures = new ArrayList<>();
            Texture empty = transparentTexture(textures);

            TextureRegion bg = new TextureRegion(loadOrEmpty(base + "bag_panel_bg.png", textures, empty));
            TextureRegion portrait = new TextureRegion(loadOrEmpty(base + "portrait_frame.png", textures, empty));
            TextureRegion equip = new TextureRegion(loadOrEmpty(base + "slot_equip.png", textures, empty));
            TextureRegion bag = new TextureRegion(loadOrEmpty(base + "slot_bag.png", textures, empty));
            TextureRegion tab = new TextureRegion(loadOrEmpty(base + "tab_filter.png", textures, empty));
            TextureRegion glow = new TextureRegion(loadOrEmpty(base + "rarity_glow.png", textures, empty));
            TextureRegion divider = dividerOrdinament(loadOrEmpty(base + "detail_divider.png", textures, empty));
            TextureRegion action = new TextureRegion(loadOrEmpty(base + "btn_action.png", textures, empty));
            TextureRegion pixel = new TextureRegion(solidTexture(Color.WHITE, textures));

            return new UiSkin(bg, portrait, equip, bag, tab, glow, divider, action, pixel, textures);
        }

        /**
         * detail_divider.png là một hoa văn ngang cao 724 px; chỉ lấy dải giữa chứa hoa văn để khi thu về
         * chiều cao 20 px không bị méo thành vệt.
         */
        private static TextureRegion dividerOrdinament(Texture tex) {
            int h = tex.getHeight();
            int band = Math.max(1, Math.min(h, h * 33 / 100));
            int y = Math.max(0, (h - band) / 2);
            return new TextureRegion(tex, 0, y, tex.getWidth(), band);
        }

        /**
         * Nạp PNG từ assets/ui. Thiếu file hoặc lỗi đọc thì ghi log và trả về ô trong suốt {@code empty}:
         * ô đó không hiện gì, phần còn lại của túi đồ vẫn chạy.
         */
        private static Texture loadOrEmpty(String path, List<Texture> collector, Texture empty) {
            FileHandle file = Gdx.files.internal(path);
            if (!file.exists()) {
                Gdx.app.error(LOG_TAG, "Thiếu ảnh '" + path + "' -> không vẽ ô này.");
                return empty;
            }
            try {
                Texture tex = new Texture(file, true);
                // Ảnh gốc lớn được thu nhỏ nhiều: dùng mipmap để không bị nhiễu, không dùng Nearest.
                tex.setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear);
                collector.add(tex);
                return tex;
            } catch (RuntimeException e) {
                Gdx.app.error(LOG_TAG, "Lỗi đọc ảnh '" + path + "': " + e.getMessage() + " -> không vẽ ô này.");
                return empty;
            }
        }

        /** Vùng 1x1 trong suốt, dùng cho ảnh thiếu. */
        private static Texture transparentTexture(List<Texture> collector) {
            Pixmap pm = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
            Texture tex = new Texture(pm);
            pm.dispose();
            collector.add(tex);
            return tex;
        }

        private static Texture solidTexture(Color color, List<Texture> collector) {
            Pixmap pm = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
            pm.setColor(color);
            pm.fill();
            Texture tex = new Texture(pm);
            pm.dispose();
            collector.add(tex);
            return tex;
        }

        @Override
        public void dispose() {
            for (Texture tex : ownedTextures) {
                tex.dispose();
            }
            ownedTextures.clear();
        }
    }

    private final GameAssets assets;
    private final TextureRegion closeIcon;
    private final UiSkin skin;
    private final boolean ownsSkin;
    private final int maxSockets;
    private final int capacity = BagView.CAPACITY;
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
    /** Font của túi đồ, sinh đúng cỡ điểm ảnh trên màn hình rồi thu về hệ tọa độ chuẩn để chữ luôn nét. */
    private BitmapFont small;
    private BitmapFont normal;
    private BitmapFont big;
    /** Cỡ giao diện người chơi chọn (0..1), so với cỡ lớn nhất vừa màn hình. */
    private float sizeFactor = 1f;

    /** Dùng cho màn hình thế giới: tự nạp ảnh giao diện và giải phóng khi {@link #dispose()}. */
    public BagPanel(GameAssets assets, GameData data, TextureRegion closeIcon) {
        this(assets, data, closeIcon, UiSkin.loadFromFolder(SKIN_DIR), true);
    }

    public BagPanel(GameAssets assets, GameData data, TextureRegion closeIcon, UiSkin skin, boolean ownsSkin) {
        this.assets = assets;
        this.closeIcon = closeIcon;
        this.skin = skin;
        this.ownsSkin = ownsSkin;
        this.maxSockets = data.forge().maxSockets();
        for (ItemDef def : data.items()) {
            defs.put(def.id(), def);
        }
    }

    /** Đặt cỡ giao diện (tỉ lệ so với cỡ lớn nhất vừa màn hình); giá trị ngoài 0.3..1 bị kẹp lại. */
    public void setSizeFactor(float factor) {
        sizeFactor = Math.max(0.3f, Math.min(1f, factor));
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

    /** Xử lý input. Trả về true nếu kho đã thay đổi (mặc hoặc tháo), để người gọi lưu. */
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
        List<Integer> visible = BagView.visibleIndices(vault.bag(), defs, tab);
        int count = visible.size();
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
            changed |= equipSelected(vault, visible);
        }
        if (c.unequip) {
            changed |= unequipSelectedSlot(vault, visible);
        }
        if (c.click) {
            changed |= handleClick(w, h, vault, visible);
        }
        return changed;
    }

    /**
     * Vị trí trong túi của vật phẩm tiêu hao người chơi vừa bấm Sử dụng, hoặc -1. Đọc một lần rồi xóa; màn hình
     * thế giới gọi sau mỗi lần update và báo kết quả qua {@link #showNotice(String)}.
     */
    public int takeUseRequest() {
        int request = useRequest;
        useRequest = -1;
        return request;
    }

    /** Hiện thông báo ngắn trong bảng (ví dụ kết quả uống bình máu). */
    public void showNotice(String text) {
        notice = text;
    }

    private boolean equipSelected(Vault vault, List<Integer> visible) {
        if (visible.isEmpty()) {
            return false;
        }
        int bagIndex = visible.get(selected);
        ItemDef def = defs.get(vault.bag().get(bagIndex).itemId());
        if (def == null) {
            return false;
        }
        if (def.isConsumable()) {
            // Màn hình thế giới xử lý việc uống (cần máu của hero), xem takeUseRequest().
            useRequest = bagIndex;
            return false;
        }
        vault.equipFromBag(bagIndex, def.slot());
        notice = "Đã mặc " + def.name() + ".";
        return true;
    }

    private boolean unequipSelectedSlot(Vault vault, List<Integer> visible) {
        if (visible.isEmpty()) {
            return false;
        }
        ItemDef def = defs.get(vault.bag().get(visible.get(selected)).itemId());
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

    private boolean handleClick(float w, float h, Vault vault, List<Integer> visible) {
        float[] screen = screenRect(w, h, sizeFactor);
        float mx = toDesignX(screen, Controls.mouseX());
        float my = toDesignY(screen, Controls.mouseY(h));
        float[] p = DESIGN_RECT;
        if (inside(closeRect(p), mx, my)) {
            close();
            return false;
        }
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
        int count = visible.size();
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
                    return twice && equipSelected(vault, visible);
                }
            }
        }
        if (inside(equipRect(p), mx, my)) {
            return equipSelected(vault, visible);
        }
        if (inside(discardRect(p), mx, my)) {
            notice = NOTICE_DISCARD;
            return false;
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
        List<OwnedItem> bag = vault.bag();
        List<Integer> visible = BagView.visibleIndices(bag, defs, tab);
        int count = visible.size();
        selected = clampSelection(selected, count);
        scrollRow = BagView.clampScroll(scrollRow, count);
        OwnedItem chosen = count > 0 ? bag.get(visible.get(selected)) : null;
        ItemDef chosenDef = chosen == null ? null : defs.get(chosen.itemId());
        Map<EquipSlot, ItemInstance> worn = worn(vault);
        ItemInstance equippedForChosen = chosenDef == null ? null : worn.get(chosenDef.slot());
        float mx = toDesignX(screen, Controls.mouseX());
        float my = toDesignY(screen, Controls.mouseY(h));
        Matrix4 previous = painter.batch.getProjectionMatrix().cpy();
        painter.batch.setProjectionMatrix(previous.cpy().translate(screen[0], screen[1], 0).scale(scale, scale, 1));
        useFonts(scale);
        painter.beginText();
        painter.batch.setColor(Color.WHITE);

        painter.batch.draw(skin.panelBg, p[0], p[1], p[2], p[3]);
        drawCloseButton(painter, p, mx, my);

        drawHeader(painter, p, vault);
        drawPaperdoll(painter, p, worn, portrait, mx, my);

        drawTabs(painter, p, mx, my);
        drawGrid(painter, p, bag, visible, count, mx, my);

        drawDetail(painter, p, bag, chosen, chosenDef, equippedForChosen);
        drawActions(painter, p, chosenDef, mx, my);

        drawMaterials(painter, p, vault);
        String footer = notice.isEmpty() ? FOOTER_HINT : notice;
        float[] mats = matsRect(p);
        painter.wrappedCentered(small, footer, mats[0] + INNER_PAD, mats[1] + 28, mats[2] - 2 * INNER_PAD,
                notice.isEmpty() ? MUTED : NOTICE);
        painter.batch.setColor(Color.WHITE);
        painter.endText();
        painter.batch.setProjectionMatrix(previous);
        resetFonts();
    }

    /** Lấy font đúng cỡ điểm ảnh trên màn hình ({@code px * scale}) rồi thu nhỏ về hệ tọa độ chuẩn. */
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

    /** Font được cache dùng chung với màn hình khác: trả tỉ lệ về 1 sau khi vẽ xong. */
    private void resetFonts() {
        small.getData().setScale(1f);
        normal.getData().setScale(1f);
        big.getData().setScale(1f);
    }

    // ---- Vẽ từng khu vực ----

    /** Nút đóng: khung tạm bằng ảnh slot, icon đóng vẽ đè lên. */
    private void drawCloseButton(Painter painter, float[] p, float mx, float my) {
        float[] r = closeRect(p);
        boolean hovered = inside(r, mx, my);
        painter.batch.setColor(hovered ? HOVER_TINT : Color.WHITE);
        painter.batch.draw(skin.slotBag, r[0], r[1], r[2], r[3]);
        float pad = 5;
        painter.batch.setColor(hovered ? Color.WHITE : UNSELECTED_TAB);
        painter.batch.draw(closeIcon, r[0] + pad, r[1] + pad, r[2] - 2 * pad, r[3] - 2 * pad);
        painter.batch.setColor(Color.WHITE);
    }

    private void drawHeader(Painter painter, float[] p, Vault vault) {
        float centerY = p[1] + p[3] * HEADER_FRAC;
        painter.centered(big, "TÚI ĐỒ", p[0], painter.capTop(big, centerY), p[2], Color.GOLD);
        float textY = painter.capTop(normal, centerY);
        float left = contentX(p) + INNER_PAD * 2;
        painter.text(normal, "Vàng: " + vault.gold(), left, textY, 260, Align.left, NOTICE);
        float right = closeRect(p)[0] - INNER_PAD;
        painter.text(normal, "Sức chứa: " + vault.bag().size() + "/" + capacity, right - 260, textY, 260,
                Align.right, WHITE_TEXT);
    }

    private void drawPaperdoll(Painter painter, float[] p, Map<EquipSlot, ItemInstance> worn,
                               AnimatedSprite portrait, float mx, float my) {
        float lx = leftX(p);
        float lw = leftW(p);
        float top = columnTop(p);
        painter.text(small, "TRANG BỊ", lx, top - 14, lw, Align.center, Color.GOLD);

        for (EquipSlot slot : EquipSlot.values()) {
            float[] r = slotRect(p, slot);
            ItemInstance item = worn.get(slot);
            boolean hovered = inside(r, mx, my) && item != null;

            painter.batch.setColor(hovered ? HOVER_TINT : Color.WHITE);
            painter.batch.draw(skin.slotEquip, r[0] - 1, r[1] - 1, r[2] + 2, r[3] + 2);
            if (item != null) {
                drawEdge(painter, r, hovered ? GOLD_ACTIVE : rarityColor(item.rarity()), EDGE);
            }

            if (item != null && item.def().icon() != null) {
                float off = (SLOT - SLOT_ICON) / 2;
                painter.batch.draw(assets.pixelImage(item.def().icon()), r[0] + off, r[1] + off, SLOT_ICON, SLOT_ICON);
            }

            boolean left = slotColumn(slot) == 0;
            float labelW = SLOT + 28;
            float labelX = left ? r[0] : r[0] + SLOT - labelW;
            painter.text(small, slotLabel(slot), labelX, r[1] - 4, labelW,
                    left ? Align.left : Align.right, MUTED);
        }

        float[] port = portraitRect(p);
        painter.batch.setColor(Color.WHITE);
        painter.batch.draw(skin.portraitFrame, port[0] - 1, port[1] - 1, port[2] + 2, port[3] + 2);
        drawPortrait(painter, port, portrait);

        float y = top - 244;
        float bottom = columnBottom(p) + 6;
        painter.text(small, "Chỉ số trang bị đang mặc", lx + 10, y, lw - 20, Align.left, Color.GOLD);
        y -= 20;
        Map<Stat, Double> total = totalStats(worn);
        if (total.isEmpty()) {
            painter.wrapped(small, "Chưa mặc trang bị. Chọn món trong túi rồi bấm Trang bị.",
                    lx + 10, y, lw - 20, DIM);
            return;
        }
        for (var e : total.entrySet()) {
            if (y < bottom) {
                break;
            }
            painter.text(small, ItemCompare.label(e.getKey()), lx + 10, y, lw - 20, Align.left,
                    WHITE_TEXT);
            painter.text(small, ItemCompare.format(e.getKey(), e.getValue()), lx + 10, y, lw - 20,
                    Align.right, GOOD);
            y -= 16;
        }
    }

    private void drawPortrait(Painter painter, float[] port, AnimatedSprite portrait) {
        if (portrait == null) {
            return;
        }
        var frame = portrait.animation("Idle").getKeyFrame((System.nanoTime() - startNanos) / 1e9f, true);
        float inner = port[2] - 8;
        float scale = Math.min(inner / portrait.frameWidth(), inner / portrait.frameHeight());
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
            Color tint = active ? HOVER_TINT : (hovered ? WHITE_TEXT : UNSELECTED_TAB);
            painter.batch.setColor(tint);
            painter.batch.draw(skin.tabFilter, r[0], r[1], r[2], r[3]);
            if (active) {
                painter.batch.setColor(GOLD_ACTIVE);
                painter.batch.draw(skin.pixel, r[0], r[1], r[2], EDGE);
            }
        }
        painter.batch.setColor(Color.WHITE);
        for (int i = 0; i < all.length; i++) {
            float[] r = tabRect(p, i);
            float centerY = r[1] + EDGE + (r[3] - EDGE) / 2;
            painter.centered(small, all[i].label, r[0], painter.capTop(small, centerY), r[2],
                    all[i] == tab ? Color.GOLD : WHITE_TEXT);
        }
    }

    private void drawGrid(Painter painter, float[] p, List<OwnedItem> bag, List<Integer> visible, int count,
                          float mx, float my) {
        for (int r = 0; r < BagView.ROWS; r++) {
            for (int c = 0; c < BagView.COLS; c++) {
                int pos = (scrollRow + r) * BagView.COLS + c;
                float[] cell = cellRect(p, r, c);

                if (pos >= count) {
                    if (count == 0) {
                        continue;
                    }
                    painter.batch.setColor(EMPTY_CELL_TINT);
                    painter.batch.draw(skin.slotBag, cell[0] - 1, cell[1] - 1, cell[2] + 2, cell[3] + 2);
                    painter.batch.setColor(Color.WHITE);
                    continue;
                }

                OwnedItem item = bag.get(visible.get(pos));
                boolean active = pos == selected;
                boolean hovered = inside(cell, mx, my);

                painter.batch.setColor(active || hovered ? HOVER_TINT : Color.WHITE);
                painter.batch.draw(skin.slotBag, cell[0] - 1, cell[1] - 1, cell[2] + 2, cell[3] + 2);
                drawEdge(painter, cell, active ? GOLD_ACTIVE : rarityColor(item.rarity()), EDGE);

                ItemDef def = defs.get(item.itemId());
                if (def != null && def.icon() != null) {
                    float off = (CELL - ICON_CELL) / 2;
                    painter.batch.setColor(Color.WHITE);
                    painter.batch.draw(assets.pixelImage(def.icon()), cell[0] + off, cell[1] + off, ICON_CELL,
                            ICON_CELL);
                }
                if (item.enhance() > 0) {
                    painter.batch.setColor(Color.WHITE);
                    painter.text(small, "+" + item.enhance(), cell[0] + 4, cell[1] + CELL - 4, CELL - 8,
                            Align.left, GOLD_ACTIVE);
                }
            }
        }
        painter.batch.setColor(Color.WHITE);

        if (count == 0) {
            String msg = bag.isEmpty() ? "Túi đồ trống. Trang bị chế tạo ở Lò rèn sẽ vào đây."
                    : "Không có món nào trong mục này.";
            painter.wrappedCentered(normal, msg, midX(p) + 10, columnTop(p) - TAB_H - 60, midW(p) - 20, MUTED);
        }

        int rows = BagView.rowsFor(count);
        if (rows > BagView.ROWS) {
            String page = "Hàng " + (scrollRow + 1) + "-" + Math.min(rows, scrollRow + BagView.ROWS) + " / " + rows;
            painter.centered(small, page, midX(p), columnBottom(p) + 20, midW(p), MUTED);
        }
    }

    private void drawDetail(Painter painter, float[] p, List<OwnedItem> bag, OwnedItem chosen, ItemDef def,
                            ItemInstance equipped) {
        float x = rightX(p);
        float rw = rightW(p);
        if (chosen == null) {
            float[] box = emptyBoxRect(p);
            painter.batch.setColor(EMPTY_CELL_TINT);
            painter.batch.draw(skin.slotBag, box[0], box[1], box[2], box[3]);
            painter.batch.setColor(Color.WHITE);
            String msg = bag.isEmpty() ? "Túi đồ trống." : "Chọn một món để xem chi tiết.";
            painter.wrappedCentered(small, msg, box[0] + 12, box[1] + box[3] / 2 + 14, box[2] - 24, MUTED);
            return;
        }

        float iconY = iconTop(p) - ICON_LARGE;
        float cx = x + rw / 2;
        Color rc = rarityColor(chosen.rarity());

        painter.batch.setColor(rc.r, rc.g, rc.b, 0.85f);
        painter.batch.draw(skin.rarityGlow, cx - GLOW_SIZE / 2, iconY - (GLOW_SIZE - ICON_LARGE) / 2,
                GLOW_SIZE, GLOW_SIZE);
        painter.batch.setColor(Color.WHITE);

        if (def != null && def.icon() != null) {
            painter.batch.draw(assets.pixelImage(def.icon()), cx - ICON_LARGE / 2, iconY, ICON_LARGE, ICON_LARGE);
        }

        painter.batch.draw(skin.detailDivider, x + 12, separatorY(p) - DIVIDER_H / 2, rw - 24, DIVIDER_H);

        String name = itemName(chosen.itemId()) + (chosen.enhance() > 0 ? " +" + chosen.enhance() : "");
        painter.wrappedCentered(normal, name, x + 8, iconY - 8, rw - 16, rc);
        String rarityLine = ItemCompare.rarityLabel(chosen.rarity());
        if (def != null && def.isConsumable()) {
            rarityLine += "  ·  Tiêu hao";
        }
        painter.centered(small, rarityLine, x, iconY - 58, rw, rc);

        ItemInstance candidate = Vault.instantiate(chosen, def);
        float left = x + 12;
        float width = rw - 24;
        float y = separatorY(p) - 14;
        float bottom = columnBottom(p) + ACTION_H * 2 + ACTION_GAP + 22;
        if (candidate != null) {
            String note = equipped == null ? "So với: ô này đang trống"
                    : "So với đang mặc: " + equipped.def().name();
            painter.text(small, note, left, y, width, Align.left, MUTED);
            y -= 22;
            for (ItemCompare.Line line : ItemCompare.compare(equipped, candidate)) {
                if (y < bottom) {
                    break;
                }
                if (line.current() == 0 && line.candidate() == 0) {
                    continue;
                }
                painter.text(small, ItemCompare.label(line.stat()), left, y, width, Align.left, WHITE_TEXT);
                painter.text(small, valueText(line, equipped != null), left, y, width, Align.right,
                        colorFor(line, equipped != null));
                y -= 18;
            }
        } else if (def != null && def.heal() > 0) {
            painter.text(small, "Hồi máu: " + Math.round(def.heal()), left, y, width, Align.left, GOOD);
            y -= 18;
        }
        if (!chosen.gems().isEmpty() && y >= bottom) {
            StringBuilder gems = new StringBuilder("Ngọc (" + chosen.gems().size() + "/" + maxSockets + "): ");
            for (String gem : chosen.gems()) {
                gems.append(itemName(gem)).append("  ");
            }
            painter.wrapped(small, gems.toString().trim(), left, y, width, CYAN);
        }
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
                equip[0], equip[1] + equip[3] / 2 + 6, equip[2], equipColor);
        painter.centered(normal, "VỨT BỎ", discard[0], discard[1] + discard[3] / 2 + 6, discard[2], DIM);
    }

    private void drawMaterials(Painter painter, float[] p, Vault vault) {
        float x = contentX(p) + 12;
        float[] matArea = matsRect(p);
        float top = matArea[1] + matArea[3];
        painter.text(normal, "Nguyên liệu", x, top - 10, 220, Align.left, Color.GOLD);
        Map<String, Integer> mats = new TreeMap<>(vault.materials());
        if (mats.isEmpty()) {
            painter.text(small, "Chưa có nguyên liệu.", x, top - 42,
                    contentW(p) - 24, Align.left, MUTED);
            return;
        }
        float colW = (contentW(p) - 24) / MAT_COLS;
        int i = 0;
        for (var e : mats.entrySet()) {
            if (i >= MAT_COLS) {
                break;
            }
            float cx = x + i * colW;
            float rowTop = top - 36;
            ItemDef def = defs.get(e.getKey());
            if (def != null && def.icon() != null) {
                painter.batch.setColor(Color.WHITE);
                painter.batch.draw(assets.pixelImage(def.icon()), cx, rowTop - ICON_MATERIAL, ICON_MATERIAL,
                        ICON_MATERIAL);
            }
            painter.text(small, itemName(e.getKey()), cx + ICON_MATERIAL + 6, rowTop + 2, colW - 40,
                    Align.left, WHITE_TEXT);
            painter.text(small, "x" + e.getValue(), cx + ICON_MATERIAL + 6, rowTop - 14, colW - 40,
                    Align.left, GOLD_ACTIVE);
            i++;
        }
    }

    /** Nét viền màu {@code t} px, vẽ trong phạm vi {@code r}. Gọi giữa batch. */
    private void drawEdge(Painter painter, float[] r, Color color, float t) {
        painter.batch.setColor(color);
        painter.batch.draw(skin.pixel, r[0], r[1], r[2], t);
        painter.batch.draw(skin.pixel, r[0], r[1] + r[3] - t, r[2], t);
        painter.batch.draw(skin.pixel, r[0], r[1], t, r[3]);
        painter.batch.draw(skin.pixel, r[0] + r[2] - t, r[1], t, r[3]);
        painter.batch.setColor(Color.WHITE);
    }

    // ---- Hình học dùng chung cho vẽ và nhận chuột ----

    /**
     * Vị trí khung trên màn hình, giữ đúng tỉ lệ ảnh nền, căn giữa. {@code sizeFactor} = 1 là cỡ lớn nhất vừa
     * màn hình; nhỏ hơn thì khung thu lại theo tỉ lệ đó.
     */
    static float[] screenRect(float w, float h, float sizeFactor) {
        float fit = Math.min((w - 2 * SCREEN_MARGIN) / DESIGN_W, (h - 2 * SCREEN_MARGIN) / DESIGN_H);
        float scale = Math.max(0.1f, fit * sizeFactor);
        float pw = DESIGN_W * scale;
        float ph = DESIGN_H * scale;
        return new float[] {(w - pw) / 2, (h - ph) / 2, pw, ph};
    }

    /** Đổi tọa độ chuột trên màn hình sang hệ tọa độ chuẩn của túi đồ. */
    static float toDesignX(float[] screen, float mx) {
        return (mx - screen[0]) * DESIGN_W / screen[2];
    }

    static float toDesignY(float[] screen, float my) {
        return (my - screen[1]) * DESIGN_H / screen[3];
    }

    /** Vùng nội dung trải ngang khung, trong viền trang trí hai bên. */
    private static float contentX(float[] p) {
        return p[0] + p[2] * CONTENT_X;
    }

    private static float contentW(float[] p) {
        return p[2] * CONTENT_FRAC_W;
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

    /** Chiều rộng ngăn giữa (tab và lưới). */
    private static float midW(float[] p) {
        return p[2] * MID_FRAC_W;
    }

    private static float rightX(float[] p) {
        return p[0] + p[2] * RIGHT_X;
    }

    private static float rightW(float[] p) {
        return p[2] * RIGHT_FRAC_W;
    }

    /** Nút đóng nằm trong dải tiêu đề, sát mép phải bên trong viền. */
    private static float[] closeRect(float[] p) {
        float x = contentX(p) + contentW(p) - INNER_PAD * 2 - CLOSE_SIZE;
        return new float[] {x, p[1] + p[3] * HEADER_FRAC - CLOSE_SIZE / 2, CLOSE_SIZE, CLOSE_SIZE};
    }

    private static float columnTop(float[] p) {
        return p[1] + p[3] * (1 - COLUMN_TOP_FRAC);
    }

    private static float columnBottom(float[] p) {
        return p[1] + p[3] * COLUMN_BOTTOM_FRAC;
    }

    /** Ngăn vật liệu ở đáy khung. */
    private static float[] matsRect(float[] p) {
        return new float[] {contentX(p), p[1] + p[3] * MATS_BOTTOM_FRAC, contentW(p), p[3] * MATS_H_FRAC};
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

    private static float[] slotRect(float[] p, EquipSlot slot) {
        boolean left = slotColumn(slot) == 0;
        float x = left ? leftX(p) + SLOT_INSET : leftX(p) + leftW(p) - SLOT_INSET - SLOT;
        float y = columnTop(p) - SLOT_FIRST_ROW - SLOT - slotRow(slot) * SLOT_PITCH;
        return new float[] {x, y, SLOT, SLOT};
    }

    private static float[] portraitRect(float[] p) {
        float[] first = slotRect(p, EquipSlot.WEAPON);
        float[] last = slotRect(p, EquipSlot.RING);
        float cx = leftX(p) + leftW(p) / 2;
        float cy = (first[1] + last[1] + SLOT) / 2;
        return new float[] {cx - PORTRAIT / 2, cy - PORTRAIT / 2, PORTRAIT, PORTRAIT};
    }

    private static float[] tabRect(float[] p, int index) {
        int n = BagView.Tab.values().length;
        float tabW = (midW(p) - 2 * INNER_PAD - TAB_GAP * (n - 1)) / n;
        return new float[] {midX(p) + INNER_PAD + index * (tabW + TAB_GAP), columnTop(p) - INNER_PAD - TAB_H, tabW,
                TAB_H};
    }

    private static float[] cellRect(float[] p, int row, int col) {
        float gridW = BagView.COLS * CELL + (BagView.COLS - 1) * CELL_GAP;
        float gridX = midX(p) + (midW(p) - gridW) / 2;
        float gridTop = columnTop(p) - INNER_PAD - TAB_H - GRID_TOP_GAP;
        return new float[] {gridX + col * (CELL + CELL_GAP), gridTop - (row + 1) * CELL - row * CELL_GAP, CELL, CELL};
    }

    private static float iconTop(float[] p) {
        return columnTop(p) - 12;
    }

    private static float separatorY(float[] p) {
        return iconTop(p) - ICON_LARGE - 70;
    }

    private static float[] emptyBoxRect(float[] p) {
        float areaBottom = columnBottom(p) + ACTION_H * 2 + ACTION_GAP + 22;
        float areaTop = columnTop(p) - 8;
        float h = 110;
        return new float[] {rightX(p) + 12, (areaBottom + areaTop) / 2 - h / 2, rightW(p) - 24, h};
    }

    private static float[] equipRect(float[] p) {
        return new float[] {rightX(p) + 12, columnBottom(p) + 8 + ACTION_H + ACTION_GAP, rightW(p) - 24, ACTION_H};
    }

    private static float[] discardRect(float[] p) {
        return new float[] {rightX(p) + 12, columnBottom(p) + 8, rightW(p) - 24, ACTION_H};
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
