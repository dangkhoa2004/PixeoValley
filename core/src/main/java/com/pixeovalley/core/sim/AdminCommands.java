package com.pixeovalley.core.sim;

import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Lệnh gõ trong chat (bắt đầu bằng "/"). {@code /help} ai cũng dùng được; các lệnh còn lại chỉ chạy khi
 * người chơi ở chế độ admin.
 *
 * <p>Tọa độ của {@code /tp} khớp với dòng tọa độ trên HUD: X tính từ mép trái, Y tính từ mép trên, mỗi ô 16 px.
 *
 * <p>Thuần Java: nhận {@link OverworldRun} và chỉ gọi các hàm admin của nó, không đụng tới libGDX.
 */
public final class AdminCommands {

    /** Ký tự mở đầu một lệnh. */
    public static final String PREFIX = "/";
    /** Biến môi trường bật chế độ admin khi khởi động game, ví dụ {@code PIXEOVALLEY_ADMIN=1}. */
    public static final String ENV_VAR = "PIXEOVALLEY_ADMIN";

    /** Kết quả một lệnh: {@code ok} là false thì nội dung là thông báo lỗi. */
    public record Reply(boolean ok, String text) {
    }

    /** Tên lệnh theo thứ tự hiển thị trong /help; giá trị {@code true} nghĩa là lệnh chỉ dành cho admin. */
    private static final Map<String, Boolean> COMMANDS = new LinkedHashMap<>();

    static {
        COMMANDS.put("help", false);
        COMMANDS.put("tp", true);
        COMMANDS.put("summon", true);
        COMMANDS.put("heal", true);
        COMMANDS.put("gold", true);
        COMMANDS.put("exp", true);
        COMMANDS.put("killall", true);
    }

    private final Map<String, MonsterDef> monsters = new LinkedHashMap<>();

    /** @param defs mọi loại quái có thể triệu hồi, tra theo mã {@link MonsterDef#id()} */
    public AdminCommands(Collection<MonsterDef> defs) {
        for (MonsterDef def : defs) {
            monsters.put(def.id(), def);
        }
    }

    /** Chế độ admin có bật không, theo giá trị biến môi trường (null hoặc chuỗi lạ thì tắt). */
    public static boolean enabled(String envValue) {
        if (envValue == null) {
            return false;
        }
        String v = envValue.trim().toLowerCase(Locale.ROOT);
        return v.equals("1") || v.equals("true") || v.equals("yes") || v.equals("on");
    }

    /** Dòng chat có phải là lệnh không (bắt đầu bằng "/" sau khi cắt khoảng trắng). */
    public static boolean isCommand(String line) {
        return line != null && line.trim().startsWith(PREFIX);
    }

    /** Chạy lệnh {@code line} (ví dụ "/tp 10 20") trên màn thế giới {@code run}. */
    public Reply execute(String line, OverworldRun run, boolean admin) {
        String body = line == null ? "" : line.trim();
        if (body.startsWith(PREFIX)) {
            body = body.substring(PREFIX.length());
        }
        String[] parts = body.isEmpty() ? new String[0] : body.split("\\s+");
        if (parts.length == 0) {
            return fail("Gõ /help để xem danh sách lệnh.");
        }
        String name = parts[0].toLowerCase(Locale.ROOT);
        String[] args = Arrays.copyOfRange(parts, 1, parts.length);
        Boolean needsAdmin = COMMANDS.get(name);
        if (needsAdmin == null) {
            return fail("Không có lệnh /" + name + ". Gõ /help để xem danh sách lệnh.");
        }
        if (name.equals("help")) {
            return help(admin);
        }
        if (!admin) {
            return fail("Lệnh /" + name + " chỉ dùng được ở chế độ admin.");
        }
        return switch (name) {
            case "tp" -> teleport(args, run);
            case "summon" -> summon(args, run);
            case "heal" -> heal(args, run);
            case "gold" -> grantGold(args, run);
            case "exp" -> grantExp(args, run);
            case "killall" -> killAll(args, run);
            default -> fail("Không có lệnh /" + name + ".");
        };
    }

    private static Reply help(boolean admin) {
        if (!admin) {
            return ok("Lệnh: /help. Các lệnh admin cần bật chế độ admin (biến " + ENV_VAR + "=1).");
        }
        return ok("Lệnh: /help · /tp x y · /summon mã [số] · /heal · /gold số · /exp số · /killall");
    }

    /** /tp x y: X từ mép trái, Y từ mép trên, theo ô 16 px như HUD. */
    private static Reply teleport(String[] args, OverworldRun run) {
        if (args.length != 2) {
            return fail("Cú pháp: /tp x y (X từ trái, Y từ trên)");
        }
        Integer tx = parseInt(args[0]);
        Integer ty = parseInt(args[1]);
        if (tx == null || ty == null) {
            return fail("Tọa độ phải là số nguyên.");
        }
        int tilesW = (int) (run.mapWidth() / WorldMonster.TILE);
        int tilesH = (int) (run.mapHeight() / WorldMonster.TILE);
        if (tx < 0 || tx >= tilesW || ty < 0 || ty >= tilesH) {
            return fail("Ngoài bản đồ: X từ 0 đến " + (tilesW - 1) + ", Y từ 0 đến " + (tilesH - 1) + ".");
        }
        float px = (tx + 0.5f) * WorldMonster.TILE;
        // Trên HUD Y đếm từ trên xuống, còn mô phỏng đếm từ dưới lên.
        float py = (tilesH - 1 - ty + 0.5f) * WorldMonster.TILE;
        run.teleport(px, py);
        return ok("Đã dịch chuyển tới X: " + tx + ", Y: " + ty + ".");
    }

    /** /summon mã [số]: triệu hồi quái đúng mã trong monsters.json. */
    private Reply summon(String[] args, OverworldRun run) {
        if (args.length < 1 || args.length > 2) {
            return fail("Cú pháp: /summon mã [số lượng]");
        }
        MonsterDef def = monsters.get(args[0]);
        if (def == null) {
            return fail("Không có quái mã \"" + args[0] + "\". Mã hợp lệ: " + String.join(", ", monsters.keySet()));
        }
        int count = 1;
        if (args.length == 2) {
            Integer parsed = parseInt(args[1]);
            if (parsed == null || parsed < 1) {
                return fail("Số lượng phải là số nguyên dương.");
            }
            count = parsed;
        }
        int done = run.summon(def, count);
        return ok("Đã triệu hồi " + done + " × " + def.name() + ".");
    }

    private static Reply heal(String[] args, OverworldRun run) {
        if (args.length != 0) {
            return fail("Cú pháp: /heal");
        }
        run.fullRestore();
        return ok("Đã hồi đầy máu và MP.");
    }

    private static Reply grantGold(String[] args, OverworldRun run) {
        Long amount = positiveLong(args);
        if (amount == null) {
            return fail("Cú pháp: /gold số (số nguyên dương)");
        }
        run.grantGold(amount);
        return ok("Đã cộng " + amount + " vàng.");
    }

    private static Reply grantExp(String[] args, OverworldRun run) {
        Long amount = positiveLong(args);
        if (amount == null) {
            return fail("Cú pháp: /exp số (số nguyên dương)");
        }
        run.grantExp(amount);
        return ok("Đã cộng " + amount + " EXP.");
    }

    private static Reply killAll(String[] args, OverworldRun run) {
        if (args.length != 0) {
            return fail("Cú pháp: /killall");
        }
        int count = run.clearMonsters();
        return ok("Đã hạ " + count + " quái đang sống (không thưởng).");
    }

    private static Long positiveLong(String[] args) {
        if (args.length != 1) {
            return null;
        }
        try {
            long v = Long.parseLong(args[0]);
            return v > 0 ? v : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static Integer parseInt(String text) {
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static Reply ok(String text) {
        return new Reply(true, text);
    }

    private static Reply fail(String text) {
        return new Reply(false, text);
    }
}
