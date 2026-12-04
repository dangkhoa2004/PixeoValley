# BỐI CẢNH DỰ ÁN — PIXEOVALLEY

## 1. Tổng quan dự án

Chúng ta đang phát triển một game indie tên là PixeoValley.

PixeoValley là một roguelite fantasy 2.5D về hầm ngục (môi trường 3D, nhân vật và monster bằng pixel art), tập trung vào chiến đấu, phát triển nhân vật, monster gặp ngẫu nhiên, nâng cấp kỹ năng, trang bị và chế tạo.

Người chơi khám phá một hầm ngục nguy hiểm, đánh quái, nhận kinh nghiệm, trở nên mạnh hơn, thu thập trang bị, chọn các Core mạnh và chế tạo hoặc nâng cấp đồ.

Game lấy cảm hứng từ sự phát triển và khả năng chơi lại của các game roguelite và action RPG.

QUAN TRỌNG:

PixeoValley KHÔNG phải là game mô phỏng lập trình.

Người chơi không viết code để điều khiển monster hay các hệ thống gameplay.

Không triển khai cơ chế lập trình, AI monster dựa trên script, hay gameplay kiểu Code Market, trừ khi người dùng yêu cầu rõ ràng.

---

## 2. Nền tảng kỹ thuật

- Ngôn ngữ: **Java** (JDK 21 trở lên).
- Build tool: **Gradle** (Groovy hoặc Kotlin DSL).
- Framework game: **libGDX** (đã xác nhận).
- Nền tảng mục tiêu: desktop (Windows, Linux, macOS).
- Công cụ tạo asset: Aseprite hoặc LibreSprite (sprite), Tiled (bản đồ `.tmx`).

Engine và framework cũ (Godot) đã được gỡ bỏ hoàn toàn khỏi dự án. Không tạo lại file, cấu hình hay tham chiếu nào liên quan đến Godot.

---

## 3. Gameplay cốt lõi

Gameplay cốt lõi gồm:

- Chiến đấu với monster trong hầm ngục.
- Monster xuất hiện ngẫu nhiên.
- Nhận kinh nghiệm và lên cấp.
- Chọn kỹ năng và nâng cấp kỹ năng.
- Chọn và phát triển một Core.
- Thu thập vũ khí, giáp và phụ kiện.
- Nâng cấp trang bị.
- Rèn và chế tạo trang bị.
- Đánh bại kẻ địch ngày càng mạnh.
- Đánh boss.
- Xây dựng các chiến lược nhân vật khác nhau qua từng lượt chơi.

Mục tiêu gameplay chính là tạo ra một vòng lặp phát triển hấp dẫn, nơi người chơi liên tục mạnh lên và đưa ra những lựa chọn có ý nghĩa.

---

## 4. Vòng lặp gameplay cốt lõi

Vòng lặp gameplay dự kiến:

1. Vào hầm ngục.
2. Monster xuất hiện theo tiến trình hiện tại của hầm ngục.
3. Chiến đấu và đánh bại monster.
4. Nhận EXP, tiền tệ, trang bị và nguyên liệu chế tạo.
5. Lên cấp.
6. Chọn kỹ năng hoặc nâng cấp kỹ năng hiện có.
7. Nhận trang bị và cải thiện chỉ số nhân vật.
8. Chọn hoặc phát triển một Core.
9. Nâng cấp hoặc rèn trang bị khi có đủ tài nguyên.
10. Tiếp tục đi sâu hơn vào hầm ngục.
11. Gặp monster tinh anh và boss.
12. Hoàn thành lượt chơi, chết, hoặc quay về hệ thống tiến trình phù hợp.

Gameplay nên nhấn mạnh chiến đấu, các lựa chọn chiến lược và cảm giác nhân vật mạnh lên một cách thỏa mãn.

---

## 5. Hệ thống spawn monster ngẫu nhiên

Monster nên xuất hiện một cách động trong quá trình chơi hầm ngục.

Hệ thống spawn nên hỗ trợ:

- Chọn monster ngẫu nhiên.
- Khoảng thời gian spawn.
- Vị trí spawn.
- Giới hạn số lượng monster.
- Tăng độ khó theo tiến trình.
- Gặp monster tinh anh.
- Điều kiện xuất hiện boss.

Việc chọn monster nên phụ thuộc vào các yếu tố như:

- Giai đoạn hiện tại của hầm ngục.
- Tiến trình của người chơi.
- Độ khó của trận gặp.
- Độ hiếm hoặc loại monster.

Tính ngẫu nhiên nên tạo sự đa dạng nhưng không làm trận đấu trở nên bất công hoặc bất khả thi.

Hệ thống nên có thể cấu hình (dữ liệu bên ngoài code) và mở rộng.

Tránh viết cứng từng sự kiện spawn trực tiếp vào logic gameplay.

---

## 6. Hệ thống cấp độ và kinh nghiệm

Người chơi nhận kinh nghiệm bằng cách đánh bại monster và hoàn thành các trận gặp.

Khi thu đủ EXP, người chơi lên cấp.

Hệ thống cấp độ nên hỗ trợ:

- Cấp hiện tại.
- EXP hiện tại.
- EXP cần thiết cho cấp tiếp theo.
- Sự kiện lên cấp.
- Chọn kỹ năng.
- Các mức tăng chỉ số tiềm năng.

Đường cong kinh nghiệm nên có thể cấu hình.

Việc lên cấp nên mang lại tiến trình có ý nghĩa và khuyến khích người chơi phát triển các build khác nhau.

---

## 7. Hệ thống kỹ năng

Kỹ năng là một phần quan trọng của phát triển nhân vật.

Khi người chơi lên cấp, họ nên có thể chọn từ một danh sách kỹ năng hoặc nâng cấp kỹ năng có sẵn.

Hệ thống kỹ năng nên hỗ trợ:

- Kỹ năng chủ động.
- Kỹ năng bị động.
- Nâng cấp kỹ năng.
- Cấp độ kỹ năng.
- Độ hiếm hoặc chất lượng kỹ năng khi phù hợp.
- Hiệp đồng giữa các kỹ năng.
- Nhiều tổ hợp build khác nhau.

Ví dụ về các kỹ năng có thể có:

- Fireball (Cầu lửa).
- Lightning Chain (Chuỗi sét).
- Whirlwind (Lốc xoáy).
- Poison Aura (Hào quang độc).
- Summon Skeleton (Triệu hồi bộ xương).
- Critical Strike (Đòn chí mạng).
- Increased Attack Speed (Tăng tốc độ đánh).
- Life Steal (Hút máu).

Đây chỉ là ví dụ và không nên triển khai tất cả ngay lập tức.

Các lựa chọn kỹ năng nên có ý nghĩa và cho phép nhiều phong cách chơi khác nhau.

Kiến trúc kỹ năng nên giúp việc thêm kỹ năng mới dễ dàng mà không phải viết lại toàn bộ hệ thống (ưu tiên interface/abstract class và đăng ký qua dữ liệu thay vì if/else dài).

---

## 8. Hệ thống Core

Hệ thống Core là một trong những cơ chế phát triển đặc trưng của PixeoValley.

Core đại diện cho một nguồn sức mạnh đặc biệt hoặc sự chuyên hóa của nhân vật.

Người chơi có thể chọn một Core để thay đổi phong cách chiến đấu, chỉ số hoặc cách kỹ năng tương tác.

Các archetype Core có thể có gồm:

- Flame Core (Core Lửa): sát thương lửa và hiệu ứng cháy.
- Frost Core (Core Băng): làm chậm, đóng băng và các hiệu ứng phòng thủ.
- Void Core (Core Hư Không): sát thương chí mạng và hiệu ứng chiến đấu khác thường.
- Blood Core (Core Máu): hút máu và các cơ chế dựa trên máu.
- Lightning Core (Core Sét): tốc độ đánh và sát thương chuỗi.

Hiệu ứng của Core nên ảnh hưởng đến build nhân vật và tạo ra sự khác biệt rõ ràng giữa các lượt chơi.

Hệ thống Core nên có tính module và mở rộng được.

Không giả định mọi Core phải dùng cùng một cấu trúc hiệu ứng, nếu kiến trúc hiện có cho phép các hành vi khác nhau.

---

## 9. Hệ thống trang bị

Trang bị cung cấp chỉ số cho nhân vật và định hình một phần build của người chơi.

Các loại trang bị có thể có:

- Vũ khí.
- Giáp.
- Mũ.
- Găng tay.
- Giày.
- Phụ kiện.
- Vật phẩm đặc biệt.

Trang bị nên hỗ trợ các thuộc tính như:

- Tên vật phẩm.
- Loại vật phẩm.
- Độ hiếm.
- Chỉ số cơ bản.
- Chỉ số bonus.
- Cấp cường hóa.
- Hiệu ứng đặc biệt.

Các chỉ số có thể có gồm:

- Tấn công.
- Phòng thủ.
- Máu.
- Tỉ lệ chí mạng.
- Sát thương chí mạng.
- Tốc độ đánh.
- Tốc độ di chuyển.
- Sát thương nguyên tố.

Trang bị nên được định nghĩa bằng dữ liệu (data-driven, ví dụ file JSON hoặc CSV trong `assets/data/`) khi thực tế cho phép.

Tránh tạo một class riêng, viết cứng cho từng vật phẩm.

---

## 10. Cường hóa và rèn trang bị

Người chơi có thể cải thiện trang bị bằng tài nguyên thu thập trong hầm ngục.

Hệ thống cường hóa có thể gồm:

- Cường hóa trang bị.
- Tăng chỉ số.
- Cấp cường hóa.
- Chi phí cường hóa.
- Quy tắc thành công hoặc thất bại nếu phù hợp.
- Giới hạn cường hóa.

Hệ thống rèn nên cho phép người chơi chế tạo trang bị mới từ nguyên liệu.

Các yêu cầu rèn có thể có:

- Vàng hoặc tiền tệ.
- Vật phẩm rơi từ monster.
- Nguyên liệu hiếm.
- Bản thiết kế trang bị.
- Công thức chế tạo cụ thể.

Rèn và cường hóa nên mang lại tiến trình dài hạn và các quyết định tài nguyên có ý nghĩa.

Không triển khai hệ thống chế tạo phức tạp trước khi hệ thống trang bị cơ bản hoạt động.

---

## 11. Độ hiếm và vật phẩm rơi

Monster có thể rơi trang bị, tiền tệ và nguyên liệu chế tạo.

Vật phẩm có thể có các cấp độ hiếm khác nhau.

Ví dụ về thứ tự độ hiếm:

- Common (Thường).
- Uncommon (Không thường).
- Rare (Hiếm).
- Epic (Sử thi).
- Legendary (Huyền thoại).
- Mythic (Thần thoại).

Độ hiếm có thể ảnh hưởng đến:

- Chỉ số vật phẩm.
- Số lượng thuộc tính bonus.
- Hiệu ứng đặc biệt.
- Xác suất rơi.

Việc sinh vật phẩm rơi nên có thể cấu hình và cân bằng.

Tránh tính ngẫu nhiên quá mức khiến tiến trình cảm thấy không công bằng.

---

## 12. Tiến trình hầm ngục và boss

Hầm ngục nên trở nên thử thách hơn khi người chơi tiến bộ.

Tiến trình có thể gồm:

- Monster mạnh dần lên.
- Loại monster mới.
- Trận gặp monster tinh anh.
- Sự kiện đặc biệt.
- Trận gặp boss.
- Khu vực hầm ngục mới.

Boss nên có hành vi đặc trưng và phần thưởng riêng.

Hệ thống tiến trình hầm ngục nên hỗ trợ mở rộng trong tương lai mà không cần thay đổi kiến trúc lớn.

---

## 13. Định hướng hình ảnh

PixeoValley sử dụng phong cách **2.5D**: môi trường được dựng bằng 3D, còn nhân vật, monster và boss là sprite pixel art đứng trong thế giới 3D đó.

Đây không phải là pixel art 2D thuần, cũng không phải game 3D low-poly thuần. Tham chiếu chính là phong cách diorama với ánh sáng và bóng đổ thật, nhân vật pixel nổi bật trên nền môi trường 3D.

### Góc nhìn và camera

- Camera nghiêng cố định từ trên cao, khoảng 45–55°.
- Không cho người chơi xoay camera tự do trừ khi có yêu cầu riêng.
- Thế giới được thiết kế để nhìn rõ địa hình, lối đi và đối tượng gameplay ở góc nhìn này.

### Môi trường 3D

- Địa hình, tường đá, cầu, nước, thực vật và đạo cụ được dựng bằng 3D (mô hình đơn giản, stylized hoặc low-poly).
- Dùng ánh sáng directional và bóng đổ thật, kết hợp ánh sáng môi trường (đèn, sương, hiệu ứng khí quyển) để tạo không khí dark fantasy.
- Không dùng ảnh chụp thực tế hay mô hình quá chi tiết.
- Môi trường phải làm nổi bật các đối tượng gameplay: monster, bẫy, kho báu và lối vào.

### Nhân vật, monster và boss

- Dùng sprite pixel art dạng billboard luôn hướng về camera, lấy filter nearest để giữ độ sắc nét pixel.
- Sprite phải đổ bóng lên môi trường.
- Kích thước và tỉ lệ pixel nhất quán giữa các sprite.
- Monster và boss có màu hoặc viền nổi bật để phân biệt với môi trường.

### Giao diện và icon

- UI là 2D, dễ đọc, và dùng phong cách pixel đồng bộ với sprite.
- Icon trang bị, kỹ năng và Core theo phong cách pixel art.
- Giao diện rèn và giao diện chọn khi lên cấp cũng dùng cùng phong cách.

### Nhất quán

- Môi trường, sprite, UI và icon nên dùng chung bảng màu và độ tương phản.
- Tránh trộn các phong cách nghệ thuật không liên quan ngoài hướng 2.5D này.

---

## 14. Cấu trúc kiến trúc mã nguồn

Nguyên tắc chung:

- **Tách mô phỏng khỏi trình bày.** Logic chiến đấu, EXP, kỹ năng, Core, trang bị và spawn nằm trong các class thuần Java, không phụ thuộc libGDX (dễ kiểm thử bằng JUnit). Lớp hiển thị (render, input, camera, UI) chỉ đọc trạng thái và gửi lệnh vào mô phỏng.
- **Dữ liệu tách khỏi code.** Chỉ số monster, trang bị, kỹ năng, Core, đường cong EXP và bảng spawn đặt trong file dữ liệu (JSON/CSV) dưới `assets/data/`.
- **Đơn vị thống nhất.** Thống nhất đơn vị logic (ví dụ pixel hoặc mét) cho toàn bộ mô phỏng và ghi rõ hệ số quy đổi sang thế giới 3D.
- **Tái sử dụng.** Trước khi thêm hệ thống mới, kiểm tra xem đã có class hoặc tiện ích tương tự chưa.

Cấu trúc thư mục dự kiến (sẽ xác nhận khi khởi tạo):

```
PixeoValley/
├── AGENTS.md
├── .editorconfig
├── .gitattributes
├── .gitignore
├── assets/                  # Nguồn art, map và dữ liệu (giữ nguyên)
│   ├── characters/
│   ├── maps/
│   └── ...
├── build.gradle(.kts)
├── settings.gradle(.kts)
└── src/
    ├── main/java/...        # Mã nguồn
    └── test/java/...        # Kiểm thử đơn vị (JUnit)
```

---

## 15. Nguyên tắc phát triển

Trước khi triển khai một tính năng:

1. Kiểm tra cấu trúc dự án hiện có.
2. Đọc các class và file cấu hình liên quan.
3. Hiểu kiến trúc hiện tại.
4. Xác định những hệ thống nào đã tồn tại.
5. Tái sử dụng chức năng hiện có bất cứ khi nào có thể.

Không giả định dự án đang trống.

Giữ nguyên chức năng hiện có trừ khi người dùng yêu cầu thiết kế lại rõ ràng.

Ưu tiên các thay đổi nhỏ, tăng dần và có thể kiểm thử.

Logic mô phỏng phải có unit test (JUnit) khi có thể.

Tránh phụ thuộc không cần thiết và thiết kế quá mức.

Không triển khai toàn bộ game trong một tác vụ.

Khi hoàn thành một tác vụ, cần giải thích:

- Những gì đã được triển khai.
- Các file nào đã thay đổi.
- Tính năng hoạt động như thế nào.
- Cách kiểm thử.
- Các hạn chế đã biết.

---

## 16. Lộ trình phát triển

### Giai đoạn 1 — Prototype chiến đấu

- Cảnh thử nghiệm 2.5D: địa hình 3D, camera nghiêng, ánh sáng và bóng đổ.
- Nhân vật người chơi (sprite pixel art).
- Di chuyển cơ bản.
- Tấn công cơ bản.
- Thực thể monster.
- Spawn monster.
- Máu và sát thương.
- Monster chết.

### Giai đoạn 2 — Tiến trình cấp độ và kỹ năng

- Hệ thống EXP.
- Lên cấp.
- Giao diện lên cấp.
- Chọn kỹ năng.
- Nâng cấp kỹ năng.

### Giai đoạn 3 — Hệ thống Core

- Chọn Core.
- Hiệu ứng Core.
- Tiến trình Core.
- Hiệp đồng giữa Core và kỹ năng.

### Giai đoạn 4 — Trang bị và vật phẩm rơi

- Dữ liệu trang bị.
- Túi đồ.
- Vật phẩm rơi từ monster.
- Độ hiếm vật phẩm.
- Chỉ số trang bị.

### Giai đoạn 5 — Cường hóa và rèn

- Cường hóa trang bị.
- Nguyên liệu chế tạo.
- Công thức rèn.
- Giao diện rèn.

### Giai đoạn 6 — Tiến trình hầm ngục

- Tăng độ khó.
- Monster tinh anh.
- Trận gặp boss.
- Các giai đoạn hầm ngục.
- Tiến trình lượt chơi.

Lộ trình này là định hướng phát triển chung.

Chỉ triển khai các hệ thống mà người dùng yêu cầu.

---

## 17. Mục tiêu phát triển hiện tại

Mục tiêu hiện tại là xây dựng một prototype PixeoValley có thể chơi được, tập trung vào chiến đấu và tiến trình.

Ưu tiên:

1. Một môi trường hầm ngục hoạt động.
2. Chiến đấu của người chơi.
3. Spawn monster ngẫu nhiên.
4. Máu và sát thương của monster.
5. EXP và lên cấp.
6. Chọn kỹ năng.
7. Nền tảng cho hệ thống Core.
8. Nền tảng cho trang bị và rèn.

Không ưu tiên chế tạo nâng cao, hiệp đồng kỹ năng phức tạp, hay lượng nội dung lớn trước khi vòng lặp gameplay cơ bản hoạt động.

---

## Lời kết

Bạn đang hỗ trợ phát triển PixeoValley bằng Java.

Hãy coi tài liệu này là định hướng thiết kế cấp cao.

PixeoValley là một roguelite fantasy 2.5D: môi trường 3D, nhân vật và monster bằng pixel art, nhìn từ camera nghiêng cố định.

Game tập trung vào chiến đấu, monster gặp ngẫu nhiên, lên cấp, chọn kỹ năng, phát triển Core, nâng cấp trang bị và rèn.

Không có gameplay dựa trên lập trình.

Luôn kiểm tra dự án hiện có trước khi thay đổi.

Khi người dùng yêu cầu một tính năng cụ thể, hãy tập trung vào tính năng đó và tích hợp vào kiến trúc hiện có.

Không cố triển khai toàn bộ game trừ khi người dùng yêu cầu rõ ràng.

Mục tiêu của bạn là giúp phát triển PixeoValley thành một roguelite hầm ngục hoàn chỉnh, có thể chơi được và dễ mở rộng.
