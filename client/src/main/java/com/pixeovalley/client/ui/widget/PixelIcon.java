package com.pixeovalley.client.ui.widget;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.pixeovalley.client.asset.GameAssets;
import com.pixeovalley.client.ui.Painter;

/**
 * Icon pixel 16x16 lấy từ file PNG trong assets/ui/icons (nạp qua {@code GameAssets.pixelImage}, lọc Nearest).
 * Texture do {@code GameAssets} quản lý, nên icon này không tự giải phóng. Thiếu file thì icon trong suốt, không vẽ gì.
 */
public final class PixelIcon {

    public static final int SIZE = 16;

    private final TextureRegion region;

    PixelIcon(TextureRegion region) {
        this.region = region;
    }

    /** Vẽ icon vuông {@code size} pixel tại (x, y), nhân với màu {@code tint}. Gọi giữa batch.begin và batch.end. */
    public void draw(Painter painter, float x, float y, float size, Color tint) {
        painter.batch.setColor(tint);
        painter.batch.draw(region, x, y, size, size);
        painter.batch.setColor(Color.WHITE);
    }
}
