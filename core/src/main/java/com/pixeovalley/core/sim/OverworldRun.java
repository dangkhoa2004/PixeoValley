package com.pixeovalley.core.sim;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.List;
import java.util.Optional;
import java.util.Random;

/**
 * Trạng thái và luật chơi của thế giới chính: vị trí hero, quái, đạn, đánh thường, kỹ năng, EXP, vàng, nhiệm vụ,
 * vùng và hồi sinh. Thuần Java, không phụ thuộc libGDX; màn hình chỉ
 * gửi input vào, đọc trạng thái để vẽ và lấy sự kiện qua {@link #drainEvents()}.
 *
 * <p>Đơn vị: pixel bản đồ (ô 16 px), gốc tọa độ ở góc dưới-trái.
 */
public final class OverworldRun {

    /** Thời gian chờ giữa hai lần uống bình máu (giây). */
    public static final float POTION_COOLDOWN = 1.5f;

    /** Kết quả uống bình máu. */
    public enum PotionResult { OK, NO_POTION, FULL_HP, COOLDOWN, NOT_A_POTION }

    /** Khoảng cách tối đa (pixel bản đồ) để nói chuyện với NPC. */
    public static final float NPC_TALK_RANGE = 96;

    private final WorldConfig config;
    private final WorldHero hero;
    private final WorldCombat combat;
    private final QuestTracker quests;
    private final Vault vault;
    private final LootTable loot;
    private final CharacterRules character;
    private final Random random;
    private final LandCheck land;
    private final float mapWidth;
    private final float mapHeight;
    private final List<WorldMonster> monsters;
    private final List<ZoneDef> zones;
    private final List<NpcDef> npcs;
    private final List<WorldProjectile> projectiles = new ArrayList<>();
    private final List<OverworldEvent> events = new ArrayList<>();

    private Progression progression;
    private float x;
    private float y;
    private boolean moving;
    private boolean facingRight = true;
    private boolean autoAttack = true;
    /** Vùng hero đang đứng, xác định ngay từ đầu để vùng hòa bình có hiệu lực từ bước đầu tiên. */
    private ZoneDef currentZone;
    /** Đã báo vùng hiện tại cho nhiệm vụ chưa; false khi vừa tạo hoặc vừa hồi sinh sang chỗ mới. */
    private boolean zoneReported;
    private boolean saveRequested;
    private float potionCooldown;

    /** Dữ liệu cố định của thế giới chính: bản đồ, quái đặt sẵn, vùng và NPC. */
    public record World(float width, float height, LandCheck land, List<WorldMonster> monsters, List<ZoneDef> zones,
                        List<NpcDef> npcs) {
        public World {
            monsters = List.copyOf(monsters);
            zones = List.copyOf(zones);
            npcs = List.copyOf(npcs);
        }
    }

    /**
     * @param vault  kho của người chơi: nhận vàng, nguyên liệu và trang bị khi hạ quái và hoàn thành nhiệm vụ
     * @param loot      bảng rơi đồ khi hạ quái
     * @param character luật tiềm năng và nghề nghiệp
     * @param startX    vị trí chân hero; số âm nghĩa là đặt ở giữa bản đồ
     */
    public OverworldRun(WorldConfig config, World world, WorldHero hero, Progression progression,
                        QuestTracker quests, Vault vault, LootTable loot, CharacterRules character, Random random,
                        float startX, float startY) {
        this.config = config;
        this.hero = hero;
        this.combat = new WorldCombat(hero, config, random);
        this.progression = progression;
        this.quests = quests;
        this.vault = vault;
        this.loot = loot;
        this.character = character;
        this.random = random;
        this.land = world.land();
        this.mapWidth = world.width();
        this.mapHeight = world.height();
        this.monsters = new ArrayList<>(world.monsters());
        this.zones = world.zones();
        this.npcs = world.npcs();
        this.x = startX >= 0 ? startX : mapWidth / 2;
        this.y = startY >= 0 ? startY : mapHeight / 2;
        this.currentZone = zoneAt(x, y);
        applyGrowth();
    }

    /** Áp chỉ số phát triển hiện tại cho hero: theo cấp (world.json) cộng tiềm năng đã cộng (character.json). */
    private void applyGrowth() {
        Map<Stat, Double> growth = new EnumMap<>(Stat.class);
        growth.putAll(hero.levelBonus(progression.level()));
        character.potentialBonus(progression).forEach((stat, v) -> growth.merge(stat, v, Double::sum));
        hero.applyGrowth(growth);
    }

    /** Kết quả cộng điểm tiềm năng. */
    public enum PotentialResult { OK, NO_POINTS, UNKNOWN }

    /** Cộng một điểm tiềm năng vào thuộc tính {@code attributeId}. */
    public PotentialResult addPotential(String attributeId) {
        if (character.attribute(attributeId) == null) {
            return PotentialResult.UNKNOWN;
        }
        if (character.freePoints(progression) <= 0) {
            return PotentialResult.NO_POINTS;
        }
        progression = progression.addPotential(attributeId);
        applyGrowth();
        saveRequested = true;
        return PotentialResult.OK;
    }

    /** Kết quả chọn nghề. */
    public enum ProfessionResult { OK, UNKNOWN, LOCKED, ALREADY, NOT_ENOUGH_GOLD }

    /**
     * Chọn nghề {@code professionId}. Nghề đầu tiên chọn miễn phí; đổi sang nghề khác tốn
     * {@link CharacterRules#professionChangeGold()} vàng.
     */
    public ProfessionResult chooseProfession(String professionId) {
        CharacterRules.Profession p = character.profession(professionId);
        if (p == null) {
            return ProfessionResult.UNKNOWN;
        }
        if (progression.level() < p.unlockLevel()) {
            return ProfessionResult.LOCKED;
        }
        if (p.id().equals(progression.profession())) {
            return ProfessionResult.ALREADY;
        }
        long cost = progression.profession().isEmpty() ? 0 : character.professionChangeGold();
        if (!vault.spend(Map.of(), cost)) {
            return ProfessionResult.NOT_ENOUGH_GOLD;
        }
        progression = progression.withProfession(p.id());
        saveRequested = true;
        return ProfessionResult.OK;
    }

    /** Luật tiềm năng và nghề nghiệp. */
    public CharacterRules character() {
        return character;
    }

    /** Hiệu ứng của nghề đang chọn. */
    public CharacterRules.Effects professionEffects() {
        return character.effects(progression);
    }

    /**
     * Tiến mô phỏng một bước theo đúng thứ tự: di chuyển, quái và đạn, hero (hồi chiêu, tự đánh), rồi vùng.
     *
     * @param moveX  hướng di chuyển ngang trong [-1, 1]; đi chéo không nhanh hơn đi thẳng
     * @param locked true khi đang mở bảng hoặc hộp thoại: hero đứng yên nhưng thế giới vẫn chạy
     */
    public void update(float dt, float moveX, float moveY, boolean locked) {
        potionCooldown = Math.max(0f, potionCooldown - dt);
        if (locked) {
            moving = false;
        } else {
            move(dt, moveX, moveY);
        }
        updateMonsters(dt);
        hero.tick(dt, isPeaceful());
        if (!isPeaceful() && autoAttack) {
            resolve(combat.basicAttack(monsters, x, y), null);
        }
        updateZone();
        updateCollect();
    }

    /** Đánh thường vào quái gần nhất trong tầm (bấm ô Đánh). */
    public WorldCombat.Cast basicAttack() {
        return resolve(combat.basicAttack(monsters, x, y), null);
    }

    /** Dùng kỹ năng ô {@code slot} (0-5). */
    public WorldCombat.Cast castSkill(int slot) {
        return resolve(combat.skill(slot, progression, monsters, x, y), skills().get(slot).id());
    }

    /**
     * Uống bình máu hợp nhất trong túi: bình nhỏ nhất đủ bù lượng máu đang thiếu, không có thì bình lớn nhất.
     */
    public PotionResult quickPotion() {
        double missing = hero.maxHp() - hero.hp();
        int enough = -1;
        int largest = -1;
        List<OwnedItem> bag = vault.bag();
        for (int i = 0; i < bag.size(); i++) {
            double heal = potionHeal(bag.get(i));
            if (heal <= 0) {
                continue;
            }
            if (heal >= missing && (enough < 0 || heal < potionHeal(bag.get(enough)))) {
                enough = i;
            }
            if (largest < 0 || heal > potionHeal(bag.get(largest))) {
                largest = i;
            }
        }
        int pick = enough >= 0 ? enough : largest;
        return pick < 0 ? PotionResult.NO_POTION : usePotion(pick);
    }

    /** Lượng máu bình hồi, hoặc 0 nếu món đó không phải bình máu. */
    private double potionHeal(OwnedItem item) {
        ItemDef def = loot.item(item.itemId());
        return def != null && def.isConsumable() ? def.heal() : 0;
    }

    /** Uống bình máu ở vị trí {@code bagIndex} trong túi. */
    public PotionResult usePotion(int bagIndex) {
        ItemDef def = vault.bagItem(bagIndex).map(o -> loot.item(o.itemId())).orElse(null);
        if (def == null || !def.isConsumable() || def.heal() <= 0) {
            return PotionResult.NOT_A_POTION;
        }
        if (potionCooldown > 0f) {
            return PotionResult.COOLDOWN;
        }
        if (hero.isDead() || hero.hp() >= hero.maxHp()) {
            return PotionResult.FULL_HP;
        }
        vault.removeBagItem(bagIndex);
        double healed = hero.heal(def.heal() * (1 + professionEffects().potionHealBonus()));
        potionCooldown = POTION_COOLDOWN;
        events.add(new OverworldEvent.Hit(new WorldHit(x, y, healed, WorldHit.Kind.HEAL, WorldHit.Target.HERO)));
        saveRequested = true;
        return PotionResult.OK;
    }

    /** Học hoặc nâng một cấp kỹ năng {@code skillId} bằng điểm kỹ năng. */
    public void learnSkill(String skillId) {
        WorldSkill skill = skills().stream().filter(s -> s.id().equals(skillId)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Không có kỹ năng thế giới: " + skillId));
        progression = progression.learn(skillId, skill.maxLevel());
        saveRequested = true;
    }

    /** Kết quả nói chuyện với NPC: sự kiện nhiệm vụ và nhiệm vụ hiện tại ngay trước khi nói (có thể null). */
    public record Talk(QuestTracker.Event event, QuestDef quest) {
    }

    /** Nói chuyện với NPC; hoàn thành nhiệm vụ thì cộng EXP và vàng thưởng. */
    public Talk talkTo(NpcDef npc) {
        QuestDef before = quests.current().orElse(null);
        QuestTracker.Event event = quests.talk(npc.id());
        if (event == QuestTracker.Event.COMPLETED && before != null) {
            gainExp(before.exp());
            vault.addGold(before.gold());
        }
        if (event != QuestTracker.Event.NONE) {
            saveRequested = true;
        }
        return new Talk(event, before);
    }

    /** Thay trang bị của hero (ví dụ sau khi đổi đồ trong túi). */
    public void setEquipment(Collection<ItemInstance> items) {
        hero.setEquipment(items);
    }

    /** NPC gần hero nhất trong tầm nói chuyện, hoặc rỗng. */
    public Optional<NpcDef> nearestNpc() {
        NpcDef best = null;
        float bestDist = NPC_TALK_RANGE;
        for (NpcDef n : npcs) {
            float d = (float) Math.hypot(n.x() - x, n.y() - y);
            if (d <= bestDist) {
                bestDist = d;
                best = n;
            }
        }
        return Optional.ofNullable(best);
    }

    /** NPC đủ gần để nói chuyện. */
    public boolean canTalk(NpcDef npc) {
        return Math.hypot(npc.x() - x, npc.y() - y) <= NPC_TALK_RANGE;
    }

    public void setAutoAttack(boolean enabled) {
        autoAttack = enabled;
    }

    public boolean autoAttack() {
        return autoAttack;
    }

    /** Số quái tối đa triệu hồi một lần bằng lệnh admin. */
    public static final int MAX_SUMMON = 20;
    /** Khoảng cách (pixel bản đồ) từ hero tới vòng quái triệu hồi. */
    private static final float SUMMON_RADIUS = 48;

    /** Dịch chuyển hero tới (px, py) pixel bản đồ, kẹp trong bản đồ. Dùng cho lệnh admin /tp. */
    public void teleport(float px, float py) {
        x = clamp(px, 0, mapWidth);
        y = clamp(py, 0, mapHeight);
        moving = false;
        projectiles.clear();
        zoneReported = false;
        saveRequested = true;
    }

    /**
     * Triệu hồi {@code count} quái loại {@code def} thành vòng tròn quanh hero (lệnh admin). Số lượng bị kẹp
     * trong [1, {@link #MAX_SUMMON}]. Quái triệu hồi không thuộc vùng nào nên không tính cho nhiệm vụ tiêu diệt.
     *
     * @return số quái thực tế đã triệu hồi
     */
    public int summon(MonsterDef def, int count) {
        int n = Math.max(1, Math.min(MAX_SUMMON, count));
        for (int i = 0; i < n; i++) {
            double angle = 2 * Math.PI * i / n;
            float sx = clamp(x + (float) Math.cos(angle) * SUMMON_RADIUS, 0, mapWidth);
            float sy = clamp(y + (float) Math.sin(angle) * SUMMON_RADIUS, 0, mapHeight);
            monsters.add(new WorldMonster(def, sx, sy, land));
        }
        return n;
    }

    /**
     * Hạ hết quái đang sống mà không thưởng EXP, vàng hay đồ rơi (lệnh admin /killall). Quái vẫn hồi sinh theo
     * luật thường.
     *
     * @return số quái đã bị hạ
     */
    public int clearMonsters() {
        int count = 0;
        for (WorldMonster m : monsters) {
            if (m.isAlive()) {
                m.takeDamage(m.hp());
                count++;
            }
        }
        return count;
    }

    /** Hồi đầy máu và MP cho hero (lệnh admin /heal), kể cả khi đang chết. */
    public void fullRestore() {
        hero.revive();
        saveRequested = true;
    }

    /** Cộng vàng trực tiếp (lệnh admin /gold). */
    public void grantGold(long amount) {
        vault.addGold(Math.max(0, amount));
        saveRequested = true;
    }

    /** Cộng EXP trực tiếp, có thể lên cấp (lệnh admin /exp). */
    public void grantExp(long amount) {
        gainExp(Math.max(0, amount));
        saveRequested = true;
    }

    /** Lấy và xóa các sự kiện phát sinh từ lần gọi trước. */
    public List<OverworldEvent> drainEvents() {
        List<OverworldEvent> copy = List.copyOf(events);
        events.clear();
        return copy;
    }

    /**
     * Trả về true (một lần) nếu trạng thái cần lưu xuống đĩa từ lần hỏi trước: hạ quái, lên cấp, học kỹ năng,
     * tiến trình nhiệm vụ hoặc hồi sinh.
     */
    public boolean consumeSaveRequest() {
        boolean requested = saveRequested;
        saveRequested = false;
        return requested;
    }

    /** Vùng hòa bình (SAFE): quái không đuổi, không đánh, hero không đánh. */
    public boolean isPeaceful() {
        return currentZone != null && currentZone.type() == ZoneDef.Type.SAFE;
    }

    public ZoneDef currentZone() {
        return currentZone;
    }

    public float heroX() {
        return x;
    }

    public float heroY() {
        return y;
    }

    public boolean moving() {
        return moving;
    }

    public boolean facingRight() {
        return facingRight;
    }

    public WorldHero hero() {
        return hero;
    }

    /** Kỹ năng theo thứ tự ô 1-6. */
    public List<WorldSkill> skills() {
        return combat.skills();
    }

    public Progression progression() {
        return progression;
    }

    public QuestTracker quests() {
        return quests;
    }

    public List<WorldMonster> monsters() {
        return Collections.unmodifiableList(monsters);
    }

    public List<WorldProjectile> projectiles() {
        return Collections.unmodifiableList(projectiles);
    }

    public float mapWidth() {
        return mapWidth;
    }

    public float mapHeight() {
        return mapHeight;
    }

    /** EXP cần cho mỗi cấp (nhân với cấp hiện tại). */
    public int expPerLevel() {
        return config.expPerLevel();
    }

    /** Đi theo từng trục để hero trượt dọc bờ thay vì đứng lại. Đang đứng trong nước thì đi tự do để thoát ra. */
    private void move(float dt, float mx, float my) {
        float length = (float) Math.hypot(mx, my);
        if (length > 1f) {
            mx /= length;
            my /= length;
        }
        moving = mx != 0 || my != 0;
        if (mx != 0) {
            facingRight = mx > 0;
        }
        float speed = (float) hero.moveSpeed();
        float nx = clamp(x + mx * speed * dt, 0, mapWidth);
        float ny = clamp(y + my * speed * dt, 0, mapHeight);
        boolean inWater = !land.isLand(x, y);
        if (inWater || land.isLand(nx, y)) {
            x = nx;
        }
        if (inWater || land.isLand(x, ny)) {
            y = ny;
        }
    }

    /**
     * Quái đuổi, đánh và bắn; đạn bay. Trong vùng hòa bình quái chỉ đếm hồi sinh và đạn đang bay bị hủy.
     * Hero hết máu thì hồi sinh giữa bản đồ.
     */
    private void updateMonsters(float dt) {
        boolean safe = isPeaceful();
        double damage = 0;
        for (WorldMonster monster : monsters) {
            if (safe) {
                monster.idle(dt);
            } else {
                damage += monster.update(dt, x, y, projectiles);
            }
        }
        if (safe) {
            projectiles.clear();
        }
        if (damage > 0) {
            damageHero(damage);
        }
        for (WorldProjectile shot : projectiles) {
            double hit = shot.advance(dt, x, y);
            if (hit > 0) {
                damageHero(hit);
            }
        }
        projectiles.removeIf(WorldProjectile::done);
        if (hero.isDead()) {
            revive();
        }
    }

    private void damageHero(double raw) {
        double lost = hero.takeDamage(raw);
        if (lost > 0) {
            events.add(new OverworldEvent.Hit(new WorldHit(x, y, lost, WorldHit.Kind.DAMAGE, WorldHit.Target.HERO)));
        }
    }

    private void revive() {
        x = mapWidth / 2f;
        y = mapHeight / 2f;
        hero.revive();
        projectiles.clear();
        moving = false;
        currentZone = zoneAt(x, y);
        zoneReported = false;
        events.add(new OverworldEvent.Revived());
        saveRequested = true;
    }

    /** Báo đòn đánh hoặc kỹ năng vừa dùng ({@code skillId} null là đánh thường), số sát thương, và trao thưởng. */
    private WorldCombat.Cast resolve(WorldCombat.Cast cast, String skillId) {
        if (cast.performed()) {
            events.add(new OverworldEvent.HeroAttack(skillId));
        }
        for (WorldHit hit : cast.hits()) {
            events.add(new OverworldEvent.Hit(hit));
        }
        for (WorldMonster m : cast.kills()) {
            onKill(m);
        }
        return cast;
    }

    /** Quái bị hạ: cộng EXP và vàng (theo hệ số EXP và vàng từ trang bị), cập nhật nhiệm vụ tiêu diệt. */
    private void onKill(WorldMonster m) {
        int exp = (int) Math.round(m.def().exp() * hero.expMultiplier());
        int gold = (int) Math.round(config.goldForKill(m.def().gold()) * hero.goldMultiplier()
                * (1 + professionEffects().goldBonus()));
        vault.addGold(gold);
        events.add(new OverworldEvent.Killed(m, exp, gold));
        gainExp(exp);
        dropLoot(m);
        QuestTracker.Event event = quests.onKill(m.zoneId());
        if (event == QuestTracker.Event.PROGRESS || event == QuestTracker.Event.OBJECTIVE_DONE) {
            events.add(new OverworldEvent.QuestUpdate(event));
        }
        saveRequested = true;
    }

    /** Tung đồ rơi: nguyên liệu vào kho, trang bị và bình máu vào túi; túi đầy thì bán ngay lấy vàng. */
    private void dropLoot(WorldMonster m) {
        LootTable.Drop drop = loot.roll(m.def(), random, professionEffects());
        if (drop.isEmpty()) {
            return;
        }
        vault.addMaterials(drop.materials());
        List<OwnedItem> kept = new ArrayList<>();
        int sold = 0;
        for (OwnedItem item : drop.items()) {
            if (vault.bagHasRoom()) {
                vault.addToBag(item);
                kept.add(item);
            } else {
                sold += loot.sellValue(item);
            }
        }
        vault.addGold(sold);
        events.add(new OverworldEvent.Looted(m, drop.materials(), kept, sold));
    }

    private void gainExp(long amount) {
        int before = progression.level();
        progression = progression.gainExp(amount, config.expPerLevel());
        if (progression.level() > before) {
            applyGrowth();
            events.add(new OverworldEvent.LevelUp(progression.level()));
        }
    }

    /** Kiểm tra mục tiêu thu thập theo kho hiện tại (nhặt, giả kim đều có thể làm đủ). */
    private void updateCollect() {
        QuestTracker.Event event = quests.onMaterials(vault.materials());
        if (event == QuestTracker.Event.PROGRESS || event == QuestTracker.Event.OBJECTIVE_DONE) {
            events.add(new OverworldEvent.QuestUpdate(event));
            saveRequested = true;
        }
    }

    /**
     * Theo dõi vùng hero đang đứng; vào vùng có thể hoàn thành mục tiêu VISIT. Lần đầu (và sau khi hồi sinh) vùng
     * hiện tại cũng được báo, để mục tiêu vẫn hoàn thành nếu hero bắt đầu ngay trong vùng cần đến.
     */
    private void updateZone() {
        ZoneDef found = zoneAt(x, y);
        if (found == currentZone && zoneReported) {
            return;
        }
        currentZone = found;
        zoneReported = true;
        if (found != null && quests.enterZone(found.id()) == QuestTracker.Event.OBJECTIVE_DONE) {
            events.add(new OverworldEvent.QuestUpdate(QuestTracker.Event.OBJECTIVE_DONE));
            saveRequested = true;
        }
    }

    private ZoneDef zoneAt(float px, float py) {
        for (ZoneDef z : zones) {
            if (z.contains(px, py)) {
                return z;
            }
        }
        return null;
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }
}
