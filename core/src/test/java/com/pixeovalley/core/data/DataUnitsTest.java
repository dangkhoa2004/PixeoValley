package com.pixeovalley.core.data;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Kiểm tra quy ước đơn vị trong dữ liệu: chỉ số dạng "_PERCENT" được tính theo phần trăm nguyên
 * (ví dụ 12 nghĩa là +12%), nên giá trị phẳng (value, bonus...) phải có độ lớn từ 1 trở lên.
 * Riêng "perLevel" là mức tăng nhỏ theo mỗi cấp nên được phép là số thập phân (0.5 = +0.5% mỗi cấp).
 */
class DataUnitsTest {

    private static final List<String> FILES = List.of(
            "assets/data/items.json", "assets/data/monsters.json", "assets/data/forge.json");

    @Test
    void percentStatsAreWholePercentNotFractions() throws IOException {
        List<String> bad = new ArrayList<>();
        for (String file : FILES) {
            JsonNode root = JsonNode.parse(Files.readString(Path.of(file)));
            checkNode(root, file, bad);
        }
        assertTrue(bad.isEmpty(), "Chỉ số _PERCENT phải ghi theo phần trăm nguyên (12 = 12%): " + bad);
    }

    private static void checkNode(JsonNode node, String file, List<String> bad) {
        // Mục {stat, perLevel} bỏ qua: perLevel là mức tăng theo cấp, được phép là số thập phân.
        for (JsonNode c : node.children()) {
            if (c.name() != null && c.isNumber()) {
                checkPercent(c.name(), c.asDouble(), file, bad);
            }
            checkNode(c, file, bad);
        }
    }

    private static void checkPercent(String stat, double value, String file, List<String> bad) {
        if (stat.endsWith("_PERCENT") && Math.abs(value) < 1) {
            bad.add(file + ": " + stat + " = " + value);
        }
    }
}
