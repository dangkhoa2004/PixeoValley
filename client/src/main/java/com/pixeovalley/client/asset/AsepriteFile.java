package com.pixeovalley.client.asset;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.DataFormatException;
import java.util.zip.Inflater;

/**
 * Đọc file {@code .aseprite} (chỉ chế độ RGBA 32-bit) và dựng từng frame đã ghép lớp.
 * Lớp thuần Java, không phụ thuộc libGDX, để có thể kiểm thử bằng JUnit.
 *
 * <p>Tham khảo đặc tả: https://github.com/aseprite/aseprite/blob/main/docs/ase-file-specs.md
 */
public final class AsepriteFile {

    private static final int HEADER_SIZE = 128;
    private static final int FRAME_MAGIC = 0xF1FA;
    private static final int FILE_MAGIC = 0xA5E0;

    private static final int CHUNK_LAYER = 0x2004;
    private static final int CHUNK_CEL = 0x2005;
    private static final int CHUNK_TAGS = 0x2018;

    private static final int CEL_RAW = 0;
    private static final int CEL_LINKED = 1;
    private static final int CEL_COMPRESSED = 2;

    private static final int LAYER_VISIBLE = 1;
    private static final int LAYER_GROUP = 1;

    private final int width;
    private final int height;
    private final List<Frame> frames;
    private final List<Tag> tags;

    private AsepriteFile(int width, int height, List<Frame> frames, List<Tag> tags) {
        this.width = width;
        this.height = height;
        this.frames = frames;
        this.tags = tags;
    }

    public int width() {
        return width;
    }

    public int height() {
        return height;
    }

    public List<Frame> frames() {
        return frames;
    }

    /** Các animation được đặt tên trong Aseprite (Frame Tags). */
    public List<Tag> tags() {
        return tags;
    }

    /** Tìm tag theo tên, trả về null nếu không có. */
    public Tag tag(String name) {
        for (Tag tag : tags) {
            if (tag.name().equalsIgnoreCase(name)) {
                return tag;
            }
        }
        return null;
    }

    /** Một frame đã ghép đầy đủ các lớp, pixel dạng RGBA (4 byte mỗi pixel, từ trái-trên). */
    public record Frame(int durationMs, byte[] rgba) {
    }

    /** Một khoảng frame có tên, {@code from} và {@code to} là chỉ số frame bao gồm hai đầu. */
    public record Tag(String name, int from, int to, Direction direction) {
    }

    public enum Direction {
        FORWARD, REVERSE, PING_PONG, PING_PONG_REVERSE;

        static Direction fromByte(int value) {
            return switch (value) {
                case 1 -> REVERSE;
                case 2 -> PING_PONG;
                case 3 -> PING_PONG_REVERSE;
                default -> FORWARD;
            };
        }
    }

    public static AsepriteFile load(byte[] data) {
        ByteBuffer buf = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN);

        buf.position(4);
        if (u16(buf) != FILE_MAGIC) {
            throw new IllegalArgumentException("Không phải file Aseprite (sai magic)");
        }
        int frameCount = u16(buf);
        int width = u16(buf);
        int height = u16(buf);
        int depth = u16(buf);
        if (depth != 32) {
            throw new IllegalArgumentException("Chỉ hỗ trợ RGBA 32-bit, file có depth=" + depth);
        }
        buf.position(HEADER_SIZE);

        List<Layer> layers = new ArrayList<>();
        List<Frame> frames = new ArrayList<>(frameCount);
        List<Tag> tags = new ArrayList<>();
        // Cel của từng frame theo chỉ số lớp, dùng để giải quyết cel "linked".
        List<Map<Integer, Cel>> celsPerFrame = new ArrayList<>(frameCount);

        for (int f = 0; f < frameCount; f++) {
            int frameStart = buf.position();
            int frameBytes = buf.getInt();
            int magic = u16(buf);
            if (magic != FRAME_MAGIC) {
                throw new IllegalArgumentException("Frame " + f + " sai magic");
            }
            int oldChunks = u16(buf);
            int duration = u16(buf);
            buf.position(buf.position() + 2);
            long newChunks = Integer.toUnsignedLong(buf.getInt());
            int chunkCount = newChunks == 0 ? oldChunks : (int) newChunks;

            Map<Integer, Cel> cels = new HashMap<>();
            for (int c = 0; c < chunkCount; c++) {
                int chunkStart = buf.position();
                int chunkSize = buf.getInt();
                int type = u16(buf);
                int dataEnd = chunkStart + chunkSize;

                switch (type) {
                    case CHUNK_LAYER -> layers.add(readLayer(buf));
                    case CHUNK_CEL -> {
                        Cel cel = readCel(buf, dataEnd, data, f, celsPerFrame);
                        cels.put(cel.layerIndex(), cel);
                    }
                    case CHUNK_TAGS -> tags.addAll(readTags(buf));
                    default -> {
                        // Palette, user data, slice... không cần cho sprite RGBA.
                    }
                }
                buf.position(dataEnd);
            }
            celsPerFrame.add(cels);
            frames.add(new Frame(duration, compose(width, height, layers, cels)));
            buf.position(frameStart + frameBytes);
        }

        return new AsepriteFile(width, height, frames, tags);
    }

    private static Layer readLayer(ByteBuffer buf) {
        int flags = u16(buf);
        int layerType = u16(buf);
        buf.position(buf.position() + 2 + 2 + 2); // child level, default w, default h
        buf.position(buf.position() + 2);          // blend mode
        int opacity = buf.get() & 0xFF;
        buf.position(buf.position() + 3);
        String name = readString(buf);
        boolean visible = (flags & LAYER_VISIBLE) != 0;
        boolean group = layerType == LAYER_GROUP;
        return new Layer(visible && !group, opacity, name);
    }

    private static Cel readCel(ByteBuffer buf, int dataEnd, byte[] raw, int frameIndex,
                               List<Map<Integer, Cel>> celsPerFrame) {
        int layerIndex = u16(buf);
        int x = buf.getShort();
        int y = buf.getShort();
        int opacity = buf.get() & 0xFF;
        int celType = u16(buf);
        buf.position(buf.position() + 2 + 5); // z-index (2) + reserved (5)

        switch (celType) {
            case CEL_RAW -> {
                int w = u16(buf);
                int h = u16(buf);
                byte[] pixels = new byte[w * h * 4];
                buf.get(pixels);
                return new Cel(layerIndex, x, y, opacity, w, h, pixels);
            }
            case CEL_COMPRESSED -> {
                int w = u16(buf);
                int h = u16(buf);
                int compressedLength = dataEnd - buf.position();
                byte[] pixels = inflate(raw, buf.position(), compressedLength, w * h * 4);
                buf.position(dataEnd);
                return new Cel(layerIndex, x, y, opacity, w, h, pixels);
            }
            case CEL_LINKED -> {
                int linkedFrame = u16(buf);
                Cel source = celsPerFrame.get(linkedFrame).get(layerIndex);
                if (source == null) {
                    throw new IllegalArgumentException("Cel liên kết tới frame " + linkedFrame
                            + " nhưng không có lớp " + layerIndex);
                }
                return new Cel(layerIndex, x, y, opacity, source.width(), source.height(), source.pixels());
            }
            default -> throw new IllegalArgumentException("Loại cel chưa hỗ trợ: " + celType
                    + " (frame " + frameIndex + ")");
        }
    }

    private static List<Tag> readTags(ByteBuffer buf) {
        int count = u16(buf);
        buf.position(buf.position() + 8);
        List<Tag> result = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            int from = u16(buf);
            int to = u16(buf);
            Direction direction = Direction.fromByte(buf.get() & 0xFF);
            buf.position(buf.position() + 2 + 6 + 3 + 1); // repeat, reserved, color, extra
            String name = readString(buf);
            result.add(new Tag(name, from, to, direction));
        }
        return result;
    }

    /** Ghép các cel theo thứ tự xuất hiện bằng alpha-blending kiểu "source over". */
    private static byte[] compose(int width, int height, List<Layer> layers, Map<Integer, Cel> cels) {
        byte[] canvas = new byte[width * height * 4];
        for (int layerIndex = 0; layerIndex < layers.size(); layerIndex++) {
            Cel cel = cels.get(layerIndex);
            Layer layer = layers.get(layerIndex);
            if (cel == null || !layer.visible()) {
                continue;
            }
            float layerAlpha = (layer.opacity() / 255f) * (cel.opacity() / 255f);
            for (int py = 0; py < cel.height(); py++) {
                int dy = py + cel.y();
                if (dy < 0 || dy >= height) {
                    continue;
                }
                for (int px = 0; px < cel.width(); px++) {
                    int dx = px + cel.x();
                    if (dx < 0 || dx >= width) {
                        continue;
                    }
                    int si = (py * cel.width() + px) * 4;
                    int di = (dy * width + dx) * 4;
                    float sa = (cel.pixels()[si + 3] & 0xFF) / 255f * layerAlpha;
                    if (sa <= 0f) {
                        continue;
                    }
                    float da = (canvas[di + 3] & 0xFF) / 255f;
                    float outA = sa + da * (1f - sa);
                    for (int c = 0; c < 3; c++) {
                        float sc = (cel.pixels()[si + c] & 0xFF) / 255f;
                        float dc = (canvas[di + c] & 0xFF) / 255f;
                        float oc = (sc * sa + dc * da * (1f - sa)) / outA;
                        canvas[di + c] = (byte) Math.round(oc * 255f);
                    }
                    canvas[di + 3] = (byte) Math.round(outA * 255f);
                }
            }
        }
        return canvas;
    }

    private static byte[] inflate(byte[] src, int offset, int length, int expected) {
        Inflater inflater = new Inflater();
        inflater.setInput(src, offset, length);
        ByteArrayOutputStream out = new ByteArrayOutputStream(expected);
        byte[] chunk = new byte[4096];
        try {
            while (!inflater.finished()) {
                int n = inflater.inflate(chunk);
                if (n == 0 && (inflater.needsInput() || inflater.needsDictionary())) {
                    break;
                }
                out.write(chunk, 0, n);
            }
        } catch (DataFormatException e) {
            throw new IllegalArgumentException("Dữ liệu cel nén bị lỗi", e);
        } finally {
            inflater.end();
        }
        return out.toByteArray();
    }

    private static String readString(ByteBuffer buf) {
        int len = u16(buf);
        byte[] bytes = new byte[len];
        buf.get(bytes);
        return new String(bytes, StandardCharsets.UTF_8);
    }

    private static int u16(ByteBuffer buf) {
        return buf.getShort() & 0xFFFF;
    }

    private record Layer(boolean visible, int opacity, String name) {
    }

    private record Cel(int layerIndex, int x, int y, int opacity, int width, int height, byte[] pixels) {
    }
}
