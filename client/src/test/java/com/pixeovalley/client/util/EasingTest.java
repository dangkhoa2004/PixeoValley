package com.pixeovalley.client.util;

import com.pixeovalley.core.sim.EquipSlot;
import com.pixeovalley.core.sim.ItemDef;
import com.pixeovalley.core.sim.ItemInstance;
import com.pixeovalley.core.sim.Rarity;
import com.pixeovalley.core.sim.SimEvent;
import com.pixeovalley.core.sim.Stat;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Hàm easing dùng cho chuyển động giao diện. */
class EasingTest {


    @Test
    void easingStaysWithinUnitRangeAndHitsEnds() {
        assertEquals(0, Easing.easeOutCubic(0), 1e-9);
        assertEquals(1, Easing.easeOutCubic(1), 1e-9);
        assertEquals(0, Easing.easeInOutCubic(0), 1e-9);
        assertEquals(1, Easing.easeInOutCubic(1), 1e-9);
        assertEquals(0.5, Easing.easeInOutCubic(0.5), 1e-9);
        assertTrue(Easing.easeOutCubic(0.5) > 0.5, "ease-out phải nhanh lúc đầu");
        assertEquals(1, Easing.easeOutCubic(3), 1e-9, "t ngoài [0,1] được kẹp lại");
    }
}
