package com.pixeovalley.client.ui.panel;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Align;
import com.pixeovalley.core.sim.NpcDef;
import java.util.List;
import com.pixeovalley.client.input.Controls;
import com.pixeovalley.client.ui.Painter;
import com.pixeovalley.client.ui.widget.CloseButton;

/**
 * Thẻ thông tin NPC mở từ bản đồ toàn màn hình: tên, vai trò (phụ trách gì), tọa độ và các nhiệm vụ NPC giao.
 * Bấm nút đóng hoặc ESC để đóng.
 */
public final class NpcInfoPanel {

    private static final float PANEL_W = 460;
    private static final float PANEL_H = 300;
    private static final float PAD = 24;

    private static final Color GOLD_BORDER = new Color(1f, 0.85f, 0.3f, 1f);
    private static final Color PANEL_FILL = new Color(0.06f, 0.05f, 0.08f, 0.97f);
    private static final Color MUTED = new Color(0.7f, 0.7f, 0.75f, 1f);

    private final CloseButton closeButton;
    private boolean open;
    private String name = "";
    private String role = "";
    private String coords = "";
    private List<String> quests = List.of();

    public NpcInfoPanel(TextureRegion closeIcon) {
        this.closeButton = new CloseButton(closeIcon);
    }

    public boolean isOpen() {
        return open;
    }

    /** Mở thẻ của một NPC; {@code coords} là chuỗi tọa độ đã định dạng, {@code quests} là tên các nhiệm vụ NPC giao. */
    public void show(NpcDef npc, String coords, List<String> quests) {
        this.name = npc.name();
        this.role = npc.role() == null ? "" : npc.role();
        this.coords = coords;
        this.quests = List.copyOf(quests);
        open = true;
    }

    public void close() {
        open = false;
    }

    /** Đóng khi bấm nút đóng, bấm ra ngoài thẻ, hoặc nhấn ESC. */
    public void update(Controls c, float w, float h) {
        if (!open) {
            return;
        }
        if (c.cancel) {
            close();
            return;
        }
        if (!c.click) {
            return;
        }
        float mx = Controls.mouseX();
        float my = Controls.mouseY(h);
        float[] p = panelRect(w, h);
        if (CloseButton.hit(p, mx, my) || !inside(p, mx, my)) {
            close();
        }
    }

    public void draw(Painter painter, float w, float h) {
        if (!open) {
            return;
        }
        float[] p = panelRect(w, h);
        painter.fill(p[0] - 2, p[1] - 2, p[2] + 4, p[3] + 4, GOLD_BORDER);
        painter.fill(p[0], p[1], p[2], p[3], PANEL_FILL);
        closeButton.draw(painter, p);

        painter.beginText();
        painter.centered(painter.big, name, p[0], p[1] + p[3] - 46, p[2], Color.GOLD);
        painter.text(painter.small, "Tọa độ: " + coords, p[0] + PAD, p[1] + p[3] - 84, p[2] - 2 * PAD, Align.left,
                MUTED);
        painter.text(painter.normal, "Phụ trách", p[0] + PAD, p[1] + p[3] - 118, p[2] - 2 * PAD, Align.left,
                Color.GOLD);
        painter.wrapped(painter.normal, role.isEmpty() ? "Chưa có thông tin." : role, p[0] + PAD,
                p[1] + p[3] - 146, p[2] - 2 * PAD, Color.WHITE);
        float y = p[1] + 110;
        painter.text(painter.normal, "Nhiệm vụ đã giao", p[0] + PAD, y, p[2] - 2 * PAD, Align.left, Color.GOLD);
        y -= 24;
        if (quests.isEmpty()) {
            painter.text(painter.small, "Không có nhiệm vụ.", p[0] + PAD, y, p[2] - 2 * PAD, Align.left, MUTED);
        }
        for (int i = 0; i < quests.size() && i < 3; i++) {
            painter.text(painter.small, "- " + quests.get(i), p[0] + PAD, y, p[2] - 2 * PAD, Align.left,
                    Color.WHITE);
            y -= 20;
        }
        painter.endText();
    }

    private static float[] panelRect(float w, float h) {
        return new float[] {w / 2 - PANEL_W / 2, h / 2 - PANEL_H / 2, PANEL_W, PANEL_H};
    }

    private static boolean inside(float[] r, float mx, float my) {
        return mx >= r[0] && mx <= r[0] + r[2] && my >= r[1] && my <= r[1] + r[3];
    }
}
