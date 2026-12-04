import array
import base64
import math
import os
import random
import sys
import xml.etree.ElementTree as ET
import zlib

from PIL import Image  # Pillow: dùng để bỏ qua các ô trong suốt của tileset

# Console Windows mặc định dùng cp1252, không in được tiếng Việt.
sys.stdout.reconfigure(encoding="utf-8")

HERE = os.path.dirname(os.path.abspath(__file__))
OUTPUT_PATH = os.path.join(HERE, "overworld.tmx")

# Kích thước map: diện tích gấp 8 lần bản 640x480 cũ (mỗi chiều nhân xấp xỉ 2.83).
WIDTH = 1808
HEIGHT = 1360
TILE = 16

# Vùng, đường và sông được khai báo trong hệ tọa độ gốc 640x480 rồi quy đổi sang ô (tile).
BASE_W = 640
BASE_H = 480
KX = WIDTH / BASE_W
KY = HEIGHT / BASE_H
K = (KX + KY) / 2  # hệ số co giãn cho bán kính và độ dày

def to_tile(bx, by):
    return bx * KX, by * KY

random.seed(42026)

# =====================================================================
# 1. TILESETS & FIRSTGID (số tile và số cột đọc trực tiếp từ file .tsx)
# =====================================================================
TILESET_FILES = [
    ("terrain",    "Texture/terrain.tsx"),
    ("Water_Tile", "Texture/Water_Tile.tsx"),
    ("Beach_Tile", "Texture/Beach_Tile.tsx"),
    ("Cliff_Tile", "Texture/Cliff_Tile.tsx"),
    ("Path_Tile",  "Texture/Path_Tile.tsx"),
    ("Size_02",    "Texture/Size_02.tsx"),
    ("Vegetation", "Texture/Vegetation.tsx"),
    ("TX Plant",   "Texture/TX Plant.tsx"),
]

GID = {}
TILESET_IMAGES = {}
tileset_xml_lines = []
current_gid = 1
for name, source in TILESET_FILES:
    tsx = ET.parse(os.path.join(HERE, source)).getroot()
    tilecount = int(tsx.get("tilecount"))
    GID[name] = current_gid
    tileset_xml_lines.append(f' <tileset firstgid="{current_gid}" source="{source}"/>')
    image_src = os.path.join(os.path.dirname(os.path.join(HERE, source)), tsx.find("image").get("source"))
    TILESET_IMAGES[name] = Image.open(image_src).convert("RGBA")
    current_gid += tilecount


def get_gid(ts_name, row, col, cols):
    return GID[ts_name] + (row * cols + col)


_VISIBLE_CACHE = {}


def is_visible(ts_name, row, col, cols):
    """Ô có ít nhất một pixel không trong suốt (ô trong suốt không cần đặt object)."""
    key = (ts_name, row, col, cols)
    if key not in _VISIBLE_CACHE:
        img = TILESET_IMAGES[ts_name]
        left, top = col * TILE, row * TILE
        tile = img.crop((left, top, left + TILE, top + TILE))
        _VISIBLE_CACHE[key] = tile.getchannel("A").getbbox() is not None
    return _VISIBLE_CACHE[key]

# =====================================================================
# 2. MẪU VẬT THỂ: (ts_name, src_row, src_col, w_tiles, h_tiles, cols, foot_x, foot_y)
# =====================================================================
OAK_TREES = [
    ("TX Plant", 0, 1,  7, 10, 32, 3, 9),
    ("TX Plant", 0, 10, 6, 10, 32, 3, 9),
    ("TX Plant", 1, 18, 5, 9,  32, 2, 8),
]

PINE_TREES = [
    ("Size_02", 0, 0, 2, 3, 8, 1, 2),
    ("Size_02", 0, 4, 2, 3, 8, 1, 2),
    ("Size_02", 3, 0, 2, 3, 8, 1, 2),
    ("Size_02", 3, 4, 2, 3, 8, 1, 2),
    ("Size_02", 0, 2, 1, 2, 8, 0, 1),
]

BUSH_STAMPS = [
    ("TX Plant",   11, 6,  3, 3, 32, 1, 2),
    ("TX Plant",   11, 9,  3, 3, 32, 1, 2),
    ("TX Plant",   11, 17, 3, 3, 32, 1, 2),
    ("Vegetation", 0,  0,  2, 2, 25, 1, 1),
    ("Vegetation", 0,  3,  2, 2, 25, 1, 1),
    ("Vegetation", 6,  0,  3, 3, 25, 1, 2),
]

DEAD_TREES_AND_ROCKS = [
    ("Vegetation", 18, 10, 3, 3, 25, 1, 2),
    ("Vegetation", 18, 13, 2, 3, 25, 1, 2),
    ("Vegetation", 24, 14, 3, 3, 25, 1, 2),
]

FLOWERS_AND_TUFT = [
    get_gid("TX Plant", 24, 0, 32),
    get_gid("TX Plant", 24, 1, 32),
    get_gid("TX Plant", 24, 2, 32),
    get_gid("Vegetation", 23, 3, 25),
    get_gid("Vegetation", 24, 3, 25),
    get_gid("Vegetation", 25, 3, 25),
    get_gid("Vegetation", 26, 3, 25),
]

# =====================================================================
# 3. HÀM NHIỄU ĐỊA HÌNH (FBM + RIDGE)
# =====================================================================
def fbm(x, y):
    v = 0.0
    amp = 1.0
    freq = 0.011
    for i in range(4):
        v += amp * math.sin(x * freq + i * 1.7) * math.cos(y * freq * 1.05 - i * 1.1)
        v += amp * 0.5 * math.cos((x + y) * freq * 0.7 + i * 2.3)
        freq *= 2.15
        amp *= 0.48
    return v


def ridge_noise(x, y):
    """Sống núi và thung lũng sắc nét thay vì đốm tròn."""
    return 1.0 - abs(fbm(x * 0.85, y * 0.85))

# =====================================================================
# 4. ĐỘ CAO (ELEVATION) & ĐỘ ẨM (MOISTURE)
# =====================================================================
elevation = [[0.0] * WIDTH for _ in range(HEIGHT)]
moisture = [[0.0] * WIDTH for _ in range(HEIGHT)]

# Quần đảo vòng cung ở Đông Nam
ARC_CX, ARC_CY = to_tile(520, 390)
ARC_R = 135 * K
ARC_X_MIN, ARC_Y_MIN = to_tile(360, 230)

for y in range(HEIGHT):
    ny = y / HEIGHT
    row_e = elevation[y]
    row_m = moisture[y]
    for x in range(WIDTH):
        nx = x / WIDTH
        n = fbm(x, y)
        r = ridge_noise(x, y)

        # Lục địa cao ở Tây Bắc, thấp dần thành biển ở Đông Nam
        continental = (1.15 - (nx * 0.85 + ny * 0.75)) + n * 0.42

        arc_dist = abs(math.hypot(x - ARC_CX, y - ARC_CY) - ARC_R)
        if arc_dist < (28 + n * 18) * K and x > ARC_X_MIN and y > ARC_Y_MIN:
            continental = max(continental, 0.22 - arc_dist / (120 * K) + n * 0.15)

        # Dãy núi ở Bắc và Tây
        if nx < 0.55 and ny < 0.45:
            continental += r * 0.28

        row_e[x] = continental
        row_m[x] = fbm(x + 900, y - 600) + (0.35 - nx * 0.5)

# Sông uốn lượn từ núi Tây Bắc đổ ra vịnh Đông Nam
river_points = []
rx, ry = to_tile(130, 75)
for step in range(4000):
    river_points.append((rx, ry))
    angle = 0.68 + math.sin(step * 0.045) * 0.55 + fbm(rx * 1.5, ry * 1.5) * 0.35
    rx += math.cos(angle) * 1.2
    ry += math.sin(angle) * 1.2
    if rx >= WIDTH - 10 or ry >= HEIGHT - 10 or rx < 0 or ry < 0:
        break

for idx, (px, py) in enumerate(river_points):
    t = idx / max(1, len(river_points))
    radius = 2.2 + t * 4.5  # càng ra cửa biển sông càng rộng
    reach = int(radius + 2.2) + 1
    cx0, cy0 = int(px), int(py)
    for dy in range(-reach, reach + 1):
        gy = cy0 + dy
        if not 0 <= gy < HEIGHT:
            continue
        for dx in range(-reach, reach + 1):
            gx = cx0 + dx
            if not 0 <= gx < WIDTH:
                continue
            d = math.hypot(gx - px, gy - py)
            if d < radius:
                elevation[gy][gx] = -0.15
            elif d < radius + 2.2 and elevation[gy][gx] > 0.05:
                elevation[gy][gx] = min(elevation[gy][gx], 0.04)

# =====================================================================
# 5. PHÂN LOẠI NỀN & BIOME
# =====================================================================
# terrain.tsx: 1=Nước, 2=Cỏ, 3=Cát, 4=Tuyết
ground_grid = [[1] * WIDTH for _ in range(HEIGHT)]
biome_grid = [['ocean'] * WIDTH for _ in range(HEIGHT)]

for y in range(HEIGHT):
    for x in range(WIDTH):
        e = elevation[y][x]
        m = moisture[y][x]
        if e < 0.0:
            ground_grid[y][x] = 1
            biome_grid[y][x] = 'ocean'
        elif e < 0.055:
            ground_grid[y][x] = 3
            biome_grid[y][x] = 'beach'
        elif e > 0.68:
            ground_grid[y][x] = 4
            biome_grid[y][x] = 'snow'
        elif e > 0.54:
            ground_grid[y][x] = 2
            biome_grid[y][x] = 'highland'
        elif m < -0.35 and e < 0.36:
            ground_grid[y][x] = 3
            biome_grid[y][x] = 'desert'
        elif m > 0.15:
            ground_grid[y][x] = 2
            biome_grid[y][x] = 'forest'
        else:
            ground_grid[y][x] = 2
            biome_grid[y][x] = 'plains'

# Làm sạch nhiễu 1 ô. Ô đổi loại lấy biome từ hàng xóm cùng loại mới,
# để ground_grid và biome_grid luôn nhất quán.
for _ in range(2):
    new_ground = [row[:] for row in ground_grid]
    new_biome = [row[:] for row in biome_grid]
    for y in range(1, HEIGHT - 1):
        for x in range(1, WIDTH - 1):
            cur = ground_grid[y][x]
            same = sum(
                1 for dy in (-1, 0, 1) for dx in (-1, 0, 1)
                if (dx != 0 or dy != 0) and ground_grid[y + dy][x + dx] == cur
            )
            if same <= 2:
                counts = {}
                biome_of = {}
                for dy, dx in ((-1, 0), (1, 0), (0, -1), (0, 1)):
                    nb = ground_grid[y + dy][x + dx]
                    counts[nb] = counts.get(nb, 0) + 1
                    biome_of.setdefault(nb, biome_grid[y + dy][x + dx])
                best = max(counts, key=counts.get)
                new_ground[y][x] = best
                new_biome[y][x] = biome_of[best]
    ground_grid = new_ground
    biome_grid = new_biome

# =====================================================================
# 6. LỚP CHUYỂN TIẾP: VIỀN NƯỚC, BÃI CÁT, VÁCH NÚI, ĐƯỜNG MÒN
# =====================================================================
transition_grid = [[0] * WIDTH for _ in range(HEIGHT)]
CARDINAL = ((-1, 0), (1, 0), (0, -1), (0, 1))


def edge_tile(is_solid, x, y, ts_name, row_offset):
    """Autotile 3x3 theo 4 hướng cho viền nước và vách núi."""
    n = y > 0 and is_solid(x, y - 1)
    s = y < HEIGHT - 1 and is_solid(x, y + 1)
    w = x > 0 and is_solid(x - 1, y)
    e = x < WIDTH - 1 and is_solid(x + 1, y)
    if n and s and w and e:
        return 0
    r = 1 if (n and s) else (0 if not n else 2)
    c = 1 if (w and e) else (0 if not w else 2)
    return get_gid(ts_name, row_offset + r, c, 3)


def blob_tile(inside, x, y, ts_name):
    """Chọn ô trong tileset viền lồi 3x3 (Path_Tile): mép nào không thuộc vùng thì lấy hàng/cột viền tương ứng."""
    top_open = not inside(x, y - 1)
    bot_open = not inside(x, y + 1)
    left_open = not inside(x - 1, y)
    right_open = not inside(x + 1, y)
    if top_open and not bot_open:
        r = 0
    elif bot_open and not top_open:
        r = 2
    else:
        r = 1
    if left_open and not right_open:
        c = 0
    elif right_open and not left_open:
        c = 2
    else:
        c = 1
    return get_gid(ts_name, r, c, 3)


# 6a. Viền cỏ-nước (Water_Tile), cát-nước (Beach_Tile), vách núi (Cliff_Tile)
for y in range(1, HEIGHT - 1):
    for x in range(1, WIDTH - 1):
        g = ground_grid[y][x]
        if g == 2:
            if any(ground_grid[y + dy][x + dx] == 1 for dy, dx in CARDINAL):
                tile = edge_tile(lambda ix, iy: ground_grid[iy][ix] != 1, x, y, "Water_Tile", 0)
                if tile:
                    transition_grid[y][x] = tile
        elif g == 3:
            if any(ground_grid[y + dy][x + dx] == 1 for dy, dx in CARDINAL):
                n = ground_grid[y - 1][x] != 1
                s = ground_grid[y + 1][x] != 1
                w = ground_grid[y][x - 1] != 1
                e = ground_grid[y][x + 1] != 1
                r = 1 if (n and s) else (0 if not n else 2)
                c = 1 if (w and e) else (0 if not w else 2)
                transition_grid[y][x] = get_gid("Beach_Tile", r, c, 5)
        elif g == 4:
            if any(ground_grid[y + dy][x + dx] == 2 for dy, dx in CARDINAL):
                tile = edge_tile(lambda ix, iy: ground_grid[iy][ix] == 4, x, y, "Cliff_Tile", 0)
                if tile:
                    transition_grid[y][x] = tile

# 6b. Đường mòn: tìm lộ trình bằng A* chỉ trên cỏ thuần (không viền nước/cát/tuyết),
# rồi vẽ nét dày ~4 ô quanh lộ trình. Nhờ vậy đường luôn nối liền; các nhánh gặp nhau
# ở cùng một điểm đã được snap về cùng một ô cỏ.
PATH_RADIUS = 1.9
PATH_SEGMENTS_BASE = [
    [(95, 190), (165, 225), (235, 210), (310, 260), (365, 315), (430, 355)],
    [(235, 210), (210, 315), (150, 395)],
    [(310, 260), (330, 150), (410, 95), (470, 120)],
    [(365, 315), (460, 300), (540, 250)],
    [(150, 395), (260, 430), (330, 470)],
]

# Ô đi được: cỏ và không có viền nước/vách núi.
allowed = [[False] * WIDTH for _ in range(HEIGHT)]
for y in range(1, HEIGHT - 1):
    for x in range(1, WIDTH - 1):
        if transition_grid[y][x] == 0 and ground_grid[y][x] == 2:
            allowed[y][x] = True

NEIGH8 = [(-1, 0), (1, 0), (0, -1), (0, 1), (-1, -1), (1, -1), (-1, 1), (1, 1)]


def snap_to_grass(px, py, search=60):
    """Ô đi được gần nhất với điểm (px, py)."""
    best = None
    best_d = None
    x0, y0 = int(px), int(py)
    for y in range(max(1, y0 - search), min(HEIGHT - 1, y0 + search + 1)):
        row = allowed[y]
        for x in range(max(1, x0 - search), min(WIDTH - 1, x0 + search + 1)):
            if row[x]:
                d = (x - px) ** 2 + (y - py) ** 2
                if best_d is None or d < best_d:
                    best_d = d
                    best = (x, y)
    return best


def find_route(start, goal, margin=80):
    """A* 8 hướng trên các ô đi được, giới hạn trong hộp bao quanh hai điểm. Trả về None nếu không tới được."""
    import heapq
    min_x = max(1, min(start[0], goal[0]) - margin)
    max_x = min(WIDTH - 2, max(start[0], goal[0]) + margin)
    min_y = max(1, min(start[1], goal[1]) - margin)
    max_y = min(HEIGHT - 2, max(start[1], goal[1]) + margin)

    def heuristic(p):
        dx = abs(p[0] - goal[0])
        dy = abs(p[1] - goal[1])
        return max(dx, dy) + 0.4142 * min(dx, dy)

    open_heap = [(heuristic(start), 0.0, start)]
    best_g = {start: 0.0}
    came = {}
    while open_heap:
        _, g, cur = heapq.heappop(open_heap)
        if cur == goal:
            path = [cur]
            while cur in came:
                cur = came[cur]
                path.append(cur)
            return path[::-1]
        if g > best_g.get(cur, float("inf")):
            continue
        cx, cy = cur
        for dx, dy in NEIGH8:
            nx, ny = cx + dx, cy + dy
            if not (min_x <= nx <= max_x and min_y <= ny <= max_y) or not allowed[ny][nx]:
                continue
            ng = g + (1.0 if dx == 0 or dy == 0 else 1.4142)
            if ng < best_g.get((nx, ny), float("inf")):
                best_g[(nx, ny)] = ng
                came[(nx, ny)] = cur
                heapq.heappush(open_heap, (ng + heuristic((nx, ny)), ng, (nx, ny)))
    return None


path_mask = [[False] * WIDTH for _ in range(HEIGHT)]
routed = 0
failed = 0
for base_seg in PATH_SEGMENTS_BASE:
    anchors = []
    for bx, by in base_seg:
        cell = snap_to_grass(*to_tile(bx, by))
        if cell is not None:
            anchors.append(cell)
    for a, b in zip(anchors, anchors[1:]):
        if a == b:
            continue
        route_cells = find_route(a, b)
        if route_cells is None:
            failed += 1
            continue
        routed += 1
        for rx_, ry_ in route_cells:
            for ny in range(max(1, ry_ - 2), min(HEIGHT - 1, ry_ + 3)):
                for nx in range(max(1, rx_ - 2), min(WIDTH - 1, rx_ + 3)):
                    if allowed[ny][nx] and math.hypot(nx - rx_, ny - ry_) <= PATH_RADIUS:
                        path_mask[ny][nx] = True
print(f"Đường mòn: nối được {routed} đoạn, không tới được {failed} đoạn (bị sông/nước chặn)")

# Lấp góc lõm (concave) của đường: ô cỏ có 2 hàng xóm đường vuông góc nhau sẽ thành đường.
# Tileset Path_Tile chỉ có góc lồi, nên mask không được có góc lõm.
for _ in range(3):
    fill = []
    for y in range(1, HEIGHT - 1):
        for x in range(1, WIDTH - 1):
            if path_mask[y][x] or not allowed[y][x]:
                continue
            n = path_mask[y - 1][x]
            s = path_mask[y + 1][x]
            w = path_mask[y][x - 1]
            e = path_mask[y][x + 1]
            if (n and w) or (n and e) or (s and w) or (s and e):
                fill.append((x, y))
    if not fill:
        break
    for x, y in fill:
        path_mask[y][x] = True


def inside_path(ix, iy):
    return 0 <= ix < WIDTH and 0 <= iy < HEIGHT and path_mask[iy][ix]


for y in range(1, HEIGHT - 1):
    for x in range(1, WIDTH - 1):
        if path_mask[y][x]:
            transition_grid[y][x] = blob_tile(inside_path, x, y, "Path_Tile")

# =====================================================================
# 7. TRANG TRÍ: HOA (LAYER NỀN) & CÂY (OBJECT LAYER SẮP THEO TRỤC Y)
# =====================================================================
decor_grid = [[0] * WIDTH for _ in range(HEIGHT)]
occupied_base = [[False] * WIDTH for _ in range(HEIGHT)]
placements = []

for fy in range(12, HEIGHT - 6):
    for fx in range(8, WIDTH - 8):
        g = ground_grid[fy][fx]
        b = biome_grid[fy][fx]
        if path_mask[fy][fx] or transition_grid[fy][fx] != 0:
            continue

        forest_cluster = fbm(fx * 1.8, fy * 1.8)
        roll = random.random()

        if g == 2 and b == 'forest':
            if forest_cluster > 0.05 and roll < 0.045:
                placements.append((fy, fx, random.choice(OAK_TREES), 2))
            elif roll < 0.025:
                placements.append((fy, fx, random.choice(BUSH_STAMPS), 2))
            elif roll < 0.07:
                decor_grid[fy][fx] = random.choice(FLOWERS_AND_TUFT)
        elif g == 2 and b == 'plains':
            if forest_cluster > 0.35 and roll < 0.018:
                placements.append((fy, fx, random.choice(OAK_TREES), 2))
            elif roll < 0.015:
                placements.append((fy, fx, random.choice(BUSH_STAMPS), 2))
            elif roll < 0.08:
                decor_grid[fy][fx] = random.choice(FLOWERS_AND_TUFT)
        elif g == 2 and b == 'highland':
            if roll < 0.032:
                placements.append((fy, fx, random.choice(PINE_TREES), 2))
        elif g == 4:
            if roll < 0.016:
                placements.append((fy, fx, random.choice(PINE_TREES), 4))
        elif g == 3 and b == 'desert':
            if roll < 0.008:
                placements.append((fy, fx, random.choice(DEAD_TREES_AND_ROCKS), 3))

placements.sort(key=lambda item: item[0])

# Mỗi ô của vật thể được ghi riêng theo thứ tự hàng (trên xuống dưới), nên khi xếp chồng
# thì thân cây phía sau không bị tán cây phía trước cắt mất (xem phần Props ở mục 8).
# Mỗi vật thể mang theo: loại ("Trees" hoặc "Vegetation") và biome của ô gốc.
objects = []  # (row, col, gid, category, biome)

for fy, fx, stamp, req_ground in placements:
    ts_name, src_row, src_col, w_tiles, h_tiles, cols, off_x, off_y = stamp
    category = "Vegetation" if stamp in BUSH_STAMPS else "Trees"
    biome = biome_grid[fy][fx]
    start_x = fx - off_x
    start_y = fy - off_y

    if start_x < 0 or start_y < 0 or start_x + w_tiles >= WIDTH or start_y + h_tiles >= HEIGHT:
        continue

    # Chỉ kiểm tra hàng gốc: phải nằm trọn trên đúng loại đất, không đè đường và không trùng gốc cây khác.
    valid = True
    for dx in range(w_tiles):
        bx = start_x + dx
        if (ground_grid[fy][bx] != req_ground or path_mask[fy][bx]
                or transition_grid[fy][bx] != 0 or occupied_base[fy][bx]):
            valid = False
            break
    if not valid:
        continue

    for dy in range(max(0, h_tiles - 2), h_tiles):
        for dx in range(w_tiles):
            occupied_base[start_y + dy][start_x + dx] = True

    for dy in range(h_tiles):
        for dx in range(w_tiles):
            if is_visible(ts_name, src_row + dy, src_col + dx, cols):
                objects.append((start_y + dy, start_x + dx,
                                get_gid(ts_name, src_row + dy, src_col + dx, cols),
                                category, biome))

objects.sort(key=lambda o: (o[0], o[1]))

# =====================================================================
# 8. XUẤT FILE .TMX
# =====================================================================
# Cấu trúc group trong Tiled:
#   Terrain/  <biome>/  Ground, Edges, Flowers        (tile layer)
#   Roads/    Path                                    (tile layer)
#   Props/    Props 1, Props 2, ...                   (tile layer xếp chồng, xem dưới)
# Dữ liệu tile được nén zlib + base64 để file không phình ra vì các layer gần như toàn số 0.
if array.array("I").itemsize != 4:
    raise RuntimeError("Cần kiểu số nguyên 32-bit không dấu cho dữ liệu tile")

BIOMES = [
    ("Water Biome", "ocean"),
    ("Beach Biome", "beach"),
    ("Desert Biome", "desert"),
    ("Plain Biome", "plains"),
    ("Forest Biome", "forest"),
    ("Highland Biome", "highland"),
    ("Snow Biome", "snow"),
]
BIOME_INDEX = {key: i for i, (_, key) in enumerate(BIOMES)}

flat_ground = [c for row in ground_grid for c in row]
flat_trans = [c for row in transition_grid for c in row]
flat_decor = [c for row in decor_grid for c in row]
flat_biome = [BIOME_INDEX[b] for row in biome_grid for b in row]
flat_path = [v for row in path_mask for v in row]

next_layer_id = 1
next_object_id = 1


def new_layer_id():
    global next_layer_id
    next_layer_id += 1
    return next_layer_id - 1


def encode_tile_data(values):
    arr = array.array("I", values)
    if sys.byteorder == "big":
        arr.byteswap()
    return base64.b64encode(zlib.compress(arr.tobytes())).decode("ascii")


def tile_layer_xml(indent, name, values):
    return (f'{indent}<layer id="{new_layer_id()}" name="{name}" width="{WIDTH}" height="{HEIGHT}">\n'
            f'{indent} <data encoding="base64" compression="zlib">\n'
            f'{encode_tile_data(values)}\n'
            f'{indent} </data>\n'
            f'{indent}</layer>')


def stacked_tile_layers(items):
    """Xếp các ô vật thể vào tile layer chồng lên nhau, giữ đúng thứ tự vẽ.

    libGDX không vẽ tile object, và hàng trăm nghìn object làm bản đồ nặng vài chục MB. Ô thứ k rơi vào
    cùng một vị trí được đặt ở layer thứ k, nên layer sau vẽ đè layer trước đúng như thứ tự trong items.
    """
    layers = []
    depth = {}
    for row, col, gid in items:
        cell = row * WIDTH + col
        k = depth.get(cell, 0)
        depth[cell] = k + 1
        while len(layers) <= k:
            layers.append([0] * (WIDTH * HEIGHT))
        layers[k][cell] = gid
    return layers


def group_xml(indent, name, children):
    return "\n".join([f'{indent}<group id="{new_layer_id()}" name="{name}">'] + children + [f'{indent}</group>'])


# Terrain: mỗi biome một group con, chứa ground, viền và hoa của đúng biome đó.
terrain_children = []
for biome_name, key in BIOMES:
    bi = BIOME_INDEX[key]
    biome_layers = [
        tile_layer_xml("   ", "Ground",
                       [g if b == bi else 0 for g, b in zip(flat_ground, flat_biome)]),
        tile_layer_xml("   ", "Edges",
                       [t if (b == bi and not p) else 0 for t, b, p in zip(flat_trans, flat_biome, flat_path)]),
        tile_layer_xml("   ", "Flowers",
                       [d if b == bi else 0 for d, b in zip(flat_decor, flat_biome)]),
    ]
    terrain_children.append(group_xml("  ", biome_name, biome_layers))

# Roads: đường mòn nằm trên terrain, dưới trang trí.
roads_children = [
    tile_layer_xml("   ", "Path", [t if p else 0 for t, p in zip(flat_trans, flat_path)]),
]

# Props: theo từng biome, bụi và đá (Vegetation) trước rồi cây (Trees) sau để cây vẽ đè lên bụi.
props_items = []
for biome_name, key in BIOMES:
    props_items += [(r, c, g) for r, c, g, cat, b in objects if b == key and cat == "Vegetation"]
    props_items += [(r, c, g) for r, c, g, cat, b in objects if b == key and cat == "Trees"]
props_children = [tile_layer_xml("  ", f"Props {i + 1}", layer)
                  for i, layer in enumerate(stacked_tile_layers(props_items))]

body = "\n".join([
    group_xml(" ", "Terrain", terrain_children),
    group_xml(" ", "Roads", roads_children),
    group_xml(" ", "Props", props_children),
])

tilesets_block = "\n".join(tileset_xml_lines)

tmx_content = f'''<?xml version="1.0" encoding="UTF-8"?>
<map version="1.10" tiledversion="1.12.2" orientation="orthogonal" renderorder="right-down" width="{WIDTH}" height="{HEIGHT}" tilewidth="{TILE}" tileheight="{TILE}" infinite="0" nextlayerid="{next_layer_id}" nextobjectid="{next_object_id}">
{tilesets_block}
{body}
</map>
'''

with open(OUTPUT_PATH, "w", encoding="utf-8", newline="\n") as f:
    f.write(tmx_content)

print(f"Đã xuất bản đồ {WIDTH}x{HEIGHT} tại: {OUTPUT_PATH}")
print(f"Số ô vật thể (cây, bụi, đá): {len(objects)}")
