package com.pixeovalley.core.sim;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

/**
 * Mô hình chỉ số của nhân vật người chơi: máu, trang bị, bonus tạm thời và hồi chiêu đánh thường.
 * Chỉ số cuối = chỉ số gốc (hero.json) + chỉ số theo cấp + trang bị đang mặc + bonus tạm thời (ví dụ kỹ năng tăng
 * tấn công).
 * Thuần Java; luật chơi ở thế giới chính dùng nó qua {@link WorldHero}.
 */
public final class Hero {

    private final HeroStats base;
    private final Map<EquipSlot, ItemInstance> equipped = new EnumMap<>(EquipSlot.class);
    private final Map<String, TimedBonus> timedBonuses = new HashMap<>();
    /** Chỉ số cộng thêm theo cấp nhân vật. */
    private final Map<Stat, Double> levelBonus = new EnumMap<>(Stat.class);
    private double hp;
    private double attackCooldown;

    /** Bonus tạm thời còn {@code remaining} giây. */
    private record TimedBonus(Map<Stat, Double> values, double remaining) {
    }

    public Hero(HeroStats base) {
        this.base = base;
        this.hp = maxHp();
    }

    public HeroStats base() {
        return base;
    }

    public double hp() {
        return hp;
    }

    public boolean isAlive() {
        return hp > 0;
    }

    public void heal(double amount) {
        hp = Math.min(maxHp(), hp + amount);
    }

    public void takeDamage(double amount) {
        hp = Math.max(0, hp - amount);
    }

    /** Đưa máu về trong khoảng [1, tối đa] khi còn sống, dùng sau khi chỉ số tối đa thay đổi. */
    public void clampHp() {
        if (hp > 0) {
            hp = Math.max(1, Math.min(maxHp(), hp));
        }
    }

    /** Mặc trang bị vào ô của nó; trả về trang bị cũ đã được tháo ra (hoặc null). */
    public ItemInstance equip(ItemInstance item) {
        double maxBefore = maxHp();
        ItemInstance previous = equipped.put(item.def().slot(), item);
        double gained = maxHp() - maxBefore;
        if (gained != 0) {
            hp = Math.max(1, Math.min(maxHp(), hp + gained));
        }
        return previous;
    }

    /** Tháo trang bị ở ô {@code slot}; máu được giữ trong giới hạn tối đa mới. Trả về trang bị đã tháo (hoặc null). */
    public ItemInstance unequip(EquipSlot slot) {
        ItemInstance removed = equipped.remove(slot);
        if (removed != null) {
            clampHp();
        }
        return removed;
    }

    public ItemInstance equipped(EquipSlot slot) {
        return equipped.get(slot);
    }

    public double equipmentBonus(Stat stat) {
        double total = 0;
        for (ItemInstance item : equipped.values()) {
            total += item.stats().getOrDefault(stat, 0.0);
        }
        return total;
    }

    /**
     * Đặt chỉ số cộng thêm theo cấp (thay cho giá trị cũ). Máu tối đa tăng thêm bao nhiêu thì máu hiện tại cũng
     * tăng bấy nhiêu, như khi mặc trang bị tăng máu.
     */
    public void setLevelBonus(Map<Stat, Double> values) {
        double maxBefore = maxHp();
        levelBonus.clear();
        levelBonus.putAll(values);
        double gained = maxHp() - maxBefore;
        if (hp > 0) {
            hp = Math.max(1, Math.min(maxHp(), hp + Math.max(0, gained)));
        }
    }

    public double bonus(Stat stat) {
        double total = equipmentBonus(stat) + levelBonus.getOrDefault(stat, 0.0);
        for (TimedBonus timed : timedBonuses.values()) {
            total += timed.values().getOrDefault(stat, 0.0);
        }
        return total;
    }

    /** Gắn bonus tạm thời (kỹ năng kiểu buff). Dùng lại cùng nguồn sẽ làm mới thời gian. */
    public void applyTimedBonus(String sourceId, Map<Stat, Double> values, double seconds) {
        timedBonuses.put(sourceId, new TimedBonus(Map.copyOf(values), seconds));
    }

    /** Bonus tạm thời từ nguồn {@code sourceId} còn hiệu lực. */
    public boolean hasTimedBonus(String sourceId) {
        return timedBonuses.containsKey(sourceId);
    }

    /** Bỏ mọi bonus tạm thời và hồi chiêu đánh thường, dùng khi hồi sinh. */
    public void clearTimedState() {
        timedBonuses.clear();
        attackCooldown = 0;
        clampHp();
    }

    /** Giảm thời gian các bonus tạm thời và bỏ những bonus đã hết hạn. */
    public void tickTimedBonuses(double dt) {
        timedBonuses.replaceAll((id, timed) -> new TimedBonus(timed.values(), timed.remaining() - dt));
        timedBonuses.values().removeIf(timed -> timed.remaining() <= 0);
        if (hp > maxHp()) {
            hp = maxHp();
        }
    }

    public double attack() {
        return (base.attack() + bonus(Stat.ATTACK)) * (1 + bonus(Stat.ATTACK_PERCENT) / 100.0);
    }

    /** Hồi máu mỗi giây từ chỉ số HP_REGEN. */
    public double regenPerSecond() {
        return bonus(Stat.HP_REGEN);
    }

    /** Hệ số nhân EXP nhận được (1 là bình thường). */
    public double expMultiplier() {
        return 1 + bonus(Stat.EXP_PERCENT) / 100.0;
    }

    /** Hệ số nhân vàng nhận được (1 là bình thường). */
    public double goldMultiplier() {
        return 1 + bonus(Stat.GOLD_PERCENT) / 100.0;
    }

    /** Hệ số sát thương nhận vào, tối thiểu còn 20% (giảm tối đa 80%). */
    public double damageTakenMultiplier() {
        return 1 - Math.min(80.0, bonus(Stat.DAMAGE_REDUCTION_PERCENT)) / 100.0;
    }

    public double attacksPerSecond() {
        return base.attacksPerSecond() * (1 + bonus(Stat.ATTACK_SPEED_PERCENT) / 100.0);
    }

    public double maxHp() {
        return (base.maxHp() + bonus(Stat.MAX_HP)) * (1 + bonus(Stat.MAX_HP_PERCENT) / 100.0);
    }

    public double defense() {
        return base.defense() + bonus(Stat.DEFENSE);
    }

    public double critChance() {
        return Math.min(1.0, base.critChance() + bonus(Stat.CRIT_CHANCE));
    }

    public double critMultiplier() {
        return base.critMultiplier() + bonus(Stat.CRIT_DAMAGE);
    }

    public double lifeSteal() {
        return base.lifeSteal() + bonus(Stat.LIFE_STEAL);
    }

    public double moveSpeed() {
        return base.moveSpeed() * (1 + bonus(Stat.MOVE_SPEED_PERCENT) / 100.0);
    }

    public double attackRange() {
        return base.attackRange() + bonus(Stat.ATTACK_RANGE);
    }

    public double attackCooldown() {
        return attackCooldown;
    }

    /** Giảm thời gian chờ đòn đánh; trả về true nếu đã sẵn sàng đánh. */
    public boolean tickAttackCooldown(double dt) {
        attackCooldown = Math.max(0, attackCooldown - dt);
        return attackCooldown <= 0;
    }

    public void resetAttackCooldown() {
        attackCooldown = 1.0 / attacksPerSecond();
    }

    /**
     * Chỉ số gốc của một nhân vật, nạp từ hero.json.
     *
     * @param projectileSpeed tốc độ đạn; 0 nghĩa là đánh cận chiến (dùng để hiển thị loại nhân vật)
     */
    public record HeroStats(
            String id,
            String name,
            double maxHp,
            double attack,
            double attacksPerSecond,
            double attackRange,
            double moveSpeed,
            double critChance,
            double critMultiplier,
            double lifeSteal,
            double defense,
            double projectileSpeed) {
    }
}
