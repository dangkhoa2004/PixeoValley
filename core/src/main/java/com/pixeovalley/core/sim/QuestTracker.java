package com.pixeovalley.core.sim;

import java.util.List;
import java.util.Optional;

/**
 * Tiến trình nhiệm vụ chính tuyến. Nhiệm vụ đi theo thứ tự; mỗi nhiệm vụ có 3 pha:
 * {@link #PHASE_OFFER} (chưa nhận, nói chuyện với người giao để nhận), {@link #PHASE_ACTIVE} (đang làm mục tiêu),
 * {@link #PHASE_READY} (đã xong mục tiêu, quay lại người giao để nhận thưởng).
 * Với mục tiêu KILL, {@link #progress()} đếm số quái đã hạ trong vùng mục tiêu; với COLLECT, số nguyên liệu đang có.
 */
public final class QuestTracker {

    public static final int PHASE_OFFER = 0;
    public static final int PHASE_ACTIVE = 1;
    public static final int PHASE_READY = 2;

    /** Kết quả của một tương tác hoặc sự kiện: để giao diện chọn thông báo phù hợp. */
    public enum Event { NONE, ACCEPTED, PROGRESS, OBJECTIVE_DONE, COMPLETED }

    private final List<QuestDef> quests;
    private int index;
    private int phase;
    private int progress;

    public QuestTracker(List<QuestDef> quests, int index, int phase) {
        this(quests, index, phase, 0);
    }

    public QuestTracker(List<QuestDef> quests, int index, int phase, int progress) {
        this.quests = List.copyOf(quests);
        this.index = Math.max(0, Math.min(index, this.quests.size()));
        this.phase = index >= this.quests.size() ? PHASE_OFFER : Math.max(PHASE_OFFER, Math.min(phase, PHASE_READY));
        this.progress = Math.max(0, progress);
    }

    public int index() {
        return index;
    }

    public int phase() {
        return phase;
    }

    /** Số lần đã làm được của mục tiêu KILL hiện tại. */
    public int progress() {
        return progress;
    }

    public boolean allDone() {
        return index >= quests.size();
    }

    public Optional<QuestDef> current() {
        return allDone() ? Optional.empty() : Optional.of(quests.get(index));
    }

    /** Nói chuyện với NPC {@code npcId}. */
    public Event talk(String npcId) {
        Optional<QuestDef> current = current();
        if (current.isEmpty()) {
            return Event.NONE;
        }
        QuestDef q = current.get();
        if (phase == PHASE_OFFER && q.giver().equals(npcId)) {
            phase = PHASE_ACTIVE;
            progress = 0;
            return Event.ACCEPTED;
        }
        if (phase == PHASE_ACTIVE && q.objective().type() == QuestDef.Objective.Type.TALK
                && q.objective().target().equals(npcId)) {
            phase = PHASE_READY;
            return Event.OBJECTIVE_DONE;
        }
        if (phase == PHASE_READY && q.giver().equals(npcId)) {
            return complete();
        }
        return Event.NONE;
    }

    /** Hero vào vùng {@code zoneId}. */
    public Event enterZone(String zoneId) {
        Optional<QuestDef> current = current();
        if (current.isEmpty() || phase != PHASE_ACTIVE) {
            return Event.NONE;
        }
        QuestDef.Objective obj = current.get().objective();
        if (obj.type() == QuestDef.Objective.Type.VISIT && obj.target().equals(zoneId)) {
            phase = PHASE_READY;
            return Event.OBJECTIVE_DONE;
        }
        return Event.NONE;
    }

    /** Một quái trong vùng {@code zoneId} vừa chết. */
    public Event onKill(String zoneId) {
        Optional<QuestDef> current = current();
        if (current.isEmpty() || phase != PHASE_ACTIVE) {
            return Event.NONE;
        }
        QuestDef.Objective obj = current.get().objective();
        if (obj.type() != QuestDef.Objective.Type.KILL || !obj.target().equals(zoneId)) {
            return Event.NONE;
        }
        progress = Math.min(obj.count(), progress + 1);
        if (progress >= obj.count()) {
            phase = PHASE_READY;
            return Event.OBJECTIVE_DONE;
        }
        return Event.PROGRESS;
    }

    /**
     * Kho nguyên liệu thay đổi: với mục tiêu COLLECT, đủ số lượng thì sang pha xong, chưa đủ thì cập nhật tiến trình.
     * Nguyên liệu không bị tiêu hao khi nộp, nên hero có thể bỏ thêm đồ đi sau khi đã đủ.
     */
    public Event onMaterials(java.util.Map<String, Integer> materials) {
        Optional<QuestDef> current = current();
        if (current.isEmpty() || phase != PHASE_ACTIVE) {
            return Event.NONE;
        }
        QuestDef.Objective obj = current.get().objective();
        if (obj.type() != QuestDef.Objective.Type.COLLECT) {
            return Event.NONE;
        }
        int have = materials.getOrDefault(obj.target(), 0);
        int next = Math.min(obj.count(), have);
        if (have >= obj.count()) {
            progress = obj.count();
            phase = PHASE_READY;
            return Event.OBJECTIVE_DONE;
        }
        if (next == progress) {
            return Event.NONE;
        }
        progress = next;
        return Event.PROGRESS;
    }

    private Event complete() {
        index++;
        phase = PHASE_OFFER;
        progress = 0;
        return Event.COMPLETED;
    }
}
