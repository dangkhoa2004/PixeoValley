package com.pixeovalley.core.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ForgeTest {

    private static final Forge.Config CONFIG = new Forge.Config(5, 2, 40, Map.of("ore_iron", 1),
            List.of(new Forge.Gem("ember_shard", Stat.ATTACK, 2)));
    private static final Recipe AXE = new Recipe("flame_axe", "Rìu lửa", "flame_axe", Rarity.UNCOMMON,
            Map.of("ore_iron", 3, "ember_shard", 4), 60);

    private static Vault vault(long gold, Map<String, Integer> materials) {
        Vault vault = new Vault();
        vault.restore(gold, materials);
        return vault;
    }

    @Test
    void craftSpendsGoldAndMaterialsOnlyOnSuccess() {
        Forge forge = new Forge(CONFIG);
        Vault vault = vault(100, Map.of("ore_iron", 3, "ember_shard", 4));

        assertEquals(Forge.Result.OK, forge.craft(vault, AXE));
        assertEquals(40, vault.gold());
        assertEquals(0, vault.materials().getOrDefault("ore_iron", 0));
        assertEquals(1, vault.bag().size());
        assertEquals("flame_axe", vault.bag().get(0).itemId());
    }

    @Test
    void craftFailsWithoutChangingVault() {
        Forge forge = new Forge(CONFIG);
        Vault vault = vault(100, Map.of("ore_iron", 2, "ember_shard", 4));

        assertEquals(Forge.Result.NOT_ENOUGH_MATERIALS, forge.craft(vault, AXE));
        assertEquals(100, vault.gold());
        assertEquals(2, vault.materials().get("ore_iron"));
        assertTrue(vault.bag().isEmpty());
    }

    @Test
    void enhanceCostGrowsWithLevel() {
        Forge forge = new Forge(CONFIG);
        Vault vault = vault(1000, Map.of("ore_iron", 10));
        vault.addToBag(OwnedItem.of("flame_axe", Rarity.COMMON));

        assertEquals(Forge.Result.OK, forge.enhance(vault, 0));
        assertEquals(1, vault.bagItem(0).orElseThrow().enhance());
        assertEquals(960, vault.gold());
        assertEquals(9, vault.materials().get("ore_iron"));

        assertEquals(Forge.Result.OK, forge.enhance(vault, 0));
        assertEquals(2, vault.bagItem(0).orElseThrow().enhance());
        assertEquals(880, vault.gold());
        assertEquals(7, vault.materials().get("ore_iron"));
    }

    @Test
    void enhanceStopsAtMaxLevel() {
        Forge forge = new Forge(new Forge.Config(1, 2, 0, Map.of(), List.of()));
        Vault vault = vault(0, Map.of());
        vault.addToBag(OwnedItem.of("flame_axe", Rarity.COMMON));

        assertEquals(Forge.Result.OK, forge.enhance(vault, 0));
        assertEquals(Forge.Result.MAX_LEVEL, forge.enhance(vault, 0));
    }

    @Test
    void socketRespectsSlotLimitAndGemList() {
        Forge forge = new Forge(CONFIG);
        Vault vault = vault(0, Map.of("ember_shard", 5, "ore_iron", 1));
        vault.addToBag(OwnedItem.of("flame_axe", Rarity.COMMON));

        assertEquals(Forge.Result.NOT_A_GEM, forge.socket(vault, 0, "ore_iron_unknown"));
        assertEquals(Forge.Result.OK, forge.socket(vault, 0, "ember_shard"));
        assertEquals(Forge.Result.OK, forge.socket(vault, 0, "ember_shard"));
        assertEquals(Forge.Result.SOCKETS_FULL, forge.socket(vault, 0, "ember_shard"));
        assertEquals(List.of("ember_shard", "ember_shard"), vault.bagItem(0).orElseThrow().gems());
        assertEquals(3, vault.materials().get("ember_shard"));
    }

    @Test
    void bagSurvivesCodecRoundTrip() {
        Vault vault = vault(5, Map.of());
        vault.addToBag(new OwnedItem("flame_axe", Rarity.RARE, 2, List.of("ember_shard", "ore_iron")));
        vault.addToBag(OwnedItem.of("frost_plate", Rarity.COMMON));

        Vault restored = VaultCodec.decode(VaultCodec.encode(vault));

        assertEquals(vault.bag(), restored.bag());
    }

    @Test
    void corruptBagEntriesAreSkipped() {
        Map<String, String> data = Map.of(VaultCodec.BAG, "flame_axe|RARE|1|ember_shard;broken;frost|NOPE|0|");
        Vault restored = VaultCodec.decode(data);

        assertEquals(1, restored.bag().size());
        assertEquals("flame_axe", restored.bag().get(0).itemId());
    }

    private static final Forge.Config FULL = new Forge.Config(5, 2, 40, Map.of("ore_iron", 1),
            List.of(new Forge.Gem("ember_shard", Stat.ATTACK, 2)),
            Map.of(Rarity.COMMON, Map.of("ore_iron", 1), Rarity.RARE, Map.of("ore_iron", 2, "ember_shard", 1)),
            List.of(new Forge.Transmute("iron_to_ember", "Quặng → Mảnh lửa", Map.of("ore_iron", 3),
                    Map.of("ember_shard", 1), 10)),
            new Forge.Engrave(20, Map.of("ore_iron", 2), List.of(new Forge.StatRoll(Stat.DEFENSE, 2))),
            List.of(new Forge.Rune("rune_flame", "Cổ ngữ Lửa", Stat.ATTACK_PERCENT, 8, 30,
                    Map.of("ember_shard", 2))));

    private static final ItemDef ARMOR = new ItemDef("armor", "Giáp", EquipSlot.ARMOR, "",
            Map.of(Stat.MAX_HP, 20.0), 0, 0);

    @Test
    void disassembleRefundsByRarityAndSocketedGems() {
        Forge forge = new Forge(FULL);
        Vault vault = vault(0, Map.of());
        vault.addToBag(new OwnedItem("flame_axe", Rarity.RARE, 0, List.of("ember_shard"), List.of()));

        assertEquals(Forge.Result.OK, forge.disassemble(vault, 0));
        assertTrue(vault.bag().isEmpty());
        assertEquals(2, vault.materials().get("ore_iron"));
        assertEquals(2, vault.materials().get("ember_shard"));
        assertEquals(Forge.Result.NO_ITEM, forge.disassemble(vault, 0));
    }

    @Test
    void transmuteSpendsSourceAndGoldForTarget() {
        Forge forge = new Forge(FULL);
        Vault vault = vault(15, Map.of("ore_iron", 3));

        assertEquals(Forge.Result.OK, forge.transmute(vault, 0));
        assertEquals(5, vault.gold());
        assertEquals(1, vault.materials().get("ember_shard"));
        assertFalse(vault.materials().containsKey("ore_iron"));
        assertEquals(Forge.Result.NOT_ENOUGH_GOLD, forge.transmute(vault, 0));
        assertEquals(Forge.Result.NO_RECIPE, forge.transmute(vault, 5));
    }

    @Test
    void engraveRollsFromPoolAndReplacesPreviousLine() {
        Forge forge = new Forge(FULL);
        Vault vault = vault(100, Map.of("ore_iron", 4));
        vault.addToBag(OwnedItem.of("armor_01", Rarity.COMMON));

        assertEquals(Forge.Result.OK, forge.engrave(vault, 0, new Random(1)));
        assertEquals(80, vault.gold());
        assertEquals(2, vault.materials().get("ore_iron"));
        OwnedItem.Bonus first = vault.bagItem(0).orElseThrow().extra(OwnedItem.Kind.ENGRAVING).orElseThrow();
        assertEquals(Stat.DEFENSE, first.stat());

        assertEquals(Forge.Result.OK, forge.engrave(vault, 0, new Random(1)));
        assertEquals(1, vault.bagItem(0).orElseThrow().extras().size());
        assertEquals(60, vault.gold());
        assertEquals(Forge.Result.NOT_ENOUGH_MATERIALS, forge.engrave(vault, 0, new Random(1)));
        assertEquals(60, vault.gold());
    }

    @Test
    void engraveWithoutPoolIsRejected() {
        Forge forge = new Forge(CONFIG);
        Vault vault = vault(100, Map.of("ore_iron", 4));
        vault.addToBag(OwnedItem.of("armor_01", Rarity.COMMON));

        assertEquals(Forge.Result.NO_OPTION, forge.engrave(vault, 0, new Random(1)));
        assertEquals(100, vault.gold());
    }

    @Test
    void inscribeAllowsOneRuneAndSpendsCost() {
        Forge forge = new Forge(FULL);
        Vault vault = vault(100, Map.of("ember_shard", 4));
        vault.addToBag(OwnedItem.of("armor_01", Rarity.COMMON));

        assertEquals(Forge.Result.OK, forge.inscribe(vault, 0, "rune_flame"));
        assertEquals(70, vault.gold());
        assertEquals(2, vault.materials().get("ember_shard"));
        assertEquals(Forge.Result.ALREADY_INSCRIBED, forge.inscribe(vault, 0, "rune_flame"));
        assertEquals(Forge.Result.NO_RECIPE, forge.inscribe(vault, 0, "rune_missing"));
    }

    @Test
    void socketAddsGemStatLineThatReachesInstance() {
        Forge forge = new Forge(FULL);
        Vault vault = vault(0, Map.of("ember_shard", 1));
        vault.addToBag(OwnedItem.of("armor_01", Rarity.COMMON));

        assertEquals(Forge.Result.OK, forge.socket(vault, 0, "ember_shard"));
        OwnedItem item = vault.bagItem(0).orElseThrow();
        assertEquals(List.of(new OwnedItem.Bonus(OwnedItem.Kind.GEM, "ember_shard", Stat.ATTACK, 2)), item.extras());
        double attack = Vault.instantiate(item, ARMOR).stats().get(Stat.ATTACK);
        assertEquals(2.0, attack);
    }

    @Test
    void instanceIncludesEngravingAndRuneLines() {
        OwnedItem item = OwnedItem.of("armor", Rarity.COMMON)
                .withExtra(new OwnedItem.Bonus(OwnedItem.Kind.ENGRAVING, "DEFENSE", Stat.DEFENSE, 2))
                .withExtra(new OwnedItem.Bonus(OwnedItem.Kind.RUNE, "rune_vital", Stat.MAX_HP, 5));

        var stats = Vault.instantiate(item, ARMOR).stats();
        double maxHp = stats.get(Stat.MAX_HP);
        double defense = stats.get(Stat.DEFENSE);

        assertEquals(25.0, maxHp);
        assertEquals(2.0, defense);
    }

    @Test
    void extraLinesSurviveCodecRoundTrip() {
        Vault vault = vault(0, Map.of());
        OwnedItem item = OwnedItem.of("armor_01", Rarity.EPIC)
                .withGem("ember_shard", Stat.ATTACK, 2)
                .withExtra(new OwnedItem.Bonus(OwnedItem.Kind.RUNE, "rune_flame", Stat.ATTACK_PERCENT, 8));
        vault.addToBag(item);

        Vault restored = VaultCodec.decode(VaultCodec.encode(vault));

        assertEquals(List.of(item), restored.bag());
    }

    @Test
    void goldMultiplierDiscountsEveryPrice() {
        Forge forge = new Forge(CONFIG);
        long full = forge.enhancePrice(2);
        forge.setGoldMultiplier(0.8);
        assertEquals(Math.round(full * 0.8), forge.enhancePrice(2));
        assertEquals(80, forge.price(100));
    }

    /** Hàm check... không đổi kho và luôn trả đúng kết quả mà thao tác thật sẽ trả. */
    @Test
    void checksMatchActionsAndNeverMutate() {
        Forge forge = new Forge(FULL);
        Vault poor = vault(0, Map.of());
        poor.addToBag(new OwnedItem("flame_axe", Rarity.COMMON, 0, List.of(), List.of()));
        Vault rich = vault(1000, Map.of("ore_iron", 20, "ember_shard", 20));
        rich.addToBag(new OwnedItem("flame_axe", Rarity.COMMON, 0, List.of(), List.of()));

        for (Vault v : List.of(poor, rich)) {
            long gold = v.gold();
            Map<String, Integer> mats = Map.copyOf(v.materials());
            Forge.Result[] checks = {
                    forge.checkCraft(v, AXE), forge.checkEnhance(v, 0), forge.checkSocket(v, 0, "ember_shard"),
                    forge.checkTransmute(v, 0), forge.checkEngrave(v, 0), forge.checkInscribe(v, 0, "rune_flame")};
            assertEquals(gold, v.gold());
            assertEquals(mats, v.materials());
            Forge.Result[] actions = {
                    forge.craft(copy(v), AXE), forge.enhance(copy(v), 0), forge.socket(copy(v), 0, "ember_shard"),
                    forge.transmute(copy(v), 0), forge.engrave(copy(v), 0, new Random(1)),
                    forge.inscribe(copy(v), 0, "rune_flame")};
            for (int i = 0; i < checks.length; i++) {
                assertEquals(actions[i], checks[i], "thao tác " + i);
            }
        }
        assertEquals(Forge.Result.NOT_ENOUGH_GOLD, forge.checkEnhance(poor, 0));
        assertEquals(Forge.Result.OK, forge.checkEnhance(rich, 0));
        assertEquals(Forge.Result.NO_ITEM, forge.checkEnhance(rich, 5));
        assertEquals(Forge.Result.NO_RECIPE, forge.checkCraft(rich, null));
    }

    @Test
    void enhanceMaterialsAndRefundArePreviewable() {
        Forge forge = new Forge(FULL);
        assertEquals(Map.of("ore_iron", 3), forge.enhanceMaterials(2));
        OwnedItem rare = new OwnedItem("flame_axe", Rarity.RARE, 0, List.of("ember_shard", "ore_iron"), List.of());
        assertEquals(Map.of("ore_iron", 3, "ember_shard", 2), forge.refund(rare));
        assertEquals(Map.of(), forge.refund(new OwnedItem("flame_axe", Rarity.EPIC, 0, List.of(), List.of())));
    }

    private static Vault copy(Vault source) {
        Vault v = vault(source.gold(), source.materials());
        source.bag().forEach(v::addToBag);
        return v;
    }
}
