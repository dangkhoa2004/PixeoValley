package com.pixeovalley.client.util;

/** Hàm làm mượt chuyển động. Đầu vào t trong [0, 1]; đầu ra cũng nằm trong [0, 1]. */
public final class Easing {

    private Easing() {
    }

    /** Chậm dần về cuối: nhanh lúc đầu, êm khi dừng. */
    static double easeOutCubic(double t) {
        double x = 1 - clamp01(t);
        return 1 - x * x * x;
    }

    /** Chậm ở cả hai đầu, nhanh ở giữa. */
    public static double easeInOutCubic(double t) {
        double x = clamp01(t);
        return x < 0.5 ? 4 * x * x * x : 1 - Math.pow(-2 * x + 2, 3) / 2;
    }

    static double clamp01(double t) {
        return Math.max(0, Math.min(1, t));
    }
}
