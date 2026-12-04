package com.pixeovalley.client.render;

import com.badlogic.gdx.graphics.Color;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import com.pixeovalley.client.screen.OverworldScreen;

/**
 * Hiệu ứng ngắn ở thế giới chính: số sát thương/hồi máu bay lên và vòng sáng khi đánh. Chỉ giữ trạng thái,
 * {@link OverworldScreen} vẽ và tự xóa khi hết thời gian.
 */
public final class WorldEffects {

    public static final float TEXT_SECONDS = 0.9f;
    public static final float RING_SECONDS = 0.35f;

    /** Số bay lên; {@code age} tính bằng giây. */
    public static final class Text {
        private final float x;
        private final float y;
        private final String text;
        private final Color color;
        private float age;

        Text(float x, float y, String text, Color color) {
            this.x = x;
            this.y = y;
            this.text = text;
            this.color = color;
        }

        public float x() {
            return x;
        }

        public float y() {
            return y;
        }

        public String text() {
            return text;
        }

        public Color color() {
            return color;
        }

        public float age() {
            return age;
        }
    }

    /** Vòng sáng nở ra rồi mờ đi. */
    public static final class Ring {
        private final float x;
        private final float y;
        private final float radius;
        private final Color color;
        private float age;

        Ring(float x, float y, float radius, Color color) {
            this.x = x;
            this.y = y;
            this.radius = radius;
            this.color = color;
        }

        public float x() {
            return x;
        }

        public float y() {
            return y;
        }

        public float radius() {
            return radius;
        }

        public Color color() {
            return color;
        }

        public float age() {
            return age;
        }
    }

    private final List<Text> texts = new ArrayList<>();
    private final List<Ring> rings = new ArrayList<>();

    public void text(float x, float y, String text, Color color) {
        texts.add(new Text(x, y, text, color));
    }

    public void ring(float x, float y, float radius, Color color) {
        rings.add(new Ring(x, y, radius, color));
    }

    public void update(float dt) {
        for (Iterator<Text> it = texts.iterator(); it.hasNext(); ) {
            Text t = it.next();
            t.age += dt;
            if (t.age >= TEXT_SECONDS) {
                it.remove();
            }
        }
        for (Iterator<Ring> it = rings.iterator(); it.hasNext(); ) {
            Ring r = it.next();
            r.age += dt;
            if (r.age >= RING_SECONDS) {
                it.remove();
            }
        }
    }

    public List<Text> texts() {
        return texts;
    }

    public List<Ring> rings() {
        return rings;
    }
}
