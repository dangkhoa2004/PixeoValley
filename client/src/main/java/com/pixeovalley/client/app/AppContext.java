package com.pixeovalley.client.app;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.maps.tiled.TiledMap;
import com.badlogic.gdx.maps.tiled.TmxMapLoader;
import com.pixeovalley.core.data.GameData;
import com.pixeovalley.core.sim.ChatLog;
import com.pixeovalley.core.sim.PlayerProfile;
import com.pixeovalley.core.sim.Vault;
import com.pixeovalley.client.asset.GameAssets;
import com.pixeovalley.client.input.Controls;
import com.pixeovalley.client.persistence.PlayerProfileStore;
import com.pixeovalley.client.persistence.SettingsStore;
import com.pixeovalley.client.persistence.VaultStore;
import com.pixeovalley.client.render.lighting.DayCycle;
import com.pixeovalley.client.render.lighting.LightingConfig;

/**
 * Các dịch vụ dùng chung của mọi màn hình: tài nguyên, dữ liệu, cài đặt, kho vĩnh viễn, hồ sơ người chơi và input.
 * Tạo một lần khi khởi động.
 */
public final class AppContext {

    private static final String LOG_TAG = "AppContext";

    public final GameAssets assets;
    public final GameData data;
    public final SettingsStore store;
    public final Controls controls;
    public final Vault vault;
    final VaultStore vaultStore;
    final PlayerProfileStore profileStore;
    /** Hồ sơ người chơi hiện tại, hoặc null nếu chưa tạo (người chơi mới). */
    public PlayerProfile profile;
    /** Tài nguyên của thế giới chính (bản đồ TMX), nạp một lần và dùng lại mỗi lần vào thế giới. */
    public final AssetManager world;
    /** Cấu hình ánh sáng (assets/data/lighting.json). */
    public final LightingConfig lighting;
    /** Giờ trong game; dùng chung để không quay về giờ bắt đầu mỗi khi màn hình thế giới được tạo lại. */
    public final DayCycle day;
    /** Lịch sử chat; dùng chung để tin không mất khi quay về menu rồi vào lại thế giới. */
    public final ChatLog chatLog = new ChatLog();

    public AppContext(GameAssets assets, GameData data, SettingsStore store, Controls controls, Vault vault,
                      VaultStore vaultStore, PlayerProfileStore profileStore, PlayerProfile profile) {
        this.assets = assets;
        this.data = data;
        this.store = store;
        this.controls = controls;
        this.vault = vault;
        this.vaultStore = vaultStore;
        this.profileStore = profileStore;
        this.profile = profile;
        this.world = new AssetManager();
        world.setLoader(TiledMap.class, new TmxMapLoader());
        this.lighting = LightingConfig.parse(Gdx.files.internal("assets/data/lighting.json").readString("UTF-8"));
        this.day = new DayCycle(lighting.dayLengthSeconds(), lighting.startHour(), lighting.ambient());
        if (profile != null && profile.hasDayHour()) {
            // Tiếp tục từ giờ trong game đã lưu, không quay về giờ bắt đầu mỗi lần mở game.
            day.setHour(profile.dayHour());
        }
    }

    public void dispose() {
        world.dispose();
    }

    /** Ghi hồ sơ mới vào bộ nhớ và xuống đĩa. */
    public void saveProfile(PlayerProfile next) {
        profile = next;
        profileStore.save(next);
    }

    /** Lưu kho xuống đĩa; lỗi ghi không được làm hỏng luồng chơi. */
    public void saveVault() {
        try {
            vaultStore.save(vault);
        } catch (RuntimeException e) {
            // Không có đĩa ghi được: giữ tiến trình trong bộ nhớ đến khi thoát game.
            // Phải ghi log: nếu không, người chơi mất kho đồ mà không có dấu vết nào.
            Gdx.app.error(LOG_TAG, "Không lưu được kho đồ xuống đĩa, tiến trình chỉ còn trong bộ nhớ: " + e.getMessage(), e);
        }
    }
}
