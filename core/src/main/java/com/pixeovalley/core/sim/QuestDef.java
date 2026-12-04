package com.pixeovalley.core.sim;

import java.util.List;

/**
 * Nhiệm vụ chính tuyến. Người giao là {@code giver}. Mục tiêu:
 * nói chuyện với một NPC ({@link Objective.Type#TALK}), đến một vùng ({@link Objective.Type#VISIT}),
 * hoặc tiêu diệt một số quái trong một vùng ({@link Objective.Type#KILL}). Hoàn thành mục tiêu rồi quay lại
 * người giao để nhận thưởng vàng và EXP.
 *
 * @param exp EXP thưởng khi hoàn thành
 */
public record QuestDef(String id, String act, String giver, String title, List<String> offer, Objective objective,
                       List<String> done, long gold, int exp) {

    public QuestDef {
        offer = List.copyOf(offer);
        done = List.copyOf(done);
        if (exp < 0) {
            throw new IllegalArgumentException("exp không được âm: " + id);
        }
    }

    /** Nhiệm vụ không có EXP thưởng. */
    public QuestDef(String id, String act, String giver, String title, List<String> offer, Objective objective,
                    List<String> done, long gold) {
        this(id, act, giver, title, offer, objective, done, gold, 0);
    }

    /**
     * Mục tiêu. {@code target} là id NPC (TALK) hoặc id vùng (VISIT, KILL); {@code count} là số lần cần làm
     * (chỉ dùng với KILL); {@code text} là dòng hiển thị ở HUD.
     */
    public record Objective(Type type, String target, int count, String text) {

        public enum Type { TALK, VISIT, KILL }

        public Objective {
            if (count < 1) {
                throw new IllegalArgumentException("count phải tối thiểu là 1");
            }
        }

        /** Mục tiêu một lần (TALK hoặc VISIT). */
        public Objective(Type type, String target, String text) {
            this(type, target, 1, text);
        }
    }
}
