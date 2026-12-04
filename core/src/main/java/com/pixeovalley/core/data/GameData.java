package com.pixeovalley.core.data;

import com.pixeovalley.core.sim.CharacterRules;
import com.pixeovalley.core.sim.EquipSlot;
import com.pixeovalley.core.sim.Forge;
import com.pixeovalley.core.sim.Hero;
import com.pixeovalley.core.sim.ItemDef;
import com.pixeovalley.core.sim.LootTable;
import com.pixeovalley.core.sim.MonsterDef;
import com.pixeovalley.core.sim.NpcDef;
import com.pixeovalley.core.sim.QuestDef;
import com.pixeovalley.core.sim.Rarity;
import com.pixeovalley.core.sim.Recipe;
import com.pixeovalley.core.sim.Stat;
import com.pixeovalley.core.sim.WorldConfig;
import com.pixeovalley.core.sim.WorldSkillDef;
import com.pixeovalley.core.sim.ZoneDef;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Toàn bộ dữ liệu cấu hình của game, đọc từ {@code assets/data/*.json}.
 * Đây là điểm duy nhất biết về định dạng JSON; mô phỏng chỉ nhận các đối tượng thuần Java.
 *
 * @param monsterProjectiles đường dẫn ảnh đạn của các quái tầm xa, theo id quái
 * @param items              mọi vật phẩm: trang bị, tiêu hao rồi nguyên liệu (theo thứ tự trong items.json)
 * @param loot               luật rơi đồ khi hạ quái (loot.json)
 * @param character          tiềm năng và nghề nghiệp (character.json)
 */
public record GameData(
        List<HeroDef> heroes,
        List<MonsterDef> monsters,
        Map<String, String> monsterProjectiles,
        List<ItemDef> items,
        LootTable.Rules loot,
        List<Recipe> recipes,
        List<NpcDef> npcs,
        List<QuestDef> quests,
        List<ZoneDef> zones,
        WorldConfig world,
        Forge.Config forge,
        CharacterRules character) {

    /**
     * Một nhân vật có thể chọn: chỉ số, sprite, ảnh đạn (null nếu đánh cận chiến) và âm thanh đòn đánh
     * (đường dẫn tương đối với assets/).
     */
    public record HeroDef(Hero.HeroStats stats, String sprite, String projectile, String attackSfx) {
        public String id() {
            return stats.id();
        }

        public String name() {
            return stats.name();
        }
    }

    public HeroDef hero(String id) {
        for (HeroDef h : heroes) {
            if (h.id().equals(id)) {
                return h;
            }
        }
        throw new IllegalArgumentException("Không có nhân vật: " + id);
    }

    /** Nạp dữ liệu bằng hàm đọc văn bản tùy ý; giúp kiểm thử chạy được mà không cần libGDX. */
    public static GameData load(Function<String, String> read) {
        JsonNode heroJson = JsonNode.parse(read.apply("assets/data/hero.json"));
        JsonNode monstersJson = JsonNode.parse(read.apply("assets/data/monsters.json"));
        JsonNode itemsJson = JsonNode.parse(read.apply("assets/data/items.json"));

        List<HeroDef> heroes = new ArrayList<>();
        for (JsonNode h : heroJson.get("heroes").children()) {
            Hero.HeroStats stats = new Hero.HeroStats(
                    h.getString("id"),
                    h.getString("name"),
                    h.getDouble("maxHp"),
                    h.getDouble("attack"),
                    h.getDouble("attacksPerSecond"),
                    h.getDouble("attackRange"),
                    h.getDouble("moveSpeed"),
                    h.getDouble("critChance"),
                    h.getDouble("critMultiplier"),
                    h.getDouble("lifeSteal", 0),
                    h.getDouble("defense", 0),
                    h.getDouble("projectileSpeed", 0));
            heroes.add(new HeroDef(stats, h.getString("sprite"), h.getString("projectile", null),
                    h.getString("attackSfx", null)));
        }

        Map<String, String> monsterProjectiles = new HashMap<>();
        List<MonsterDef> monsters = parseMonsters(monstersJson.get("monsters"), monsterProjectiles);

        List<ItemDef> items = new ArrayList<>();
        for (JsonNode i : itemsJson.get("equipment").children()) {
            items.add(parseItem(i, EquipSlot.valueOf(i.getString("slot"))));
        }
        for (JsonNode i : itemsJson.get("consumables").children()) {
            items.add(parseItem(i, null));
        }
        for (JsonNode i : itemsJson.get("materials").children()) {
            items.add(parseItem(i, null));
        }

        return new GameData(
                heroes,
                monsters,
                monsterProjectiles,
                items,
                parseLoot(JsonNode.parse(read.apply("assets/data/loot.json"))),
                parseRecipes(JsonNode.parse(read.apply("assets/data/recipes.json"))),
                parseNpcs(JsonNode.parse(read.apply("assets/data/npcs.json"))),
                parseQuests(JsonNode.parse(read.apply("assets/data/quests.json"))),
                parseZones(JsonNode.parse(read.apply("assets/data/zones.json"))),
                parseWorld(JsonNode.parse(read.apply("assets/data/world.json"))),
                parseForge(JsonNode.parse(read.apply("assets/data/forge.json"))),
                parseCharacter(JsonNode.parse(read.apply("assets/data/character.json"))));
    }

    /** Bảng rơi đồ dựng sẵn cho thế giới chính: luật trong loot.json, bể trang bị và mốc EXP của quái yếu nhất. */
    public LootTable lootTable() {
        int minExp = monsters.stream().mapToInt(MonsterDef::exp).min().orElse(0);
        return new LootTable(loot, items, minExp);
    }

    private static CharacterRules parseCharacter(JsonNode json) {
        JsonNode potential = json.get("potential");
        List<CharacterRules.Attribute> attributes = new ArrayList<>();
        for (JsonNode a : potential.get("attributes").children()) {
            attributes.add(new CharacterRules.Attribute(a.getString("id"), a.getString("name"),
                    a.getString("description", ""), parseStatMap(a.get("stats"))));
        }
        List<CharacterRules.Profession> professions = new ArrayList<>();
        for (JsonNode p : json.get("professions").children()) {
            JsonNode e = p.get("effects");
            CharacterRules.Effects effects = new CharacterRules.Effects(e.getDouble("forgeGoldDiscount", 0),
                    e.getDouble("potionHealBonus", 0), e.getDouble("itemDropBonus", 0), e.getDouble("goldBonus", 0),
                    e.getDouble("materialDropBonus", 0), e.getInt("materialExtra", 0));
            professions.add(new CharacterRules.Profession(p.getString("id"), p.getString("name"),
                    p.getInt("unlockLevel", 1), p.getString("description", ""), effects));
        }
        return new CharacterRules(potential.getInt("pointsPerLevel", 0), attributes,
                json.getLong("professionChangeGold", 0), professions);
    }

    private static LootTable.Rules parseLoot(JsonNode json) {
        List<LootTable.MaterialDrop> materials = new ArrayList<>();
        for (JsonNode m : json.get("materials").children()) {
            materials.add(new LootTable.MaterialDrop(m.getString("id"), m.getInt("weight", 1), m.getInt("min", 1),
                    m.getInt("max", 1)));
        }
        return new LootTable.Rules(json.getDouble("materialChance", 0), json.getDouble("equipmentChance", 0),
                json.getDouble("potionChance", 0), json.getDouble("expPerChanceStep", 25),
                json.getDouble("maxChanceMultiplier", 1), materials);
    }

    private static Forge.Config parseForge(JsonNode json) {
        Map<String, Integer> materials = new LinkedHashMap<>();
        for (JsonNode m : json.get("enhanceMaterials").children()) {
            materials.put(m.name(), m.asInt());
        }
        List<Forge.Gem> gems = new ArrayList<>();
        for (JsonNode g : json.get("gems").children()) {
            gems.add(new Forge.Gem(g.getString("material"), Stat.valueOf(g.getString("stat")),
                    g.getDouble("value", 0)));
        }
        Map<Rarity, Map<String, Integer>> disassemble = new LinkedHashMap<>();
        JsonNode refunds = json.get("disassemble");
        for (JsonNode r : JsonNode.childrenOf(refunds)) {
            disassemble.put(Rarity.valueOf(r.name()), counts(r));
        }
        List<Forge.Transmute> transmutes = new ArrayList<>();
        JsonNode alchemy = json.get("transmutes");
        for (JsonNode t : JsonNode.childrenOf(alchemy)) {
            transmutes.add(new Forge.Transmute(t.getString("id"), t.getString("name"), counts(t.get("from")),
                    counts(t.get("to")), t.getLong("gold", 0)));
        }
        Forge.Engrave engrave = Forge.Engrave.NONE;
        JsonNode eng = json.get("engrave");
        if (eng != null) {
            List<Forge.StatRoll> pool = new ArrayList<>();
            for (JsonNode p : eng.get("pool").children()) {
                pool.add(new Forge.StatRoll(Stat.valueOf(p.getString("stat")), p.getDouble("value", 0)));
            }
            engrave = new Forge.Engrave(eng.getLong("gold", 0), counts(eng.get("materials")), pool);
        }
        List<Forge.Rune> runes = new ArrayList<>();
        JsonNode runeList = json.get("runes");
        for (JsonNode r : JsonNode.childrenOf(runeList)) {
            runes.add(new Forge.Rune(r.getString("id"), r.getString("name"), Stat.valueOf(r.getString("stat")),
                    r.getDouble("value", 0), r.getLong("gold", 0), counts(r.get("materials"))));
        }
        return new Forge.Config(json.getInt("maxEnhance", 5), json.getInt("maxSockets", 2),
                json.getLong("enhanceGold", 40), materials, gems, disassemble, transmutes, engrave, runes);
    }

    /** Đọc một đối tượng JSON dạng {"id": số lượng}; đối tượng thiếu cho ra map rỗng. */
    private static Map<String, Integer> counts(JsonNode obj) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (JsonNode c : JsonNode.childrenOf(obj)) {
            counts.put(c.name(), c.asInt());
        }
        return counts;
    }

    private static WorldConfig parseWorld(JsonNode json) {
        JsonNode mana = json.get("mana");
        JsonNode regen = json.get("heroRegen");
        List<WorldSkillDef> skills = new ArrayList<>();
        for (JsonNode s : json.get("skills").children()) {
            skills.add(new WorldSkillDef(s.getString("id"), s.getString("name"), s.getString("description", ""),
                    WorldSkillDef.Kind.valueOf(s.getString("kind")), s.getDouble("mpCost", 0),
                    s.getDouble("cooldown", 0), s.getDouble("range", 0), s.getDouble("multiplier", 0),
                    s.getDouble("radius", 0), s.getInt("maxTargets", 0), s.getDouble("amount", 0),
                    s.getDouble("duration", 0), s.getInt("maxLevel", 1), s.getString("sfx", null)));
        }
        return new WorldConfig(json.get("exp").getInt("perLevel"), mana.getDouble("base"), mana.getDouble("perMaxHp"),
                mana.getDouble("regenCombatPerSecond"), mana.getDouble("regenPeacePerSecond"),
                regen.getDouble("delaySeconds"), regen.getDouble("percentPerSecond"),
                json.get("gold").getDouble("perKillMultiplier"), skills, parseStatMap(json.get("levelGrowth")));
    }

    /** Đọc {"STAT": số, ...}; thiếu mục thì trả về map rỗng. */
    private static Map<Stat, Double> parseStatMap(JsonNode obj) {
        Map<Stat, Double> out = new EnumMap<>(Stat.class);
        for (JsonNode s : JsonNode.childrenOf(obj)) {
            out.put(Stat.valueOf(s.name()), s.asDouble());
        }
        return out;
    }

    private static List<NpcDef> parseNpcs(JsonNode json) {
        List<NpcDef> npcs = new ArrayList<>();
        for (JsonNode n : json.get("npcs").children()) {
            npcs.add(new NpcDef(n.getString("id"), n.getString("name"), n.getString("role", ""),
                    n.getFloat("x"), n.getFloat("y"), n.getString("idle", ""), n.getString("sprite", null)));
        }
        return npcs;
    }

    private static List<QuestDef> parseQuests(JsonNode json) {
        List<QuestDef> quests = new ArrayList<>();
        for (JsonNode q : json.get("quests").children()) {
            JsonNode o = q.get("objective");
            QuestDef.Objective objective = new QuestDef.Objective(
                    QuestDef.Objective.Type.valueOf(o.getString("type")), o.getString("target"),
                    o.getInt("count", 1), o.getString("text"));
            quests.add(new QuestDef(q.getString("id"), q.getString("act", ""), q.getString("giver"),
                    q.getString("title"), strings(q.get("offer")), objective, strings(q.get("done")),
                    q.getLong("gold", 0), q.getInt("exp", 0)));
        }
        return quests;
    }

    private static List<ZoneDef> parseZones(JsonNode json) {
        List<ZoneDef> zones = new ArrayList<>();
        for (JsonNode z : json.get("zones").children()) {
            zones.add(new ZoneDef(z.getString("id"), z.getString("name"),
                    ZoneDef.Type.valueOf(z.getString("type")),
                    z.getFloat("x"), z.getFloat("y"), z.getFloat("w"), z.getFloat("h"),
                    z.getDouble("monsterScale", 1.0)));
        }
        return zones;
    }

    private static List<String> strings(JsonNode array) {
        List<String> out = new ArrayList<>();
        for (JsonNode s : array.children()) {
            out.add(s.asString());
        }
        return out;
    }

    private static List<Recipe> parseRecipes(JsonNode json) {
        List<Recipe> recipes = new ArrayList<>();
        for (JsonNode r : json.get("recipes").children()) {
            Map<String, Integer> inputs = new LinkedHashMap<>();
            for (JsonNode in : r.get("inputs").children()) {
                inputs.put(in.name(), in.asInt());
            }
            recipes.add(new Recipe(
                    r.getString("id"),
                    r.getString("name"),
                    r.getString("output"),
                    Rarity.valueOf(r.getString("rarity")),
                    inputs,
                    r.getInt("gold", 0)));
        }
        return recipes;
    }

    /** Đọc danh sách quái từ monsters.json; ảnh đạn của quái tầm xa được ghi vào {@code projectilesOut}. */
    static List<MonsterDef> parseMonsters(JsonNode array, Map<String, String> projectilesOut) {
        List<MonsterDef> result = new ArrayList<>();
        for (JsonNode m : array.children()) {
            String id = m.getString("id");
            String projectile = m.getString("projectile", null);
            if (projectile != null) {
                projectilesOut.put(id, projectile);
            }
            result.add(new MonsterDef(
                    id,
                    m.getString("name"),
                    m.getString("sprite"),
                    m.getDouble("maxHp"),
                    m.getDouble("attack"),
                    m.getDouble("defense", 0),
                    m.getDouble("attackRange"),
                    m.getDouble("attackCooldown"),
                    m.getDouble("moveSpeed"),
                    m.getDouble("projectileSpeed", 0),
                    m.getInt("exp"),
                    m.getInt("gold")));
        }
        return result;
    }

    private static ItemDef parseItem(JsonNode j, EquipSlot slot) {
        Map<Stat, Double> stats = new EnumMap<>(Stat.class);
        JsonNode statsJson = j.get("stats");
        if (statsJson != null) {
            for (JsonNode s : statsJson.children()) {
                stats.put(Stat.valueOf(s.name()), s.asDouble());
            }
        }
        return new ItemDef(
                j.getString("id"),
                j.getString("name"),
                slot,
                j.getString("icon"),
                stats,
                j.getDouble("heal", 0),
                j.getInt("weight", 1));
    }
}
