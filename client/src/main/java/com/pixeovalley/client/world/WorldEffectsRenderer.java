package com.pixeovalley.client.world;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Align;
import com.pixeovalley.client.render.WorldEffects;
import com.pixeovalley.core.sim.NpcDef;
import java.util.List;

/** Vẽ hiệu ứng của thế giới: vòng sáng khi đánh (trong thế giới) và số sát thương, EXP bay lên (trên màn hình). */
public final class WorldEffectsRenderer {

    /** Đổi điểm thế giới sang tọa độ màn hình, ghi vào {@code out}. */
    public interface Projector {
        void project(float wx, float wy, Vector2 out);
    }

    /** Khoảng cách tối đa để hiện tên NPC trên đầu. */
    private static final float LABEL_RANGE = 260;

    private final SpriteBatch batch;
    private final ShapeRenderer shapes;
    private final BitmapFont font;
    private final OrthographicCamera camera;
    private final OrthographicCamera hudCamera;
    private final Vector2 tmp = new Vector2();

    public WorldEffectsRenderer(SpriteBatch batch, ShapeRenderer shapes, BitmapFont font, OrthographicCamera camera,
                                OrthographicCamera hudCamera) {
        this.batch = batch;
        this.shapes = shapes;
        this.font = font;
        this.camera = camera;
        this.hudCamera = hudCamera;
    }

    /** Vòng sáng khi đánh và dùng kỹ năng, vẽ trong thế giới (trước ánh sáng). */
    public void drawRings(WorldEffects effects) {
        if (effects.rings().isEmpty()) {
            return;
        }
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapes.setProjectionMatrix(camera.combined);
        shapes.begin(ShapeRenderer.ShapeType.Line);
        for (WorldEffects.Ring r : effects.rings()) {
            float t = r.age() / WorldEffects.RING_SECONDS;
            shapes.setColor(r.color().r, r.color().g, r.color().b, 1f - t);
            shapes.circle(r.x(), r.y(), r.radius() * (0.3f + 0.7f * t));
        }
        shapes.end();
    }

    /** Số sát thương, hồi máu, EXP và vàng bay lên, vẽ trên màn hình (sau ánh sáng nên luôn dễ đọc). */
    public void drawTexts(WorldEffects effects, Projector projector) {
        if (effects.texts().isEmpty()) {
            return;
        }
        batch.setProjectionMatrix(hudCamera.combined);
        batch.begin();
        for (WorldEffects.Text t : effects.texts()) {
            float progress = t.age() / WorldEffects.TEXT_SECONDS;
            projector.project(t.x(), t.y() + progress * 24, tmp);
            font.setColor(t.color().r, t.color().g, t.color().b, 1f - progress);
            font.draw(batch, t.text(), tmp.x - 60, tmp.y, 120, Align.center, false);
        }
        font.setColor(Color.WHITE);
        batch.end();
    }

    /**
     * Thanh máu, mana và tên của hero, tên NPC gần hero (trong {@link #LABEL_RANGE}). {@code topOffset} đẩy nhãn lên
     * trên đầu theo chiều cao sprite; tỉ lệ máu và mana trong khoảng 0..1.
     */
    public void drawLabels(float heroX, float heroY, float topOffset, float hpRatio, float mpRatio, String playerName,
                           List<NpcDef> npcs, Projector projector) {
        projector.project(heroX, heroY + topOffset, tmp);
        float hx = tmp.x;
        float hy = tmp.y;
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapes.setProjectionMatrix(hudCamera.combined);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(0f, 0f, 0f, 0.75f);
        shapes.rect(hx - 32, hy + 2, 64, 7);
        shapes.rect(hx - 32, hy + 11, 64, 7);
        shapes.setColor(0.8f, 0.15f, 0.15f, 1f);
        shapes.rect(hx - 31, hy + 3, 62 * hpRatio, 5);
        shapes.setColor(0.25f, 0.5f, 1f, 1f);
        shapes.rect(hx - 31, hy + 12, 62 * mpRatio, 5);
        shapes.end();
        batch.setProjectionMatrix(hudCamera.combined);
        batch.begin();
        font.setColor(Color.WHITE);
        font.draw(batch, playerName, hx - 100, hy + 28, 200, Align.center, false);
        font.setColor(1f, 0.9f, 0.6f, 1f);
        for (NpcDef n : npcs) {
            if (Math.hypot(n.x() - heroX, n.y() - heroY) > LABEL_RANGE) {
                continue;
            }
            projector.project(n.x(), n.y() + topOffset, tmp);
            font.draw(batch, n.name(), tmp.x - 120, tmp.y + 8, 240, Align.center, false);
        }
        font.setColor(Color.WHITE);
        batch.end();
    }
}
