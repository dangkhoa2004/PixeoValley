package com.pixeovalley.client.persistence;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.pixeovalley.core.sim.PlayerProfile;
import com.pixeovalley.core.sim.Progression;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Lưu hồ sơ người chơi dưới dạng file JSON tạm (ví dụ save/profile.json). Lỗi đọc hoặc ghi không làm hỏng
 * luồng chơi: đọc hỏng thì coi như chưa có hồ sơ, ghi hỏng thì bỏ qua.
 */
public final class PlayerProfileStore {

    private final File file;

    public PlayerProfileStore(File file) {
        this.file = file;
    }

    /** Hồ sơ đã lưu, hoặc rỗng nếu chưa có hoặc file hỏng. Hồ sơ cũ thiếu trường mới vẫn đọc được. */
    public Optional<PlayerProfile> load() {
        if (!file.isFile()) {
            return Optional.empty();
        }
        try {
            String text = Files.readString(file.toPath(), StandardCharsets.UTF_8);
            // Một số trình soạn thảo (và PowerShell) ghi BOM ở đầu file; JsonReader không đọc được BOM.
            if (text.startsWith("﻿")) {
                text = text.substring(1);
            }
            JsonValue json = new JsonReader().parse(text);
            Map<String, Integer> skills = new HashMap<>();
            JsonValue skillJson = json.get("skills");
            if (skillJson != null) {
                for (JsonValue s = skillJson.child; s != null; s = s.next) {
                    skills.put(s.name, s.asInt());
                }
            }
            Progression progression = new Progression(Math.max(1, json.getInt("level", 1)),
                    Math.max(0, json.getLong("exp", 0)), Math.max(0, json.getInt("points", 0)), skills);
            PlayerProfile profile = new PlayerProfile(
                    json.getString("name", ""),
                    json.getString("hero", ""),
                    json.getFloat("x", -1f),
                    json.getFloat("y", -1f),
                    json.getInt("quest", 0),
                    json.getInt("phase", 0),
                    json.getInt("questKills", 0),
                    json.getFloat("hp", -1f),
                    json.getFloat("mp", -1f),
                    progression,
                    json.getFloat("hour", -1f));
            return Optional.of(profile);
        } catch (IOException | RuntimeException e) {
            return Optional.empty();
        }
    }

    /** Ghi hồ sơ xuống đĩa; lỗi ghi bị bỏ qua. */
    public void save(PlayerProfile profile) {
        StringBuilder skills = new StringBuilder();
        for (Map.Entry<String, Integer> e : profile.progression().skillLevels().entrySet()) {
            if (skills.length() > 0) {
                skills.append(", ");
            }
            skills.append('"').append(escape(e.getKey())).append("\": ").append(e.getValue());
        }
        String json = "{\n"
                + "  \"name\": \"" + escape(profile.name()) + "\",\n"
                + "  \"hero\": \"" + escape(profile.heroId()) + "\",\n"
                + "  \"x\": " + profile.heroX() + ",\n"
                + "  \"y\": " + profile.heroY() + ",\n"
                + "  \"quest\": " + profile.questIndex() + ",\n"
                + "  \"phase\": " + profile.questPhase() + ",\n"
                + "  \"questKills\": " + profile.questProgress() + ",\n"
                + "  \"hp\": " + vital(profile.hp()) + ",\n"
                + "  \"mp\": " + vital(profile.mp()) + ",\n"
                + "  \"hour\": " + vital(profile.dayHour()) + ",\n"
                + "  \"level\": " + profile.progression().level() + ",\n"
                + "  \"exp\": " + profile.progression().exp() + ",\n"
                + "  \"points\": " + profile.progression().skillPoints() + ",\n"
                + "  \"skills\": {" + skills + "}\n"
                + "}\n";
        try {
            File parent = file.getAbsoluteFile().getParentFile();
            if (parent != null) {
                Files.createDirectories(parent.toPath());
            }
            Files.writeString(file.toPath(), json, StandardCharsets.UTF_8);
        } catch (IOException | RuntimeException e) {
            // Không ghi được đĩa: giữ hồ sơ trong bộ nhớ đến khi thoát game.
        }
    }

    /** Máu/MP làm tròn hai chữ số thập phân để file không ghi số lẻ kiểu 64.699974 (dấu chấm cho mọi máy). */
    private static String vital(float value) {
        return String.format(java.util.Locale.ROOT, "%.2f", value);
    }

    private static String escape(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
