package com.pixeovalley.core.sim;

import java.util.ArrayList;
import java.util.List;

/**
 * Lịch sử chat của người chơi. Có hai kênh: {@link Channel#NEARBY} (chat gần, dành cho người đứng gần)
 * và {@link Channel#GLOBAL} (chat tổng). Lịch sử có giới hạn số dòng; tin cũ nhất bị bỏ trước.
 *
 * <p>Thuần Java, không phụ thuộc libGDX. Màn hình chỉ thêm tin và đọc các tin gần nhất để vẽ.
 */
public final class ChatLog {

    /** Số tin tối đa giữ trong bộ nhớ. */
    public static final int CAPACITY = 100;
    /** Độ dài tối đa một tin (ký tự). */
    public static final int MAX_LENGTH = 120;
    /** Tên người gửi của tin hệ thống (thông báo, kết quả lệnh admin). */
    public static final String SYSTEM_SENDER = "Hệ thống";
    /** Tên người gửi của chính người chơi. */
    public static final String SELF_SENDER = "Bạn";

    /** Kênh chat. */
    public enum Channel {
        /** Chat gần: chỉ người đứng gần nghe thấy. */
        NEARBY,
        /** Chat tổng: mọi người cùng thấy. */
        GLOBAL;

        /** Kênh kế tiếp khi người chơi bấm Tab để đổi kênh. */
        public Channel next() {
            return this == NEARBY ? GLOBAL : NEARBY;
        }
    }

    /** Một tin nhắn: kênh, người gửi (ví dụ "Bạn", "Hệ thống") và nội dung. */
    public record Message(Channel channel, String sender, String text) {
    }

    private final List<Message> messages = new ArrayList<>();

    /**
     * Thêm một tin. Nội dung được cắt khoảng trắng và rút gọn theo {@link #MAX_LENGTH}; tin rỗng bị bỏ qua.
     *
     * @return true nếu tin đã được thêm
     */
    public boolean add(Channel channel, String sender, String text) {
        String clean = clean(text);
        if (clean.isEmpty()) {
            return false;
        }
        messages.add(new Message(channel, sender, clean));
        if (messages.size() > CAPACITY) {
            messages.remove(0);
        }
        return true;
    }

    /** Tối đa {@code count} tin gần nhất, theo thứ tự cũ đến mới. */
    public List<Message> recent(int count) {
        int from = Math.max(0, messages.size() - Math.max(0, count));
        return List.copyOf(messages.subList(from, messages.size()));
    }

    public int size() {
        return messages.size();
    }

    /** Cắt khoảng trắng hai đầu và rút gọn độ dài; chuỗi null coi như rỗng. */
    public static String clean(String text) {
        if (text == null) {
            return "";
        }
        String trimmed = text.trim();
        return trimmed.length() > MAX_LENGTH ? trimmed.substring(0, MAX_LENGTH) : trimmed;
    }
}
