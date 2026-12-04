package com.pixeovalley.core.sim;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Trang bị đang mặc cho lượt tới: mặc, tháo, đổi chỗ, lưu và khôi phục. */
class VaultLoadoutTest {

    private static final ItemDef SWORD = new ItemDef("sword", "Kiếm", EquipSlot.WEAPON, "", Map.of(Stat.ATTACK, 5.0), 0, 1);
    private static final ItemDef AXE = new ItemDef("axe", "Rìu", EquipSlot.WEAPON, "", Map.of(Stat.ATTACK, 7.0), 0, 1);
    private static final ItemDef RING = new ItemDef("ring", "Nhẫn", EquipSlot.RING, "", Map.of(Stat.CRIT_CHANCE, 0.02), 0, 1);
    private static final Map<String, ItemDef> DEFS = Map.of("sword", SWORD, "axe", AXE, "ring", RING);

    private static Vault vault() {
        return new Vault();
    }

    @Test
    void equipMovesItemFromBagIntoSlot() {
        Vault v = vault();
        v.addToBag(OwnedItem.of("sword", Rarity.RARE));
        assertTrue(v.equipFromBag(0, EquipSlot.WEAPON));
        assertTrue(v.bag().isEmpty());
        assertEquals("sword", v.loadoutItem(EquipSlot.WEAPON).orElseThrow().itemId());
    }

    @Test
    void equipIntoOccupiedSlotSwapsOldItemBackToBag() {
        Vault v = vault();
        v.addToBag(OwnedItem.of("sword", Rarity.COMMON));
        v.addToBag(OwnedItem.of("axe", Rarity.EPIC));
        v.equipFromBag(0, EquipSlot.WEAPON);
        assertTrue(v.equipFromBag(0, EquipSlot.WEAPON));
        assertEquals("axe", v.loadoutItem(EquipSlot.WEAPON).orElseThrow().itemId());
        assertEquals(List.of("sword"), v.bag().stream().map(OwnedItem::itemId).toList());
    }

    @Test
    void invalidBagIndexChangesNothing() {
        Vault v = vault();
        assertFalse(v.equipFromBag(0, EquipSlot.WEAPON));
        assertFalse(v.equipFromBag(-1, EquipSlot.WEAPON));
        assertTrue(v.loadout().isEmpty());
    }

    @Test
    void unequipReturnsItemToBagAndEmptySlotReportsFalse() {
        Vault v = vault();
        v.addToBag(OwnedItem.of("ring", Rarity.RARE));
        v.equipFromBag(0, EquipSlot.RING);
        assertTrue(v.unequipToBag(EquipSlot.RING));
        assertEquals(1, v.bag().size());
        assertTrue(v.loadout().isEmpty());
        assertFalse(v.unequipToBag(EquipSlot.RING));
    }

    @Test
    void loadoutSurvivesCodecRoundTrip() {
        Vault v = vault();
        v.addToBag(OwnedItem.of("sword", Rarity.LEGENDARY).withEnhance(2));
        v.addToBag(OwnedItem.of("ring", Rarity.RARE));
        v.equipFromBag(0, EquipSlot.WEAPON);
        v.equipFromBag(0, EquipSlot.RING);
        Vault restored = VaultCodec.decode(VaultCodec.encode(v));
        assertEquals(v.loadout(), restored.loadout());
        assertEquals(v.bag(), restored.bag());
    }

    @Test
    void corruptLoadoutEntryIsSkippedWithoutLosingTheRest() {
        Map<String, String> data = new java.util.HashMap<>(VaultCodec.encode(vault()));
        data.put(VaultCodec.LOADOUT, "NOPE:sword|RARE|0|;ARMOR:bad;HELMET:axe|COMMON|1|");
        Vault restored = VaultCodec.decode(data);
        assertEquals(1, restored.loadout().size());
        assertEquals("axe", restored.loadoutItem(EquipSlot.HELMET).orElseThrow().itemId());
    }

    @Test
    void instantiateKeepsRarityAndEnhanceAndRejectsConsumables() {
        ItemInstance inst = Vault.instantiate(OwnedItem.of("sword", Rarity.RARE).withEnhance(2), SWORD);
        assertNotNull(inst);
        assertEquals(2, inst.enhance());
        assertEquals(Rarity.RARE, inst.rarity());
        assertNull(Vault.instantiate(OwnedItem.of("x", Rarity.COMMON), null));
        ItemDef potion = new ItemDef("potion", "Bình", null, "", Map.of(), 20, 1);
        assertNull(Vault.instantiate(OwnedItem.of("potion", Rarity.COMMON), potion));
    }
}
