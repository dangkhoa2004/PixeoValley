package com.pixeovalley.client.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Tỉ lệ vẽ TMX trực tiếp phải làm một tile 16 px ra đúng số pixel nguyên, để không có khe hở giữa các tile. */
class WorldMapViewScaleTest {

    @Test
    void directScalesMakeWholeTilePixels() {
        for (float raw = 0.3f; raw < 3f; raw += 0.0137f) {
            float ppu = WorldMapView.quantizePpu(raw);
            float tilePx = 16 * ppu;
            assertEquals(Math.round(tilePx), tilePx, 1e-4, "tile không nguyên pixel ở tỉ lệ " + raw);
            assertTrue(Math.abs(ppu - raw) <= 1f / 32f + 1e-6, "làm tròn quá xa ở " + raw);
        }
    }

    @Test
    void overviewScalesAreLeftAlone() {
        assertEquals(0.1f, WorldMapView.quantizePpu(0.1f), 0f);
    }
}
