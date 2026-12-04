package com.pixeovalley.client.render.lighting;

import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;

/** Ảnh tròn mềm sinh bằng code (không cần file ảnh): dùng cho nguồn sáng và bóng dưới chân. */
public final class SoftCircle {

    private SoftCircle() {
    }

    /**
     * Ảnh trắng {@code size} x {@code size}, alpha cao nhất ở tâm và tắt dần mượt về mép theo smoothstep bình phương.
     */
    public static Texture create(int size) {
        Pixmap pixmap = new Pixmap(size, size, Pixmap.Format.RGBA8888);
        pixmap.setBlending(Pixmap.Blending.None);
        float c = (size - 1) / 2f;
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                float t = Math.max(0f, 1f - (float) Math.hypot(x - c, y - c) / c);
                float a = t * t * (3f - 2f * t);
                // RGBA8888: 0xRRGGBBAA, điểm trắng với alpha theo độ sáng.
                pixmap.drawPixel(x, y, 0xFFFFFF00 | Math.round(a * a * 255));
            }
        }
        Texture texture = new Texture(pixmap);
        texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        pixmap.dispose();
        return texture;
    }
}
