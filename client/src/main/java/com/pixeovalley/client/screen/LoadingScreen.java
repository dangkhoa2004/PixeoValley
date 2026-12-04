package com.pixeovalley.client.screen;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.maps.tiled.TiledMap;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import java.util.function.Supplier;
import com.pixeovalley.client.app.AppContext;
import com.pixeovalley.client.ui.Painter;

/**
 * Màn hình tải: nạp bản đồ thế giới chính (overworld.tmx, khoảng 2 MB trên đĩa, khoảng 350 MB khi đã nạp)
 * trong nền rồi mới chuyển sang màn hình kế tiếp. Lần sau bản đồ đã nằm trong {@link AppContext#world}, nên không tải lại.
 */
final class LoadingScreen extends ScreenAdapter {

    private final Game game;
    private final AppContext ctx;
    private final Supplier<Screen> next;
    private final OrthographicCamera camera = new OrthographicCamera();
    private final Viewport viewport = new ScreenViewport(camera);
    private final Painter painter;
    private boolean started;
    private boolean released;

    LoadingScreen(Game game, AppContext ctx, Supplier<Screen> next) {
        this.game = game;
        this.ctx = ctx;
        this.next = next;
        this.painter = new Painter(ctx.assets);
    }

    @Override
    public void render(float delta) {
        viewport.apply();
        if (!started) {
            started = true;
            if (!ctx.world.isLoaded(OverworldScreen.MAP_PATH, TiledMap.class)) {
                ctx.world.load(OverworldScreen.MAP_PATH, TiledMap.class);
            }
        }
        boolean done = ctx.world.update();
        float w = viewport.getWorldWidth();
        float h = viewport.getWorldHeight();
        ScreenUtils.clear(0.05f, 0.04f, 0.07f, 1f);
        painter.setProjection(camera.combined);
        float progress = ctx.world.getProgress();
        float barW = Math.min(420, w * 0.5f);
        float barX = w / 2 - barW / 2;
        float barY = h / 2 - 8;
        painter.fill(barX - 2, barY - 2, barW + 4, 20, new Color(1f, 0.85f, 0.3f, 1f));
        painter.fill(barX, barY, barW * progress, 16, new Color(0.85f, 0.6f, 0.2f, 1f));
        painter.beginText();
        painter.centered(painter.big, "ĐANG TẢI THẾ GIỚI", 0, h / 2 + 60, w, Color.GOLD);
        painter.centered(painter.small, Math.round(progress * 100) + "%", 0, barY - 26, w,
                new Color(0.8f, 0.8f, 0.85f, 1f));
        painter.endText();
        if (done) {
            game.setScreen(next.get());
        }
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
