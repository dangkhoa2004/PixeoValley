package com.pixeovalley.core.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import org.junit.jupiter.api.Test;

/** Vàng, nguyên liệu và lưu/nạp kho. Túi đồ và trang bị đang mặc có ở {@link VaultLoadoutTest}. */
class VaultTest {

    @Test
    void addGoldIgnoresNegativeAmounts() {
        Vault vault = new Vault();
        vault.addGold(120);
        vault.addGold(-50);
        assertEquals(120, vault.gold());
    }

    @Test
    void spendTakesGoldAndMaterialsTogetherOrNothing() {
        Vault vault = new Vault();
        vault.restore(100, Map.of("ore_iron", 3));
        assertEquals(false, vault.spend(Map.of("ore_iron", 5), 10));
        assertEquals(100, vault.gold());
        assertEquals(true, vault.spend(Map.of("ore_iron", 3), 40));
        assertEquals(60, vault.gold());
        assertEquals(Map.of(), vault.materials());
    }

    @Test
    void codecRoundTripKeepsGoldAndMaterials() {
        Vault vault = new Vault();
        vault.restore(500, Map.of("ore_iron", 4, "mana_essence", 2));
        Vault restored = VaultCodec.decode(VaultCodec.encode(vault));
        assertEquals(500, restored.gold());
        assertEquals(vault.materials(), restored.materials());
    }

    @Test
    void oldSaveKeysAreIgnored() {
        // Bản lưu cũ còn khóa của các hệ thống đã gỡ (mở khóa, đồ cất, thống kê lượt); đọc vẫn được,
        // phần còn dùng giữ nguyên.
        Vault vault = VaultCodec.decode(Map.of(
                VaultCodec.GOLD, "250",
                "unlocked", "CORE:void",
                "stash", "sword|EPIC|3",
                "stats", "4,6,42",
                "challenge", "2",
                "tutorial", "1",
                VaultCodec.MATERIALS, "ore_iron:2"));
        assertEquals(250, vault.gold());
        assertEquals(Map.of("ore_iron", 2), vault.materials());
    }

    @Test
    void corruptedFieldsFallBackToDefaults() {
        Vault vault = VaultCodec.decode(Map.of(
                VaultCodec.GOLD, "abc",
                VaultCodec.MATERIALS, "ore_iron:many,ember_shard:2"));
        assertEquals(0, vault.gold());
        assertEquals(Map.of("ember_shard", 2), vault.materials());
    }
}
