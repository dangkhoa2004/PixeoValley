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
 * Đọc các điểm thực thể đặt trong nhóm {@code Entities} của overworld.tmx (lớp objectgroup {@code Monsters}).
 * Mỗi điểm có property {@code monster}, {@code zone}, {@code wx}, {@code wy}; tọa độ đã nằm trên mặt đất.
 */
public final class WorldEntities {

    static final String MONSTER_LAYER = "Monsters";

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
