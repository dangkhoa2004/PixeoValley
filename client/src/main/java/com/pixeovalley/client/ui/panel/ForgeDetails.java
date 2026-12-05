package com.pixeovalley.client.ui.panel;

import com.badlogic.gdx.graphics.Color;
import com.pixeovalley.client.ui.panel.ForgePanel.Line;
import com.pixeovalley.client.ui.panel.ForgePanel.Tab;
import com.pixeovalley.core.sim.Forge;
import com.pixeovalley.core.sim.ItemDef;
import com.pixeovalley.core.sim.ItemInstance;
import com.pixeovalley.core.sim.OwnedItem;
import com.pixeovalley.core.sim.Recipe;
import com.pixeovalley.core.sim.Stat;
import com.pixeovalley.core.sim.Vault;
import com.pixeovalley.client.ui.model.ItemCompare;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static com.pixeovalley.client.ui.panel.ForgePanel.BAD;
import static com.pixeovalley.client.ui.panel.ForgePanel.GOOD;
import static com.pixeovalley.client.ui.panel.ForgePanel.LACK;
import static com.pixeovalley.client.ui.panel.ForgePanel.MUTED;
import static com.pixeovalley.client.ui.panel.ForgePanel.OK;
import static com.pixeovalley.client.ui.panel.ForgePanel.TEXT;

/**
 * Mô tả cột phải của Lò rèn: tên, chỉ số trước → sau, chi phí và nguyên liệu còn thiếu của thao tác đang chọn.
 * Chỉ tạo dòng chữ, không vẽ; {@link ForgePanel} vẽ các dòng này.
 */
final class ForgeDetails {

    private final Forge forge;
    private final Map<String, ItemDef> defs;
    private final List<Recipe> recipes;
    /** Ngữ cảnh của lần {@link #build} gần nhất. */
    private Tab tab;
    private int selected;
    private int focusGem;
    private int runeChoice;

    ForgeDetails(Forge forge, Map<String, ItemDef> defs, List<Recipe> recipes) {
        this.forge = forge;
        this.defs = defs;
        this.recipes = recipes;
    }

    private Recipe recipeAt(int index) {
        return index >= 0 && index < recipes.size() ? recipes.get(index) : null;
    }

    private Forge.Transmute transmuteAt(int index) {
        List<Forge.Transmute> list = forge.config().transmutes();
        return index >= 0 && index < list.size() ? list.get(index) : null;
    }

    private Optional<Forge.Rune> runeAt(int index) {
        List<Forge.Rune> list = forge.config().runes();
        return index >= 0 && index < list.size() ? Optional.of(list.get(index)) : Optional.empty();
    }

    private static OwnedItem bagItem(Vault vault, int index) {
        return vault.bagItem(index).orElse(null);
    }

    private ItemDef defOf(String id) {
        return defs.get(id);
    }

    private String itemName(String id) {
        ItemDef def = defs.get(id);
        return def == null ? id : def.name();
    }

    private static String signed(Stat stat, double value) {
        return (value < 0 ? "" : "+") + ItemCompare.format(stat, value);
    }

    private static Color rarityColor(com.pixeovalley.core.sim.Rarity rarity) {
        return ForgePanel.rarityColor(rarity);
    }

    List<Line> build(Tab t, Vault vault, int sel, int gem, int rune) {
        this.tab = t;
        this.selected = sel;
        this.focusGem = gem;
        this.runeChoice = rune;
        List<Line> out = new ArrayList<>();
        switch (tab) {
            case CRAFT -> craftDetail(vault, out);
            case ENHANCE -> enhanceDetail(vault, out);
            case SOCKET -> socketDetail(vault, out);
            case ALCHEMY -> alchemyDetail(vault, out);
            case ENGRAVE -> engraveDetail(vault, out);
            case INSCRIBE -> inscribeDetail(vault, out);
            case DISASSEMBLE -> disassembleDetail(vault, out);
        }
        return out;
    }

    private void craftDetail(Vault vault, List<Line> out) {
        Recipe recipe = recipeAt(selected);
        ItemDef def = recipe == null ? null : defOf(recipe.outputId());
        if (recipe == null || def == null) {
            return;
        }
        ItemInstance preview = ItemInstance.of(def, recipe.rarity());
        Color rc = rarityColor(recipe.rarity());
        out.add(new Line(def.name(), false, rc));
        out.add(new Line(recipe.rarity().name() + "  ·  " + ItemCompare.rarityLabel(recipe.rarity()), true, rc));
        out.add(new Line("Chỉ số trước → sau (so với trang bị đang mặc):", true, MUTED));

        ItemInstance equipped = vault.loadoutItem(def.slot())
                .map(o -> Vault.instantiate(o, defOf(o.itemId())))
                .orElse(null);
        if (equipped == null) {
            out.add(new Line("Chưa có trang bị cùng ô để so sánh.", true, MUTED));
            addCompare(out, Map.of(), preview.stats());
        } else {
            out.add(new Line("Đang mặc: " + equipped.def().name(), true, MUTED));
            addCompare(out, equipped.stats(), preview.stats());
        }
    }

    private void enhanceDetail(Vault vault, List<Line> out) {
        OwnedItem item = bagItem(vault, selected);
        ItemDef def = item == null ? null : defOf(item.itemId());
        if (item == null || def == null) {
            return;
        }
        Color rc = rarityColor(item.rarity());
        out.add(new Line(def.name() + (item.enhance() > 0 ? "  +" + item.enhance() : ""), false, rc));
        out.add(new Line(item.rarity().name() + "  ·  Cấp +" + item.enhance() + "/" + forge.config().maxEnhance(),
                true, rc));
        ItemInstance before = Vault.instantiate(item, def);
        if (item.enhance() >= forge.config().maxEnhance()) {
            out.add(new Line("Đã đạt cấp rèn tối đa; không thể rèn thêm.", true, MUTED));
            return;
        }
        ItemInstance after = Vault.instantiate(item.withEnhance(item.enhance() + 1), def);
        out.add(new Line("Cấp: +" + item.enhance() + " → +" + (item.enhance() + 1), true, TEXT));
        addCompare(out, before.stats(), after.stats());
    }

    private void socketDetail(Vault vault, List<Line> out) {
        OwnedItem item = bagItem(vault, selected);
        ItemDef def = item == null ? null : defOf(item.itemId());
        if (item == null || def == null) {
            return;
        }
        Color rc = rarityColor(item.rarity());
        out.add(new Line(def.name(), false, rc));
        out.add(new Line("Ô ngọc " + item.gems().size() + "/" + forge.config().maxSockets()
                + (item.gems().isEmpty() ? "" : "  ·  Đã khảm: " + gemNames(item)), true, MUTED));
        ItemInstance before = Vault.instantiate(item, def);
        List<Forge.Gem> gems = forge.config().gems();
        ItemInstance after = before;
        if (focusGem >= 0 && focusGem < gems.size()) {
            Forge.Gem gem = gems.get(focusGem);
            out.add(new Line("Ngọc chọn: " + itemName(gem.materialId()) + " (" + signed(gem.stat(), gem.value())
                    + " " + ItemCompare.label(gem.stat()) + ")", true, TEXT));
            if (item.gems().size() < forge.config().maxSockets()) {
                after = Vault.instantiate(item.withGem(gem.materialId(), gem.stat(), gem.value()), def);
            }
        }
        addCompare(out, before.stats(), after.stats());
    }

    private void alchemyDetail(Vault vault, List<Line> out) {
        Forge.Transmute tr = transmuteAt(selected);
        if (tr == null) {
            return;
        }
        out.add(new Line(tr.name(), false, TEXT));
        out.add(new Line("Nguyên liệu cần:", true, MUTED));
        for (Map.Entry<String, Integer> e : tr.from().entrySet()) {
            int have = vault.materials().getOrDefault(e.getKey(), 0);
            out.add(new Line("   " + itemName(e.getKey()) + " (" + have + "/" + e.getValue() + ")", true,
                    have >= e.getValue() ? OK : LACK));
        }
        out.add(new Line("   Vàng (" + vault.gold() + "/" + forge.price(tr.gold()) + ")", true,
                vault.gold() >= forge.price(tr.gold()) ? OK : LACK));
        out.add(new Line("Nhận được:", true, MUTED));
        for (Map.Entry<String, Integer> e : tr.to().entrySet()) {
            out.add(new Line("   " + e.getValue() + " × " + itemName(e.getKey()), true, GOOD));
        }
    }

    private void engraveDetail(Vault vault, List<Line> out) {
        OwnedItem item = bagItem(vault, selected);
        ItemDef def = item == null ? null : defOf(item.itemId());
        if (item == null || def == null) {
            return;
        }
        out.add(new Line(def.name(), false, rarityColor(item.rarity())));
        Optional<OwnedItem.Bonus> current = item.extra(OwnedItem.Kind.ENGRAVING);
        out.add(new Line(current.map(b -> "Dòng hiện tại: " + signed(b.stat(), b.value()) + " "
                + ItemCompare.label(b.stat())).orElse("Chưa có dòng chạm khắc."), true,
                current.isPresent() ? TEXT : MUTED));
        Forge.Engrave rule = forge.config().engrave();
        if (rule.pool().isEmpty()) {
            out.add(new Line("Chạm khắc chưa được mở.", true, LACK));
            return;
        }
        out.add(new Line("Có thể rút ngẫu nhiên:", true, MUTED));
        for (Forge.StatRoll roll : rule.pool()) {
            out.add(new Line("   " + signed(roll.stat(), roll.value()) + " " + ItemCompare.label(roll.stat()), true,
                    TEXT));
        }
        out.add(new Line("Đục lại sẽ thay dòng hiện tại.", true, MUTED));
        long engraveGold = forge.price(rule.gold());
        out.add(new Line("Chi phí: " + engraveGold + " vàng (" + vault.gold() + "/" + engraveGold + ")", true,
                vault.gold() >= forge.price(rule.gold()) ? OK : LACK));
    }

    private void inscribeDetail(Vault vault, List<Line> out) {
        OwnedItem item = bagItem(vault, selected);
        ItemDef def = item == null ? null : defOf(item.itemId());
        if (item == null || def == null) {
            return;
        }
        out.add(new Line(def.name(), false, rarityColor(item.rarity())));
        Optional<OwnedItem.Bonus> current = item.extra(OwnedItem.Kind.RUNE);
        if (current.isPresent()) {
            out.add(new Line("Đã có cổ ngữ: " + runeName(current.get().source()) + ". Mỗi trang bị chỉ có một cổ ngữ.",
                    true, MUTED));
            return;
        }
        Optional<Forge.Rune> chosen = runeAt(runeChoice);
        if (chosen.isEmpty()) {
            return;
        }
        Forge.Rune rune = chosen.get();
        out.add(new Line("Cổ ngữ chọn: " + rune.name(), true, TEXT));
        ItemInstance before = Vault.instantiate(item, def);
        ItemInstance after = Vault.instantiate(item.withExtra(new OwnedItem.Bonus(OwnedItem.Kind.RUNE, rune.id(),
                rune.stat(), rune.value())), def);
        addCompare(out, before.stats(), after.stats());
        long runeGold = forge.price(rune.gold());
        out.add(new Line("Chi phí: " + runeGold + " vàng (" + vault.gold() + "/" + runeGold + ")", true,
                vault.gold() >= forge.price(rune.gold()) ? OK : LACK));
        for (Map.Entry<String, Integer> e : rune.materials().entrySet()) {
            int have = vault.materials().getOrDefault(e.getKey(), 0);
            out.add(new Line("   " + itemName(e.getKey()) + " (" + have + "/" + e.getValue() + ")", true,
                    have >= e.getValue() ? OK : LACK));
        }
    }

    private void disassembleDetail(Vault vault, List<Line> out) {
        OwnedItem item = bagItem(vault, selected);
        ItemDef def = item == null ? null : defOf(item.itemId());
        if (item == null || def == null) {
            return;
        }
        out.add(new Line(def.name(), false, rarityColor(item.rarity())));
        out.add(new Line("Thu hồi khi giải trừ:", true, MUTED));
        Map<String, Integer> refund = forge.refund(item);
        if (refund.isEmpty()) {
            out.add(new Line("   Không thu hồi được nguyên liệu.", true, LACK));
        }
        for (Map.Entry<String, Integer> e : refund.entrySet()) {
            out.add(new Line("   " + e.getValue() + " × " + itemName(e.getKey()), true, GOOD));
        }
        out.add(new Line("Trang bị và các dòng chỉ số sẽ mất vĩnh viễn.", true, LACK));
    }

    /** Dòng "Tên: trước → sau (+chênh lệch)" cho mọi chỉ số có ở một trong hai phía. */
    private static void addCompare(List<Line> out, Map<Stat, Double> before, Map<Stat, Double> after) {
        EnumSet<Stat> stats = EnumSet.noneOf(Stat.class);
        stats.addAll(before.keySet());
        stats.addAll(after.keySet());
        if (stats.isEmpty()) {
            out.add(new Line("Không có chỉ số.", true, MUTED));
            return;
        }
        for (Stat stat : stats) {
            double b = before.getOrDefault(stat, 0.0);
            double a = after.getOrDefault(stat, 0.0);
            double delta = a - b;
            boolean same = Math.abs(delta) < 1e-9;
            Color color = same ? TEXT : (delta > 0 ? GOOD : BAD);
            String tail = same ? "" : "  (" + ItemCompare.signedDelta(stat, delta) + ")";
            out.add(new Line(ItemCompare.label(stat) + ": " + signed(stat, b) + " → " + signed(stat, a) + tail, true,
                    color));
        }
    }

    /** Tên các ngọc đã khảm, cách nhau bằng dấu phẩy. */
    String gemNames(OwnedItem item) {
        StringBuilder sb = new StringBuilder();
        for (String gem : item.gems()) {
            if (sb.length() > 0) {
                sb.append(", ");
            }
            sb.append(itemName(gem));
        }
        return sb.toString();
    }

    String runeName(String runeId) {
        return forge.rune(runeId).map(Forge.Rune::name).orElse(runeId);
    }
}
