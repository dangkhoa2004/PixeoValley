package com.pixeovalley.client.ui.panel;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Align;
import com.pixeovalley.core.data.GameData;
import com.pixeovalley.core.sim.Forge;
import com.pixeovalley.core.sim.ItemDef;
import com.pixeovalley.core.sim.ItemInstance;
import com.pixeovalley.core.sim.OwnedItem;
import com.pixeovalley.core.sim.Rarity;
import com.pixeovalley.core.sim.Recipe;
import com.pixeovalley.core.sim.Stat;
import com.pixeovalley.core.sim.Vault;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.TreeMap;
import com.pixeovalley.client.asset.GameAssets;
import com.pixeovalley.client.input.Controls;
import com.pixeovalley.client.ui.Painter;
import com.pixeovalley.client.ui.model.ItemCompare;
import com.pixeovalley.client.ui.widget.CloseButton;

/**
 * Lò rèn ở thế giới chính, mở từ nút Lò rèn. Bảy trạm: Chế tạo, Rèn, Ép ngọc, Giả kim, Chạm khắc, Khắc ấn, Giải trừ.
 *
 * <p>Bố cục ba cột trên nền 1040x640 (tỷ lệ ~30% / 36% / 34%): cột trái là danh sách công thức hoặc trang bị trong túi,
 * cột giữa là ô đích và các khe nạp nguyên liệu (hiển thị "đang có/cần"), cột phải là chỉ số trước → sau và nút hành động.
 * Mọi thao tác đi qua {@link Forge} với hiệu ứng 0.35s trước khi cập nhật {@link Vault}; sim là nguồn sự thật, phần kiểm
 * tra ở đây chỉ để hiển thị lý do và làm mờ nút. Esc hoặc bấm ra ngoài để đóng.
 */
public final class ForgePanel {

    private static final float PANEL_W = 1040;
    private static final float PANEL_H = 640;
    private static final float PAD = 20;
    private static final float CONTENT_W = PANEL_W - PAD * 2;
    private static final float COL_GAP = 14;
    private static final float COL_AVAIL = CONTENT_W - COL_GAP * 2;
    private static final float LEFT_W = COL_AVAIL * 0.30f;
    private static final float MID_W = COL_AVAIL * 0.36f;
    private static final float RIGHT_W = COL_AVAIL - LEFT_W - MID_W;

    /* Khoảng cách tính từ đỉnh bảng (hàng tab) và từ đáy bảng (nội dung, thanh tài nguyên, nút). */
    private static final float TAB_H = 30;
    private static final float TAB_GAP = 6;
    private static final float TAB_ROW1_OFFSET = 84;
    private static final float TAB_ROW2_OFFSET = 120;
    private static final float BODY_TOP_OFFSET = 140;
    private static final float BODY_BOTTOM = 92;
    private static final float BAR_Y = 44;
    private static final float BAR_H = 32;
    private static final float FOOTER_Y = 14;

    private static final float ROW_H = 60;
    private static final int VISIBLE_ROWS = 6;

    private static final float TARGET = 170;
    private static final float TARGET_TOP_GAP = 14;
    private static final float RAIL_DROP = 22;
    private static final float SLOT = 80;
    private static final float SLOT_GAP = 8;
    private static final float SLOT_TOP_GAP = 42;
    private static final int MAX_SLOTS = 4;

    private static final float ACTION_H = 44;
    private static final float ACTION_DURATION = 0.35f;
    private static final float POPUP_SECONDS = 2.0f;
    private static final float SPARK_SECONDS = 0.35f;

    private static final String HINT = "W/S hoặc Mũi tên: Chọn món  ·  A/D hoặc Trái/Phải: Đổi trạm  ·  "
            + "Enter: Thực hiện  ·  Esc: Đóng";

    /** Bảy trạm; hai hàng hiển thị, 4 trạm hàng trên và 3 trạm hàng dưới. */
    private enum Tab {
        CRAFT("Chế tạo", "[ CHẾ TẠO ]", "Rèn trang bị mới từ nguyên liệu theo công thức."),
        ENHANCE("Rèn", "[ CƯỜNG HÓA ]", "Nâng trang bị trong túi lên cấp +1. Mỗi cấp tốn nhiều hơn."),
        SOCKET("Ép ngọc", "[ ÉP NGỌC ]", "Bấm một ngọc bên dưới để khảm vào ô trống của trang bị."),
        ALCHEMY("Giả kim", "[ ĐIỀU CHẾ ]", "Chuyển hóa nguyên liệu sang loại khác theo công thức."),
        ENGRAVE("Chạm khắc", "[ CHẠM KHẮC ]", "Rút ngẫu nhiên một dòng chỉ số phụ. Đục lại sẽ thay dòng cũ."),
        INSCRIBE("Khắc ấn", "[ KHẮC ẤN ]", "Khắc một cổ ngữ lên trang bị. Mỗi trang bị chỉ có một cổ ngữ."),
        DISASSEMBLE("Giải trừ", "[ GIẢI TRỪ ]", "Phân rã trang bị thừa để lấy nguyên liệu. Không hoàn tác được.");

        public final String label;
        final String action;
        final String description;

        Tab(String label, String action, String description) {
            this.label = label;
            this.action = action;
            this.description = description;
        }
    }

    private static final Color GOLD_BORDER = new Color(1f, 0.85f, 0.3f, 1f);
    private static final Color GOLD_DIM = new Color(0.52f, 0.3f, 0.08f, 1f);
    private static final Color PANEL_FILL = new Color(0.08f, 0.06f, 0.07f, 1f);
    private static final Color ROW_FILL = new Color(0.11f, 0.09f, 0.11f, 0.92f);
    private static final Color ROW_SELECTED = new Color(0.28f, 0.2f, 0.1f, 0.95f);
    private static final Color DETAIL_FILL = new Color(0.05f, 0.045f, 0.07f, 0.94f);
    private static final Color SLOT_EDGE = new Color(0.4f, 0.32f, 0.2f, 1f);
    private static final Color RAIL = new Color(1f, 0.72f, 0.25f, 0.55f);
    private static final Color MUTED = new Color(0.7f, 0.7f, 0.75f, 1f);
    private static final Color TEXT = new Color(0.92f, 0.92f, 0.95f, 1f);
    private static final Color OK = new Color(0.6f, 1f, 0.65f, 1f);
    private static final Color LACK = new Color(1f, 0.5f, 0.45f, 1f);
    private static final Color GOOD = new Color(0.45f, 0.95f, 0.5f, 1f);
    private static final Color BAD = new Color(1f, 0.45f, 0.4f, 1f);
    private static final Color NOTICE = new Color(1f, 0.85f, 0.4f, 1f);
    private static final Color HAMMER_HEAD = new Color(0.75f, 0.78f, 0.85f, 1f);
    private static final Color FORGE_FIRE = new Color(0.95f, 0.45f, 0.1f, 1f);
    private static final Color SPARK = new Color(1f, 0.8f, 0.3f, 1f);
    private static final Color BUTTON_DARK = new Color(0.3f, 0.16f, 0.06f, 1f);
    private static final Color BUTTON_BUSY = new Color(0.12f, 0.08f, 0.05f, 1f);
    private static final Color BUTTON_OFF = new Color(0.12f, 0.12f, 0.14f, 1f);
    private static final Color BUTTON_OFF_EDGE = new Color(0.35f, 0.35f, 0.38f, 1f);

    /* Màu độ hiếm dùng chung (Lò rèn, Túi đồ, HUD): COMMON #A0A0A0, RARE #4DA6FF, EPIC #C060FF, LEGENDARY #FFA500. */
    private static final Color COMMON_COLOR = Color.valueOf("A0A0A0");
    private static final Color UNCOMMON_COLOR = new Color(0.45f, 0.9f, 0.45f, 1f);
    private static final Color RARE_COLOR = new Color(0.302f, 0.651f, 1f, 1f);
    private static final Color EPIC_COLOR = new Color(0.753f, 0.376f, 1f, 1f);
    private static final Color LEGENDARY_COLOR = new Color(1f, 0.647f, 0f, 1f);

    /** Một khe nạp ở cột giữa: icon, dòng số lượng và trạng thái nổi bật. */
    private record Slot(String icon, String caption, Color color, boolean focused) {
    }

    /** Một dòng văn bản ở cột phải; {@code small} chọn cỡ chữ nhỏ. */
    private record Line(String text, boolean small, Color color) {
    }

    /** Một dòng trong danh sách cột trái. */
    private record Row(String name, String icon, Rarity rarity, String badge, String status, Color statusColor) {
    }

    private final Forge forge;
    private final CloseButton closeButton;
    private final List<Recipe> recipes;
    private final Map<String, ItemDef> defs = new HashMap<>();
    private final GameAssets assets;
    private final TextureRegion background;
    private final Random random = new Random();
    private final List<Spark> sparks = new ArrayList<>();

    private boolean open;
    private Tab tab = Tab.CRAFT;
    private int selected;
    private int scroll;
    /** Ô ngọc đang chọn ở trạm Ép ngọc; cổ ngữ đang chọn ở trạm Khắc ấn. */
    private int focusGem;
    private int runeChoice;
    /** Trang bị đang chờ xác nhận giải trừ lần hai; -1 nếu không có. */
    private int armed = -1;
    private String notice = "";
    private float lastMouseX = -1;
    private float lastMouseY = -1;

    /** Thời gian đã chạy của hiệu ứng thao tác; -1 nghĩa là không có thao tác nào. */
    private float actionTime = -1;
    private int actionHits;
    private Tab pendingTab;
    private int pendingIndex;
    private int pendingOption;

    /** Thời gian đang hiện popup nhận đồ; -1 nghĩa là không có popup. */
    private float popupTime = -1;
    private Recipe popupRecipe;

    public ForgePanel(GameAssets assets, GameData data, TextureRegion closeIcon) {
        this.assets = assets;
        this.closeButton = new CloseButton(closeIcon);
        this.forge = new Forge(data.forge());
        this.recipes = data.recipes();
        for (ItemDef def : data.items()) {
            defs.put(def.id(), def);
        }
        this.background = coverCrop(assets.image("ui/forge_ground.png"), PANEL_W, PANEL_H);
    }

    public boolean isOpen() {
        return open;
    }

    public void open() {
        open = true;
        selected = 0;
        scroll = 0;
        armed = -1;
        notice = "";
    }

    void close() {
        open = false;
        actionTime = -1;
        popupTime = -1;
        popupRecipe = null;
        sparks.clear();
    }

    // ---- Xử lý nhập liệu ----

    /** Xử lý input khi bảng mở. Thao tác đổi vault sau hiệu ứng 0.35s; popup chỉ đóng bằng phím hoặc chuột. */
    public void update(Controls c, float w, float h, Vault vault, float dt) {
        if (!open) {
            return;
        }
        if (actionTime >= 0) {
            advanceAction(dt, vault, w, h);
            return;
        }
        if (popupTime >= 0) {
            popupTime += dt;
            if (c.confirm || c.cancel || c.click || popupTime >= POPUP_SECONDS) {
                popupTime = -1;
                popupRecipe = null;
            }
            return;
        }
        if (c.cancel) {
            close();
            return;
        }
        if (c.left) {
            switchTab(-1);
        }
        if (c.right) {
            switchTab(1);
        }
        int count = rowCount(vault);
        float mx = Controls.mouseX();
        float my = Controls.mouseY(h);
        if (mx != lastMouseX || my != lastMouseY) {
            lastMouseX = mx;
            lastMouseY = my;
            int hover = rowAt(panelRect(w, h), mx, my, count);
            if (hover >= 0) {
                select(hover);
            }
        }
        if (c.up) {
            select(Math.max(0, selected - 1));
        }
        if (c.down) {
            select(Math.min(Math.max(0, count - 1), selected + 1));
        }
        ensureVisible(count);
        if (c.confirm) {
            activate(vault);
        }
        if (!c.click) {
            return;
        }
        float[] p = panelRect(w, h);
        if (CloseButton.hit(p, mx, my)) {
            close();
            return;
        }
        for (int i = 0; i < Tab.values().length; i++) {
            if (inside(tabRect(w, h, i), mx, my)) {
                setTab(Tab.values()[i]);
                return;
            }
        }
        int row = rowAt(p, mx, my, count);
        if (row >= 0) {
            select(row);
            return;
        }
        if (inside(actionRect(p), mx, my)) {
            activate(vault);
            return;
        }
        if (tab == Tab.SOCKET || tab == Tab.INSCRIBE) {
            List<Slot> slots = buildSlots(vault);
            for (int i = 0; i < slots.size(); i++) {
                if (inside(slotRect(p, slots.size(), i), mx, my)) {
                    if (tab == Tab.SOCKET) {
                        focusGem = i;
                    } else {
                        runeChoice = i;
                    }
                    activate(vault);
                    return;
                }
            }
        }
        if (!inside(p, mx, my)) {
            close();
        }
    }

    private void switchTab(int step) {
        Tab[] all = Tab.values();
        setTab(all[Math.floorMod(tab.ordinal() + step, all.length)]);
    }

    private void setTab(Tab next) {
        tab = next;
        selected = 0;
        scroll = 0;
        armed = -1;
        focusGem = 0;
        runeChoice = 0;
        notice = "";
    }

    private void select(int index) {
        if (index != selected) {
            selected = index;
            armed = -1;
        }
    }

    /** Giữ mục đang chọn nằm trong khung cuộn và không vượt quá danh sách. */
    private void ensureVisible(int count) {
        if (count == 0) {
            selected = 0;
            scroll = 0;
            return;
        }
        selected = Math.min(selected, count - 1);
        if (selected < scroll) {
            scroll = selected;
        }
        if (selected >= scroll + VISIBLE_ROWS) {
            scroll = selected - VISIBLE_ROWS + 1;
        }
        scroll = Math.max(0, Math.min(scroll, Math.max(0, count - VISIBLE_ROWS)));
    }

    /** Enter: thực hiện thao tác của mục đang chọn. Giải trừ cần xác nhận lần hai. */
    private void activate(Vault vault) {
        int count = rowCount(vault);
        if (count == 0 || selected >= count) {
            notice = emptyHint();
            return;
        }
        if (tab == Tab.DISASSEMBLE && armed != selected) {
            armed = selected;
            notice = "Nhấn lần nữa để giải trừ. Trang bị và dòng chỉ số sẽ mất vĩnh viễn.";
            return;
        }
        startAction(vault, tab, selected, optionFor(tab));
    }

    private int optionFor(Tab t) {
        return switch (t) {
            case SOCKET -> focusGem;
            case INSCRIBE -> runeChoice;
            default -> 0;
        };
    }

    private void startAction(Vault vault, Tab t, int index, int option) {
        String reason = blocker(vault, t, index, option);
        if (reason != null) {
            notice = reason;
            return;
        }
        armed = -1;
        pendingTab = t;
        pendingIndex = index;
        pendingOption = option;
        actionTime = 0;
        actionHits = 0;
        notice = "";
        sparks.clear();
    }

    /** Hiệu ứng 0.35s: ba nhịp đập bắn tia lửa lên nút; hết thời gian thì gọi sim. */
    private void advanceAction(float dt, Vault vault, float w, float h) {
        actionTime += dt;
        float[] b = actionRect(panelRect(w, h));
        while (actionHits < 3 && actionTime >= (actionHits + 1) * ACTION_DURATION / 4f) {
            actionHits++;
            spawnSparks(b[0] + b[2] * actionHits / 4f, b[1] + b[3]);
        }
        for (Spark s : sparks) {
            s.x += s.vx * dt;
            s.y += s.vy * dt;
            s.vy -= 600 * dt;
            s.age += dt;
        }
        sparks.removeIf(s -> s.age > SPARK_SECONDS);
        if (actionTime >= ACTION_DURATION) {
            Tab t = pendingTab;
            int index = pendingIndex;
            int option = pendingOption;
            actionTime = -1;
            sparks.clear();
            execute(vault, t, index, option);
            ensureVisible(rowCount(vault));
        }
    }

    private void spawnSparks(float x, float y) {
        for (int i = 0; i < 10; i++) {
            Spark s = new Spark();
            s.x = x;
            s.y = y;
            s.vx = (random.nextFloat() - 0.5f) * 260;
            s.vy = 60 + random.nextFloat() * 180;
            sparks.add(s);
        }
    }

    /** Gọi sim cho thao tác đã qua hiệu ứng, rồi báo kết quả. */
    private void execute(Vault vault, Tab t, int index, int option) {
        switch (t) {
            case CRAFT -> {
                Recipe recipe = recipeAt(index);
                Forge.Result result = forge.craft(vault, recipe);
                if (result == Forge.Result.OK) {
                    notice = itemName(recipe.outputId()) + " đã vào túi đồ.";
                    popupRecipe = recipe;
                    popupTime = 0;
                } else {
                    notice = describe(result, "");
                }
            }
            case ENHANCE -> notice = describe(forge.enhance(vault, index), "Đã rèn thêm một cấp.");
            case SOCKET -> {
                String gem = forge.config().gems().get(option).materialId();
                notice = describe(forge.socket(vault, index, gem), "Đã ép " + itemName(gem) + " vào ô ngọc.");
            }
            case ALCHEMY -> notice = describe(forge.transmute(vault, index), "Đã điều chế nguyên liệu.");
            case ENGRAVE -> {
                Forge.Result result = forge.engrave(vault, index, random);
                notice = describe(result, "Chạm khắc xong: " + engravingText(vault, index) + ".");
            }
            case INSCRIBE -> {
                Forge.Rune rune = runeAt(option).orElse(null);
                if (rune == null) {
                    notice = "Chưa chọn cổ ngữ.";
                } else {
                    notice = describe(forge.inscribe(vault, index, rune.id()), "Đã khắc " + rune.name() + ".");
                }
            }
            case DISASSEMBLE -> {
                notice = describe(forge.disassemble(vault, index), "Đã giải trừ, nguyên liệu vào kho.");
                armed = -1;
            }
        }
    }

    private static String describe(Forge.Result result, String success) {
        return switch (result) {
            case OK -> success;
            case NO_RECIPE -> "Công thức không tồn tại.";
            case NO_ITEM -> "Chưa có trang bị được chọn.";
            case NOT_ENOUGH_GOLD -> "Không đủ vàng.";
            case NOT_ENOUGH_MATERIALS -> "Không đủ nguyên liệu.";
            case MAX_LEVEL -> "Trang bị đã đạt cấp rèn tối đa.";
            case SOCKETS_FULL -> "Trang bị đã đủ ô ngọc.";
            case NOT_A_GEM -> "Nguyên liệu này không dùng làm ngọc được.";
            case NO_OPTION -> "Chưa mở chạm khắc.";
            case ALREADY_INSCRIBED -> "Trang bị đã có cổ ngữ.";
        };
    }

    /**
     * Lý do thao tác chưa làm được ngay (hiển thị và làm mờ nút), hoặc null nếu làm được. Sim vẫn kiểm tra lại
     * khi thực hiện.
     */
    private String blocker(Vault vault, Tab t, int index, int option) {
        switch (t) {
            case CRAFT -> {
                Recipe recipe = recipeAt(index);
                return recipe == null ? "Công thức không tồn tại." : lackReason(vault, recipe);
            }
            case ALCHEMY -> {
                Forge.Transmute tr = transmuteAt(index);
                if (tr == null) {
                    return "Công thức không tồn tại.";
                }
                if (vault.gold() < forge.price(tr.gold())) {
                    return "Không đủ vàng.";
                }
                return vault.hasMaterials(tr.from()) ? null : "Không đủ nguyên liệu.";
            }
            case ENGRAVE -> {
                Forge.Engrave rule = forge.config().engrave();
                if (rule.pool().isEmpty()) {
                    return "Chưa mở chạm khắc.";
                }
            }
            default -> {
            }
        }
        OwnedItem item = bagItem(vault, index);
        if (item == null) {
            return "Chưa có trang bị được chọn.";
        }
        switch (t) {
            case ENHANCE -> {
                int level = item.enhance();
                if (level >= forge.config().maxEnhance()) {
                    return "Trang bị đã đạt cấp rèn tối đa.";
                }
                if (vault.gold() < forge.enhancePrice(level)) {
                    return "Không đủ vàng.";
                }
                return vault.hasMaterials(scaled(forge.config().enhanceMaterials(), level + 1))
                        ? null : "Không đủ nguyên liệu.";
            }
            case SOCKET -> {
                List<Forge.Gem> gems = forge.config().gems();
                if (option < 0 || option >= gems.size()) {
                    return "Chưa chọn ngọc.";
                }
                if (item.gems().size() >= forge.config().maxSockets()) {
                    return "Trang bị đã đủ ô ngọc.";
                }
                return vault.materials().getOrDefault(gems.get(option).materialId(), 0) >= 1
                        ? null : "Không đủ nguyên liệu.";
            }
            case ENGRAVE -> {
                Forge.Engrave rule = forge.config().engrave();
                if (vault.gold() < forge.price(rule.gold())) {
                    return "Không đủ vàng.";
                }
                return vault.hasMaterials(rule.materials()) ? null : "Không đủ nguyên liệu.";
            }
            case INSCRIBE -> {
                Optional<Forge.Rune> rune = runeAt(option);
                if (rune.isEmpty()) {
                    return "Chưa chọn cổ ngữ.";
                }
                if (item.extra(OwnedItem.Kind.RUNE).isPresent()) {
                    return "Trang bị đã có cổ ngữ.";
                }
                if (vault.gold() < forge.price(rune.get().gold())) {
                    return "Không đủ vàng.";
                }
                return vault.hasMaterials(rune.get().materials()) ? null : "Không đủ nguyên liệu.";
            }
            default -> {
                return null;
            }
        }
    }

    // ---- Dữ liệu hiển thị ----

    private int rowCount(Vault vault) {
        return switch (tab) {
            case CRAFT -> recipes.size();
            case ALCHEMY -> forge.config().transmutes().size();
            default -> vault.bag().size();
        };
    }

    private Recipe recipeAt(int index) {
        return index >= 0 && index < recipes.size() ? recipes.get(index) : null;
    }

    private Forge.Transmute transmuteAt(int index) {
        List<Forge.Transmute> list = forge.config().transmutes();
        return index >= 0 && index < list.size() ? list.get(index) : null;
    }

    private Optional<Forge.Rune> runeAt(int index) {
        List<Forge.Rune> list = forge.config().runes();
        return index >= 0 && index < list.size() ? Optional.of(list.get(index)) : Optional.empty();
    }

    private static OwnedItem bagItem(Vault vault, int index) {
        return vault.bagItem(index).orElse(null);
    }

    private ItemDef defOf(String id) {
        return defs.get(id);
    }

    private String iconOf(String id) {
        ItemDef def = defs.get(id);
        return def == null ? null : def.icon();
    }

    private String itemName(String id) {
        ItemDef def = defs.get(id);
        return def == null ? id : def.name();
    }

    private String emptyHint() {
        return tab == Tab.CRAFT ? "Không có công thức."
                : tab == Tab.ALCHEMY ? "Chưa có công thức giả kim."
                : "Túi đồ trống. Hãy chế tạo trang bị ở trạm Chế tạo trước.";
    }

    private String engravingText(Vault vault, int index) {
        return bagItem(vault, index) == null ? "" : bagItem(vault, index).extra(OwnedItem.Kind.ENGRAVING)
                .map(b -> signed(b.stat(), b.value()) + " " + ItemCompare.label(b.stat())).orElse("");
    }

    /** Lý do chưa chế tạo được công thức (thiếu nguyên liệu hoặc vàng), hoặc null nếu đủ. */
    private String lackReason(Vault vault, Recipe recipe) {
        if (!vault.hasMaterials(recipe.inputs())) {
            return "Không đủ nguyên liệu.";
        }
        if (vault.gold() < forge.price(recipe.gold())) {
            return "Không đủ vàng.";
        }
        return null;
    }

    private static Map<String, Integer> scaled(Map<String, Integer> base, int factor) {
        Map<String, Integer> out = new LinkedHashMap<>();
        base.forEach((id, n) -> out.put(id, n * factor));
        return out;
    }

    /** Màu theo độ hiếm, dùng cho tên vật phẩm, nhãn và viền thẻ. */
    /** Hệ số nhân giá vàng (ví dụ 0.8 khi nghề Thợ Rèn giảm 20%); giá hiển thị và giá trả luôn khớp nhau. */
    public void setGoldMultiplier(double multiplier) {
        forge.setGoldMultiplier(multiplier);
    }

    public static Color rarityColor(Rarity rarity) {
        return switch (rarity) {
            case COMMON -> COMMON_COLOR;
            case UNCOMMON -> UNCOMMON_COLOR;
            case RARE -> RARE_COLOR;
            case EPIC -> EPIC_COLOR;
            case LEGENDARY -> LEGENDARY_COLOR;
        };
    }

    private static String signed(Stat stat, double value) {
        return (value < 0 ? "" : "+") + ItemCompare.format(stat, value);
    }

    // ---- Vẽ ----

    public void draw(Painter painter, float w, float h, Vault vault) {
        if (!open) {
            return;
        }
        float[] p = panelRect(w, h);
        painter.fill(p[0] - 2, p[1] - 2, p[2] + 4, p[3] + 4, GOLD_BORDER);
        painter.fill(p[0], p[1], p[2], p[3], PANEL_FILL);
        drawBackground(painter, p);
        closeButton.draw(painter, p);

        drawTabs(painter, w, h);
        drawList(painter, p, vault);
        drawMiddle(painter, p, vault);
        drawDetail(painter, p, vault);
        drawAction(painter, p, vault);
        drawResources(painter, p, vault);

        painter.beginText();
        painter.centered(painter.big, "LÒ RÈN", p[0], p[1] + p[3] - 40, p[2], Color.GOLD);
        painter.wrappedCentered(painter.small, HINT, p[0] + 16, p[1] + FOOTER_Y, p[2] - 32, MUTED);
        painter.endText();

        if (popupTime >= 0 && popupRecipe != null) {
            drawPopup(painter, w, h);
        }
    }

    private void drawBackground(Painter painter, float[] p) {
        painter.beginText();
        painter.batch.setColor(0.3f, 0.3f, 0.3f, 1f);
        painter.batch.draw(background, p[0], p[1], p[2], p[3]);
        painter.batch.setColor(Color.WHITE);
        painter.endText();
    }

    private void drawTabs(Painter painter, float w, float h) {
        for (int i = 0; i < Tab.values().length; i++) {
            float[] r = tabRect(w, h, i);
            boolean active = Tab.values()[i] == tab;
            painter.fill(r[0], r[1], r[2], r[3], active ? ROW_SELECTED : ROW_FILL);
            if (active) {
                painter.fill(r[0], r[1], r[2], 3, GOLD_BORDER);
            }
        }
        painter.beginText();
        for (int i = 0; i < Tab.values().length; i++) {
            float[] r = tabRect(w, h, i);
            boolean active = Tab.values()[i] == tab;
            painter.centered(painter.normal, Tab.values()[i].label, r[0], r[1] + r[3] / 2 + 6, r[2],
                    active ? Color.GOLD : Color.WHITE);
        }
        painter.endText();
    }

    // ---- Cột trái: danh sách ----

    private void drawList(Painter painter, float[] p, Vault vault) {
        int count = rowCount(vault);
        if (count == 0) {
            painter.beginText();
            painter.wrappedCentered(painter.normal, emptyHint(), leftX(p) + 12, bodyTop(p) - 60, LEFT_W - 24, MUTED);
            painter.endText();
            return;
        }
        int shown = Math.min(VISIBLE_ROWS, count - scroll);
        for (int i = 0; i < shown; i++) {
            int index = scroll + i;
            drawRow(painter, vault, index, listRect(p, i), index == selected);
        }
        if (count > VISIBLE_ROWS) {
            painter.beginText();
            painter.text(painter.small, "Hiển thị " + (scroll + 1) + "–" + (scroll + shown) + " / " + count
                    + "   (W/S để cuộn)", leftX(p), p[1] + BODY_BOTTOM + 8, LEFT_W, Align.left, MUTED);
            painter.endText();
        }
    }

    private void drawRow(Painter painter, Vault vault, int index, float[] r, boolean selectedRow) {
        Row row = rowInfo(vault, index);
        drawCard(painter, r, row.rarity(), selectedRow);
        painter.beginText();
        if (row.icon() != null) {
            painter.batch.draw(assets.pixelImage(row.icon()), r[0] + 10, r[1] + (r[3] - 32) / 2, 32, 32);
        }
        Color rc = rarityColor(row.rarity());
        painter.text(painter.normal, fit(row.name(), 20), r[0] + 52, r[1] + r[3] - 20, r[2] - 110, Align.left, rc);
        painter.text(painter.small, row.badge(), r[0], r[1] + r[3] - 18, r[2] - 8, Align.right, rc);
        painter.text(painter.small, fit(row.status(), 34), r[0] + 52, r[1] + 10, r[2] - 60, Align.left,
                row.statusColor());
        painter.endText();
    }

    private Row rowInfo(Vault vault, int index) {
        switch (tab) {
            case CRAFT -> {
                Recipe recipe = recipes.get(index);
                boolean ready = lackReason(vault, recipe) == null;
                return new Row(itemName(recipe.outputId()), iconOf(recipe.outputId()), recipe.rarity(),
                        recipe.rarity().name(),
                        forge.price(recipe.gold()) + " vàng  ·  " + (ready ? "Đủ nguyên liệu" : "Còn thiếu"),
                        ready ? OK : LACK);
            }
            case ALCHEMY -> {
                Forge.Transmute tr = transmuteAt(index);
                boolean ready = blocker(vault, tab, index, 0) == null;
                String to = tr.to().keySet().stream().findFirst().orElse(null);
                return new Row(tr.name(), iconOf(to), Rarity.COMMON, "GIẢ KIM",
                        forge.price(tr.gold()) + " vàng  ·  " + (ready ? "Đủ nguyên liệu" : "Còn thiếu"),
                        ready ? OK : LACK);
            }
            default -> {
                OwnedItem item = vault.bag().get(index);
                String name = itemName(item.itemId()) + (item.enhance() > 0 ? "  +" + item.enhance() : "");
                String status;
                Color color = MUTED;
                switch (tab) {
                    case ENHANCE -> {
                        if (item.enhance() >= forge.config().maxEnhance()) {
                            status = "Đã đạt cấp rèn tối đa";
                        } else {
                            boolean ready = blocker(vault, tab, index, 0) == null;
                            status = "Rèn +" + (item.enhance() + 1) + ": "
                                    + forge.enhancePrice(item.enhance()) + " vàng";
                            color = ready ? OK : LACK;
                        }
                    }
                    case SOCKET -> status = "Ô ngọc " + item.gems().size() + "/" + forge.config().maxSockets()
                            + (item.gems().isEmpty() ? "" : "  ·  " + gemNames(item));
                    case ENGRAVE -> status = item.extra(OwnedItem.Kind.ENGRAVING)
                            .map(b -> "Dòng phụ: " + signed(b.stat(), b.value()) + " " + ItemCompare.label(b.stat()))
                            .orElse("Chưa có dòng chạm khắc");
                    case INSCRIBE -> status = item.extra(OwnedItem.Kind.RUNE)
                            .map(b -> "Cổ ngữ: " + runeName(b.source())).orElse("Chưa khắc cổ ngữ");
                    default -> status = "Giải trừ để lấy lại nguyên liệu";
                }
                return new Row(name, iconOf(item.itemId()), item.rarity(), item.rarity().name(), status, color);
            }
        }
    }

    /** Cắt chuỗi quá dài để một dòng không tràn khỏi thẻ (BitmapFont không tự xuống dòng khi vẽ một dòng). */
    private static String fit(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max - 3) + "...";
    }

    private String gemNames(OwnedItem item) {
        StringBuilder sb = new StringBuilder();
        for (String gem : item.gems()) {
            if (sb.length() > 0) {
                sb.append(", ");
            }
            sb.append(itemName(gem));
        }
        return sb.toString();
    }

    private String runeName(String runeId) {
        return forge.rune(runeId).map(Forge.Rune::name).orElse(runeId);
    }

    /** Thẻ danh sách: viền theo độ hiếm (EPIC thêm ánh tím nhẹ), nền sáng hơn khi được chọn. */
    private static void drawCard(Painter painter, float[] r, Rarity rarity, boolean selected) {
        if (rarity == Rarity.EPIC) {
            painter.fill(r[0] - 3, r[1] - 3, r[2] + 6, r[3] + 6, withAlpha(EPIC_COLOR, 0.14f));
        }
        painter.fill(r[0] - 1, r[1] - 1, r[2] + 2, r[3] + 2,
                rarity == Rarity.COMMON ? new Color(0.3f, 0.3f, 0.36f, 1f) : withAlpha(rarityColor(rarity), 0.7f));
        painter.fill(r[0], r[1], r[2], r[3], selected ? ROW_SELECTED : ROW_FILL);
        if (selected) {
            painter.fill(r[0], r[1], 3, r[3], GOLD_BORDER);
        }
    }

    // ---- Cột giữa: ô đích, đường ray, khe nạp ----

    private void drawMiddle(Painter painter, float[] p, Vault vault) {
        float[] tr = targetRect(p);
        Rarity rarity = targetRarity(vault);
        String icon = targetIcon(vault);
        if (rarity == Rarity.EPIC) {
            painter.fill(tr[0] - 8, tr[1] - 8, tr[2] + 16, tr[3] + 16, withAlpha(EPIC_COLOR, 0.12f));
        }
        painter.fill(tr[0] - 2, tr[1] - 2, tr[2] + 4, tr[3] + 4, rarity == null ? SLOT_EDGE : rarityColor(rarity));
        painter.fill(tr[0], tr[1], tr[2], tr[3], DETAIL_FILL);
        if (icon != null) {
            painter.beginText();
            float size = 128;
            painter.batch.draw(assets.pixelImage(icon), tr[0] + (tr[2] - size) / 2, tr[1] + (tr[3] - size) / 2, size,
                    size);
            painter.endText();
        }

        List<Slot> slots = buildSlots(vault);
        int n = slots.size();
        if (n > 0) {
            float busY = tr[1] - RAIL_DROP;
            float cx = tr[0] + tr[2] / 2;
            painter.fill(cx - 1.5f, busY, 3, tr[1] - busY, RAIL);
            float first = slotRect(p, n, 0)[0] + SLOT / 2;
            float last = slotRect(p, n, n - 1)[0] + SLOT / 2;
            painter.fill(first - 1.5f, busY, last - first + 3, 3, RAIL);
            for (int i = 0; i < n; i++) {
                float[] s = slotRect(p, n, i);
                float sx = s[0] + SLOT / 2;
                painter.fill(sx - 1.5f, s[1] + SLOT, 3, busY - (s[1] + SLOT), RAIL);
            }
        }
        for (int i = 0; i < n; i++) {
            drawSlot(painter, slots.get(i), slotRect(p, n, i));
        }

        painter.beginText();
        if (!notice.isEmpty()) {
            painter.wrappedCentered(painter.small, notice, midX(p) + 12, p[1] + BODY_BOTTOM + 80, MID_W - 24, NOTICE);
        }
        painter.wrappedCentered(painter.small, tab.description, midX(p) + 12, p[1] + BODY_BOTTOM + 14, MID_W - 24,
                MUTED);
        painter.endText();
    }

    private void drawSlot(Painter painter, Slot slot, float[] r) {
        painter.fill(r[0] - 1, r[1] - 1, r[2] + 2, r[3] + 2, slot.focused() ? GOLD_BORDER : SLOT_EDGE);
        painter.fill(r[0], r[1], r[2], r[3], ROW_FILL);
        painter.beginText();
        if (slot.icon() != null) {
            painter.batch.draw(assets.pixelImage(slot.icon()), r[0] + (SLOT - 40) / 2, r[1] + SLOT - 8 - 40, 40, 40);
        }
        painter.centered(painter.small, slot.caption(), r[0], r[1] + 12, SLOT, slot.color());
        painter.endText();
    }

    /** Khe nạp theo trạm: nguyên liệu cần (kèm vàng), ngọc, cổ ngữ hoặc nguyên liệu thu hồi. */
    private List<Slot> buildSlots(Vault vault) {
        List<Slot> slots = new ArrayList<>();
        switch (tab) {
            case CRAFT -> {
                Recipe recipe = recipeAt(selected);
                if (recipe != null) {
                    addMaterialSlots(slots, vault, recipe.inputs());
                    addGoldSlot(slots, vault, forge.price(recipe.gold()));
                }
            }
            case ENHANCE -> {
                OwnedItem item = bagItem(vault, selected);
                if (item != null) {
                    addMaterialSlots(slots, vault, scaled(forge.config().enhanceMaterials(), item.enhance() + 1));
                    addGoldSlot(slots, vault, forge.enhancePrice(item.enhance()));
                }
            }
            case ALCHEMY -> {
                Forge.Transmute tr = transmuteAt(selected);
                if (tr != null) {
                    addMaterialSlots(slots, vault, tr.from());
                    addGoldSlot(slots, vault, forge.price(tr.gold()));
                }
            }
            case ENGRAVE -> {
                Forge.Engrave rule = forge.config().engrave();
                addMaterialSlots(slots, vault, rule.materials());
                addGoldSlot(slots, vault, forge.price(rule.gold()));
            }
            case SOCKET -> {
                List<Forge.Gem> gems = forge.config().gems();
                for (int i = 0; i < gems.size() && i < MAX_SLOTS; i++) {
                    int owned = vault.materials().getOrDefault(gems.get(i).materialId(), 0);
                    slots.add(new Slot(iconOf(gems.get(i).materialId()), "x" + owned,
                            owned > 0 ? OK : MUTED, i == focusGem));
                }
            }
            case INSCRIBE -> {
                List<Forge.Rune> runes = forge.config().runes();
                for (int i = 0; i < runes.size() && i < MAX_SLOTS; i++) {
                    Forge.Rune rune = runes.get(i);
                    slots.add(new Slot("ui/essence.png", signed(rune.stat(), rune.value()), TEXT, i == runeChoice));
                }
            }
            case DISASSEMBLE -> {
                OwnedItem item = bagItem(vault, selected);
                if (item != null) {
                    for (Map.Entry<String, Integer> e : refundOf(item).entrySet()) {
                        if (slots.size() < MAX_SLOTS) {
                            slots.add(new Slot(iconOf(e.getKey()), "+" + e.getValue(), GOOD, false));
                        }
                    }
                }
            }
        }
        return slots;
    }

    private void addMaterialSlots(List<Slot> slots, Vault vault, Map<String, Integer> needed) {
        for (Map.Entry<String, Integer> e : needed.entrySet()) {
            if (slots.size() >= MAX_SLOTS - 1) {
                return;
            }
            int have = vault.materials().getOrDefault(e.getKey(), 0);
            slots.add(new Slot(iconOf(e.getKey()), have + "/" + e.getValue(), have >= e.getValue() ? OK : LACK,
                    false));
        }
    }

    private void addGoldSlot(List<Slot> slots, Vault vault, long gold) {
        if (slots.size() >= MAX_SLOTS) {
            return;
        }
        slots.add(new Slot("ui/coin.png", vault.gold() + "/" + gold, vault.gold() >= gold ? OK : LACK, false));
    }

    /** Nguyên liệu thu hồi khi giải trừ: theo độ hiếm, cộng mỗi ngọc một đơn vị. */
    private Map<String, Integer> refundOf(OwnedItem item) {
        Map<String, Integer> refund = new LinkedHashMap<>(forge.config().disassemble()
                .getOrDefault(item.rarity(), Map.of()));
        for (String gem : item.gems()) {
            refund.merge(gem, 1, Integer::sum);
        }
        return refund;
    }

    private String targetIcon(Vault vault) {
        return switch (tab) {
            case CRAFT -> {
                Recipe r = recipeAt(selected);
                yield r == null ? null : iconOf(r.outputId());
            }
            case ALCHEMY -> {
                Forge.Transmute tr = transmuteAt(selected);
                yield tr == null ? null : iconOf(tr.to().keySet().stream().findFirst().orElse(null));
            }
            default -> {
                OwnedItem item = bagItem(vault, selected);
                yield item == null ? null : iconOf(item.itemId());
            }
        };
    }

    private Rarity targetRarity(Vault vault) {
        return switch (tab) {
            case CRAFT -> {
                Recipe r = recipeAt(selected);
                yield r == null ? null : r.rarity();
            }
            case ALCHEMY -> null;
            default -> {
                OwnedItem item = bagItem(vault, selected);
                yield item == null ? null : item.rarity();
            }
        };
    }

    // ---- Cột phải: chi tiết, chỉ số trước → sau ----

    private void drawDetail(Painter painter, float[] p, Vault vault) {
        float rx = rightX(p);
        float top = bodyTop(p);
        float bottom = p[1] + BODY_BOTTOM;
        painter.fill(rx, bottom, RIGHT_W, top - bottom, DETAIL_FILL);
        painter.frame(rx, bottom, RIGHT_W, top - bottom, 1, GOLD_DIM);

        List<Line> lines = detailLines(vault);
        float x = rx + 14;
        float tw = RIGHT_W - 28;
        float cy = top - 14;
        float minY = bottom + ACTION_H + 14;
        painter.beginText();
        for (Line line : lines) {
            BitmapFont font = line.small() ? painter.small : painter.normal;
            if (cy < minY) {
                break;
            }
            painter.wrapped(font, line.text(), x, cy, tw, line.color());
            cy -= painter.measureHeight(font, line.text(), tw) + (line.small() ? 8 : 12);
        }
        painter.endText();
    }

    private List<Line> detailLines(Vault vault) {
        List<Line> out = new ArrayList<>();
        switch (tab) {
            case CRAFT -> craftDetail(vault, out);
            case ENHANCE -> enhanceDetail(vault, out);
            case SOCKET -> socketDetail(vault, out);
            case ALCHEMY -> alchemyDetail(vault, out);
            case ENGRAVE -> engraveDetail(vault, out);
            case INSCRIBE -> inscribeDetail(vault, out);
            case DISASSEMBLE -> disassembleDetail(vault, out);
        }
        return out;
    }

    private void craftDetail(Vault vault, List<Line> out) {
        Recipe recipe = recipeAt(selected);
        ItemDef def = recipe == null ? null : defOf(recipe.outputId());
        if (recipe == null || def == null) {
            return;
        }
        ItemInstance preview = ItemInstance.of(def, recipe.rarity());
        Color rc = rarityColor(recipe.rarity());
        out.add(new Line(def.name(), false, rc));
        out.add(new Line(recipe.rarity().name() + "  ·  " + ItemCompare.rarityLabel(recipe.rarity()), true, rc));
        out.add(new Line("Chỉ số trước → sau (so với trang bị đang mặc):", true, MUTED));

        ItemInstance equipped = vault.loadoutItem(def.slot())
                .map(o -> Vault.instantiate(o, defOf(o.itemId())))
                .orElse(null);
        if (equipped == null) {
            out.add(new Line("Chưa có trang bị cùng ô để so sánh.", true, MUTED));
            addCompare(out, Map.of(), preview.stats());
        } else {
            out.add(new Line("Đang mặc: " + equipped.def().name(), true, MUTED));
            addCompare(out, equipped.stats(), preview.stats());
        }
    }

    private void enhanceDetail(Vault vault, List<Line> out) {
        OwnedItem item = bagItem(vault, selected);
        ItemDef def = item == null ? null : defOf(item.itemId());
        if (item == null || def == null) {
            return;
        }
        Color rc = rarityColor(item.rarity());
        out.add(new Line(def.name() + (item.enhance() > 0 ? "  +" + item.enhance() : ""), false, rc));
        out.add(new Line(item.rarity().name() + "  ·  Cấp +" + item.enhance() + "/" + forge.config().maxEnhance(),
                true, rc));
        ItemInstance before = Vault.instantiate(item, def);
        if (item.enhance() >= forge.config().maxEnhance()) {
            out.add(new Line("Đã đạt cấp rèn tối đa; không thể rèn thêm.", true, MUTED));
            return;
        }
        ItemInstance after = Vault.instantiate(item.withEnhance(item.enhance() + 1), def);
        out.add(new Line("Cấp: +" + item.enhance() + " → +" + (item.enhance() + 1), true, TEXT));
        addCompare(out, before.stats(), after.stats());
    }

    private void socketDetail(Vault vault, List<Line> out) {
        OwnedItem item = bagItem(vault, selected);
        ItemDef def = item == null ? null : defOf(item.itemId());
        if (item == null || def == null) {
            return;
        }
        Color rc = rarityColor(item.rarity());
        out.add(new Line(def.name(), false, rc));
        out.add(new Line("Ô ngọc " + item.gems().size() + "/" + forge.config().maxSockets()
                + (item.gems().isEmpty() ? "" : "  ·  Đã khảm: " + gemNames(item)), true, MUTED));
        ItemInstance before = Vault.instantiate(item, def);
        List<Forge.Gem> gems = forge.config().gems();
        ItemInstance after = before;
        if (focusGem >= 0 && focusGem < gems.size()) {
            Forge.Gem gem = gems.get(focusGem);
            out.add(new Line("Ngọc chọn: " + itemName(gem.materialId()) + " (" + signed(gem.stat(), gem.value())
                    + " " + ItemCompare.label(gem.stat()) + ")", true, TEXT));
            if (item.gems().size() < forge.config().maxSockets()) {
                after = Vault.instantiate(item.withGem(gem.materialId(), gem.stat(), gem.value()), def);
            }
        }
        addCompare(out, before.stats(), after.stats());
    }

    private void alchemyDetail(Vault vault, List<Line> out) {
        Forge.Transmute tr = transmuteAt(selected);
        if (tr == null) {
            return;
        }
        out.add(new Line(tr.name(), false, TEXT));
        out.add(new Line("Nguyên liệu cần:", true, MUTED));
        for (Map.Entry<String, Integer> e : tr.from().entrySet()) {
            int have = vault.materials().getOrDefault(e.getKey(), 0);
            out.add(new Line("   " + itemName(e.getKey()) + " (" + have + "/" + e.getValue() + ")", true,
                    have >= e.getValue() ? OK : LACK));
        }
        out.add(new Line("   Vàng (" + vault.gold() + "/" + forge.price(tr.gold()) + ")", true,
                vault.gold() >= forge.price(tr.gold()) ? OK : LACK));
        out.add(new Line("Nhận được:", true, MUTED));
        for (Map.Entry<String, Integer> e : tr.to().entrySet()) {
            out.add(new Line("   " + e.getValue() + " × " + itemName(e.getKey()), true, GOOD));
        }
    }

    private void engraveDetail(Vault vault, List<Line> out) {
        OwnedItem item = bagItem(vault, selected);
        ItemDef def = item == null ? null : defOf(item.itemId());
        if (item == null || def == null) {
            return;
        }
        out.add(new Line(def.name(), false, rarityColor(item.rarity())));
        Optional<OwnedItem.Bonus> current = item.extra(OwnedItem.Kind.ENGRAVING);
        out.add(new Line(current.map(b -> "Dòng hiện tại: " + signed(b.stat(), b.value()) + " "
                + ItemCompare.label(b.stat())).orElse("Chưa có dòng chạm khắc."), true,
                current.isPresent() ? TEXT : MUTED));
        Forge.Engrave rule = forge.config().engrave();
        if (rule.pool().isEmpty()) {
            out.add(new Line("Chạm khắc chưa được mở.", true, LACK));
            return;
        }
        out.add(new Line("Có thể rút ngẫu nhiên:", true, MUTED));
        for (Forge.StatRoll roll : rule.pool()) {
            out.add(new Line("   " + signed(roll.stat(), roll.value()) + " " + ItemCompare.label(roll.stat()), true,
                    TEXT));
        }
        out.add(new Line("Đục lại sẽ thay dòng hiện tại.", true, MUTED));
        long engraveGold = forge.price(rule.gold());
        out.add(new Line("Chi phí: " + engraveGold + " vàng (" + vault.gold() + "/" + engraveGold + ")", true,
                vault.gold() >= forge.price(rule.gold()) ? OK : LACK));
    }

    private void inscribeDetail(Vault vault, List<Line> out) {
        OwnedItem item = bagItem(vault, selected);
        ItemDef def = item == null ? null : defOf(item.itemId());
        if (item == null || def == null) {
            return;
        }
        out.add(new Line(def.name(), false, rarityColor(item.rarity())));
        Optional<OwnedItem.Bonus> current = item.extra(OwnedItem.Kind.RUNE);
        if (current.isPresent()) {
            out.add(new Line("Đã có cổ ngữ: " + runeName(current.get().source()) + ". Mỗi trang bị chỉ có một cổ ngữ.",
                    true, MUTED));
            return;
        }
        Optional<Forge.Rune> chosen = runeAt(runeChoice);
        if (chosen.isEmpty()) {
            return;
        }
        Forge.Rune rune = chosen.get();
        out.add(new Line("Cổ ngữ chọn: " + rune.name(), true, TEXT));
        ItemInstance before = Vault.instantiate(item, def);
        ItemInstance after = Vault.instantiate(item.withExtra(new OwnedItem.Bonus(OwnedItem.Kind.RUNE, rune.id(),
                rune.stat(), rune.value())), def);
        addCompare(out, before.stats(), after.stats());
        long runeGold = forge.price(rune.gold());
        out.add(new Line("Chi phí: " + runeGold + " vàng (" + vault.gold() + "/" + runeGold + ")", true,
                vault.gold() >= forge.price(rune.gold()) ? OK : LACK));
        for (Map.Entry<String, Integer> e : rune.materials().entrySet()) {
            int have = vault.materials().getOrDefault(e.getKey(), 0);
            out.add(new Line("   " + itemName(e.getKey()) + " (" + have + "/" + e.getValue() + ")", true,
                    have >= e.getValue() ? OK : LACK));
        }
    }

    private void disassembleDetail(Vault vault, List<Line> out) {
        OwnedItem item = bagItem(vault, selected);
        ItemDef def = item == null ? null : defOf(item.itemId());
        if (item == null || def == null) {
            return;
        }
        out.add(new Line(def.name(), false, rarityColor(item.rarity())));
        out.add(new Line("Thu hồi khi giải trừ:", true, MUTED));
        Map<String, Integer> refund = refundOf(item);
        if (refund.isEmpty()) {
            out.add(new Line("   Không thu hồi được nguyên liệu.", true, LACK));
        }
        for (Map.Entry<String, Integer> e : refund.entrySet()) {
            out.add(new Line("   " + e.getValue() + " × " + itemName(e.getKey()), true, GOOD));
        }
        out.add(new Line("Trang bị và các dòng chỉ số sẽ mất vĩnh viễn.", true, LACK));
    }

    /** Dòng "Tên: trước → sau (+chênh lệch)" cho mọi chỉ số có ở một trong hai phía. */
    private static void addCompare(List<Line> out, Map<Stat, Double> before, Map<Stat, Double> after) {
        EnumSet<Stat> stats = EnumSet.noneOf(Stat.class);
        stats.addAll(before.keySet());
        stats.addAll(after.keySet());
        if (stats.isEmpty()) {
            out.add(new Line("Không có chỉ số.", true, MUTED));
            return;
        }
        for (Stat stat : stats) {
            double b = before.getOrDefault(stat, 0.0);
            double a = after.getOrDefault(stat, 0.0);
            double delta = a - b;
            boolean same = Math.abs(delta) < 1e-9;
            Color color = same ? TEXT : (delta > 0 ? GOOD : BAD);
            String tail = same ? "" : "  (" + ItemCompare.signedDelta(stat, delta) + ")";
            out.add(new Line(ItemCompare.label(stat) + ": " + signed(stat, b) + " → " + signed(stat, a) + tail, true,
                    color));
        }
    }

    private void drawAction(Painter painter, float[] p, Vault vault) {
        float[] b = actionRect(p);
        boolean busy = actionTime >= 0;
        int count = rowCount(vault);
        boolean ready = !busy && count > 0 && blocker(vault, tab, selected, optionFor(tab)) == null;
        String label = tab == Tab.DISASSEMBLE && armed == selected && count > 0 ? "[ NHẤN LẦN NỮA ]" : tab.action;

        painter.fill(b[0] - 2, b[1] - 2, b[2] + 4, b[3] + 4, busy || ready ? GOLD_BORDER : BUTTON_OFF_EDGE);
        painter.fill(b[0], b[1], b[2], b[3], busy ? BUTTON_BUSY : (ready ? BUTTON_DARK : BUTTON_OFF));
        if (busy) {
            painter.fill(b[0], b[1], b[2] * Math.min(1f, actionTime / ACTION_DURATION), b[3], FORGE_FIRE);
            float hx = b[0] + b[2] * Math.min(1f, actionTime / ACTION_DURATION);
            painter.fill(hx - 8, b[1] + b[3] - 6, 16, 8, HAMMER_HEAD);
            for (Spark s : sparks) {
                painter.fill(s.x, s.y, 4, 4, withAlpha(SPARK, 1f - s.age / SPARK_SECONDS));
            }
        }
        painter.beginText();
        if (busy) {
            painter.centered(painter.small, "ĐANG XỬ LÝ...", b[0], b[1] + b[3] / 2 + painter.small.getCapHeight() / 2,
                    b[2], TEXT);
        } else {
            painter.centered(painter.normal, label, b[0], b[1] + b[3] / 2 + painter.normal.getCapHeight() / 2, b[2],
                    ready ? Color.WHITE : new Color(0.55f, 0.55f, 0.6f, 1f));
        }
        painter.endText();
    }

    /** Thanh tài nguyên: vàng và các nguyên liệu hiện có, cập nhật ngay sau mỗi thao tác. */
    private void drawResources(Painter painter, float[] p, Vault vault) {
        float x = p[0] + PAD;
        float y = p[1] + BAR_Y;
        painter.fill(x - 1, y - 1, CONTENT_W + 2, BAR_H + 2, GOLD_DIM);
        painter.fill(x, y, CONTENT_W, BAR_H, ROW_FILL);
        float cy = y + BAR_H / 2;

        painter.beginText();
        float cx = x + 12;
        painter.batch.draw(assets.pixelImage("ui/coin.png"), cx, cy - 10, 20, 20);
        cx += 26;
        String gold = "Vàng: " + vault.gold();
        painter.text(painter.small, gold, cx, painter.capTop(painter.small, cy), 300, Align.left, NOTICE);
        cx += painter.width(painter.small, gold) + 24;
        if (vault.materials().isEmpty()) {
            painter.text(painter.small, "Chưa có nguyên liệu", cx, painter.capTop(painter.small, cy), 300, Align.left,
                    MUTED);
        }
        for (Map.Entry<String, Integer> e : new TreeMap<>(vault.materials()).entrySet()) {
            String icon = iconOf(e.getKey());
            if (icon != null) {
                painter.batch.draw(assets.pixelImage(icon), cx, cy - 10, 20, 20);
            }
            cx += 26;
            String text = itemName(e.getKey()) + " " + e.getValue();
            painter.text(painter.small, text, cx, painter.capTop(painter.small, cy), 300, Align.left, TEXT);
            cx += painter.width(painter.small, text) + 22;
        }
        painter.endText();
    }

    private void drawPopup(Painter painter, float w, float h) {
        float bw = 360;
        float bh = 170;
        float x = w / 2 - bw / 2;
        float y = h / 2 - bh / 2;
        Color rc = rarityColor(popupRecipe.rarity());
        painter.fill(x - 2, y - 2, bw + 4, bh + 4, rc);
        painter.fill(x, y, bw, bh, new Color(0.05f, 0.045f, 0.07f, 0.98f));

        ItemDef def = defs.get(popupRecipe.outputId());
        float blink = ((int) (popupTime * 6)) % 2 == 0 ? 1f : 0.35f;
        painter.beginText();
        if (def != null) {
            painter.batch.setColor(1f, 1f, 1f, blink);
            painter.batch.draw(assets.pixelImage(def.icon()), w / 2 - 32, y + bh - 20 - 64, 64, 64);
            painter.batch.setColor(Color.WHITE);
        }
        painter.centered(painter.normal, "Chế tạo thành công: " + itemName(popupRecipe.outputId()) + "!", x, y + 52,
                bw, rc);
        painter.centered(painter.small, popupRecipe.rarity().name() + "  ·  Enter để tiếp tục", x, y + 22, bw, MUTED);
        painter.endText();
    }

    // ---- Hình học dùng chung cho vẽ và nhận chuột ----

    /** Khung chữ nhật của bảng, căn giữa màn hình. */
    private static float[] panelRect(float w, float h) {
        return new float[] {w / 2 - PANEL_W / 2, h / 2 - PANEL_H / 2, PANEL_W, PANEL_H};
    }

    private static float bodyTop(float[] p) {
        return p[1] + p[3] - BODY_TOP_OFFSET;
    }

    private static float leftX(float[] p) {
        return p[0] + PAD;
    }

    private static float midX(float[] p) {
        return p[0] + PAD + LEFT_W + COL_GAP;
    }

    private static float rightX(float[] p) {
        return midX(p) + MID_W + COL_GAP;
    }

    /** Hàng tab: bốn ô trên, ba ô dưới (căn giữa), cùng kích thước ô. */
    private static float[] tabRect(float w, float h, int index) {
        float[] p = panelRect(w, h);
        int row = index < 4 ? 0 : 1;
        int col = row == 0 ? index : index - 4;
        int cols = row == 0 ? 4 : 3;
        float cellW = (CONTENT_W - TAB_GAP * 3) / 4;
        float rowW = cols * cellW + (cols - 1) * TAB_GAP;
        float startX = p[0] + PAD + (CONTENT_W - rowW) / 2;
        float y = p[1] + p[3] - (row == 0 ? TAB_ROW1_OFFSET : TAB_ROW2_OFFSET);
        return new float[] {startX + col * (cellW + TAB_GAP), y, cellW, TAB_H};
    }

    /** Hàng công thức/trang bị thứ {@code i} trong khung cuộn của cột trái. */
    private static float[] listRect(float[] p, int i) {
        float top = bodyTop(p) - i * ROW_H;
        return new float[] {leftX(p), top - ROW_H + 6, LEFT_W, ROW_H - 6};
    }

    private static float[] targetRect(float[] p) {
        float top = bodyTop(p) - TARGET_TOP_GAP;
        return new float[] {midX(p) + (MID_W - TARGET) / 2, top - TARGET, TARGET, TARGET};
    }

    /** Khe nạp thứ {@code i} trong {@code n} khe, căn giữa cột giữa dưới ô đích. */
    private static float[] slotRect(float[] p, int n, int i) {
        float total = n * SLOT + (n - 1) * SLOT_GAP;
        float x = midX(p) + (MID_W - total) / 2 + i * (SLOT + SLOT_GAP);
        float top = bodyTop(p) - TARGET_TOP_GAP - TARGET - SLOT_TOP_GAP;
        return new float[] {x, top - SLOT, SLOT, SLOT};
    }

    private static float[] actionRect(float[] p) {
        return new float[] {rightX(p) + 12, p[1] + BODY_BOTTOM, RIGHT_W - 24, ACTION_H};
    }

    private int rowAt(float[] p, float mx, float my, int count) {
        int shown = Math.min(VISIBLE_ROWS, count - scroll);
        for (int i = 0; i < shown; i++) {
            if (inside(listRect(p, i), mx, my)) {
                return scroll + i;
            }
        }
        return -1;
    }

    private static boolean inside(float[] r, float mx, float my) {
        return mx >= r[0] && mx <= r[0] + r[2] && my >= r[1] && my <= r[1] + r[3];
    }

    private static Color withAlpha(Color c, float alpha) {
        return new Color(c.r, c.g, c.b, alpha);
    }

    /** Cắt ảnh nền theo tỉ lệ khung (cover), giữ phần giữa, để lấp kín bảng mà không méo. */
    private static TextureRegion coverCrop(TextureRegion src, float dw, float dh) {
        int sw = src.getRegionWidth();
        int sh = src.getRegionHeight();
        float target = dw / dh;
        int cw = sw;
        int ch = sh;
        if ((float) sw / sh > target) {
            cw = Math.round(sh * target);
        } else {
            ch = Math.round(sw / target);
        }
        return new TextureRegion(src, (sw - cw) / 2, (sh - ch) / 2, cw, ch);
    }

    /** Tia lửa pixel bắn ra khi búa chạm đe. */
    private static final class Spark {
        float x;
        float y;
        float vx;
        float vy;
        float age;
    }
}
