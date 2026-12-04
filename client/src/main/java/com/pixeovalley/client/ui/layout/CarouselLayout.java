package com.pixeovalley.client.ui.layout;

/**
 * Toán học bố cục carousel thẻ nhân vật. Thuần Java, không phụ thuộc libGDX (dễ kiểm thử bằng JUnit).
 *
 * <p>Vị trí carousel được đo bằng "khoảng cách" d tính theo số thẻ: d = 0 là thẻ ở giữa,
 * d = ±1 là thẻ kề bên, và cứ thế. Danh sách vòng tròn: thẻ cuối nối với thẻ đầu.
 */
public final class CarouselLayout {

    /** Tỉ lệ thu nhỏ của thẻ kề bên so với thẻ trung tâm. */
    public static final float SIDE_SCALE = 0.75f;
    /** Độ tối tối đa của thẻ kề bên (1 = không tối). */
    static final float SIDE_SHADE = 0.5f;
    /** Khoảng cách d mà thẻ bắt đầu mờ dần, và biến mất hoàn toàn. */
    static final float FADE_START = 1f;
    static final float FADE_END = 1.5f;

    private CarouselLayout() {
    }

    /** Khoảng cách tâm-đến-tâm giữa thẻ trung tâm và thẻ kề bên (khi d = 1). */
    public static float step(float cardWidth, float gap) {
        return cardWidth / 2 + gap + cardWidth * SIDE_SCALE / 2;
    }

    /** Đưa d về khoảng [-n/2, n/2) để danh sách trở thành vòng tròn. */
    public static float wrap(float d, int n) {
        if (n <= 1) {
            return 0;
        }
        return d - n * (float) Math.floor((d + n / 2f) / n);
    }

    /** Tỉ lệ kích thước: 1 ở giữa, SIDE_SCALE khi d = ±1 trở ra. */
    public static float scale(float d) {
        return 1 - (1 - SIDE_SCALE) * Math.min(Math.abs(d), 1f);
    }

    /** Độ sáng (nhân màu): 1 ở giữa, SIDE_SHADE ở các thẻ kề bên. */
    public static float shade(float d) {
        return 1 - (1 - SIDE_SHADE) * Math.min(Math.abs(d), 1f);
    }

    /** Độ trong suốt: 1 trong vùng nhìn thấy, giảm dần về 0 khi thẻ ra xa. */
    public static float alpha(float d) {
        float a = Math.abs(d);
        if (a <= FADE_START) {
            return 1;
        }
        if (a >= FADE_END) {
            return 0;
        }
        return 1 - (a - FADE_START) / (FADE_END - FADE_START);
    }
}
