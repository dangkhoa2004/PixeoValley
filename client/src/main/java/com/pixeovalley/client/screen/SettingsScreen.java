package com.pixeovalley.client.screen;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import java.util.function.Supplier;
import com.pixeovalley.client.app.AppContext;
import com.pixeovalley.client.input.Controls;
import com.pixeovalley.client.ui.Painter;
import com.pixeovalley.client.ui.panel.SettingsPanel;
import com.pixeovalley.client.ui.widget.CloseButton;

/** Màn hình cài đặt mở từ menu chính. Bảng cài đặt nằm trong {@link SettingsPanel}, dùng chung với menu tạm dừng. */
final class SettingsScreen extends ScreenAdapter {

    private final Game game;
    private final AppContext ctx;
    private final OrthographicCamera camera = new OrthographicCamera();
    private final Viewport viewport = new ScreenViewport(camera);
    private final Painter painter;
    private final SettingsPanel panel;
    private final Supplier<Screen> back;
    private final CloseButton closeButton;
    private boolean released;

    SettingsScreen(Game game, AppContext ctx) {
        this(game, ctx, () -> new MenuScreen(game, ctx));
    }

    /** {@code back} tạo màn hình để quay về khi đóng cài đặt: menu chính, hoặc thế giới chính nếu mở từ đó. */
    SettingsScreen(Game game, AppContext ctx, Supplier<Screen> back) {
        this.back = back;
        this.game = game;
        this.ctx = ctx;
        this.painter = new Painter(ctx.assets);
        this.panel = new SettingsPanel(ctx.store);
        this.closeButton = new CloseButton(ctx.assets.image("ui/close.png"));
        panel.reset();
    }

    @Override
    public void render(float delta) {
        viewport.apply();
        float w = viewport.getWorldWidth();
        float h = viewport.getWorldHeight();
        ctx.controls.poll();
        // Nút đóng ở góc trên bên phải cửa sổ; bấm vào là quay lại như phím ESC.
        float[] window = {0, 0, w, h};
        boolean closeClicked = ctx.controls.click && CloseButton.hit(window, Controls.mouseX(), Controls.mouseY(h));
        if (closeClicked || panel.update(ctx.controls, w, h)) {
            game.setScreen(back.get());
            return;
        }
        ScreenUtils.clear(0.05f, 0.04f, 0.07f, 1f);
        painter.setProjection(camera.combined);
        panel.draw(painter, w, h);
        closeButton.draw(painter, window);
    }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height, true);
    }

    @Override
    public void hide() {
        release();
    }

    @Override
    public void dispose() {
        release();
    }

    private void release() {
        if (!released) {
            released = true;
            painter.dispose();
        }
    }
}
