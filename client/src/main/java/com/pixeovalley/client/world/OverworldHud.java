package com.pixeovalley.client.world;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Align;
import com.pixeovalley.client.input.Controls;
import com.pixeovalley.client.ui.Painter;
import com.pixeovalley.client.ui.hud.ZoneHud;
import java.util.Arrays;

/**
 * Lớp vẽ HUD của thế giới chính: hàng nút dưới phải (cài đặt, nhân vật, lò rèn, túi đồ), thông báo, dòng gợi ý,
 * thanh nhiệm vụ, gợi ý nói chuyện, thanh kỹ năng vùng chiến sự và FPS. Màn hình tính dữ liệu, lớp này chỉ vẽ.
 */
public final class OverworldHud {

    /** Nút chức năng: icon có sẵn trong assets/ui và nhãn hiện khi rê chuột. */
    public enum Button {
        SETTINGS("setting", "Cài đặt"),
        HERO("hero", "Nhân vật"),
        FORGE("forge", "Lò rèn"),
        BAG("chest", "Túi đồ");

        public final String icon;
        public final String label;

        Button(String icon, String label) {
            this.icon = icon;
            this.label = label;
        }
    }

    private static final float BUTTON_SIZE = 56;
    private static final float BUTTON_ICON = 40;
    private static final float BUTTON_GAP = 10;
    private static final float BUTTON_MARGIN = 16;
    private static final float SETTINGS_GAP = 56;
    private static final float SETTINGS_SIZE = 44;
    private static final float FPS_LINE = 18;
    private static final Button[] BOTTOM_ROW = {Button.HERO, Button.FORGE, Button.BAG};
    private static final float NOTICE_SECONDS = 2.5f;

    private final SpriteBatch batch;
    private final BitmapFont font;
    private final OrthographicCamera hudCamera;
    private final Painter painter;
    private final LiveMinimap minimap;
    /** Icon nút, chỉ số theo {@link Button#ordinal()}. */
    private final TextureRegion[] buttonIcons;
    private final TextureRegion slotFrame;
    private final TextureRegion autoOnIcon;
    private final TextureRegion autoOffIcon;
    private String notice = "";
    private float noticeTime;

    public OverworldHud(SpriteBatch batch, BitmapFont font, OrthographicCamera hudCamera, Painter painter,
                        LiveMinimap minimap, TextureRegion[] buttonIcons, TextureRegion slotFrame,
                        TextureRegion autoOnIcon, TextureRegion autoOffIcon) {
        this.batch = batch;
        this.font = font;
        this.hudCamera = hudCamera;
        this.painter = painter;
        this.minimap = minimap;
        this.buttonIcons = buttonIcons;
        this.slotFrame = slotFrame;
        this.autoOnIcon = autoOnIcon;
        this.autoOffIcon = autoOffIcon;
    }

    /** Giảm thời gian hiện thông báo; gọi mỗi khung hình. */
    public void tick(float dt) {
        noticeTime = Math.max(0f, noticeTime - dt);
    }

    /** Hiện một thông báo ngắn ngay phía trên hàng nút. */
    public void notify(String text) {
        notice = text;
        noticeTime = NOTICE_SECONDS;
    }

    /**
     * Vị trí nút trên màn hình (x, y, rộng, cao). Cài đặt nằm ngay dưới minimap; các nút còn lại xếp hàng dưới phải,
     * từ trái sang phải theo {@link #BOTTOM_ROW}.
     */
    public float[] buttonRect(Button b, float screenW, float screenH) {
        if (b == Button.SETTINGS) {
            float minimapBottom = minimap.bottom(screenH);
            return new float[] {0, minimapBottom - SETTINGS_GAP - SETTINGS_SIZE, SETTINGS_SIZE, SETTINGS_SIZE};
        }
        int n = BOTTOM_ROW.length;
        int index = Arrays.asList(BOTTOM_ROW).indexOf(b);
        float total = n * BUTTON_SIZE + (n - 1) * BUTTON_GAP;
        float x0 = screenW - BUTTON_MARGIN - total;
        return new float[] {x0 + index * (BUTTON_SIZE + BUTTON_GAP), BUTTON_MARGIN, BUTTON_SIZE, BUTTON_SIZE};
    }

    /** Nút dưới con trỏ chuột, hoặc null. Tọa độ chuột theo gốc dưới-trái. */
    public Button buttonAt(float mx, float my) {
        float screenW = Gdx.graphics.getWidth();
        float screenH = Gdx.graphics.getHeight();
        for (Button b : Button.values()) {
            float[] r = buttonRect(b, screenW, screenH);
            if (mx >= r[0] && mx <= r[0] + r[2] && my >= r[1] && my <= r[1] + r[3]) {
                return b;
            }
        }
        return null;
    }

    /** Vẽ hàng nút dưới phải, nhãn của nút đang rê chuột và thông báo (nếu có). */
    public void drawButtons() {
        float screenW = hudCamera.viewportWidth;
        float screenH = hudCamera.viewportHeight;
        Button hovered = buttonAt(Controls.mouseX(), Controls.mouseY(screenH));

        // Chỉ vẽ icon, không có nền hay khung. Nút đang rê chuột được tô vàng.
        batch.setProjectionMatrix(hudCamera.combined);
        batch.begin();
        for (Button b : Button.values()) {
            float[] r = buttonRect(b, screenW, screenH);
            batch.setColor(b == hovered ? Color.GOLD : Color.WHITE);
            float icon = b == Button.SETTINGS ? SETTINGS_SIZE - 8 : BUTTON_ICON;
            float pad = (r[2] - icon) / 2;
            batch.draw(buttonIcons[b.ordinal()], r[0] + pad, r[1] + pad, icon, icon);
        }
        batch.setColor(Color.WHITE);
        // Nhãn luôn hiện: nút hàng dưới có nhãn ngay trên nút, nút Cài đặt không có nhãn.
        for (Button b : Button.values()) {
            float[] r = buttonRect(b, screenW, screenH);
            font.setColor(b == hovered ? Color.GOLD : Color.WHITE);
            if (b != Button.SETTINGS) {
                font.draw(batch, b.label, r[0] - 30, r[1] + BUTTON_SIZE + 6, BUTTON_SIZE + 60, Align.center, false);
            }
        }
        if (noticeTime > 0f) {
            font.setColor(1f, 0.85f, 0.4f, Math.min(1f, noticeTime));
            font.draw(batch, notice, BUTTON_MARGIN, BUTTON_MARGIN + BUTTON_SIZE + 34, screenW - 2 * BUTTON_MARGIN,
                    Align.center, true);
        }
        font.setColor(Color.WHITE);
        batch.end();
    }

    /** Dòng gợi ý phím ở đỉnh màn hình. */
    public void drawHint() {
        batch.setProjectionMatrix(hudCamera.combined);
        batch.begin();
        font.setColor(Color.WHITE);
        font.draw(batch, "WASD di chuyển  ·  1-6 kỹ năng  ·  Q bình máu  ·  C lò rèn  ·  TAB bản đồ  ·  T chat  ·  ESC menu",
                0, hudCamera.viewportHeight - 16, hudCamera.viewportWidth, Align.center, false);
        batch.end();
    }

    /** FPS nằm ngay dưới dòng tọa độ của minimap. */
    public void drawFps(boolean show) {
        if (!show) {
            return;
        }
        float top = minimap.bottom(Gdx.graphics.getHeight()) - 6 - FPS_LINE;
        batch.setProjectionMatrix(hudCamera.combined);
        batch.begin();
        font.setColor(Color.WHITE);
        font.draw(batch, "FPS: " + Gdx.graphics.getFramesPerSecond(), BUTTON_MARGIN, top);
        batch.end();
    }

    /** Tiêu đề nhiệm vụ và dòng việc cần làm, căn phải ở góc trên. */
    public void drawQuest(String title, String objective) {
        float right = hudCamera.viewportWidth - BUTTON_MARGIN;
        float top = hudCamera.viewportHeight;
        batch.setProjectionMatrix(hudCamera.combined);
        batch.begin();
        font.setColor(Color.GOLD);
        font.draw(batch, title, 0, top - 44, right, Align.right, false);
        font.setColor(Color.WHITE);
        font.draw(batch, objective, 0, top - 64, right, Align.right, false);
        batch.end();
    }

    /** Gợi ý nói chuyện khi đứng gần NPC {@code npcName}. */
    public void drawInteractPrompt(String npcName) {
        batch.setProjectionMatrix(hudCamera.combined);
        batch.begin();
        font.setColor(Color.GOLD);
        font.draw(batch, "[Enter] hoặc bấm vào NPC để nói chuyện với " + npcName, 0,
                hudCamera.viewportHeight - 84, hudCamera.viewportWidth, Align.center, false);
        font.setColor(Color.WHITE);
        batch.end();
    }

    /** Thanh kỹ năng, bình máu và nút tự động của vùng chiến sự. */
    public void drawZone(String title, float attackCooldown, String[] skillNames, float[] skillCooldowns,
                         boolean[] skillLearned, boolean autoAttack) {
        painter.setProjection(hudCamera.combined);
        ZoneHud.draw(painter, hudCamera.viewportWidth, hudCamera.viewportHeight, title, attackCooldown, skillNames,
                skillCooldowns, skillLearned, autoAttack, autoOnIcon, autoOffIcon, slotFrame);
    }
}
