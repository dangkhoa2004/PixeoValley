# BỐI CẢNH DỰ ÁN — PIXEOVALLEY

## 1. Tổng quan dự án

PixeoValley là một game nhập vai (RPG) fantasy **thế giới mở 2D**, nhìn từ trên xuống, đồ họa pixel art, có ánh sáng ngày đêm.

Người chơi tạo nhân vật, đi lại trên một bản đồ lớn, nói chuyện với NPC, làm chuỗi nhiệm vụ chính tuyến, đánh quái ở các vùng chiến sự, nhận EXP và đồ rơi, học kỹ năng, mặc và rèn trang bị.

QUAN TRỌNG:

- PixeoValley KHÔNG phải là game mô phỏng lập trình. Không triển khai cơ chế lập trình, AI monster dựa trên script hay gameplay kiểu Code Market, trừ khi người dùng yêu cầu rõ ràng.
- **Chế độ hầm ngục (phó bản) và hệ thống Core đã bị gỡ hoàn toàn** theo yêu cầu của người dùng. Người dùng sẽ tự thiết kế hầm ngục sau. **Không tự dựng lại** hầm ngục, Core, Trạm nghiên cứu, bậc thử thách hay các hệ thống roguelite cũ khi chưa được yêu cầu rõ ràng.

---

## 2. Nền tảng kỹ thuật

- Ngôn ngữ: **Java 21**.
- Build tool: **Gradle** (Groovy DSL), hai module:
  - `core`: mô phỏng gameplay và nạp dữ liệu, Java thuần (không phụ thuộc libGDX), dùng Gson đọc JSON.
  - `client`: game desktop libGDX (render, input, UI, âm thanh, lưu trữ).
- Framework game: **libGDX** (LWJGL3 desktop).
- Nền tảng mục tiêu: desktop (Windows, Linux, macOS).
- Công cụ asset: Aseprite (sprite `.aseprite`), Tiled (bản đồ `.tmx`, dự án `assets/maps/pixeovalley.tiled-project`).
- Quản lý mã nguồn: git (nhánh `main`).

Engine cũ (Godot) đã bị gỡ. Không tạo lại file, cấu hình hay tham chiếu nào tới Godot.

Lệnh thường dùng:

- `./gradlew test` — chạy toàn bộ unit test (JUnit 5).
- `./gradlew run` — chạy game từ thư mục gốc.
- `./gradlew dist` — tạo bản chạy `dist/PixeoValley/PixeoValley.bat` (chỉ chép asset thật sự cần).

---

## 3. Gameplay hiện có

- **Nhân vật:** 5 nhân vật chọn khi tạo hồ sơ (`hero.json`). Mở game là vào thẳng thế giới chính; người chơi mới qua màn tạo nhân vật. Menu chính (ESC) chỉ để xem nhân vật và Cài đặt; ESC lần nữa quay lại thế giới.
- **Thế giới chính:** bản đồ `overworld.tmx` 1808 x 1360 ô (ô 16 px), nhiều biome, sông, đường mòn, cây cối. Có vùng hòa bình (làng), khu tập luyện và các vùng chiến sự (`zones.json`).
- **Chiến đấu:** tự động đánh thường khi có quái trong tầm (bật/tắt được), 6 kỹ năng phím 1–6 tốn MP (`world.json`). Quái đuổi theo, đánh gần hoặc bắn đạn, chết thì hồi sinh sau một lúc. Hero hết máu thì hồi sinh giữa bản đồ.
- **Tiến trình:** EXP và cấp (60 EXP x cấp), mỗi cấp tăng máu, tấn công, phòng thủ theo `levelGrowth` trong `world.json`; điểm kỹ năng để học/nâng 6 kỹ năng thế giới.
- **Vùng chiến sự:** quái mạnh dần theo thứ tự nhiệm vụ (khu tập luyện chỉ có quái yếu nhất); `WorldMapDataTest` kiểm tra điều này.
- **Nhiệm vụ:** 120 nhiệm vụ chính tuyến (nói chuyện, đến vùng, hạ quái) với 30 NPC (`quests.json`, `npcs.json`).
- **Đồ rơi:** quái rơi nguyên liệu, trang bị và bình máu theo `loot.json`; quái mạnh rơi nhiều hơn. Túi đầy (20 món) thì món rơi ra được bán ngay.
- **Bình máu:** phím Q uống bình nhỏ nhất đủ bù máu thiếu, hoặc nút Sử dụng trong Túi đồ; hồi chiêu 1.5 giây.
- **Tiềm năng và nghề nghiệp:** mỗi cấp cho 3 điểm tiềm năng cộng vào 4 thuộc tính (Sức mạnh, Trí tuệ, Thể lực, Nhanh nhẹn); 4 nghề mở theo cấp (Thợ Rèn giảm giá lò rèn, Giả Kim tăng hồi máu của bình, Thợ Săn tăng đồ rơi và vàng, Khai Khoáng tăng nguyên liệu). Nghề đầu miễn phí, đổi nghề tốn vàng (`character.json`, `CharacterRules`).
- **Trang bị và túi đồ:** trang bị đang mặc cộng vào chỉ số (máu, tấn công, chí mạng, hút máu, tốc độ...).
- **Lò rèn:** chế tạo theo công thức, rèn cấp, ép ngọc, giả kim, chạm khắc, khắc cổ ngữ, giải trừ (`forge.json`, `recipes.json`).
- **Ánh sáng ngày đêm:** giờ trong game chạy liên tục và được lưu trong hồ sơ; đèn lồng, đuốc, đèn NPC, đạn và đòn đánh phát sáng; bloom, chỉnh màu kiểu phim, vignette, bóng mềm dưới chân (`lighting.json`).
- **Âm thanh:** đòn đánh và kỹ năng có âm thanh, theo âm lượng trong Cài đặt.
- **Phím:** 1-6 kỹ năng, Q bình máu, C lò rèn, TAB bản đồ, ESC menu; đổi được trong Cài đặt (`Action`).
- **Thứ tự vẽ:** hero, NPC, quái và đèn đặt sẵn được sắp theo chiều sâu (chân thấp hơn vẽ sau).

---

## 4. Định hướng hình ảnh

- **2D nhìn từ trên xuống**, tile map 16 px phóng 2 lần (camera zoom 0.5), nhân vật và quái là sprite pixel art. Định hướng 2.5D/3D cũ không còn dùng; chỉ đổi khi người dùng yêu cầu.
- Pixel art phải giữ nét (filter nearest cho sprite và cảnh).
- Không khí tham chiếu: làng ban đêm ấm áp với đèn lồng cam, nền xanh rêu tối, chỉnh màu dịu kiểu phim.
- Ánh sáng vẽ trên thế giới, **HUD và chữ vẽ sau ánh sáng** để luôn dễ đọc.
- UI 2D dùng phong cách pixel đồng bộ; icon pixel 16x16 trong `assets/ui/icons`.
- Môi trường, sprite, UI và icon dùng chung bảng màu và độ tương phản.

---

## 5. Kiến trúc mã nguồn

Nguyên tắc:

- **Tách mô phỏng khỏi trình bày.** Luật chơi nằm trong `core` (Java thuần, test bằng JUnit). `client` chỉ đọc trạng thái, gửi input và vẽ.
- **Dữ liệu tách khỏi code.** Chỉ số, kỹ năng, quái, vật phẩm, đồ rơi, nhiệm vụ, vùng, ánh sáng đều nằm trong `assets/data/*.json`. Không viết cứng nội dung vào code.
- **Tái sử dụng trước khi thêm mới.** Kiểm tra class sẵn có trước khi tạo hệ thống mới.

Các class chính:

- `core/sim/OverworldRun`: toàn bộ luật chơi thế giới chính (di chuyển, quái, đạn, chiến đấu, EXP, vàng, đồ rơi, nhiệm vụ, vùng, hồi sinh). Phát `OverworldEvent` để màn hình vẽ hiệu ứng và phát âm thanh; báo khi cần lưu qua `consumeSaveRequest()`.
- `core/sim/Hero`: mô hình chỉ số (gốc + trang bị + bonus tạm thời). `WorldHero` thêm MP, hồi máu và hồi chiêu ô kỹ năng.
- `core/sim/Combat`: công thức sát thương, chí mạng, phòng thủ dùng chung.
- `core/sim/WorldCombat`, `WorldSkill`: đánh thường và kỹ năng (mỗi loại kỹ năng là một lớp con, chọn theo `kind` trong dữ liệu).
- `core/sim/CharacterRules`: điểm tiềm năng, thuộc tính, nghề và hiệu ứng nghề (`Effects`); `Progression` lưu điểm đã cộng và nghề.
- `core/sim/Forge`: mỗi thao tác có hàm `check...` chỉ kiểm tra (UI dùng để làm mờ nút) và hàm thực hiện gọi lại đúng hàm đó.
- `core/sim/LootTable`, `Vault`, `VaultCodec`, `PlayerProfile`, `QuestTracker`, `Progression`.
- `core/data/GameData`: điểm duy nhất biết định dạng JSON.
- `client/screen/OverworldScreen`: điều phối màn thế giới (HUD, bảng, input). Phần vẽ tách ra `client/world`: `WorldEntityRenderer` (bóng, thực thể sắp theo chiều sâu, đạn, thanh máu), `LiveMinimap`, `WorldMapView` (bản đồ TAB).
- `client/render/lighting`: `LightRenderer` (cảnh vào FrameBuffer, light map nửa độ phân giải có dải vượt sáng, shader `assets/shaders/lighting.frag`), `DayCycle`, `LightingConfig`.
- `client/audio/SfxPlayer`, `client/persistence/*` (lưu hồ sơ JSON trong `save/`, kho và cài đặt trong Preferences).

Đơn vị:

- Mô phỏng thế giới tính theo **pixel bản đồ** (ô 16 px), gốc tọa độ dưới-trái.
- Chỉ số trong dữ liệu (tầm đánh, tốc độ của hero và quái) tính theo **đơn vị dữ liệu = ô 32 px**; nhân với `WorldMonster.UNIT = 0.5` để ra pixel bản đồ.

Bản đồ:

- `overworld.tmx` có nhóm `Entities` đặt tay trong Tiled: lớp `NPC`, `Monsters` (property `monster`, `zone`, `wx`, `wy`), `Zones`, `Lights` (property `light` = tên loại đèn trong `lighting.json`, `wx`, `wy`). `wx`/`wy` là tọa độ game (gốc dưới-trái).
- Cây, bụi, đá nằm trong nhóm `Props` dưới dạng tile layer xếp chồng (`Props 1`, `Props 2`...). libGDX không vẽ tile object, nên không dùng object layer cho đồ trang trí.
- `assets/maps/gen_map.py` sinh địa hình và Props, **không** sinh nhóm `Entities`; chạy lại script sẽ mất phần đặt tay đó.

---

## 6. Nguyên tắc phát triển

Trước khi triển khai một tính năng:

1. Kiểm tra cấu trúc dự án và đọc các class, file dữ liệu liên quan.
2. Hiểu kiến trúc hiện tại và tái sử dụng chức năng có sẵn.
3. Không giả định dự án đang trống.

Khi làm:

- Giữ nguyên chức năng hiện có trừ khi người dùng yêu cầu thay đổi.
- Ưu tiên thay đổi nhỏ, tăng dần, có thể kiểm thử. Logic mô phỏng phải có unit test.
- Test client: `PanelLayoutTest` (ô bấm của các bảng không chồng nhau, nằm trong khung) và `AssetReferenceTest` (mọi đường dẫn asset trong code và `assets/data` tồn tại). Thêm phím hay ô mới thì chạy lại các test này.
- `assets/items` là bộ icon đầy đủ; `gradlew dist` chỉ chép icon mà `assets/data` dùng và bỏ file WAV gốc trong `assets/sfx`.
- Tránh phụ thuộc không cần thiết và thiết kế quá mức.
- Không triển khai toàn bộ game trong một tác vụ.
- Comment và chữ trong game viết bằng tiếng Việt.
- Bản lưu cũ phải nạp được: khi đổi định dạng lưu, bỏ qua khóa cũ thay vì báo lỗi.

Khi hoàn thành một tác vụ, giải thích: những gì đã làm, file nào thay đổi, tính năng hoạt động thế nào, cách kiểm thử, hạn chế đã biết.

---

## 7. Việc còn mở

Chỉ làm khi người dùng yêu cầu:

- Hầm ngục: người dùng sẽ tự thiết kế lại.
- Làng chưa có nhà cửa/công trình; đèn làng hiện đặt quanh vùng `zone_peace`.
- Cây và bụi là tile layer nên chưa sắp theo chiều sâu với nhân vật: hero luôn vẽ đè lên cây.
- Nhiệm vụ chính tuyến được sinh từ 28 mẫu lời thoại, nội dung còn lặp.
