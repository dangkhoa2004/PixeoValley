package com.pixeovalley.core.sim;

/**
 * Một sự kiện để hiển thị: số sát thương hoặc số hồi máu bay lên tại vị trí (pixel bản đồ).
 *
 * @param target nơi hiển thị: quái, hoặc hero (với sát thương nhận vào và hồi máu)
 */
public record WorldHit(float x, float y, double amount, Kind kind, Target target) {

    public enum Kind { DAMAGE, CRIT, HEAL }

    public enum Target { MONSTER, HERO }
}
