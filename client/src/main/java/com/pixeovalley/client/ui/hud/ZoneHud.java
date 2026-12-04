package com.pixeovalley.client.ui.hud;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Align;
import com.pixeovalley.client.ui.Painter;

/**
 * HUD chiến đấu, hiện khi hero đứng ngoài vùng hòa bình: tên vùng ở trên; bình HP và MP; nút bật/tắt tự động;
 * ô đánh thường và sáu ô kỹ năng. Mỗi ô kỹ năng chỉ hiện tên; kỹ năng chưa học thì mờ, đang hồi chiêu thì có lớp
 * tối phủ từ trên xuống.
 */
public final class ZoneHud {

    private static final int SKILL_SLOTS = 6;
    private static final float SLOT = 56;
    private static final float SLOT_GAP = 8;
    private static final float BAR_W = 240;
    private static final float BAR_H = 16;
    private static final float MARGIN = 16;
    private static final float AUTO_W = 150;
    private static final float AUTO_H = 22;

    private ZoneHud() {
    }

    /** Hình chữ nhật {x, y, w, h} của ô đánh thường, dùng để nhận chuột. */
    public static float[] attackSlotRect(float w, float h) {
        float total = (SKILL_SLOTS + 1) * SLOT + SKILL_SLOTS * SLOT_GAP;
        float x = w / 2 - total / 2;
        return new float[] {x, MARGIN, SLOT, SLOT};
    }

    /** Hình chữ nhật của ô kỹ năng {@code index} (0-5). */
    public static float[] skillSlotRect(float w, float h, int index) {
        float[] attack = attackSlotRect(w, h);
        float x = attack[0] + SLOT + SLOT_GAP * 2 + index * (SLOT + SLOT_GAP);
        return new float[] {x, MARGIN, SLOT, SLOT};
    }

    /** Nút bật/tắt tự động đánh, nằm ngay phía trên ô đánh thường. */
    public static float[] autoToggleRect(float w, float h) {
        float[] attack = attackSlotRect(w, h);
        return new float[] {attack[0], MARGIN + SLOT + 6, AUTO_W, AUTO_H};
    }

    /**
     * @param title         tên vùng hiển thị ở trên cùng
     * @param attackCd      tỉ lệ hồi chiêu còn lại của đánh thường, trong [0, 1]
     * @param skillNames    tên sáu kỹ năng
     * @param skillCd       tỉ lệ hồi chiêu còn lại của sáu kỹ năng, trong [0, 1]
     * @param skillLearned  kỹ năng đã học (cấp lớn hơn 0) hay chưa
     * @param slotFrame     khung ô (assets/ui/skill_box.png), có thể null
     */
    public static void draw(Painter painter, float w, float h, String title, double hp, double maxHp, double mp,
                     double maxMp, float attackCd, String[] skillNames, float[] skillCd, boolean[] skillLearned,
                     boolean autoOn, TextureRegion slotFrame) {
        painter.beginText();
        painter.centered(painter.normal, title, 0, h - 44, w, Color.GOLD);
        painter.endText();

        // Bình máu và bình mana ở góc dưới trái.
        float barX = MARGIN;
        float hpY = MARGIN + 92;
        float mpY = MARGIN + 66;
        drawBar(painter, barX, hpY, (float) (hp / Math.max(1, maxHp)), new Color(0.8f, 0.15f, 0.15f, 1f), "HP",
                hp, maxHp);
        drawBar(painter, barX, mpY, (float) (mp / Math.max(1, maxMp)), new Color(0.2f, 0.45f, 0.95f, 1f), "MP",
                mp, maxMp);

        // Nút tự động.
        float[] auto = autoToggleRect(w, h);
        painter.fill(auto[0], auto[1], auto[2], auto[3], autoOn ? new Color(0.15f, 0.4f, 0.2f, 0.9f)
                : new Color(0.25f, 0.12f, 0.12f, 0.9f));
        painter.beginText();
        painter.centered(painter.small, autoOn ? "Tự động: BẬT" : "Tự động: TẮT", auto[0], auto[1] + 6, auto[2],
                Color.WHITE);
        painter.endText();

        // Ô đánh thường rồi sáu ô kỹ năng (chỉ tên).
        float[] attack = attackSlotRect(w, h);
        drawSlot(painter, attack[0], MARGIN, slotFrame, "Đánh", true);
        overlay(painter, attack[0], MARGIN, attackCd);
        for (int i = 0; i < SKILL_SLOTS; i++) {
            float[] r = skillSlotRect(w, h, i);
            drawSlot(painter, r[0], MARGIN, slotFrame, skillNames[i], skillLearned[i]);
            overlay(painter, r[0], MARGIN, skillCd[i]);
        }
    }

    /** Lớp đen phủ từ đỉnh xuống theo tỉ lệ hồi chiêu còn lại. */
    private static void overlay(Painter painter, float x, float y, float ratio) {
        if (ratio > 0f) {
            float height = SLOT * Math.min(1f, ratio);
            painter.fill(x, y + SLOT - height, SLOT, height, new Color(0f, 0f, 0f, 0.6f));
        }
    }

    private static void drawBar(Painter painter, float x, float y, float ratio, Color color, String label,
                                double value, double max) {
        painter.fill(x - 2, y - 2, BAR_W + 4, BAR_H + 4, new Color(0f, 0f, 0f, 0.7f));
        painter.fill(x, y, BAR_W * Math.max(0f, Math.min(1f, ratio)), BAR_H, color);
        painter.beginText();
        painter.text(painter.small, label + "  " + Math.round(value) + " / " + Math.round(max), x + 6, y + BAR_H - 2,
                BAR_W - 12, Align.left, Color.WHITE);
        painter.endText();
    }

    /** Một ô: khung tối, ảnh khung (nếu có), rồi tên ở giữa. Ô chưa học dùng màu xám. */
    private static void drawSlot(Painter painter, float x, float y, TextureRegion frame, String label,
                                 boolean active) {
        painter.fill(x, y, SLOT, SLOT, new Color(0.08f, 0.07f, 0.1f, 0.85f));
        if (frame != null) {
            painter.batch.begin();
            painter.batch.setColor(active ? Color.WHITE : new Color(0.45f, 0.45f, 0.5f, 1f));
            painter.batch.draw(frame, x, y, SLOT, SLOT);
            painter.batch.setColor(Color.WHITE);
            painter.batch.end();
        }
        painter.beginText();
        painter.wrappedCentered(painter.small, label, x + 3, y + SLOT / 2 + 14, SLOT - 6,
                active ? Color.GOLD : new Color(0.5f, 0.5f, 0.55f, 1f));
        painter.endText();
    }
}
