package com.pixeovalley.client.ui.widget;

import com.badlogic.gdx.graphics.Color;
import com.pixeovalley.client.ui.Painter;

/**
 * Khung bảng kiểu đá khắc: viền tối ngoài, viền đồng, một đường vàng mảnh, nền tối, bóng đổ bên trong mép trên và
 * trái, và bốn góc có họa tiết chữ L bằng vàng. Chỉ dùng hình chữ nhật nên không cần texture; gọi trước khi vẽ chữ.
 */
public final class StoneFrame {

    private static final Color OUTER = new Color(0.035f, 0.03f, 0.045f, 1f);
    private static final Color BRONZE = new Color(0.42f, 0.3f, 0.13f, 1f);
    private static final Color GOLD = new Color(1f, 0.85f, 0.3f, 1f);
    private static final Color FILL = new Color(0.06f, 0.05f, 0.08f, 0.97f);
    private static final int SHADOW_STEPS = 6;
    private static final float ORNAMENT_LEN = 18;
    private static final float ORNAMENT_T = 3;

    private StoneFrame() {
    }

    /** Vẽ khung quanh hình chữ nhật nội dung {@code (x, y, w, h)}; khung nằm ngoài mép này khoảng 6 pixel. */
    public static void draw(Painter p, float x, float y, float w, float h) {
        p.fill(x - 6, y - 6, w + 12, h + 12, OUTER);
        p.fill(x - 4, y - 4, w + 8, h + 8, BRONZE);
        p.fill(x - 3, y - 3, w + 6, h + 6, OUTER);
        p.fill(x - 2, y - 2, w + 4, h + 4, GOLD);
        p.fill(x, y, w, h, FILL);

        // Bóng đổ bên trong: các dải 1 pixel đậm dần về phía mép, phía trên và bên trái (ánh sáng từ trên trái).
        for (int i = 0; i < SHADOW_STEPS; i++) {
            Color shade = new Color(0f, 0f, 0f, 0.34f * (1f - i / (float) SHADOW_STEPS));
            p.fill(x, y + h - 1 - i, w, 1, shade);
            p.fill(x, y + i, w, 1, shade);
            p.fill(x + i, y, 1, h, shade);
            p.fill(x + w - 1 - i, y, 1, h, shade);
        }

        // Bốn góc: chữ L vàng nằm đè lên mép ngoài của khung.
        float left = x - 6;
        float right = x + w + 6;
        float bottom = y - 6;
        float top = y + h + 6;
        corner(p, left, bottom, 1, 1);
        corner(p, right, bottom, -1, 1);
        corner(p, left, top, 1, -1);
        corner(p, right, top, -1, -1);
    }

    /** Chữ L tại góc (cx, cy), hai nhánh hướng vào trong với hướng (dx, dy) là +1 hoặc -1. */
    private static void corner(Painter p, float cx, float cy, int dx, int dy) {
        float horizontalX = dx > 0 ? cx : cx - ORNAMENT_LEN;
        float verticalX = dx > 0 ? cx : cx - ORNAMENT_T;
        float horizontalY = dy > 0 ? cy : cy - ORNAMENT_T;
        float verticalY = dy > 0 ? cy : cy - ORNAMENT_LEN;
        p.fill(horizontalX, horizontalY, ORNAMENT_LEN, ORNAMENT_T, GOLD);
        p.fill(verticalX, verticalY, ORNAMENT_T, ORNAMENT_LEN, GOLD);
    }
}
