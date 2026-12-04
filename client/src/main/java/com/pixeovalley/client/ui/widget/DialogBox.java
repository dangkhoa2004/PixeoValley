package com.pixeovalley.client.ui.widget;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Align;
import java.util.ArrayList;
import java.util.List;
import com.pixeovalley.client.input.Controls;
import com.pixeovalley.client.ui.Painter;

/**
 * Hộp hội thoại với NPC ở cuối màn hình: chân dung trong khung vàng, thẻ tên người nói gắn trên mép khung, từng
 * dòng thoại và chỉ báo "đang chờ tiếp". Enter, Space hoặc bấm chuột để sang dòng tiếp theo; Esc để đóng ngay.
 */
public final class DialogBox {

    private static final float BOX_H = 176;
    private static final float PORTRAIT = 124;
    private static final float MARGIN = 20;
    private static final float PAD = 18;
    private static final float PLATE_H = 30;
    private static final float PLATE_W = 240;

    private static final Color GOLD = new Color(1f, 0.85f, 0.3f, 1f);
    private static final Color GOLD_DIM = new Color(0.55f, 0.42f, 0.18f, 1f);
    private static final Color PANEL = new Color(0.05f, 0.045f, 0.07f, 0.97f);
    private static final Color INNER = new Color(0.09f, 0.08f, 0.12f, 1f);
    private static final Color PORTRAIT_BG = new Color(0.12f, 0.14f, 0.2f, 1f);
    private static final Color MUTED = new Color(0.7f, 0.7f, 0.75f, 1f);

    private final CloseButton closeButton;
    private final List<String> lines = new ArrayList<>();
    /** Khung hộp thoại ở lần vẽ gần nhất, dùng để nhận chuột bấm nút đóng. */
    private float[] lastBox;
    private String speaker = "";
    private int index;
    private boolean open;

    public DialogBox(com.badlogic.gdx.graphics.g2d.TextureRegion closeIcon) {
        this.closeButton = new CloseButton(closeIcon);
    }

    public boolean isOpen() {
        return open;
    }

    public void open(String speaker, List<String> newLines) {
        this.speaker = speaker;
        lines.clear();
        lines.addAll(newLines);
        index = 0;
        open = !lines.isEmpty();
    }

    void close() {
        open = false;
    }

    /** Xử lý input khi đang mở. */
    public void update(Controls c) {
        if (!open) {
            return;
        }
        if (c.cancel) {
            close();
        } else if (c.click && lastBox != null
                && CloseButton.hit(lastBox, Controls.mouseX(), Controls.mouseY(Gdx.graphics.getHeight()))) {
            close();
        } else if (c.confirm || c.click) {
            index++;
            if (index >= lines.size()) {
                close();
            }
        }
    }

    /** Vẽ hộp thoại; {@code portrait} là khung hình hiện tại của sprite NPC (có thể null). */
    public void draw(Painter painter, float w, float h, TextureRegion portrait) {
        if (!open) {
            return;
        }
        float boxW = Math.min(w - 2 * MARGIN, 900);
        float x = w / 2 - boxW / 2;
        float y = MARGIN;
        lastBox = new float[] {x, y, boxW, BOX_H};

        // Khung ngoài vàng, lớp trong tối, một đường viền mờ phía trong cho cảm giác khung dày.
        painter.fill(x - 3, y - 3, boxW + 6, BOX_H + 6, GOLD);
        painter.fill(x, y, boxW, BOX_H, PANEL);
        painter.fill(x + 6, y + 6, boxW - 12, BOX_H - 12, INNER);
        painter.fill(x + 6, y + 6, boxW - 12, 1, GOLD_DIM);
        painter.fill(x + 6, y + BOX_H - 7, boxW - 12, 1, GOLD_DIM);

        // Khung chân dung.
        float px = x + PAD;
        float py = y + (BOX_H - PORTRAIT) / 2;
        painter.fill(px - 2, py - 2, PORTRAIT + 4, PORTRAIT + 4, GOLD_DIM);
        painter.fill(px, py, PORTRAIT, PORTRAIT, PORTRAIT_BG);
        if (portrait != null) {
            painter.batch.begin();
            painter.batch.draw(portrait, px + 10, py + 10, PORTRAIT - 20, PORTRAIT - 20);
            painter.batch.end();
        }

        // Thẻ tên gắn trên mép trên khung thoại.
        float plateX = x + PAD * 2 + PORTRAIT;
        float plateY = y + BOX_H - PLATE_H / 2 - 2;
        painter.fill(plateX - 2, plateY - 2, PLATE_W + 4, PLATE_H + 4, GOLD);
        painter.fill(plateX, plateY, PLATE_W, PLATE_H, new Color(0.16f, 0.12f, 0.05f, 1f));

        float textX = plateX;
        float textW = boxW - (textX - x) - PAD * 2;
        painter.beginText();
        painter.centered(painter.normal, speaker, plateX, plateY + PLATE_H / 2 + 8, PLATE_W, GOLD);
        painter.wrapped(painter.normal, lines.get(index), textX, y + BOX_H - PLATE_H - 26, textW, Color.WHITE);
        painter.endText();

        // Thanh dưới: tiến độ bên trái, gợi ý phím bên phải, và một ô nhấp nháy báo "bấm để tiếp".
        painter.fill(textX, y + 40, textW, 1, GOLD_DIM);
        painter.beginText();
        painter.text(painter.small, (index + 1) + " / " + lines.size(), textX, y + 26, textW, Align.left, MUTED);
        String hint = index + 1 < lines.size() ? "Enter / bấm chuột để tiếp  ·  Esc đóng"
                : "Enter / bấm chuột để đóng";
        painter.text(painter.small, hint, textX, y + 26, textW - 26, Align.right, MUTED);
        painter.endText();
        if ((System.currentTimeMillis() / 400) % 2 == 0) {
            painter.fill(x + boxW - PAD - 10, y + 22, 10, 10, GOLD);
        }
        closeButton.draw(painter, lastBox);
    }
}
