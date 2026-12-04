package com.pixeovalley.client.asset;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator.FreeTypeFontParameter;
import com.badlogic.gdx.utils.Disposable;
import com.pixeovalley.core.sim.MonsterDef;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Bộ nhớ đệm tài nguyên hình ảnh và font. Mọi texture/sprite được tải một lần rồi dùng lại.
 * Chỉ tạo đối tượng libGDX khi đã có context đồ họa, nên phải gọi trong {@code create()}.
 */
public final class GameAssets implements Disposable {

    private static final String LOG_TAG = "GameAssets";

    /** Ký tự tiếng Việt cần có trong font để hiển thị tên và mô tả. */
    private static final String VIETNAMESE_CHARS =
            "·ÀÁÂÃÈÉÊÌÍÒÓÔÕÙÚÝàáâãèéêìíòóôõùúýĂăĐđĨĩŨũƠơƯưẠạẢảẤấẦầẨẩẪẫẬậẮắẰằẲẳẴẵẶặẸẹẺẻẼẽẾếỀềỂểỄễỆệỈỉỊịỌọỎỏỐốỒồỔổỖỗỘộỚớỜờỞởỠỡỢợỤụỦủỨứỪừỬửỮữỰựỲỳỴỵỶỷỸỹ";

    private final Map<String, AnimatedSprite> sprites = new HashMap<>();
    private final Map<String, Texture> textures = new HashMap<>();
    private final Map<Integer, BitmapFont> fonts = new HashMap<>();
    private final Map<Integer, BitmapFont> titleFonts = new HashMap<>();
    private final Map<String, Sound> sounds = new HashMap<>();
    /** Khóa ảnh đã báo thiếu/lỗi, để mỗi file chỉ ghi log một lần. */
    private final Set<String> reportedMissing = new HashSet<>();
    private Texture transparent;

    public AnimatedSprite sprite(String path) {
        return sprites.computeIfAbsent(path, p -> AnimatedSprite.load("assets/" + p));
    }

    public AnimatedSprite monster(MonsterDef def) {
        return sprite(def.sprite());
    }

    /** Ảnh PNG (icon kỹ năng, hiệu ứng...) được lọc Linear để thu nhỏ mượt. */
    public TextureRegion image(String path) {
        return loadRegion(path, Texture.TextureFilter.Linear, path);
    }

    /** Ảnh pixel art (icon trang bị): lọc Nearest để giữ cạnh pixel khi phóng to. */
    public TextureRegion pixelImage(String path) {
        return loadRegion(path, Texture.TextureFilter.Nearest, "pixel:" + path);
    }

    /**
     * Nạp ảnh từ assets/ và cache lại. Nếu thiếu file hoặc file lỗi thì ghi log một lần và trả về vùng trong suốt
     * (không vẽ gì), để game không crash.
     */
    private TextureRegion loadRegion(String path, Texture.TextureFilter filter, String key) {
        Texture cached = textures.get(key);
        if (cached != null) {
            return new TextureRegion(cached);
        }
        if (reportedMissing.contains(key)) {
            return new TextureRegion(transparentTexture());
        }
        FileHandle file = Gdx.files.internal("assets/" + path);
        if (!file.exists()) {
            reportMissing(key, "không tìm thấy file assets/" + path);
            return new TextureRegion(transparentTexture());
        }
        try {
            Texture texture = new Texture(file);
            texture.setFilter(filter, filter);
            textures.put(key, texture);
            return new TextureRegion(texture);
        } catch (RuntimeException e) {
            reportMissing(key, "lỗi đọc ảnh assets/" + path + ": " + e.getMessage());
            return new TextureRegion(transparentTexture());
        }
    }

    private void reportMissing(String key, String reason) {
        reportedMissing.add(key);
        Gdx.app.error(LOG_TAG, "Bỏ qua ảnh '" + key + "': " + reason + " -> không vẽ ô này.");
    }

    /** Vùng 1x1 trong suốt, dùng thay cho ảnh bị thiếu. */
    private Texture transparentTexture() {
        if (transparent == null) {
            Pixmap pm = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
            transparent = new Texture(pm);
            pm.dispose();
        }
        return transparent;
    }

    /** Âm thanh ngắn (WAV) được nạp một lần rồi dùng lại; đường dẫn tương đối với assets/. */
    public Sound sound(String path) {
        return sounds.computeIfAbsent(path, p -> Gdx.audio.newSound(Gdx.files.internal("assets/" + p)));
    }

    /** Font dùng cho toàn bộ giao diện và chữ trong trận. */
    private static final String FONT_PATH = "assets/fonts/SVN-Determination Sans.ttf";

    public BitmapFont font(int size) {
        return fonts.computeIfAbsent(size, s -> generate(s, FreeTypeFontGenerator.DEFAULT_CHARS + VIETNAMESE_CHARS));
    }

    /** Font tiêu đề, cùng bộ ký tự tiếng Việt với font thường (tiêu đề cũng có thể chứa chữ có dấu). */
    public BitmapFont titleFont(int size) {
        return titleFonts.computeIfAbsent(size, s -> generate(s, FreeTypeFontGenerator.DEFAULT_CHARS + VIETNAMESE_CHARS));
    }

    private static BitmapFont generate(int size, String characters) {
        FreeTypeFontGenerator generator = new FreeTypeFontGenerator(Gdx.files.internal(FONT_PATH));
        FreeTypeFontParameter param = new FreeTypeFontParameter();
        param.size = size;
        param.characters = characters;
        BitmapFont font = generator.generateFont(param);
        generator.dispose();
        return font;
    }

    @Override
    public void dispose() {
        sprites.values().forEach(AnimatedSprite::dispose);
        textures.values().forEach(Texture::dispose);
        if (transparent != null) {
            transparent.dispose();
            transparent = null;
        }
        reportedMissing.clear();
        fonts.values().forEach(BitmapFont::dispose);
        titleFonts.values().forEach(BitmapFont::dispose);
        sounds.values().forEach(Sound::dispose);
        sprites.clear();
        textures.clear();
        fonts.clear();
        titleFonts.clear();
        sounds.clear();
    }
}
