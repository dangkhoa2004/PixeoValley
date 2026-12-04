package com.pixeovalley.core.sim;

import java.util.Arrays;
import java.util.Collection;
import java.util.Map;

/**
 * Hero ở thế giới chính. Thuần Java, không phụ thuộc libGDX.
 *
 * <p>Máu, tấn công, chí mạng, phòng thủ, hút máu, tốc độ và trang bị lấy từ mô hình chỉ số {@link Hero}.
 * Phần riêng của thế giới chính nằm ở đây:
 * MP, hồi máu sau một khoảng thời gian không bị đánh, và hồi chiêu theo sáu ô kỹ năng.
 *
 * <p>Tầm đánh và tốc độ di chuyển nhân với {@code distanceScale} để đổi từ đơn vị dữ liệu sang pixel bản đồ.
 */
public final class WorldHero {

    /** Nguồn của hiệu ứng tăng tấn công từ kỹ năng thế giới, dùng làm khóa bonus tạm thời của {@link Hero}. */
    static final String BUFF_SOURCE = "world_buff";

    private final WorldConfig config;
    private final Hero hero;
    private final double distanceScale;
    private final float[] skillCooldown = new float[WorldConfig.SKILL_SLOTS];
    private double mp;
    private float sinceHit = Float.MAX_VALUE;

    /**
     * @param hero          mô hình chỉ số chung (chỉ số gốc, trang bị, bonus); máu của hero là máu ở thế giới chính
     * @param distanceScale hệ số đổi tầm đánh và tốc độ từ đơn vị dữ liệu sang pixel bản đồ
     */
    public WorldHero(WorldConfig config, Hero hero, double distanceScale) {
        this.config = config;
        this.hero = hero;
        this.distanceScale = distanceScale;
        this.mp = maxMp();
    }

    /**
     * Hero chỉ có các chỉ số cơ bản, không trang bị, đơn vị khoảng cách giữ nguyên (dùng trong kiểm thử).
     *
     * @param attackRange tầm đánh thường theo pixel bản đồ
     */
    public WorldHero(WorldConfig config, double attack, double attacksPerSecond, double critChance,
                     double critMultiplier, double attackRange, double defense, double maxHp) {
        this(config, new Hero(new Hero.HeroStats("world", "", maxHp, attack, checkSpeed(attacksPerSecond),
                attackRange, 0, critChance, critMultiplier, 0, defense, 0)), 1.0);
    }

    private static double checkSpeed(double attacksPerSecond) {
        if (attacksPerSecond <= 0) {
            throw new IllegalArgumentException("attacksPerSecond phải lớn hơn 0");
        }
        return attacksPerSecond;
    }

    /** Mô hình chỉ số (chỉ số gốc, trang bị, bonus). */
    public Hero stats() {
        return hero;
    }

    /**
     * Thay toàn bộ trang bị đang mặc (ví dụ sau khi đổi đồ trong túi). Máu hiện tại giữ nguyên, chỉ bị cắt nếu
     * vượt máu tối đa mới, để việc tháo rồi mặc lại không hồi máu miễn phí.
     */
    public void setEquipment(Collection<ItemInstance> items) {
        double hpBefore = hero.hp();
        for (EquipSlot slot : EquipSlot.values()) {
            hero.unequip(slot);
        }
        for (ItemInstance item : items) {
            if (item != null) {
                hero.equip(item);
            }
        }
        if (hpBefore > 0) {
            hero.takeDamage(Math.max(0, hero.hp() - Math.min(hpBefore, hero.maxHp())));
        }
        mp = Math.min(mp, maxMp());
    }

    /** Cập nhật hồi chiêu, hiệu ứng, MP và máu theo thời gian. */
    public void tick(float dt, boolean peaceful) {
        hero.tickAttackCooldown(dt);
        for (int i = 0; i < skillCooldown.length; i++) {
            skillCooldown[i] = Math.max(0f, skillCooldown[i] - dt);
        }
        hero.tickTimedBonuses(dt);
        sinceHit += dt;
        double manaRegen = peaceful ? config.manaRegenPeace() : config.manaRegenCombat();
        mp = Math.min(maxMp(), mp + manaRegen * dt);
        if (isDead()) {
            return;
        }
        // Hồi máu từ trang bị (chỉ số HP_REGEN) luôn chạy.
        double regen = hero.regenPerSecond();
        if (regen > 0) {
            hero.heal(regen * dt);
        }
        if (sinceHit >= config.hpRegenDelay()) {
            hero.heal(maxHp() * config.hpRegenPercent() / 100.0 * dt);
        }
    }

    /** Áp chỉ số cộng thêm của cấp {@code level} theo world.json; MP được giữ trong giới hạn mới. */
    public void applyLevel(int level) {
        applyGrowth(config.levelBonus(level));
    }

    /** Áp tổng chỉ số phát triển (theo cấp và tiềm năng), thay cho giá trị cũ; MP giữ trong giới hạn mới. */
    public void applyGrowth(Map<Stat, Double> growth) {
        hero.setLevelBonus(growth);
        mp = Math.min(mp, maxMp());
    }

    /** Chỉ số cộng thêm của cấp {@code level} theo world.json. */
    public Map<Stat, Double> levelBonus(int level) {
        return config.levelBonus(level);
    }

    /** Nhận sát thương thô; trừ giảm sát thương và phòng thủ theo {@link Combat}. Trả về lượng máu thực mất. */
    public double takeDamage(double rawDamage) {
        double before = hero.hp();
        hero.takeDamage(Combat.damageTaken(hero, rawDamage));
        sinceHit = 0f;
        return before - hero.hp();
    }

    /** Hồi máu, không vượt quá tối đa. Trả về lượng máu thực hồi. */
    public double heal(double amount) {
        double before = hero.hp();
        hero.heal(Math.max(0, amount));
        return hero.hp() - before;
    }

    /** Hồi sinh: đầy máu, đầy MP, xóa hồi chiêu và hiệu ứng. */
    public void revive() {
        hero.clearTimedState();
        hero.heal(hero.maxHp());
        mp = maxMp();
        Arrays.fill(skillCooldown, 0f);
        sinceHit = Float.MAX_VALUE;
    }

    public boolean isDead() {
        return !hero.isAlive();
    }

    /** Tấn công hiện tại, đã gồm trang bị và hiệu ứng tăng tấn công nếu đang bật. */
    public double attackPower() {
        return hero.attack();
    }

    /** Bật hiệu ứng tăng tấn công {@code bonus} (tỉ lệ, 0.3 là +30%) trong {@code seconds} giây. */
    public void startBuff(double bonus, double seconds) {
        hero.applyTimedBonus(BUFF_SOURCE, Map.of(Stat.ATTACK_PERCENT, bonus * 100), seconds);
    }

    /** Khôi phục máu và MP đã lưu; giá trị âm nghĩa là chưa có, giữ đầy. */
    public void restore(double savedHp, double savedMp) {
        if (savedHp >= 0) {
            hero.takeDamage(hero.hp() - Math.min(hero.maxHp(), savedHp));
        }
        if (savedMp >= 0) {
            mp = Math.min(maxMp(), savedMp);
        }
    }

    public boolean buffActive() {
        return hero.hasTimedBonus(BUFF_SOURCE);
    }

    public double critChance() {
        return hero.critChance();
    }

    public double critMultiplier() {
        return hero.critMultiplier();
    }

    /** Tỉ lệ hút máu trên sát thương gây ra. */
    public double lifeSteal() {
        return hero.lifeSteal();
    }

    /** Tầm đánh thường theo pixel bản đồ. */
    public double attackRange() {
        return hero.attackRange() * distanceScale;
    }

    /** Tốc độ di chuyển theo pixel bản đồ mỗi giây. */
    public double moveSpeed() {
        return hero.moveSpeed() * distanceScale;
    }

    /** Hệ số EXP và vàng nhận được (1 là bình thường), từ trang bị. */
    public double expMultiplier() {
        return hero.expMultiplier();
    }

    public double goldMultiplier() {
        return hero.goldMultiplier();
    }

    public double cooldownSeconds() {
        return 1.0 / hero.attacksPerSecond();
    }

    public boolean basicReady() {
        return hero.attackCooldown() <= 0;
    }

    public void startBasicCooldown() {
        hero.resetAttackCooldown();
    }

    /** Tỉ lệ hồi chiêu còn lại của đánh thường trong [0, 1]. */
    public float basicCooldownRatio() {
        return (float) Math.min(1.0, hero.attackCooldown() / cooldownSeconds());
    }

    public boolean skillReady(int slot) {
        return skillCooldown[slot] <= 0f;
    }

    public void startSkillCooldown(int slot, double seconds) {
        skillCooldown[slot] = (float) seconds;
    }

    /** Tỉ lệ hồi chiêu còn lại của kỹ năng ô {@code slot} trong [0, 1]. */
    public float skillCooldownRatio(int slot, double totalSeconds) {
        return totalSeconds <= 0 ? 0f : Math.min(1f, skillCooldown[slot] / (float) totalSeconds);
    }

    public boolean spendMana(double cost) {
        if (mp + 1e-9 < cost) {
            return false;
        }
        mp -= cost;
        return true;
    }

    public double hp() {
        return hero.hp();
    }

    public double maxHp() {
        return hero.maxHp();
    }

    public double mp() {
        return mp;
    }

    /** MP tối đa tăng theo máu tối đa, nên trang bị tăng máu cũng tăng MP. */
    public double maxMp() {
        return config.manaBase() + config.manaPerMaxHp() * hero.maxHp();
    }

    public double defense() {
        return hero.defense();
    }
}
