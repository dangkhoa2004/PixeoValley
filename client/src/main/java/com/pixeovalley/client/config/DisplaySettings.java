package com.pixeovalley.client.config;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;

/** Áp dụng cài đặt màn hình (toàn màn hình, độ phân giải, VSync) lên cửa sổ đang chạy. */
public final class DisplaySettings {

    /** Chỗ dành cho thanh tiêu đề và thanh tác vụ khi ở chế độ cửa sổ. */
    private static final int WINDOW_CHROME_HEIGHT = 80;

    private DisplaySettings() {
    }

    /** Đưa cửa sổ về đúng trạng thái trong cài đặt. Gọi khi khởi động và mỗi khi người chơi đổi mục hiển thị. */
    public static void apply(GameSettings settings) {
        Gdx.graphics.setVSync(settings.vsync());
        if (settings.fullscreen()) {
            Gdx.graphics.setFullscreenMode(Gdx.graphics.getDisplayMode());
        } else {
            Graphics.DisplayMode mode = Gdx.graphics.getDisplayMode();
            // Thu nhỏ cửa sổ vừa màn hình nhưng giữ nguyên tỷ lệ của độ phân giải đã chọn. Nếu cửa sổ bằng cả
            // màn hình, thanh tiêu đề bị đẩy ra ngoài và cửa sổ trông như toàn màn hình dù cài đặt đang tắt.
            int maxHeight = mode.height - WINDOW_CHROME_HEIGHT;
            float scale = Math.min(1f, Math.min((float) mode.width / settings.width(),
                    (float) maxHeight / settings.height()));
            int width = Math.round(settings.width() * scale);
            int height = Math.round(settings.height() * scale);
            Gdx.graphics.setWindowedMode(width, height);
        }
    }
}
