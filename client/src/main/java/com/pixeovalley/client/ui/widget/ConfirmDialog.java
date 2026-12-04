package com.pixeovalley.client.ui.widget;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import java.util.Locale;
import com.pixeovalley.client.input.Controls;
import com.pixeovalley.client.ui.Painter;

/**
 * Hộp thoại xác nhận dùng chung, dạng dải băng ngang toàn màn hình (Cinematic Split-Banner).
 *
 * <p>Dải băng mở rộng từ giữa ra hai bên đến hết chiều rộng màn hình, có hai viền kim loại, cao theo nội dung.
 * Nội dung xếp từ trên xuống: biểu tượng theo loại → câu hỏi lớn → dòng chi tiết → (nếu cần) gợi ý giữ phím → hai nút.
 * Nền phía sau vẫn nhìn thấy qua lớp phủ mờ.
 *
 * <p>Điều khiển: trái/phải (hoặc A/D) đổi nút, Enter/Space xác nhận, Esc luôn là hủy, chuột bấm trực tiếp vào nút.
 * Loại {@link Kind#DANGER} không xác nhận ngay: phải giữ Enter hoặc giữ chuột trái trên nút {@link #HOLD_SECONDS} giây.
 */
public final class ConfirmDialog {

    /** Loại thông báo: quyết định biểu tượng, màu nhấn và việc có cần giữ để xác nhận hay không. */
    public enum Kind {
        /** Lựa chọn thông thường, không tốn tài nguyên. */
        CHOICE("?", new Color(0.9f, 0.75f, 0.3f, 1f), false),
        /** Nhận thưởng hoặc tiến trình: mở khóa, cường hóa, chế tạo. */
        REWARD("+", new Color(0.55f, 0.9f, 0.5f, 1f), false),
        /** Hành động khó hoàn tác: bỏ lượt giữa chừng, khôi phục dữ liệu. */
        DANGER("!", new Color(0.95f, 0.35f, 0.3f, 1f), true);

        final String glyph;
        final Color accent;
        final boolean hold;

        Kind(String glyph, Color accent, boolean hold) {
            this.glyph = glyph;
            this.accent = accent;
            this.hold = hold;
        }
    }

    /** Thời gian phải giữ nút xác nhận với loại có {@link Kind#hold}. */
    static final float HOLD_SECONDS = 0.8f;

    private static final float REVEAL_SECONDS = 0.3f;
    /** Độ tối của nền khi có hộp xác nhận: gần như che kín màn hình phía sau để tập trung vào hộp. */
    private static final float DIM_ALPHA = 0.9f;
    private static final float PAD_TOP = 30;
    private static final float PAD_BOTTOM = 26;
    private static final float GAP = 12;
    private static final float ICON = 40;
    private static final float BUTTON_W = 260;
    private static final float BUTTON_H = 52;
    private static final float BUTTON_GAP = 28;
    private static final float TEXT_MAX_W = 900;

    private static final Color BAND = new Color(0.05f, 0.045f, 0.07f, 0.94f);
    private static final Color SILVER = new Color(0.82f, 0.85f, 0.9f, 1f);
    private static final Color STEEL = new Color(0.22f, 0.23f, 0.28f, 1f);
    private static final Color GOLD = new Color(0.9f, 0.75f, 0.3f, 1f);
    private static final Color UNFOCUSED = new Color(0.4f, 0.4f, 0.45f, 1f);
    private static final Color ICON_BG = new Color(0.1f, 0.08f, 0.12f, 1f);
    private static final Color DETAIL = new Color(0.82f, 0.8f, 0.74f, 1f);
    private static final Color HINT = new Color(0.62f, 0.62f, 0.68f, 1f);
    private static final Color HOLD_FILL = new Color(0.95f, 0.35f, 0.3f, 0.65f);

    private boolean open;
    private String question = "";
    private String detail = "";
    private String yesLabel = "XÁC NHẬN";
    private String noLabel = "HỦY";
    private Kind kind = Kind.CHOICE;
    /** 0: nút xác nhận đang được chọn; 1: nút hủy. Mặc định là hủy để tránh bấm nhầm. */
    private int focus = 1;
    /** Thời gian đã trôi kể từ lúc mở, dùng cho hoạt ảnh mở dải băng. */
    private float revealT;
    /** Thời gian đang giữ nút xác nhận (chỉ với loại DANGER). */
    private float holdT;
    private Runnable onYes;

    /** Vị trí hai nút từ lần vẽ gần nhất, dùng để xử lý chuột. {x, y, w, h}. */
    private final float[] yesRect = new float[4];
    private final float[] noRect = new float[4];

    public boolean isOpen() {
        return open;
    }

    /** Mở hộp thoại loại thông thường, không có dòng chi tiết. */
    public void ask(String question, String yesLabel, String noLabel, Runnable onYes) {
        ask(question, "", yesLabel, noLabel, Kind.CHOICE, onYes);
    }

    /**
     * Mở hộp thoại. {@code onYes} chỉ chạy khi người chơi xác nhận (với DANGER: sau khi giữ đủ thời gian).
     * Nhãn nút được đổi thành chữ in hoa.
     */
    public void ask(String question, String detail, String yesLabel, String noLabel, Kind kind, Runnable onYes) {
        this.question = question;
        this.detail = detail == null ? "" : detail;
        this.yesLabel = yesLabel.toUpperCase(Locale.ROOT);
        this.noLabel = noLabel.toUpperCase(Locale.ROOT);
        this.kind = kind;
        this.onYes = onYes;
        this.focus = 1;
        this.revealT = 0;
        this.holdT = 0;
        this.open = true;
    }

    void close() {
        open = false;
        onYes = null;
        holdT = 0;
    }

    /** Xử lý input khi đang mở. Luôn trả về true khi hộp đang mở (để chặn input bên dưới). */
    public boolean update(Controls c, float w, float h) {
        if (!open) {
            return false;
        }
        float mx = Controls.mouseX();
        float my = Controls.mouseY(h);
        boolean overYes = inside(yesRect, mx, my);
        boolean overNo = inside(noRect, mx, my);

        if (c.cancel) {
            close();
            return true;
        }
        if (c.left || c.right) {
            focus = 1 - focus;
        }
        if (c.click) {
            if (overYes) {
                focus = 0;
                if (!kind.hold) {
                    accept();
                    return true;
                }
            } else if (overNo) {
                close();
                return true;
            }
        }
        if (c.confirm && focus == 1) {
            close();
            return true;
        }
        if (kind.hold) {
            boolean held = focus == 0 && (c.confirmHeld || (overYes && Gdx.input.isButtonPressed(Input.Buttons.LEFT)));
            if (!held) {
                holdT = 0;
                return true;
            }
            holdT += Gdx.graphics.getDeltaTime();
            if (holdT >= HOLD_SECONDS) {
                accept();
            }
            return true;
        }
        if (c.confirm && focus == 0) {
            accept();
        }
        return true;
    }

    /** Vẽ lớp phủ mờ, dải băng và nội dung. Gọi sau khi đã vẽ phần nền màn hình. */
    public void draw(Painter p, float w, float h) {
        if (!open) {
            return;
        }
        revealT += Gdx.graphics.getDeltaTime();
        float reveal = Math.min(1f, revealT / REVEAL_SECONDS);
        float eased = 1f - (1f - reveal) * (1f - reveal) * (1f - reveal);

        boolean hold = kind.hold;
        boolean hasDetail = !detail.isEmpty();
        float textW = Math.min(TEXT_MAX_W, w - 160);
        float questionH = p.measureHeight(p.big, question, textW);
        float detailH = hasDetail ? p.measureHeight(p.normal, detail, textW) : 0;
        float hintH = hold ? p.small.getLineHeight() : 0;
        float contentH = ICON + GAP + questionH + GAP
                + (hasDetail ? detailH + GAP : 0)
                + (hold ? hintH + GAP : 0)
                + BUTTON_H;
        float bandH = PAD_TOP + contentH + PAD_BOTTOM;
        float bandY = (h - bandH) / 2;
        float visW = w * eased;
        float bandX = (w - visW) / 2;
        float cx = w / 2;
        float top = bandY + bandH - PAD_TOP;

        // Nút nằm ở đáy nội dung; vị trí được lưu lại để xử lý chuột.
        float buttonY = bandY + PAD_BOTTOM;
        set(yesRect, cx - BUTTON_W - BUTTON_GAP / 2, buttonY, BUTTON_W, BUTTON_H);
        set(noRect, cx + BUTTON_GAP / 2, buttonY, BUTTON_W, BUTTON_H);

        p.fill(0, 0, w, h, new Color(0, 0, 0, DIM_ALPHA));
        p.fill(bandX, bandY, visW, bandH, BAND);
        drawEdge(p, bandX, visW, bandY + bandH, true);
        drawEdge(p, bandX, visW, bandY, false);
        if (reveal < 1f) {
            return;
        }

        float iconX = cx - ICON / 2;
        float iconY = top - ICON;
        p.fill(iconX - 2, iconY - 2, ICON + 4, ICON + 4, kind.accent);
        p.fill(iconX, iconY, ICON, ICON, ICON_BG);

        boolean yesFocused = focus == 0;
        drawButtonFill(p, yesRect, yesFocused, yesBack());
        drawButtonFill(p, noRect, !yesFocused, new Color(0.14f, 0.14f, 0.16f, 1f));
        if (hold && yesFocused) {
            float progress = Math.min(1f, holdT / HOLD_SECONDS);
            p.fill(yesRect[0], yesRect[1], yesRect[2] * progress, yesRect[3], HOLD_FILL);
        }

        p.beginText();
        p.centered(p.big, kind.glyph, iconX, top - (ICON - p.big.getCapHeight()) / 2, ICON, kind.accent);
        float y = top - ICON - GAP;
        p.wrappedCentered(p.big, question, cx - textW / 2, y, textW, Color.WHITE);
        y -= questionH + GAP;
        if (hasDetail) {
            p.wrappedCentered(p.normal, detail, cx - textW / 2, y, textW, DETAIL);
            y -= detailH + GAP;
        }
        if (hold) {
            p.centered(p.small, "Giữ Enter hoặc giữ chuột trên nút 0,8 giây để xác nhận", 0, y, w, HINT);
        }
        drawButtonLabel(p, yesRect, yesLabel, Color.WHITE);
        drawButtonLabel(p, noRect, noLabel, Color.WHITE);
        p.endText();
    }

    private Color yesBack() {
        return switch (kind) {
            case CHOICE -> new Color(0.3f, 0.16f, 0.06f, 1f);
            case REWARD -> new Color(0.12f, 0.28f, 0.12f, 1f);
            case DANGER -> new Color(0.36f, 0.08f, 0.08f, 1f);
        };
    }

    /**
     * Viền kim loại ba lớp: bạc ngoài, thép giữa, vàng sát nội dung. {@code edgeY} là mép ngoài của dải;
     * với viền trên các lớp đi xuống, với viền dưới các lớp đi lên.
     */
    private static void drawEdge(Painter p, float x, float w, float edgeY, boolean top) {
        if (top) {
            p.fill(x, edgeY - 3, w, 3, SILVER);
            p.fill(x, edgeY - 5, w, 2, STEEL);
            p.fill(x, edgeY - 6, w, 1, GOLD);
        } else {
            p.fill(x, edgeY, w, 3, SILVER);
            p.fill(x, edgeY + 3, w, 2, STEEL);
            p.fill(x, edgeY + 5, w, 1, GOLD);
        }
    }

    private static void drawButtonFill(Painter p, float[] r, boolean focused, Color back) {
        Color border = focused ? GOLD : UNFOCUSED;
        p.fill(r[0] - 2, r[1] - 2, r[2] + 4, r[3] + 4, border);
        p.fill(r[0], r[1], r[2], r[3], back);
    }

    /** Nhãn căn giữa theo chiều dọc trong nút. Gọi trong khối chữ. */
    private static void drawButtonLabel(Painter p, float[] r, String label, Color color) {
        p.centered(p.normal, label, r[0], r[1] + r[3] / 2 + p.normal.getCapHeight() / 2, r[2], color);
    }

    private void accept() {
        Runnable action = onYes;
        close();
        if (action != null) {
            action.run();
        }
    }

    private static void set(float[] r, float x, float y, float w, float h) {
        r[0] = x;
        r[1] = y;
        r[2] = w;
        r[3] = h;
    }

    private static boolean inside(float[] r, float mx, float my) {
        return mx >= r[0] && mx <= r[0] + r[2] && my >= r[1] && my <= r[1] + r[3];
    }
}
