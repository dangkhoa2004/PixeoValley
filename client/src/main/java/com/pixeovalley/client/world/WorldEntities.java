package com.pixeovalley.client.world;

import com.badlogic.gdx.maps.MapGroupLayer;
import com.badlogic.gdx.maps.MapLayer;
import com.badlogic.gdx.maps.MapLayers;
import com.badlogic.gdx.maps.MapObject;
import com.badlogic.gdx.maps.MapObjects;
import com.badlogic.gdx.maps.tiled.TiledMap;
import com.pixeovalley.core.sim.WorldMonsterSpawn;
import java.util.ArrayList;
import java.util.List;

/**
 * Đọc các điểm thực thể đặt trong nhóm {@code Entities} của overworld.tmx:
 * <ul>
 *   <li>lớp {@code Monsters}: property {@code monster}, {@code zone}, {@code wx}, {@code wy};</li>
 *   <li>lớp {@code Lights}: property {@code light} (tên loại đèn trong lighting.json, ví dụ {@code lantern}),
 *       {@code wx}, {@code wy}.</li>
 * </ul>
 * {@code wx}, {@code wy} là tọa độ game (pixel bản đồ, gốc dưới-trái), khác với x, y của Tiled (gốc trên-trái).
 */
public final class WorldEntities {

    static final String MONSTER_LAYER = "Monsters";
    static final String LIGHT_LAYER = "Lights";

    /** Một đèn đặt trên bản đồ: loại đèn và vị trí chân đèn (pixel bản đồ, gốc dưới-trái). */
    public record PlacedLight(String type, float x, float y) {
    }

    private WorldEntities() {
    }

    /** Danh sách điểm đặt monster; bản đồ không có lớp Monsters thì trả về danh sách rỗng. */
    public static List<WorldMonsterSpawn> monsters(TiledMap map) {
        List<WorldMonsterSpawn> out = new ArrayList<>();
        MapLayer layer = find(map.getLayers(), MONSTER_LAYER);
        if (layer == null) {
            return out;
        }
        MapObjects objects = layer.getObjects();
        for (MapObject object : objects) {
            String monster = object.getProperties().get("monster", "", String.class);
            if (monster.isEmpty()) {
                continue;
            }
            String zone = object.getProperties().get("zone", "", String.class);
            float x = parse(object, "wx");
            float y = parse(object, "wy");
            out.add(new WorldMonsterSpawn(monster, zone, x, y));
        }
        return out;
    }

    /** Danh sách đèn đặt trên bản đồ; bản đồ không có lớp Lights thì trả về danh sách rỗng. */
    public static List<PlacedLight> lights(TiledMap map) {
        List<PlacedLight> out = new ArrayList<>();
        MapLayer layer = find(map.getLayers(), LIGHT_LAYER);
        if (layer == null) {
            return out;
        }
        for (MapObject object : layer.getObjects()) {
            String type = object.getProperties().get("light", "", String.class);
            if (!type.isEmpty()) {
                out.add(new PlacedLight(type, parse(object, "wx"), parse(object, "wy")));
            }
        }
        return out;
    }

    /** Tìm lớp (kể cả trong nhóm lồng nhau) theo tên. */
    private static MapLayer find(MapLayers layers, String name) {
        for (MapLayer layer : layers) {
            if (name.equals(layer.getName())) {
                return layer;
            }
            if (layer instanceof MapGroupLayer group) {
                MapLayer nested = find(group.getLayers(), name);
                if (nested != null) {
                    return nested;
                }
            }
        }
        return null;
    }

    private static float parse(MapObject object, String key) {
        try {
            return Float.parseFloat(object.getProperties().get(key, "0", String.class));
        } catch (NumberFormatException e) {
            return 0f;
        }
    }
}
