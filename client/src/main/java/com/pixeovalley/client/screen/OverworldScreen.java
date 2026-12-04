package com.pixeovalley.client.screen;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Cursor;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.FrameBuffer;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.maps.MapGroupLayer;
import com.badlogic.gdx.maps.MapLayer;
import com.badlogic.gdx.maps.tiled.TiledMap;
import com.badlogic.gdx.maps.tiled.TiledMapTileLayer;
import com.badlogic.gdx.maps.tiled.renderers.OrthogonalTiledMapRenderer;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.pixeovalley.core.data.GameData;
import com.badlogic.gdx.math.Vector2;
import com.pixeovalley.core.sim.CharacterRules;
import com.pixeovalley.core.sim.Hero;
import com.pixeovalley.core.sim.ItemDef;
import com.pixeovalley.core.sim.ItemInstance;
import com.pixeovalley.core.sim.MonsterDef;
import com.pixeovalley.core.sim.NpcDef;
import com.pixeovalley.core.sim.OverworldEvent;
import com.pixeovalley.core.sim.OverworldRun;
import com.pixeovalley.core.sim.OwnedItem;
import com.pixeovalley.core.sim.PlayerProfile;
import com.pixeovalley.core.sim.Progression;
import com.pixeovalley.core.sim.QuestDef;
import com.pixeovalley.core.sim.QuestTracker;
import com.pixeovalley.core.sim.Vault;
import com.pixeovalley.core.sim.WorldCombat;
import com.pixeovalley.core.sim.WorldConfig;
import com.pixeovalley.core.sim.WorldHero;
import com.pixeovalley.core.sim.WorldHit;
import com.pixeovalley.core.sim.WorldMonster;
import com.pixeovalley.core.sim.WorldMonsterSpawn;
import com.pixeovalley.core.sim.WorldProjectile;
import com.pixeovalley.core.sim.WorldSkill;
import com.pixeovalley.core.sim.ZoneDef;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import com.pixeovalley.client.app.AppContext;
import com.pixeovalley.client.audio.SfxPlayer;
import com.pixeovalley.client.asset.AnimatedSprite;
import com.pixeovalley.client.input.Controls;
import com.pixeovalley.client.render.WorldEffects;
import com.pixeovalley.client.render.lighting.LightRenderer;
import com.pixeovalley.client.render.lighting.LightingConfig;
import com.pixeovalley.client.render.lighting.SoftCircle;
import com.pixeovalley.client.ui.Painter;
import com.pixeovalley.client.ui.hud.ZoneHud;
import com.pixeovalley.client.ui.panel.BagPanel;
import com.pixeovalley.client.ui.panel.CharacterPanel;
import com.pixeovalley.client.ui.panel.ForgePanel;
import com.pixeovalley.client.ui.panel.NpcInfoPanel;
import com.pixeovalley.client.ui.widget.CloseButton;
import com.pixeovalley.client.ui.widget.DialogBox;
import com.pixeovalley.client.world.WorldEntities;
import com.pixeovalley.client.world.WorldGround;

/**
 * Màn hình thế giới chính (overworld.tmx): vẽ bản đồ, hero, quái, NPC, HUD và các bảng, nhận input.
 * Luật chơi (di chuyển, chiến đấu, EXP, vàng, nhiệm vụ, vùng, hồi sinh) nằm trong {@link OverworldRun}.
 *
 * <p>Map dùng ô 16 px, còn chỉ số trong dữ liệu (tầm, tốc độ) tính theo ô 32 px. Vì vậy nhân vật và tốc độ được
 * nhân với {@link #UNIT} để giữ tỉ lệ so với ô, và camera phóng to 2 lần để ô hiển thị cùng kích thước trên màn hình.
 */
public final class OverworldScreen extends ScreenAdapter {

    static final String MAP_PATH = "assets/maps/overworld.tmx";
    /** Đổi từ đơn vị dữ liệu (ô 32 px) sang pixel bản đồ (ô 16 px); cùng hệ số với mô phỏng. */
    private static final float UNIT = WorldMonster.UNIT;
    /** Zoom camera 0.5 làm mỗi ô 16 px hiện ra 32 px trên màn hình. */
    private static final float ZOOM = 0.5f;
    /** Sprite nhân vật: phóng to 2 lần, nhân với UNIT để giữ tỉ lệ so với ô. */
    private static final float SPRITE_SCALE = 2f * UNIT;
    private static final float MAX_FRAME_SECONDS = 1f / 30f;
    /** Chiều rộng minimap trên màn hình (pixel); chiều cao theo tỉ lệ bản đồ. */
    private static final float MINIMAP_W = 300;
    private static final float MINIMAP_MARGIN = 16;
    /** Số ô tile minimap hiển thị theo chiều ngang, quanh nhân vật (không vẽ cả bản đồ). */
    private static final float MINIMAP_VIEW_TILES = 40;
    /** Bản tổng quan bản đồ lớn được vẽ sẵn ở 1/OVERVIEW_DIV kích thước TMX (1 pixel cho 8 pixel bản đồ). */
    private static final int OVERVIEW_DIV = 8;
    /**
     * Dưới mức này (pixel màn hình cho mỗi pixel bản đồ) thì bản đồ lớn vẽ từ bản tổng quan cho mượt; từ mức này
     * trở lên thì vẽ TMX trực tiếp để sắc nét, khi đó số tile hiện trên màn hình đã ít.
     */
    private static final float OVERVIEW_MAX_PPU = 0.3f;
    /** Mức zoom của bản đồ toàn màn hình: 1 là vừa khít và tràn viền, tối đa phóng to 8 lần. */
    private static final float FULL_MIN_ZOOM = 1f;
    private static final float FULL_MAX_ZOOM = 8f;
    /** Mức zoom mở bản đồ: đủ gần để thấy tên và icon NPC. */
    private static final float FULL_DEFAULT_ZOOM = 2.5f;
    private static final float NPC_HEAD_W = 40;
    /** Sprite cho NPC không khai báo trường {@code sprite} trong npcs.json. */
    private static final String DEFAULT_NPC_SPRITE = "characters/heros/Wizard.aseprite";
    /** Chiều cao thanh tiêu đề trên cùng của bản đồ toàn màn hình. */
    private static final float FULL_BAR = 30;
    /** Nút chức năng ở góc dưới phải: ô vuông, icon trong assets/ui. */
    private static final float BUTTON_SIZE = 56;
    private static final float BUTTON_ICON = 40;
    private static final float BUTTON_GAP = 10;
    private static final float BUTTON_MARGIN = 16;
    /** Khoảng cách từ đáy minimap tới nút Cài đặt, để chừa chỗ cho dòng tọa độ. */
    private static final float SETTINGS_GAP = 34;
    /** Nút Cài đặt nhỏ, sát mép trái, không có nhãn chữ. */
    private static final float SETTINGS_SIZE = 44;
    /** Các nút xếp hàng dưới phải; Cài đặt nằm riêng dưới minimap. */
    private static final HudButton[] BOTTOM_ROW = {HudButton.HERO, HudButton.FORGE, HudButton.BAG};
    /** Màu dùng lại mỗi khung hình hoặc mỗi sự kiện (không tạo Color mới trong vòng lặp vẽ). */
    private static final Color HIT_FLASH = new Color(1f, 0.45f, 0.45f, 1f);
    private static final Color CAST_RING = new Color(0.45f, 0.85f, 1f, 1f);
    private static final Color EXP_TEXT = new Color(0.8f, 0.6f, 1f, 1f);
    private static final Color GOLD_TEXT = new Color(1f, 0.85f, 0.3f, 1f);
    private static final Color HEAL_TEXT = new Color(0.45f, 1f, 0.5f, 1f);
    private static final Color DAMAGE_TEXT = new Color(1f, 0.35f, 0.35f, 1f);
    private static final Color CRIT_TEXT = new Color(1f, 0.85f, 0.3f, 1f);
    private static final Color LOOT_TEXT = new Color(0.95f, 0.9f, 0.65f, 1f);
    /** Tên thư mục biome trong TMX (sau khi bỏ chữ " Biome") và tên hiển thị tiếng Việt. */
    private static final Map<String, String> BIOME_NAMES = Map.of(
            "Beach", "Bãi biển", "Desert", "Sa mạc", "Forest", "Rừng", "Highland", "Cao nguyên",
            "Plain", "Đồng bằng", "Snow", "Tuyết", "Water", "Vùng nước");

    private final Game game;
    private final AppContext ctx;
    private final GameData.HeroDef heroDef;
    private final TiledMap map;
    private final OrthogonalTiledMapRenderer mapRenderer;
    private final float mapWidth;
    private final float mapHeight;
    private final OrthographicCamera camera = new OrthographicCamera();
    private final Viewport viewport = new ScreenViewport(camera);
    private final OrthographicCamera hudCamera = new OrthographicCamera();
    private final SpriteBatch batch = new SpriteBatch();
    private final AnimatedSprite sprite;
    private final BitmapFont font;
    private final int tilesW;
    private final int tilesH;
    private final int tileSize;
    private final float minimapW;
    private final float minimapH;
    /** Minimap quanh nhân vật: camera riêng, vẽ lại mỗi khung hình vào FrameBuffer nhỏ. */
    private final OrthographicCamera liveCamera;
    private final FrameBuffer liveBuffer;
    private final TextureRegion liveRegion;
    /** Camera của bản đồ toàn màn hình: vẽ trực tiếp từ TMX ở độ phân giải màn hình để không mờ khi zoom. */
    private final OrthographicCamera fullCamera = new OrthographicCamera();
    /** Bản tổng quan bản đồ, vẽ một lần khi mở bản đồ lớn lần đầu (xem {@link #ensureOverview()}). */
    private FrameBuffer overviewBuffer;
    private TextureRegion overviewRegion;
    private final ShapeRenderer shapes = new ShapeRenderer();
    /** Ánh sáng ngày đêm; null nếu máy không biên dịch được shader (khi đó vẽ như ban ngày). */
    private final LightRenderer lights;
    private final float[] ambient = new float[3];
    private final Map<String, ItemDef> itemDefs = new HashMap<>();
    /** Loại vật trong khóa sắp xếp chiều sâu, và lề quanh khung nhìn để vật lớn ở mép vẫn được vẽ. */
    private static final int KIND_HERO = 0;
    private static final int KIND_NPC = 1;
    private static final int KIND_MONSTER = 2;
    private static final int KIND_LIGHT = 3;
    private static final float ENTITY_MARGIN = 96;
    /** Khóa sắp xếp chiều sâu của khung hình hiện tại, dùng lại giữa các khung để không cấp phát. */
    private long[] depthKeys = new long[128];
    private int depthCount;
    /** Âm thanh đòn đánh và kỹ năng. */
    private final SfxPlayer sfx;
    /** Đèn đặt sẵn trên bản đồ (lớp Lights trong Tiled) có loại đèn hợp lệ, và ảnh của từng loại đèn. */
    private final List<WorldEntities.PlacedLight> placedLights = new ArrayList<>();
    private final Map<String, TextureRegion> lightSprites = new HashMap<>();
    /** Ảnh tròn mềm cho bóng dưới chân hero, NPC và quái. */
    private final Texture shadowTexture = SoftCircle.create(64);
    /** Vị trí camera minimap lần vẽ trước; minimap chỉ vẽ lại khi camera dịch chuyển. */
    private float liveDrawnX = Float.NaN;
    private float liveDrawnY = Float.NaN;
    /** Phút trong game của dòng tọa độ đã dựng, để chỉ dựng lại chuỗi khi cần. */
    private int locationMinute = -1;

    /** Mô phỏng thế giới chính: vị trí hero, quái, đạn, chiến đấu, tiến trình và nhiệm vụ. */
    private final OverworldRun run;
    private float stateTime;
    private boolean released;
    /** Bản đồ toàn màn hình đang mở (bấm minimap để mở, chuột hoặc ESC để đóng). */
    private boolean mapOpen;
    /** Mức zoom hiện tại của bản đồ toàn màn hình và tâm đang nhìn (pixel bản đồ). */
    private float fullZoom = FULL_MIN_ZOOM;
    /** Trạng thái kéo chuột trên bản đồ lớn: phân biệt bấm (mở thẻ NPC) với kéo (di chuyển bản đồ). */
    private boolean fullPressed;
    private boolean fullMoved;
    private float fullPressX;
    private float fullPressY;
    private float fullLastX;
    private float fullLastY;
    private boolean fullCursorHand;
    /** Icon đầu NPC trên bản đồ lớn, cache theo sprite (nhiều NPC dùng chung một sprite). */
    private final Map<AnimatedSprite, TextureRegion> npcHeads = new HashMap<>();
    private float fullCx;
    private float fullCy;
    /** Thông báo ngắn ở trên các nút (ví dụ tính năng chưa có), tự ẩn sau vài giây. */
    private String notice = "";
    private float noticeTime;
    private final TextureRegion[] buttonIcons = new TextureRegion[HudButton.values().length];
    private final Painter painter;
    private final ForgePanel forgePanel;
    /** Hero của mô phỏng (máu, MP, hồi chiêu) và kỹ năng theo ô 1-6; chỉ đọc để vẽ. */
    private final WorldHero hero;
    private final List<WorldSkill> skills;
    private final CharacterPanel characterPanel;
    private final BagPanel bagPanel;
    private final NpcInfoPanel npcInfo;
    private final TextureRegion closeIcon;
    private final CloseButton fullClose;
    private final WorldEffects effects = new WorldEffects();
    /** Ảnh đạn và sprite Idle theo id loại quái. */
    private final Map<String, TextureRegion> projectileTextures = new HashMap<>();
    private final Map<String, AnimatedSprite> monsterSprites = new HashMap<>();
    /** Dòng tọa độ, biome và giờ hiện tại; biome chỉ tra lại khi nhân vật sang ô khác. */
    private String location = "";
    private String biome = "";
    private int biomeTileX = -1;
    private int biomeTileY = -1;
    /** NPC, nhiệm vụ chính tuyến, vùng và hộp hội thoại của thế giới chính. */
    private final List<NpcDef> npcs;
    /** Sprite của từng NPC theo id; NPC không khai báo sprite dùng {@link #DEFAULT_NPC_SPRITE}. */
    private final Map<String, AnimatedSprite> npcSprites;
    /** NPC đang nói chuyện, để hộp hội thoại hiện đúng chân dung. */
    private NpcDef talkingNpc;
    /** Nhiệm vụ chính tuyến của mô phỏng; chỉ đọc để vẽ. */
    private final QuestTracker quests;
    private final DialogBox dialog;
    private final TextureRegion slotFrame;
    private final Vector2 tmp = new Vector2();

    OverworldScreen(Game game, AppContext ctx, GameData.HeroDef heroDef) {
        this(game, ctx, heroDef, -1, -1);
    }

    /** {@code startX}, {@code startY} là vị trí chân nhân vật; số âm nghĩa là đặt ở giữa bản đồ. */
    OverworldScreen(Game game, AppContext ctx, GameData.HeroDef heroDef, float startX, float startY) {
        this.game = game;
        this.ctx = ctx;
        this.heroDef = heroDef;
        this.map = worldMap(ctx);
        int tilesW = map.getProperties().get("width", Integer.class);
        int tilesH = map.getProperties().get("height", Integer.class);
        int tileSize = map.getProperties().get("tilewidth", Integer.class);
        this.mapWidth = tilesW * tileSize;
        this.mapHeight = tilesH * tileSize;
        this.mapRenderer = new OrthogonalTiledMapRenderer(map, 1f);
        this.sprite = ctx.assets.sprite(heroDef.sprite());
        this.font = ctx.assets.font(14);
        this.camera.zoom = ZOOM;
        for (HudButton b : HudButton.values()) {
            buttonIcons[b.ordinal()] = ctx.assets.image("ui/" + b.icon + ".png");
        }
        this.painter = new Painter(ctx.assets);
        this.closeIcon = ctx.assets.image("ui/close.png");
        this.fullClose = new CloseButton(closeIcon);
        this.dialog = new DialogBox(closeIcon);
        this.characterPanel = new CharacterPanel(ctx.assets, closeIcon);
        this.bagPanel = new BagPanel(ctx.assets, ctx.data, closeIcon);
        this.npcInfo = new NpcInfoPanel(closeIcon);
        this.forgePanel = new ForgePanel(ctx.assets, ctx.data, closeIcon);
        Map<String, MonsterDef> monsterDefs = new HashMap<>();
        for (MonsterDef def : ctx.data.monsters()) {
            monsterDefs.put(def.id(), def);
        }
        WorldConfig worldConfig = ctx.data.world();
        WorldHero worldHero = new WorldHero(worldConfig, new Hero(heroDef.stats()), UNIT);
        PlayerProfile savedProfile = ctx.profile;
        Progression progression = savedProfile == null ? Progression.fresh() : savedProfile.progression();
        var land = WorldGround.of(map);
        List<WorldMonster> monsters = new ArrayList<>();
        for (WorldMonsterSpawn spawn : WorldEntities.monsters(map)) {
            MonsterDef def = monsterDefs.get(spawn.monsterId());
            if (def == null) {
                continue;
            }
            if (!monsterSprites.containsKey(def.id())) {
                monsterSprites.put(def.id(), ctx.assets.monster(def));
            }
            String shot = ctx.data.monsterProjectiles().get(def.id());
            if (shot != null && !projectileTextures.containsKey(def.id())) {
                projectileTextures.put(def.id(), ctx.assets.image(shot));
            }
            monsters.add(new WorldMonster(def, spawn.x(), spawn.y(), land, spawn.zoneId()));
        }
        this.npcs = ctx.data.npcs();
        this.npcSprites = new HashMap<>();
        for (NpcDef n : npcs) {
            String path = n.sprite() != null ? n.sprite() : DEFAULT_NPC_SPRITE;
            npcSprites.put(n.id(), ctx.assets.sprite(path));
        }
        QuestTracker questTracker = new QuestTracker(ctx.data.quests(),
                savedProfile == null ? 0 : savedProfile.questIndex(),
                savedProfile == null ? 0 : savedProfile.questPhase(),
                savedProfile == null ? 0 : savedProfile.questProgress());
        OverworldRun.World world = new OverworldRun.World(mapWidth, mapHeight, land, monsters, ctx.data.zones(), npcs);
        this.run = new OverworldRun(worldConfig, world, worldHero, progression, questTracker, ctx.vault,
                ctx.data.lootTable(), ctx.data.character(), new Random(), startX, startY);
        applyForgeDiscount();
        // Trang bị đang mặc trong kho cộng vào chỉ số; mặc trước khi khôi phục máu đã lưu để máu tối đa đã gồm
        // trang bị.
        run.setEquipment(loadoutItems());
        if (savedProfile != null && savedProfile.hasVitals()) {
            worldHero.restore(savedProfile.hp(), savedProfile.mp());
        } else {
            // Hero mới: đầy máu và MP theo chỉ số đã gồm trang bị.
            worldHero.revive();
        }
        this.hero = run.hero();
        this.skills = run.skills();
        this.quests = run.quests();
        this.slotFrame = ctx.assets.image("ui/skill_box.png");
        this.tilesW = tilesW;
        this.tilesH = tilesH;
        this.tileSize = tileSize;
        this.minimapW = MINIMAP_W;
        this.minimapH = MINIMAP_W * mapHeight / mapWidth;
        float viewW = MINIMAP_VIEW_TILES * tileSize;
        this.liveCamera = new OrthographicCamera(viewW, viewW * minimapH / minimapW);
        // Buffer có đúng số pixel của khung nhìn (1 pixel bản đồ = 1 pixel buffer), nên tile không bị lấy mẫu lệch
        // và không có vạch kẻ ở ranh giới tile; minimap chỉ co lại khi vẽ ra màn hình.
        this.liveBuffer = new FrameBuffer(Pixmap.Format.RGBA8888, Math.round(viewW),
                Math.round(viewW * minimapH / minimapW), false);
        this.liveRegion = new TextureRegion(liveBuffer.getColorBufferTexture());
        // FrameBuffer lưu ảnh lật dọc so với cách libGDX vẽ, nên phải lật lại khi hiển thị.
        liveRegion.flip(false, true);
        liveBuffer.getColorBufferTexture().setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        this.lights = createLights(ctx.lighting);
        this.sfx = new SfxPlayer(ctx.assets, ctx.store);
        for (WorldEntities.PlacedLight placed : WorldEntities.lights(map)) {
            LightingConfig.Light type = ctx.lighting.light(placed.type());
            if (type == null) {
                Gdx.app.error("OverworldScreen", "Bỏ qua đèn loại lạ trong bản đồ: " + placed.type());
                continue;
            }
            placedLights.add(placed);
            if (type.sprite() != null && !lightSprites.containsKey(placed.type())) {
                lightSprites.put(placed.type(), ctx.assets.pixelImage(type.sprite()));
            }
        }
    }

    /** Tạo bộ vẽ ánh sáng; shader lỗi trên máy này thì ghi log và chơi không có ánh sáng thay vì dừng game. */
    private static LightRenderer createLights(LightingConfig config) {
        try {
            return new LightRenderer(config);
        } catch (RuntimeException e) {
            Gdx.app.error("OverworldScreen", "Tắt ánh sáng: " + e.getMessage());
            return null;
        }
    }

    /** Bản đồ thế giới chính, lấy từ bộ nhớ dùng chung (đã nạp ở màn hình tải). Không có sẵn thì nạp ngay. */
    private static TiledMap worldMap(AppContext ctx) {
        if (!ctx.world.isLoaded(MAP_PATH, TiledMap.class)) {
            ctx.world.load(MAP_PATH, TiledMap.class);
            ctx.world.finishLoading();
        }
        return ctx.world.get(MAP_PATH, TiledMap.class);
    }

    @Override
    public void render(float delta) {
        float dt = Math.min(delta, MAX_FRAME_SECONDS);
        ctx.day.update(dt);
        // Camera HUD tính một lần mỗi khung hình; mọi phần vẽ trên màn hình dùng chung.
        hudCamera.setToOrtho(false, Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        viewport.apply();
        ctx.controls.poll();
        Controls c = ctx.controls;
        if (mapOpen) {
            // Bản đồ lớn: ESC hoặc nút đóng để thoát; kéo chuột để di chuyển; bấm icon NPC để xem thông tin.
            // Nhân vật đứng yên trong lúc mở bản đồ.
            if (c.cancel || c.pause || c.map) {
                closeFullMap();
            } else if (npcInfo.isOpen()) {
                npcInfo.update(c, Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
            } else {
                handleFullMapMouse(c);
                updateFullMap(c);
            }
            ScreenUtils.clear(0.02f, 0.02f, 0.03f, 1f);
            drawFullMap();
            if (npcInfo.isOpen()) {
                painter.setProjection(hudCamera.combined);
                npcInfo.draw(painter, hudCamera.viewportWidth, hudCamera.viewportHeight);
            }
            return;
        }
        noticeTime = Math.max(0f, noticeTime - dt);
        boolean dialogWasOpen = dialog.isOpen();
        boolean panelOpen = false;
        if (dialogWasOpen) {
            // Hộp thoại chặn thao tác với thế giới: Enter/Space hoặc bấm chuột để sang dòng tiếp, Esc đóng.
            dialog.update(c);
        } else if (forgePanel.isOpen()) {
            // Lò rèn chặn thao tác với thế giới; thao tác rèn/ghép lưu ngay vào kho.
            forgePanel.update(c, Gdx.graphics.getWidth(), Gdx.graphics.getHeight(), ctx.vault, dt);
            ctx.saveVault();
            // Cường hóa có thể đổi đồ đang mặc.
            run.setEquipment(loadoutItems());
            panelOpen = true;
        } else if (characterPanel.isOpen()) {
            // Bảng Nhân vật chặn thao tác với thế giới; học hoặc nâng cấp kỹ năng ngay tại bảng.
            CharacterPanel.Request request = characterPanel.update(c, Gdx.graphics.getWidth(),
                    Gdx.graphics.getHeight(), run.progression(), skills, run.character());
            if (request != null) {
                handleCharacterRequest(request);
            }
            panelOpen = true;
        } else if (bagPanel.isOpen()) {
            bagPanel.setSizeFactor((float) ctx.store.settings().uiScale());
            if (bagPanel.update(c, Gdx.graphics.getWidth(), Gdx.graphics.getHeight(), ctx.vault)) {
                ctx.saveVault();
                run.setEquipment(loadoutItems());
            }
            int use = bagPanel.takeUseRequest();
            if (use >= 0) {
                bagPanel.showNotice(potionMessage(run.usePotion(use)));
            }
            panelOpen = true;
        } else if (c.forge) {
            forgePanel.open();
            panelOpen = true;
        } else if (c.map && ctx.store.settings().minimap()) {
            openFullMap();
            return;
        } else if (c.pause || c.cancel) {
            // Quay về menu chính. setScreen() gọi hide() ngay, nên không vẽ thêm trong khung này.
            game.setScreen(new MenuScreen(game, ctx));
            return;
        } else if (c.click) {
            float mx = Controls.mouseX();
            float my = Controls.mouseY(Gdx.graphics.getHeight());
            HudButton button = buttonAt(mx, my);
            if (button != null && runButton(button)) {
                // Đã chuyển sang màn hình khác: render() phải dừng ngay.
                return;
            }
            if (button == null && ctx.store.settings().minimap() && minimapContains(mx, my)) {
                openFullMap();
            } else if (button == null && !run.isPeaceful() && handleCombatClick(mx, my)) {
                // Đã xử lý nút chiến đấu: đánh, kỹ năng hoặc bật/tắt tự động.
            } else if (button == null) {
                NpcDef clicked = npcAtMouse(mx, my);
                if (clicked != null) {
                    talkTo(clicked);
                }
            }
        }
        if (!dialogWasOpen && !dialog.isOpen() && !panelOpen && c.confirm) {
            NpcDef near = run.nearestNpc().orElse(null);
            if (near != null) {
                talkTo(near);
            }
        }

        if (!panelOpen && !dialog.isOpen()) {
            handleSkillKeys();
        }
        stateTime += dt;
        // Đang mở bảng hoặc hộp thoại thì hero đứng yên, nhưng quái và hồi chiêu vẫn chạy.
        run.update(dt, c.moveX, c.moveY, panelOpen || dialog.isOpen());
        effects.update(dt);
        sfx.update(dt);
        handleRunEvents();
        followHero();
        boolean showMinimap = ctx.store.settings().minimap();
        if (showMinimap) {
            renderLiveMinimap();
        }
        updateLocation();

        // Có ánh sáng thì thế giới vẽ vào FrameBuffer cảnh, rồi ghép với light map; HUD vẽ sau nên không bị tối.
        boolean lit = lights != null && ctx.store.settings().lighting();
        if (lit) {
            lights.beginScene();
        }
        ScreenUtils.clear(0.05f, 0.04f, 0.07f, 1f);
        camera.update();
        mapRenderer.setView(camera);
        mapRenderer.render();
        drawShadows();
        drawStandingEntities();
        drawProjectilesAndHealthBars();
        drawEffectRings();
        if (lit) {
            lights.endScene();
            drawLighting();
        }
        drawHint();
        if (showMinimap) {
            drawMinimap();
        }
        drawButtons();
        drawWorldLabels();
        drawEffectTexts();
        drawQuestHud();
        drawInteractPrompt();
        drawZoneHud();
        drawFps();
        if (dialog.isOpen() || characterPanel.isOpen()
                || forgePanel.isOpen() || bagPanel.isOpen()) {
            painter.setProjection(hudCamera.combined);
        }
        if (dialog.isOpen()) {
            AnimatedSprite speaker = npcSprite(talkingNpc);
            dialog.draw(painter, hudCamera.viewportWidth, hudCamera.viewportHeight,
                    speaker.headOf(npcFrame(speaker)));
        }
        if (bagPanel.isOpen()) {
            bagPanel.setSizeFactor((float) ctx.store.settings().uiScale());
            bagPanel.draw(painter, hudCamera.viewportWidth, hudCamera.viewportHeight, ctx.vault, sprite);
        }
        if (forgePanel.isOpen()) {
            forgePanel.draw(painter, hudCamera.viewportWidth, hudCamera.viewportHeight, ctx.vault);
        }
        if (characterPanel.isOpen()) {
            String heroName = ctx.profile != null ? ctx.profile.name() : heroDef.name();
            characterPanel.draw(painter, hudCamera.viewportWidth, hudCamera.viewportHeight, heroName, sprite,
                    run.progression(), skills, run.expPerLevel(), heroStatLines(), run.character());
        }
    }

    /** Bấm ô Đánh trên HUD. */
    private void manualAttack() {
        if (run.isPeaceful()) {
            showNotice("Ra khỏi vùng hòa bình để đánh quái.");
            return;
        }
        reportCast(run.basicAttack(), "Đánh thường");
    }

    /** Dùng kỹ năng ô {@code slot} (0-5). Chỉ dùng được ngoài vùng hòa bình. */
    private void castSkill(int slot) {
        if (run.isPeaceful()) {
            showNotice("Ra khỏi vùng hòa bình để dùng kỹ năng.");
            return;
        }
        WorldCombat.Cast cast = run.castSkill(slot);
        if (cast.performed()) {
            effects.ring(run.heroX(), run.heroY(), 48, CAST_RING);
        }
        reportCast(cast, skills.get(slot).name());
    }

    /** Phím kỹ năng 1-6 (đổi được trong Cài đặt) và phím uống bình máu. */
    private void handleSkillKeys() {
        Controls c = ctx.controls;
        for (int i = 0; i < WorldConfig.SKILL_SLOTS; i++) {
            if (c.skill[i]) {
                castSkill(i);
            }
        }
        if (c.potion) {
            showNotice(potionMessage(run.quickPotion()));
        }
    }

    /** Thông báo cho kết quả uống bình máu. */
    private static String potionMessage(OverworldRun.PotionResult result) {
        return switch (result) {
            case OK -> "Đã uống bình máu.";
            case NO_POTION -> "Không có bình máu trong túi.";
            case FULL_HP -> "Máu đang đầy.";
            case COOLDOWN -> "Chờ một chút rồi uống tiếp.";
            case NOT_A_POTION -> "Vật phẩm này không uống được.";
        };
    }

    /** Xử lý click trong HUD chiến đấu. Trả về true nếu click trúng một nút. */
    private boolean handleCombatClick(float mx, float my) {
        float w = Gdx.graphics.getWidth();
        float h = Gdx.graphics.getHeight();
        if (inside(ZoneHud.attackSlotRect(w, h), mx, my)) {
            manualAttack();
            return true;
        }
        for (int i = 0; i < WorldConfig.SKILL_SLOTS; i++) {
            if (inside(ZoneHud.skillSlotRect(w, h, i), mx, my)) {
                castSkill(i);
                return true;
            }
        }
        if (inside(ZoneHud.autoToggleRect(w, h), mx, my)) {
            run.setAutoAttack(!run.autoAttack());
            showNotice(run.autoAttack() ? "Tự động đánh: BẬT." : "Tự động đánh: TẮT.");
            return true;
        }
        return false;
    }

    private static boolean inside(float[] r, float mx, float my) {
        return mx >= r[0] && mx <= r[0] + r[2] && my >= r[1] && my <= r[1] + r[3];
    }

    /** Thông báo lý do khi đánh thường hoặc kỹ năng không thực hiện được. */
    private void reportCast(WorldCombat.Cast cast, String name) {
        switch (cast.result()) {
            case NO_TARGET -> showNotice("Không có quái trong tầm: " + name + ".");
            case NO_MANA -> showNotice("Không đủ MP để dùng " + name + ".");
            case COOLDOWN -> showNotice(name + " đang hồi chiêu.");
            case LOCKED -> showNotice("Chưa học " + name + ". Mở Nhân vật để học.");
            case OK -> {
            }
        }
    }

    /** Vẽ hiệu ứng và thông báo cho các sự kiện của mô phỏng trong khung này, rồi lưu nếu mô phỏng yêu cầu. */
    private void handleRunEvents() {
        for (OverworldEvent event : run.drainEvents()) {
            switch (event) {
                case OverworldEvent.Hit h -> showHit(h.hit());
                case OverworldEvent.Killed k -> {
                    WorldMonster m = k.monster();
                    effects.text(m.x(), m.y() + 40, "+" + k.exp() + " EXP", EXP_TEXT);
                    effects.text(m.x(), m.y() + 56, "+" + k.gold() + " vàng", GOLD_TEXT);
                }
                case OverworldEvent.Looted l -> showLoot(l);
                case OverworldEvent.QuestUpdate q -> quests.current().ifPresent(quest -> showNotice(
                        q.event() == QuestTracker.Event.OBJECTIVE_DONE
                                ? "Mục tiêu hoàn thành: hãy quay về " + npcName(quest.giver()) + " để nhận thưởng."
                                : "Nhiệm vụ: " + quests.progress() + "/" + quest.objective().count() + " quái."));
                case OverworldEvent.LevelUp l -> showNotice("Lên cấp " + l.level() + "! Nhận điểm kỹ năng để học thêm.");
                case OverworldEvent.Revived r -> showNotice("Bạn đã gục ngã và hồi sinh giữa bản đồ.");
                case OverworldEvent.HeroAttack a ->
                        sfx.play(a.skillId() == null ? heroDef.attackSfx() : skillSfx(a.skillId()));
            }
        }
        if (run.consumeSaveRequest()) {
            ctx.saveVault();
            persistState();
        }
    }

    /** Âm thanh của kỹ năng thế giới theo id (trường "sfx" trong world.json), hoặc null. */
    private String skillSfx(String skillId) {
        for (WorldSkill skill : skills) {
            if (skill.id().equals(skillId)) {
                return skill.def().sfx();
            }
        }
        return null;
    }

    /** Học hoặc nâng cấp kỹ năng {@code id} bằng số điểm kỹ năng quy định. */
    private void learnSkill(String id) {
        run.learnSkill(id);
        WorldSkill skill = skills.stream().filter(sk -> sk.id().equals(id)).findFirst().orElseThrow();
        showNotice(skill.name() + ": cấp " + run.progression().skillLevel(id) + "/" + skill.maxLevel() + ".");
    }

    /** Ghi toàn bộ trạng thái hero (vị trí, máu, MP, tiến trình, nhiệm vụ) vào hồ sơ trên đĩa. */
    private void persistState() {
        if (ctx.profile == null) {
            return;
        }
        ctx.saveProfile(ctx.profile.withPosition(run.heroX(), run.heroY())
                .withQuest(quests.index(), quests.phase(), quests.progress())
                .withVitals((float) hero.hp(), (float) hero.mp())
                .withProgression(run.progression())
                .withDayHour(ctx.day.hour()));
    }

    /** Số bay lên và vòng sáng cho một sự kiện đánh hoặc hồi máu. */
    private void showHit(WorldHit hit) {
        long rounded = Math.round(hit.amount());
        // Tắt "Hiện số sát thương" trong Cài đặt thì chỉ giữ vòng sáng khi đánh trúng.
        boolean numbers = ctx.store.settings().damageNumbers();
        if (hit.kind() == WorldHit.Kind.HEAL) {
            if (numbers && rounded > 0) {
                effects.text(hit.x(), hit.y() + 40, "+" + rounded, HEAL_TEXT);
            }
        } else if (hit.target() == WorldHit.Target.HERO) {
            if (numbers) {
                effects.text(hit.x(), hit.y() + 40, "-" + rounded, DAMAGE_TEXT);
            }
        } else {
            Color color = hit.kind() == WorldHit.Kind.CRIT ? CRIT_TEXT : Color.WHITE;
            if (numbers) {
                effects.text(hit.x(), hit.y() + 30, (hit.kind() == WorldHit.Kind.CRIT ? "!" : "") + rounded, color);
            }
            effects.ring(hit.x(), hit.y(), 14, color);
        }
    }

    /** Trang bị đang mặc trong kho, dựng thành vật phẩm có chỉ số. */
    private List<ItemInstance> loadoutItems() {
        List<ItemInstance> items = new ArrayList<>();
        ctx.vault.loadout().values().forEach(owned -> {
            ItemDef def = itemDef(owned.itemId());
            if (def != null) {
                items.add(Vault.instantiate(owned, def));
            }
        });
        return items;
    }

    /** Định nghĩa vật phẩm theo id; bảng tra dựng một lần, dùng lại cho đổi đồ và đồ rơi. */
    private ItemDef itemDef(String id) {
        if (itemDefs.isEmpty()) {
            for (ItemDef def : ctx.data.items()) {
                itemDefs.put(def.id(), def);
            }
        }
        return itemDefs.get(id);
    }

    /** Chữ bay lên cho đồ rơi: nguyên liệu màu vàng nhạt, trang bị theo màu độ hiếm; báo khi túi đầy phải bán. */
    private void showLoot(OverworldEvent.Looted loot) {
        WorldMonster m = loot.monster();
        float y = m.y() + 72;
        for (Map.Entry<String, Integer> e : loot.materials().entrySet()) {
            ItemDef def = itemDef(e.getKey());
            effects.text(m.x(), y, "+" + e.getValue() + " " + (def == null ? e.getKey() : def.name()), LOOT_TEXT);
            y += 16;
        }
        for (OwnedItem item : loot.items()) {
            ItemDef def = itemDef(item.itemId());
            effects.text(m.x(), y, def == null ? item.itemId() : def.name(), ForgePanel.rarityColor(item.rarity()));
            y += 16;
        }
        if (loot.soldGold() > 0) {
            showNotice("Túi đồ đầy: trang bị rơi ra được bán ngay, +" + loot.soldGold() + " vàng.");
        }
    }

    /**
     * Vẽ hero, NPC, quái và đèn đặt sẵn trong một lượt, theo chiều sâu: vật đứng xa hơn (chân cao hơn trên màn hình)
     * vẽ trước, vật gần vẽ sau, nên ai đứng trước thì che người đứng sau. Chỉ vẽ vật trong khung nhìn.
     */
    private void drawStandingEntities() {
        depthCount = 0;
        addDepth(run.heroY(), KIND_HERO, 0);
        for (int i = 0; i < npcs.size(); i++) {
            NpcDef n = npcs.get(i);
            if (inView(n.x(), n.y(), ENTITY_MARGIN)) {
                addDepth(n.y(), KIND_NPC, i);
            }
        }
        List<WorldMonster> monsters = run.monsters();
        for (int i = 0; i < monsters.size(); i++) {
            WorldMonster m = monsters.get(i);
            if (m.isAlive() && monsterSprites.containsKey(m.def().id()) && inView(m.x(), m.y(), ENTITY_MARGIN)) {
                addDepth(m.y(), KIND_MONSTER, i);
            }
        }
        for (int i = 0; i < placedLights.size(); i++) {
            WorldEntities.PlacedLight p = placedLights.get(i);
            if (lightSprites.containsKey(p.type()) && inView(p.x(), p.y(), ENTITY_MARGIN)) {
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
                case KIND_HERO -> drawHeroSprite();
                case KIND_NPC -> drawNpcSprite(npcs.get(index));
                case KIND_MONSTER -> drawMonsterSprite(monsters.get(index));
                default -> drawLightSprite(placedLights.get(index));
            }
        }
        batch.setColor(Color.WHITE);
        batch.end();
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

    private void drawHeroSprite() {
        String anim = run.moving() && sprite.has("Walk") ? "Walk" : "Idle";
        TextureRegion frame = sprite.animation(anim).getKeyFrame(stateTime);
        float w = frame.getRegionWidth() * SPRITE_SCALE;
        float h = frame.getRegionHeight() * SPRITE_SCALE;
        float left = run.heroX() - sprite.feetX() * SPRITE_SCALE;
        float bottom = run.heroY() - sprite.feetY() * SPRITE_SCALE;
        if (run.facingRight()) {
            batch.draw(frame, left, bottom, w, h);
        } else {
            // Lật ngang quanh mép trái: vị trí x được cộng thêm w vì scaleX âm vẽ về phía trái.
            batch.draw(frame, left + w, bottom, 0, 0, w, h, -1f, 1f, 0f);
        }
    }

    private void drawNpcSprite(NpcDef n) {
        AnimatedSprite s = npcSprite(n);
        TextureRegion frame = npcFrame(s);
        batch.draw(frame, n.x() - s.feetX() * SPRITE_SCALE, n.y() - s.feetY() * SPRITE_SCALE,
                frame.getRegionWidth() * SPRITE_SCALE, frame.getRegionHeight() * SPRITE_SCALE);
    }

    /** Quái vừa bị đánh thì nháy đỏ. */
    private void drawMonsterSprite(WorldMonster m) {
        AnimatedSprite s = monsterSprites.get(m.def().id());
        batch.setColor(m.flashLeft() > 0f ? HIT_FLASH : Color.WHITE);
        TextureRegion frame = s.animation("Idle").getKeyFrame(stateTime);
        batch.draw(frame, m.x() - s.feetX() * SPRITE_SCALE, m.y() - s.feetY() * SPRITE_SCALE,
                frame.getRegionWidth() * SPRITE_SCALE, frame.getRegionHeight() * SPRITE_SCALE);
        batch.setColor(Color.WHITE);
    }

    /** Đèn đặt sẵn (đèn lồng, đuốc): chân đèn đặt đúng vị trí. */
    private void drawLightSprite(WorldEntities.PlacedLight p) {
        float size = ctx.lighting.light(p.type()).spriteSize();
        batch.draw(lightSprites.get(p.type()), p.x() - size / 2, p.y(), size, size);
    }

    /** Đạn đang bay (vẽ trên mọi vật đứng) và thanh máu của quái bị thương. */
    private void drawProjectilesAndHealthBars() {
        batch.setProjectionMatrix(camera.combined);
        batch.begin();
        for (WorldProjectile shot : run.projectiles()) {
            TextureRegion tex = projectileTextures.get(shot.source());
            if (tex == null) {
                continue;
            }
            float w = tex.getRegionWidth() * SPRITE_SCALE;
            float h = tex.getRegionHeight() * SPRITE_SCALE;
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
            float top = m.y() + (sprite.frameHeight() - sprite.feetY()) * SPRITE_SCALE + 4;
            float ratio = (float) (m.hp() / m.def().maxHp());
            shapes.setColor(0f, 0f, 0f, 0.7f);
            shapes.rect(m.x() - 13, top - 1, 26, 6);
            shapes.setColor(0.8f, 0.15f, 0.15f, 1f);
            shapes.rect(m.x() - 12, top, 24 * ratio, 4);
        }
        shapes.end();
    }

    /** Vòng sáng khi đánh và dùng kỹ năng, vẽ trong thế giới (trước ánh sáng). */
    private void drawEffectRings() {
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
    private void drawEffectTexts() {
        if (effects.texts().isEmpty()) {
            return;
        }
        batch.setProjectionMatrix(hudCamera.combined);
        batch.begin();
        for (WorldEffects.Text t : effects.texts()) {
            float progress = t.age() / WorldEffects.TEXT_SECONDS;
            worldToScreen(t.x(), t.y() + progress * 24, tmp);
            font.setColor(t.color().r, t.color().g, t.color().b, 1f - progress);
            font.draw(batch, t.text(), tmp.x - 60, tmp.y, 120, Align.center, false);
        }
        font.setColor(Color.WHITE);
        batch.end();
    }

    /**
     * Ánh sáng ngày đêm: màu môi trường theo giờ trong game, đuốc của hero, đèn lồng NPC, đạn quái phát sáng và
     * chớp sáng khi đánh, rồi ghép với cảnh (bloom, chỉnh màu, vignette). Chỉ thêm nguồn sáng trong khung nhìn.
     */
    private void drawLighting() {
        LightingConfig cfg = lights.config();
        ctx.day.ambient(ambient);
        // Đèn chỉ có tác dụng khi trời tối: ban ngày tắt hẳn, chạng vạng sáng dần.
        float lamp = cfg.lampStrength(ctx.day.darkness());
        lights.beginLights(camera.combined, ambient);
        if (lamp > 0f) {
            for (int i = 0; i < placedLights.size(); i++) {
                WorldEntities.PlacedLight p = placedLights.get(i);
                LightingConfig.Light type = cfg.light(p.type());
                if (inView(p.x(), p.y(), type.radius())) {
                    lights.light(p.x(), p.y() + type.spriteSize() * 0.6f, type, lamp, stateTime, 31f + i * 2.3f);
                }
            }
            lights.light(run.heroX(), run.heroY() + 12, cfg.hero(), lamp, stateTime, 0f);
            for (int i = 0; i < npcs.size(); i++) {
                NpcDef n = npcs.get(i);
                if (inView(n.x(), n.y(), cfg.npc().radius())) {
                    // Đèn lồng cầm bên cạnh, không đặt ngay trên người để sprite NPC không bị chói.
                    lights.light(n.x() + 14, n.y() + 22, cfg.npc(), lamp, stateTime, i * 1.7f);
                }
            }
            for (WorldProjectile shot : run.projectiles()) {
                if (inView(shot.x(), shot.y(), cfg.projectile().radius())) {
                    lights.light(shot.x(), shot.y(), cfg.projectile(), lamp, stateTime, 0f);
                }
            }
            for (WorldEffects.Ring r : effects.rings()) {
                lights.light(r.x(), r.y(), cfg.flash(), lamp * (1f - r.age() / WorldEffects.RING_SECONDS),
                        stateTime, 0f);
            }
        }
        lights.endLights();
        lights.composite();
    }

    /**
     * Bóng mềm dưới chân hero, NPC và quái. Ban ngày bóng dài ra và lệch theo hướng mặt trời (sáng sớm đổ sang trái,
     * chiều tà đổ sang phải); giữa trưa và ban đêm bóng tròn ngắn ngay dưới chân.
     */
    private void drawShadows() {
        LightingConfig.Shadows cfg = ctx.lighting.shadows();
        float side = ctx.day.sunSide();
        float stretch = 1f + (cfg.length() - 1f) * Math.abs(side);
        float w = 26f * stretch;
        float h = 9f;
        float shift = side * (w - 26f) * 0.5f;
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

    /** Điểm (x, y) cộng bán kính {@code margin} có nằm trong khung nhìn của camera thế giới không. */
    private boolean inView(float x, float y, float margin) {
        float halfW = viewport.getWorldWidth() * camera.zoom / 2 + margin;
        float halfH = viewport.getWorldHeight() * camera.zoom / 2 + margin;
        return Math.abs(x - camera.position.x) <= halfW && Math.abs(y - camera.position.y) <= halfH;
    }

    /** Số khung hình mỗi giây ở góc dưới trái, khi bật "Hiện FPS" trong Cài đặt. */
    private void drawFps() {
        if (!ctx.store.settings().showFps()) {
            return;
        }
        batch.setProjectionMatrix(hudCamera.combined);
        batch.begin();
        font.setColor(Color.WHITE);
        font.draw(batch, "FPS: " + Gdx.graphics.getFramesPerSecond(), BUTTON_MARGIN, BUTTON_MARGIN + 14);
        batch.end();
    }

    /** Sprite của một NPC; null hoặc chưa có thì lấy sprite mặc định. */
    private AnimatedSprite npcSprite(NpcDef npc) {
        AnimatedSprite s = npc == null ? null : npcSprites.get(npc.id());
        return s != null ? s : ctx.assets.sprite(DEFAULT_NPC_SPRITE);
    }

    /** Khung hình đứng yên hiện tại của một sprite NPC. */
    private TextureRegion npcFrame(AnimatedSprite sprite) {
        return sprite.animation("Idle").getKeyFrame(stateTime);
    }

    /** Icon đầu (nửa trên khung đứng yên đầu tiên) của NPC, dùng trên bản đồ lớn. */
    private TextureRegion npcHead(NpcDef npc) {
        AnimatedSprite s = npcSprite(npc);
        return npcHeads.computeIfAbsent(s, sp -> sp.headOf(sp.animation("Idle").getKeyFrames()[0]));
    }

    /** Đổi vị trí điểm trong thế giới ra tọa độ màn hình (gốc dưới-trái, cùng hệ với HUD). */
    private void worldToScreen(float wx, float wy, Vector2 out) {
        float sw = Gdx.graphics.getWidth();
        float sh = Gdx.graphics.getHeight();
        out.set(sw / 2 + (wx - camera.position.x) / camera.zoom, sh / 2 + (wy - camera.position.y) / camera.zoom);
    }

    /** NPC nằm dưới con trỏ và đủ gần hero để nói chuyện, hoặc null. */
    private NpcDef npcAtMouse(float mx, float my) {
        float wx = camera.position.x + (mx - Gdx.graphics.getWidth() / 2f) * camera.zoom;
        float wy = camera.position.y + (my - Gdx.graphics.getHeight() / 2f) * camera.zoom;
        for (NpcDef n : npcs) {
            if (Math.hypot(n.x() - wx, n.y() + 20 - wy) < 40 && run.canTalk(n)) {
                return n;
            }
        }
        return null;
    }

    /** Hội thoại với NPC: lời thoại theo tiến trình nhiệm vụ chính tuyến; thưởng và lưu do mô phỏng xử lý. */
    private void talkTo(NpcDef npc) {
        OverworldRun.Talk talk = run.talkTo(npc);
        QuestDef before = talk.quest();
        List<String> lines = new ArrayList<>();
        switch (talk.event()) {
            case ACCEPTED -> lines.addAll(before.offer());
            case OBJECTIVE_DONE -> lines.add("Cảm ơn ngươi đã đến. Hãy quay về " + npcName(before.giver())
                    + " để nhận thưởng.");
            case COMPLETED -> {
                lines.addAll(before.done());
                lines.add("Ngươi nhận được " + before.gold() + " vàng và " + before.exp() + " EXP.");
                lines.add(quests.current().map(q -> "Nhiệm vụ tiếp theo: " + q.title())
                        .orElse("Ngươi đã hoàn thành chuỗi nhiệm vụ chính."));
            }
            default -> lines.add(npc.idle());
        }
        talkingNpc = npc;
        dialog.open(npc.name(), lines);
    }

    private String npcName(String id) {
        for (NpcDef n : npcs) {
            if (n.id().equals(id)) {
                return n.name();
            }
        }
        return id;
    }

    /**
     * Cập nhật dòng tọa độ: X, Y (theo ô tile, gốc Y ở trên như Tiled), biome và giờ trong game. Chuỗi chỉ dựng
     * lại khi hero sang ô khác hoặc sang phút mới.
     */
    private void updateLocation() {
        int tileX = clampInt((int) (run.heroX() / tileSize), 0, tilesW - 1);
        int tileYBottom = clampInt((int) (run.heroY() / tileSize), 0, tilesH - 1);
        int minute = ctx.day.minuteOfDay();
        boolean moved = tileX != biomeTileX || tileYBottom != biomeTileY;
        if (!moved && minute == locationMinute) {
            return;
        }
        if (moved) {
            biomeTileX = tileX;
            biomeTileY = tileYBottom;
            biome = biomeAt(tileX, tileYBottom);
        }
        locationMinute = minute;
        int tileY = tilesH - 1 - tileYBottom;
        location = "X: " + tileX + "  Y: " + tileY + "  ·  " + biome + "  ·  " + ctx.day.clock();
    }

    /**
     * Biome của ô: lấy từ các nhóm "… Biome" trong TMX, nhóm nào có ô Ground khác rỗng tại đó thì là biome đó.
     * Trả về "Không rõ" nếu ô không thuộc nhóm nào.
     */
    private String biomeAt(int tileX, int tileYBottom) {
        String found = findBiome(map.getLayers(), tileX, tileYBottom);
        return found != null ? found : "Không rõ";
    }

    /** Tìm biome trong các nhóm lồng nhau (Terrain › Forest Biome, Props › Forest Biome, ...). */
    private static String findBiome(Iterable<MapLayer> layers, int tileX, int tileYBottom) {
        for (MapLayer layer : layers) {
            if (!(layer instanceof MapGroupLayer group)) {
                continue;
            }
            if (group.getName().endsWith(" Biome") && hasGroundAt(group, tileX, tileYBottom)) {
                String key = group.getName().substring(0, group.getName().length() - " Biome".length());
                return BIOME_NAMES.getOrDefault(key, key);
            }
            String inner = findBiome(group.getLayers(), tileX, tileYBottom);
            if (inner != null) {
                return inner;
            }
        }
        return null;
    }

    private static boolean hasGroundAt(MapGroupLayer group, int tileX, int tileYBottom) {
        for (MapLayer child : group.getLayers()) {
            if (child instanceof TiledMapTileLayer tiles && "Ground".equals(child.getName())
                    && tiles.getCell(tileX, tileYBottom) != null) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height, true);
    }

    @Override
    public void hide() {
        release();
    }

    @Override
    public void dispose() {
        release();
        bagPanel.dispose();
    }

    private void release() {
        if (!released) {
            released = true;
            // Rời thế giới (sang menu, cài đặt, hoặc thoát game) thì ghi lại vị trí hero.
            PlayerProfile profile = ctx.profile;
            if (profile != null) {
                persistState();
            }
            // Bản đồ do ctx.world quản lý nên không giải phóng ở đây; lần sau vào lại vẫn dùng được.
            mapRenderer.dispose();
            batch.dispose();
            characterPanel.dispose();
            liveBuffer.dispose();
            shadowTexture.dispose();
            if (lights != null) {
                lights.dispose();
            }
            if (overviewBuffer != null) {
                overviewBuffer.dispose();
            }
            shapes.dispose();
            painter.dispose();
        }
    }

    /** Camera bám nhân vật, kẹp trong biên bản đồ; nếu bản đồ nhỏ hơn màn hình thì căn giữa. */
    private void followHero() {
        float viewW = viewport.getWorldWidth() * camera.zoom;
        float viewH = viewport.getWorldHeight() * camera.zoom;
        float cx = mapWidth <= viewW ? mapWidth / 2 : clamp(run.heroX(), viewW / 2, mapWidth - viewW / 2);
        float cy = mapHeight <= viewH ? mapHeight / 2 : clamp(run.heroY(), viewH / 2, mapHeight - viewH / 2);
        camera.position.set(cx, cy, 0);
    }

    /** Dòng chú thích ngắn ở đầu màn hình, vẽ trong hệ tọa độ màn hình. */
    private void drawHint() {
        batch.setProjectionMatrix(hudCamera.combined);
        batch.begin();
        font.setColor(Color.WHITE);
        font.draw(batch, "WASD di chuyển  ·  1-6 kỹ năng  ·  Q bình máu  ·  C lò rèn  ·  TAB bản đồ  ·  ESC menu",
                0, hudCamera.viewportHeight - 16, hudCamera.viewportWidth, Align.center, false);
        batch.end();
    }

    /**
     * Minimap quanh nhân vật: camera đặt tại nhân vật (kẹp trong biên bản đồ) rồi vẽ vào FrameBuffer nhỏ.
     * Chỉ vẽ lại khi camera minimap dịch chuyển; đứng yên thì dùng lại ảnh cũ.
     */
    private void renderLiveMinimap() {
        float halfW = liveCamera.viewportWidth / 2;
        float halfH = liveCamera.viewportHeight / 2;
        float cx = mapWidth <= liveCamera.viewportWidth ? mapWidth / 2 : clamp(run.heroX(), halfW, mapWidth - halfW);
        float cy = mapHeight <= liveCamera.viewportHeight ? mapHeight / 2 : clamp(run.heroY(), halfH, mapHeight - halfH);
        if (cx == liveDrawnX && cy == liveDrawnY) {
            // Bản đồ không đổi: ảnh minimap trong FrameBuffer vẫn đúng, không cần vẽ lại 29 layer.
            return;
        }
        liveDrawnX = cx;
        liveDrawnY = cy;
        liveCamera.position.set(cx, cy, 0);
        liveCamera.update();
        mapRenderer.setView(liveCamera);
        liveBuffer.begin();
        ScreenUtils.clear(0.05f, 0.04f, 0.07f, 1f);
        mapRenderer.render();
        liveBuffer.end();
    }

    /**
     * Minimap ở góc trên trái, có tọa độ X, Y (theo ô tile) ngay bên dưới. Gốc Y ở góc trên bản đồ,
     * giống cách Tiled hiển thị, nên khớp với số ô người làm map nhìn thấy.
     */
    private void drawMinimap() {
        float x = MINIMAP_MARGIN;
        float y = hudCamera.viewportHeight - MINIMAP_MARGIN - minimapH;

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapes.setProjectionMatrix(hudCamera.combined);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(0f, 0f, 0f, 0.6f);
        shapes.rect(x - 4, y - 4, minimapW + 8, minimapH + 8);
        shapes.end();

        batch.setProjectionMatrix(hudCamera.combined);
        batch.begin();
        batch.draw(liveRegion, x, y, minimapW, minimapH);
        batch.end();

        // Chấm nhân vật: vị trí tương đối so với tâm khung minimap (tâm là nhân vật, trừ khi kẹp ở mép bản đồ).
        float heroDotX = x + minimapW / 2 + (run.heroX() - liveCamera.position.x) / liveCamera.viewportWidth * minimapW;
        float heroDotY = y + minimapH / 2 + (run.heroY() - liveCamera.position.y) / liveCamera.viewportHeight * minimapH;
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(1f, 0.85f, 0.3f, 1f);
        shapes.circle(heroDotX, heroDotY, 3, 12);
        shapes.end();
        shapes.begin(ShapeRenderer.ShapeType.Line);
        shapes.setColor(0.95f, 0.8f, 0.35f, 1f);
        shapes.rect(x, y, minimapW, minimapH);
        shapes.end();

        batch.begin();
        font.setColor(Color.WHITE);
        font.draw(batch, location, x, y - 6, minimapW, Align.left, false);
        batch.end();
    }

    /** Nút chức năng: icon có sẵn trong assets/ui và nhãn hiện khi rê chuột. */
    private enum HudButton {
        SETTINGS("setting", "Cài đặt"),
        HERO("hero", "Nhân vật"),
        FORGE("forge", "Lò rèn"),
        BAG("chest", "Túi đồ");

        final String icon;
        final String label;

        HudButton(String icon, String label) {
            this.icon = icon;
            this.label = label;
        }
    }

    /**
     * Vị trí nút. Cài đặt nằm ngay dưới minimap (dưới dòng tọa độ); các nút còn lại xếp hàng dưới phải,
     * từ trái sang phải theo {@link #BOTTOM_ROW}.
     */
    private float[] buttonRect(HudButton b, float screenW, float screenH) {
        if (b == HudButton.SETTINGS) {
            float minimapBottom = screenH - MINIMAP_MARGIN - minimapH;
            return new float[] {0, minimapBottom - SETTINGS_GAP - SETTINGS_SIZE, SETTINGS_SIZE, SETTINGS_SIZE};
        }
        int n = BOTTOM_ROW.length;
        int index = Arrays.asList(BOTTOM_ROW).indexOf(b);
        float total = n * BUTTON_SIZE + (n - 1) * BUTTON_GAP;
        float x0 = screenW - BUTTON_MARGIN - total;
        return new float[] {x0 + index * (BUTTON_SIZE + BUTTON_GAP), BUTTON_MARGIN, BUTTON_SIZE, BUTTON_SIZE};
    }

    private HudButton buttonAt(float mx, float my) {
        float screenW = Gdx.graphics.getWidth();
        float screenH = Gdx.graphics.getHeight();
        for (HudButton b : HudButton.values()) {
            float[] r = buttonRect(b, screenW, screenH);
            if (mx >= r[0] && mx <= r[0] + r[2] && my >= r[1] && my <= r[1] + r[3]) {
                return b;
            }
        }
        return null;
    }

    /** Thực hiện chức năng của nút. Trả về true nếu đã chuyển sang màn hình khác. */
    private boolean runButton(HudButton button) {
        switch (button) {
            case SETTINGS -> {
                float x = run.heroX();
                float y = run.heroY();
                game.setScreen(new SettingsScreen(game, ctx, () -> new OverworldScreen(game, ctx, heroDef, x, y)));
                return true;
            }
            case HERO -> characterPanel.open();
            case FORGE -> forgePanel.open();
            case BAG -> bagPanel.open();
        }
        return false;
    }

    private void showNotice(String text) {
        notice = text;
        noticeTime = 2.5f;
    }

    /** Vẽ hàng nút dưới phải, nhãn của nút đang rê chuột và thông báo (nếu có). */
    private void drawButtons() {
        float screenW = hudCamera.viewportWidth;
        float screenH = hudCamera.viewportHeight;
        HudButton hovered = buttonAt(Controls.mouseX(), Controls.mouseY(screenH));

        // Chỉ vẽ icon, không có nền hay khung. Nút đang rê chuột được tô vàng.
        batch.setProjectionMatrix(hudCamera.combined);
        batch.begin();
        for (HudButton b : HudButton.values()) {
            float[] r = buttonRect(b, screenW, screenH);
            batch.setColor(b == hovered ? Color.GOLD : Color.WHITE);
            float icon = b == HudButton.SETTINGS ? SETTINGS_SIZE - 8 : BUTTON_ICON;
            float pad = (r[2] - icon) / 2;
            batch.draw(buttonIcons[b.ordinal()], r[0] + pad, r[1] + pad, icon, icon);
        }
        batch.setColor(Color.WHITE);
        // Nhãn luôn hiện: nút hàng dưới có nhãn ngay trên nút, nút Cài đặt có nhãn bên phải.
        for (HudButton b : HudButton.values()) {
            float[] r = buttonRect(b, screenW, screenH);
            font.setColor(b == hovered ? Color.GOLD : Color.WHITE);
            if (b != HudButton.SETTINGS) {
                font.draw(batch, b.label, r[0] - 30, r[1] + BUTTON_SIZE + 6, BUTTON_SIZE + 60, Align.center, false);
            }
        }
        if (noticeTime > 0f) {
            font.setColor(1f, 0.85f, 0.4f, Math.min(1f, noticeTime));
            font.draw(batch, notice, BUTTON_MARGIN, BUTTON_MARGIN + BUTTON_SIZE + 34, screenW - 2 * BUTTON_MARGIN,
                    Align.center, true);
        }
        font.setColor(Color.WHITE);
        batch.end();
    }

    /** Vùng minimap trên màn hình (gốc dưới-trái), dùng để nhận chuột. */
    private boolean minimapContains(float mx, float my) {
        float x = MINIMAP_MARGIN;
        float y = Gdx.graphics.getHeight() - MINIMAP_MARGIN - minimapH;
        return mx >= x && mx <= x + minimapW && my >= y && my <= y + minimapH;
    }

    /** Mở bản đồ toàn màn hình ở mức vừa khít, căn tâm vào nhân vật. */
    private void openFullMap() {
        mapOpen = true;
        fullZoom = FULL_DEFAULT_ZOOM;
        fullCx = run.heroX();
        fullCy = run.heroY();
    }

    /**
     * Cuộn chuột để phóng to/thu nhỏ quanh con trỏ: điểm bản đồ dưới con trỏ được giữ nguyên vị trí.
     * Sau đó kẹp tâm để khung nhìn không lộ ra ngoài bản đồ (mức vừa khít luôn kín màn hình).
     */
    private void updateFullMap(Controls c) {
        float screenW = Gdx.graphics.getWidth();
        float screenH = Gdx.graphics.getHeight();
        if (c.wheelSteps != 0) {
            float oldPpu = fullPixelsPerUnit(screenW, screenH);
            float dx = Controls.mouseX() - screenW / 2;
            float dy = Controls.mouseY(screenH) - screenH / 2;
            float pointX = fullCx + dx / oldPpu;
            float pointY = fullCy + dy / oldPpu;
            // Cuộn lên thu nhỏ, cuộn xuống phóng to (đảo chiều so với trước theo yêu cầu).
            fullZoom = clamp(fullZoom * (float) Math.pow(1.25, -c.wheelSteps), FULL_MIN_ZOOM, FULL_MAX_ZOOM);
            float newPpu = fullPixelsPerUnit(screenW, screenH);
            fullCx = pointX - dx / newPpu;
            fullCy = pointY - dy / newPpu;
        }
        float ppu = fullPixelsPerUnit(screenW, screenH);
        float visW = screenW / ppu;
        float visH = screenH / ppu;
        fullCx = visW >= mapWidth ? mapWidth / 2 : clamp(fullCx, visW / 2, mapWidth - visW / 2);
        fullCy = visH >= mapHeight ? mapHeight / 2 : clamp(fullCy, visH / 2, mapHeight - visH / 2);
    }

    /** Số pixel màn hình cho mỗi pixel bản đồ ở mức zoom hiện tại; mức 1 vừa khít màn hình, tràn viền. */
    private float fullPixelsPerUnit(float screenW, float screenH) {
        return Math.max(screenW / mapWidth, screenH / mapHeight) * fullZoom;
    }

    /**
     * Vẽ bản đồ toàn màn hình trực tiếp từ TMX, tràn viền và sắc nét ở mọi mức zoom. Chấm vàng là nhân vật,
     * thanh trên cùng ghi tọa độ X, Y và hướng dẫn thao tác.
     */
    private void drawFullMap() {
        float screenW = Gdx.graphics.getWidth();
        float screenH = Gdx.graphics.getHeight();
        float ppu = fullPixelsPerUnit(screenW, screenH);
        fullCamera.setToOrtho(false, screenW / ppu, screenH / ppu);
        fullCamera.position.set(fullCx, fullCy, 0);
        fullCamera.update();
        if (ppu < OVERVIEW_MAX_PPU) {
            ensureOverview();
            batch.setProjectionMatrix(fullCamera.combined);
            batch.begin();
            batch.draw(overviewRegion, 0, 0, mapWidth, mapHeight);
            batch.end();
        } else {
            mapRenderer.setView(fullCamera);
            mapRenderer.render();
        }

        float dotX = screenW / 2 + (float) (run.heroX() - fullCx) * ppu;
        float dotY = screenH / 2 + (float) (run.heroY() - fullCy) * ppu;
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapes.setProjectionMatrix(hudCamera.combined);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(0f, 0f, 0f, 0.55f);
        shapes.rect(0, screenH - FULL_BAR, screenW, FULL_BAR);
        shapes.setColor(1f, 0.85f, 0.3f, 1f);
        shapes.circle(dotX, dotY, 6, 16);
        shapes.end();

        batch.setProjectionMatrix(hudCamera.combined);
        batch.begin();
        drawFullMapNpcs(screenW, screenH, ppu);
        font.setColor(Color.GOLD);
        font.draw(batch, "BẢN ĐỒ THẾ GIỚI  ·  " + location
                        + "  ·  Kéo chuột để di chuyển  ·  Cuộn để zoom  ·  Bấm icon NPC để xem  ·  ESC đóng",
                0, screenH - 8, screenW, Align.center, false);
        font.setColor(Color.WHITE);
        batch.end();
        painter.setProjection(hudCamera.combined);
        fullClose.draw(painter, new float[] {0, 0, screenW, screenH});
    }

    /**
     * Vẽ sẵn toàn bộ bản đồ TMX vào một texture nhỏ (1/OVERVIEW_DIV). Làm một lần, sau đó bản đồ lớn ở mức zoom thấp
     * chỉ vẽ một quad, nên không còn giật và không có đường kẻ do ghép tile ở tỉ lệ lẻ.
     */
    private void ensureOverview() {
        if (overviewBuffer != null) {
            return;
        }
        int ow = Math.round(mapWidth / (float) OVERVIEW_DIV);
        int oh = Math.round(mapHeight / (float) OVERVIEW_DIV);
        overviewBuffer = new FrameBuffer(Pixmap.Format.RGBA8888, ow, oh, false);
        overviewBuffer.getColorBufferTexture().setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        overviewRegion = new TextureRegion(overviewBuffer.getColorBufferTexture());
        // Giống minimap: FrameBuffer lưu ảnh lật dọc so với cách libGDX vẽ.
        overviewRegion.flip(false, true);

        OrthographicCamera whole = new OrthographicCamera(mapWidth, mapHeight);
        whole.position.set(mapWidth / 2f, mapHeight / 2f, 0);
        whole.update();
        overviewBuffer.begin();
        Gdx.gl.glClearColor(0f, 0f, 0f, 0f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        mapRenderer.setView(whole);
        mapRenderer.render();
        overviewBuffer.end();
    }

    /** Vẽ icon đầu NPC (nửa trên sprite) và tên trên bản đồ lớn; chân icon đặt đúng vị trí NPC. Batch đã begin. */
    private void drawFullMapNpcs(float screenW, float screenH, float ppu) {
        for (NpcDef n : npcs) {
            float[] s = fullScreenPos(n.x(), n.y(), screenW, screenH, ppu);
            if (s[0] < -60 || s[0] > screenW + 60 || s[1] < -60 || s[1] > screenH + 60) {
                continue;
            }
            TextureRegion head = npcHead(n);
            float headH = headHeight(head);
            batch.draw(head, s[0] - NPC_HEAD_W / 2, s[1], NPC_HEAD_W, headH);
            font.setColor(1f, 0.9f, 0.6f, 1f);
            font.draw(batch, n.name(), s[0] - 120, s[1] + headH + 18, 240, Align.center, false);
        }
        font.setColor(Color.WHITE);
    }

    /** Chiều cao icon đầu NPC trên bản đồ lớn khi rộng {@link #NPC_HEAD_W}, giữ đúng tỉ lệ. */
    private static float headHeight(TextureRegion head) {
        return NPC_HEAD_W * head.getRegionHeight() / head.getRegionWidth();
    }

    /** Vị trí màn hình của một điểm trong thế giới khi bản đồ lớn đang hiển thị. */
    private float[] fullScreenPos(float wx, float wy, float screenW, float screenH, float ppu) {
        return new float[] {screenW / 2 + (wx - fullCx) * ppu, screenH / 2 + (wy - fullCy) * ppu};
    }

    /** NPC có icon nằm dưới con trỏ, hoặc null. */
    private NpcDef npcHeadAt(float mx, float my, float screenW, float screenH) {
        float ppu = fullPixelsPerUnit(screenW, screenH);
        for (NpcDef n : npcs) {
            float headH = headHeight(npcHead(n));
            float[] s = fullScreenPos(n.x(), n.y(), screenW, screenH, ppu);
            if (mx >= s[0] - NPC_HEAD_W / 2 && mx <= s[0] + NPC_HEAD_W / 2 && my >= s[1] && my <= s[1] + headH) {
                return n;
            }
        }
        return null;
    }

    /** Chuột trên bản đồ lớn: bấm nút đóng; kéo để di chuyển; thả chuột không kéo thì mở thẻ NPC đang bấm. */
    private void handleFullMapMouse(Controls c) {
        float screenW = Gdx.graphics.getWidth();
        float screenH = Gdx.graphics.getHeight();
        float mx = Controls.mouseX();
        float my = Controls.mouseY(screenH);
        if (c.click && CloseButton.hit(new float[] {0, 0, screenW, screenH}, mx, my)) {
            closeFullMap();
            return;
        }
        boolean down = Gdx.input.isButtonPressed(Input.Buttons.LEFT);
        if (down && !fullPressed) {
            fullPressed = true;
            fullMoved = false;
            fullPressX = mx;
            fullPressY = my;
            fullLastX = mx;
            fullLastY = my;
        }
        if (down && fullPressed) {
            if (Math.hypot(mx - fullPressX, my - fullPressY) > 4) {
                fullMoved = true;
            }
            if (fullMoved) {
                float ppu = fullPixelsPerUnit(screenW, screenH);
                fullCx -= (mx - fullLastX) / ppu;
                fullCy -= (my - fullLastY) / ppu;
            }
            fullLastX = mx;
            fullLastY = my;
        }
        if (!down && fullPressed) {
            fullPressed = false;
            if (!fullMoved) {
                NpcDef npc = npcHeadAt(mx, my, screenW, screenH);
                if (npc != null) {
                    openNpcInfo(npc);
                }
            }
        }
        boolean hand = (fullPressed && fullMoved) || npcHeadAt(mx, my, screenW, screenH) != null;
        if (hand != fullCursorHand) {
            fullCursorHand = hand;
            Gdx.graphics.setSystemCursor(hand ? Cursor.SystemCursor.Hand : Cursor.SystemCursor.Arrow);
        }
    }

    private void openNpcInfo(NpcDef npc) {
        int tileX = (int) (npc.x() / tileSize);
        int tileY = tilesH - 1 - (int) (npc.y() / tileSize);
        List<String> titles = ctx.data.quests().stream().filter(q -> q.giver().equals(npc.id()))
                .map(QuestDef::title).toList();
        npcInfo.show(npc, "X: " + tileX + "  Y: " + tileY, titles);
    }

    /** Đóng bản đồ lớn và trả con trỏ về mũi tên. */
    private void closeFullMap() {
        mapOpen = false;
        fullPressed = false;
        npcInfo.close();
        if (fullCursorHand) {
            fullCursorHand = false;
            Gdx.graphics.setSystemCursor(Cursor.SystemCursor.Arrow);
        }
    }

    /** Chỉ số hiện có của hero, hiện ở tab Tiềm năng của bảng Nhân vật. */
    private List<String> heroStatLines() {
        return List.of("Máu tối đa: " + Math.round(hero.maxHp()), "MP tối đa: " + Math.round(hero.maxMp()),
                "Tấn công: " + Math.round(hero.attackPower()),
                String.format("Phòng thủ: %.1f", hero.defense()),
                String.format("Tỉ lệ chí mạng: %.0f%%", hero.critChance() * 100),
                String.format("Tốc độ đánh: %.2f/s", 1.0 / hero.cooldownSeconds()));
    }

    /** Học kỹ năng, cộng điểm tiềm năng hoặc chọn nghề theo yêu cầu từ bảng Nhân vật. */
    private void handleCharacterRequest(CharacterPanel.Request request) {
        switch (request.kind()) {
            case SKILL -> learnSkill(request.id());
            case POTENTIAL -> characterPanel.showNotice(switch (run.addPotential(request.id())) {
                case OK -> "Đã cộng 1 điểm vào " + run.character().attribute(request.id()).name() + ".";
                case NO_POINTS -> "Hết điểm tiềm năng. Lên cấp để nhận thêm.";
                case UNKNOWN -> "Thuộc tính không tồn tại.";
            });
            case PROFESSION -> {
                CharacterRules.Profession p = run.character().profession(request.id());
                characterPanel.showNotice(switch (run.chooseProfession(request.id())) {
                    case OK -> "Đã theo nghề " + p.name() + ".";
                    case LOCKED -> p.name() + " mở khóa ở Cấp " + p.unlockLevel() + ".";
                    case ALREADY -> "Đang theo nghề " + p.name() + " rồi.";
                    case NOT_ENOUGH_GOLD -> "Cần " + run.character().professionChangeGold() + " vàng để đổi nghề.";
                    case UNKNOWN -> "Nghề không tồn tại.";
                });
                applyForgeDiscount();
                ctx.saveVault();
            }
        }
    }

    /** Lò rèn giảm giá theo nghề đang theo (Thợ Rèn). */
    private void applyForgeDiscount() {
        forgePanel.setGoldMultiplier(1 - run.professionEffects().forgeGoldDiscount());
    }

    /** NPC chỉ hiện tên khi ở gần hero (pixel bản đồ), để các tên không chồng lên nhau. */
    private static final float LABEL_RANGE = 260;

    /**
     * Tên trên đầu hero và NPC. Khi hero mất máu, thanh máu hiện ngay dưới đầu và tên được đẩy lên trên.
     */
    private void drawWorldLabels() {
        float topOffset = (sprite.frameHeight() - sprite.feetY()) * SPRITE_SCALE * 0.3f;
        worldToScreen(run.heroX(), run.heroY() + topOffset, tmp);
        float hx = tmp.x;
        float hy = tmp.y;
        // Thanh HP và MP mỏng nằm ngay dưới tên người chơi, luôn hiện.
        float hpRatio = (float) Math.max(0, Math.min(1, hero.hp() / Math.max(1, hero.maxHp())));
        float mpRatio = (float) Math.max(0, Math.min(1, hero.mp() / Math.max(1, hero.maxMp())));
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
        String playerName = ctx.profile != null ? ctx.profile.name() : heroDef.name();
        font.draw(batch, playerName, hx - 100, hy + 28, 200, Align.center, false);
        font.setColor(1f, 0.9f, 0.6f, 1f);
        for (NpcDef n : npcs) {
            if (Math.hypot(n.x() - run.heroX(), n.y() - run.heroY()) > LABEL_RANGE) {
                continue;
            }
            worldToScreen(n.x(), n.y() + topOffset, tmp);
            font.draw(batch, n.name(), tmp.x - 120, tmp.y + 8, 240, Align.center, false);
        }
        font.setColor(Color.WHITE);
        batch.end();
    }

    /** Nhiệm vụ đang làm ở góc trên phải: tên nhiệm vụ và mục tiêu hiện tại. */
    private void drawQuestHud() {
        String title;
        String objective;
        if (quests.current().isEmpty()) {
            title = "Chuỗi nhiệm vụ chính đã hoàn thành";
            objective = "";
        } else {
            QuestDef q = quests.current().get();
            title = q.title();
            objective = switch (quests.phase()) {
                case QuestTracker.PHASE_OFFER -> "Nói chuyện với " + npcName(q.giver()) + " để nhận nhiệm vụ";
                case QuestTracker.PHASE_ACTIVE -> q.objective().text();
                default -> "Quay về " + npcName(q.giver()) + " để nhận thưởng";
            };
        }
        float right = hudCamera.viewportWidth - BUTTON_MARGIN;
        float top = hudCamera.viewportHeight;
        batch.setProjectionMatrix(hudCamera.combined);
        batch.begin();
        font.setColor(Color.GOLD);
        font.draw(batch, title, 0, top - 44, right, Align.right, false);
        font.setColor(Color.WHITE);
        font.draw(batch, objective, 0, top - 64, right, Align.right, false);
        batch.end();
    }

    /** Gợi ý nói chuyện khi đứng gần một NPC. */
    private void drawInteractPrompt() {
        if (dialog.isOpen()) {
            return;
        }
        NpcDef near = run.nearestNpc().orElse(null);
        if (near == null) {
            return;
        }
        batch.setProjectionMatrix(hudCamera.combined);
        batch.begin();
        font.setColor(Color.GOLD);
        font.draw(batch, "[Enter] hoặc bấm vào NPC để nói chuyện với " + near.name(), 0,
                hudCamera.viewportHeight - 84, hudCamera.viewportWidth, Align.center, false);
        font.setColor(Color.WHITE);
        batch.end();
    }

    /** Bình máu, mana, ô đánh thường, kỹ năng (chỉ tên) và nút tự động khi đứng ngoài vùng hòa bình. */
    private void drawZoneHud() {
        if (run.isPeaceful()) {
            return;
        }
        painter.setProjection(hudCamera.combined);
        int n = skills.size();
        String[] names = new String[n];
        float[] cooldowns = new float[n];
        boolean[] learned = new boolean[n];
        for (int i = 0; i < n; i++) {
            WorldSkill skill = skills.get(i);
            int level = run.progression().skillLevel(skill.id());
            names[i] = skill.name();
            learned[i] = level > 0;
            cooldowns[i] = hero.skillCooldownRatio(i, skill.cooldownAt(Math.max(1, level)));
        }
        ZoneHud.draw(painter, hudCamera.viewportWidth, hudCamera.viewportHeight, zoneTitle(), hero.hp(), hero.maxHp(),
                hero.mp(), hero.maxMp(), hero.basicCooldownRatio(), names, cooldowns, learned, run.autoAttack(), slotFrame);
    }

    private String zoneTitle() {
        ZoneDef currentZone = run.currentZone();
        if (currentZone == null) {
            return "Ngoài vùng hòa bình";
        }
        return currentZone.type() == ZoneDef.Type.TRAINING ? currentZone.name() : "Vùng chiến sự: " + currentZone.name();
    }

    private static int clampInt(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }
}
