package com.pixeovalley.core.sim;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;

/**
 * Lò rèn ở thế giới chính: chế tạo trang bị từ công thức, rèn (nâng cấp), ép ngọc, giả kim (chuyển hóa nguyên liệu),
 * chạm khắc (dòng chỉ số ngẫu nhiên), khắc ấn (cổ ngữ) và giải trừ (phân rã lấy nguyên liệu lại).
 * Mọi thao tác trừ vàng/nguyên liệu từ {@link Vault} một lần, chỉ khi thành công. Thuần Java.
 */
public final class Forge {

    /** Kết quả một thao tác ở lò rèn. */
    public enum Result { OK, NO_RECIPE, NO_ITEM, NOT_ENOUGH_GOLD, NOT_ENOUGH_MATERIALS, MAX_LEVEL, SOCKETS_FULL,
        NOT_A_GEM, NO_OPTION, ALREADY_INSCRIBED }

    /** Một nguyên liệu dùng làm ngọc: cộng {@code value} cho chỉ số {@code stat} của trang bị. */
    public record Gem(String materialId, Stat stat, double value) {
    }

    /** Một khả năng của chạm khắc: chỉ số {@code stat} với giá trị {@code value}. */
    public record StatRoll(Stat stat, double value) {
    }

    /**
     * Chạm khắc: mỗi lần tốn {@code gold} và {@code materials}, rồi rút ngẫu nhiên một dòng từ {@code pool}
     * thay cho dòng cũ. Pool rỗng nghĩa là chưa mở chạm khắc.
     */
    public record Engrave(long gold, Map<String, Integer> materials, List<StatRoll> pool) {

        public static final Engrave NONE = new Engrave(0, Map.of(), List.of());

        public Engrave {
            materials = Map.copyOf(materials);
            pool = List.copyOf(pool);
        }
    }

    /** Công thức giả kim: đổi nguyên liệu {@code from} lấy {@code to}, tốn thêm {@code gold}. */
    public record Transmute(String id, String name, Map<String, Integer> from, Map<String, Integer> to, long gold) {

        public Transmute {
            from = Map.copyOf(from);
            to = Map.copyOf(to);
        }
    }

    /** Cổ ngữ khắc lên trang bị (mỗi trang bị một cổ ngữ): cộng {@code value} cho {@code stat}. */
    public record Rune(String id, String name, Stat stat, double value, long gold, Map<String, Integer> materials) {

        public Rune {
            materials = Map.copyOf(materials);
        }
    }

    /**
     * Cấu hình lấy từ forge.json.
     *
     * @param maxEnhance       cấp rèn cao nhất
     * @param maxSockets       số ô ngọc tối đa trên mỗi trang bị
     * @param enhanceGold      vàng cho lần rèn đầu tiên, các lần sau nhân theo cấp hiện tại + 1
     * @param enhanceMaterials nguyên liệu cho lần rèn đầu tiên, nhân theo cùng hệ số
     * @param gems             các nguyên liệu dùng làm ngọc
     * @param disassemble      nguyên liệu thu hồi khi giải trừ, theo độ hiếm của trang bị
     * @param transmutes       các công thức giả kim
     * @param engrave          luật chạm khắc
     * @param runes            các cổ ngữ khắc ấn
     */
    public record Config(int maxEnhance, int maxSockets, long enhanceGold, Map<String, Integer> enhanceMaterials,
                         List<Gem> gems, Map<Rarity, Map<String, Integer>> disassemble, List<Transmute> transmutes,
                         Engrave engrave, List<Rune> runes) {
        public Config {
            enhanceMaterials = Map.copyOf(enhanceMaterials);
            gems = List.copyOf(gems);
            Map<Rarity, Map<String, Integer>> refunds = new EnumMap<>(Rarity.class);
            disassemble.forEach((r, m) -> refunds.put(r, Map.copyOf(m)));
            disassemble = refunds;
            transmutes = List.copyOf(transmutes);
            engrave = engrave == null ? Engrave.NONE : engrave;
            runes = List.copyOf(runes);
        }

        /** Cấu hình chỉ có rèn và ngọc (không giải trừ, giả kim, chạm khắc, khắc ấn). */
        public Config(int maxEnhance, int maxSockets, long enhanceGold, Map<String, Integer> enhanceMaterials,
                      List<Gem> gems) {
            this(maxEnhance, maxSockets, enhanceGold, enhanceMaterials, gems, Map.of(), List.of(), Engrave.NONE,
                    List.of());
        }
    }

    private final Config config;

    /** Hệ số nhân giá vàng (1 là giá gốc; Thợ Rèn được giảm). */
    private double goldMultiplier = 1.0;

    /** Đặt hệ số nhân giá vàng cho mọi thao tác, ví dụ 0.8 khi được giảm 20%. */
    public void setGoldMultiplier(double multiplier) {
        goldMultiplier = Math.max(0, multiplier);
    }

    /** Giá vàng thực trả cho một mức giá gốc, sau hệ số nhân, làm tròn. */
    public long price(long baseGold) {
        return Math.round(baseGold * goldMultiplier);
    }

    /** Giá vàng để rèn trang bị đang ở cấp {@code level} lên cấp kế. */
    public long enhancePrice(int level) {
        return price(config.enhanceGold() * (level + 1));
    }

    public Forge(Config config) {
        this.config = config;
    }

    public Config config() {
        return config;
    }

    public Optional<Gem> gem(String materialId) {
        return config.gems().stream().filter(g -> g.materialId().equals(materialId)).findFirst();
    }

    public Optional<Rune> rune(String runeId) {
        return config.runes().stream().filter(r -> r.id().equals(runeId)).findFirst();
    }

    /*
     * Mỗi thao tác có một hàm check... chỉ kiểm tra (không đổi kho), dùng cho UI làm mờ nút và báo lý do; hàm thao
     * tác gọi lại đúng hàm check đó nên điều kiện hiển thị và điều kiện thật luôn khớp.
     */

    /** Kiểm tra chế tạo theo công thức. */
    public Result checkCraft(Vault vault, Recipe recipe) {
        if (recipe == null) {
            return Result.NO_RECIPE;
        }
        if (vault.gold() < price(recipe.gold())) {
            return Result.NOT_ENOUGH_GOLD;
        }
        return vault.hasMaterials(recipe.inputs()) ? Result.OK : Result.NOT_ENOUGH_MATERIALS;
    }

    /** Chế tạo trang bị theo công thức: trừ nguyên liệu và vàng rồi đưa trang bị vào túi. */
    public Result craft(Vault vault, Recipe recipe) {
        Result check = checkCraft(vault, recipe);
        if (check != Result.OK) {
            return check;
        }
        vault.spend(recipe.inputs(), price(recipe.gold()));
        vault.addToBag(OwnedItem.of(recipe.outputId(), recipe.rarity()));
        return Result.OK;
    }

    /** Nguyên liệu cần để rèn từ cấp {@code level} lên {@code level + 1}. */
    public Map<String, Integer> enhanceMaterials(int level) {
        Map<String, Integer> materials = new LinkedHashMap<>();
        config.enhanceMaterials().forEach((id, n) -> materials.put(id, n * (level + 1)));
        return materials;
    }

    /** Kiểm tra rèn trang bị thứ {@code index} trong túi. */
    public Result checkEnhance(Vault vault, int index) {
        Optional<OwnedItem> item = vault.bagItem(index);
        if (item.isEmpty()) {
            return Result.NO_ITEM;
        }
        int level = item.get().enhance();
        if (level >= config.maxEnhance()) {
            return Result.MAX_LEVEL;
        }
        if (vault.gold() < enhancePrice(level)) {
            return Result.NOT_ENOUGH_GOLD;
        }
        return vault.hasMaterials(enhanceMaterials(level)) ? Result.OK : Result.NOT_ENOUGH_MATERIALS;
    }

    /** Rèn trang bị thứ {@code index} trong túi lên một cấp. */
    public Result enhance(Vault vault, int index) {
        Result check = checkEnhance(vault, index);
        if (check != Result.OK) {
            return check;
        }
        OwnedItem item = vault.bagItem(index).orElseThrow();
        int level = item.enhance();
        vault.spend(enhanceMaterials(level), enhancePrice(level));
        vault.replaceBagItem(index, item.withEnhance(level + 1));
        return Result.OK;
    }

    /** Kiểm tra ép ngọc {@code materialId} vào trang bị thứ {@code index}. */
    public Result checkSocket(Vault vault, int index, String materialId) {
        Optional<OwnedItem> item = vault.bagItem(index);
        if (item.isEmpty()) {
            return Result.NO_ITEM;
        }
        if (gem(materialId).isEmpty()) {
            return Result.NOT_A_GEM;
        }
        if (item.get().gems().size() >= config.maxSockets()) {
            return Result.SOCKETS_FULL;
        }
        return vault.hasMaterials(Map.of(materialId, 1)) ? Result.OK : Result.NOT_ENOUGH_MATERIALS;
    }

    /**
     * Ép một nguyên liệu làm ngọc vào trang bị thứ {@code index}. Mỗi nguyên liệu tiêu hao một đơn vị và cộng
     * chỉ số của ngọc vào trang bị.
     */
    public Result socket(Vault vault, int index, String materialId) {
        Result check = checkSocket(vault, index, materialId);
        if (check != Result.OK) {
            return check;
        }
        Gem gem = gem(materialId).orElseThrow();
        vault.spend(Map.of(materialId, 1), 0);
        vault.replaceBagItem(index, vault.bagItem(index).orElseThrow().withGem(materialId, gem.stat(), gem.value()));
        return Result.OK;
    }

    /** Nguyên liệu thu hồi khi giải trừ: theo độ hiếm, cộng mỗi ngọc đã ép một đơn vị. */
    public Map<String, Integer> refund(OwnedItem item) {
        Map<String, Integer> refund = new LinkedHashMap<>(config.disassemble().getOrDefault(item.rarity(),
                Map.of()));
        for (String gem : item.gems()) {
            refund.merge(gem, 1, Integer::sum);
        }
        return refund;
    }

    /**
     * Giải trừ trang bị thứ {@code index} trong túi: bỏ món đó và trả lại nguyên liệu theo độ hiếm, cùng mỗi ngọc
     * đã ép một nguyên liệu tương ứng.
     */
    public Result disassemble(Vault vault, int index) {
        Optional<OwnedItem> item = vault.bagItem(index);
        if (item.isEmpty()) {
            return Result.NO_ITEM;
        }
        vault.removeBagItem(index);
        vault.addMaterials(refund(item.get()));
        return Result.OK;
    }

    /** Kiểm tra giả kim theo công thức thứ {@code index}. */
    public Result checkTransmute(Vault vault, int index) {
        if (index < 0 || index >= config.transmutes().size()) {
            return Result.NO_RECIPE;
        }
        Transmute t = config.transmutes().get(index);
        if (vault.gold() < price(t.gold())) {
            return Result.NOT_ENOUGH_GOLD;
        }
        return vault.hasMaterials(t.from()) ? Result.OK : Result.NOT_ENOUGH_MATERIALS;
    }

    /** Giả kim: đổi nguyên liệu của công thức thứ {@code index} trong danh sách. */
    public Result transmute(Vault vault, int index) {
        Result check = checkTransmute(vault, index);
        if (check != Result.OK) {
            return check;
        }
        Transmute t = config.transmutes().get(index);
        vault.spend(t.from(), price(t.gold()));
        vault.addMaterials(t.to());
        return Result.OK;
    }

    /** Kiểm tra chạm khắc trang bị thứ {@code index}. */
    public Result checkEngrave(Vault vault, int index) {
        Engrave rule = config.engrave();
        if (rule.pool().isEmpty()) {
            return Result.NO_OPTION;
        }
        if (vault.bagItem(index).isEmpty()) {
            return Result.NO_ITEM;
        }
        if (vault.gold() < price(rule.gold())) {
            return Result.NOT_ENOUGH_GOLD;
        }
        return vault.hasMaterials(rule.materials()) ? Result.OK : Result.NOT_ENOUGH_MATERIALS;
    }

    /**
     * Chạm khắc: thay dòng chỉ số chạm khắc của trang bị thứ {@code index} bằng một dòng rút ngẫu nhiên từ pool.
     * Lần đầu thêm dòng, các lần sau đục lại (dòng cũ bị thay).
     */
    public Result engrave(Vault vault, int index, Random rng) {
        Result check = checkEngrave(vault, index);
        if (check != Result.OK) {
            return check;
        }
        Engrave rule = config.engrave();
        StatRoll roll = rule.pool().get(rng.nextInt(rule.pool().size()));
        vault.spend(rule.materials(), price(rule.gold()));
        vault.replaceBagItem(index, vault.bagItem(index).orElseThrow().withExtra(new OwnedItem.Bonus(
                OwnedItem.Kind.ENGRAVING, roll.stat().name(), roll.stat(), roll.value())));
        return Result.OK;
    }

    /** Kiểm tra khắc cổ ngữ {@code runeId} lên trang bị thứ {@code index}. */
    public Result checkInscribe(Vault vault, int index, String runeId) {
        Optional<OwnedItem> item = vault.bagItem(index);
        if (item.isEmpty()) {
            return Result.NO_ITEM;
        }
        Optional<Rune> rune = rune(runeId);
        if (rune.isEmpty()) {
            return Result.NO_RECIPE;
        }
        if (item.get().extra(OwnedItem.Kind.RUNE).isPresent()) {
            return Result.ALREADY_INSCRIBED;
        }
        if (vault.gold() < price(rune.get().gold())) {
            return Result.NOT_ENOUGH_GOLD;
        }
        return vault.hasMaterials(rune.get().materials()) ? Result.OK : Result.NOT_ENOUGH_MATERIALS;
    }

    /** Khắc ấn cổ ngữ {@code runeId} lên trang bị thứ {@code index}. Mỗi trang bị chỉ có một cổ ngữ. */
    public Result inscribe(Vault vault, int index, String runeId) {
        Result check = checkInscribe(vault, index, runeId);
        if (check != Result.OK) {
            return check;
        }
        Rune r = rune(runeId).orElseThrow();
        vault.spend(r.materials(), price(r.gold()));
        vault.replaceBagItem(index, vault.bagItem(index).orElseThrow().withExtra(new OwnedItem.Bonus(
                OwnedItem.Kind.RUNE, r.id(), r.stat(), r.value())));
        return Result.OK;
    }
}
