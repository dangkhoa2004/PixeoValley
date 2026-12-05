package com.pixeovalley.client.ui.widget;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.pixeovalley.client.asset.GameAssets;

/**
 * Hình vẽ của bảng Nhân vật lấy từ assets/ui: khung cửa sổ (main_character.png), tab (tabs_spritesheet.png) và
 * thanh 6 ô kỹ năng (skill_slot_bar.png).
 *
 * <p>Khung và tab vẽ kiểu 9 mảnh: góc giữ nguyên kích thước, cạnh và giữa kéo giãn theo hình chữ nhật đích.
 * Các mảnh được cắt sẵn trong constructor để vòng lặp vẽ không tạo đối tượng mới. Gọi các hàm vẽ giữa
 * {@code batch.begin()} và {@code batch.end()}.
 */
public final class PanelArt {

    /** Số ô kỹ năng trên thanh (theo phím 1-6). */
    public static final int SKILL_SLOTS = 6;

    /** Khung cửa sổ: góc trang trí rộng khoảng 96 px trong ảnh gốc, vẽ lên màn hình rộng {@link #FRAME_BORDER}. */
    private static final int FRAME_SRC_BORDER = 96;
    private static final float FRAME_BORDER = 40;

    /** Tab trong tabs_spritesheet.png (2 cột: thường, được chọn). Vùng là hình chữ nhật chứa phần vẽ của tab. */
    private static final int[] TAB_IDLE = {81, 45, 725, 152};
    private static final int[] TAB_ACTIVE = {969, 45, 723, 151};
    private static final int TAB_SRC_BORDER = 50;

    /** Thanh kỹ năng skill_slot_bar.png: vùng cắt {x, y, rộng, cao} (gốc trên-trái của ảnh), và vị trí các ô trong ảnh gốc. */
    private static final int[] BAR_SRC = {100, 360, 900, 170};
    private static final float SLOT_SRC_X = 118;
    private static final float SLOT_SRC_STEP = 147.5f;
    private static final float SLOT_SRC_W = 137;
    private static final float SLOT_SRC_Y = 378;
    private static final float SLOT_SRC_H = 134;

    /** Tỉ lệ cao trên rộng của thanh kỹ năng, để đặt thanh đúng tỉ lệ khi biết chiều rộng. */
    public static final float BAR_ASPECT = BAR_SRC[3] / (float) BAR_SRC[2];

    private final TextureRegion[] frameCells;
    private final TextureRegion[] tabIdleCells;
    private final TextureRegion[] tabActiveCells;
    private final TextureRegion bar;

    public PanelArt(GameAssets assets) {
        TextureRegion frame = assets.image("ui/main_character.png");
        TextureRegion tabs = assets.image("ui/tabs_spritesheet.png");
        TextureRegion skillBar = assets.image("ui/skill_slot_bar.png");
        frameCells = cells(frame, 0, 0, frame.getRegionWidth(), frame.getRegionHeight(), FRAME_SRC_BORDER);
        tabIdleCells = cells(tabs, TAB_IDLE[0], TAB_IDLE[1], TAB_IDLE[2], TAB_IDLE[3], TAB_SRC_BORDER);
        tabActiveCells = cells(tabs, TAB_ACTIVE[0], TAB_ACTIVE[1], TAB_ACTIVE[2], TAB_ACTIVE[3], TAB_SRC_BORDER);
        bar = new TextureRegion(skillBar, BAR_SRC[0], BAR_SRC[1], BAR_SRC[2], BAR_SRC[3]);
    }

    /** Khung cửa sổ bao quanh hình chữ nhật {@code (x, y, w, h)}; viền nằm ngoài hình chữ nhật này. */
    public void drawFrame(Batch batch, float x, float y, float w, float h) {
        draw9(batch, frameCells, x, y, w, h, FRAME_BORDER);
    }

    /** Một tab trong hình chữ nhật {@code (x, y, w, h)}, dạng thường hoặc được chọn. */
    public void drawTab(Batch batch, float x, float y, float w, float h, boolean active) {
        // Viền tab tỉ lệ theo chiều cao, để nét của tab không bị bẹt khi tab thấp.
        float border = TAB_SRC_BORDER * h / TAB_IDLE[3];
        draw9(batch, active ? tabActiveCells : tabIdleCells, x, y, w, h, border);
    }

    /** Thanh 6 ô kỹ năng có chiều rộng {@code w}, mép dưới ở {@code (x, y)}. Thanh cao {@code w * BAR_ASPECT}. */
    public void drawSkillBar(Batch batch, float x, float y, float w) {
        batch.draw(bar, x, y, w, w * BAR_ASPECT);
    }

    /**
     * Hình chữ nhật {x, y, w, h} của ô kỹ năng {@code index} (0-5) khi thanh vẽ tại {@code (x, y)} với chiều rộng
     * {@code w}. Các ô khớp với vị trí trong ảnh gốc, nên viền vàng và chữ nằm đúng trong ô.
     */
    public static float[] slotRect(float x, float y, float w, int index) {
        float scale = w / BAR_SRC[2];
        float barH = w * BAR_ASPECT;
        float left = x + (SLOT_SRC_X + index * SLOT_SRC_STEP - BAR_SRC[0]) * scale;
        float bottom = y + barH - (SLOT_SRC_Y - BAR_SRC[1] + SLOT_SRC_H) * scale;
        return new float[] {left, bottom, SLOT_SRC_W * scale, SLOT_SRC_H * scale};
    }

    /** Cắt một vùng thành 3x3 mảnh; hàng và cột 0 là góc và cạnh trên-trái (ảnh gốc có gốc trên-trái). */
    private static TextureRegion[] cells(TextureRegion src, int sx, int sy, int sw, int sh, int b) {
        int[] xs = {0, b, sw - b, sw};
        int[] ys = {0, b, sh - b, sh};
        TextureRegion[] out = new TextureRegion[9];
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                out[row * 3 + col] = new TextureRegion(src, sx + xs[col], sy + ys[row], xs[col + 1] - xs[col],
                        ys[row + 1] - ys[row]);
            }
        }
        return out;
    }

    /** Vẽ 9 mảnh vào {@code (x, y, w, h)}: góc cố định kích thước {@code border}, phần còn lại kéo giãn. */
    private static void draw9(Batch batch, TextureRegion[] c, float x, float y, float w, float h, float border) {
        float b = Math.min(border, Math.min(w, h) / 2);
        for (int row = 0; row < 3; row++) {
            // Hàng 0 là hàng trên cùng của ảnh, nên nằm ở đỉnh hình chữ nhật đích.
            float cellY = row == 0 ? y + h - b : row == 1 ? y + b : y;
            float cellH = row == 1 ? h - 2 * b : b;
            for (int col = 0; col < 3; col++) {
                float cellX = col == 0 ? x : col == 1 ? x + b : x + w - b;
                float cellW = col == 1 ? w - 2 * b : b;
                batch.draw(c[row * 3 + col], cellX, cellY, cellW, cellH);
            }
        }
    }
}
