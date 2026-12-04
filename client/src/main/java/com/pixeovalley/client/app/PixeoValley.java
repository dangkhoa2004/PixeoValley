package com.pixeovalley.client.app;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.pixeovalley.core.data.GameData;
import com.pixeovalley.core.sim.PlayerProfile;
import com.pixeovalley.core.sim.Vault;
import com.pixeovalley.client.asset.GameAssets;
import com.pixeovalley.client.config.DisplaySettings;
import com.pixeovalley.client.input.Controls;
import com.pixeovalley.client.persistence.PlayerProfileStore;
import com.pixeovalley.client.persistence.PreferencesStorage;
import com.pixeovalley.client.persistence.SettingsStore;
import com.pixeovalley.client.persistence.VaultStore;
import com.pixeovalley.client.screen.LaunchScreens;
import com.pixeovalley.client.screen.MenuScreen;

/**
 * Điểm vào chung của game: nạp dữ liệu, tài nguyên, cài đặt và kho vĩnh viễn rồi mở menu chính.
 * Cài đặt (âm lượng, màn hình, phím tắt) và kho (vàng, nguyên liệu, mở khóa) cùng nằm trong Preferences.
 */
public class PixeoValley extends Game {

    /** Hồ sơ người chơi tạm, lưu cạnh game (thư mục làm việc hiện tại). */
    private static final String PROFILE_PATH = "save/profile.json";

    /** Thời gian lớp phủ tối mờ dần sau mỗi lần đổi kích thước cửa sổ. */
    private static final float RESIZE_FADE_SECONDS = 0.35f;
    private static final float RESIZE_FADE_ALPHA = 0.85f;

    private GameAssets assets;
    private AppContext ctx;
    private final OrthographicCamera overlayCamera = new OrthographicCamera();
    private ShapeRenderer shapes;
    private int lastWidth;
    private int lastHeight;
    /** 1 ngay sau khi đổi kích thước, giảm dần về 0. */
    private float resizeFade;

    @Override
    public void render() {
        super.render();
        drawResizeFade();
    }

    /**
     * Khi cửa sổ đổi kích thước (kéo, phóng to, thu nhỏ), phủ một lớp tối mờ dần để khung hình
     * đang co giãn không bị giật hoặc nhấp nháy. Lớp phủ nằm trên mọi màn hình.
     */
    private void drawResizeFade() {
        int width = Gdx.graphics.getWidth();
        int height = Gdx.graphics.getHeight();
        if (width != lastWidth || height != lastHeight) {
            if (lastWidth != 0) {
                resizeFade = 1f;
            }
            lastWidth = width;
            lastHeight = height;
        }
        if (resizeFade <= 0f || shapes == null) {
            return;
        }
        resizeFade = Math.max(0f, resizeFade - Gdx.graphics.getDeltaTime() / RESIZE_FADE_SECONDS);
        overlayCamera.setToOrtho(false, width, height);
        overlayCamera.update();
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapes.setProjectionMatrix(overlayCamera.combined);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(0.04f, 0.03f, 0.05f, resizeFade * RESIZE_FADE_ALPHA);
        shapes.rect(0, 0, width, height);
        shapes.end();
    }

    @Override
    public void create() {
        assets = new GameAssets();
        shapes = new ShapeRenderer();
        PreferencesStorage storage = new PreferencesStorage(Gdx.app.getPreferences(MenuScreen.PREFS));
        SettingsStore store = new SettingsStore(storage);
        DisplaySettings.apply(store.settings());
        Controls controls = new Controls(store.keys());
        controls.install();
        GameData data = GameData.load(path -> Gdx.files.internal(path).readString("UTF-8"));
        VaultStore vaultStore = new VaultStore(storage);
        Vault vault = vaultStore.load();
        PlayerProfileStore profileStore = new PlayerProfileStore(Gdx.files.local(PROFILE_PATH).file());
        PlayerProfile profile = profileStore.load().orElse(null);
        ctx = new AppContext(assets, data, store, controls, vault, vaultStore, profileStore, profile);
        setScreen(LaunchScreens.first(this, ctx));
    }

    @Override
    public void dispose() {
        super.dispose();
        if (shapes != null) {
            shapes.dispose();
        }
        if (ctx != null) {
            ctx.dispose();
        }
        if (assets != null) {
            assets.dispose();
        }
    }
}
