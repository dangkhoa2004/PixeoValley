package com.pixeovalley.core.sim;

/**
 * Đạn của quái tầm xa. Bay thẳng theo hướng hero đứng lúc bắn, trúng khi chạm gần hero, hết thời gian thì biến mất.
 * Hero có thể né bằng cách di chuyển đi. Thuần Java, không phụ thuộc libGDX.
 */
public final class WorldProjectile {

    /** Bán kính va chạm với hero (pixel bản đồ). */
    public static final float HIT_RADIUS = 14f;

    private float x;
    private float y;
    private final float dirX;
    private final float dirY;
    private final float speed;
    private final double damage;
    private final String source;
    private float life;
    private boolean done;

    /** @param source id loại quái bắn ra, để chọn ảnh đạn */
    public WorldProjectile(float x, float y, float targetX, float targetY, float speed, double damage, float life,
                           String source) {
        this.source = source;
        this.x = x;
        this.y = y;
        float dx = targetX - x;
        float dy = targetY - y;
        float len = (float) Math.hypot(dx, dy);
        if (len < 1e-3f) {
            dx = 1f;
            dy = 0f;
            len = 1f;
        }
        this.dirX = dx / len;
        this.dirY = dy / len;
        this.speed = speed;
        this.damage = damage;
        this.life = life;
    }

    /** Bay một khung hình. Trả về sát thương gây lên hero nếu trúng trong khung này, ngược lại 0. */
    public double advance(float dt, float heroX, float heroY) {
        if (done) {
            return 0;
        }
        x += dirX * speed * dt;
        y += dirY * speed * dt;
        life -= dt;
        if (Math.hypot(x - heroX, y - heroY) <= HIT_RADIUS) {
            done = true;
            return damage;
        }
        if (life <= 0) {
            done = true;
        }
        return 0;
    }

    public String source() {
        return source;
    }

    public boolean done() {
        return done;
    }

    public float x() {
        return x;
    }

    public float y() {
        return y;
    }

    /** Góc bay (độ), để xoay ảnh đạn. */
    public float angleDegrees() {
        return (float) Math.toDegrees(Math.atan2(dirY, dirX));
    }
}
