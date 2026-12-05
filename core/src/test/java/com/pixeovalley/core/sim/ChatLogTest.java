package com.pixeovalley.core.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/** Lịch sử chat: cắt khoảng trắng, giới hạn độ dài và số tin, hai kênh. */
class ChatLogTest {

    @Test
    void blankMessagesAreIgnored() {
        ChatLog log = new ChatLog();
        assertFalse(log.add(ChatLog.Channel.GLOBAL, "Bạn", "   "));
        assertFalse(log.add(ChatLog.Channel.GLOBAL, "Bạn", null));
        assertEquals(0, log.size());
    }

    @Test
    void textIsTrimmedAndTruncated() {
        ChatLog log = new ChatLog();
        log.add(ChatLog.Channel.NEARBY, "Bạn", "  xin chào  ");
        assertEquals("xin chào", log.recent(1).get(0).text());

        log.add(ChatLog.Channel.NEARBY, "Bạn", "a".repeat(ChatLog.MAX_LENGTH + 50));
        assertEquals(ChatLog.MAX_LENGTH, log.recent(1).get(0).text().length());
    }

    @Test
    void recentReturnsNewestInOrder() {
        ChatLog log = new ChatLog();
        log.add(ChatLog.Channel.GLOBAL, "A", "một");
        log.add(ChatLog.Channel.NEARBY, "B", "hai");
        log.add(ChatLog.Channel.GLOBAL, "C", "ba");

        List<ChatLog.Message> last2 = log.recent(2);
        assertEquals(List.of("hai", "ba"), last2.stream().map(ChatLog.Message::text).toList());
        assertEquals(ChatLog.Channel.NEARBY, last2.get(0).channel());
    }

    @Test
    void oldestMessagesAreDroppedAtCapacity() {
        ChatLog log = new ChatLog();
        for (int i = 0; i < ChatLog.CAPACITY + 5; i++) {
            log.add(ChatLog.Channel.GLOBAL, "Bạn", "tin " + i);
        }
        assertEquals(ChatLog.CAPACITY, log.size());
        assertEquals("tin " + (ChatLog.CAPACITY + 4), log.recent(1).get(0).text());
        assertEquals("tin 5", log.recent(ChatLog.CAPACITY).get(0).text());
    }

    @Test
    void channelToggleAlternates() {
        assertEquals(ChatLog.Channel.GLOBAL, ChatLog.Channel.NEARBY.next());
        assertEquals(ChatLog.Channel.NEARBY, ChatLog.Channel.GLOBAL.next());
        assertTrue(ChatLog.clean(null).isEmpty());
    }
}
