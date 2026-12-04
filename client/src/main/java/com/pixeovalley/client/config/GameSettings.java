package com.pixeovalley.client.config;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Cài đặt người chơi: âm lượng, màn hình, hiển thị. Lưu dưới dạng chuỗi key-value
 * (lớp giao diện chịu trách nhiệm ghi vào Preferences). Giá trị sai được thay bằng mặc định.
 */
public final class GameSettings {

    /** Các độ phân giải cửa sổ có thể chọn. */
    public static final int[][] RESOLUTIONS = {{1280, 720}, {1600, 900}, {1920, 1080}};
    /** Các cỡ giao diện bảng (túi đồ...), theo tỉ lệ so với cỡ lớn nhất vừa màn hình. */
    public static final double[] UI_SCALES = {0.6, 0.75, 0.9, 1.0};
    public static final String[] UI_SCALE_LABELS = {"Nhỏ", "Vừa", "Lớn", "Tối đa"};
    /** Mặc định: cỡ "Vừa". */
    public static final int DEFAULT_UI_SCALE_INDEX = 1;

    private double masterVolume = 1.0;
    private double sfxVolume = 1.0;
    private boolean fullscreen;
    private int resolutionIndex;
    private boolean vsync = true;
    private boolean showFps;
    private boolean damageNumbers = true;
    private boolean minimap = true;
    private boolean lighting = true;
    private int uiScaleIndex = DEFAULT_UI_SCALE_INDEX;

    public double masterVolume() {
        return masterVolume;
    }

    public void setMasterVolume(double value) {
        masterVolume = clamp01(value);
    }

    public double sfxVolume() {
        return sfxVolume;
    }

    public void setSfxVolume(double value) {
        sfxVolume = clamp01(value);
    }

    /** Âm lượng thực tế của hiệu ứng âm thanh: âm chính nhân âm hiệu ứng. */
    public float effectiveSfxVolume() {
        return (float) (masterVolume * sfxVolume);
    }

    public boolean fullscreen() {
        return fullscreen;
    }

    public void setFullscreen(boolean value) {
        fullscreen = value;
    }

    public int resolutionIndex() {
        return resolutionIndex;
    }

    public void setResolutionIndex(int index) {
        resolutionIndex = Math.floorMod(index, RESOLUTIONS.length);
    }

    public int width() {
        return RESOLUTIONS[resolutionIndex][0];
    }

    public int height() {
        return RESOLUTIONS[resolutionIndex][1];
    }

    public boolean vsync() {
        return vsync;
    }

    public void setVsync(boolean value) {
        vsync = value;
    }

    public boolean showFps() {
        return showFps;
    }

    public void setShowFps(boolean value) {
        showFps = value;
    }

    public boolean damageNumbers() {
        return damageNumbers;
    }

    public void setDamageNumbers(boolean value) {
        damageNumbers = value;
    }

    public boolean minimap() {
        return minimap;
    }

    public void setMinimap(boolean value) {
        minimap = value;
    }

    /** Ánh sáng ngày đêm và đèn ở thế giới chính. Tắt thì vẽ như ban ngày, nhẹ hơn cho máy yếu. */
    public boolean lighting() {
        return lighting;
    }

    public void setLighting(boolean value) {
        lighting = value;
    }

    public int uiScaleIndex() {
        return uiScaleIndex;
    }

    public void setUiScaleIndex(int index) {
        uiScaleIndex = Math.floorMod(index, UI_SCALES.length);
    }

    /** Tỉ lệ cỡ giao diện đang chọn (0..1). */
    public double uiScale() {
        return UI_SCALES[uiScaleIndex];
    }

    public String uiScaleLabel() {
        return UI_SCALE_LABELS[uiScaleIndex];
    }

    /** Chép toàn bộ giá trị từ {@code other} (dùng cho nút khôi phục mặc định). */
    public void copyFrom(GameSettings other) {
        masterVolume = other.masterVolume;
        sfxVolume = other.sfxVolume;
        fullscreen = other.fullscreen;
        resolutionIndex = other.resolutionIndex;
        vsync = other.vsync;
        showFps = other.showFps;
        damageNumbers = other.damageNumbers;
        minimap = other.minimap;
        lighting = other.lighting;
        uiScaleIndex = other.uiScaleIndex;
    }

    public Map<String, String> toMap() {
        Map<String, String> map = new LinkedHashMap<>();
        map.put("masterVolume", Double.toString(masterVolume));
        map.put("sfxVolume", Double.toString(sfxVolume));
        map.put("fullscreen", Boolean.toString(fullscreen));
        map.put("resolutionIndex", Integer.toString(resolutionIndex));
        map.put("vsync", Boolean.toString(vsync));
        map.put("showFps", Boolean.toString(showFps));
        map.put("damageNumbers", Boolean.toString(damageNumbers));
        map.put("minimap", Boolean.toString(minimap));
        map.put("lighting", Boolean.toString(lighting));
        map.put("uiScaleIndex", Integer.toString(uiScaleIndex));
        return map;
    }

    public static GameSettings fromMap(Map<String, String> map) {
        GameSettings s = new GameSettings();
        s.setMasterVolume(parseDouble(map.get("masterVolume"), 1.0));
        s.setSfxVolume(parseDouble(map.get("sfxVolume"), 1.0));
        s.setFullscreen(parseBoolean(map.get("fullscreen"), false));
        s.setResolutionIndex(parseInt(map.get("resolutionIndex"), 0));
        s.setVsync(parseBoolean(map.get("vsync"), true));
        s.setShowFps(parseBoolean(map.get("showFps"), false));
        s.setDamageNumbers(parseBoolean(map.get("damageNumbers"), true));
        s.setMinimap(parseBoolean(map.get("minimap"), true));
        s.setLighting(parseBoolean(map.get("lighting"), true));
        s.setUiScaleIndex(parseInt(map.get("uiScaleIndex"), DEFAULT_UI_SCALE_INDEX));
        return s;
    }

    private static double clamp01(double v) {
        return Math.max(0, Math.min(1, v));
    }

    private static double parseDouble(String text, double fallback) {
        try {
            double v = Double.parseDouble(text);
            return Double.isFinite(v) ? v : fallback;
        } catch (NumberFormatException | NullPointerException e) {
            return fallback;
        }
    }

    private static int parseInt(String text, int fallback) {
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException | NullPointerException e) {
            return fallback;
        }
    }

    private static boolean parseBoolean(String text, boolean fallback) {
        if (text == null) {
            return fallback;
        }
        return switch (text) {
            case "true" -> true;
            case "false" -> false;
            default -> fallback;
        };
    }
}
