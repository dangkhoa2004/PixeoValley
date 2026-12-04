package com.pixeovalley.client.world;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.FrameBuffer;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.maps.tiled.renderers.OrthogonalTiledMapRenderer;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.ScreenUtils;

/**
 * Minimap ở góc trên trái của thế giới chính: một khung nhìn nhỏ quanh nhân vật, vẽ vào FrameBuffer rồi co lại khi
 * hiện ra màn hình. Chỉ vẽ lại khi camera minimap dịch chuyển; đứng yên thì dùng lại ảnh cũ.
 */
public final class LiveMinimap implements Disposable {

    /** Chiều rộng minimap trên màn hình (pixel); chiều cao theo tỉ lệ bản đồ. */
    private static final float WIDTH = 300;
    private static final float MARGIN = 16;
    /** Số ô tile minimap hiển thị theo chiều ngang, quanh nhân vật (không vẽ cả bản đồ). */
    private static final float VIEW_TILES = 40;

    private final OrthogonalTiledMapRenderer mapRenderer;
    private final float mapWidth;
    private final float mapHeight;
    private final float height;
    private final OrthographicCamera camera;
    private final FrameBuffer buffer;
    private final TextureRegion region;
    /** Vị trí camera lần vẽ trước. */
    private float drawnX = Float.NaN;
    private float drawnY = Float.NaN;

    public LiveMinimap(OrthogonalTiledMapRenderer mapRenderer, float mapWidth, float mapHeight, int tileSize) {
        this.mapRenderer = mapRenderer;
        this.mapWidth = mapWidth;
        this.mapHeight = mapHeight;
        this.height = WIDTH * mapHeight / mapWidth;
        float viewW = VIEW_TILES * tileSize;
        this.camera = new OrthographicCamera(viewW, viewW * height / WIDTH);
        // Buffer có đúng số pixel của khung nhìn (1 pixel bản đồ = 1 pixel buffer), nên tile không bị lấy mẫu lệch
        // và không có vạch kẻ ở ranh giới tile; minimap chỉ co lại khi vẽ ra màn hình.
        this.buffer = new FrameBuffer(Pixmap.Format.RGBA8888, Math.round(viewW), Math.round(viewW * height / WIDTH),
                false);
        this.region = new TextureRegion(buffer.getColorBufferTexture());
        // FrameBuffer lưu ảnh lật dọc so với cách libGDX vẽ, nên phải lật lại khi hiển thị.
        region.flip(false, true);
        buffer.getColorBufferTexture().setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
    }

    /** Cập nhật ảnh minimap quanh (heroX, heroY), kẹp trong biên bản đồ. */
    public void render(float heroX, float heroY) {
        float halfW = camera.viewportWidth / 2;
        float halfH = camera.viewportHeight / 2;
        float cx = mapWidth <= camera.viewportWidth ? mapWidth / 2 : clamp(heroX, halfW, mapWidth - halfW);
        float cy = mapHeight <= camera.viewportHeight ? mapHeight / 2 : clamp(heroY, halfH, mapHeight - halfH);
        if (cx == drawnX && cy == drawnY) {
            // Bản đồ không đổi: ảnh trong FrameBuffer vẫn đúng, không cần vẽ lại các layer.
            return;
        }
        drawnX = cx;
        drawnY = cy;
        camera.position.set(cx, cy, 0);
        camera.update();
        mapRenderer.setView(camera);
        buffer.begin();
        ScreenUtils.clear(0.05f, 0.04f, 0.07f, 1f);
        mapRenderer.render();
        buffer.end();
    }

    /**
     * Vẽ minimap, chấm nhân vật và dòng {@code location} ngay bên dưới. Gốc Y ở góc trên bản đồ như Tiled, nên tọa
     * độ khớp với số ô người làm map nhìn thấy.
     */
    public void draw(SpriteBatch batch, ShapeRenderer shapes, BitmapFont font, OrthographicCamera hud, float heroX,
                     float heroY, String location) {
        float x = MARGIN;
        float y = hud.viewportHeight - MARGIN - height;

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapes.setProjectionMatrix(hud.combined);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(0f, 0f, 0f, 0.6f);
        shapes.rect(x - 4, y - 4, WIDTH + 8, height + 8);
        shapes.end();

        batch.setProjectionMatrix(hud.combined);
        batch.begin();
        batch.draw(region, x, y, WIDTH, height);
        batch.end();

        // Chấm nhân vật: vị trí tương đối so với tâm khung (tâm là nhân vật, trừ khi kẹp ở mép bản đồ).
        float dotX = x + WIDTH / 2 + (heroX - camera.position.x) / camera.viewportWidth * WIDTH;
        float dotY = y + height / 2 + (heroY - camera.position.y) / camera.viewportHeight * height;
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(1f, 0.85f, 0.3f, 1f);
        shapes.circle(dotX, dotY, 3, 12);
        shapes.end();
        shapes.begin(ShapeRenderer.ShapeType.Line);
        shapes.setColor(0.95f, 0.8f, 0.35f, 1f);
        shapes.rect(x, y, WIDTH, height);
        shapes.end();

        batch.begin();
        font.setColor(Color.WHITE);
        font.draw(batch, location, x, y - 6, WIDTH, Align.left, false);
        batch.end();
    }

    /** Điểm màn hình (gốc dưới-trái) có nằm trên minimap không. */
    public boolean contains(float mx, float my, float screenH) {
        float y = screenH - MARGIN - height;
        return mx >= MARGIN && mx <= MARGIN + WIDTH && my >= y && my <= y + height;
    }

    /** Mép dưới của minimap trên màn hình, để đặt các nút ngay bên dưới. */
    public float bottom(float screenH) {
        return screenH - MARGIN - height;
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    @Override
    public void dispose() {
        buffer.dispose();
    }
}
