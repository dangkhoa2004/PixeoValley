package com.pixeovalley.core.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Nút JSON đọc từ {@code assets/data}, bọc Gson. Giữ API gần với {@code JsonValue} của libGDX trước đây
 * để phần nạp dữ liệu không cần đổi logic; nhờ đó {@code core} không còn phụ thuộc libGDX.
 *
 * <p>Quy ước: {@link #get} trả {@code null} khi khóa không có; các getter có tham số mặc định trả mặc định
 * khi khóa thiếu hoặc là {@code null}; getter không có mặc định ném {@link IllegalArgumentException}.
 */
final class JsonNode {

    private final String name;
    private final JsonElement value;

    private JsonNode(String name, JsonElement value) {
        this.name = name;
        this.value = value;
    }

    /** Phân tích văn bản JSON (cho phép chú thích và dấu phẩy thừa như parser lenient của Gson). */
    static JsonNode parse(String text) {
        return new JsonNode(null, JsonParser.parseString(text));
    }

    /** Khóa của nút trong object cha; {@code null} nếu nút là phần tử của mảng hoặc là gốc. */
    String name() {
        return name;
    }

    boolean hasChild(String key) {
        return element(key) != null;
    }

    /** Nút con theo khóa, hoặc {@code null} nếu không có. */
    JsonNode get(String key) {
        JsonElement child = element(key);
        return child == null ? null : new JsonNode(key, child);
    }

    /** Các phần tử con: entry của object (có khóa) hoặc phần tử của mảng; rỗng với giá trị vô hướng. */
    List<JsonNode> children() {
        List<JsonNode> out = new ArrayList<>();
        if (value.isJsonObject()) {
            for (Map.Entry<String, JsonElement> e : value.getAsJsonObject().entrySet()) {
                out.add(new JsonNode(e.getKey(), e.getValue()));
            }
        } else if (value.isJsonArray()) {
            for (JsonElement e : value.getAsJsonArray()) {
                out.add(new JsonNode(null, e));
            }
        }
        return out;
    }

    /** Các phần tử con của nút, hoặc danh sách rỗng nếu nút là {@code null} (khối JSON tùy chọn). */
    static List<JsonNode> childrenOf(JsonNode node) {
        return node == null ? List.of() : node.children();
    }

    boolean isNumber() {
        return value.isJsonPrimitive() && value.getAsJsonPrimitive().isNumber();
    }

    String getString(String key) {
        return required(key).getAsString();
    }

    String getString(String key, String fallback) {
        JsonElement e = element(key);
        return e == null ? fallback : e.getAsString();
    }

    int getInt(String key) {
        return required(key).getAsInt();
    }

    int getInt(String key, int fallback) {
        JsonElement e = element(key);
        return e == null ? fallback : e.getAsInt();
    }

    long getLong(String key) {
        return required(key).getAsLong();
    }

    long getLong(String key, long fallback) {
        JsonElement e = element(key);
        return e == null ? fallback : e.getAsLong();
    }

    float getFloat(String key) {
        return required(key).getAsFloat();
    }

    float getFloat(String key, float fallback) {
        JsonElement e = element(key);
        return e == null ? fallback : e.getAsFloat();
    }

    double getDouble(String key) {
        return required(key).getAsDouble();
    }

    double getDouble(String key, double fallback) {
        JsonElement e = element(key);
        return e == null ? fallback : e.getAsDouble();
    }

    boolean getBoolean(String key) {
        return required(key).getAsBoolean();
    }

    boolean getBoolean(String key, boolean fallback) {
        JsonElement e = element(key);
        return e == null ? fallback : e.getAsBoolean();
    }

    /** Giá trị của nút này như số nguyên (dùng cho phần tử mảng hoặc entry đã biết là số). */
    int asInt() {
        return value.getAsInt();
    }

    double asDouble() {
        return value.getAsDouble();
    }

    String asString() {
        return value.getAsString();
    }

    private JsonElement element(String key) {
        if (!value.isJsonObject()) {
            return null;
        }
        JsonObject obj = value.getAsJsonObject();
        JsonElement e = obj.get(key);
        return e == null || e.isJsonNull() ? null : e;
    }

    private JsonElement required(String key) {
        JsonElement e = element(key);
        if (e == null) {
            throw new IllegalArgumentException("Không tìm thấy khóa \"" + key + "\" trong " + describe());
        }
        return e;
    }

    private String describe() {
        return name == null ? "nút gốc" : "\"" + name + "\"";
    }
}
