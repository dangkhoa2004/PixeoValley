package com.pixeovalley.core.sim;

import java.util.List;

/**
 * Điều chỉnh chỉ số quái theo vùng sinh ra. Máu, EXP và vàng nhân theo {@link ZoneDef#monsterScale()}; tấn công và
 * phòng thủ chỉ tăng bằng 60% phần đó, để vùng sau khó hơn mà không thành bất khả thi với người chơi đúng cấp.
 */
public final class MonsterScaling {

    /** Phần tăng tấn công và phòng thủ so với phần tăng máu. */
    static final double ATTACK_SHARE = 0.6;

    private MonsterScaling() {
    }

    /** Quái gốc {@code base} đã chỉnh theo vùng {@code zoneId}; vùng không có trong danh sách thì giữ nguyên. */
    public static MonsterDef forZone(MonsterDef base, List<ZoneDef> zones, String zoneId) {
        for (ZoneDef zone : zones) {
            if (zone.id().equals(zoneId)) {
                return scale(base, zone.monsterScale());
            }
        }
        return base;
    }

    static MonsterDef scale(MonsterDef base, double factor) {
        if (factor == 1.0) {
            return base;
        }
        double combat = 1 + (factor - 1) * ATTACK_SHARE;
        return new MonsterDef(base.id(), base.name(), base.sprite(), base.maxHp() * factor,
                base.attack() * combat, base.defense() * combat, base.attackRange(), base.attackCooldown(),
                base.moveSpeed(), base.projectileSpeed(), (int) Math.round(base.exp() * factor),
                (int) Math.round(base.gold() * factor));
    }
}
