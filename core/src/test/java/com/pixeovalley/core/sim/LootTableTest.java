package com.pixeovalley.core.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.pixeovalley.core.data.GameData;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Random;
import org.junit.jupiter.api.Test;

class LootTableTest {

    private static final ItemDef SWORD = new ItemDef("sword", "Kiếm", EquipSlot.WEAPON, "",
            Map.of(Stat.ATTACK, 5.0), 0, 1);
    private static final ItemDef CRAFT_ONLY = new ItemDef("plate", "Giáp rèn", EquipSlot.ARMOR, "",
            Map.of(Stat.DEFENSE, 5.0), 0, 0);
    private static final ItemDef POTION = new ItemDef("potion", "Bình máu", null, "", Map.of(), 30, 5);

    private static MonsterDef monster(int exp) {
        return new MonsterDef("m" + exp, "Quái", "", 10, 1, 0, 20, 1, 0, 0, exp, 1);
    }

    private static LootTable table(double materialChance, double equipmentChance) {
        return new LootTable(new LootTable.Rules(materialChance, equipmentChance, 0, 25, 3,
                List.of(new LootTable.MaterialDrop("ore_iron", 1, 1, 3))), List.of(SWORD, CRAFT_ONLY, POTION), 10);
    }

    @Test
    void strongerMonstersGetHigherDropChanceUpToTheCap() {
        LootTable loot = table(0.1, 0.1);
        assertEquals(1.0, loot.chanceMultiplier(monster(10)), 1e-9);
        assertEquals(2.0, loot.chanceMultiplier(monster(35)), 1e-9);
        assertEquals(3.0, loot.chanceMultiplier(monster(500)), 1e-9);
    }

    @Test
    void zeroChanceNeverDrops() {
        LootTable loot = table(0, 0);
        Random rng = new Random(3);
        for (int i = 0; i < 200; i++) {
            assertTrue(loot.roll(monster(500), rng).isEmpty());
        }
    }

    @Test
    void onlyDroppableEquipmentFallsAndMaterialCountsStayInRange() {
        LootTable loot = table(1, 1);
        Random rng = new Random(7);
        for (int i = 0; i < 200; i++) {
            LootTable.Drop drop = loot.roll(monster(10), rng);
            int ore = drop.materials().get("ore_iron");
            assertTrue(ore >= 1 && ore <= 3, "số quặng ngoài khoảng: " + ore);
            assertEquals(1, drop.items().size());
            // Giáp có weight 0 chỉ rèn ra được; bình máu không phải trang bị.
            assertEquals("sword", drop.items().get(0).itemId());
        }
    }

    @Test
    void sellValueMatchesItemInstance() {
        LootTable loot = table(1, 1);
        OwnedItem rare = OwnedItem.of("sword", Rarity.RARE);
        assertEquals(ItemInstance.of(SWORD, Rarity.RARE).sellValue(), loot.sellValue(rare));
        assertNotEquals(0, loot.sellValue(rare));
    }

    @Test
    void gameDataLootIsValidAndDropsKnownMaterials() {
        GameData data = GameData.load(path -> {
            try {
                return Files.readString(Path.of(path));
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
        });
        LootTable loot = data.lootTable();
        Random rng = new Random(11);
        int materialDrops = 0;
        for (int i = 0; i < 2000; i++) {
            LootTable.Drop drop = loot.roll(data.monsters().get(0), rng);
            for (String id : drop.materials().keySet()) {
                assertTrue(data.items().stream().anyMatch(it -> it.id().equals(id)), "nguyên liệu lạ: " + id);
                materialDrops++;
            }
        }
        // Quái yếu nhất rơi nguyên liệu khoảng 35% số lần.
        assertTrue(materialDrops > 500 && materialDrops < 900, "số lần rơi nguyên liệu: " + materialDrops);
    }

    @Test
    void potionsDropFromTheConsumablePool() {
        LootTable loot = new LootTable(new LootTable.Rules(0, 0, 1, 25, 3, List.of()), List.of(SWORD, POTION), 10);
        LootTable.Drop drop = loot.roll(monster(10), new Random(5));
        assertEquals(List.of(OwnedItem.of("potion", Rarity.COMMON)), drop.items());
        assertEquals(POTION, loot.item("potion"));
    }
}
