package com.pixeovalley.client.screen;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.pixeovalley.core.data.GameData;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import com.pixeovalley.client.app.AppContext;
import com.pixeovalley.client.asset.AnimatedSprite;
import com.pixeovalley.client.asset.GameAssets;
import com.pixeovalley.client.input.Controls;
import com.pixeovalley.client.ui.layout.CarouselLayout;

/**
 * Menu chính: xem các nhân vật, mở Cài đặt; ESC quay lại thế giới chính. Hiển thị tổng vàng đã tích lũy.
 *
 * <p>Thẻ nhân vật xếp dạng carousel: thẻ đang chọn ở giữa, kích thước lớn nhất và có hào quang;
 * hai thẻ kề bên thu nhỏ và tối đi. Bố cục và độ mờ được tính trong {@link CarouselLayout}.
 * Mọi hình chữ nhật, hào quang và bụi được vẽ bằng SpriteBatch (không dùng ShapeRenderer).
 */
public final class MenuScreen extends ScreenAdapter {

    /** Tên file lưu tiến trình trên máy (Preferences). */
    public static final String PREFS = "pixeovalley";

    /** Thẻ gần 3:4 để khớp với khung ảnh ui/frame_*.png. */
    private static final float CARD_WIDTH = 240;
    private static final float CARD_HEIGHT = 360;
    private static final float CARD_GAP = 16;
    /** Chiều cao thân nhân vật trong thẻ (pixel màn hình). */
    private static final float FIGURE_HEIGHT = 130;
    /** Vị trí chân nhân vật, tính từ đáy thẻ lên. */
    private static final float FEET_Y = 165;
    /** Khoảng cách tâm-đến-tâm giữa thẻ trung tâm và thẻ kề bên. */
    private static final float STEP = CarouselLayout.step(CARD_WIDTH, CARD_GAP);
    /** Tâm dọc của thẻ trung tâm, lệch so với giữa màn hình. */
    private static final float CENTER_Y_OFFSET = -20;
    /** Mũi tên đặt ngoài hai thẻ kề bên, cách tâm bấy nhiêu. */
    private static final float ARROW_OFFSET = STEP + CARD_WIDTH * CarouselLayout.SIDE_SCALE / 2 + 36;
    /** Kích thước hiển thị và vùng bấm của nút mũi tên (ảnh ui/left.png, ui/right.png là 64×64). */
    private static final float ARROW_SIZE = 64;
    private static final String ARROW_LEFT = "ui/left.png";
    private static final String ARROW_RIGHT = "ui/right.png";
    /** Tốc độ trượt carousel (càng lớn càng nhanh). */
    private static final float SLIDE_SPEED = 10f;
    private static final int MOTE_COUNT = 48;
    private static final String FRAME_SELECTED = "ui/frame_selected_cyan_rune.png";
    private static final String FRAME_UNSELECTED = "ui/frame_unselected_iron_stone.png";

    private final Game game;
    private final AppContext ctx;
    private final GameAssets assets;
    private final GameData data;
    private final OrthographicCamera camera = new OrthographicCamera();
    private final Viewport viewport = new ScreenViewport(camera);
    private final SpriteBatch batch = new SpriteBatch();
    private final Matrix4 transform = new Matrix4();
    private final Texture white;
    private final TextureRegion whiteRegion;
    private final TextureRegion glowRegion;
    private final BitmapFont title;
    private final BitmapFont normal;
    private final BitmapFont small;
    private final List<AnimatedSprite> portraits = new ArrayList<>();
    private final TextureRegion frameSelected;
    private final TextureRegion frameUnselected;
    private final TextureRegion arrowLeft;
    private final TextureRegion arrowRight;
    private final Rectangle leftArrow = new Rectangle();
    private final Rectangle rightArrow = new Rectangle();
    private final Rectangle settingsButton = new Rectangle();
    private final Rectangle hit = new Rectangle();
    private final Color tint = new Color();
    /** Khoảng cách hiện tại của từng thẻ so với tâm (đơn vị: số thẻ), cập nhật mỗi khung hình. */
    private final float[] dist;
    private final int[] order;
    /** Bụi lơ lửng: mỗi hạt gồm x, y (chuẩn hóa 0..1), tốc độ rơi, pha và kích thước. */
    private final float[] motes = new float[MOTE_COUNT * 5];

    private int selected;
    /** Vị trí hiển thị của carousel, trượt dần về phía {@link #selected}. */
    private float offset;
    private float cx;
    private float cy;
    private float time;
    private boolean released;

    public MenuScreen(Game game, AppContext ctx) {
        this.game = game;
        this.ctx = ctx;
        this.assets = ctx.assets;
        this.data = ctx.data;
        this.title = assets.titleFont(40);
        this.normal = assets.font(18);
        this.small = assets.font(14);
        this.frameSelected = assets.image(FRAME_SELECTED);
        this.frameUnselected = assets.image(FRAME_UNSELECTED);
        this.arrowLeft = assets.image(ARROW_LEFT);
        this.arrowRight = assets.image(ARROW_RIGHT);
        Pixmap pixel = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pixel.setColor(Color.WHITE);
        pixel.fill();
        this.white = new Texture(pixel);
        pixel.dispose();
        this.whiteRegion = new TextureRegion(white);
        this.glowRegion = assets.image("ui/fx/glow_soft.png");
        for (GameData.HeroDef hero : data.heroes()) {
            portraits.add(assets.sprite(hero.sprite()));
        }
        int n = data.heroes().size();
        this.dist = new float[n];
        this.order = new int[n];
        for (int i = 0; i < MOTE_COUNT; i++) {
            motes[i * 5] = MathUtils.random(0f, 1f);
            motes[i * 5 + 1] = MathUtils.random(0f, 1f);
            motes[i * 5 + 2] = MathUtils.random(0.015f, 0.05f);
            motes[i * 5 + 3] = MathUtils.random(0f, MathUtils.PI2);
            motes[i * 5 + 4] = MathUtils.random(1.5f, 4f);
        }
    }

    @Override
    public void render(float delta) {
        time += delta;
        viewport.apply();
        float w = viewport.getWorldWidth();
        float h = viewport.getWorldHeight();
        ctx.controls.poll();
        layout(w, h);
        updateCarousel(delta);
        if (handleInput()) {
            // Đã chuyển màn hình: setScreen() gọi hide() ngay, batch đã bị giải phóng nên không vẽ thêm.
            return;
        }

        ScreenUtils.clear(0.05f, 0.04f, 0.07f, 1f);
        drawScene(w, h, delta);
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
            batch.dispose();
            white.dispose();
        }
    }

    /** Vị trí tâm thẻ trung tâm, mũi tên và nút bắt đầu, căn giữa theo kích thước màn hình. */
    private void layout(float w, float h) {
        cx = w / 2;
        cy = h / 2 + CENTER_Y_OFFSET;
        leftArrow.set(cx - ARROW_OFFSET - ARROW_SIZE / 2, cy - ARROW_SIZE / 2, ARROW_SIZE, ARROW_SIZE);
        rightArrow.set(cx + ARROW_OFFSET - ARROW_SIZE / 2, cy - ARROW_SIZE / 2, ARROW_SIZE, ARROW_SIZE);
        settingsButton.set(w - 190, 60, 170, 46);
    }

    /** Trượt carousel về thẻ đang chọn theo đường vòng ngắn nhất, rồi tính lại khoảng cách của từng thẻ. */
    private void updateCarousel(float delta) {
        int n = data.heroes().size();
        float diff = CarouselLayout.wrap(selected - offset, n);
        offset = CarouselLayout.wrap(offset + diff * Math.min(1f, delta * SLIDE_SPEED), n);
        for (int i = 0; i < n; i++) {
            dist[i] = CarouselLayout.wrap(i - offset, n);
        }
    }

    private float cardX(float d) {
        return cx + d * STEP;
    }

    private void select(int index) {
        selected = index;
    }

    /** Xử lý phím, chuột và gamepad. Trả về true nếu đã chuyển sang màn hình khác (render phải dừng ngay). */
    private boolean handleInput() {
        Controls c = ctx.controls;
        int n = data.heroes().size();
        if (c.left) {
            select((selected + n - 1) % n);
        }
        if (c.right) {
            select((selected + 1) % n);
        }
        for (int i = 0; i < n && i < 5; i++) {
            if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_1 + i)) {
                select(i);
            }
        }
        if (c.cancel || c.pause) {
            // Không có nút bắt đầu: ESC quay lại thế giới chính đúng vị trí đã lưu (người chơi mới thì tạo nhân vật).
            game.setScreen(LaunchScreens.first(game, ctx));
            return true;
        }
        if (c.click) {
            float x = Gdx.input.getX();
            float y = mouseY();
            // Nút mũi tên chỉ nhận chuột trái.
            boolean leftClick = Gdx.input.isButtonJustPressed(Input.Buttons.LEFT);
            if (leftClick && leftArrow.contains(x, y)) {
                select((selected + n - 1) % n);
            } else if (leftClick && rightArrow.contains(x, y)) {
                select((selected + 1) % n);
            } else if (settingsButton.contains(x, y)) {
                game.setScreen(new SettingsScreen(game, ctx));
                return true;
            } else {
                // Bấm vào thẻ kề bên để chọn nó; bấm thẻ đang ở giữa thì không làm gì.
                for (int i = 0; i < n; i++) {
                    float d = dist[i];
                    if (i == selected || CarouselLayout.alpha(d) < 0.5f) {
                        continue;
                    }
                    float s = CarouselLayout.scale(d);
                    hit.set(cardX(d) - CARD_WIDTH * s / 2, cy - CARD_HEIGHT * s / 2, CARD_WIDTH * s, CARD_HEIGHT * s);
                    if (hit.contains(x, y)) {
                        select(i);
                        break;
                    }
                }
            }
        }
        return false;
    }

    private void drawScene(float w, float h, float delta) {
        batch.setProjectionMatrix(camera.combined);
        batch.begin();
        batch.setTransformMatrix(transform.idt());

        drawAmbience(w, h, delta);
        drawTitle(w, h);
        drawCarousel();
        resetTransform();
        drawArrows();
        drawSettingsButton();
        drawFooter();
        batch.end();
    }

    private void drawSettingsButton() {
        boolean hover = settingsButton.contains(Gdx.input.getX(), mouseY());
        drawRect(settingsButton.x - 2, settingsButton.y - 2, settingsButton.width + 4, settingsButton.height + 4,
                hover ? new Color(0.6f, 0.45f, 0.2f, 1f) : new Color(0.3f, 0.2f, 0.1f, 1f));
        drawRect(settingsButton.x, settingsButton.y, settingsButton.width, settingsButton.height,
                new Color(0.12f, 0.09f, 0.07f, 1f));
        normal.setColor(Color.WHITE);
        normal.draw(batch, "CÀI ĐẶT", settingsButton.x, settingsButton.y + 32, settingsButton.width, Align.center, false);
        normal.setColor(Color.WHITE);
    }

    /** Hào quang nền lớn phía sau sân khấu và bụi lơ lửng bay chậm lên trên. */
    private void drawAmbience(float w, float h, float delta) {
        batch.setColor(0.12f, 0.18f, 0.26f, 0.55f);
        batch.draw(glowRegion, cx - w * 0.45f, cy - h * 0.5f, w * 0.9f, h);

        for (int i = 0; i < MOTE_COUNT; i++) {
            int base = i * 5;
            motes[base + 1] += motes[base + 2] * delta;
            if (motes[base + 1] > 1f) {
                motes[base + 1] -= 1f;
            }
            float phase = motes[base + 3];
            float x = (motes[base] + MathUtils.sin(time * 0.6f + phase) * 0.015f) * w;
            float y = motes[base + 1] * h;
            float size = motes[base + 4];
            float twinkle = 0.5f + 0.5f * MathUtils.sin(time * 2f + phase * 3f);
            batch.setColor(1f, 0.85f, 0.5f, 0.12f + 0.35f * twinkle);
            batch.draw(glowRegion, x - size, y - size, size * 2, size * 2);
        }
        batch.setColor(Color.WHITE);
    }

    private void drawTitle(float w, float h) {
        title.setColor(Color.GOLD);
        title.draw(batch, "PIXEOVALLEY", 0, h - 60, w, Align.center, false);
        normal.setColor(Color.WHITE);
        normal.draw(batch, "Chọn nhân vật  ·  ←/→ hoặc 1-" + data.heroes().size() + "  ·  ESC quay lại thế giới",
                0, h - 110, w, Align.center, false);
    }

    /**
     * Vẽ các thẻ theo thứ tự xa trước, gần sau, để thẻ trung tâm luôn nằm trên cùng.
     * Mỗi thẻ được phóng/thu quanh tâm của chính nó bằng ma trận biến đổi của batch.
     */
    private void drawCarousel() {
        int n = data.heroes().size();
        for (int i = 0; i < n; i++) {
            order[i] = i;
        }
        // Sắp xếp chèn theo |d| giảm dần (n nhỏ nên đủ nhanh).
        for (int i = 1; i < n; i++) {
            int cur = order[i];
            int j = i - 1;
            while (j >= 0 && Math.abs(dist[order[j]]) < Math.abs(dist[cur])) {
                order[j + 1] = order[j];
                j--;
            }
            order[j + 1] = cur;
        }
        for (int k = 0; k < n; k++) {
            int i = order[k];
            float d = dist[i];
            float alpha = CarouselLayout.alpha(d);
            if (alpha <= 0) {
                continue;
            }
            float focus = 1f - Math.min(Math.abs(d), 1f);
            drawCard(i, cardX(d), cy, CarouselLayout.scale(d), CarouselLayout.shade(d), alpha, focus);
        }
    }

    /**
     * Vẽ một thẻ tại tâm (x, y). Mọi thứ bên trong (khung, nhân vật, chữ) được vẽ ở kích thước gốc
     * rồi phóng/thu quanh tâm bằng {@code transform}.
     *
     * @param focus 1 khi thẻ ở giữa, 0 khi ở xa; dùng để bật hào quang và đổi màu tên.
     */
    private void drawCard(int index, float x, float y, float s, float shade, float alpha, float focus) {
        GameData.HeroDef hero = data.heroes().get(index);
        float left = x - CARD_WIDTH / 2;
        float bottom = y - CARD_HEIGHT / 2;
        transform.idt().translate(x, y, 0).scale(s, s, 1).translate(-x, -y, 0);
        batch.setTransformMatrix(transform);

        // Bóng đổ mờ dưới thẻ để tạo chiều sâu.
        batch.setColor(0f, 0f, 0f, 0.55f * alpha);
        batch.draw(glowRegion, x - CARD_WIDTH * 0.6f, bottom - 26, CARD_WIDTH * 1.2f, 52);

        // Hào quang xanh phía sau thẻ đang chọn, nhấp nhẹ theo thời gian.
        if (focus > 0f) {
            float pulse = 0.85f + 0.15f * MathUtils.sin(time * 3f);
            batch.setColor(0.3f, 0.85f, 1f, 0.35f * focus * pulse * alpha);
            batch.draw(glowRegion, x - CARD_WIDTH * 0.85f, y - CARD_HEIGHT * 0.7f,
                    CARD_WIDTH * 1.7f, CARD_HEIGHT * 1.4f);
        }

        batch.setColor(shade, shade, shade, alpha);
        batch.draw(focus >= 0.5f ? frameSelected : frameUnselected, left, bottom, CARD_WIDTH, CARD_HEIGHT);
        drawPreview(portraits.get(index), left, bottom, shade, alpha);

        tint.set(Color.WHITE).lerp(Color.GOLD, focus).mul(shade, shade, shade, alpha);
        normal.setColor(tint);
        normal.draw(batch, hero.name(), left, bottom + FEET_Y - 16, CARD_WIDTH, Align.center, false);

        // Dòng chỉ số nằm trong vùng trống bên trong khung, cách mép khung khoảng 46 px.
        float lineY = bottom + FEET_Y - 36;
        var stats = hero.stats();
        String range = stats.projectileSpeed() > 0 ? "Tầm bắn" : "Tầm đánh";
        String[] lines = {
                String.format(Locale.ROOT, "Máu: %.0f", stats.maxHp()),
                String.format(Locale.ROOT, "Công: %.0f", stats.attack()),
                String.format(Locale.ROOT, "Phòng thủ: %.0f", stats.defense()),
                String.format(Locale.ROOT, "Tốc đánh: %.1f/s", stats.attacksPerSecond()),
                String.format(Locale.ROOT, "%s: %.0f", range, stats.attackRange()),
                stats.projectileSpeed() > 0 ? "Loại: Tầm xa" : "Loại: Cận chiến"
        };
        tint.set(0.85f, 0.85f, 0.9f, 1f).mul(shade, shade, shade, alpha);
        small.setColor(tint);
        for (int l = 0; l < lines.length; l++) {
            small.draw(batch, lines[l], left + 46, lineY - l * 14);
        }

    }

    /**
     * Vẽ nhân vật preview ở kích thước cố định theo chiều cao thân, chân đặt tại FEET_Y trong thẻ.
     * Nhân vật có thân cao hơn được thu nhỏ, thấp hơn được phóng to, để các thẻ đồng đều.
     */
    private void drawPreview(AnimatedSprite sprite, float left, float bottomOfCard, float shade, float alpha) {
        TextureRegion frame = sprite.animation("Idle").getKeyFrame(time);
        float scale = FIGURE_HEIGHT / Math.max(1f, sprite.bodyTop());
        float w = frame.getRegionWidth() * scale;
        float h = frame.getRegionHeight() * scale;
        float x = left + CARD_WIDTH / 2 - sprite.feetX() * scale;
        float y = bottomOfCard + FEET_Y - sprite.feetY() * scale;
        batch.setColor(shade, shade, shade, alpha);
        batch.draw(frame, x, y, w, h);
    }

    /** Nút mũi tên trái/phải ở hai bên carousel (ảnh ui/left.png, ui/right.png); sáng hơn khi con trỏ đang nằm trên. */
    private void drawArrows() {
        drawArrow(leftArrow, arrowLeft);
        drawArrow(rightArrow, arrowRight);
    }

    private void drawArrow(Rectangle r, TextureRegion image) {
        boolean hover = r.contains(Gdx.input.getX(), mouseY());
        float shade = hover ? 1f : 0.75f;
        batch.setColor(shade, shade, shade, 1f);
        batch.draw(image, r.x, r.y, r.width, r.height);
        batch.setColor(Color.WHITE);
    }

    /** Vàng trong kho vĩnh viễn. */
    private void drawFooter() {
        var v = ctx.vault;
        small.setColor(Color.GOLD);
        small.draw(batch, "Vàng: " + v.gold(), 16, 36);
        small.setColor(Color.WHITE);
    }

    private void resetTransform() {
        transform.idt();
        batch.setTransformMatrix(transform);
    }

    private void drawRect(float x, float y, float width, float height, Color color) {
        batch.setColor(color);
        batch.draw(whiteRegion, x, y, width, height);
        batch.setColor(Color.WHITE);
    }

    /** Vị trí chuột theo hệ tọa độ thế giới (gốc dưới-trái, khớp với camera). */
    private float mouseY() {
        return viewport.getWorldHeight() - Gdx.input.getY();
    }
}
