package com.pixeovalley.client.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Disposable;
import com.pixeovalley.client.asset.GameAssets;

/**
 * Bộ vẽ dùng chung cho các lớp phủ 2D (cài đặt, tạm dừng, cái đe, bản đồ). Gom một SpriteBatch, một ShapeRenderer
 * và bốn cỡ chữ để không tạo lại cho mỗi màn hình. Tọa độ theo pixel, gốc ở góc dưới-trái.
 *
 * <p>Quy ước dùng: {@link #fill} tự mở và đóng ShapeRenderer; chữ phải nằm giữa {@link #beginText} và {@link #endText}.
 */
public final class Painter implements Disposable {

    public final SpriteBatch batch = new SpriteBatch();
    public final ShapeRenderer shapes = new ShapeRenderer();
    final BitmapFont title;
    public final BitmapFont big;
    public final BitmapFont normal;
    public final BitmapFont small;
    private final GlyphLayout layout = new GlyphLayout();

    public Painter(GameAssets assets) {
        this.title = assets.titleFont(40);
        this.big = assets.font(40);
        this.normal = assets.font(18);
        this.small = assets.font(14);
    }

    public void setProjection(Matrix4 combined) {
        batch.setProjectionMatrix(combined);
        shapes.setProjectionMatrix(combined);
    }

    /** Hình chữ nhật đặc. */
    public void fill(float x, float y, float w, float h, Color color) {
        // ShapeRenderer không tự bật blend: thiếu dòng này, màu có alpha (lớp phủ mờ) sẽ hiện đặc.
        Gdx.gl.glDisable(GL20.GL_DEPTH_TEST);
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(color);
        shapes.rect(x, y, w, h);
        shapes.end();
    }

    /** Khung viền, vẽ trong phạm vi hình chữ nhật, dày {@code t} pixel. */
    public void frame(float x, float y, float w, float h, float t, Color color) {
        fill(x, y, w, t, color);
        fill(x, y + h - t, w, t, color);
        fill(x, y, t, h, color);
        fill(x + w - t, y, t, h, color);
    }

    public void beginText() {
        batch.begin();
    }

    public void endText() {
        batch.end();
    }

    /** Vẽ chữ căn trong khung rộng {@code w}, canh trái/giữa/phải theo {@code align} (Align.left, Align.center, Align.right). */
    public void text(BitmapFont font, String s, float x, float y, float w, int align, Color color) {
        font.setColor(color);
        font.draw(batch, s, x, y, w, align, false);
        font.setColor(Color.WHITE);
    }

    /** Chữ căn giữa theo chiều ngang trong khung [x, x + w]. */
    public void centered(BitmapFont font, String s, float x, float y, float w, Color color) {
        text(font, s, x, y, w, Align.center, color);
    }

    /** Chữ có xuống dòng tự động trong khung rộng {@code w}. */
    public void wrapped(BitmapFont font, String s, float x, float y, float w, Color color) {
        font.setColor(color);
        font.draw(batch, s, x, y, w, Align.left, true);
        font.setColor(Color.WHITE);
    }

    /** Chữ có xuống dòng, canh giữa từng dòng trong khung [x, x + w]. */
    public void wrappedCentered(BitmapFont font, String s, float x, float y, float w, Color color) {
        font.setColor(color);
        font.draw(batch, s, x, y, w, Align.center, true);
        font.setColor(Color.WHITE);
    }

    /** Bề rộng một dòng chữ, để căn nhóm (icon + chữ) giữa tab; không vẽ gì. */
    public float width(BitmapFont font, String s) {
        layout.setText(font, s);
        return layout.width;
    }

    /**
     * Giá trị y để truyền vào {@code font.draw} sao cho phần chữ hoa của một dòng nằm giữa {@code centerY}.
     * Tham số y của BitmapFont là mép trên của dòng, nên phải lùi xuống bằng phần ascent thừa so với chữ hoa.
     */
    public float capTop(BitmapFont font, float centerY) {
        return centerY + Math.abs(font.getAscent()) - font.getCapHeight() / 2f;
    }

    /** Chiều cao của đoạn chữ khi xuống dòng trong khung rộng {@code w}; không vẽ gì. */
    public float measureHeight(BitmapFont font, String s, float w) {
        layout.setText(font, s, Color.WHITE, w, Align.center, true);
        return layout.height;
    }

    @Override
    public void dispose() {
        batch.dispose();
        shapes.dispose();
    }
}
