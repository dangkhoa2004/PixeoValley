package com.pixeovalley.client.ui.model;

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

/** So sánh chỉ số trang bị và nội dung tooltip. */
class ItemCompareTest {

    private static ItemInstance item(Rarity rarity, int enhance, Map<Stat, Double> stats) {
        ItemDef def = new ItemDef("sword", "Kiếm", EquipSlot.WEAPON, "icon.png", stats, 0, 1);
        return new ItemInstance(def, rarity, stats, enhance);
    }


    @Test
    void compareListsEveryStatOnEitherSide() {
        ItemInstance old = item(Rarity.COMMON, 0, Map.of(Stat.ATTACK, 4.0));
        ItemInstance next = item(Rarity.RARE, 0, Map.of(Stat.ATTACK, 6.0, Stat.MAX_HP, 20.0));
        List<ItemCompare.Line> lines = ItemCompare.compare(old, next);
        assertEquals(2, lines.size());
        ItemCompare.Line attack = lines.stream().filter(l -> l.stat() == Stat.ATTACK).findFirst().orElseThrow();
        assertEquals(2.0, attack.delta(), 1e-9);
        ItemCompare.Line hp = lines.stream().filter(l -> l.stat() == Stat.MAX_HP).findFirst().orElseThrow();
        assertEquals(0.0, hp.current(), 1e-9);
        assertEquals(20.0, hp.candidate(), 1e-9);
    }

    @Test
    void compareWithoutEquippedItemTreatsCurrentAsZero() {
        ItemInstance next = item(Rarity.COMMON, 0, Map.of(Stat.DEFENSE, 3.0));
        List<ItemCompare.Line> lines = ItemCompare.compare(null, next);
        assertEquals(1, lines.size());
        assertEquals(3.0, lines.get(0).delta(), 1e-9);
    }

    @Test
    void tooltipColorsStatChangesAgainstEquippedItem() {
        ItemInstance equipped = item(Rarity.COMMON, 0, Map.of(Stat.ATTACK, 5.0, Stat.DEFENSE, 4.0));
        ItemInstance ground = item(Rarity.RARE, 2, Map.of(Stat.ATTACK, 8.0, Stat.MAX_HP, 10.0));
        List<ItemCompare.TipLine> lines = ItemCompare.tooltip(ground, equipped);
        assertEquals("Kiếm +2", lines.get(0).text());
        assertEquals(ItemCompare.Hue.TITLE, lines.get(0).hue());
        ItemCompare.TipLine attack = lines.stream().filter(l -> l.text().startsWith("Tấn công")).findFirst().orElseThrow();
        assertEquals(ItemCompare.Hue.GOOD, attack.hue());
        assertTrue(attack.text().contains("+3.0"));
        ItemCompare.TipLine defense = lines.stream().filter(l -> l.text().startsWith("Phòng thủ")).findFirst().orElseThrow();
        assertEquals(ItemCompare.Hue.BAD, defense.hue(), "mất chỉ số so với đồ đang mặc phải hiện màu xấu");
        assertTrue(lines.get(lines.size() - 1).text().startsWith("Đang mặc"));
    }

    @Test
    void tooltipWithoutComparisonHasNoEquippedLine() {
        ItemInstance only = item(Rarity.UNCOMMON, 0, Map.of(Stat.ATTACK, 3.0));
        List<ItemCompare.TipLine> lines = ItemCompare.tooltip(only, null);
        assertTrue(lines.stream().noneMatch(l -> l.text().startsWith("Đang mặc")));
        assertEquals("Độ hiếm: Không thường", lines.get(1).text());
    }

    @Test
    void fractionStatsDisplayAsPercent() {
        assertEquals("10.0%", ItemCompare.format(Stat.CRIT_CHANCE, 0.1));
        assertEquals("+40.0%", ItemCompare.signedDelta(Stat.CRIT_DAMAGE, 0.4));
        assertEquals("-8%", ItemCompare.signedDelta(Stat.MOVE_SPEED_PERCENT, -8));
    }
}
