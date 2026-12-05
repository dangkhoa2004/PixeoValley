package com.pixeovalley.client.ui.panel;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.NinePatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Disposable;
import java.util.ArrayList;
import java.util.List;

/** Bộ ảnh giao diện của Túi đồ (khung, ô trang bị, tab, nền), nạp một lần và dùng chung cho các lần mở. */
final class BagUiSkin implements Disposable {

    private static final String LOG_TAG = "BagPanel";
    private static final String SKIN_DIR = "assets/ui";
    private static final int DETAIL_PATCH_X = 20;
    private static final int DETAIL_PATCH_Y = 38;

    final TextureRegion panelBg;
    final TextureRegion portraitFrame;
    final TextureRegion slotEquip;
    final TextureRegion slotBag;
    final TextureRegion tabFilter;
    final TextureRegion rarityGlow;
    final NinePatch detailPatch;
    final TextureRegion detailDivider;
    final TextureRegion btnAction;
    final TextureRegion pixel;
    private final List<Texture> ownedTextures;

    private BagUiSkin(TextureRegion panelBg, TextureRegion portraitFrame, TextureRegion slotEquip,
                   TextureRegion slotBag, TextureRegion tabFilter, TextureRegion rarityGlow,
                   NinePatch detailPatch, TextureRegion detailDivider, TextureRegion btnAction,
                   TextureRegion pixel, List<Texture> ownedTextures) {
        this.panelBg = panelBg;
        this.portraitFrame = portraitFrame;
        this.slotEquip = slotEquip;
        this.slotBag = slotBag;
        this.tabFilter = tabFilter;
        this.rarityGlow = rarityGlow;
        this.detailPatch = detailPatch;
        this.detailDivider = detailDivider;
        this.btnAction = btnAction;
        this.pixel = pixel;
        this.ownedTextures = ownedTextures;
    }

    static BagUiSkin loadFromFolder(String dir) {
        String base = dir.endsWith("/") ? dir : dir + "/";
        List<Texture> textures = new ArrayList<>();
        Texture empty = transparentTexture(textures);

        TextureRegion bg = new TextureRegion(loadOrEmpty(base + "bag_panel_bg2.png", textures, empty));
        TextureRegion portrait = new TextureRegion(loadOrEmpty(base + "portrait_frame.png", textures, empty));
        TextureRegion equip = new TextureRegion(loadOrEmpty(base + "slot_bag.png", textures, empty));
        TextureRegion bag = new TextureRegion(loadOrEmpty(base + "slot_equip.png", textures, empty));
        TextureRegion tab = new TextureRegion(loadOrEmpty(base + "tab_filter.png", textures, empty));
        TextureRegion glow = new TextureRegion(loadOrEmpty(base + "rarity_glow.png", textures, empty));
        NinePatch detail = buildDetailPatch(loadOrEmpty(base + "detail.png", textures, empty));
        TextureRegion divider = dividerOrnament(loadOrEmpty(base + "detail_divider.png", textures, empty));
        TextureRegion action = new TextureRegion(loadOrEmpty(base + "btn_action.png", textures, empty));
        TextureRegion pixel = new TextureRegion(solidTexture(Color.WHITE, textures));

        return new BagUiSkin(bg, portrait, equip, bag, tab, glow, detail, divider, action, pixel, textures);
    }

    private static NinePatch buildDetailPatch(Texture tex) {
        int w = tex.getWidth();
        int h = tex.getHeight();
        int px = Math.min(DETAIL_PATCH_X, Math.max(0, (w - 2) / 2));
        int py = Math.min(DETAIL_PATCH_Y, Math.max(0, (h - 2) / 2));
        return new NinePatch(tex, px, px, py, py);
    }

    private static TextureRegion dividerOrnament(Texture tex) {
        int h = tex.getHeight();
        int band = Math.max(1, Math.min(h, h * 36 / 100));
        int y = Math.max(0, (h - band) / 2);
        return new TextureRegion(tex, 0, y, tex.getWidth(), band);
    }

    private static Texture loadOrEmpty(String path, List<Texture> collector, Texture empty) {
        FileHandle file = Gdx.files.internal(path);
        if (!file.exists()) {
            Gdx.app.error(LOG_TAG, "Thiếu ảnh '" + path + "' -> không vẽ ô này.");
            return empty;
        }
        try {
            Texture tex = new Texture(file, false);
            tex.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
            collector.add(tex);
            return tex;
        } catch (RuntimeException e) {
            Gdx.app.error(LOG_TAG, "Lỗi đọc ảnh '" + path + "': " + e.getMessage());
            return empty;
        }
    }

    private static Texture transparentTexture(List<Texture> collector) {
        Pixmap pm = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        Texture tex = new Texture(pm);
        pm.dispose();
        collector.add(tex);
        return tex;
    }

    private static Texture solidTexture(Color color, List<Texture> collector) {
        Pixmap pm = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pm.setColor(color);
        pm.fill();
        Texture tex = new Texture(pm);
        pm.dispose();
        collector.add(tex);
        return tex;
    }

    @Override
    public void dispose() {
        for (Texture tex : ownedTextures) {
            tex.dispose();
        }
        ownedTextures.clear();
    }
}
