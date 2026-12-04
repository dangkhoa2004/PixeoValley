package com.pixeovalley.client.world;

import com.badlogic.gdx.maps.MapGroupLayer;
import com.badlogic.gdx.maps.MapLayer;
import com.badlogic.gdx.maps.tiled.TiledMap;
import com.badlogic.gdx.maps.tiled.TiledMapTileLayer;
import com.pixeovalley.core.sim.LandCheck;
import java.util.BitSet;

/**
 * Mặt nạ mặt đất trên cạn của thế giới chính: lấy các ô của lớp Ground trong mọi biome, trừ biome Water.
 * Quái và NPC chỉ được đứng và đi trên các ô này.
 */
public final class WorldGround {

    private static final String BIOME_SUFFIX = " Biome";
    private static final String WATER_BIOME = "Water Biome";
    private static final String GROUND = "Ground";

    private WorldGround() {
    }

    /** Dựng mặt nạ từ bản đồ đã nạp. Các ô tính theo pixel bản đồ, ô {@code tileSize} px. */
    public static LandCheck of(TiledMap map) {
        int w = map.getProperties().get("width", Integer.class);
        int h = map.getProperties().get("height", Integer.class);
        int tile = map.getProperties().get("tilewidth", Integer.class);
        BitSet land = new BitSet(w * h);
        collect(map.getLayers(), land, w, h);
        return (x, y) -> {
            int tx = (int) Math.floor(x / tile);
            int ty = (int) Math.floor(y / tile);
            return tx >= 0 && ty >= 0 && tx < w && ty < h && land.get(ty * w + tx);
        };
    }

    private static void collect(Iterable<MapLayer> layers, BitSet land, int w, int h) {
        for (MapLayer layer : layers) {
            if (!(layer instanceof MapGroupLayer group)) {
                continue;
            }
            String name = group.getName();
            if (name != null && name.endsWith(BIOME_SUFFIX) && !WATER_BIOME.equals(name)) {
                addGround(group, land, w, h);
            } else {
                collect(group.getLayers(), land, w, h);
            }
        }
    }

    private static void addGround(MapGroupLayer biome, BitSet land, int w, int h) {
        for (MapLayer child : biome.getLayers()) {
            if (GROUND.equals(child.getName()) && child instanceof TiledMapTileLayer ground) {
                for (int tx = 0; tx < w; tx++) {
                    for (int ty = 0; ty < h; ty++) {
                        if (ground.getCell(tx, ty) != null) {
                            land.set(ty * w + tx);
                        }
                    }
                }
            }
        }
    }
}
