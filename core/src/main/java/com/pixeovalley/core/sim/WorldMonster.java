package com.pixeovalley.core.sim;

import java.util.ArrayList;
import java.util.List;

/**
 * Một quái đứng trên thế giới chính. Thuần Java, không phụ thuộc libGDX.
 *
 * <ul>
 *   <li>Đuổi người chơi khi người chơi cách quái trong {@link #RANGE_TILES} ô; chỉ đi trên mặt đất trên cạn.</li>
 *   <li>Quái cận chiến đánh khi đủ gần. Quái tầm xa (có tốc độ đạn) đứng ở tầm bắn và bắn đạn về phía hero.</li>
 *   <li>Đi xa quá {@link #RANGE_TILES} ô tính từ điểm đứng ban đầu thì dịch chuyển về đó và hồi đầy máu.</li>
 *   <li>Chết thì ẩn, hồi sinh sau {@link #RESPAWN_SECONDS} giây tại điểm đứng ban đầu.</li>
 * </ul>
 *
 * <p>Tọa độ và khoảng cách theo pixel bản đồ (ô 16 px). Tốc độ, tầm đánh và tốc độ đạn của loại quái
 * (đơn vị dữ liệu, ô 32 px) được nhân với {@link #UNIT}.
 */
public final class WorldMonster {

    /** Số ô (16 px) người chơi cần ở gần để quái đuổi theo, và giới hạn quái đi xa khỏi điểm đứng. */
    public static final float RANGE_TILES = 80f;
    public static final float TILE = 16f;
    public static final float RANGE = RANGE_TILES * TILE;
    /** Đổi đơn vị dữ liệu (ô 32 px) sang pixel bản đồ (ô 16 px). */
    public static final float UNIT = 0.5f;
    /** Thời gian quái chết chờ trước khi hồi sinh tại điểm đứng ban đầu. */
    public static final float RESPAWN_SECONDS = 20f;
    /** Thời gian đạn quái tầm xa tồn tại tối đa. */
    public static final float PROJECTILE_LIFE = 3f;
    /** Thời gian quái nháy đỏ sau khi bị đánh. */
    public static final float FLASH_SECONDS = 0.12f;

    private final MonsterDef def;
    private final LandCheck land;
    private final String zoneId;
    private final float spawnX;
    private final float spawnY;
    private float x;
    private float y;
    private double hp;
    private float cooldown;
    private float respawnLeft;
    private float flashLeft;

    public WorldMonster(MonsterDef def, float x, float y, LandCheck land) {
        this(def, x, y, land, "");
    }

    /** @param zoneId vùng chiến sự chứa điểm đứng ban đầu, dùng cho nhiệm vụ tiêu diệt quái */
    public WorldMonster(MonsterDef def, float x, float y, LandCheck land, String zoneId) {
        this.def = def;
        this.land = land;
        this.zoneId = zoneId;
        this.spawnX = x;
        this.spawnY = y;
        this.x = x;
        this.y = y;
        this.hp = def.maxHp();
    }

    public MonsterDef def() {
        return def;
    }

    public String zoneId() {
        return zoneId;
    }

    public float x() {
        return x;
    }

    public float y() {
        return y;
    }

    public double hp() {
        return hp;
    }

    public boolean isAlive() {
        return hp > 0;
    }

    /** Còn thời gian nháy đỏ (giây); lớn hơn 0 nghĩa là vừa bị đánh. */
    public float flashLeft() {
        return flashLeft;
    }

    /** Nhận sát thương; máu về 0 thì quái chết và bắt đầu đếm thời gian hồi sinh. */
    public void takeDamage(double amount) {
        if (!isAlive()) {
            return;
        }
        hp = Math.max(0, hp - Math.max(0, amount));
        flashLeft = FLASH_SECONDS;
        if (hp == 0) {
            respawnLeft = RESPAWN_SECONDS;
        }
    }

    /** Chỉ đếm thời gian hồi chiêu, nháy và hồi sinh; không đuổi hay đánh (dùng khi hero ở vùng hòa bình). */
    public void idle(float dt) {
        cooldown = Math.max(0f, cooldown - dt);
        flashLeft = Math.max(0f, flashLeft - dt);
        if (!isAlive()) {
            respawnLeft -= dt;
            if (respawnLeft <= 0f) {
                returnToSpawn();
            }
        }
    }

    /** Cập nhật không tạo đạn; quái tầm xa vẫn bắn nhưng đạn bị bỏ đi. Dùng cho kiểm thử và nơi không cần đạn. */
    public double update(float dt, float heroX, float heroY) {
        return update(dt, heroX, heroY, new ArrayList<>());
    }

    /**
     * Cập nhật một khung hình. Quái cận chiến trả về sát thương gây ngay; quái tầm xa thêm đạn vào {@code shots}.
     *
     * @return sát thương cận chiến gây ra trong khung này (0 nếu không đánh)
     */
    public double update(float dt, float heroX, float heroY, List<WorldProjectile> shots) {
        if (!isAlive()) {
            idle(dt);
            return 0;
        }
        cooldown = Math.max(0f, cooldown - dt);
        flashLeft = Math.max(0f, flashLeft - dt);
        if (distance(x, y, spawnX, spawnY) > RANGE) {
            returnToSpawn();
            return 0;
        }
        float hx = heroX - x;
        float hy = heroY - y;
        float dist = (float) Math.hypot(hx, hy);
        if (dist > RANGE) {
            return 0;
        }
        float attackRange = (float) def.attackRange() * UNIT;
        if (dist > attackRange) {
            moveToward(hx, hy, dist, dt);
            return 0;
        }
        if (cooldown > 0f) {
            return 0;
        }
        cooldown = (float) def.attackCooldown();
        if (isRanged()) {
            shots.add(new WorldProjectile(x, y, heroX, heroY, (float) def.projectileSpeed() * UNIT,
                    def.attack(), PROJECTILE_LIFE, def.id()));
            return 0;
        }
        return def.attack();
    }

    /** Quái tầm xa là loại có tốc độ đạn. */
    public boolean isRanged() {
        return def.projectileSpeed() > 0;
    }

    private void moveToward(float dx, float dy, float dist, float dt) {
        float step = (float) def.moveSpeed() * UNIT * dt;
        float nx = x + dx / dist * step;
        float ny = y + dy / dist * step;
        // Thử đi cả hai trục; nếu bị chặn (nước) thì đi từng trục để vẫn trượt được theo bờ.
        if (land.isLand(nx, ny)) {
            x = nx;
            y = ny;
        } else if (land.isLand(nx, y)) {
            x = nx;
        } else if (land.isLand(x, ny)) {
            y = ny;
        }
    }

    private void returnToSpawn() {
        x = spawnX;
        y = spawnY;
        hp = def.maxHp();
        cooldown = 0f;
        flashLeft = 0f;
    }

    private static float distance(float ax, float ay, float bx, float by) {
        return (float) Math.hypot(ax - bx, ay - by);
    }
}
