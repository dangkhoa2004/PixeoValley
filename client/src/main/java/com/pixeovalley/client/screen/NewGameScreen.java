package com.pixeovalley.client.screen;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.pixeovalley.core.data.GameData;
import com.pixeovalley.core.sim.PlayerProfile;
import java.util.List;
import com.pixeovalley.client.app.AppContext;
import com.pixeovalley.client.asset.AnimatedSprite;
import com.pixeovalley.client.input.Controls;
import com.pixeovalley.client.ui.Painter;

/**
 * Tạo nhân vật cho người chơi mới: bước 1 nhập tên, bước 2 chọn nhân vật. Xong thì lưu hồ sơ và vào thế giới chính.
 * Nhân vật bị khóa không chọn được; Esc ở bước 2 quay lại bước nhập tên.
 */
final class NewGameScreen extends ScreenAdapter {

    private static final int STEP_NAME = 0;
    private static final int STEP_HERO = 1;

    private static final float FIELD_W = 380;
    private static final float FIELD_H = 56;
    private static final float CARD_W = 170;
    private static final float CARD_H = 240;
    private static final float CARD_GAP = 26;
    private static final float START_W = 240;
    private static final float START_H = 54;

    private final Game game;
    private final AppContext ctx;
    private final List<GameData.HeroDef> heroes;
    private final OrthographicCamera camera = new OrthographicCamera();
    private final Viewport viewport = new ScreenViewport(camera);
    private final Painter painter;
    private final AnimatedSprite[] portraits;

    private int step = STEP_NAME;
    private String name = "";
    private int focus;
    private String notice = "";
    private float time;
    private boolean released;

    NewGameScreen(Game game, AppContext ctx) {
        this.game = game;
        this.ctx = ctx;
        this.heroes = ctx.data.heroes();
        this.painter = new Painter(ctx.assets);
        this.portraits = new AnimatedSprite[heroes.size()];
        for (int i = 0; i < heroes.size(); i++) {
            portraits[i] = ctx.assets.sprite(heroes.get(i).sprite());
        }
    }

    @Override
    public void render(float delta) {
        viewport.apply();
        float w = viewport.getWorldWidth();
        float h = viewport.getWorldHeight();
        time += delta;
        ctx.controls.poll();
        Controls c = ctx.controls;
        if (step == STEP_NAME) {
            updateName(c);
        } else {
            updateHero(c, w, h);
        }
        if (game.getScreen() != this) {
            return;
        }
        ScreenUtils.clear(0.05f, 0.04f, 0.07f, 1f);
        painter.setProjection(camera.combined);
        if (step == STEP_NAME) {
            drawName(w, h);
        } else {
            drawHero(w, h);
        }
    }

    private void updateName(Controls c) {
        // Tên chỉ nhận chữ cái a-z và chữ số 0-9; chữ hoa được đổi thành chữ thường.
        if (c.typedChar != 0 && name.length() < PlayerProfile.MAX_NAME_LENGTH) {
            char ch = Character.toLowerCase(c.typedChar);
            if ((ch >= 'a' && ch <= 'z') || (ch >= '0' && ch <= '9')) {
                name += ch;
            }
        }
        if (c.typedKey == Input.Keys.BACKSPACE && !name.isEmpty()) {
            name = name.substring(0, name.length() - 1);
        }
        if (c.confirm) {
            String cleaned = PlayerProfile.cleanName(name);
            if (cleaned.isEmpty()) {
                notice = "Hãy nhập tên trước khi tiếp tục.";
                return;
            }
            name = cleaned;
            notice = "";
            step = STEP_HERO;
        }
    }

    private void updateHero(Controls c, float w, float h) {
        int n = heroes.size();
        if (c.cancel) {
            step = STEP_NAME;
            notice = "";
            return;
        }
        if (c.left) {
            focus = Math.floorMod(focus - 1, n);
        }
        if (c.right) {
            focus = Math.floorMod(focus + 1, n);
        }
        for (int i = 0; i < n && i < 5; i++) {
            if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_1 + i)) {
                focus = i;
            }
        }
        if (c.click) {
            float mx = Controls.mouseX();
            float my = Controls.mouseY(h);
            int hit = cardAt(w, h, mx, my);
            if (hit >= 0) {
                focus = hit;
            } else if (inside(startRect(w), mx, my)) {
                start();
                return;
            }
        }
        if (c.confirm) {
            start();
        }
    }

    /** Lưu hồ sơ và vào thế giới chính. */
    private void start() {
        GameData.HeroDef hero = heroes.get(focus);
        ctx.saveProfile(PlayerProfile.newPlayer(name, hero.id()));
        game.setScreen(new LoadingScreen(game, ctx, () -> new OverworldScreen(game, ctx, hero)));
    }

    private void drawName(float w, float h) {
        float fx = w / 2 - FIELD_W / 2;
        float fy = h / 2 - FIELD_H / 2;
        painter.fill(fx - 2, fy - 2, FIELD_W + 4, FIELD_H + 4, new Color(1f, 0.85f, 0.3f, 1f));
        painter.fill(fx, fy, FIELD_W, FIELD_H, new Color(0.08f, 0.07f, 0.1f, 0.95f));

        String shown = name + (MathUtils.sin(time * 6f) > 0 ? "|" : " ");
        painter.beginText();
        painter.centered(painter.big, "TẠO NHÂN VẬT", 0, h - 80, w, Color.GOLD);
        painter.centered(painter.normal, "Nhập tên người chơi", 0, h / 2 + 80, w, Color.WHITE);
        painter.centered(painter.big, shown, fx, fy + FIELD_H / 2 + 14, FIELD_W, Color.WHITE);
        painter.centered(painter.small, "Chỉ chữ thường a-z và số 0-9 · tối đa " + PlayerProfile.MAX_NAME_LENGTH
                + " ký tự · Enter để tiếp tục · Backspace để xóa", 0, h / 2 - 60, w,
                new Color(0.7f, 0.7f, 0.75f, 1f));
        if (!notice.isEmpty()) {
            painter.centered(painter.normal, notice, 0, h / 2 - 100, w, new Color(1f, 0.85f, 0.4f, 1f));
        }
        painter.endText();
    }

    private void drawHero(float w, float h) {
        painter.beginText();
        painter.centered(painter.big, "CHỌN NHÂN VẬT", 0, h - 60, w, Color.GOLD);
        painter.centered(painter.normal, name + "  ·  ←/→ hoặc 1-" + heroes.size()
                + " chọn  ·  Enter bắt đầu  ·  Esc đổi tên", 0, h - 100, w, new Color(0.85f, 0.85f, 0.9f, 1f));
        painter.endText();

        for (int i = 0; i < heroes.size(); i++) {
            drawCard(i, w, h);
        }

        float[] start = startRect(w);
        painter.fill(start[0] - 2, start[1] - 2, start[2] + 4, start[3] + 4, new Color(0.5f, 0.4f, 0.22f, 1f));
        painter.fill(start[0], start[1], start[2], start[3], new Color(0.12f, 0.1f, 0.06f, 0.95f));
        painter.beginText();
        painter.centered(painter.normal, "BẮT ĐẦU", start[0], start[1] + start[3] / 2 + 10, start[2], Color.GOLD);
        if (!notice.isEmpty()) {
            painter.centered(painter.normal, notice, 0, start[1] - 26, w, new Color(1f, 0.85f, 0.4f, 1f));
        }
        painter.endText();
    }

    private void drawCard(int index, float w, float h) {
        float[] r = cardRect(w, h, index);
        boolean focused = index == focus;
        GameData.HeroDef hero = heroes.get(index);
        Color border = focused ? new Color(0.3f, 0.85f, 1f, 1f) : new Color(0.25f, 0.22f, 0.2f, 1f);
        painter.fill(r[0] - 2, r[1] - 2, r[2] + 4, r[3] + 4, border);
        painter.fill(r[0], r[1], r[2], r[3], new Color(0.08f, 0.07f, 0.1f, 0.95f));

        AnimatedSprite sprite = portraits[index];
        TextureRegion frame = sprite.animation("Idle").getKeyFrame(time);
        float scale = 2f;
        float pw = frame.getRegionWidth() * scale;
        float ph = frame.getRegionHeight() * scale;
        float px = r[0] + r[2] / 2 - sprite.feetX() * scale;
        float py = r[1] + r[3] - 40 - ph;
        painter.batch.begin();
        painter.batch.setColor(Color.WHITE);
        painter.batch.draw(frame, px, py, pw, ph);
        painter.batch.setColor(Color.WHITE);
        painter.batch.end();

        painter.beginText();
        painter.centered(painter.normal, hero.name(), r[0], r[1] + 58, r[2], focused ? Color.GOLD : Color.WHITE);
        painter.centered(painter.small, "[" + (index + 1) + "] · sẵn sàng", r[0], r[1] + 30, r[2],
                new Color(0.6f, 1f, 0.65f, 1f));
        painter.endText();
    }

    private float[] cardRect(float w, float h, int index) {
        int n = heroes.size();
        float total = n * CARD_W + (n - 1) * CARD_GAP;
        float x = w / 2 - total / 2 + index * (CARD_W + CARD_GAP);
        float y = h / 2 - CARD_H / 2 - 20;
        return new float[] {x, y, CARD_W, CARD_H};
    }

    private int cardAt(float w, float h, float mx, float my) {
        for (int i = 0; i < heroes.size(); i++) {
            if (inside(cardRect(w, h, i), mx, my)) {
                return i;
            }
        }
        return -1;
    }

    private static float[] startRect(float w) {
        return new float[] {w / 2 - START_W / 2, 90, START_W, START_H};
    }

    private static boolean inside(float[] r, float mx, float my) {
        return mx >= r[0] && mx <= r[0] + r[2] && my >= r[1] && my <= r[1] + r[3];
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
