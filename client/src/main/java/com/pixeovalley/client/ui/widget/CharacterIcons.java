package com.pixeovalley.client.ui.widget;

import com.pixeovalley.client.asset.GameAssets;
import com.pixeovalley.client.ui.panel.CharacterPanel;


/**
 * Bộ icon pixel 16x16 của bảng Nhân vật, nạp từ PNG trong assets/ui/icons: bốn icon tab, bốn bóng nghề nghiệp và
 * ổ khóa. Bóng nghề là ảnh trắng, màu được nhân khi vẽ. Thiếu file nào thì icon đó trong suốt.
 */
public final class CharacterIcons {

    private final PixelIcon[] tabs;
    private final PixelIcon[] silhouettes;
    private final PixelIcon lock;

    public CharacterIcons(GameAssets assets) {
        String dir = "ui/icons/";
        // Thứ tự khớp với CharacterPanel.Tab: Kỹ năng (lửa), Tiềm năng (ngọc), Cấp bậc (vương miện), Nghề nghiệp (đe).
        tabs = new PixelIcon[] {
                new PixelIcon(assets.pixelImage(dir + "tab_flame.png")),
                new PixelIcon(assets.pixelImage(dir + "tab_gem.png")),
                new PixelIcon(assets.pixelImage(dir + "tab_crown.png")),
                new PixelIcon(assets.pixelImage(dir + "tab_anvil.png"))};
        // Bóng nghề theo thứ tự Thợ Rèn, Giả Kim Thuật, Thợ Săn, Khai Khoáng (xem CharacterPanel.CLASSES).
        silhouettes = new PixelIcon[] {
                new PixelIcon(assets.pixelImage(dir + "silhouette_smith.png")),
                new PixelIcon(assets.pixelImage(dir + "silhouette_alchemist.png")),
                new PixelIcon(assets.pixelImage(dir + "silhouette_hunter.png")),
                new PixelIcon(assets.pixelImage(dir + "silhouette_miner.png"))};
        lock = new PixelIcon(assets.pixelImage(dir + "icon_lock.png"));
    }

    /** Icon của tab thứ {@code index} (theo thứ tự {@code CharacterPanel.Tab}). */
    public PixelIcon tab(int index) {
        return tabs[index];
    }

    /** Bóng đen của nghề thứ {@code index}; nhân màu khi vẽ. */
    public PixelIcon silhouette(int index) {
        return silhouettes[index];
    }

    public PixelIcon lock() {
        return lock;
    }
}
