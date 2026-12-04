package com.pixeovalley.core.sim;

/**
 * Hồ sơ người chơi: tên, nhân vật, vị trí, tiến trình nhiệm vụ, máu/MP hiện tại và tiến trình
 * phát triển (EXP, cấp, kỹ năng). Đối tượng bất biến; mỗi thay đổi tạo một hồ sơ mới. Thuần Java.
 *
 * @param heroX         vị trí chân nhân vật theo pixel bản đồ; âm nghĩa là chưa có (đặt ở giữa bản đồ)
 * @param heroY         như {@code heroX}
 * @param questIndex    nhiệm vụ chính tuyến hiện tại (0-based)
 * @param questPhase    pha của nhiệm vụ đó, xem {@link QuestTracker}
 * @param questProgress số lần đã làm được của mục tiêu KILL hiện tại
 * @param hp            máu hiện tại; âm nghĩa là chưa có (đầy máu)
 * @param mp            MP hiện tại; âm nghĩa là chưa có (đầy MP)
 * @param progression   cấp, EXP và kỹ năng
 */
public record PlayerProfile(String name, String heroId, float heroX, float heroY, int questIndex, int questPhase,
                            int questProgress, float hp, float mp, Progression progression) {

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

    public PlayerProfile withPosition(float x, float y) {
        return new PlayerProfile(name, heroId, x, y, questIndex, questPhase, questProgress, hp, mp,
                progression);
    }

    public PlayerProfile withQuest(int index, int phase) {
        return withQuest(index, phase, 0);
    }

    public PlayerProfile withQuest(int index, int phase, int progress) {
        return new PlayerProfile(name, heroId, heroX, heroY, index, phase, progress, hp, mp, progression);
    }

    public PlayerProfile withVitals(float newHp, float newMp) {
        return new PlayerProfile(name, heroId, heroX, heroY, questIndex, questPhase, questProgress, newHp,
                newMp, progression);
    }

    public PlayerProfile withProgression(Progression next) {
        return new PlayerProfile(name, heroId, heroX, heroY, questIndex, questPhase, questProgress, hp, mp,
                next);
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
