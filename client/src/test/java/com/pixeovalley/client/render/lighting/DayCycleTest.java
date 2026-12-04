package com.pixeovalley.client.render.lighting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class DayCycleTest {

    private static final List<DayCycle.Key> KEYS = List.of(
            new DayCycle.Key(0, 0.2f, 0.2f, 0.2f),
            new DayCycle.Key(12, 1f, 1f, 1f),
            new DayCycle.Key(18, 1f, 0.5f, 0f));

    @Test
    void timeAdvancesAndWrapsAroundMidnight() {
        DayCycle day = new DayCycle(240, 23, KEYS);
        day.update(20); // 240 giây một ngày: 20 giây = 2 giờ
        assertEquals(1f, day.hour(), 1e-4);
        assertEquals("01:00", day.clock());
        assertEquals(60, day.minuteOfDay());
    }

    @Test
    void ambientInterpolatesBetweenKeys() {
        DayCycle day = new DayCycle(240, 15, KEYS);
        float[] c = new float[3];
        day.ambient(c);
        assertEquals(1f, c[0], 1e-4);
        assertEquals(0.75f, c[1], 1e-4);
        assertEquals(0.5f, c[2], 1e-4);
    }

    @Test
    void ambientWrapsFromLastKeyToFirstAcrossMidnight() {
        DayCycle day = new DayCycle(240, 21, KEYS);
        float[] c = new float[3];
        day.ambient(c);
        // 18h -> 24h (= mốc 0h): đi được nửa đường.
        assertEquals(0.6f, c[0], 1e-4);
        assertEquals(0.35f, c[1], 1e-4);
        assertEquals(0.1f, c[2], 1e-4);
    }

    @Test
    void darknessIsLowAtNoonAndHighAtNight() {
        DayCycle day = new DayCycle(240, 12, KEYS);
        assertEquals(0f, day.darkness(), 1e-4);
        day.setHour(0);
        assertEquals(0.8f, day.darkness(), 1e-3);
    }

    @Test
    void sunSideFollowsTheSunAndIsZeroAtNight() {
        DayCycle day = new DayCycle(240, 9, KEYS);
        assertEquals(-0.5f, day.sunSide(), 1e-4);
        day.setHour(15);
        assertEquals(0.5f, day.sunSide(), 1e-4);
        day.setHour(22);
        assertEquals(0f, day.sunSide(), 1e-4);
    }

    @Test
    void lightingDataFileIsValid() throws Exception {
        String json = java.nio.file.Files.readString(java.nio.file.Path.of("assets/data/lighting.json"));
        LightingConfig cfg = LightingConfig.parse(json);
        assertTrue(cfg.dayLengthSeconds() > 0);
        assertEquals(0f, cfg.lampStrength(0f), 1e-6);
        assertEquals(1f, cfg.lampStrength(1f), 1e-6);
        DayCycle day = new DayCycle(cfg.dayLengthSeconds(), 0, cfg.ambient());
        assertTrue(cfg.lampStrength(day.darkness()) > 0.9f, "đèn phải sáng gần hết cỡ lúc nửa đêm");
        day.setHour(12);
        assertEquals(0f, cfg.lampStrength(day.darkness()), 0.05f, "đèn gần như tắt lúc giữa trưa");
    }
}
