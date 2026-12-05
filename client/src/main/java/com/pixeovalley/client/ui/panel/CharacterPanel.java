package com.pixeovalley.client.ui.panel;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Disposable;
import com.pixeovalley.core.sim.CharacterRules;
import com.pixeovalley.core.sim.Progression;
import com.pixeovalley.core.sim.WorldSkill;
import java.util.List;
import com.pixeovalley.client.asset.AnimatedSprite;
import com.pixeovalley.client.asset.GameAssets;
import com.pixeovalley.client.input.Controls;
import com.pixeovalley.client.ui.Painter;
import com.pixeovalley.client.ui.widget.CharacterIcons;
import com.pixeovalley.client.ui.widget.CloseButton;
import com.pixeovalley.client.ui.widget.PanelArt;
import com.pixeovalley.client.ui.widget.PixelIcon;

/**
 * Bảng Nhân vật, bố cục hồ sơ cố định hai cột. Cột trái (luôn hiện): chân dung, tên, cấp, điểm kỹ năng, thanh EXP
 * 10 khấc và chỉ số hero. Cột phải: thanh bốn tab (Kỹ năng, Tiềm năng, Cấp bậc, Nghề nghiệp) và nội dung từng tab.
 *
 * <p>Bảng không tự đổi tiến trình: {@link #update} trả về {@link Request} (học kỹ năng, cộng tiềm năng, chọn nghề),
 * người gọi quyết định áp dụng. Thuộc tính tiềm năng và nghề nghiệp lấy từ {@link CharacterRules} (character.json).
 */
public final class CharacterPanel implements Disposable {

    /** Các tab, theo thứ tự hiển thị; thứ tự này cũng là thứ tự icon trong {@link CharacterIcons}. */
    public enum Tab {
        SKILLS("Kỹ năng"), POTENTIAL("Tiềm năng"), LEVEL("Cấp bậc"), CLASS("Nghề nghiệp");

        public final String label;

        Tab(String label) {
            this.label = label;
        }
    }

    /** Yêu cầu người chơi gửi từ bảng: học kỹ năng, cộng một điểm tiềm năng, hoặc chọn nghề. */
    public record Request(Kind kind, String id) {
        public enum Kind { SKILL, POTENTIAL, PROFESSION }
    }

    // Kích thước theo pixel, gốc ở góc dưới-trái của bảng. "ty" là khoảng cách tính từ mép trên.
    private static final float PANEL_W = 640;
    private static final float PANEL_H = 580;
    private static final float PAD = 24;
    private static final float LEFT_W = 186;
    private static final float COL_GAP = 18;
    private static final float RIGHT_X = PAD + LEFT_W + COL_GAP;
    private static final float RIGHT_W = PANEL_W - RIGHT_X - PAD;
    /** Mép dưới của vùng nội dung (tính từ đáy bảng); phía dưới là dòng phím tắt. */
    private static final float CONTENT_BOTTOM = 60;

    private static final float PORTRAIT = 96;
    private static final float PORTRAIT_TOP = 72;
    private static final float AVATAR_GAP = 14;
    private static final float EXP_BAR_TOP = 300;
    private static final float STATS_TOP = 322;

    private static final float TAB_TOP = 72;
    private static final float TAB_H = 46;
    private static final float TAB_GAP = 6;
    private static final float TAB_UNDERLINE = 3;
    private static final float TAB_ICON = PixelIcon.SIZE;
    /** Vùng nội dung bên phải bắt đầu ngay dưới thanh tab. */
    private static final float CONTENT_TOP = 130;
    /** Khung cửa sổ vẽ nằm ngoài viền bảng, để nội dung không chạm vào góc trang trí. */
    private static final float FRAME_OUT = 28;
    /** Thanh 6 ô kỹ năng ở đầu tab Kỹ năng, cao theo tỉ lệ ảnh skill_slot_bar.png. */
    private static final float SKILL_BAR_H = RIGHT_W * PanelArt.BAR_ASPECT;
    private static final float BUTTON_W = 180;
    private static final float BUTTON_H = 36;
    private static final float BUTTON_BOTTOM = 48;

    private static final float CARD_H = 130;
    private static final float CARD_GAP = 14;
    private static final float CARD_ICON = 48;
    private static final float LOCK_SIZE = 32;

    private static final Color GOLD_BORDER = new Color(1f, 0.85f, 0.3f, 1f);
    private static final Color ROW_FILL = new Color(0.1f, 0.09f, 0.12f, 0.9f);
    private static final Color ROW_SELECTED = new Color(0.25f, 0.2f, 0.1f, 0.95f);
    private static final Color ROW_HOVER = new Color(0.16f, 0.13f, 0.08f, 0.9f);
    private static final Color MUTED = new Color(0.7f, 0.7f, 0.75f, 1f);
    private static final Color DIM = new Color(0.5f, 0.5f, 0.55f, 1f);
    private static final Color OK = new Color(0.6f, 1f, 0.65f, 1f);
    private static final Color NEXT = new Color(0.7f, 0.9f, 1f, 1f);
    private static final Color BAR_BG = new Color(0f, 0f, 0f, 0.7f);
    private static final Color BAR_FILL = new Color(0.6f, 0.4f, 0.95f, 1f);
    private static final Color SKILL_BAR = new Color(0.95f, 0.7f, 0.25f, 1f);
    private static final Color BAR_HIGHLIGHT = new Color(0.85f, 0.7f, 1f, 1f);
    private static final Color CARD_FILL = new Color(0.07f, 0.06f, 0.09f, 0.95f);
    private static final Color CARD_LOCKED_BORDER = new Color(0.22f, 0.22f, 0.25f, 1f);
    private static final Color SILHOUETTE_LOCKED = new Color(0.3f, 0.3f, 0.34f, 1f);
    private static final Color NOTIFY = new Color(1f, 0.35f, 0.25f, 1f);
    private static final Color BUTTON_FILL = new Color(0.12f, 0.1f, 0.06f, 0.95f);
    private static final Color DETAIL_FILL = new Color(0.09f, 0.08f, 0.11f, 0.9f);

    private final CloseButton closeButton;
    private final CharacterIcons icons;
    private final PanelArt art;
    private boolean open;
    private Tab tab = Tab.SKILLS;
    private int selected;
    private String notice = "";

    public CharacterPanel(GameAssets assets, TextureRegion closeIcon) {
        this.closeButton = new CloseButton(closeIcon);
        this.icons = new CharacterIcons(assets);
        this.art = new PanelArt(assets);
    }

    public boolean isOpen() {
        return open;
    }

    public void open() {
        open = true;
        notice = "";
    }

    void close() {
        open = false;
    }

    /**
     * Xử lý input khi bảng mở. Trả về yêu cầu của người chơi, hoặc null. Lên/xuống chọn dòng trong tab;
     * trái/phải hoặc Tab đổi tab; Enter thực hiện dòng đang chọn.
     */
    public Request update(Controls c, float w, float h, Progression progression, List<WorldSkill> skills,
                          CharacterRules rules) {
        if (!open) {
            return null;
        }
        if (c.cancel) {
            close();
            return null;
        }
        if (c.left) {
            switchTab(-1);
        }
        if (c.right || c.tab) {
            switchTab(1);
        }
        int rows = switch (tab) {
            case SKILLS -> skills.size();
            case POTENTIAL -> rules.attributes().size();
            case CLASS -> rules.professions().size();
            case LEVEL -> 0;
        };
        if (rows > 0 && !c.click) {
            if (c.up) {
                selected = Math.max(0, selected - 1);
                notice = "";
            }
            if (c.down) {
                selected = Math.min(rows - 1, selected + 1);
                notice = "";
            }
        }
        if (!c.click) {
            return c.confirm && rows > 0 ? requestSelected(progression, skills, rules) : null;
        }
        float mx = Controls.mouseX();
        float my = Controls.mouseY(h);
        float[] p = panelRect(w, h);
        if (CloseButton.hit(p, mx, my)) {
            close();
            return null;
        }
        for (int i = 0; i < Tab.values().length; i++) {
            if (inside(tabRect(w, h, i), mx, my)) {
                tab = Tab.values()[i];
                selected = 0;
                notice = "";
                return null;
            }
        }
        switch (tab) {
            case SKILLS -> {
                int index = skillAt(w, h, mx, my, skills.size());
                if (index >= 0) {
                    selected = index;
                    notice = "";
                    return null;
                }
                if (inside(buttonRect(w, h), mx, my)) {
                    return requestSelected(progression, skills, rules);
                }
            }
            case POTENTIAL -> {
                for (int i = 0; i < rules.attributes().size(); i++) {
                    if (inside(potentialRowRect(p, i), mx, my)) {
                        selected = i;
                        notice = "";
                        return inside(plusRect(p, i), mx, my) ? requestSelected(progression, skills, rules) : null;
                    }
                }
            }
            case CLASS -> {
                for (int i = 0; i < Math.min(4, rules.professions().size()); i++) {
                    if (inside(classCardRect(p, i), mx, my)) {
                        selected = i;
                        return requestSelected(progression, skills, rules);
                    }
                }
            }
            case LEVEL -> {
            }
        }
        if (!inside(p, mx, my)) {
            close();
        }
        return null;
    }

    /** Hiện thông báo ngắn ở chân bảng (ví dụ kết quả cộng điểm hoặc chọn nghề). */
    public void showNotice(String text) {
        notice = text;
    }

    private void switchTab(int step) {
        Tab[] all = Tab.values();
        tab = all[Math.floorMod(tab.ordinal() + step, all.length)];
        selected = 0;
        notice = "";
    }

    /** Yêu cầu cho dòng đang chọn của tab hiện tại; kỹ năng chưa đủ điều kiện thì chỉ báo lý do. */
    private Request requestSelected(Progression progression, List<WorldSkill> skills, CharacterRules rules) {
        return switch (tab) {
            case SKILLS -> {
                String id = request(progression, skills);
                yield id == null ? null : new Request(Request.Kind.SKILL, id);
            }
            case POTENTIAL -> selected < rules.attributes().size()
                    ? new Request(Request.Kind.POTENTIAL, rules.attributes().get(selected).id()) : null;
            case CLASS -> selected < rules.professions().size()
                    ? new Request(Request.Kind.PROFESSION, rules.professions().get(selected).id()) : null;
            case LEVEL -> null;
        };
    }

    private String request(Progression progression, List<WorldSkill> skills) {
        WorldSkill skill = skills.get(selected);
        if (progression.canLearn(skill.id(), skill.maxLevel())) {
            notice = "";
            return skill.id();
        }
        if (progression.skillLevel(skill.id()) >= skill.maxLevel()) {
            notice = skill.name() + " đã đạt cấp tối đa.";
        } else {
            notice = "Cần " + progression.learnCost(skill.id()) + " điểm kỹ năng (đang có "
                    + progression.skillPoints() + "). Lên cấp để nhận thêm.";
        }
        return null;
    }

    /**
     * Vẽ bảng. {@code statLines} là các dòng chỉ số hero hiện có, hiện ở cột trái. {@code portrait} là sprite nhân vật
     * để vẽ chân dung (có thể null); chân dung chạy animation Idle.
     */
    public void draw(Painter painter, float w, float h, String heroName, AnimatedSprite portrait, Progression progression,
              List<WorldSkill> skills, int expPerLevel, List<String> statLines, CharacterRules rules) {
        if (!open) {
            return;
        }
        float[] p = panelRect(w, h);
        painter.beginText();
        art.drawFrame(painter.batch, p[0] - FRAME_OUT, p[1] - FRAME_OUT, p[2] + 2 * FRAME_OUT, p[3] + 2 * FRAME_OUT);
        painter.endText();
        closeButton.draw(painter, p);

        drawTitle(painter, p);
        drawLeftColumn(painter, p, heroName, portrait, progression, expPerLevel, statLines);
        drawTabs(painter, w, h, progression, rules);
        switch (tab) {
            case SKILLS -> drawSkills(painter, h, p, progression, skills);
            case POTENTIAL -> drawPotential(painter, p, progression, rules);
            case LEVEL -> drawLevel(painter, p, progression, expPerLevel, skills, rules);
            case CLASS -> drawClasses(painter, p, progression, rules);
        }

        painter.beginText();
        String footer = !notice.isEmpty() ? notice
                : switch (tab) {
                    case SKILLS -> "W/S hoặc Mũi tên: chọn · A/D hoặc Tab: đổi tab · Enter: học · Esc: đóng";
                    case POTENTIAL -> "W/S: chọn · Enter hoặc [+]: cộng điểm · A/D hoặc Tab: đổi tab · Esc: đóng";
                    case CLASS -> "W/S: chọn · Enter hoặc bấm thẻ: theo nghề · A/D hoặc Tab: đổi tab · Esc: đóng";
                    case LEVEL -> "A/D hoặc Tab: đổi tab · Esc: đóng";
                };
        painter.wrappedCentered(painter.small, footer, p[0] + 16, p[1] + 16, p[2] - 32,
                notice.isEmpty() ? MUTED : new Color(1f, 0.85f, 0.4f, 1f));
        painter.endText();
    }

    private void drawTitle(Painter painter, float[] p) {
        painter.beginText();
        painter.centered(painter.big, "NHÂN VẬT", p[0], ty(p, 40), p[2], Color.GOLD);
        painter.endText();
    }

    /** Cột trái: chân dung, tên, cấp, điểm kỹ năng, thanh EXP 10 khấc và danh sách chỉ số. */
    private void drawLeftColumn(Painter painter, float[] p, String heroName, AnimatedSprite portrait,
                                Progression progression, int expPerLevel, List<String> statLines) {
        float x = p[0] + PAD;
        painter.fill(x - 6, p[1] + CONTENT_BOTTOM, LEFT_W + 12, ty(p, 66) - (p[1] + CONTENT_BOTTOM), ROW_FILL);
        drawPortrait(painter, x + (LEFT_W - PORTRAIT) / 2, ty(p, PORTRAIT_TOP + PORTRAIT), portrait);

        long need = progression.expToNext(expPerLevel);
        painter.beginText();
        painter.centered(painter.normal, heroName, x, ty(p, 186), LEFT_W, Color.WHITE);
        painter.centered(painter.normal, "Cấp " + progression.level(), x, ty(p, 210), LEFT_W, MUTED);
        painter.centered(painter.small, "Điểm kỹ năng: " + progression.skillPoints(), x, ty(p, 232), LEFT_W,
                pointsColor(progression.skillPoints()));
        painter.centered(painter.small, "EXP " + progression.exp() + " / " + need, x, ty(p, 262), LEFT_W, Color.WHITE);
        painter.endText();

        drawExpBar(painter, x, ty(p, EXP_BAR_TOP), LEFT_W, progression.exp(), need);

        painter.beginText();
        painter.text(painter.normal, "CHỈ SỐ", x, ty(p, STATS_TOP), LEFT_W, Align.left, Color.GOLD);
        for (int i = 0; i < statLines.size(); i++) {
            painter.text(painter.small, statLines.get(i), x + 4, ty(p, STATS_TOP + 24 + i * 24), LEFT_W - 8,
                    Align.left, new Color(0.88f, 0.88f, 0.92f, 1f));
        }
        painter.endText();
    }

    /** Thanh EXP chia 10 khấc, mép trên phần đã đầy có viền sáng 1px. {@code y} là mép dưới của thanh. */
    private void drawExpBar(Painter painter, float x, float y, float width, long exp, long need) {
        float ratio = (float) exp / Math.max(1, need);
        float fillW = width * Math.min(1f, ratio);
        painter.fill(x - 2, y - 2, width + 4, 22, BAR_BG);
        painter.fill(x, y, fillW, 18, BAR_FILL);
        painter.fill(x, y + 17, fillW, 1, BAR_HIGHLIGHT);
        for (int i = 1; i < 10; i++) {
            painter.fill(x + width * i / 10f - 1, y, 2, 18, BAR_BG);
        }
    }

    /** Khung chân dung: viền vàng, lòng tối, sprite Idle co vừa khung và đứng giữa. */
    private void drawPortrait(Painter painter, float x, float y, AnimatedSprite portrait) {
        painter.fill(x - 2, y - 2, PORTRAIT + 4, PORTRAIT + 4, GOLD_BORDER);
        painter.fill(x, y, PORTRAIT, PORTRAIT, new Color(0.03f, 0.03f, 0.05f, 1f));
        if (portrait == null) {
            return;
        }
        TextureRegion frame = portrait.animation("Idle").getKeyFrame(elapsed(), true);
        float inner = PORTRAIT - 12;
        float scale = Math.min(inner / portrait.frameWidth(), inner / portrait.frameHeight());
        float dw = portrait.frameWidth() * scale;
        float dh = portrait.frameHeight() * scale;
        painter.beginText();
        painter.batch.setColor(Color.WHITE);
        painter.batch.draw(frame, x + (PORTRAIT - dw) / 2, y + (PORTRAIT - dh) / 2, dw, dh);
        painter.endText();
    }

    /** Thanh bốn tab ở cột phải: icon 16x16 phía trên, tên tab bên dưới, vạch vàng dưới tab đang chọn. */
    private void drawTabs(Painter painter, float w, float h, Progression progression, CharacterRules rules) {
        Tab[] all = Tab.values();
        painter.beginText();
        for (int i = 0; i < all.length; i++) {
            float[] r = tabRect(w, h, i);
            art.drawTab(painter.batch, r[0], r[1], r[2], r[3], all[i] == tab);
        }
        painter.endText();
        // Chấm thông báo: còn điểm kỹ năng chưa dùng thì nhấp nháy ở góc tab Kỹ năng.
        float alpha = 0.55f + 0.45f * pulse();
        Color dot = new Color(NOTIFY.r, NOTIFY.g, NOTIFY.b, alpha);
        if (progression.skillPoints() > 0) {
            float[] r = tabRect(w, h, Tab.SKILLS.ordinal());
            painter.fill(r[0] + r[2] - 11, r[1] + r[3] - 11, 7, 7, dot);
        }
        if (rules.freePoints(progression) > 0) {
            float[] r = tabRect(w, h, Tab.POTENTIAL.ordinal());
            painter.fill(r[0] + r[2] - 11, r[1] + r[3] - 11, 7, 7, dot);
        }

        painter.beginText();
        for (int i = 0; i < all.length; i++) {
            float[] r = tabRect(w, h, i);
            boolean active = all[i] == tab;
            icons.tab(i).draw(painter, r[0] + (r[2] - TAB_ICON) / 2, r[1] + r[3] - 6 - TAB_ICON, TAB_ICON,
                    active ? Color.WHITE : MUTED);
            float centerY = r[1] + TAB_UNDERLINE + 12;
            painter.text(painter.small, all[i].label, r[0], painter.capTop(painter.small, centerY), r[2],
                    Align.center, active ? Color.GOLD : Color.WHITE);
        }
        painter.endText();
    }

    /** Tab Kỹ năng: lưới danh sách hai cột, phía dưới là chi tiết kỹ năng đang chọn. */
    private void drawSkills(Painter painter, float h, float[] p, Progression progression, List<WorldSkill> skills) {
        int hovered = skillAt(p, Controls.mouseX(), Controls.mouseY(h), skills.size());
        float[] bar = skillBarRect(p);
        painter.beginText();
        art.drawSkillBar(painter.batch, bar[0], bar[1], bar[2]);
        painter.endText();

        for (int i = 0; i < skills.size(); i++) {
            WorldSkill skill = skills.get(i);
            float[] r = skillRect(p, i);
            int level = progression.skillLevel(skill.id());
            if (i == hovered) {
                painter.fill(r[0], r[1], r[2], r[3], ROW_HOVER);
            }
            // Mức học của kỹ năng: vạch mảnh dưới ô, đầy dần theo cấp.
            painter.fill(r[0] + 6, r[1] + 5, r[2] - 12, 3, BAR_BG);
            painter.fill(r[0] + 6, r[1] + 5, (r[2] - 12) * level / Math.max(1, skill.maxLevel()), 3, SKILL_BAR);
            if (i == selected) {
                painter.frame(r[0], r[1], r[2], r[3], 2, GOLD_BORDER);
            }
        }
        painter.beginText();
        for (int i = 0; i < skills.size(); i++) {
            WorldSkill skill = skills.get(i);
            float[] r = skillRect(p, i);
            int level = progression.skillLevel(skill.id());
            painter.wrappedCentered(painter.small, skill.name(), r[0] + 3, r[1] + r[3] - 6, r[2] - 6,
                    level > 0 ? Color.WHITE : DIM);
        }
        painter.endText();
        drawDetail(painter, p, progression, skills.get(selected), detailTop(skills.size()));
    }

    /** Chi tiết kỹ năng: tên, trạng thái, mô tả, bảng cấp (cửa sổ 4 cấp quanh cấp hiện tại) và nút học. */
    private void drawDetail(Painter painter, float[] p, Progression progression, WorldSkill skill, float d) {
        float x = p[0] + RIGHT_X;
        int level = progression.skillLevel(skill.id());
        boolean canLearn = progression.canLearn(skill.id(), skill.maxLevel());
        boolean maxed = level >= skill.maxLevel();

        painter.fill(x - 8, p[1] + CONTENT_BOTTOM, RIGHT_W + 16, ty(p, d - 6) - (p[1] + CONTENT_BOTTOM), DETAIL_FILL);

        painter.beginText();
        painter.text(painter.big, skill.name(), x, ty(p, d + 8), RIGHT_W, Align.left, Color.GOLD);
        String status = level == 0 ? "Chưa học" : "Đang ở cấp " + level + " / " + skill.maxLevel();
        painter.text(painter.small, status, x, ty(p, d + 52), RIGHT_W, Align.left, level == 0 ? MUTED : OK);
        painter.wrapped(painter.small, skill.description(), x, ty(p, d + 72), RIGHT_W,
                new Color(0.85f, 0.85f, 0.9f, 1f));
        painter.text(painter.small, String.format("Chi phí: %.0f MP   ·   Hồi chiêu hiện tại: %.1f giây",
                skill.manaCost(), skill.cooldownAt(Math.max(1, level))), x, ty(p, d + 118), RIGHT_W, Align.left,
                Color.WHITE);

        float headY = ty(p, d + 146);
        painter.text(painter.small, "Cấp", x, headY, 60, Align.left, MUTED);
        painter.text(painter.small, "Hiệu ứng", x + 70, headY, 130, Align.left, MUTED);
        painter.text(painter.small, "Hồi chiêu", x + RIGHT_W - 110, headY, 110, Align.right, MUTED);
        // Cửa sổ 4 cấp bắt đầu từ cấp hiện tại, để kỹ năng cấp 100 không tràn bảng.
        int first = Math.max(1, Math.min(Math.max(level, 1), skill.maxLevel() - 3));
        int shown = Math.min(4, skill.maxLevel());
        for (int i = 0; i < shown; i++) {
            int lv = first + i;
            float rowY = ty(p, d + 166 + i * 20);
            Color color = lv <= level ? OK : lv == level + 1 ? NEXT : DIM;
            String mark = lv <= level ? "* " : lv == level + 1 ? "> " : "";
            painter.text(painter.small, mark + lv, x, rowY, 60, Align.left, color);
            painter.text(painter.small, String.format("x%.2f", skill.powerAt(lv)), x + 70, rowY, 130, Align.left,
                    color);
            painter.text(painter.small, String.format("%.1f giây", skill.cooldownAt(lv)), x + RIGHT_W - 110, rowY, 110,
                    Align.right, color);
        }
        String hint = maxed ? "Đã đạt cấp tối đa."
                : "Nâng lên cấp " + (level + 1) + " tốn " + progression.learnCost(skill.id()) + " điểm (đang có "
                + progression.skillPoints() + ").";
        painter.wrapped(painter.small, hint, x, ty(p, 500), RIGHT_W - BUTTON_W - 16, MUTED);
        painter.endText();

        float[] b = buttonRect(p[0], p[1], p[2], p[3]);
        painter.fill(b[0] - 2, b[1] - 2, b[2] + 4, b[3] + 4, canLearn ? GOLD_BORDER : new Color(0.25f, 0.25f, 0.27f, 1f));
        painter.fill(b[0], b[1], b[2], b[3], BUTTON_FILL);
        painter.beginText();
        String label = maxed ? "ĐÃ MAX" : level == 0 ? "HỌC" : "NÂNG CẤP";
        painter.text(painter.normal, label, b[0], painter.capTop(painter.normal, b[1] + b[3] / 2), b[2], Align.center,
                canLearn ? Color.GOLD : DIM);
        painter.endText();
    }

    /** Tab Tiềm năng: điểm còn lại, mỗi thuộc tính một dòng (điểm đã cộng, mô tả) và nút [+] khi còn điểm. */
    private void drawPotential(Painter painter, float[] p, Progression progression, CharacterRules rules) {
        float x = p[0] + RIGHT_X;
        int free = rules.freePoints(progression);
        painter.beginText();
        painter.text(painter.big, "TIỀM NĂNG", x, ty(p, CONTENT_TOP + 8), RIGHT_W, Align.left, Color.GOLD);
        painter.text(painter.normal, "Điểm tiềm năng: " + free + "  ·  mỗi cấp nhận " + rules.pointsPerLevel() + " điểm",
                x, ty(p, CONTENT_TOP + 48), RIGHT_W, Align.left, free > 0 ? Color.GOLD : Color.WHITE);
        painter.endText();

        for (int i = 0; i < rules.attributes().size(); i++) {
            CharacterRules.Attribute a = rules.attributes().get(i);
            float[] row = potentialRowRect(p, i);
            float[] plus = plusRect(p, i);
            painter.fill(row[0], row[1], row[2], row[3], i == selected ? ROW_SELECTED : ROW_FILL);
            painter.fill(plus[0] - 2, plus[1] - 2, plus[2] + 4, plus[3] + 4, free > 0 ? GOLD_BORDER : CARD_LOCKED_BORDER);
            painter.fill(plus[0], plus[1], plus[2], plus[3], BUTTON_FILL);
            painter.beginText();
            painter.text(painter.normal, a.name() + "  " + progression.potential(a.id()), row[0] + 12,
                    row[1] + row[3] - 8, row[2] - 70, Align.left, Color.WHITE);
            painter.text(painter.small, a.description(), row[0] + 12, row[1] + row[3] - 32, row[2] - 70,
                    Align.left, MUTED);
            painter.text(painter.normal, "+", plus[0], painter.capTop(painter.normal, plus[1] + plus[3] / 2) + 4,
                    plus[2], Align.center, free > 0 ? Color.GOLD : DIM);
            painter.endText();
        }
    }

    /** Dòng thuộc tính tiềm năng thứ {@code index}. */
    static float[] potentialRowRect(float[] p, int index) {
        float top = CONTENT_TOP + 80 + index * 60;
        return new float[] {p[0] + RIGHT_X, ty(p, top + 52), RIGHT_W, 52};
    }

    /** Nút [+] của dòng thuộc tính thứ {@code index}. */
    static float[] plusRect(float[] p, int index) {
        float[] row = potentialRowRect(p, index);
        return new float[] {row[0] + row[2] - 44, row[1] + 11, 30, 30};
    }

    /** Tab Cấp bậc: tiến trình cấp, EXP và các mốc nghề nghiệp đã mở hoặc còn khóa. */
    private void drawLevel(Painter painter, float[] p, Progression progression, int expPerLevel,
                           List<WorldSkill> skills, CharacterRules rules) {
        float x = p[0] + RIGHT_X;
        painter.beginText();
        painter.text(painter.big, "CẤP BẬC", x, ty(p, CONTENT_TOP + 8), RIGHT_W, Align.left, Color.GOLD);
        float y = CONTENT_TOP + 48;
        String[] lines = {
                "Cấp hiện tại: " + progression.level(),
                "EXP: " + progression.exp() + " / " + progression.expToNext(expPerLevel) + " để lên cấp",
                "Mỗi cấp: 1 điểm kỹ năng, " + rules.pointsPerLevel() + " điểm tiềm năng",
                "Tổng điểm để học hết cây kỹ năng: " + totalSkillPoints(skills)};
        for (String line : lines) {
            painter.text(painter.normal, line, x, ty(p, y), RIGHT_W, Align.left, Color.WHITE);
            y += 28;
        }
        painter.text(painter.normal, "MỐC NGHỀ NGHIỆP", x, ty(p, 300), RIGHT_W, Align.left, Color.GOLD);
        painter.endText();

        for (int i = 0; i < rules.professions().size(); i++) {
            CharacterRules.Profession card = rules.professions().get(i);
            float rowTop = 330 + i * 40;
            float ry = ty(p, rowTop + 34);
            painter.fill(x, ry, RIGHT_W, 34, ROW_FILL);
            boolean unlocked = progression.level() >= card.unlockLevel();
            painter.beginText();
            painter.text(painter.normal, "Cấp " + card.unlockLevel() + " · " + card.name(), x + 12,
                    ty(p, rowTop + 8), RIGHT_W - 160, Align.left, unlocked ? Color.WHITE : DIM);
            String status = card.id().equals(progression.profession()) ? "Đang theo"
                    : unlocked ? "Đã đủ điều kiện" : "Còn " + (card.unlockLevel() - progression.level()) + " cấp";
            painter.text(painter.small, status, x + RIGHT_W - 150, ty(p, rowTop + 12), 138, Align.right,
                    unlocked ? OK : MUTED);
            painter.endText();
        }

        painter.beginText();
        painter.wrapped(painter.small, "Hạ quái ngoài thế giới để nhận EXP và lên cấp.", x, ty(p, 490), RIGHT_W,
                new Color(0.7f, 0.9f, 1f, 1f));
        painter.endText();
    }

    /**
     * Tab Nghề nghiệp: lưới thẻ 2x2, mỗi thẻ có bóng nghề, ổ khóa khi chưa đủ cấp, hiệu ứng của nghề và trạng thái.
     * Bấm thẻ (hoặc Enter) để theo nghề; đổi nghề tốn vàng.
     */
    private void drawClasses(Painter painter, float[] p, Progression progression, CharacterRules rules) {
        int level = progression.level();
        int count = Math.min(4, rules.professions().size());
        for (int i = 0; i < count; i++) {
            CharacterRules.Profession card = rules.professions().get(i);
            float[] r = classCardRect(p, i);
            float x = r[0];
            float y = r[1];
            float cardW = r[2];
            boolean unlocked = level >= card.unlockLevel();
            boolean active = card.id().equals(progression.profession());
            Color border = active ? OK : (i == selected ? GOLD_BORDER : (unlocked ? MUTED : CARD_LOCKED_BORDER));
            painter.fill(x - 2, y - 2, cardW + 4, CARD_H + 4, border);
            painter.fill(x, y, cardW, CARD_H, CARD_FILL);

            float iconX = x + 12;
            float iconY = y + CARD_H - 10 - CARD_ICON;
            painter.beginText();
            icons.silhouette(i).draw(painter, iconX, iconY, CARD_ICON, unlocked ? GOLD_BORDER : SILHOUETTE_LOCKED);
            if (!unlocked) {
                icons.lock().draw(painter, iconX + (CARD_ICON - LOCK_SIZE) / 2, iconY + (CARD_ICON - LOCK_SIZE) / 2,
                        LOCK_SIZE, Color.WHITE);
            }
            painter.text(painter.normal, card.name(), iconX + CARD_ICON + 10, y + CARD_H - 14,
                    cardW - CARD_ICON - 34, Align.left, unlocked ? Color.WHITE : DIM);
            String status = active ? "Đang theo nghề này"
                    : unlocked ? (progression.profession().isEmpty() ? "Bấm để theo nghề"
                    : "Đổi nghề: " + rules.professionChangeGold() + " vàng")
                    : "Mở khóa ở Cấp " + card.unlockLevel();
            painter.text(painter.small, status, iconX + CARD_ICON + 10, y + CARD_H - 40, cardW - CARD_ICON - 34,
                    Align.left, active ? OK : (unlocked ? NEXT : MUTED));
            painter.wrapped(painter.small, card.description(), x + 12, y + CARD_H - CARD_ICON - 22, cardW - 24,
                    unlocked ? Color.WHITE : DIM);
            painter.endText();
        }
    }

    /** Thẻ nghề thứ {@code index} trong lưới 2x2. */
    static float[] classCardRect(float[] p, int index) {
        float cardW = (RIGHT_W - CARD_GAP) / 2;
        int col = index % 2;
        int row = index / 2;
        float x = p[0] + RIGHT_X + col * (cardW + CARD_GAP);
        float y = ty(p, CONTENT_TOP + (row + 1) * CARD_H + row * CARD_GAP);
        return new float[] {x, y, cardW, CARD_H};
    }

    /** Thanh 6 ô kỹ năng: ngay dưới thanh tab, rộng cả cột phải. Trả về {x, y, rộng, cao} (y là mép dưới). */
    static float[] skillBarRect(float[] p) {
        return new float[] {p[0] + RIGHT_X, ty(p, CONTENT_TOP + SKILL_BAR_H), RIGHT_W, SKILL_BAR_H};
    }

    /** Hình chữ nhật của ô kỹ năng thứ {@code index} (0-5), trùng vị trí ô trong thanh skill_slot_bar. */
    static float[] skillRect(float[] p, int index) {
        float[] bar = skillBarRect(p);
        return PanelArt.slotRect(bar[0], bar[1], bar[2], index);
    }

    /** Mép trên (tính từ đỉnh bảng) của khối chi tiết, nằm ngay dưới thanh kỹ năng. */
    private static float detailTop(int skillCount) {
        return CONTENT_TOP + SKILL_BAR_H + 14;
    }

    private static int skillAt(float[] p, float mx, float my, int count) {
        for (int i = 0; i < count; i++) {
            if (inside(skillRect(p, i), mx, my)) {
                return i;
            }
        }
        return -1;
    }

    private static int skillAt(float w, float h, float mx, float my, int count) {
        return skillAt(panelRect(w, h), mx, my, count);
    }

    /** Màu dòng điểm kỹ năng: xám khi không còn điểm, vàng nhấp nháy khi còn điểm chưa dùng. */
    private static Color pointsColor(int points) {
        if (points <= 0) {
            return new Color(0.85f, 0.85f, 0.9f, 1f);
        }
        float t = pulse();
        return new Color(1f, 0.85f + 0.15f * t, 0.3f + 0.5f * t, 1f);
    }

    /** Giá trị dao động 0..1 theo thời gian, dùng cho các hiệu ứng nhấp nháy. */
    private static float pulse() {
        return 0.5f + 0.5f * (float) Math.sin(elapsed() * 4f);
    }

    /** Số giây đã trôi qua kể từ khi lớp này được nạp; dùng cho animation chân dung và nhấp nháy. */
    private static float elapsed() {
        return (System.nanoTime() - START_NANOS) / 1_000_000_000f;
    }

    private static final long START_NANOS = System.nanoTime();

    /** Tổng điểm kỹ năng để học hết cây: học cấp k của một kỹ năng tốn k điểm. */
    private static int totalSkillPoints(List<WorldSkill> skills) {
        int total = 0;
        for (WorldSkill skill : skills) {
            for (int k = 1; k <= skill.maxLevel(); k++) {
                total += k;
            }
        }
        return total;
    }

    /** Khung chữ nhật của bảng, căn giữa màn hình. */
    static float[] panelRect(float w, float h) {
        return new float[] {w / 2 - PANEL_W / 2, h / 2 - PANEL_H / 2, PANEL_W, PANEL_H};
    }

    /** Y của một đường đo từ mép trên bảng xuống {@code offset} pixel. */
    private static float ty(float[] p, float offset) {
        return p[1] + p[3] - offset;
    }

    /** Ô tab thứ {@code index} ở cột phải, ngay dưới tiêu đề. */
    static float[] tabRect(float w, float h, int index) {
        float[] p = panelRect(w, h);
        int n = Tab.values().length;
        float tabW = (RIGHT_W - TAB_GAP * (n - 1)) / n;
        return new float[] {p[0] + RIGHT_X + index * (tabW + TAB_GAP), ty(p, TAB_TOP + TAB_H), tabW, TAB_H};
    }

    static float[] buttonRect(float px, float py, float pw, float ph) {
        return new float[] {px + RIGHT_X + RIGHT_W - BUTTON_W, py + BUTTON_BOTTOM, BUTTON_W, BUTTON_H};
    }

    static float[] buttonRect(float w, float h) {
        float[] p = panelRect(w, h);
        return buttonRect(p[0], p[1], p[2], p[3]);
    }

    private static boolean inside(float[] r, float mx, float my) {
        return mx >= r[0] && mx <= r[0] + r[2] && my >= r[1] && my <= r[1] + r[3];
    }

    @Override
    public void dispose() {
        // Icon nạp từ GameAssets, GameAssets tự giải phóng texture.
    }
}
