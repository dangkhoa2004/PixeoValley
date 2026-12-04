package com.pixeovalley.client.asset;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * Mọi đường dẫn asset viết dạng chuỗi trong mã client và trong assets/data/*.json phải trỏ tới file có thật, để
 * lỗi gõ sai tên ảnh hay âm thanh bị bắt khi chạy test thay vì khi đang chơi.
 */
class AssetReferenceTest {

    /** Chuỗi kiểu "thư_mục/.../tên.đuôi" với đuôi là loại asset game dùng. */
    private static final Pattern PATH = Pattern.compile(
            "\"([a-z_]+/[A-Za-z0-9_/.-]+[.](?:png|aseprite|wav|ogg|mp3|frag|vert|tmx|fnt|ttf))\"");

    @Test
    void everyLiteralAssetPathExists() throws IOException {
        TreeSet<String> referenced = new TreeSet<>();
        collect(Path.of("client", "src", "main", "java"), ".java", referenced);
        collect(Path.of("assets", "data"), ".json", referenced);
        assertTrue(referenced.size() > 50, "quét được quá ít đường dẫn: " + referenced.size());

        List<String> missing = new ArrayList<>();
        for (String path : referenced) {
            // Một số chỗ (logo, bản đồ, shader) viết đường dẫn tính từ thư mục gốc, có sẵn tiền tố "assets/".
            Path file = path.startsWith("assets/") ? Path.of(path) : Path.of("assets", path);
            if (!Files.exists(file)) {
                missing.add(path);
            }
        }
        assertTrue(missing.isEmpty(), "asset không tồn tại: " + missing);
    }

    private static void collect(Path root, String suffix, TreeSet<String> out) throws IOException {
        try (Stream<Path> files = Files.walk(root)) {
            for (Path file : files.filter(f -> f.toString().endsWith(suffix)).toList()) {
                Matcher m = PATH.matcher(Files.readString(file));
                while (m.find()) {
                    out.add(m.group(1));
                }
            }
        }
    }
}
