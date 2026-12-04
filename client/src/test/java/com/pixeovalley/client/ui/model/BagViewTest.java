package com.pixeovalley.client.ui.model;

import com.pixeovalley.core.sim.EquipSlot;
import com.pixeovalley.core.sim.ItemDef;
import com.pixeovalley.core.sim.OwnedItem;
import com.pixeovalley.core.sim.Rarity;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Logic thuần của Túi đồ: lọc tab, di chuyển con trỏ và cuộn lưới, kể cả khi túi trống. */
class BagViewTest {

    private static final ItemDef SWORD = new ItemDef("sword", "Kiếm", EquipSlot.WEAPON, null, Map.of(), 0, 1);
    private static final ItemDef POTION = new ItemDef("potion", "Bình hồi", null, null, Map.of(), 30, 1);
    private static final Map<String, ItemDef> DEFS = Map.of(SWORD.id(), SWORD, POTION.id(), POTION);

    private static OwnedItem sword() {
        return OwnedItem.of("sword", Rarity.RARE);
    }

    private static OwnedItem potion() {
        return OwnedItem.of("potion", Rarity.COMMON);
    }

    @Test
    void emptyBagGivesNoVisibleItemsOnAnyTab() {
        for (BagView.Tab tab : BagView.Tab.values()) {
            assertTrue(BagView.visibleIndices(List.of(), DEFS, tab).isEmpty());
        }
    }

    @Test
    void tabsFilterEquipmentAndConsumablesKeepingBagOrder() {
        List<OwnedItem> bag = List.of(sword(), potion(), sword());
        assertEquals(List.of(0, 1, 2), BagView.visibleIndices(bag, DEFS, BagView.Tab.ALL));
        assertEquals(List.of(0, 2), BagView.visibleIndices(bag, DEFS, BagView.Tab.EQUIP));
        assertEquals(List.of(1), BagView.visibleIndices(bag, DEFS, BagView.Tab.CONSUMABLE));
    }

    @Test
    void unknownDefinitionCountsAsEquipment() {
        List<OwnedItem> bag = List.of(OwnedItem.of("ghost", Rarity.COMMON));
        assertEquals(List.of(0), BagView.visibleIndices(bag, DEFS, BagView.Tab.EQUIP));
        assertTrue(BagView.visibleIndices(bag, DEFS, BagView.Tab.CONSUMABLE).isEmpty());
    }

    @Test
    void moveClampsInsideTheList() {
        assertEquals(0, BagView.move(0, -1, 0, 5));
        assertEquals(0, BagView.move(0, 0, -1, 5));
        assertEquals(4, BagView.move(4, 1, 0, 5));
        assertEquals(4, BagView.move(3, 0, 1, 5));
        assertEquals(1, BagView.move(0, 1, 0, 5));
    }

    @Test
    void moveDownJumpsOneRowOfFourCells() {
        assertEquals(4, BagView.move(0, 0, 1, 20));
        assertEquals(0, BagView.move(4, 0, -1, 20));
    }

    @Test
    void moveOnEmptyListStaysAtZero() {
        assertEquals(0, BagView.move(0, 1, 1, 0));
        assertEquals(0, BagView.move(3, -1, -1, 0));
    }

    @Test
    void scrollFollowsSelectionAcrossRows() {
        // 30 món = 8 hàng, cửa sổ 5 hàng.
        assertEquals(0, BagView.scrollFor(0, 0, 30));
        assertEquals(0, BagView.scrollFor(19, 0, 30));
        assertEquals(1, BagView.scrollFor(20, 0, 30));
        assertEquals(3, BagView.scrollFor(29, 0, 30));
        assertEquals(0, BagView.scrollFor(0, 3, 30));
    }

    @Test
    void scrollNeverExceedsContentOrGoesNegative() {
        assertEquals(0, BagView.scrollFor(0, 9, 10));
        assertEquals(0, BagView.scrollFor(0, -2, 0));
        assertEquals(0, BagView.scrollFor(0, 4, 4));
    }

    @Test
    void rowsRoundUp() {
        assertEquals(0, BagView.rowsFor(0));
        assertEquals(1, BagView.rowsFor(1));
        assertEquals(1, BagView.rowsFor(4));
        assertEquals(2, BagView.rowsFor(5));
        assertEquals(5, BagView.CAPACITY / BagView.COLS);
    }

    @Test
    void wheelScrollIsClampedButNotPulledBackToSelection() {
        assertEquals(3, BagView.clampScroll(9, 30));
        assertEquals(0, BagView.clampScroll(-2, 30));
        assertEquals(0, BagView.clampScroll(5, 10));
    }

    @Test
    void capacityIsTwentySlots() {
        assertEquals(20, BagView.CAPACITY);
        List<OwnedItem> bag = new ArrayList<>();
        for (int i = 0; i < BagView.CAPACITY; i++) {
            bag.add(sword());
        }
        assertEquals(BagView.CAPACITY, BagView.visibleIndices(bag, DEFS, BagView.Tab.ALL).size());
    }
}
