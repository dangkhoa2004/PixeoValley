package com.pixeovalley.client.asset;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class AsepriteFileTest {

    @Test
    void readsKnightAnimationTagsAndComposedFrames() throws Exception {
        Path file = Path.of("assets/characters/heros/Knight.aseprite");
        assumeTrue(Files.exists(file), "chạy test từ thư mục gốc dự án");

        AsepriteFile sprite = AsepriteFile.load(Files.readAllBytes(file));

        assertEquals(100, sprite.width());
        assertEquals(100, sprite.height());
        assertEquals(54, sprite.frames().size());
        AsepriteFile.Tag idle = sprite.tag("Idle");
        assertNotNull(idle);
        assertEquals(0, idle.from());
        assertEquals(5, idle.to());
        assertEquals(100 * 100 * 4, sprite.frames().get(0).rgba().length);

        byte[] pixels = sprite.frames().get(0).rgba();
        boolean hasVisiblePixel = false;
        for (int i = 3; i < pixels.length; i += 4) {
            if ((pixels[i] & 0xFF) > 0) {
                hasVisiblePixel = true;
                break;
            }
        }
        assertTrue(hasVisiblePixel, "frame đầu phải có pixel hiển thị");
    }

    @Test
    void rejectsNonAsepriteData() {
        assertThrows(IllegalArgumentException.class, () -> AsepriteFile.load(new byte[128]));
    }
}
