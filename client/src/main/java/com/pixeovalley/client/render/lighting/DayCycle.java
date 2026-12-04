package com.pixeovalley.client.render.lighting;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Chu kỳ ngày đêm của thế giới chính: giờ trong game chạy theo thời gian thực, màu ánh sáng môi trường nội suy
 * giữa các mốc giờ. Thuần Java, không cần OpenGL.
 */
public final class DayCycle {

    /** Một mốc màu môi trường tại giờ {@code hour} (0..24). */
    public record Key(float hour, float r, float g, float b) {
    }

    private final float hoursPerSecond;
    private final List<Key> keys;
    /** Mảng tạm cho {@link #darkness()}, tránh cấp phát mỗi khung hình. */
    private final float[] scratch = new float[3];
    private float hour;

    public DayCycle(float dayLengthSeconds, float startHour, List<Key> keys) {
        if (dayLengthSeconds <= 0 || keys.isEmpty()) {
            throw new IllegalArgumentException("Chu kỳ ngày đêm cần độ dài dương và ít nhất một mốc màu");
        }
        this.hoursPerSecond = 24f / dayLengthSeconds;
        List<Key> sorted = new ArrayList<>(keys);
        sorted.sort(Comparator.comparingDouble(Key::hour));
        this.keys = List.copyOf(sorted);
        this.hour = wrap(startHour);
    }

    public void update(float dt) {
        hour = wrap(hour + dt * hoursPerSecond);
    }

    /** Giờ hiện tại trong [0, 24). */
    public float hour() {
        return hour;
    }

    public void setHour(float value) {
        hour = wrap(value);
    }

    /** Giờ dạng "HH:mm". */
    public String clock() {
        int minutes = (int) (hour * 60) % (24 * 60);
        return String.format("%02d:%02d", minutes / 60, minutes % 60);
    }

    /** Phút trong ngày (0..1439), để biết khi nào chuỗi giờ cần dựng lại. */
    public int minuteOfDay() {
        return (int) (hour * 60) % (24 * 60);
    }

    /** Ghi màu môi trường hiện tại vào {@code out} (r, g, b), nội suy tuyến tính giữa hai mốc bao quanh giờ. */
    public void ambient(float[] out) {
        Key before = keys.get(keys.size() - 1);
        float beforeHour = before.hour() - 24f;
        Key after = keys.get(0);
        float afterHour = after.hour();
        for (int i = 0; i < keys.size(); i++) {
            Key k = keys.get(i);
            if (k.hour() <= hour) {
                before = k;
                beforeHour = k.hour();
                Key next = i + 1 < keys.size() ? keys.get(i + 1) : keys.get(0);
                after = next;
                afterHour = i + 1 < keys.size() ? next.hour() : next.hour() + 24f;
            }
        }
        float span = afterHour - beforeHour;
        float t = span <= 0 ? 0 : (hour - beforeHour) / span;
        out[0] = before.r() + (after.r() - before.r()) * t;
        out[1] = before.g() + (after.g() - before.g()) * t;
        out[2] = before.b() + (after.b() - before.b()) * t;
    }

    /** Độ tối hiện tại trong [0, 1]: 0 là sáng hoàn toàn, 1 là tối đen (theo độ sáng cảm nhận của màu môi trường). */
    public float darkness() {
        float[] c = scratch;
        ambient(c);
        float luminance = 0.2126f * c[0] + 0.7152f * c[1] + 0.0722f * c[2];
        return Math.max(0f, Math.min(1f, 1f - luminance));
    }

    /**
     * Vị trí mặt trời theo chiều ngang trong [-1, 1]: -1 lúc 6 giờ (mặt trời phía đông, bóng đổ sang trái),
     * 0 lúc giữa trưa, 1 lúc 18 giờ (bóng đổ sang phải). Ban đêm trả về 0.
     */
    public float sunSide() {
        if (hour <= 6f || hour >= 18f) {
            return 0f;
        }
        return (hour - 12f) / 6f;
    }

    private static float wrap(float h) {
        float r = h % 24f;
        return r < 0 ? r + 24f : r;
    }
}
