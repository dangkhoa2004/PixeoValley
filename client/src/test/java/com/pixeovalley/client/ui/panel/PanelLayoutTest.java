package com.pixeovalley.client.ui.panel;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import com.pixeovalley.client.config.Action;
import com.pixeovalley.core.sim.EquipSlot;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Kiểm tra hình học các bảng UI: mọi ô bấm được nằm trong khung bảng và các ô cùng nhóm không chồng nhau, ở vài
 * độ phân giải màn hình thường gặp. Chỉ dùng hàm hình học tĩnh, không cần OpenGL.
 */
class PanelLayoutTest {

    private static final float EPS = 0.01f;

    @ParameterizedTest
    @CsvSource({"1280, 720", "1600, 900", "1920, 1080"})
    void forgePanel(float w, float h) {
        float[] p = ForgePanel.panelRect(w, h);
        insideScreen(p, w, h);
        List<float[]> tabs = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            tabs.add(ForgePanel.tabRect(w, h, i));
        }
        List<float[]> rows = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            rows.add(ForgePanel.listRect(p, i));
        }
        List<float[]> slots = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            slots.add(ForgePanel.slotRect(p, 4, i));
        }
        List<float[]> all = new ArrayList<>(tabs);
        all.addAll(rows);
        all.addAll(slots);
        all.add(ForgePanel.targetRect(p));
        all.add(ForgePanel.actionRect(p));
        allInside(all, p, "lò rèn");
        noOverlap(all, "lò rèn");
    }

    @ParameterizedTest
    @CsvSource({"1280, 720", "1600, 900", "1920, 1080"})
    void characterPanel(float w, float h) {
        float[] p = CharacterPanel.panelRect(w, h);
        insideScreen(p, w, h);
        List<float[]> tabs = new ArrayList<>();
        for (int i = 0; i < CharacterPanel.Tab.values().length; i++) {
            tabs.add(CharacterPanel.tabRect(w, h, i));
        }
        float[] button = CharacterPanel.buttonRect(w, h);

        // Mỗi tab: các ô nội dung + hàng tab + nút học, không chồng nhau.
        List<float[]> skills = new ArrayList<>(tabs);
        for (int i = 0; i < 6; i++) {
            skills.add(CharacterPanel.skillRect(p, i));
        }
        check(skills, p, "tab kỹ năng");

        List<float[]> potential = new ArrayList<>(tabs);
        for (int i = 0; i < 4; i++) {
            potential.add(CharacterPanel.potentialRowRect(p, i));
        }
        check(potential, p, "tab tiềm năng");
        for (int i = 0; i < 4; i++) {
            float[] row = CharacterPanel.potentialRowRect(p, i);
            allInside(List.of(CharacterPanel.plusRect(p, i)), row, "nút + trong dòng " + i);
        }

        List<float[]> classes = new ArrayList<>(tabs);
        for (int i = 0; i < 4; i++) {
            classes.add(CharacterPanel.classCardRect(p, i));
        }
        classes.add(button);
        check(classes, p, "tab nghề nghiệp");
    }

    @ParameterizedTest
    @CsvSource({"1280, 720", "1600, 900", "1920, 1080"})
    void settingsPanelFitsEveryAction(float w, float h) {
        SettingsPanel.Geo g = SettingsPanel.geo(w, h);
        float[] p = {g.px(), g.py(), g.pw(), g.ph()};
        insideScreen(p, w, h);
        List<float[]> items = new ArrayList<>();
        for (int i = 0; i < SettingsPanel.Setting.values().length; i++) {
            items.add(SettingsPanel.settingRect(g, i));
        }
        for (int a = 0; a < Action.values().length; a++) {
            items.add(SettingsPanel.actionRect(g, a));
        }
        items.add(SettingsPanel.resetRect(g));
        check(items, p, "cài đặt");
    }

    @ParameterizedTest
    @CsvSource({"1280, 720, 1", "1920, 1080, 1", "1280, 720, 0.6"})
    void bagPanel(float w, float h, float size) {
        insideScreen(BagPanel.screenRect(w, h, size), w, h);
        float[] p = {0, 0, BagPanel.DESIGN_W, BagPanel.DESIGN_H};
        List<float[]> items = new ArrayList<>();
        for (EquipSlot slot : EquipSlot.values()) {
            items.add(BagPanel.slotRect(p, slot));
        }
        items.add(BagPanel.portraitRect(p));
        items.add(BagPanel.equipRect(p));
        items.add(BagPanel.discardRect(p));
        items.add(BagPanel.closeRect(p));
        for (int r = 0; r < 2; r++) {
            for (int c = 0; c < 4; c++) {
                items.add(BagPanel.cellRect(p, r, c));
            }
        }
        check(items, p, "túi đồ");
    }

    private static void check(List<float[]> rects, float[] panel, String what) {
        allInside(rects, panel, what);
        noOverlap(rects, what);
    }

    private static void insideScreen(float[] r, float w, float h) {
        allInside(List.of(r), new float[] {0, 0, w, h}, "màn hình " + w + "x" + h);
    }

    private static void allInside(List<float[]> rects, float[] box, String what) {
        for (int i = 0; i < rects.size(); i++) {
            float[] r = rects.get(i);
            boolean ok = r[0] >= box[0] - EPS && r[1] >= box[1] - EPS && r[0] + r[2] <= box[0] + box[2] + EPS
                    && r[1] + r[3] <= box[1] + box[3] + EPS && r[2] > 0 && r[3] > 0;
            assertTrue(ok, what + ": ô " + i + " " + str(r) + " ra ngoài khung " + str(box));
        }
    }

    private static void noOverlap(List<float[]> rects, String what) {
        for (int i = 0; i < rects.size(); i++) {
            for (int j = i + 1; j < rects.size(); j++) {
                float[] a = rects.get(i);
                float[] b = rects.get(j);
                boolean overlap = a[0] < b[0] + b[2] - EPS && b[0] < a[0] + a[2] - EPS
                        && a[1] < b[1] + b[3] - EPS && b[1] < a[1] + a[3] - EPS;
                if (overlap) {
                    fail(what + ": ô " + i + " " + str(a) + " chồng ô " + j + " " + str(b));
                }
            }
        }
    }

    private static String str(float[] r) {
        return String.format("[%.0f,%.0f %.0fx%.0f]", r[0], r[1], r[2], r[3]);
    }
}
