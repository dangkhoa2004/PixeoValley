package com.pixeovalley.client.ui.hud;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.pixeovalley.client.ui.Painter;

/**
 * HUD chiến đấu, hiện khi hero đứng ngoài vùng hòa bình: tên vùng ở trên; nút bật/tắt tự động (ảnh
 * auto_attack_enable / auto_attack_disable); ô đánh thường và sáu ô kỹ năng. Mỗi ô kỹ năng chỉ hiện tên;
 * kỹ năng chưa học thì mờ, đang hồi chiêu thì có lớp tối phủ từ trên xuống.
 */
public final class ZoneHud {

    private static final int SKILL_SLOTS = 6;
    private static final float SLOT = 56;
    private static final float SLOT_GAP = 8;
    private static final float MARGIN = 16;
    /** Cạnh ô vuông của nút tự động; cả hai ảnh được vẽ vừa trong ô này. */
    private static final float AUTO_SIZE = 48;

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

    /** Nút bật/tắt tự động đánh, canh giữa phía trên ô đánh thường. */
    public static float[] autoToggleRect(float w, float h) {
        float[] attack = attackSlotRect(w, h);
        return new float[] {attack[0] + SLOT / 2 - AUTO_SIZE / 2, MARGIN + SLOT + 6, AUTO_SIZE, AUTO_SIZE};
    }

    /**
     * @param title         tên vùng hiển thị ở trên cùng
     * @param attackCd      tỉ lệ hồi chiêu còn lại của đánh thường, trong [0, 1]
     * @param skillNames    tên sáu kỹ năng
     * @param skillCd       tỉ lệ hồi chiêu còn lại của sáu kỹ năng, trong [0, 1]
     * @param skillLearned  kỹ năng đã học (cấp lớn hơn 0) hay chưa
     * @param autoOn        đang tự động đánh hay không; chọn ảnh bật hoặc tắt
     * @param autoOnImage   ảnh nút khi bật (assets/ui/auto_attack_enable.png)
     * @param autoOffImage  ảnh nút khi tắt (assets/ui/auto_attack_disable.png)
     * @param slotFrame     khung ô (assets/ui/skill_box.png), có thể null
     */
    public static void draw(Painter painter, float w, float h, String title, float attackCd, String[] skillNames,
                            float[] skillCd, boolean[] skillLearned, boolean autoOn, TextureRegion autoOnImage,
                            TextureRegion autoOffImage, TextureRegion slotFrame) {
        painter.beginText();
        painter.centered(painter.normal, title, 0, h - 44, w, Color.GOLD);
        painter.endText();

        // Nút tự động: ảnh có sẵn, giữ nét pixel nhờ bộ lọc nearest của tài nguyên.
        float[] auto = autoToggleRect(w, h);
        TextureRegion icon = autoOn ? autoOnImage : autoOffImage;
        if (icon != null) {
            painter.batch.begin();
            painter.batch.draw(icon, auto[0], auto[1], auto[2], auto[3]);
            painter.batch.end();
        }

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
