package com.pixeovalley.core.sim;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Đánh thường và kỹ năng của hero ở thế giới chính. Thuần Java, không phụ thuộc libGDX.
 *
 * <p>Mỗi lần dùng trả về {@link Cast}: kết quả, các sự kiện số sát thương/hồi máu và danh sách quái bị hạ (để cộng
 * EXP). Đánh hoặc dùng kỹ năng không thành (chưa học, đang hồi chiêu, không có mục tiêu, thiếu MP) thì không tốn
 * cooldown hay MP.
 */
public final class WorldCombat {

    public enum Result { OK, COOLDOWN, NO_TARGET, NO_MANA, LOCKED }

    /** Thu thập sự kiện trong một lần dùng: số hiển thị và quái bị hạ. */
    public static final class Outcome {
        private final List<WorldHit> hits = new ArrayList<>();
        private final List<WorldMonster> kills = new ArrayList<>();

        void hit(WorldHit hit) {
            hits.add(hit);
        }

        void kill(WorldMonster monster) {
            kills.add(monster);
        }

        public List<WorldHit> hits() {
            return List.copyOf(hits);
        }

        public List<WorldMonster> kills() {
            return List.copyOf(kills);
        }
    }

    /** Kết quả một lần dùng đánh thường hoặc kỹ năng. */
    public record Cast(Result result, List<WorldHit> hits, List<WorldMonster> kills) {
        public Cast {
            hits = List.copyOf(hits);
            kills = List.copyOf(kills);
        }

        static Cast failed(Result result) {
            return new Cast(result, List.of(), List.of());
        }

        public boolean performed() {
            return result == Result.OK;
        }
    }

    private final WorldHero hero;
    private final List<WorldSkill> skills;
    private final Random random;

    public WorldCombat(WorldHero hero, WorldConfig config, Random random) {
        this.hero = hero;
        this.skills = config.skills().stream().map(WorldSkill::of).toList();
        this.random = random;
    }

    /** Danh sách kỹ năng theo thứ tự ô 1-6. */
    public List<WorldSkill> skills() {
        return skills;
    }

    /** Đánh thường vào quái gần nhất trong tầm đánh. */
    public Cast basicAttack(List<WorldMonster> monsters, float heroX, float heroY) {
        if (!hero.basicReady()) {
            return Cast.failed(Result.COOLDOWN);
        }
        WorldMonster nearest = null;
        double bestDistance = hero.attackRange();
        for (WorldMonster m : monsters) {
            double d = Math.hypot(m.x() - heroX, m.y() - heroY);
            if (m.isAlive() && d <= bestDistance) {
                bestDistance = d;
                nearest = m;
            }
        }
        if (nearest == null) {
            return Cast.failed(Result.NO_TARGET);
        }
        Outcome out = new Outcome();
        strike(nearest, 1.0, heroX, heroY, out);
        hero.startBasicCooldown();
        return new Cast(Result.OK, out.hits(), out.kills());
    }

    /**
     * Dùng kỹ năng ô {@code slot} (0-5). Kỹ năng phải đã học (cấp trong {@code progression} lớn hơn 0).
     */
    public Cast skill(int slot, Progression progression, List<WorldMonster> monsters, float heroX, float heroY) {
        WorldSkill skill = skills.get(slot);
        int level = progression.skillLevel(skill.id());
        if (level <= 0) {
            return Cast.failed(Result.LOCKED);
        }
        if (!hero.skillReady(slot)) {
            return Cast.failed(Result.COOLDOWN);
        }
        List<WorldMonster> targets = skill.targets(monsters, heroX, heroY);
        if (skill.needsTarget() && targets.isEmpty()) {
            return Cast.failed(Result.NO_TARGET);
        }
        if (!hero.spendMana(skill.manaCost())) {
            return Cast.failed(Result.NO_MANA);
        }
        hero.startSkillCooldown(slot, skill.cooldownAt(level));
        Outcome out = new Outcome();
        skill.apply(this, hero, targets, heroX, heroY, level, out);
        return new Cast(Result.OK, out.hits(), out.kills());
    }

    /**
     * Gây sát thương lên một quái theo công thức chung {@link Combat} (có thể chí mạng, trừ phòng thủ, tối thiểu 1),
     * rồi hút máu theo chỉ số của hero. Trả về sát thương đã gây.
     */
    double strike(WorldMonster target, double multiplier, float heroX, float heroY, Outcome out) {
        boolean wasAlive = target.isAlive();
        Combat.Damage roll = Combat.roll(hero.attackPower(), hero.critChance(), hero.critMultiplier(), multiplier,
                random);
        double damage = Combat.afterDefense(roll.amount(), target.def().defense());
        target.takeDamage(damage);
        out.hit(new WorldHit(target.x(), target.y(), damage,
                roll.crit() ? WorldHit.Kind.CRIT : WorldHit.Kind.DAMAGE, WorldHit.Target.MONSTER));
        if (hero.lifeSteal() > 0) {
            heal(hero, heroX, heroY, damage * hero.lifeSteal(), out);
        }
        if (wasAlive && !target.isAlive()) {
            out.kill(target);
        }
        return damage;
    }

    /** Hồi máu cho hero và ghi sự kiện (chỉ khi thực sự hồi được). */
    void heal(WorldHero target, float heroX, float heroY, double amount, Outcome out) {
        double healed = target.heal(amount);
        if (healed > 0) {
            out.hit(new WorldHit(heroX, heroY, healed, WorldHit.Kind.HEAL, WorldHit.Target.HERO));
        }
    }
}
