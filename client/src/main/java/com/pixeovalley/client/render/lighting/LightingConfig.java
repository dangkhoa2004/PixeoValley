package com.pixeovalley.client.render.lighting;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Cấu hình ánh sáng, nạp từ assets/data/lighting.json: chu kỳ ngày đêm, màu môi trường theo giờ, bloom, chỉnh màu,
 * vignette, bóng dưới chân và các loại nguồn sáng. Không cần OpenGL nên kiểm thử được bằng JUnit.
 *
 * @param dayLengthSeconds số giây thực cho một ngày trong game
 * @param startHour        giờ trong game lúc mở game
 * @param ambient          màu môi trường theo giờ
 * @param bloom            độ mạnh quầng sáng quanh nguồn sáng vượt mức (0 là tắt)
 * @param fullAtDarkness   độ tối của trời mà từ đó đèn sáng hết cỡ; trời sáng hơn thì đèn yếu dần, ban ngày tắt
 */
public record LightingConfig(float dayLengthSeconds, float startHour, List<DayCycle.Key> ambient,
                             Vignette vignette, float bloom, float fullAtDarkness, Grading grading, Shadows shadows,
                             Map<String, Light> lights) {

    /** Viền tối quanh màn hình; {@code radius} và {@code softness} tính theo nửa chiều cao màn hình. */
    public record Vignette(float strength, float radius, float softness) {
    }

    /**
     * Chỉnh màu kiểu phim.
     *
     * @param saturation   1 giữ nguyên độ bão hòa, nhỏ hơn 1 nhạt màu
     * @param toneStrength độ mạnh nhuộm màu vùng tối ({@code shadowTint}) và vùng sáng ({@code highlightTint})
     * @param lift         nâng vùng đen về phía màu bóng, để đêm không đen tuyền
     */
    public record Grading(float saturation, float toneStrength, float lift, float[] shadowTint,
                          float[] highlightTint) {
    }

    /** Bóng mềm dưới chân nhân vật và quái; {@code length} là độ dài tối đa (lần) khi mặt trời thấp. */
    public record Shadows(float alpha, float length) {
    }

    /**
     * Một loại nguồn sáng.
     *
     * @param radius     bán kính theo pixel bản đồ
     * @param intensity  độ sáng ở tâm; lớn hơn 1 thì vượt sáng và tạo bloom (tối đa 2)
     * @param flicker    biên độ nhấp nháy (0 là đứng yên)
     * @param sprite     ảnh vật phát sáng đặt trên bản đồ (ví dụ đèn lồng), đường dẫn trong assets/; null nếu không vẽ
     * @param spriteSize kích thước ảnh đó theo pixel bản đồ
     */
    public record Light(float radius, float r, float g, float b, float intensity, float flicker, String sprite,
                        float spriteSize) {
    }

    /** Các loại đèn mà màn hình thế giới luôn dùng; thiếu loại nào trong lighting.json thì báo lỗi khi nạp. */
    public static final List<String> REQUIRED_LIGHTS = List.of("hero", "npc", "projectile", "flash");

    /** Loại đèn theo tên (khóa trong mục "lights"), hoặc null nếu không có. */
    public Light light(String name) {
        return lights.get(name);
    }

    public Light hero() {
        return lights.get("hero");
    }

    public Light npc() {
        return lights.get("npc");
    }

    public Light projectile() {
        return lights.get("projectile");
    }

    public Light flash() {
        return lights.get("flash");
    }

    public LightingConfig {
        ambient = List.copyOf(ambient);
        lights = Map.copyOf(lights);
        for (String name : REQUIRED_LIGHTS) {
            if (!lights.containsKey(name)) {
                throw new IllegalArgumentException("lighting.json thiếu loại đèn: " + name);
            }
        }
        if (fullAtDarkness <= 0) {
            throw new IllegalArgumentException("fullAtDarkness phải lớn hơn 0");
        }
        if (dayLengthSeconds <= 0) {
            throw new IllegalArgumentException("dayLengthSeconds phải lớn hơn 0");
        }
        if (ambient.isEmpty()) {
            throw new IllegalArgumentException("Cần ít nhất một mốc màu môi trường");
        }
    }

    /** Hệ số độ sáng của đèn theo độ tối của trời: 0 ban ngày, 1 khi tối từ {@link #fullAtDarkness} trở lên. */
    public float lampStrength(float darkness) {
        return Math.max(0f, Math.min(1f, darkness / fullAtDarkness));
    }

    public static LightingConfig parse(String json) {
        JsonValue root = new JsonReader().parse(json);
        List<DayCycle.Key> keys = new ArrayList<>();
        for (JsonValue k = root.get("ambient").child; k != null; k = k.next) {
            float[] c = k.get("color").asFloatArray();
            keys.add(new DayCycle.Key(k.getFloat("hour"), c[0], c[1], c[2]));
        }
        JsonValue v = root.get("vignette");
        JsonValue g = root.get("grading");
        JsonValue s = root.get("shadows");
        JsonValue lights = root.get("lights");
        return new LightingConfig(root.getFloat("dayLengthSeconds"), root.getFloat("startHour", 8f), keys,
                new Vignette(v.getFloat("strength"), v.getFloat("radius"), v.getFloat("softness")),
                root.getFloat("bloom", 0f),
                root.has("nightLights") ? root.get("nightLights").getFloat("fullAtDarkness", 0.55f) : 0.55f,
                new Grading(g.getFloat("saturation", 1f), g.getFloat("toneStrength", 0f), g.getFloat("lift", 0f),
                        g.get("shadowTint").asFloatArray(), g.get("highlightTint").asFloatArray()),
                new Shadows(s.getFloat("alpha", 0.35f), s.getFloat("length", 1.5f)), parseLights(lights));
    }

    private static Map<String, Light> parseLights(JsonValue lights) {
        Map<String, Light> out = new LinkedHashMap<>();
        for (JsonValue j = lights.child; j != null; j = j.next) {
            out.put(j.name, light(j));
        }
        return out;
    }

    private static Light light(JsonValue j) {
        float[] c = j.get("color").asFloatArray();
        return new Light(j.getFloat("radius"), c[0], c[1], c[2], j.getFloat("intensity", 1f),
                j.getFloat("flicker", 0f), j.getString("sprite", null), j.getFloat("spriteSize", 20f));
    }
}
