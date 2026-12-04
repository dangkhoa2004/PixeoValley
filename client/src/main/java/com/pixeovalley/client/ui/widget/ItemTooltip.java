package com.pixeovalley.client.ui.widget;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.NinePatch;
import com.badlogic.gdx.utils.Align;
import com.pixeovalley.core.sim.Rarity;
import java.util.List;
import com.pixeovalley.client.ui.Painter;
import com.pixeovalley.client.ui.panel.ForgePanel;
import com.pixeovalley.client.ui.model.ItemCompare;

/**
 * Vẽ tooltip trang bị: nền ui/detail.png (nine-patch, giữ nguyên viền khi co giãn) và các dòng chữ
 * do {@link ItemCompare#tooltip} tạo sẵn. Đặt cạnh con trỏ, tự đổi bên khi sắp tràn màn hình.
 */
public final class ItemTooltip {

    /** Số pixel mỗi bên của viền nine-patch detail.png (ảnh 120x60). */
    public static final int PATCH_BORDER = 12;

    private static final float WIDTH = 300;
    private static final float PAD = 14;
    private static final float TITLE_H = 26;
    private static final float LINE_H = 19;
    private static final float OFFSET = 18;

    private ItemTooltip() {
    }

    /** Màu tên trang bị theo độ hiếm. */
    public static Color titleColor(Rarity rarity) {
        return ForgePanel.rarityColor(rarity);
    }

    static Color colorOf(ItemCompare.Hue hue) {
        return switch (hue) {
            case TITLE -> Color.WHITE;
            case NORMAL -> new Color(0.88f, 0.88f, 0.92f, 1f);
            case GOOD -> new Color(0.45f, 0.95f, 0.5f, 1f);
            case BAD -> new Color(1f, 0.45f, 0.4f, 1f);
            case MUTED -> new Color(0.6f, 0.6f, 0.68f, 1f);
        };
    }

    /**
     * Vẽ tooltip với góc dưới-trái gần con trỏ (mx, my). Dòng đầu là tiêu đề, vẽ với {@code titleColor}.
     */
    public static void draw(Painter p, NinePatch patch, Color titleColor, List<ItemCompare.TipLine> lines,
                     float mx, float my, float screenW, float screenH) {
        if (lines.isEmpty()) {
            return;
        }
        float height = PAD * 2 + TITLE_H + (lines.size() - 1) * LINE_H;
        float x = mx + OFFSET;
        float y = my - OFFSET - height;
        if (x + WIDTH > screenW) {
            x = mx - OFFSET - WIDTH;
        }
        if (y < 0) {
            y = my + OFFSET;
        }
        x = Math.max(0, Math.min(x, screenW - WIDTH));
        y = Math.max(0, Math.min(y, screenH - height));

        p.beginText();
        patch.draw(p.batch, x, y, WIDTH, height);
        for (int i = 0; i < lines.size(); i++) {
            ItemCompare.TipLine line = lines.get(i);
            float textY = y + height - PAD - (i == 0 ? 0 : TITLE_H + (i - 1) * LINE_H);
            if (i == 0) {
                p.text(p.normal, line.text(), x + PAD, textY - 4, WIDTH - 2 * PAD, Align.left, titleColor);
            } else {
                p.text(p.small, line.text(), x + PAD, textY - 4, WIDTH - 2 * PAD, Align.left, colorOf(line.hue()));
            }
        }
        p.endText();
    }
}
