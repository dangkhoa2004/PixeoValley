package com.pixeovalley.client.screen;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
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
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.pixeovalley.core.data.GameData;
import com.badlogic.gdx.math.Vector2;
import com.pixeovalley.core.sim.AdminCommands;
import com.pixeovalley.core.sim.CharacterRules;
import com.pixeovalley.core.sim.ChatLog;
import com.pixeovalley.core.sim.Hero;
import com.pixeovalley.core.sim.ItemDef;
import com.pixeovalley.core.sim.ItemInstance;
import com.pixeovalley.core.sim.MonsterDef;
import com.pixeovalley.core.sim.MonsterScaling;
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
import com.pixeovalley.core.sim.WorldSkill;
import com.pixeovalley.core.sim.ZoneDef;
import java.util.ArrayList;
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
import com.pixeovalley.client.ui.Painter;
import com.pixeovalley.client.ui.hud.ZoneHud;
import com.pixeovalley.client.ui.panel.BagPanel;
import com.pixeovalley.client.ui.panel.ChatPanel;
import com.pixeovalley.client.ui.panel.CharacterPanel;
import com.pixeovalley.client.ui.panel.ForgePanel;
import com.pixeovalley.client.ui.widget.DialogBox;
import com.pixeovalley.client.world.LiveMinimap;
import com.pixeovalley.client.world.OverworldHud;
import com.pixeovalley.client.world.WorldLighting;
import com.pixeovalley.client.world.WorldEffectsRenderer;
import com.pixeovalley.client.world.WorldEntities;
import com.pixeovalley.client.world.WorldEntityRenderer;
import com.pixeovalley.client.world.WorldMapView;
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
    /** Sprite cho NPC không khai báo trường {@code sprite} trong npcs.json. */
    private static final String DEFAULT_NPC_SPRITE = "characters/heros/Wizard.aseprite";
    /** Nút chức năng ở góc dưới phải: ô vuông, icon trong assets/ui. */
    /** Khoảng cách từ đáy minimap tới nút Cài đặt, để chừa chỗ cho dòng tọa độ. */
    /** Chiều cao một dòng chữ HUD dưới minimap (dòng tọa độ, dòng FPS). */
    /** Nút Cài đặt nhỏ, sát mép trái, không có nhãn chữ. */
    /** Các nút xếp hàng dưới phải; Cài đặt nằm riêng dưới minimap. */
    /** Màu dùng lại mỗi khung hình hoặc mỗi sự kiện (không tạo Color mới trong vòng lặp vẽ). */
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
    private final ShapeRenderer shapes = new ShapeRenderer();
    /** Minimap quanh nhân vật, bản đồ toàn màn hình, và bộ vẽ các vật đứng trên bản đồ. */
    private final LiveMinimap minimap;
    private final OverworldHud hud;
    private final WorldEffectsRenderer effectsRenderer;
    private final WorldMapView worldMap;
    private final WorldEntityRenderer entities;
    /** Ánh sáng ngày đêm; null nếu máy không biên dịch được shader (khi đó vẽ như ban ngày). */
    private final LightRenderer lights;
    private final WorldLighting lighting;
    private final Map<String, ItemDef> itemDefs = new HashMap<>();
    /** Âm thanh đòn đánh và kỹ năng. */
    private final SfxPlayer sfx;
    /** Đèn đặt sẵn trên bản đồ (lớp Lights trong Tiled) có loại đèn hợp lệ, và ảnh của từng loại đèn. */
    private final List<WorldEntities.PlacedLight> placedLights = new ArrayList<>();
    private final Map<String, TextureRegion> lightSprites = new HashMap<>();
    /** Phút trong game của dòng tọa độ đã dựng, để chỉ dựng lại chuỗi khi cần. */
    private int locationMinute = -1;

    /** Mô phỏng thế giới chính: vị trí hero, quái, đạn, chiến đấu, tiến trình và nhiệm vụ. */
    private final OverworldRun run;
    private float stateTime;
    private boolean released;
    /** Thông báo ngắn ở trên các nút (ví dụ tính năng chưa có), tự ẩn sau vài giây. */
    private final TextureRegion[] buttonIcons = new TextureRegion[OverworldHud.Button.values().length];
    private final Painter painter;
    private final ForgePanel forgePanel;
    /** Khung chat (T mở) và lệnh gõ trong chat; {@link #adminMode} bật các lệnh admin. */
    private final ChatPanel chat;
    private final AdminCommands commands;
    private final boolean adminMode;
    /** Hero của mô phỏng (máu, MP, hồi chiêu) và kỹ năng theo ô 1-6; chỉ đọc để vẽ. */
    private final WorldHero hero;
    private final List<WorldSkill> skills;
    private final CharacterPanel characterPanel;
    private final BagPanel bagPanel;
    private final TextureRegion closeIcon;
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
    /** Ảnh nút tự động đánh khi bật và khi tắt. */
    private final TextureRegion autoOnIcon;
    private final TextureRegion autoOffIcon;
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
        for (OverworldHud.Button b : OverworldHud.Button.values()) {
            buttonIcons[b.ordinal()] = ctx.assets.image("ui/" + b.icon + ".png");
        }
        this.painter = new Painter(ctx.assets);
        this.closeIcon = ctx.assets.image("ui/close.png");
        this.dialog = new DialogBox(closeIcon);
        this.characterPanel = new CharacterPanel(ctx.assets, closeIcon);
        this.bagPanel = new BagPanel(ctx.assets, ctx.data, closeIcon);
        this.forgePanel = new ForgePanel(ctx.assets, ctx.data, closeIcon);
        this.chat = new ChatPanel(ctx.chatLog);
        this.commands = new AdminCommands(ctx.data.monsters());
        // Quyền admin theo hồ sơ (admin: true trong save/profile.json), hoặc bật cho cả máy bằng biến môi trường.
        this.adminMode = (ctx.profile != null && ctx.profile.admin())
                || AdminCommands.enabled(System.getenv(AdminCommands.ENV_VAR));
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
            MonsterDef base = monsterDefs.get(spawn.monsterId());
            if (base == null) {
                continue;
            }
            // Quái theo vùng mạnh dần: chỉ số lấy theo hệ số của vùng, sprite và đạn vẫn theo loại gốc.
            MonsterDef def = MonsterScaling.forZone(base, ctx.data.zones(), spawn.zoneId());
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
        this.autoOnIcon = ctx.assets.image("ui/auto_attack_enable.png");
        this.autoOffIcon = ctx.assets.image("ui/auto_attack_disable.png");
        this.tilesW = tilesW;
        this.tilesH = tilesH;
        this.tileSize = tileSize;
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
        this.minimap = new LiveMinimap(mapRenderer, mapWidth, mapHeight, tileSize);
        this.effectsRenderer = new WorldEffectsRenderer(batch, shapes, font, camera, hudCamera);
        this.hud = new OverworldHud(batch, font, hudCamera, painter, minimap, buttonIcons, slotFrame, autoOnIcon,
                autoOffIcon);
        this.worldMap = new WorldMapView(mapRenderer, batch, shapes, font, painter, closeIcon, npcs, ctx.data.quests(),
                this::npcSprite, mapWidth, mapHeight, tileSize, tilesH);
        this.entities = new WorldEntityRenderer(batch, shapes, camera, viewport, run, npcs, this::npcSprite, sprite,
                monsterSprites, projectileTextures, placedLights, lightSprites, ctx.lighting, SPRITE_SCALE);
        this.lighting = new WorldLighting(lights, ctx.lighting, ctx.day, placedLights, npcs, entities, effects);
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
        if (worldMap.isOpen()) {
            // Bản đồ lớn: nhân vật đứng yên; ESC, phím bản đồ hoặc nút đóng để thoát.
            worldMap.update(c);
            worldMap.draw(run.heroX(), run.heroY(), location, hudCamera);
            return;
        }
        hud.tick(dt);
        boolean dialogWasOpen = dialog.isOpen();
        boolean panelOpen = false;
        if (chat.isOpen()) {
            // Chat đang mở chặn thao tác với thế giới: gõ chữ, Enter gửi, ESC đóng. Hero đứng yên như khi có bảng.
            String line = chat.update(c);
            if (line != null) {
                submitChat(line);
            }
            panelOpen = true;
        } else if (dialogWasOpen) {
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
        } else if (c.chat) {
            // Mở chat ở khung hình này; ký tự 't' của phím T không được đưa vào ô nhập (khung này không đọc chữ).
            chat.open();
            panelOpen = true;
        } else if (c.forge) {
            forgePanel.open();
            panelOpen = true;
        } else if (c.map && ctx.store.settings().minimap()) {
            worldMap.open(run.heroX(), run.heroY());
            return;
        } else if (c.pause || c.cancel) {
            // Quay về menu chính. setScreen() gọi hide() ngay, nên không vẽ thêm trong khung này.
            game.setScreen(new MenuScreen(game, ctx));
            return;
        } else if (c.click) {
            float mx = Controls.mouseX();
            float my = Controls.mouseY(Gdx.graphics.getHeight());
            OverworldHud.Button button = hud.buttonAt(mx, my);
            if (button != null && runButton(button)) {
                // Đã chuyển sang màn hình khác: render() phải dừng ngay.
                return;
            }
            if (button == null && ctx.store.settings().minimap()
                    && minimap.contains(mx, my, Gdx.graphics.getHeight())) {
                worldMap.open(run.heroX(), run.heroY());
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
            minimap.render(run.heroX(), run.heroY());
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
        entities.drawShadows(ctx.day.sunSide());
        entities.drawEntities(stateTime);
        entities.drawProjectilesAndHealthBars();
        effectsRenderer.drawRings(effects);
        if (lit) {
            lights.endScene();
            lighting.draw(run.heroX(), run.heroY(), camera.combined, stateTime, run.projectiles());
        }
        hud.drawHint();
        if (showMinimap) {
            minimap.draw(batch, shapes, font, hudCamera, run.heroX(), run.heroY(), location);
        }
        hud.drawButtons();
        float topOffset = (sprite.frameHeight() - sprite.feetY()) * SPRITE_SCALE * 0.3f;
        effectsRenderer.drawLabels(run.heroX(), run.heroY(), topOffset,
                (float) Math.max(0, Math.min(1, hero.hp() / Math.max(1, hero.maxHp()))),
                (float) Math.max(0, Math.min(1, hero.mp() / Math.max(1, hero.maxMp()))),
                ctx.profile != null ? ctx.profile.name() : heroDef.name(), npcs, this::worldToScreen);
        effectsRenderer.drawTexts(effects, this::worldToScreen);
        drawQuestHud();
        drawInteractPrompt();
        drawZoneHud();
        drawChat();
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

    /**
     * Gửi một dòng chat. Dòng bắt đầu bằng "/" là lệnh: kết quả hiện ở kênh tổng như tin hệ thống.
     * Tin thường đi theo kênh đang chọn (Tab để đổi).
     */
    private void submitChat(String line) {
        if (AdminCommands.isCommand(line)) {
            AdminCommands.Reply reply = commands.execute(line, run, adminMode);
            ctx.chatLog.add(ChatLog.Channel.GLOBAL, ChatLog.SYSTEM_SENDER, reply.text());
            return;
        }
        ctx.chatLog.add(chat.channel(), ChatLog.SELF_SENDER, line);
    }

    /** Khung chat ở góc dưới trái, luôn vẽ sau HUD để không bị che. */
    private void drawChat() {
        painter.setProjection(hudCamera.combined);
        chat.draw(painter, font, hudCamera.viewportWidth);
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
                                : "Nhiệm vụ: " + quests.progress() + "/" + quest.objective().count()
                                + (quest.objective().type() == QuestDef.Objective.Type.COLLECT
                                        ? " nguyên liệu." : " quái.")));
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

    /** Sprite của một NPC; null hoặc chưa có thì lấy sprite mặc định. */
    private AnimatedSprite npcSprite(NpcDef npc) {
        AnimatedSprite s = npc == null ? null : npcSprites.get(npc.id());
        return s != null ? s : ctx.assets.sprite(DEFAULT_NPC_SPRITE);
    }

    /** Khung hình đứng yên hiện tại của một sprite NPC. */
    private TextureRegion npcFrame(AnimatedSprite sprite) {
        return sprite.animation("Idle").getKeyFrame(stateTime);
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
            minimap.dispose();
            worldMap.close();
            worldMap.dispose();
            entities.dispose();
            if (lights != null) {
                lights.dispose();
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

    /** Thực hiện chức năng của nút. Trả về true nếu đã chuyển sang màn hình khác. */
    private boolean runButton(OverworldHud.Button button) {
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
        hud.notify(text);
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

    private String zoneTitle() {
        ZoneDef currentZone = run.currentZone();
        if (currentZone == null) {
            return "Ngoài vùng hòa bình";
        }
        return currentZone.type() == ZoneDef.Type.TRAINING ? currentZone.name() : "Vùng chiến sự: " + currentZone.name();
    }

    /** Thanh tiêu đề nhiệm vụ: tên nhiệm vụ và việc cần làm theo pha hiện tại. */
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
        hud.drawQuest(title, objective);
    }

    /** Gợi ý nói chuyện khi đứng gần một NPC. */
    private void drawInteractPrompt() {
        if (dialog.isOpen()) {
            return;
        }
        NpcDef near = run.nearestNpc().orElse(null);
        if (near != null) {
            hud.drawInteractPrompt(near.name());
        }
    }

    /** Bình máu, mana, ô đánh thường, kỹ năng (chỉ tên) và nút tự động khi đứng ngoài vùng hòa bình. */
    private void drawZoneHud() {
        if (run.isPeaceful()) {
            return;
        }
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
        hud.drawZone(zoneTitle(), hero.basicCooldownRatio(), names, cooldowns, learned, run.autoAttack());
    }

    private void drawFps() {
        hud.drawFps(ctx.store.settings().showFps());
    }

    private static int clampInt(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }
}
