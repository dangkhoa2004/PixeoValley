package com.pixeovalley.client.audio;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.utils.GdxRuntimeException;
import com.pixeovalley.client.asset.GameAssets;
import com.pixeovalley.client.persistence.SettingsStore;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Phát hiệu ứng âm thanh ngắn theo âm lượng trong Cài đặt (âm chính x âm hiệu ứng).
 *
 * <ul>
 *   <li>Cùng một âm không phát lại trong {@link #MIN_GAP_SECONDS} giây, để đánh nhanh hoặc nhiều đòn một lúc không bị
 *       chồng tiếng rè.</li>
 *   <li>File thiếu hoặc hỏng chỉ ghi log một lần rồi bỏ qua; game không dừng vì âm thanh.</li>
 * </ul>
 */
public final class SfxPlayer {

    static final float MIN_GAP_SECONDS = 0.08f;

    private final GameAssets assets;
    private final SettingsStore store;
    private final Map<String, Float> lastPlayed = new HashMap<>();
    private final Set<String> broken = new HashSet<>();
    private float clock;

    public SfxPlayer(GameAssets assets, SettingsStore store) {
        this.assets = assets;
        this.store = store;
    }

    /** Gọi mỗi khung hình để đếm thời gian giãn cách. */
    public void update(float dt) {
        clock += dt;
    }

    /** Phát âm {@code path} (tương đối với assets/); null, đang tắt tiếng hoặc vừa phát thì bỏ qua. */
    public void play(String path) {
        if (path == null || broken.contains(path)) {
            return;
        }
        float volume = store.settings().effectiveSfxVolume();
        if (volume <= 0f) {
            return;
        }
        Float last = lastPlayed.get(path);
        if (last != null && clock - last < MIN_GAP_SECONDS) {
            return;
        }
        lastPlayed.put(path, clock);
        try {
            assets.sound(path).play(volume);
        } catch (GdxRuntimeException e) {
            broken.add(path);
            Gdx.app.error("SfxPlayer", "Không phát được âm thanh " + path + ": " + e.getMessage());
        }
    }
}
