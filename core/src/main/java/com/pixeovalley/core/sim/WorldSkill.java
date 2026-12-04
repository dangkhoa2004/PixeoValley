package com.pixeovalley.core.sim;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Một kỹ năng thế giới chính. Mỗi loại kỹ năng là một lớp con, tự quyết định chọn mục tiêu và hiệu ứng.
 * Cấp kỹ năng tăng hệ số hiệu ứng ({@link #powerAt}) và giảm hồi chiêu ({@link #cooldownAt}).
 *
 * <p>Thêm loại kỹ năng mới: viết một lớp con và thêm một nhánh trong {@link #of}.
 */
public abstract class WorldSkill {

    /** Mỗi cấp cộng thêm 20% hiệu ứng. */
    private static final double POWER_PER_LEVEL = 0.2;
    /** Mỗi cấp giảm 5% hồi chiêu, không dưới nửa giây. */
    private static final double COOLDOWN_CUT_PER_LEVEL = 0.05;
    private static final double MIN_COOLDOWN = 0.5;

    private final WorldSkillDef def;

    protected WorldSkill(WorldSkillDef def) {
        this.def = def;
    }

    /** Tạo đúng lớp kỹ năng theo loại trong dữ liệu. */
    public static WorldSkill of(WorldSkillDef def) {
        return switch (def.kind()) {
            case SINGLE_DAMAGE -> new SingleDamage(def);
            case AREA_DAMAGE -> new AreaDamage(def);
            case CHAIN_DAMAGE -> new ChainDamage(def);
            case LIFESTEAL -> new Lifesteal(def);
            case HEAL -> new Heal(def);
            case BUFF_ATTACK -> new Buff(def);
        };
    }

    public WorldSkillDef def() {
        return def;
    }

    public String id() {
        return def.id();
    }

    public String name() {
        return def.name();
    }

    public String description() {
        return def.description();
    }

    public int maxLevel() {
        return def.maxLevel();
    }

    public double manaCost() {
        return def.mpCost();
    }

    /** Hệ số hiệu ứng ở cấp {@code level}: 1 ở cấp 1, tăng theo cấp. */
    public double powerAt(int level) {
        return 1 + POWER_PER_LEVEL * (level - 1);
    }

    /** Thời gian hồi chiêu (giây) ở cấp {@code level}. */
    public double cooldownAt(int level) {
        return Math.max(MIN_COOLDOWN, def.cooldown() * (1 - COOLDOWN_CUT_PER_LEVEL * (level - 1)));
    }

    /** Kỹ năng có cần mục tiêu để dùng không (hồi máu và tăng tấn công thì không). */
    public boolean needsTarget() {
        return true;
    }

    /** Mục tiêu hiện tại của kỹ năng, theo vị trí hero. */
    public abstract List<WorldMonster> targets(List<WorldMonster> monsters, float heroX, float heroY);

    /** Áp dụng hiệu ứng vào {@code targets}, ghi sự kiện và quái bị hạ vào {@code out}. */
    public abstract void apply(WorldCombat combat, WorldHero hero, List<WorldMonster> targets, float heroX,
                               float heroY, int level, WorldCombat.Outcome out);

    /** Quái còn sống trong bán kính, gần nhất trước, tối đa {@code limit} con. */
    protected static List<WorldMonster> nearest(List<WorldMonster> monsters, float heroX, float heroY, double radius,
                                                int limit) {
        List<WorldMonster> found = new ArrayList<>();
        for (WorldMonster m : monsters) {
            if (m.isAlive() && Math.hypot(m.x() - heroX, m.y() - heroY) <= radius) {
                found.add(m);
            }
        }
        found.sort(Comparator.comparingDouble(m -> Math.hypot(m.x() - heroX, m.y() - heroY)));
        return found.size() <= limit ? found : new ArrayList<>(found.subList(0, limit));
    }

    /** Đánh đơn: một quái gần nhất trong tầm. */
    static final class SingleDamage extends WorldSkill {
        SingleDamage(WorldSkillDef def) {
            super(def);
        }

        @Override
        public List<WorldMonster> targets(List<WorldMonster> monsters, float heroX, float heroY) {
            return nearest(monsters, heroX, heroY, def().range(), 1);
        }

        @Override
        public void apply(WorldCombat combat, WorldHero hero, List<WorldMonster> targets, float heroX, float heroY,
                          int level, WorldCombat.Outcome out) {
            for (WorldMonster m : targets) {
                combat.strike(m, def().multiplier() * powerAt(level), heroX, heroY, out);
            }
        }
    }

    /** Đánh diện rộng: mọi quái trong bán kính quanh hero. */
    static final class AreaDamage extends WorldSkill {
        AreaDamage(WorldSkillDef def) {
            super(def);
        }

        @Override
        public List<WorldMonster> targets(List<WorldMonster> monsters, float heroX, float heroY) {
            return nearest(monsters, heroX, heroY, def().radius(), Integer.MAX_VALUE);
        }

        @Override
        public void apply(WorldCombat combat, WorldHero hero, List<WorldMonster> targets, float heroX, float heroY,
                          int level, WorldCombat.Outcome out) {
            for (WorldMonster m : targets) {
                combat.strike(m, def().multiplier() * powerAt(level), heroX, heroY, out);
            }
        }
    }

    /** Đánh nảy chuỗi: tối đa {@code maxTargets} quái gần nhất trong tầm. */
    static final class ChainDamage extends WorldSkill {
        ChainDamage(WorldSkillDef def) {
            super(def);
        }

        @Override
        public List<WorldMonster> targets(List<WorldMonster> monsters, float heroX, float heroY) {
            return nearest(monsters, heroX, heroY, def().range(), Math.max(1, def().maxTargets()));
        }

        @Override
        public void apply(WorldCombat combat, WorldHero hero, List<WorldMonster> targets, float heroX, float heroY,
                          int level, WorldCombat.Outcome out) {
            for (WorldMonster m : targets) {
                combat.strike(m, def().multiplier() * powerAt(level), heroX, heroY, out);
            }
        }
    }

    /** Đánh một quái rồi hồi lại một phần sát thương đã gây. */
    static final class Lifesteal extends WorldSkill {
        Lifesteal(WorldSkillDef def) {
            super(def);
        }

        @Override
        public List<WorldMonster> targets(List<WorldMonster> monsters, float heroX, float heroY) {
            return nearest(monsters, heroX, heroY, def().range(), 1);
        }

        @Override
        public void apply(WorldCombat combat, WorldHero hero, List<WorldMonster> targets, float heroX, float heroY,
                          int level, WorldCombat.Outcome out) {
            for (WorldMonster m : targets) {
                double dealt = combat.strike(m, def().multiplier() * powerAt(level), heroX, heroY, out);
                combat.heal(hero, heroX, heroY, dealt * def().amount(), out);
            }
        }
    }

    /** Hồi một phần máu tối đa của hero. */
    static final class Heal extends WorldSkill {
        Heal(WorldSkillDef def) {
            super(def);
        }

        @Override
        public boolean needsTarget() {
            return false;
        }

        @Override
        public List<WorldMonster> targets(List<WorldMonster> monsters, float heroX, float heroY) {
            return List.of();
        }

        @Override
        public void apply(WorldCombat combat, WorldHero hero, List<WorldMonster> targets, float heroX, float heroY,
                          int level, WorldCombat.Outcome out) {
            combat.heal(hero, heroX, heroY, hero.maxHp() * def().amount() * powerAt(level), out);
        }
    }

    /** Tăng tấn công của hero trong một thời gian. */
    static final class Buff extends WorldSkill {
        Buff(WorldSkillDef def) {
            super(def);
        }

        @Override
        public boolean needsTarget() {
            return false;
        }

        @Override
        public List<WorldMonster> targets(List<WorldMonster> monsters, float heroX, float heroY) {
            return List.of();
        }

        @Override
        public void apply(WorldCombat combat, WorldHero hero, List<WorldMonster> targets, float heroX, float heroY,
                          int level, WorldCombat.Outcome out) {
            hero.startBuff(def().amount() * powerAt(level), def().duration());
        }
    }
}
