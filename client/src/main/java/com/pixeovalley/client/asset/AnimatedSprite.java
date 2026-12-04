package com.pixeovalley.client.asset;

import com.pixeovalley.client.asset.AsepriteFile.Frame;
import com.pixeovalley.client.asset.AsepriteFile.Tag;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Sprite pixel art đọc trực tiếp từ file .aseprite: các frame được xếp thành một texture
 * và mỗi tag của Aseprite thành một {@link Animation}.
 *
 * <p>{@link #feetX()} và {@link #feetY()} là điểm chân nhân vật (tính từ góc dưới-trái của frame),
 * dùng để đặt nhân vật đúng vị trí trên bản đồ.
 */
public final class AnimatedSprite implements com.badlogic.gdx.utils.Disposable {

    private static final float DEFAULT_FRAME_SECONDS = 0.1f;

    private final Texture texture;
    private final int frameWidth;
    private final int frameHeight;
    private final float feetX;
    private final float feetY;
    private final Map<String, Animation<TextureRegion>> animations = new HashMap<>();
    private final Map<String, Float> durations = new HashMap<>();
    private final String fallbackTag;
    /** Chiều cao phần thân (từ chân đến đỉnh đầu), tính bằng pixel của frame. */
    private float bodyTop;
    /** Hàng pixel (tính từ mép trên frame) nơi thân bắt đầu, tức đỉnh đầu nhân vật. */
    private int bodyTopRow;

    private AnimatedSprite(Texture texture, int frameWidth, int frameHeight, float feetX, float feetY,
                           String fallbackTag) {
        this.texture = texture;
        this.frameWidth = frameWidth;
        this.frameHeight = frameHeight;
        this.feetX = feetX;
        this.feetY = feetY;
        this.fallbackTag = fallbackTag;
    }

    /** Đọc file .aseprite từ đường dẫn tương đối với thư mục gốc dự án (ví dụ {@code assets/...}). */
    public static AnimatedSprite load(String path) {
        AsepriteFile file = AsepriteFile.load(Gdx.files.internal(path).readBytes());
        return build(file);
    }

    static AnimatedSprite build(AsepriteFile file) {
        List<Frame> frames = file.frames();
        int w = file.width();
        int h = file.height();
        int cols = (int) Math.ceil(Math.sqrt(frames.size()));
        int rows = (int) Math.ceil(frames.size() / (double) cols);

        Pixmap sheet = new Pixmap(cols * w, rows * h, Pixmap.Format.RGBA8888);
        for (int i = 0; i < frames.size(); i++) {
            Pixmap framePixmap = new Pixmap(w, h, Pixmap.Format.RGBA8888);
            ByteBuffer pixels = framePixmap.getPixels();
            pixels.put(frames.get(i).rgba());
            pixels.rewind();
            sheet.drawPixmap(framePixmap, (i % cols) * w, (i / cols) * h);
            framePixmap.dispose();
        }

        Texture texture = new Texture(sheet);
        sheet.dispose();
        texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);

        Tag anchorTag = file.tag("Idle");
        if (anchorTag == null && !file.tags().isEmpty()) {
            anchorTag = file.tags().get(0);
        }
        int[] feet = anchorTag == null ? new int[] {w / 2, h - 1, 0} : computeFeet(file, anchorTag);

        String fallback = file.tag("Idle") != null ? "Idle"
                : (file.tags().isEmpty() ? null : file.tags().get(0).name());
        AnimatedSprite sprite = new AnimatedSprite(texture, w, h, feet[0], h - feet[1] - 1, fallback);
        sprite.bodyTop = anchorTag == null ? 0 : feet[1] - feet[2] + 1;
        sprite.bodyTopRow = anchorTag == null ? 0 : feet[2];

        if (file.tags().isEmpty()) {
            sprite.putAnimation("Idle", 0, frames.size() - 1, DEFAULT_FRAME_SECONDS, Animation.PlayMode.LOOP,
                    cols, w, h, frames);
        }
        for (Tag tag : file.tags()) {
            float seconds = averageDuration(frames, tag);
            Animation.PlayMode mode = isLooping(tag.name()) ? Animation.PlayMode.LOOP
                    : Animation.PlayMode.NORMAL;
            sprite.putAnimation(tag.name(), tag.from(), tag.to(), seconds, mode, cols, w, h, frames);
        }
        return sprite;
    }

    private void putAnimation(String name, int from, int to, float seconds, Animation.PlayMode mode,
                              int cols, int w, int h, List<Frame> frames) {
        Texture tex = texture;
        TextureRegion[] regions = new TextureRegion[to - from + 1];
        for (int i = from; i <= to; i++) {
            regions[i - from] = new TextureRegion(tex, (i % cols) * w, (i / cols) * h, w, h);
        }
        Animation<TextureRegion> animation = new Animation<>(seconds, regions);
        animation.setPlayMode(mode);
        animations.put(name.toLowerCase(), animation);
        durations.put(name.toLowerCase(), seconds * (to - from + 1));
    }

    /** Animation theo tên tag (không phân biệt hoa thường); không có thì dùng Idle hoặc tag đầu tiên. */
    public Animation<TextureRegion> animation(String tagName) {
        Animation<TextureRegion> anim = animations.get(tagName.toLowerCase());
        if (anim == null && fallbackTag != null) {
            anim = animations.get(fallbackTag.toLowerCase());
        }
        if (anim == null) {
            throw new IllegalArgumentException("Không có animation nào trong sprite: " + tagName);
        }
        return anim;
    }

    public boolean has(String tagName) {
        return animations.containsKey(tagName.toLowerCase());
    }

    /** Tổng thời lượng một lần chạy của animation, dùng để biết khi nào một đòn đánh kết thúc. */
    public float duration(String tagName) {
        Float d = durations.get(tagName.toLowerCase());
        return d != null ? d : (fallbackTag != null ? durations.get(fallbackTag.toLowerCase()) : 0f);
    }

    public int frameWidth() {
        return frameWidth;
    }

    public int frameHeight() {
        return frameHeight;
    }

    public float feetX() {
        return feetX;
    }

    public float feetY() {
        return feetY;
    }

    /**
     * Vùng đầu của một frame, dùng làm icon/chân dung. Sprite có khung rất rộng so với nhân vật, nên chỉ lấy
     * ô vuông ở đỉnh thân, căn theo chân. Trả về region con của {@code frame}.
     */
    public TextureRegion headOf(TextureRegion frame) {
        float body = bodyTop > 0 ? bodyTop : frameHeight;
        int size = Math.max(4, Math.round(body * 0.5f));
        int x = Math.max(0, Math.round(feetX - size / 2f));
        int y = bodyTop > 0 ? bodyTopRow : 0;
        TextureRegion head = new TextureRegion(frame);
        head.setRegion(frame.getRegionX() + x, frame.getRegionY() + y, size, size);
        return head;
    }

    /** Khoảng cách từ chân lên đỉnh đầu (pixel của frame, chưa nhân tỉ lệ hiển thị). */
    public float bodyTop() {
        return bodyTop;
    }

    @Override
    public void dispose() {
        texture.dispose();
    }

    private static boolean isLooping(String tagName) {
        String n = tagName.toLowerCase();
        return n.startsWith("idle") || n.startsWith("walk") || n.startsWith("flying") || n.contains("loop");
    }

    private static float averageDuration(List<Frame> frames, Tag tag) {
        long total = 0;
        int count = 0;
        for (int i = tag.from(); i <= tag.to(); i++) {
            total += frames.get(i).durationMs();
            count++;
        }
        return count == 0 ? DEFAULT_FRAME_SECONDS : Math.max(0.03f, total / 1000f / count);
    }

    /** Tâm theo chiều ngang và hàng pixel thấp nhất (tính từ trên) của các pixel hiển thị. */
    private static int[] computeFeet(AsepriteFile file, Tag tag) {
        int minX = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE;
        int maxY = Integer.MIN_VALUE;
        int minY = Integer.MAX_VALUE;
        long sumX = 0;
        long count = 0;
        int w = file.width();
        int h = file.height();
        for (int f = tag.from(); f <= tag.to(); f++) {
            byte[] px = file.frames().get(f).rgba();
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    if ((px[(y * w + x) * 4 + 3] & 0xFF) > 0) {
                        minX = Math.min(minX, x);
                        maxX = Math.max(maxX, x);
                        maxY = Math.max(maxY, y);
                        minY = Math.min(minY, y);
                        sumX += x;
                        count++;
                    }
                }
            }
        }
        if (minX == Integer.MAX_VALUE) {
            return new int[] {w / 2, h - 1, 0};
        }
        // Trọng tâm theo chiều ngang của các pixel: vũ khí lệch sang một bên không kéo tâm nhân vật đi.
        return new int[] {(int) Math.round(sumX / (double) count), maxY, minY};
    }
}
