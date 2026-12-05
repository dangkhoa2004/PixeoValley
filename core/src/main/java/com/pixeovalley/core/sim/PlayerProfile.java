package com.pixeovalley.core.sim;

/**
 * Hồ sơ người chơi: tên, nhân vật, vị trí, tiến trình nhiệm vụ, máu/MP hiện tại, tiến trình phát triển (EXP, cấp,
 * kỹ năng) và giờ trong game. Đối tượng bất biến; mỗi thay đổi tạo một hồ sơ mới. Thuần Java.
 *
 * @param heroX         vị trí chân nhân vật theo pixel bản đồ; âm nghĩa là chưa có (đặt ở giữa bản đồ)
 * @param heroY         như {@code heroX}
 * @param questIndex    nhiệm vụ chính tuyến hiện tại (0-based)
 * @param questPhase    pha của nhiệm vụ đó, xem {@link QuestTracker}
 * @param questProgress số lần đã làm được của mục tiêu KILL hiện tại
 * @param hp            máu hiện tại; âm nghĩa là chưa có (đầy máu)
 * @param mp            MP hiện tại; âm nghĩa là chưa có (đầy MP)
 * @param progression   cấp, EXP và kỹ năng
 * @param dayHour       giờ trong game lúc lưu (0..24); âm nghĩa là chưa có (dùng giờ bắt đầu trong lighting.json)
 * @param admin         hồ sơ có quyền lệnh admin trong chat (ví dụ /tp, /summon); mặc định false
 */
public record PlayerProfile(String name, String heroId, float heroX, float heroY, int questIndex, int questPhase,
                            int questProgress, float hp, float mp, Progression progression, float dayHour,
                            boolean admin) {

    public static final int MAX_NAME_LENGTH = 16;

    public PlayerProfile {
        name = cleanName(name);
        if (name.isEmpty()) {
            throw new IllegalArgumentException("Tên người chơi không được để trống");
        }
        if (heroId == null || heroId.isBlank()) {
            throw new IllegalArgumentException("Thiếu nhân vật");
        }
        questIndex = Math.max(0, questIndex);
        questPhase = Math.max(0, Math.min(questPhase, QuestTracker.PHASE_READY));
        questProgress = Math.max(0, questProgress);
        if (progression == null) {
            progression = Progression.fresh();
        }
        if (dayHour >= 24f) {
            dayHour = dayHour % 24f;
        }
    }

    /** Hồ sơ không có quyền admin. */
    public PlayerProfile(String name, String heroId, float heroX, float heroY, int questIndex, int questPhase,
                         int questProgress, float hp, float mp, Progression progression, float dayHour) {
        this(name, heroId, heroX, heroY, questIndex, questPhase, questProgress, hp, mp, progression, dayHour, false);
    }

    /** Hồ sơ chưa lưu giờ trong game. */
    public PlayerProfile(String name, String heroId, float heroX, float heroY, int questIndex, int questPhase,
                         int questProgress, float hp, float mp, Progression progression) {
        this(name, heroId, heroX, heroY, questIndex, questPhase, questProgress, hp, mp, progression, -1f);
    }

    /** Hồ sơ không có máu/MP và tiến trình kỹ năng. */
    public PlayerProfile(String name, String heroId, float heroX, float heroY, int questIndex, int questPhase) {
        this(name, heroId, heroX, heroY, questIndex, questPhase, 0, -1f, -1f, Progression.fresh());
    }

    /** Hồ sơ mới: nhân vật đứng ở giữa bản đồ, bắt đầu từ nhiệm vụ đầu tiên, chưa có tiến trình. */
    public static PlayerProfile newPlayer(String name, String heroId) {
        return new PlayerProfile(name, heroId, -1f, -1f, 0, QuestTracker.PHASE_OFFER, 0, -1f, -1f,
                Progression.fresh());
    }

    public boolean hasPosition() {
        return heroX >= 0 && heroY >= 0;
    }

    public boolean hasVitals() {
        return hp >= 0 && mp >= 0;
    }

    public boolean hasDayHour() {
        return dayHour >= 0;
    }

    public PlayerProfile withPosition(float x, float y) {
        return new PlayerProfile(name, heroId, x, y, questIndex, questPhase, questProgress, hp, mp, progression,
                dayHour, admin);
    }

    public PlayerProfile withQuest(int index, int phase) {
        return withQuest(index, phase, 0);
    }

    public PlayerProfile withQuest(int index, int phase, int progress) {
        return new PlayerProfile(name, heroId, heroX, heroY, index, phase, progress, hp, mp, progression, dayHour,
                admin);
    }

    public PlayerProfile withVitals(float newHp, float newMp) {
        return new PlayerProfile(name, heroId, heroX, heroY, questIndex, questPhase, questProgress, newHp, newMp,
                progression, dayHour, admin);
    }

    public PlayerProfile withProgression(Progression next) {
        return new PlayerProfile(name, heroId, heroX, heroY, questIndex, questPhase, questProgress, hp, mp, next,
                dayHour, admin);
    }

    public PlayerProfile withDayHour(float hour) {
        return new PlayerProfile(name, heroId, heroX, heroY, questIndex, questPhase, questProgress, hp, mp,
                progression, hour, admin);
    }

    /** Hồ sơ với quyền admin bật hoặc tắt. */
    public PlayerProfile withAdmin(boolean value) {
        return new PlayerProfile(name, heroId, heroX, heroY, questIndex, questPhase, questProgress, hp, mp,
                progression, dayHour, value);
    }

    /**
     * Chuẩn hóa tên người nhập: chỉ giữ chữ cái a-z và chữ số 0-9 (chữ hoa đổi thành chữ thường), bỏ mọi ký tự
     * khác kể cả dấu cách và tiếng Việt, rồi giới hạn độ dài. Trả về chuỗi rỗng nếu không còn ký tự hợp lệ.
     */
    public static String cleanName(String raw) {
        if (raw == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (char ch : raw.toLowerCase(java.util.Locale.ROOT).toCharArray()) {
            if ((ch >= 'a' && ch <= 'z') || (ch >= '0' && ch <= '9')) {
                sb.append(ch);
            }
        }
        return sb.length() > MAX_NAME_LENGTH ? sb.substring(0, MAX_NAME_LENGTH) : sb.toString();
    }
}
