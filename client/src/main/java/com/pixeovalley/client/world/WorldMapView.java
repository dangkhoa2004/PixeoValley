package com.pixeovalley.client.world;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Cursor;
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
import com.pixeovalley.client.asset.AnimatedSprite;
import com.pixeovalley.client.input.Controls;
import com.pixeovalley.client.ui.Painter;
import com.pixeovalley.client.ui.panel.NpcInfoPanel;
import com.pixeovalley.client.ui.widget.CloseButton;
import com.pixeovalley.core.sim.NpcDef;
import com.pixeovalley.core.sim.QuestDef;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Bản đồ thế giới toàn màn hình: cuộn chuột để zoom quanh con trỏ, kéo để di chuyển, bấm icon NPC để xem thẻ thông
 * tin (nhiệm vụ họ giao). Ở mức zoom thấp vẽ từ một ảnh tổng quan dựng sẵn, zoom gần thì vẽ TMX trực tiếp cho nét.
 */
public final class WorldMapView implements Disposable {

    /** Bản tổng quan được vẽ sẵn ở 1/OVERVIEW_DIV kích thước TMX (1 pixel cho 8 pixel bản đồ). */
    private static final int OVERVIEW_DIV = 8;
    /**
     * Dưới mức này (pixel màn hình cho mỗi pixel bản đồ) thì vẽ từ bản tổng quan cho mượt; từ mức này trở lên thì vẽ
     * TMX trực tiếp để sắc nét, khi đó số tile hiện trên màn hình đã ít.
     */
    private static final float OVERVIEW_MAX_PPU = 0.3f;
    /**
     * Tile 16 px bản đồ được vẽ đúng số pixel màn hình khi tỉ lệ là bội số của 1/16. Lượng tử hóa về bội số này để
     * không có khe hở giữa các tile (đường kẻ) và tâm camera snap được vào lưới pixel (hết giật khi kéo).
     */
    private static final float PPU_STEP = 1f / 16f;
    /** Mức zoom: 1 là vừa khít và tràn viền, tối đa phóng to 8 lần; mở ra ở mức đủ gần để thấy tên NPC. */
    private static final float MIN_ZOOM = 1f;
    private static final float MAX_ZOOM = 8f;
    private static final float DEFAULT_ZOOM = 2.5f;
    private static final float NPC_HEAD_W = 40;
    /** Chiều cao thanh tiêu đề trên cùng. */
    private static final float BAR = 30;

    private final OrthogonalTiledMapRenderer mapRenderer;
    private final SpriteBatch batch;
    private final ShapeRenderer shapes;
    private final BitmapFont font;
    private final Painter painter;
    private final CloseButton close;
    private final NpcInfoPanel npcInfo;
    private final List<NpcDef> npcs;
    private final List<QuestDef> quests;
    private final Function<NpcDef, AnimatedSprite> npcSprite;
    private final float mapWidth;
    private final float mapHeight;
    private final int tileSize;
    private final int tilesH;
    /** Camera vẽ trực tiếp từ TMX ở độ phân giải màn hình để không mờ khi zoom. */
    private final OrthographicCamera camera = new OrthographicCamera();
    /** Icon đầu NPC, cache theo sprite (nhiều NPC dùng chung một sprite). */
    private final Map<AnimatedSprite, TextureRegion> heads = new HashMap<>();
    /** Bản tổng quan, vẽ một lần khi mở bản đồ lần đầu. */
    private FrameBuffer overviewBuffer;
    private TextureRegion overviewRegion;

    private boolean open;
    private float zoom = MIN_ZOOM;
    private float cx;
    private float cy;
    /** Trạng thái kéo chuột: phân biệt bấm (mở thẻ NPC) với kéo (di chuyển bản đồ). */
    private boolean pressed;
    private boolean moved;
    private float pressX;
    private float pressY;
    private float lastX;
    private float lastY;
    private boolean cursorHand;

    public WorldMapView(OrthogonalTiledMapRenderer mapRenderer, SpriteBatch batch, ShapeRenderer shapes,
                        BitmapFont font, Painter painter, TextureRegion closeIcon, List<NpcDef> npcs,
                        List<QuestDef> quests, Function<NpcDef, AnimatedSprite> npcSprite, float mapWidth,
                        float mapHeight, int tileSize, int tilesH) {
        this.mapRenderer = mapRenderer;
        this.batch = batch;
        this.shapes = shapes;
        this.font = font;
        this.painter = painter;
        this.close = new CloseButton(closeIcon);
        this.npcInfo = new NpcInfoPanel(closeIcon);
        this.npcs = npcs;
        this.quests = quests;
        this.npcSprite = npcSprite;
        this.mapWidth = mapWidth;
        this.mapHeight = mapHeight;
        this.tileSize = tileSize;
        this.tilesH = tilesH;
    }

    public boolean isOpen() {
        return open;
    }

    /** Mở bản đồ, căn tâm vào (x, y). */
    public void open(float x, float y) {
        open = true;
        zoom = DEFAULT_ZOOM;
        cx = x;
        cy = y;
    }

    /** Đóng bản đồ và trả con trỏ về mũi tên. */
    public void close() {
        open = false;
        pressed = false;
        npcInfo.close();
        if (cursorHand) {
            cursorHand = false;
            Gdx.graphics.setSystemCursor(Cursor.SystemCursor.Arrow);
        }
    }

    /** Input khi bản đồ mở: ESC/phím bản đồ đóng; thẻ NPC đang mở thì nhận input trước; còn lại là kéo và zoom. */
    public void update(Controls c) {
        if (c.cancel || c.pause || c.map) {
            close();
        } else if (npcInfo.isOpen()) {
            npcInfo.update(c, Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        } else {
            handleMouse(c);
            if (open) {
                handleZoom(c);
            }
        }
    }

    /** Vẽ bản đồ, chấm nhân vật tại (heroX, heroY), tên NPC, thanh tiêu đề có {@code location}, và thẻ NPC. */
    public void draw(float heroX, float heroY, String location, OrthographicCamera hud) {
        float screenW = Gdx.graphics.getWidth();
        float screenH = Gdx.graphics.getHeight();
        ScreenUtils.clear(0.02f, 0.02f, 0.03f, 1f);
        float ppu = pixelsPerUnit(screenW, screenH);
        float vx = viewX(ppu);
        float vy = viewY(ppu);
        camera.setToOrtho(false, screenW / ppu, screenH / ppu);
        camera.position.set(vx, vy, 0);
        camera.update();
        if (ppu < OVERVIEW_MAX_PPU) {
            ensureOverview();
            batch.setProjectionMatrix(camera.combined);
            batch.begin();
            batch.draw(overviewRegion, 0, 0, mapWidth, mapHeight);
            batch.end();
        } else {
            mapRenderer.setView(camera);
            mapRenderer.render();
        }

        float dotX = screenW / 2 + (heroX - vx) * ppu;
        float dotY = screenH / 2 + (heroY - vy) * ppu;
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapes.setProjectionMatrix(hud.combined);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(0f, 0f, 0f, 0.55f);
        shapes.rect(0, screenH - BAR, screenW, BAR);
        shapes.setColor(1f, 0.85f, 0.3f, 1f);
        shapes.circle(dotX, dotY, 6, 16);
        shapes.end();

        batch.setProjectionMatrix(hud.combined);
        batch.begin();
        drawNpcs(screenW, screenH, ppu, vx, vy);
        font.setColor(Color.GOLD);
        font.draw(batch, "BẢN ĐỒ THẾ GIỚI  ·  " + location
                        + "  ·  Kéo chuột để di chuyển  ·  Cuộn để zoom  ·  Bấm icon NPC để xem  ·  ESC đóng",
                0, screenH - 8, screenW, Align.center, false);
        font.setColor(Color.WHITE);
        batch.end();
        painter.setProjection(hud.combined);
        close.draw(painter, new float[] {0, 0, screenW, screenH});
        if (npcInfo.isOpen()) {
            npcInfo.draw(painter, hud.viewportWidth, hud.viewportHeight);
        }
    }

    /**
     * Cuộn chuột để phóng to/thu nhỏ quanh con trỏ: điểm bản đồ dưới con trỏ giữ nguyên vị trí. Sau đó kẹp tâm để
     * khung nhìn không lộ ra ngoài bản đồ (mức vừa khít luôn kín màn hình).
     */
    private void handleZoom(Controls c) {
        float screenW = Gdx.graphics.getWidth();
        float screenH = Gdx.graphics.getHeight();
        if (c.wheelSteps != 0) {
            float oldPpu = pixelsPerUnit(screenW, screenH);
            float dx = Controls.mouseX() - screenW / 2;
            float dy = Controls.mouseY(screenH) - screenH / 2;
            float pointX = cx + dx / oldPpu;
            float pointY = cy + dy / oldPpu;
            // Cuộn lên thu nhỏ, cuộn xuống phóng to.
            zoom = clamp(zoom * (float) Math.pow(1.25, -c.wheelSteps), MIN_ZOOM, MAX_ZOOM);
            float newPpu = pixelsPerUnit(screenW, screenH);
            cx = pointX - dx / newPpu;
            cy = pointY - dy / newPpu;
        }
        float ppu = pixelsPerUnit(screenW, screenH);
        float visW = screenW / ppu;
        float visH = screenH / ppu;
        cx = visW >= mapWidth ? mapWidth / 2 : clamp(cx, visW / 2, mapWidth - visW / 2);
        cy = visH >= mapHeight ? mapHeight / 2 : clamp(cy, visH / 2, mapHeight - visH / 2);
    }

    /**
     * Số pixel màn hình cho mỗi pixel bản đồ ở mức zoom hiện tại; mức 1 vừa khít màn hình, tràn viền. Khi vẽ trực tiếp
     * TMX thì làm tròn về bội số của {@link #PPU_STEP}.
     */
    private float pixelsPerUnit(float screenW, float screenH) {
        return quantizePpu(Math.max(screenW / mapWidth, screenH / mapHeight) * zoom);
    }

    /** Làm tròn tỉ lệ thô về bội số của {@link #PPU_STEP} nếu đủ lớn để vẽ TMX trực tiếp; nhỏ hơn thì giữ nguyên. */
    static float quantizePpu(float raw) {
        if (raw < OVERVIEW_MAX_PPU) {
            return raw;
        }
        return Math.max(1, Math.round(raw / PPU_STEP)) * PPU_STEP;
    }

    /** Tâm camera dùng để vẽ: trong chế độ TMX trực tiếp thì snap vào lưới pixel màn hình, chống giật khi kéo. */
    private float viewX(float ppu) {
        return ppu < OVERVIEW_MAX_PPU ? cx : Math.round(cx * ppu) / ppu;
    }

    private float viewY(float ppu) {
        return ppu < OVERVIEW_MAX_PPU ? cy : Math.round(cy * ppu) / ppu;
    }

    /**
     * Vẽ sẵn toàn bộ bản đồ TMX vào một texture nhỏ (1/OVERVIEW_DIV). Làm một lần, sau đó ở mức zoom thấp chỉ vẽ một
     * quad, nên không giật và không có đường kẻ do ghép tile ở tỉ lệ lẻ.
     */
    private void ensureOverview() {
        if (overviewBuffer != null) {
            return;
        }
        int ow = Math.round(mapWidth / (float) OVERVIEW_DIV);
        int oh = Math.round(mapHeight / (float) OVERVIEW_DIV);
        overviewBuffer = new FrameBuffer(Pixmap.Format.RGBA8888, ow, oh, false);
        overviewBuffer.getColorBufferTexture().setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        overviewRegion = new TextureRegion(overviewBuffer.getColorBufferTexture());
        // FrameBuffer lưu ảnh lật dọc so với cách libGDX vẽ.
        overviewRegion.flip(false, true);

        OrthographicCamera whole = new OrthographicCamera(mapWidth, mapHeight);
        whole.position.set(mapWidth / 2f, mapHeight / 2f, 0);
        whole.update();
        overviewBuffer.begin();
        Gdx.gl.glClearColor(0f, 0f, 0f, 0f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        mapRenderer.setView(whole);
        mapRenderer.render();
        overviewBuffer.end();
    }

    /** Icon đầu (nửa trên sprite) và tên NPC; chân icon đặt đúng vị trí NPC. Batch đã begin. */
    private void drawNpcs(float screenW, float screenH, float ppu, float vx, float vy) {
        for (NpcDef n : npcs) {
            float[] s = screenPos(n.x(), n.y(), screenW, screenH, ppu, vx, vy);
            if (s[0] < -60 || s[0] > screenW + 60 || s[1] < -60 || s[1] > screenH + 60) {
                continue;
            }
            TextureRegion head = head(n);
            float headH = headHeight(head);
            batch.draw(head, s[0] - NPC_HEAD_W / 2, s[1], NPC_HEAD_W, headH);
            font.setColor(1f, 0.9f, 0.6f, 1f);
            font.draw(batch, n.name(), s[0] - 120, s[1] + headH + 18, 240, Align.center, false);
        }
        font.setColor(Color.WHITE);
    }

    /** Icon đầu (nửa trên khung đứng yên đầu tiên) của NPC. */
    private TextureRegion head(NpcDef npc) {
        AnimatedSprite s = npcSprite.apply(npc);
        return heads.computeIfAbsent(s, sp -> sp.headOf(sp.animation("Idle").getKeyFrames()[0]));
    }

    /** Chiều cao icon đầu NPC khi rộng {@link #NPC_HEAD_W}, giữ đúng tỉ lệ. */
    private static float headHeight(TextureRegion head) {
        return NPC_HEAD_W * head.getRegionHeight() / head.getRegionWidth();
    }

    /** Vị trí màn hình của một điểm trong thế giới. */
    private float[] screenPos(float wx, float wy, float screenW, float screenH, float ppu, float vx, float vy) {
        return new float[] {screenW / 2 + (wx - vx) * ppu, screenH / 2 + (wy - vy) * ppu};
    }

    /** NPC có icon nằm dưới con trỏ, hoặc null. */
    private NpcDef npcAt(float mx, float my, float screenW, float screenH) {
        float ppu = pixelsPerUnit(screenW, screenH);
        float vx = viewX(ppu);
        float vy = viewY(ppu);
        for (NpcDef n : npcs) {
            float headH = headHeight(head(n));
            float[] s = screenPos(n.x(), n.y(), screenW, screenH, ppu, vx, vy);
            if (mx >= s[0] - NPC_HEAD_W / 2 && mx <= s[0] + NPC_HEAD_W / 2 && my >= s[1] && my <= s[1] + headH) {
                return n;
            }
        }
        return null;
    }

    /** Chuột: bấm nút đóng; kéo để di chuyển; thả chuột không kéo thì mở thẻ NPC đang bấm. */
    private void handleMouse(Controls c) {
        float screenW = Gdx.graphics.getWidth();
        float screenH = Gdx.graphics.getHeight();
        float mx = Controls.mouseX();
        float my = Controls.mouseY(screenH);
        if (c.click && CloseButton.hit(new float[] {0, 0, screenW, screenH}, mx, my)) {
            close();
            return;
        }
        boolean down = Gdx.input.isButtonPressed(Input.Buttons.LEFT);
        if (down && !pressed) {
            pressed = true;
            moved = false;
            pressX = mx;
            pressY = my;
            lastX = mx;
            lastY = my;
        }
        if (down && pressed) {
            if (Math.hypot(mx - pressX, my - pressY) > 4) {
                moved = true;
            }
            if (moved) {
                float ppu = pixelsPerUnit(screenW, screenH);
                cx -= (mx - lastX) / ppu;
                cy -= (my - lastY) / ppu;
            }
            lastX = mx;
            lastY = my;
        }
        if (!down && pressed) {
            pressed = false;
            if (!moved) {
                NpcDef npc = npcAt(mx, my, screenW, screenH);
                if (npc != null) {
                    showNpc(npc);
                }
            }
        }
        boolean hand = (pressed && moved) || npcAt(mx, my, screenW, screenH) != null;
        if (hand != cursorHand) {
            cursorHand = hand;
            Gdx.graphics.setSystemCursor(hand ? Cursor.SystemCursor.Hand : Cursor.SystemCursor.Arrow);
        }
    }

    /** Thẻ thông tin NPC: tọa độ ô (gốc Y ở trên như Tiled) và các nhiệm vụ họ giao. */
    private void showNpc(NpcDef npc) {
        int tileX = (int) (npc.x() / tileSize);
        int tileY = tilesH - 1 - (int) (npc.y() / tileSize);
        List<String> titles = quests.stream().filter(q -> q.giver().equals(npc.id())).map(QuestDef::title).toList();
        npcInfo.show(npc, "X: " + tileX + "  Y: " + tileY, titles);
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    @Override
    public void dispose() {
        if (overviewBuffer != null) {
            overviewBuffer.dispose();
        }
    }
}
