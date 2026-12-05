package com.pixeovalley.client.world;

import com.badlogic.gdx.math.Matrix4;
import com.pixeovalley.client.render.lighting.DayCycle;
import com.pixeovalley.client.render.WorldEffects;
import com.pixeovalley.client.render.lighting.LightRenderer;
import com.pixeovalley.client.render.lighting.LightingConfig;
import com.pixeovalley.core.sim.NpcDef;
import com.pixeovalley.core.sim.WorldProjectile;
import java.util.List;

/**
 * Lượt ánh sáng của thế giới chính: màu môi trường theo giờ trong game, đuốc của hero, đèn lồng NPC và đèn đặt trong
 * Tiled, đạn quái phát sáng và chớp sáng khi đánh, rồi ghép với cảnh (bloom, chỉnh màu, vignette). Chỉ thêm nguồn sáng
 * trong khung nhìn.
 */
public final class WorldLighting {

    private final LightRenderer lights;
    private final LightingConfig config;
    private final DayCycle day;
    private final List<WorldEntities.PlacedLight> placedLights;
    private final List<NpcDef> npcs;
    private final WorldEntityRenderer entities;
    private final WorldEffects effects;
    private final float[] ambient = new float[3];

    public WorldLighting(LightRenderer lights, LightingConfig config, DayCycle day,
                         List<WorldEntities.PlacedLight> placedLights, List<NpcDef> npcs,
                         WorldEntityRenderer entities, WorldEffects effects) {
        this.lights = lights;
        this.config = config;
        this.day = day;
        this.placedLights = placedLights;
        this.npcs = npcs;
        this.entities = entities;
        this.effects = effects;
    }

    /** Vẽ lượt ánh sáng và ghép vào cảnh đã vẽ trong FrameBuffer; {@code combined} là ma trận camera của cảnh. */
    public void draw(float heroX, float heroY, Matrix4 combined, float stateTime, List<WorldProjectile> shots) {
        day.ambient(ambient);
        // Đèn chỉ có tác dụng khi trời tối: ban ngày tắt hẳn, chạng vạng sáng dần.
        float lamp = config.lampStrength(day.darkness());
        lights.beginLights(combined, ambient);
        if (lamp > 0f) {
            for (int i = 0; i < placedLights.size(); i++) {
                WorldEntities.PlacedLight p = placedLights.get(i);
                LightingConfig.Light type = config.light(p.type());
                if (entities.inView(p.x(), p.y(), type.radius())) {
                    lights.light(p.x(), p.y() + type.spriteSize() * 0.6f, type, lamp, stateTime, 31f + i * 2.3f);
                }
            }
            lights.light(heroX, heroY + 12, config.hero(), lamp, stateTime, 0f);
            for (int i = 0; i < npcs.size(); i++) {
                NpcDef n = npcs.get(i);
                if (entities.inView(n.x(), n.y(), config.npc().radius())) {
                    // Đèn lồng cầm bên cạnh, không đặt ngay trên người để sprite NPC không bị chói.
                    lights.light(n.x() + 14, n.y() + 22, config.npc(), lamp, stateTime, i * 1.7f);
                }
            }
            for (WorldProjectile shot : shots) {
                if (entities.inView(shot.x(), shot.y(), config.projectile().radius())) {
                    lights.light(shot.x(), shot.y(), config.projectile(), lamp, stateTime, 0f);
                }
            }
            for (WorldEffects.Ring r : effects.rings()) {
                lights.light(r.x(), r.y(), config.flash(), lamp * (1f - r.age() / WorldEffects.RING_SECONDS),
                        stateTime, 0f);
            }
        }
        lights.endLights();
        lights.composite();
    }
}
