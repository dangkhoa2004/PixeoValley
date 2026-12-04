package com.pixeovalley.client.ui.widget;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.pixeovalley.client.ui.Painter;

/**
 * Nút đóng (icon ui/close.png) ở góc trên phải của một cửa sổ. Dùng chung cho mọi bảng trong thế giới chính,
 * để người chơi bấm nút thay vì phải nhớ phím ESC.
 */
public final class CloseButton {

    static final float SIZE = 34;
    static final float MARGIN = 10;

    private final TextureRegion icon;

    public CloseButton(TextureRegion icon) {
        this.icon = icon;
    }

    /** Hình chữ nhật {x, y, w, h} của nút, nằm trong góc trên phải của khung {@code panel}. */
    static float[] rect(float[] panel) {
        return new float[] {panel[0] + panel[2] - MARGIN - SIZE, panel[1] + panel[3] - MARGIN - SIZE, SIZE, SIZE};
    }

    /** True nếu chuột bấm trúng nút đóng của khung {@code panel}. */
    public static boolean hit(float[] panel, float mx, float my) {
        float[] r = rect(panel);
        return mx >= r[0] && mx <= r[0] + r[2] && my >= r[1] && my <= r[1] + r[3];
    }

    /**
     * Nút kiểu khung sắt/đá pixel: viền tối, viền đồng, lòng đá với mép sáng phía trên và mép tối phía dưới để có khối.
     * Vùng bấm vẫn là ô SIZE x SIZE ở góc.
     */
    public void draw(Painter painter, float[] panel) {
        float[] r = rect(panel);
        painter.fill(r[0], r[1], r[2], r[3], OUTER);
        painter.fill(r[0] + 1, r[1] + 1, r[2] - 2, r[3] - 2, BRONZE);
        painter.fill(r[0] + 3, r[1] + 3, r[2] - 6, r[3] - 6, STONE);
        painter.fill(r[0] + 3, r[1] + r[3] - 5, r[2] - 6, 2, STONE_LIGHT);
        painter.fill(r[0] + 3, r[1] + 3, r[2] - 6, 2, STONE_SHADE);
        painter.batch.begin();
        painter.batch.setColor(Color.WHITE);
        painter.batch.draw(icon, r[0] + 7, r[1] + 7, r[2] - 14, r[3] - 14);
        painter.batch.end();
    }

    private static final Color OUTER = new Color(0.035f, 0.03f, 0.045f, 1f);
    private static final Color BRONZE = new Color(0.62f, 0.45f, 0.2f, 1f);
    private static final Color STONE = new Color(0.2f, 0.18f, 0.17f, 1f);
    private static final Color STONE_LIGHT = new Color(0.42f, 0.38f, 0.34f, 1f);
    private static final Color STONE_SHADE = new Color(0.08f, 0.07f, 0.06f, 1f);
}
