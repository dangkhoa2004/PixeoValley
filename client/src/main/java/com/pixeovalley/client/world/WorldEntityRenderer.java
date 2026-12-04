package com.pixeovalley.client.world;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.pixeovalley.client.asset.AnimatedSprite;
import com.pixeovalley.client.render.lighting.LightingConfig;
import com.pixeovalley.client.render.lighting.SoftCircle;
import com.pixeovalley.core.sim.NpcDef;
import com.pixeovalley.core.sim.OverworldRun;
import com.pixeovalley.core.sim.WorldMonster;
import com.pixeovalley.core.sim.WorldProjectile;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Vẽ các vật đứng trên bản đồ thế giới: bóng mềm dưới chân, hero, NPC, quái và đèn đặt sẵn (sắp theo chiều sâu),
 * rồi đạn và thanh máu quái. Chỉ đọc trạng thái từ {@link OverworldRun}; chỉ vẽ vật trong khung nhìn.
 */
public final class WorldEntityRenderer implements Disposable {

    /** Loại vật trong khóa sắp xếp chiều sâu. */
    private static final int KIND_HERO = 0;
    private static final int KIND_NPC = 1;
    private static final int KIND_MONSTER = 2;
    private static final int KIND_LIGHT = 3;
    /** Lề quanh khung nhìn để vật lớn ở mép vẫn được vẽ. */
    private static final float MARGIN = 96;
    private static final Color HIT_FLASH = new Color(1f, 0.45f, 0.45f, 1f);

    private final SpriteBatch batch;
    private final ShapeRenderer shapes;
    private final OrthographicCamera camera;
    private final Viewport viewport;
    private final OverworldRun run;
    private final List<NpcDef> npcs;
    private final Function<NpcDef, AnimatedSprite> npcSprite;
    private final AnimatedSprite heroSprite;
    private final Map<String, AnimatedSprite> monsterSprites;
    private final Map<String, TextureRegion> projectileTextures;
    private final List<WorldEntities.PlacedLight> placedLights;
    private final Map<String, TextureRegion> lightSprites;
    private final LightingConfig lighting;
    private final float spriteScale;
    /** Ảnh tròn mềm cho bóng dưới chân. */
    private final Texture shadowTexture = SoftCircle.create(64);
    /** Khóa sắp xếp chiều sâu của khung hình hiện tại, dùng lại giữa các khung để không cấp phát. */
    private long[] depthKeys = new long[128];
    private int depthCount;

    /**
     * @param spriteScale hệ số phóng sprite so với pixel bản đồ
     * @param lightSprites ảnh của từng loại đèn đặt sẵn (loại không có ảnh thì không vẽ)
     */
    public WorldEntityRenderer(SpriteBatch batch, ShapeRenderer shapes, OrthographicCamera camera, Viewport viewport,
                               OverworldRun run, List<NpcDef> npcs, Function<NpcDef, AnimatedSprite> npcSprite,
                               AnimatedSprite heroSprite, Map<String, AnimatedSprite> monsterSprites,
                               Map<String, TextureRegion> projectileTextures,
                               List<WorldEntities.PlacedLight> placedLights, Map<String, TextureRegion> lightSprites,
                               LightingConfig lighting, float spriteScale) {
        this.batch = batch;
        this.shapes = shapes;
        this.camera = camera;
        this.viewport = viewport;
        this.run = run;
        this.npcs = npcs;
        this.npcSprite = npcSprite;
        this.heroSprite = heroSprite;
        this.monsterSprites = monsterSprites;
        this.projectileTextures = projectileTextures;
        this.placedLights = placedLights;
        this.lightSprites = lightSprites;
        this.lighting = lighting;
        this.spriteScale = spriteScale;
    }

    /** Điểm (x, y) cộng bán kính {@code margin} có nằm trong khung nhìn của camera thế giới không. */
    public boolean inView(float x, float y, float margin) {
        float halfW = viewport.getWorldWidth() * camera.zoom / 2 + margin;
        float halfH = viewport.getWorldHeight() * camera.zoom / 2 + margin;
        return Math.abs(x - camera.position.x) <= halfW && Math.abs(y - camera.position.y) <= halfH;
    }

    /**
     * Bóng mềm dưới chân hero, NPC và quái. Ban ngày bóng dài ra và lệch theo hướng mặt trời ({@code sunSide}: -1
     * sáng sớm đổ sang trái, 1 chiều tà đổ sang phải); giữa trưa và ban đêm bóng tròn ngắn ngay dưới chân.
     */
    public void drawShadows(float sunSide) {
        LightingConfig.Shadows cfg = lighting.shadows();
        float stretch = 1f + (cfg.length() - 1f) * Math.abs(sunSide);
        float w = 26f * stretch;
        float h = 9f;
        float shift = sunSide * (w - 26f) * 0.5f;
        batch.setProjectionMatrix(camera.combined);
        batch.begin();
        batch.setColor(0f, 0f, 0f, cfg.alpha());
        batch.draw(shadowTexture, run.heroX() - w / 2 + shift, run.heroY() - h / 2, w, h);
        for (NpcDef n : npcs) {
            if (inView(n.x(), n.y(), w)) {
                batch.draw(shadowTexture, n.x() - w / 2 + shift, n.y() - h / 2, w, h);
            }
        }
        for (WorldMonster m : run.monsters()) {
            if (m.isAlive() && inView(m.x(), m.y(), w)) {
                batch.draw(shadowTexture, m.x() - w / 2 + shift, m.y() - h / 2, w, h);
            }
        }
        batch.setColor(Color.WHITE);
        batch.end();
    }

    /**
     * Vẽ hero, NPC, quái và đèn đặt sẵn trong một lượt theo chiều sâu: vật đứng xa hơn (chân cao hơn trên màn hình)
     * vẽ trước, vật gần vẽ sau, nên ai đứng trước thì che người đứng sau.
     *
     * @param stateTime thời gian (giây) cho animation
     */
    public void drawEntities(float stateTime) {
        depthCount = 0;
        addDepth(run.heroY(), KIND_HERO, 0);
        for (int i = 0; i < npcs.size(); i++) {
            NpcDef n = npcs.get(i);
            if (inView(n.x(), n.y(), MARGIN)) {
                addDepth(n.y(), KIND_NPC, i);
            }
        }
        List<WorldMonster> monsters = run.monsters();
        for (int i = 0; i < monsters.size(); i++) {
            WorldMonster m = monsters.get(i);
            if (m.isAlive() && monsterSprites.containsKey(m.def().id()) && inView(m.x(), m.y(), MARGIN)) {
                addDepth(m.y(), KIND_MONSTER, i);
            }
        }
        for (int i = 0; i < placedLights.size(); i++) {
            WorldEntities.PlacedLight p = placedLights.get(i);
            if (lightSprites.containsKey(p.type()) && inView(p.x(), p.y(), MARGIN)) {
                addDepth(p.y(), KIND_LIGHT, i);
            }
        }
        Arrays.sort(depthKeys, 0, depthCount);

        batch.setProjectionMatrix(camera.combined);
        batch.begin();
        for (int k = 0; k < depthCount; k++) {
            long key = depthKeys[k];
            int kind = (int) ((key >>> 24) & 0xFF);
            int index = (int) (key & 0xFFFFFF);
            switch (kind) {
                case KIND_HERO -> drawHero(stateTime);
                case KIND_NPC -> drawNpc(npcs.get(index), stateTime);
                case KIND_MONSTER -> drawMonster(monsters.get(index), stateTime);
                default -> drawLight(placedLights.get(index));
            }
        }
        batch.setColor(Color.WHITE);
        batch.end();
    }

    /** Đạn đang bay (vẽ trên mọi vật đứng) và thanh máu của quái bị thương. */
    public void drawProjectilesAndHealthBars() {
        batch.setProjectionMatrix(camera.combined);
        batch.begin();
        for (WorldProjectile shot : run.projectiles()) {
            TextureRegion tex = projectileTextures.get(shot.source());
            if (tex == null) {
                continue;
            }
            float w = tex.getRegionWidth() * spriteScale;
            float h = tex.getRegionHeight() * spriteScale;
            batch.draw(tex, shot.x() - w / 2, shot.y() - h / 2, w / 2, h / 2, w, h, 1f, 1f, shot.angleDegrees());
        }
        batch.end();

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapes.setProjectionMatrix(camera.combined);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        for (WorldMonster m : run.monsters()) {
            AnimatedSprite sprite = monsterSprites.get(m.def().id());
            if (sprite == null || !m.isAlive() || m.hp() >= m.def().maxHp()) {
                continue;
            }
            float top = m.y() + (sprite.frameHeight() - sprite.feetY()) * spriteScale + 4;
            float ratio = (float) (m.hp() / m.def().maxHp());
            shapes.setColor(0f, 0f, 0f, 0.7f);
            shapes.rect(m.x() - 13, top - 1, 26, 6);
            shapes.setColor(0.8f, 0.15f, 0.15f, 1f);
            shapes.rect(m.x() - 12, top, 24 * ratio, 4);
        }
        shapes.end();
    }

    /**
     * Thêm một vật cần vẽ: khóa sắp xếp gồm chiều sâu (chân cao hơn thì nhỏ hơn, vẽ trước), loại và chỉ số.
     * Tọa độ y không âm nên bit float tăng theo giá trị.
     */
    private void addDepth(float y, int kind, int index) {
        if (depthCount == depthKeys.length) {
            depthKeys = Arrays.copyOf(depthKeys, depthKeys.length * 2);
        }
        long depth = Integer.MAX_VALUE - Float.floatToIntBits(Math.max(0f, y));
        depthKeys[depthCount++] = (depth << 32) | ((long) kind << 24) | index;
    }

    /** Hero: chân đặt tại vị trí mô phỏng, quay mặt theo hướng đi. */
    private void drawHero(float stateTime) {
        String anim = run.moving() && heroSprite.has("Walk") ? "Walk" : "Idle";
        TextureRegion frame = heroSprite.animation(anim).getKeyFrame(stateTime);
        float w = frame.getRegionWidth() * spriteScale;
        float h = frame.getRegionHeight() * spriteScale;
        float left = run.heroX() - heroSprite.feetX() * spriteScale;
        float bottom = run.heroY() - heroSprite.feetY() * spriteScale;
        if (run.facingRight()) {
            batch.draw(frame, left, bottom, w, h);
        } else {
            // Lật ngang quanh mép trái: vị trí x được cộng thêm w vì scaleX âm vẽ về phía trái.
            batch.draw(frame, left + w, bottom, 0, 0, w, h, -1f, 1f, 0f);
        }
    }

    private void drawNpc(NpcDef n, float stateTime) {
        AnimatedSprite s = npcSprite.apply(n);
        TextureRegion frame = s.animation("Idle").getKeyFrame(stateTime);
        batch.draw(frame, n.x() - s.feetX() * spriteScale, n.y() - s.feetY() * spriteScale,
                frame.getRegionWidth() * spriteScale, frame.getRegionHeight() * spriteScale);
    }

    /** Quái vừa bị đánh thì nháy đỏ. */
    private void drawMonster(WorldMonster m, float stateTime) {
        AnimatedSprite s = monsterSprites.get(m.def().id());
        batch.setColor(m.flashLeft() > 0f ? HIT_FLASH : Color.WHITE);
        TextureRegion frame = s.animation("Idle").getKeyFrame(stateTime);
        batch.draw(frame, m.x() - s.feetX() * spriteScale, m.y() - s.feetY() * spriteScale,
                frame.getRegionWidth() * spriteScale, frame.getRegionHeight() * spriteScale);
        batch.setColor(Color.WHITE);
    }

    /** Đèn đặt sẵn (đèn lồng, đuốc): chân đèn đặt đúng vị trí. */
    private void drawLight(WorldEntities.PlacedLight p) {
        float size = lighting.light(p.type()).spriteSize();
        batch.draw(lightSprites.get(p.type()), p.x() - size / 2, p.y(), size, size);
    }

    @Override
    public void dispose() {
        shadowTexture.dispose();
    }
}
