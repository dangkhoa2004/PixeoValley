package com.pixeovalley.core.sim;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Luật phát triển nhân vật ngoài kỹ năng, nạp từ assets/data/character.json. Thuần Java.
 *
 * <ul>
 *   <li>Tiềm năng: mỗi cấp trên cấp 1 cho {@code pointsPerLevel} điểm; mỗi điểm cộng vào một thuộc tính, mỗi
 *       thuộc tính đổi ra chỉ số theo {@link Attribute#perPoint()}.</li>
 *   <li>Nghề nghiệp: chọn một nghề khi đủ cấp; đổi sang nghề khác tốn {@code professionChangeGold} vàng.</li>
 * </ul>
 *
 * @param pointsPerLevel       điểm tiềm năng nhận mỗi khi lên một cấp
 * @param professionChangeGold vàng để đổi từ nghề đang có sang nghề khác (chọn nghề đầu tiên miễn phí)
 */
public record CharacterRules(int pointsPerLevel, List<Attribute> attributes, long professionChangeGold,
                             List<Profession> professions) {

    /** Không có tiềm năng và nghề nghiệp (dùng trong kiểm thử). */
    public static final CharacterRules NONE = new CharacterRules(0, List.of(), 0, List.of());

    /** Một thuộc tính tiềm năng: chỉ số cộng thêm cho mỗi điểm. */
    public record Attribute(String id, String name, String description, Map<Stat, Double> perPoint) {
        public Attribute {
            perPoint = Map.copyOf(perPoint);
        }
    }

    /**
     * Hiệu ứng của nghề, mọi giá trị là tỉ lệ (0.2 là 20%) trừ {@code materialExtra}.
     *
     * @param forgeGoldDiscount giảm giá vàng ở lò rèn
     * @param potionHealBonus   bình máu hồi thêm
     * @param itemDropBonus     tăng tỉ lệ rơi trang bị và bình máu
     * @param goldBonus         tăng vàng khi hạ quái
     * @param materialDropBonus tăng tỉ lệ rơi nguyên liệu
     * @param materialExtra     số nguyên liệu cộng thêm mỗi lần rơi
     */
    public record Effects(double forgeGoldDiscount, double potionHealBonus, double itemDropBonus, double goldBonus,
                          double materialDropBonus, int materialExtra) {
        public static final Effects NONE = new Effects(0, 0, 0, 0, 0, 0);
    }

    /** Một nghề: mở ở cấp {@code unlockLevel}. */
    public record Profession(String id, String name, int unlockLevel, String description, Effects effects) {
    }

    public CharacterRules {
        attributes = List.copyOf(attributes);
        professions = List.copyOf(professions);
        if (pointsPerLevel < 0 || professionChangeGold < 0) {
            throw new IllegalArgumentException("Luật nhân vật không hợp lệ");
        }
    }

    /** Tổng điểm tiềm năng nhận được tới cấp {@code level}. */
    public int earnedPoints(int level) {
        return pointsPerLevel * Math.max(0, level - 1);
    }

    /** Điểm tiềm năng còn chưa cộng của tiến trình {@code progression}. */
    public int freePoints(Progression progression) {
        return Math.max(0, earnedPoints(progression.level()) - progression.spentPotential());
    }

    public Attribute attribute(String id) {
        return attributes.stream().filter(a -> a.id().equals(id)).findFirst().orElse(null);
    }

    public Profession profession(String id) {
        return professions.stream().filter(p -> p.id().equals(id)).findFirst().orElse(null);
    }

    /** Hiệu ứng nghề đang chọn trong {@code progression}, hoặc {@link Effects#NONE}. */
    public Effects effects(Progression progression) {
        Profession p = profession(progression.profession());
        return p == null ? Effects.NONE : p.effects();
    }

    /** Chỉ số cộng thêm từ các điểm tiềm năng đã cộng. */
    public Map<Stat, Double> potentialBonus(Progression progression) {
        Map<Stat, Double> out = new EnumMap<>(Stat.class);
        for (Attribute a : attributes) {
            int points = progression.potential(a.id());
            if (points > 0) {
                a.perPoint().forEach((stat, value) -> out.merge(stat, value * points, Double::sum));
            }
        }
        return out;
    }
}
