package com.pixeovalley.client.ui.panel;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.Align;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.pixeovalley.client.config.Action;
import com.pixeovalley.client.config.DisplaySettings;
import com.pixeovalley.client.config.GameSettings;
import com.pixeovalley.client.input.Controls;
import com.pixeovalley.client.persistence.SettingsStore;
import com.pixeovalley.client.ui.Painter;
import com.pixeovalley.client.ui.widget.ConfirmDialog;

/**
 * Bảng cài đặt dạng cuộn giấy cổ, dùng chung cho menu chính và menu tạm dừng.
 *
 * <p>Nửa trên: hai cột cân đối. Trái là "Hiển thị & âm thanh", phải là "Trải nghiệm & giao diện".
 * Nửa dưới: sơ đồ bàn phím thu nhỏ (các phím đang gán được tô màu theo nhóm, hành động đang gán
 * nhấp nháy) và bảng gán phím hai cột. Dưới cùng là nút khôi phục mặc định.
 *
 * <p>Điều khiển: lên/xuống đổi mục (theo thứ tự: cài đặt, phím, khôi phục); trái/phải chỉnh giá trị;
 * Enter đổi; ESC đóng. Chuột: bấm vào mục. Khi gán phím, nhấn phím mới; ESC để hủy.
 */
public final class SettingsPanel {

    /** Các mục cài đặt (không gồm khôi phục mặc định, vốn là một nút riêng). */
    enum Setting {
        MASTER_VOLUME("Âm lượng chung"),
        SFX_VOLUME("Âm hiệu ứng"),
        FULLSCREEN("Toàn màn hình"),
        RESOLUTION("Độ phân giải"),
        UI_SCALE("Cỡ giao diện"),
        VSYNC("Đồng bộ dọc (VSync)"),
        SHOW_FPS("Hiện FPS"),
        DAMAGE_NUMBERS("Hiện số sát thương"),
        MINIMAP("Hiện bản đồ nhỏ"),
        LIGHTING("Ánh sáng ngày đêm");

        final String label;

        Setting(String label) {
            this.label = label;
        }
    }

    /** Một phím trên sơ đồ: mã phím, nhãn, vị trí (cột, hàng tính theo đơn vị phím) và độ rộng. */
    private record Cap(int key, String label, float col, int row, float width) {
    }

    private static final List<Cap> CAPS = List.of(
            new Cap(Input.Keys.ESCAPE, "Esc", 0, 0, 1),
            new Cap(Input.Keys.NUM_1, "1", 1.5f, 0, 1),
            new Cap(Input.Keys.NUM_2, "2", 2.5f, 0, 1),
            new Cap(Input.Keys.NUM_3, "3", 3.5f, 0, 1),
            new Cap(Input.Keys.NUM_4, "4", 4.5f, 0, 1),
            new Cap(Input.Keys.NUM_5, "5", 5.5f, 0, 1),
            new Cap(Input.Keys.NUM_6, "6", 6.5f, 0, 1),
            new Cap(Input.Keys.TAB, "Tab", 0, 1, 1.5f),
            new Cap(Input.Keys.Q, "Q", 1.5f, 1, 1),
            new Cap(Input.Keys.W, "W", 2.5f, 1, 1),
            new Cap(Input.Keys.E, "E", 3.5f, 1, 1),
            new Cap(Input.Keys.R, "R", 4.5f, 1, 1),
            new Cap(Input.Keys.A, "A", 1.75f, 2, 1),
            new Cap(Input.Keys.S, "S", 2.75f, 2, 1),
            new Cap(Input.Keys.D, "D", 3.75f, 2, 1),
            new Cap(Input.Keys.F, "F", 4.75f, 2, 1),
            new Cap(Input.Keys.ENTER, "Enter", 10.5f, 2, 2.5f),
            new Cap(Input.Keys.Z, "Z", 2.25f, 3, 1),
            new Cap(Input.Keys.X, "X", 3.25f, 3, 1),
            new Cap(Input.Keys.C, "C", 4.25f, 3, 1));

    private static final int SETTING_COUNT = Setting.values().length;
    private static final int ACTION_COUNT = Action.values().length;
    private static final int RESET_INDEX = SETTING_COUNT + ACTION_COUNT;
    private static final int ITEM_COUNT = RESET_INDEX + 1;
    /** Bảng phím tắt hai cột; số hàng mỗi cột đủ chứa mọi hành động. */
    private static final int ACTIONS_PER_COLUMN = (Action.values().length + 1) / 2;
    /** Cột trái "Hiển thị & âm thanh" có 5 mục, cột phải có phần còn lại. */
    private static final int SETTINGS_PER_COLUMN = 5;
    private static final float VOLUME_STEP = 0.1f;

    private static final Color PARCH = new Color(0.90f, 0.82f, 0.64f, 0.97f);
    private static final Color PARCH_EDGE = new Color(0.74f, 0.61f, 0.40f, 1f);
    private static final Color ROLL = new Color(0.45f, 0.28f, 0.12f, 1f);
    private static final Color BROWN = new Color(0.36f, 0.22f, 0.09f, 1f);
    private static final Color LINE = new Color(0.55f, 0.40f, 0.22f, 0.7f);
    private static final Color ROW = new Color(0.96f, 0.91f, 0.76f, 0.9f);
    private static final Color ROW_FOCUS = new Color(1f, 0.94f, 0.66f, 1f);
    private static final Color GOLD_DARK = new Color(0.72f, 0.46f, 0.1f, 1f);
    private static final Color TEXT = new Color(0.22f, 0.13f, 0.05f, 1f);
    private static final Color VALUE = new Color(0.45f, 0.12f, 0.05f, 1f);
    private static final Color KEY_DIM = new Color(0.78f, 0.72f, 0.6f, 1f);
    private static final Color KEY_GOLD = new Color(1f, 0.8f, 0.2f, 1f);
    private static final Color SHADOW = new Color(0, 0, 0, 0.45f);

    private final SettingsStore store;
    private final ConfirmDialog confirm = new ConfirmDialog();
    private int focus;
    /** Hành động đang chờ phím mới; null nếu không đang gán. */
    private Action listening;
    private float time;

    public SettingsPanel(SettingsStore store) {
        this.store = store;
    }

    /** Đưa con trỏ về mục đầu và hủy việc gán phím dở dang, dùng mỗi khi mở lại bảng. */
    public void reset() {
        focus = 0;
        listening = null;
    }

    /** Xử lý input của một khung hình. Trả về true nếu người chơi đóng bảng. */
    public boolean update(Controls c, float w, float h) {
        if (confirm.isOpen()) {
            confirm.update(c, w, h);
            return false;
        }
        if (listening != null) {
            if (c.typedKey >= 0) {
                if (c.typedKey != Input.Keys.ESCAPE) {
                    store.keys().bind(listening, c.typedKey);
                    store.save();
                }
                listening = null;
            }
            return false;
        }
        if (c.click && !clickVolumeArrow(w, h, Controls.mouseX(), Controls.mouseY(h))) {
            int hit = itemAt(w, h, Controls.mouseX(), Controls.mouseY(h));
            if (hit >= 0) {
                focus = hit;
                // Bấm vào thân dòng âm lượng chỉ chọn dòng; chỉnh âm lượng bằng hai nút < >.
                if (!isVolume(hit)) {
                    activate(focus);
                }
            }
        }
        if (c.up) {
            focus = Math.floorMod(focus - 1, ITEM_COUNT);
        }
        if (c.down) {
            focus = Math.floorMod(focus + 1, ITEM_COUNT);
        }
        if (c.left) {
            adjust(focus, -1);
        }
        if (c.right) {
            adjust(focus, +1);
        }
        if (c.confirm) {
            activate(focus);
        }
        return c.cancel;
    }

    private void activate(int index) {
        if (index == RESET_INDEX) {
            confirm.ask("Khôi phục toàn bộ cài đặt và phím tắt về mặc định?",
                    "Vàng, tiến trình và kho đồ không bị ảnh hưởng.", "Khôi phục", "Hủy",
                    ConfirmDialog.Kind.DANGER, this::resetAll);
            return;
        }
        if (index >= SETTING_COUNT) {
            listening = Action.values()[index - SETTING_COUNT];
            return;
        }
        // Enter ở thanh âm lượng: tăng một nấc và dừng ở 100%. Muốn giảm thì dùng mũi tên trái.
        adjust(index, 1);
    }

    private void adjust(int index, int dir) {
        if (index >= SETTING_COUNT) {
            return;
        }
        GameSettings s = store.settings();
        switch (Setting.values()[index]) {
            case MASTER_VOLUME -> setVolume(Setting.MASTER_VOLUME, s.masterVolume() + dir * VOLUME_STEP);
            case SFX_VOLUME -> setVolume(Setting.SFX_VOLUME, s.sfxVolume() + dir * VOLUME_STEP);
            case FULLSCREEN -> {
                s.setFullscreen(!s.fullscreen());
                DisplaySettings.apply(s);
            }
            case RESOLUTION -> {
                s.setResolutionIndex(s.resolutionIndex() + dir);
                DisplaySettings.apply(s);
            }
            case VSYNC -> {
                s.setVsync(!s.vsync());
                DisplaySettings.apply(s);
            }
            case UI_SCALE -> s.setUiScaleIndex(s.uiScaleIndex() + dir);
            case SHOW_FPS -> s.setShowFps(!s.showFps());
            case DAMAGE_NUMBERS -> s.setDamageNumbers(!s.damageNumbers());
            case MINIMAP -> s.setMinimap(!s.minimap());
            case LIGHTING -> s.setLighting(!s.lighting());
        }
        store.save();
    }

    private void setVolume(Setting which, double value) {
        double rounded = Math.round(Math.max(0, Math.min(1, value)) * 10) / 10.0;
        if (which == Setting.MASTER_VOLUME) {
            store.settings().setMasterVolume(rounded);
        } else {
            store.settings().setSfxVolume(rounded);
        }
        store.save();
    }

    private void resetAll() {
        store.settings().copyFrom(new GameSettings());
        store.keys().resetToDefaults();
        DisplaySettings.apply(store.settings());
    }

    // ---------- Vẽ ----------

    /** Vẽ cuộn giấy ở giữa màn hình. Tự mở và đóng vùng vẽ chữ của Painter. */
    public void draw(Painter p, float w, float h) {
        time += Gdx.graphics.getDeltaTime();
        Geo g = geo(w, h);
        float top = g.top();
        float blink = 0.5f + 0.5f * MathUtils.sin(time * 6f);
        Map<Integer, Action> bound = boundKeys();
        Action listeningKey = listening;

        // Lớp hình khối: bóng, giấy, thanh cuộn, ô mục và phím. Vẽ trước để chữ nằm trên.
        p.fill(g.px() + 8, g.py() - 8, g.pw(), g.ph(), SHADOW);
        p.fill(g.px(), g.py(), g.pw(), g.ph(), PARCH);
        p.frame(g.px(), g.py(), g.pw(), g.ph(), 3, BROWN);
        p.fill(g.px(), g.py(), 12, g.ph(), PARCH_EDGE);
        p.fill(g.px() + g.pw() - 12, g.py(), 12, g.ph(), PARCH_EDGE);
        p.fill(g.px() - 6, top - 26, g.pw() + 12, 26, ROLL);
        p.fill(g.px() - 6, g.py() - 10, g.pw() + 12, 24, ROLL);
        p.fill(g.px() + 30, top - 288, g.pw() - 60, 2, LINE);

        for (int i = 0; i < SETTING_COUNT; i++) {
            drawItemBox(p, settingRect(g, i), focus == i);
        }
        for (int a = 0; a < ACTION_COUNT; a++) {
            drawItemBox(p, actionRect(g, a), focus == SETTING_COUNT + a);
        }
        for (int i = 0; i < SETTING_COUNT; i++) {
            if (!isVolume(i)) {
                continue;
            }
            for (int dir = -1; dir <= 1; dir += 2) {
                float[] a = volumeArrowRect(g, i, dir);
                p.fill(a[0], a[1], a[2], a[3], ROW_FOCUS);
                p.frame(a[0], a[1], a[2], a[3], 2, BROWN);
            }
        }
        float[] reset = resetRect(g);
        drawItemBox(p, reset, focus == RESET_INDEX);

        float kUnit = keyUnit(g);
        float step = kUnit + 4;
        float kx = keyboardX(g);
        float kTop = top - 326;
        for (Cap cap : CAPS) {
            float[] r = capRect(kx, kTop, kUnit, step, cap);
            Action action = bound.get(cap.key());
            Color fill = action != null ? groupColor(action) : KEY_DIM;
            if (action != null && action == listeningKey) {
                fill = KEY_GOLD.cpy().lerp(fill, blink);
            }
            p.fill(r[0], r[1], r[2], r[3], fill);
            p.frame(r[0], r[1], r[2], r[3], 2, BROWN);
        }
        drawLegend(p, kx, kTop - 4 * step - 30);

        p.fill(reset[0], reset[1], reset[2], reset[3], focus == RESET_INDEX ? ROW_FOCUS : ROW);
        p.frame(reset[0], reset[1], reset[2], reset[3], 2, focus == RESET_INDEX ? GOLD_DARK : BROWN);

        // Lớp chữ.
        p.beginText();
        p.centered(p.big, "CÀI ĐẶT", g.px(), top - 36, g.pw(), TEXT);
        p.text(p.small, "Hiển thị & âm thanh", leftX(g), top - 86, 400, Align.left, VALUE);
        p.text(p.small, "Trải nghiệm & giao diện", rightX(g), top - 86, 400, Align.left, VALUE);
        for (int i = 0; i < SETTING_COUNT; i++) {
            float[] r = settingRect(g, i);
            Setting s = Setting.values()[i];
            p.text(p.normal, s.label, r[0] + 12, r[1] + r[3] - 9, r[2] - 24, Align.left, TEXT);
            if (isVolume(i)) {
                // Giá trị âm lượng nằm giữa hai nút < và >.
                p.text(p.normal, settingValue(s), r[0] + r[2] - 88, r[1] + r[3] - 9, 56, Align.center, VALUE);
                for (int dir = -1; dir <= 1; dir += 2) {
                    float[] a = volumeArrowRect(g, i, dir);
                    p.centered(p.normal, dir < 0 ? "<" : ">", a[0],
                            a[1] + a[3] / 2 + p.normal.getCapHeight() / 2, a[2], GOLD_DARK);
                }
            } else {
                p.text(p.normal, settingValue(s), r[0] + 12, r[1] + r[3] - 9, r[2] - 24, Align.right, VALUE);
            }
        }
        p.text(p.small, "Phím tắt", tableX(g), top - 276, 300, Align.left, VALUE);
        p.text(p.small, "Sơ đồ bàn phím", kx, top - 276, 300, Align.left, VALUE);
        for (int a = 0; a < ACTION_COUNT; a++) {
            float[] r = actionRect(g, a);
            Action action = Action.values()[a];
            boolean waiting = action == listening;
            Color valueColor = waiting ? new Color(0.7f, 0.45f, 0.05f, blink + 0.3f) : VALUE;
            p.text(p.normal, action.label(), r[0] + 10, r[1] + r[3] - 7, r[2] - 20, Align.left, TEXT);
            String value = waiting ? "..." : Input.Keys.toString(store.keys().keyFor(action));
            p.text(p.normal, value, r[0] + 10, r[1] + r[3] - 7, r[2] - 20, Align.right, valueColor);
        }
        for (Cap cap : CAPS) {
            float[] r = capRect(kx, kTop, kUnit, step, cap);
            Action action = bound.get(cap.key());
            Color labelColor = action != null ? Color.WHITE : TEXT;
            p.centered(p.small, cap.label(), r[0], r[1] + r[3] / 2 + p.small.getCapHeight() / 2, r[2], labelColor);
        }
        p.centered(p.normal, "Khôi phục mặc định", reset[0], reset[1] + reset[3] / 2 + p.normal.getCapHeight() / 2,
                reset[2], TEXT);
        p.centered(p.small, listening != null
                        ? "Nhấn phím mới cho \"" + listening.label() + "\" · ESC hủy"
                        : "↑↓ chọn · ←→ chỉnh · Enter đổi · ESC đóng",
                g.px(), g.py() + 30, g.pw(), TEXT);
        p.endText();

        confirm.draw(p, w, h);
    }

    private void drawItemBox(Painter p, float[] r, boolean focused) {
        p.fill(r[0], r[1], r[2], r[3], focused ? ROW_FOCUS : ROW);
        if (focused) {
            p.frame(r[0], r[1], r[2], r[3], 2, GOLD_DARK);
        }
    }

    private void drawLegend(Painter p, float x, float y) {
        float size = 12;
        float cursor = x;
        String[] names = {"Di chuyển", "Kỹ năng", "Bình thuốc", "Hệ thống"};
        Color[] colors = {moveColor(), skillColor(), potionColor(), systemColor()};
        for (int i = 0; i < names.length; i++) {
            p.fill(cursor, y, size, size, colors[i]);
            p.beginText();
            p.text(p.small, names[i], cursor + size + 6, y + size, 140, Align.left, TEXT);
            p.endText();
            cursor += 140;
        }
    }

    private String settingValue(Setting s) {
        GameSettings g = store.settings();
        return switch (s) {
            case MASTER_VOLUME -> Math.round(g.masterVolume() * 100) + "%";
            case SFX_VOLUME -> Math.round(g.sfxVolume() * 100) + "%";
            case FULLSCREEN -> onOff(g.fullscreen());
            case RESOLUTION -> "< " + g.width() + " x " + g.height() + " >";
            case UI_SCALE -> "< " + g.uiScaleLabel() + " >";
            case VSYNC -> onOff(g.vsync());
            case SHOW_FPS -> onOff(g.showFps());
            case DAMAGE_NUMBERS -> onOff(g.damageNumbers());
            case MINIMAP -> onOff(g.minimap());
            case LIGHTING -> onOff(g.lighting());
        };
    }

    private static String onOff(boolean value) {
        return value ? "Bật" : "Tắt";
    }

    // ---------- Phím và màu nhóm ----------

    /** Phím hiện đang gán cho từng hành động, dùng để tô sáng trên sơ đồ. */
    private Map<Integer, Action> boundKeys() {
        Map<Integer, Action> out = new HashMap<>();
        for (Action a : Action.values()) {
            out.put(store.keys().keyFor(a), a);
        }
        return out;
    }

    private static Color groupColor(Action action) {
        return switch (action) {
            case MOVE_UP, MOVE_DOWN, MOVE_LEFT, MOVE_RIGHT -> moveColor();
            case SKILL_1, SKILL_2, SKILL_3, SKILL_4, SKILL_5, SKILL_6 -> skillColor();
            case POTION -> potionColor();
            default -> systemColor();
        };
    }

    private static Color moveColor() {
        return new Color(0.3f, 0.55f, 0.95f, 1f);
    }

    private static Color skillColor() {
        return new Color(0.35f, 0.7f, 0.35f, 1f);
    }

    private static Color potionColor() {
        return new Color(0.95f, 0.55f, 0.2f, 1f);
    }

    private static Color systemColor() {
        return new Color(0.6f, 0.4f, 0.9f, 1f);
    }

    // ---------- Hình học ----------

    private record Geo(float px, float py, float pw, float ph) {
        float top() {
            return py + ph;
        }
    }

    private static Geo geo(float w, float h) {
        float pw = Math.min(1100, w - 40);
        float ph = Math.min(680, h - 40);
        return new Geo((w - pw) / 2, (h - ph) / 2, pw, ph);
    }

    private static float leftX(Geo g) {
        return g.px() + 40;
    }

    private static float rightX(Geo g) {
        return g.px() + g.pw() / 2 + 20;
    }

    private static float tableX(Geo g) {
        return g.px() + g.pw() * 0.52f;
    }

    private static float keyboardX(Geo g) {
        return g.px() + 40;
    }

    /** Kích thước một đơn vị phím, co lại nếu khung hẹp. */
    private static float keyUnit(Geo g) {
        float area = g.pw() * 0.5f - 60;
        return Math.min(34, area / 13.6f);
    }

    /** Ô một mục cài đặt trong lưới hai cột phía trên. */
    private static float[] settingRect(Geo g, int i) {
        int col = i < SETTINGS_PER_COLUMN ? 0 : 1;
        int slot = i % SETTINGS_PER_COLUMN;
        float x = col == 0 ? leftX(g) : rightX(g);
        float width = g.pw() / 2 - 60;
        float y = g.top() - 100 - slot * 36 - 32;
        return new float[] {x, y, width, 32};
    }

    /** Dòng gán phím trong bảng hai cột, bên phải nửa dưới. */
    private static float[] actionRect(Geo g, int a) {
        int col = a < ACTIONS_PER_COLUMN ? 0 : 1;
        int row = a % ACTIONS_PER_COLUMN;
        float tableW = g.pw() * 0.48f - 40;
        float colW = (tableW - 16) / 2;
        float x = tableX(g) + col * (colW + 16);
        float y = g.top() - 326 - row * 34;
        return new float[] {x, y, colW, 30};
    }

    private static float[] resetRect(Geo g) {
        return new float[] {g.px() + 40, g.py() + 40, 230, 34};
    }

    private static float[] capRect(float kx, float kTop, float unit, float step, Cap cap) {
        float x = kx + cap.col() * step;
        float y = kTop - (cap.row() + 1) * step;
        return new float[] {x, y, cap.width() * step - 4, unit};
    }

    private static boolean isVolume(int i) {
        return i == Setting.MASTER_VOLUME.ordinal() || i == Setting.SFX_VOLUME.ordinal();
    }

    /** Nút < (dir -1) hoặc > (dir +1) ở dòng âm lượng, đặt ở hai đầu bên phải của dòng. */
    private static float[] volumeArrowRect(Geo g, int i, int dir) {
        float[] r = settingRect(g, i);
        float x = dir < 0 ? r[0] + r[2] - 116 : r[0] + r[2] - 30;
        return new float[] {x, r[1] + 4, 24, 24};
    }

    /** Bấm nút < hoặc > của một dòng âm lượng. Trả về true nếu đã xử lý. */
    private boolean clickVolumeArrow(float w, float h, float mx, float my) {
        Geo g = geo(w, h);
        for (int i = 0; i < SETTING_COUNT; i++) {
            if (!isVolume(i)) {
                continue;
            }
            for (int dir = -1; dir <= 1; dir += 2) {
                if (inside(volumeArrowRect(g, i, dir), mx, my)) {
                    focus = i;
                    adjust(i, dir);
                    return true;
                }
            }
        }
        return false;
    }

    private int itemAt(float w, float h, float mx, float my) {
        Geo g = geo(w, h);
        for (int i = 0; i < ITEM_COUNT; i++) {
            if (inside(itemRect(g, i), mx, my)) {
                return i;
            }
        }
        return -1;
    }

    private static float[] itemRect(Geo g, int i) {
        if (i < SETTING_COUNT) {
            return settingRect(g, i);
        }
        if (i < RESET_INDEX) {
            return actionRect(g, i - SETTING_COUNT);
        }
        return resetRect(g);
    }

    private static boolean inside(float[] r, float mx, float my) {
        return mx >= r[0] && mx <= r[0] + r[2] && my >= r[1] && my <= r[1] + r[3];
    }
}
