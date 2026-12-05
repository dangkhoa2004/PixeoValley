package com.pixeovalley.core.data;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.pixeovalley.core.sim.MonsterDef;
import com.pixeovalley.core.sim.QuestDef;
import com.pixeovalley.core.sim.ZoneDef;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.DataFormatException;
import java.util.zip.Inflater;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Kiểm tra dữ liệu thế giới trên chính overworld.tmx: vùng nằm trên đất liền, điểm đặt quái nằm trong vùng của nó
 * và không ở dưới nước, và độ khó các vùng tăng dần theo thứ tự chuỗi nhiệm vụ dẫn người chơi tới.
 */
class WorldMapDataTest {

    private static final int TILE = 16;
    private static final Pattern MAP = Pattern.compile("<map [^>]*\\bwidth=\"(\\d+)\" height=\"(\\d+)\"");
    private static final Pattern WATER_GROUND = Pattern.compile(
            "name=\"Water Biome\".*?name=\"Ground\"[^>]*>\\s*<data encoding=\"base64\" compression=\"zlib\">\\s*(\\S+)",
            Pattern.DOTALL);
    /** Mỗi object trong Tiled và các thuộc tính của nó; thứ tự thuộc tính không cố định nên đọc theo tên. */
    private static final Pattern OBJECT = Pattern.compile("<object [^>]*>(.*?)</object>", Pattern.DOTALL);
    private static final Pattern PROPERTY = Pattern.compile("<property name=\"([^\"]+)\" value=\"([^\"]*)\"/>");

    /** Điểm đặt quái: vị trí (wx, wy) và tên quái, vùng lấy từ các property của object có property monster. */
    private record Spawn(float x, float y, String monster, String zone) {
    }

    private static List<Spawn> spawns() {
        List<Spawn> out = new ArrayList<>();
        Matcher object = OBJECT.matcher(tmx);
        while (object.find()) {
            Map<String, String> props = new HashMap<>();
            Matcher p = PROPERTY.matcher(object.group(1));
            while (p.find()) {
                props.put(p.group(1), p.group(2));
            }
            if (props.containsKey("monster")) {
                out.add(new Spawn(Float.parseFloat(props.get("wx")), Float.parseFloat(props.get("wy")),
                        props.get("monster"), props.get("zone")));
            }
        }
        return out;
    }

    private static GameData data;
    private static String tmx;
    private static int width;
    private static int height;
    private static int[] water;

    @BeforeAll
    static void load() throws IOException, DataFormatException {
        data = GameData.load(path -> {
            try {
                return Files.readString(Path.of(path));
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
        });
        tmx = Files.readString(Path.of("assets/maps/overworld.tmx"));
        Matcher m = MAP.matcher(tmx);
        assertTrue(m.find());
        width = Integer.parseInt(m.group(1));
        height = Integer.parseInt(m.group(2));
        Matcher w = WATER_GROUND.matcher(tmx);
        assertTrue(w.find(), "không tìm thấy lớp Ground của Water Biome");
        Inflater inflater = new Inflater();
        inflater.setInput(Base64.getDecoder().decode(w.group(1)));
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[1 << 16];
        while (!inflater.finished()) {
            out.write(buf, 0, inflater.inflate(buf));
        }
        ByteBuffer bytes = ByteBuffer.wrap(out.toByteArray()).order(ByteOrder.LITTLE_ENDIAN);
        water = new int[width * height];
        bytes.asIntBuffer().get(water);
    }

    /** Ô tại tọa độ game (gốc dưới-trái) là nước hoặc ngoài bản đồ. */
    private static boolean wet(double wx, double wy) {
        int tx = (int) Math.floor(wx / TILE);
        int ty = (int) Math.floor((height * TILE - wy) / TILE);
        return tx < 0 || ty < 0 || tx >= width || ty >= height || water[ty * width + tx] != 0;
    }

    @Test
    void zonesAreMostlyLand() {
        List<String> flooded = new ArrayList<>();
        for (ZoneDef z : data.zones()) {
            int cells = 0;
            int land = 0;
            for (float x = z.x(); x < z.x() + z.w(); x += TILE) {
                for (float y = z.y(); y < z.y() + z.h(); y += TILE) {
                    cells++;
                    land += wet(x, y) ? 0 : 1;
                }
            }
            if (land < cells * 0.9) {
                flooded.add(z.id() + " " + (100 * land / cells) + "% đất");
            }
        }
        assertTrue(flooded.isEmpty(), "Vùng phải có ít nhất 90% đất: " + flooded);
    }

    @Test
    void monsterSpawnsAreOnLandInsideTheirZone() {
        Map<String, ZoneDef> zones = new LinkedHashMap<>();
        data.zones().forEach(z -> zones.put(z.id(), z));
        List<String> bad = new ArrayList<>();
        List<Spawn> spawns = spawns();
        int count = 0;
        for (Spawn sp : spawns) {
            count++;
            ZoneDef zone = zones.get(sp.zone());
            if (zone == null || !zone.contains(sp.x(), sp.y())) {
                bad.add(sp.monster() + " ngoài vùng " + sp.zone());
            } else if (wet(sp.x(), sp.y())) {
                bad.add(sp.monster() + " dưới nước ở " + sp.zone());
            }
        }
        assertTrue(count > 50, "đọc được quá ít điểm đặt quái: " + count);
        assertTrue(count > 0, "không đọc được điểm đặt quái nào");
        assertTrue(bad.isEmpty(), "Điểm đặt quái sai: " + bad);
    }

    @Test
    void zoneDifficultyRisesAlongTheQuestChain() {
        Map<String, Integer> exp = new LinkedHashMap<>();
        data.monsters().forEach(md -> exp.put(md.id(), md.exp()));
        Map<String, List<Integer>> zoneExp = new LinkedHashMap<>();
        for (Spawn sp : spawns()) {
            zoneExp.computeIfAbsent(sp.zone(), k -> new ArrayList<>()).add(exp.get(sp.monster()));
        }
        List<String> order = new ArrayList<>();
        for (QuestDef q : data.quests()) {
            QuestDef.Objective o = q.objective();
            boolean zoneTarget = o.type() == QuestDef.Objective.Type.KILL || o.type() == QuestDef.Objective.Type.VISIT;
            if (zoneTarget && zoneExp.containsKey(o.target()) && !order.contains(o.target())) {
                order.add(o.target());
            }
        }
        double previous = 0;
        for (String zone : order) {
            double avg = zoneExp.get(zone).stream().mapToInt(Integer::intValue).average().orElse(0);
            assertTrue(avg >= previous, "Vùng " + zone + " (EXP trung bình " + avg + ") dễ hơn vùng trước ("
                    + previous + ") dù nhiệm vụ dẫn tới sau: " + order);
            previous = avg;
        }
        MonsterDef weakest = data.monsters().stream().min((a, b) -> a.exp() - b.exp()).orElseThrow();
        assertTrue(zoneExp.getOrDefault("zone_training", List.of()).stream().allMatch(e -> e <= weakest.exp() + 2),
                "Khu luyện tập chỉ nên có quái yếu nhất");
    }
}
