package com.pixeovalley.client.render.lighting;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.FrameBuffer;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.utils.Disposable;

/**
 * Ánh sáng 2D cho thế giới chính, ba bước mỗi khung hình:
 * <ol>
 *   <li>{@link #beginScene()} ... {@link #endScene()}: thế giới (bản đồ, bóng, nhân vật, quái) được vẽ vào
 *       FrameBuffer cảnh, đúng độ phân giải màn hình để pixel art giữ nét.</li>
 *   <li>{@link #beginLights} ... {@link #light} ... {@link #endLights()}: light map nửa độ phân giải, xóa bằng màu
 *       môi trường rồi cộng dồn các nguồn sáng (ảnh tỏa tròn mềm). Ánh sáng được lưu chia đôi để có khoảng vượt
 *       sáng tới 2 lần, dùng cho bloom.</li>
 *   <li>{@link #composite()}: shader {@code lighting.frag} ghép cảnh x ánh sáng, bloom, chỉnh màu kiểu phim,
 *       vignette và dithering lên màn hình. HUD vẽ sau bước này nên không bị ảnh hưởng.</li>
 * </ol>
 */
public final class LightRenderer implements Disposable {

    /** Tỉ lệ độ phân giải light map so với màn hình; ánh sáng vốn mờ nên nửa độ phân giải là đủ. */
    private static final float LIGHT_RESOLUTION = 0.5f;
    /** Light map lưu ánh sáng chia cho hệ số này để có khoảng vượt sáng (shader nhân lại). */
    private static final float HEADROOM = 2f;
    /** Bán kính lõi sáng so với bán kính quầng. */
    private static final float CORE_SIZE = 0.32f;

    private final LightingConfig config;
    private final SpriteBatch batch = new SpriteBatch(64);
    private final Texture falloff = SoftCircle.create(128);
    private final ShaderProgram composite;
    private final Matrix4 screenProjection = new Matrix4();
    private final Target scene = new Target(1f, Texture.TextureFilter.Nearest);
    private final Target lightMap = new Target(LIGHT_RESOLUTION, Texture.TextureFilter.Linear);

    public LightRenderer(LightingConfig config) {
        this.config = config;
        ShaderProgram.pedantic = false;
        this.composite = new ShaderProgram(Gdx.files.internal("assets/shaders/lighting.vert"),
                Gdx.files.internal("assets/shaders/lighting.frag"));
        if (!composite.isCompiled()) {
            throw new IllegalStateException("Không biên dịch được shader ánh sáng:\n" + composite.getLog());
        }
    }

    public LightingConfig config() {
        return config;
    }

    /** Bắt đầu vẽ thế giới vào FrameBuffer cảnh (thay cho màn hình). */
    public void beginScene() {
        scene.ensureSize();
        scene.buffer.begin();
    }

    public void endScene() {
        scene.buffer.end();
    }

    /**
     * Bắt đầu light map: xóa bằng màu môi trường {@code ambient} (r, g, b); các nguồn sáng sau đó được cộng dồn
     * theo tọa độ thế giới của {@code worldProjection}.
     */
    public void beginLights(Matrix4 worldProjection, float[] ambient) {
        lightMap.ensureSize();
        lightMap.buffer.begin();
        Gdx.gl.glClearColor(ambient[0] / HEADROOM, ambient[1] / HEADROOM, ambient[2] / HEADROOM, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        batch.setProjectionMatrix(worldProjection);
        batch.enableBlending();
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
        batch.begin();
    }

    /**
     * Thêm một nguồn sáng tại (x, y) theo tọa độ thế giới.
     *
     * @param brightness hệ số nhân với độ sáng của loại đèn (ví dụ để chớp sáng tắt dần)
     * @param time       thời gian (giây) để tính nhấp nháy
     * @param seed       số riêng của nguồn sáng để các đèn không nhấp nháy cùng nhịp
     */
    public void light(float x, float y, LightingConfig.Light type, float brightness, float time, float seed) {
        float flicker = type.flicker() == 0 ? 1f : 1f + type.flicker()
                * (0.6f * (float) Math.sin(time * 7.3f + seed) + 0.4f * (float) Math.sin(time * 13.7f + seed * 1.9f));
        float intensity = Math.max(0f, type.intensity() * brightness * flicker);
        float radius = type.radius() * (0.97f + 0.03f * flicker);
        // Hai lớp như đèn thật: quầng rộng dịu, cộng lõi nhỏ sáng chói (phần vượt sáng tạo bloom).
        batch.setColor(type.r(), type.g(), type.b(), Math.min(1f, intensity * 0.6f / HEADROOM));
        batch.draw(falloff, x - radius, y - radius, radius * 2, radius * 2);
        float core = radius * CORE_SIZE;
        batch.setColor(type.r(), type.g(), type.b(), Math.min(1f, intensity * 0.55f / HEADROOM));
        batch.draw(falloff, x - core, y - core, core * 2, core * 2);
    }

    public void endLights() {
        batch.end();
        lightMap.buffer.end();
    }

    /** Ghép cảnh với light map lên màn hình qua shader ánh sáng. */
    public void composite() {
        float w = Gdx.graphics.getWidth();
        float h = Gdx.graphics.getHeight();
        screenProjection.setToOrtho2D(0, 0, w, h);
        batch.setProjectionMatrix(screenProjection);
        batch.setShader(composite);
        batch.disableBlending();
        batch.setColor(1f, 1f, 1f, 1f);
        batch.begin();
        // Light map ở khe texture 1; SpriteBatch dùng khe 0 cho ảnh cảnh, nên trả khe đang chọn về 0.
        lightMap.buffer.getColorBufferTexture().bind(1);
        Gdx.gl.glActiveTexture(GL20.GL_TEXTURE0);
        LightingConfig.Vignette v = config.vignette();
        LightingConfig.Grading g = config.grading();
        composite.setUniformi("u_light", 1);
        composite.setUniformf("u_resolution", Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight());
        composite.setUniformf("u_bloom", config.bloom());
        composite.setUniformf("u_saturation", g.saturation());
        composite.setUniformf("u_toneStrength", g.toneStrength());
        composite.setUniformf("u_lift", g.lift());
        composite.setUniformf("u_shadowTint", g.shadowTint()[0], g.shadowTint()[1], g.shadowTint()[2]);
        composite.setUniformf("u_highlightTint", g.highlightTint()[0], g.highlightTint()[1], g.highlightTint()[2]);
        composite.setUniformf("u_vignetteStrength", v.strength());
        composite.setUniformf("u_vignetteRadius", v.radius());
        composite.setUniformf("u_vignetteSoftness", v.softness());
        batch.draw(scene.region, 0, 0, w, h);
        batch.end();
        batch.setShader(null);
        batch.enableBlending();
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
    }

    @Override
    public void dispose() {
        batch.dispose();
        falloff.dispose();
        composite.dispose();
        scene.dispose();
        lightMap.dispose();
    }

    /** Một FrameBuffer theo tỉ lệ kích thước màn hình, tạo lại khi cửa sổ đổi cỡ. */
    private static final class Target implements Disposable {
        private final float scale;
        private final Texture.TextureFilter filter;
        private FrameBuffer buffer;
        private TextureRegion region;
        private int width;
        private int height;

        Target(float scale, Texture.TextureFilter filter) {
            this.scale = scale;
            this.filter = filter;
        }

        void ensureSize() {
            int w = Math.max(1, Math.round(Gdx.graphics.getBackBufferWidth() * scale));
            int h = Math.max(1, Math.round(Gdx.graphics.getBackBufferHeight() * scale));
            if (buffer != null && w == width && h == height) {
                return;
            }
            dispose();
            buffer = new FrameBuffer(Pixmap.Format.RGBA8888, w, h, false);
            buffer.getColorBufferTexture().setFilter(filter, filter);
            region = new TextureRegion(buffer.getColorBufferTexture());
            // FrameBuffer lưu ảnh lật dọc so với cách SpriteBatch vẽ.
            region.flip(false, true);
            width = w;
            height = h;
        }

        @Override
        public void dispose() {
            if (buffer != null) {
                buffer.dispose();
                buffer = null;
            }
        }
    }
}
