package com.pixeovalley.client.ui.panel;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.utils.Align;
import com.pixeovalley.client.input.Controls;
import com.pixeovalley.client.ui.Painter;
import com.pixeovalley.core.sim.ChatLog;
import java.util.List;

/**
 * Khung chat ở góc dưới trái. Lịch sử luôn hiện vài dòng gần nhất; bấm T mới mở ô nhập.
 *
 * <p>Khi đang mở: gõ chữ để nhập, Tab đổi kênh (chat gần / chat tổng), Enter gửi, Backspace xóa, ESC đóng.
 * Khi mở, thế giới bị khóa như một bảng, nên phím di chuyển và kỹ năng không chạy.
 */
public final class ChatPanel {

    /** Số dòng hiện khi đóng và khi mở. */
    private static final int VISIBLE_CLOSED = 5;
    private static final int VISIBLE_OPEN = 9;
    private static final float LINE_H = 18;
    private static final float INPUT_H = 26;
    private static final float MARGIN = 16;
    private static final float PAD = 8;
    /** Chiều rộng tối đa của khung chat, và tỉ lệ theo chiều rộng màn hình (để không chồng lên ô kỹ năng ở giữa). */
    private static final float MAX_WIDTH = 460;
    private static final float WIDTH_RATIO = 0.32f;

    private static final Color BG_LOG = new Color(0f, 0f, 0f, 0.35f);
    private static final Color BG_INPUT = new Color(0.05f, 0.04f, 0.07f, 0.8f);
    private static final Color GLOBAL_TEXT = new Color(0.95f, 0.95f, 0.9f, 1f);
    private static final Color NEARBY_TEXT = new Color(0.6f, 0.95f, 0.6f, 1f);
    private static final Color SYSTEM_TEXT = new Color(1f, 0.85f, 0.3f, 1f);
    private static final Color HINT_TEXT = new Color(0.7f, 0.7f, 0.7f, 1f);
    private static final Color INPUT_TEXT = new Color(1f, 1f, 1f, 1f);

    private final ChatLog log;
    private final StringBuilder input = new StringBuilder();
    private ChatLog.Channel channel = ChatLog.Channel.GLOBAL;
    private boolean open;

    public ChatPanel(ChatLog log) {
        this.log = log;
    }

    public ChatLog log() {
        return log;
    }

    public boolean isOpen() {
        return open;
    }

    /** Kênh đang chọn cho tin sắp gửi. */
    public ChatLog.Channel channel() {
        return channel;
    }

    /** Mở ô nhập, xóa chữ còn dở từ lần trước. */
    public void open() {
        open = true;
        input.setLength(0);
    }

    public void close() {
        open = false;
    }

    /**
     * Xử lý input của khung hình khi đang mở.
     *
     * @return dòng vừa gửi (đã cắt khoảng trắng), hoặc null nếu không có gì để gửi
     */
    public String update(Controls c) {
        if (c.cancel) {
            close();
            return null;
        }
        if (c.tab) {
            channel = channel.next();
        }
        if (c.unequip && input.length() > 0) {
            input.setLength(input.length() - 1);
        }
        if (c.typedChar != 0 && input.length() < ChatLog.MAX_LENGTH) {
            input.append(c.typedChar);
        }
        if (c.enter) {
            String text = ChatLog.clean(input.toString());
            input.setLength(0);
            return text.isEmpty() ? null : text;
        }
        return null;
    }

    /**
     * Vẽ lịch sử và (khi mở) ô nhập. Gọi khi projection đã là camera HUD. Nền vẽ trước, chữ vẽ sau
     * trong một lần {@link Painter#beginText()}, vì nền và chữ dùng hai bộ vẽ khác nhau.
     */
    public void draw(Painter painter, BitmapFont font, float screenWidth) {
        float width = Math.min(MAX_WIDTH, screenWidth * WIDTH_RATIO);
        int visible = open ? VISIBLE_OPEN : VISIBLE_CLOSED;
        List<ChatLog.Message> recent = log.recent(visible);
        float inputBottom = MARGIN;
        float hintBottom = inputBottom + INPUT_H + 4;
        float logBottom = open ? hintBottom + LINE_H + 2 : MARGIN;
        int n = recent.size();
        float textWidth = width - 2 * PAD;

        if (n > 0) {
            painter.fill(MARGIN, logBottom - 2, width, n * LINE_H + 4, BG_LOG);
        }
        if (open) {
            painter.fill(MARGIN, hintBottom, width, LINE_H, BG_LOG);
            painter.fill(MARGIN, inputBottom, width, INPUT_H, BG_INPUT);
        }

        painter.beginText();
        for (int i = 0; i < n; i++) {
            // Tin mới nhất nằm sát đáy khối lịch sử, tin cũ đẩy lên trên.
            float rowBottom = logBottom + (n - 1 - i) * LINE_H;
            ChatLog.Message m = recent.get(i);
            String line = fitHead(painter, font, label(m), textWidth);
            painter.text(font, line, MARGIN + PAD, rowBottom + LINE_H - 3, textWidth, Align.left, colorOf(m));
        }
        if (open) {
            painter.text(font, "Tab đổi kênh · Enter gửi · Backspace xóa · ESC đóng", MARGIN + PAD,
                    hintBottom + LINE_H - 3, textWidth, Align.left, HINT_TEXT);
            // Ô nhập luôn hiện phần cuối (chữ đang gõ), phần đầu bị cắt nếu dài.
            String prompt = "[" + channelLabel(channel) + "] " + input + "_";
            painter.text(font, fitTail(painter, font, prompt, textWidth), MARGIN + PAD,
                    inputBottom + INPUT_H - 5, textWidth, Align.left, INPUT_TEXT);
        }
        painter.endText();
    }

    /** Nhãn của một tin: tin hệ thống chỉ có nội dung, tin người chơi có kênh và người gửi. */
    private static String label(ChatLog.Message m) {
        if (ChatLog.SYSTEM_SENDER.equals(m.sender())) {
            return "» " + m.text();
        }
        return "[" + channelLabel(m.channel()) + "] " + m.sender() + ": " + m.text();
    }

    private static String channelLabel(ChatLog.Channel channel) {
        return channel == ChatLog.Channel.NEARBY ? "Gần" : "Tổng";
    }

    private static Color colorOf(ChatLog.Message m) {
        if (ChatLog.SYSTEM_SENDER.equals(m.sender())) {
            return SYSTEM_TEXT;
        }
        return m.channel() == ChatLog.Channel.NEARBY ? NEARBY_TEXT : GLOBAL_TEXT;
    }

    /** Giữ phần đầu của dòng và thêm "…" nếu dài hơn khung (dùng cho tin đã gửi). */
    private static String fitHead(Painter painter, BitmapFont font, String s, float maxWidth) {
        if (painter.width(font, s) <= maxWidth) {
            return s;
        }
        String cut = s;
        while (cut.length() > 1 && painter.width(font, cut + "…") > maxWidth) {
            cut = cut.substring(0, cut.length() - 1);
        }
        return cut + "…";
    }

    /** Giữ phần cuối của dòng và thêm "…" phía trước nếu dài hơn khung (dùng cho ô nhập). */
    private static String fitTail(Painter painter, BitmapFont font, String s, float maxWidth) {
        if (painter.width(font, s) <= maxWidth) {
            return s;
        }
        String cut = s;
        while (cut.length() > 1 && painter.width(font, "…" + cut) > maxWidth) {
            cut = cut.substring(1);
        }
        return "…" + cut;
    }
}
