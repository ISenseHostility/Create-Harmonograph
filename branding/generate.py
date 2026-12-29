"""
Draws all pictures of the mod: python3 generate.py (needs Pillow and numpy).
Change something here instead of in the pictures themselves, so that everything keeps the same style.
"""
import math
import os
import sys
from multiprocessing import Pool

import numpy as np
from PIL import Image

from pixels import *

HERE = os.path.dirname(os.path.abspath(__file__))
ICON_IN_JAR = os.path.join(HERE, '..', 'shared', 'all', 'resources', 'create_harmonograph.png')

PAPER = [(205, 186, 150), (242, 231, 205)]
MAT = [(24, 62, 62), (32, 82, 78)]
INK_COLORS = {'red': (176, 38, 42), 'blue': (44, 62, 158), 'orange': (222, 108, 30), 'green': (74, 142, 40),
              'purple': (118, 48, 156), 'teal': (22, 136, 136)}


def solid(top, front, side):
    return lambda n, w, u, v: np.broadcast_to(np.array({'y': top, 'z': front, 'x': side}[n], float), u.shape + (3,))


def shaft(scene, x, z, y0, y1, turn=0.0):
    def paint(name, way, u, v):
        if name == 'y':
            return pick((np.abs(u - 0.15) < 0.07) & (np.abs(v - 0.15) < 0.07), STEEL[1], STEEL[3])
        light = STEEL[3] if name == 'z' else STEEL[2]
        return pick(np.abs(u - 0.15) < 0.04, STEEL[1], light)
    scene.box((-0.15, y0, -0.15), (0.3, y1 - y0, 0.3), paint, (x, z), turn)


def gear(scene, x, z, y0, y1, radius, teeth, turn, wood=WOOD):
    def inside(px, pz):
        dx, dz = px - x, pz - z
        r = np.hypot(dx, dz)
        a = (np.degrees(np.arctan2(dx, dz)) - turn) * teeth / 360 % 1
        return r < np.where(np.abs(a - 0.5) < 0.26, radius, radius - 0.2)

    def top(px, pz):
        dx, dz = px - x, pz - z
        r = np.hypot(dx, dz)
        a = (np.degrees(np.arctan2(dx, dz)) - turn) % 90
        spoke = np.minimum(a, 90 - a) * math.pi / 180 * r < 0.12
        color = pick(r > radius - 0.2, wood[3], wood[2])
        color = np.where(((np.abs(r - radius + 0.42) < 0.06) | (spoke & (r < radius - 0.4)))[..., None],
                         np.array(wood[3], float) * 1.18, color)
        return np.where((r < 0.27)[..., None], np.array(STEEL[2], float), color)

    scene.slab(y0, y1, inside, top, lambda px, pz: pick(px - x < 0, wood[1], wood[0]))


# The machine. These match the model in the game, but simplified. Its middle is the middle of the table.

HEIGHT = 0.85
TOP = HEIGHT + 0.66
PEN_RANGE = 0.4
PIN_RANGE = 0.27


def offset(angle):
    """Where something on a disc is after turning this far. In degrees, just like in the game."""
    a = math.radians(angle)
    return math.sin(a), -math.cos(a)


def pen_at(speeds, progress, reach=(1, 1)):
    """Compared to the middle of the paper, from -1 to 1. Both arms have the same say in where the pen goes."""
    a, b = (offset(speed * progress * 360) for speed in speeds)
    return (a[0] * reach[0] + b[0] * reach[1]) / 2, (a[1] * reach[0] + b[1] * reach[1]) / 2


def line(speeds, progress, reach=(1, 1), start=0):
    """All points of the line up to there. start is how many points of it are left out, but it gets as many extra."""
    return [pen_at(speeds, i % 1500 / 1500, reach) for i in range(start, start + int(1500 * progress) + 1)]


def dots(scene, points, depth, color, inside=None, alpha=1.0):
    """Makes every pixel that one of the points falls in this color. Lines stay sharp that way."""
    mask = np.zeros((scene.h, scene.w), bool)
    for point in points:
        u, v = scene.project(*point)
        if 0 <= u < scene.w and 0 <= v < scene.h:
            mask[int(v), int(u)] = True
    scene.add(depth - 0.02, color, alpha, mask if inside is None else mask & inside)


def cased(front, side, top, rim=0.08, frame_top=False):
    """A wooden box with a metal edge."""
    def paint(n, w, u, v):
        color = solid(top, front, side)(n, w, u, v)
        if n == 'y' and not frame_top:
            return color
        across, height = u.max(), v.max()
        edge = (u < rim) | (u > across - rim) | (v < rim) | (v > height - rim)
        plank = np.abs(u * 4 % 1 - 0.5) > 0.42
        color = np.where(plank[..., None], color * 0.86, color)
        return np.where(edge[..., None], np.array({'x': STEEL[1], 'y': STEEL[3], 'z': STEEL[2]}[n], float), color)
    return paint


def rod(scene, start, end, y):
    dx, dz = end[0] - start[0], end[1] - start[1]
    length = math.hypot(dx, dz) + 0.08
    scene.box((-0.04, y, 0), (0.08, 0.07, length), solid(STEEL[4], STEEL[3], STEEL[2]), start,
              math.degrees(math.atan2(dx, dz)))


def arm(scene, x, z, angle, cog, turn):
    """The cog below it only shows how fast it turns. In the game you can use anything that turns."""
    shaft(scene, x, z, 0, HEIGHT, turn)
    gear(scene, x, z, 0.3, 0.52, cog, 12 if cog > 0.5 else 8, turn)
    scene.box((x - 0.44, HEIGHT, z - 0.44), (0.88, 0.5, 0.88), cased(WOOD[2], WOOD[1], WOOD[3]))
    in_slot = lambda a, b: _slot(a - x, b - z, angle)
    scene.slab(HEIGHT + 0.5, HEIGHT + 0.6, lambda a, b: np.maximum(np.maximum(np.abs(a - x), np.abs(b - z)),
                                                                 (np.abs(a - x) + np.abs(b - z)) * 0.72) < 0.4,
               lambda a, b: pick(in_slot(a, b), INK, pick(np.hypot(a - x, b - z) > 0.33, GOLD[3], GOLD[4])),
               lambda a, b: pick(a - x < 0, GOLD[2], GOLD[1]))


def _slot(dx, dz, angle):
    s, c = offset(angle)
    along = dx * s + dz * c
    return (np.abs(dx * c - dz * s) < 0.05) & (along > 0.02) & (along < 0.33)


def machine(scene, speeds, progress, ink, sheet=(), x=0.0, z=0.0, drawing=True, paper=True, cogs=(0.62, 0.42), turns=None):
    """
    speeds are the turns that each arm makes for the whole line, and sheet is a list of lines with their color. Without
    paper, you see the green mat of the table.
    """
    scene.box((x - 0.44, 0, z - 0.44), (0.88, HEIGHT, 0.88), cased(WOOD[1], WOOD[0], WOOD[2]))
    scene.box((x - 0.46, HEIGHT, z - 0.46), (0.92, 0.5, 0.92), cased(WOOD[2], WOOD[1], WOOD[3]))

    def table(n, w, u, v):
        if n != 'y':
            return np.where(((u < 0.1) | (u > 0.9))[..., None], np.array(GOLD[4], float),
                            solid(GOLD[3], GOLD[3], GOLD[2])(n, w, u, v))
        edge = np.maximum(np.abs(u - 0.5), np.abs(v - 0.5))
        corner = np.minimum(np.abs(u - 0.5), np.abs(v - 0.5)) > 0.36
        mat = pick((texel(u) // 2 + texel(v) // 2) % 2, MAT[0], MAT[1])
        if paper:
            mat = pick(edge > 0.41, PAPER[0], PAPER[1])
        return pick(edge > 0.44, pick(corner, GOLD[5], GOLD[3]), mat)
    scene.box((x - 0.5, HEIGHT + 0.48, z - 0.5), (1.0, TOP - HEIGHT - 0.48, 1.0), table)
    if paper:
        depth = (TOP - scene.o[1]) / scene.ahead[1]
        for points, color in sheet:
            dots(scene, [(x + px * PEN_RANGE, TOP, z + pz * PEN_RANGE) for px, pz in points], depth, INK_COLORS[color])

    angles = [speed * progress * 360 for speed in speeds]
    spin = [-a for a in angles] if turns is None else turns
    px, pz = pen_at(speeds, progress)
    pen = x + px * PEN_RANGE, z + pz * PEN_RANGE
    lift = 0 if drawing else 0.1
    for side, angle, cog, turn, above in ((-1, angles[0], cogs[0], spin[0], 0), (1, angles[1], cogs[1], spin[1], 0.08)):
        arm(scene, x + side, z, angle, cog, turn)
        s, c = offset(angle)
        pin = x + side + s * PIN_RANGE, z + c * PIN_RANGE
        scene.box((pin[0] - 0.06, HEIGHT + 0.58, pin[1] - 0.06), (0.12, 0.38 + above, 0.12), solid(STEEL[4], STEEL[3], STEEL[2]))
        rod(scene, pin, pen, HEIGHT + 0.84 + above)
    tip = lambda y0, y1, r, colors: scene.box((pen[0] - r, TOP + y0 + lift, pen[1] - r), (2 * r, y1 - y0, 2 * r), solid(*colors))
    tip(0, 0.12, 0.035, [INK] * 3)
    tip(0.12, 0.36, 0.085, (GOLD[5], GOLD[4], GOLD[3]))
    if ink:
        color = np.array(INK_COLORS[ink], float)
        tip(0.36, 0.56, 0.1, (color * 1.2, color, color * 0.8))
    else:
        tip(0.36, 0.56, 0.1, (WOOD[3], WOOD[2], WOOD[1]))
    tip(0.56, 0.66, 0.085, (GOLD[5], GOLD[4], GOLD[3]))


def hung(scene, x, y, z, size, sheet):
    """A drawing on a wall that you look at from the front."""
    half = size / 2 - 0.04
    scene.box((x - half, y - half, z), (2 * half, 2 * half, 0.03),
              lambda n, w, u, v: pick((np.minimum(u, v) < 0.05) | (np.maximum(u, v) > 2 * half - 0.05), PAPER[0], PAPER[1]))
    depth = (z + 0.03 - scene.o[2]) / scene.ahead[2]
    for points, color in sheet:
        dots(scene, [(x + px * half * 0.9, y - pz * half * 0.9, z + 0.03) for px, pz in points], depth, INK_COLORS[color])


# People

PEOPLE = {
    'courier': dict(skin=(226, 168, 130), hair=(94, 52, 38), hat=(48, 78, 132), shirt=(63, 104, 168), arms=(52, 88, 146),
                    legs=(52, 50, 76), shoes=(38, 30, 42)),
    'lady': dict(skin=(188, 124, 90), hair=(54, 34, 40), hat=None, shirt=(196, 72, 78), arms=(168, 56, 68),
                 legs=(92, 44, 66), shoes=(48, 28, 40)),
    'engineer': dict(skin=(236, 184, 146), hair=(208, 142, 66), hat=(206, 152, 58), shirt=(94, 122, 96),
                     arms=(224, 214, 190), legs=(92, 72, 58), shoes=(52, 38, 36)),
    'gent': dict(skin=(214, 158, 128), hair=(150, 146, 150), hat=(44, 38, 54), shirt=(70, 60, 88), arms=(58, 50, 74),
                 legs=(46, 40, 58), shoes=(30, 24, 34)),
}


def person(scene, x, z, turn, who, y=0.0, stride=0.0, reach=0.0):
    """turn 0 looks to the front. Everything is in pixels of 1/16 block, like in the game."""
    p = PEOPLE[who]
    s = 0.9 / 16

    def plain(color, extra=None):
        def paint(name, way, u, v):
            light = {'y': 1.12, 'z': 1.0, 'x': 0.82}[name]
            base = np.broadcast_to(np.array(color, float), u.shape + (3,)).copy()
            if extra:
                extra(base, name, way, u / s, v / s)
            return (base * light).clip(0, 255)
        return paint

    def face(base, name, way, u, v):
        hair = (v > 5.6) | ((name == 'z') & (way < 0)) | ((name == 'x') & ((u < 5) if True else False) & (v > 2)) | (name == 'y')
        base[hair] = p['hair']
        if name == 'z' and way > 0:
            for left in (1.2, 4.9):
                base[(u > left) & (u < left + 1.9) & (v > 3) & (v < 4.9)] = (46, 32, 44)

    def belt(base, name, way, u, v):
        base[v < 1.2] = np.array(p['legs'], float) * 0.8
        if name == 'z' and way > 0 and who in ('gent', 'engineer'):
            base[(np.abs(u - 4) < 1) & (v > 3)] = CREAM if who == 'gent' else p['legs']

    def shoes(base, name, way, u, v):
        if name != 'y':
            base[v < 2] = p['shoes']

    step = math.sin(stride) * 2.6
    lift = max(0.0, math.cos(stride)) * 0.9
    m = (x, z)
    for side, way in ((-4, 1), (0, -1)):
        scene.box((side * s, y + (lift if way > 0 else 0) * 0, (-2 + step * way) * s), (4 * s, 11 * s, 4 * s),
                  plain(np.array(p['legs']) * (1 if way > 0 else 0.9), shoes), m, turn)
    scene.box((-4 * s, y + 11 * s, -2 * s), (8 * s, 10 * s, 4 * s), plain(p['shirt'], belt), m, turn)
    for side, way in ((-7, -1), (4, 1)):
        if reach:
            scene.box((side * s, y + 17 * s, -2 * s), (3 * s, 3.4 * s, (4 + reach) * s), plain(p['arms']), m, turn)
        else:
            scene.box((side * s, y + 12 * s, (-1.7 + step * way * 0.7) * s), (3 * s, 9 * s, 3.4 * s), plain(p['arms']), m, turn)
    scene.box((-4 * s, y + 21 * s, -4 * s), (8 * s, 8 * s, 8 * s), plain(p['skin'], face), m, turn)
    if p['hat']:
        tall = 5 if who == 'gent' else 2.4
        band = (190, 62, 66) if who == 'gent' else None

        def hat(base, name, way, u, v):
            if band and name != 'y':
                base[v < 2] = band
        scene.box((-5.2 * s, y + 28.8 * s, -5.2 * s), (10.4 * s, 1.1 * s, 10.4 * s), plain(p['hat']), m, turn)
        scene.box((-3.9 * s, y + 29.8 * s, -3.9 * s), (7.8 * s, tall * s, 7.8 * s), plain(np.array(p['hat']) * 1.1, hat), m, turn)


# Pictures

def picture(array):
    return Image.fromarray(np.asarray(array).clip(0, 255).astype('uint8'), 'RGB')


def flat_gear(size, radius, teeth, turn, hole, cx, cy):
    """A gear seen from the front, as a mask."""
    y, x = np.mgrid[0:size[1], 0:size[0]]
    dx, dy = x + 0.5 - cx, y + 0.5 - cy
    r = np.hypot(dx, dy)
    a = (np.degrees(np.arctan2(dx, dy)) - turn) * teeth / 360 % 1
    return (r < np.where(np.abs(a - 0.5) < 0.27, radius, radius * 0.84)) & (r > hole), r


ICON_PROGRESS = 0.79
ICON_RODS = ((3, 9), (61, 7))


def icon(frame=0, frames=60):
    """The first frame is the still. In the others the pen goes around once, with the same length of line behind it."""
    n = 64
    ahead = 1500 * frame // frames
    y, x = np.mgrid[0:n, 0:n]
    corner = np.maximum(np.abs(x - 31.5) - 25.5, 0) ** 2 + np.maximum(np.abs(y - 31.5) - 25.5, 0) ** 2
    card = corner < 6.2 ** 2
    inner = np.maximum(np.abs(x - 31.5) - 24, 0) ** 2 + np.maximum(np.abs(y - 31.5) - 24, 0) ** 2 < 5.2 ** 2
    sky = np.zeros((n, n, 3))
    bands = [(40, 36, 74), (56, 44, 90), (82, 54, 102), (118, 66, 104), (164, 84, 96), (212, 116, 84), (240, 160, 92)]
    for i, band in enumerate(bands):
        sky[y >= i * 9 - 1 + ((x + y) % 2) * 1] = band
    mask, r = flat_gear((n, n), 29.5, 12, 15 + frame * 60 / frames, 0, 32, 30)
    sky = np.where((mask & inner)[..., None], sky * 0.72 + np.array((255, 190, 120)) * 0.16, sky)
    sky = np.where((mask & (np.abs(r - 20.5) < 1.2))[..., None], sky * 0.86, sky)
    rim = pick(y < 3, GOLD[5], pick((y > 60), GOLD[2], GOLD[3]))
    art = np.where(inner[..., None], sky, rim)

    # A big sheet of paper with a flower on it, and the pen that is still busy with the last petal.
    size, middle = 40, (32, 33)
    px, py = x - middle[0] + 0.5, y - middle[1] + 0.5
    sheet = np.maximum(np.abs(px), np.abs(py)) < size / 2
    edge = np.maximum(np.abs(px), np.abs(py)) > size / 2 - 1
    shadow = np.roll(np.roll(sheet, 2, 0), 1, 1) & ~sheet
    art = np.where(shadow[..., None], art * 0.5, art)
    art = np.where(sheet[..., None], pick(edge, PAPER[0], PAPER[1]), art)
    around = grow_once(sheet) & ~sheet
    art = np.where(around[..., None], np.array(INK, float), art)
    speeds, progress = (1, -4), ICON_PROGRESS
    radius = size / 2 - 2.5
    for reach, color, part in (((0.45, 0.45), 'orange', 1), ((1, 1), 'blue', progress)):
        for ax, az in line(speeds, part, reach, ahead if color == 'blue' else 0):
            art[int(middle[1] + az * radius), int(middle[0] + ax * radius)] = INK_COLORS[color]
    out = Image.fromarray(np.dstack([art.clip(0, 255), np.where(card, 255, 0)]).astype('uint8'), 'RGBA')

    # The two rods and the pen, seen from the same side as the paper.
    ax, az = pen_at(speeds, progress + frame / frames)
    pen = middle[0] + ax * radius, middle[1] + az * radius
    draw = Image.new('RGBA', (n, n), (0, 0, 0, 0))
    for start in ICON_RODS:
        steps = 200
        for i in range(steps + 1):
            cx, cy = start[0] + (pen[0] - start[0]) * i / steps, start[1] + (pen[1] - start[1]) * i / steps
            for d in (-1, 0, 1):
                tall = abs(pen[0] - start[0]) > abs(pen[1] - start[1])
                spot = (int(cx), int(cy) + d) if tall else (int(cx) + d, int(cy))
                draw.putpixel((min(63, max(0, spot[0])), min(63, max(0, spot[1]))), (*STEEL[4 if d < 0 else 3 if d == 0 else 1], 255))
    for r, color in ((5.6, GOLD[2]), (4.6, GOLD[4]), (3.0, INK_COLORS['blue']), (1.4, GOLD[5])):
        spot = np.hypot(x + 0.5 - pen[0], y + 0.5 - pen[1]) < r
        pixels = np.asarray(draw).copy()
        pixels[spot] = (*color, 255)
        draw = Image.fromarray(pixels, 'RGBA')
    pixels = np.asarray(draw)
    out.alpha_composite(outline(pixels[..., :3], pixels[..., 3] > 0))
    # The frame goes over everything again.
    ring = np.asarray(out).copy()
    ring[~inner & card, :3] = rim[~inner & card]
    border = card & ~(corner < 5.2 ** 2)
    ring[border, :3] = INK
    ring[~card] = 0
    return Image.fromarray(ring, 'RGBA')


def in_front(scene, image):
    """Puts everything in this scene on the picture, with a dark line around it."""
    rgb, covered = scene.render()
    image.alpha_composite(outline(rgb, covered))


def grow_once(mask):
    m = np.pad(mask, 1)
    return m[:-2, 1:-1] | m[2:, 1:-1] | m[1:-1, :-2] | m[1:-1, 2:] | mask


def dusk(w, h, horizon):
    """The evening sky, with a skyline and stars."""
    y, x = np.mgrid[0:h, 0:w]
    bands = [(30, 27, 62), (40, 34, 76), (56, 43, 90), (80, 53, 102), (114, 65, 106), (158, 82, 100), (206, 112, 88),
             (238, 156, 92)]
    level = (y + ((x + y) % 2) * 1.5) / horizon * len(bands)
    sky = np.array(bands, float)[np.clip(level.astype(int), 0, len(bands) - 1)]
    rng = np.random.default_rng(4)
    for _ in range(w // 7):
        sx, sy = rng.integers(0, w), rng.integers(0, horizon // 2)
        sky[sy, sx] = (232, 214, 220) if rng.random() < 0.4 else (150, 128, 168)
    at = -4
    while at < w:
        width, height = rng.integers(9, 20), rng.integers(horizon // 5, horizon // 2)
        house = (y >= horizon - height) & (x >= at) & (x < at + width)
        sky[house] = (62, 40, 78)
        for wy in range(horizon - height + 3, horizon - 2, 5):
            for wx in range(at + 2, at + width - 2, 4):
                if rng.random() < 0.42 and 0 <= wx < w - 1:
                    sky[wy:wy + 2, wx:wx + 2] = (244, 176, 96)
        at += width + rng.integers(0, 3)
    return sky


def tiles(x, z):
    a = (np.floor(x / 1.0) + np.floor(z / 1.0)).astype(int) % 2
    seam = (np.abs(x % 1 - 0.5) > 0.47) | (np.abs(z % 1 - 0.5) > 0.45)
    return np.where(seam[..., None], np.array(STONE[0], float), pick(a, STONE[1], STONE[2]))


def bricks(u, v):
    row = np.floor(v * 4).astype(int)
    col = u * 2 + (row % 2) * 0.5
    seam = (v * 4 % 1 < 0.24) | (col % 1 < 0.1)
    kind = (np.floor(col).astype(int) * 7 + row * 13) % 5
    color = np.where((kind == 0)[..., None], np.array(BRICK[2], float), np.array(BRICK[1], float))
    return np.where(seam[..., None], np.array(BRICK[0], float), color)


WINDOW = [(255, 214, 130), (248, 184, 98), (226, 146, 78)]


def studio(scene, left, right, height, windows):
    """The brick wall behind the machine."""
    def wall(name, way, u, v):
        color = bricks(u, v)
        for wx in windows:
            across = np.abs(u + left - wx)
            inside = (across < 0.8) & (v > 1.35) & (v < 3.1)
            frame = (across > 0.68) | (v < 1.48) | (v > 2.98) | (across < 0.05) | (np.abs(v - 2.3) < 0.05)
            glow = pick(v > 2.55, WINDOW[0], pick(v > 1.9, WINDOW[1], WINDOW[2]))
            color = np.where(inside[..., None], np.where(frame[..., None], np.array(WOOD[1], float), glow), color)
        base = v < 0.35
        color = np.where(base[..., None], pick(v > 0.28, STONE[2], STONE[1]), color)
        return color if name == 'z' else color * 0.75 if name == 'x' else np.broadcast_to(np.array(WOOD[2], float), color.shape)
    scene.box((left, 0, -2.5), (right - left, height, 0.5), wall)
    scene.box((left - 0.1, height - 0.1, -2.6), (right - left + 0.2, 0.35, 0.8), solid(WOOD[3], WOOD[2], WOOD[1]))


BANNER = [((1, -2), 'red'), ((1, -4), 'blue')]


def banner(frame, frames):
    """It draws two lines on one sheet, and then starts with new paper."""
    w, h = 320, 112
    ground = 66
    art = dusk(w, h, ground)
    for cx, cy, r, teeth, way in ((20, 16, 25, 12, 1), (59, -7, 24, 12, -1), (142, 8, 17, 9, 1)):
        mask, dist = flat_gear((w, h), r, teeth, way * frame / frames * 4 * 360 / teeth + 7, r * 0.3, cx, cy)
        art = np.where(mask[..., None], art * 0.8 + np.array((255, 180, 130)) * 0.13, art)
    view = dict(tilt=33, middle=(-3.95, 1.22), size=27)
    scene = Scene(w, h, **view)
    scene.floor(0, tiles, lambda x, z: z > -2.4)
    studio(scene, -2.2, 5, 3.9, (-1.55, 1.55))
    hung(scene, 0, 1.98, -1.98, 1.15, [(line((1, -4), 1), 'teal')])
    half, rest = frames // 2, 6
    step = frame % half
    speeds, ink = BANNER[frame // half]
    progress = min(1, step / (half - rest))
    sheet = [(line(s, 1), c) for s, c in BANNER[:frame // half]] + [(line(speeds, progress), ink)]
    # A shadow, so that it stands on the floor.
    scene.floor(0.005, lambda x, z: (np.broadcast_to(np.array(INK, float), x.shape + (3,)), np.full(x.shape, 0.35)),
                lambda x, z: (np.abs(x) < 1.52) & (np.abs(z) < 0.58))
    rgb, _ = scene.render(art)
    out = picture(rgb).convert('RGBA')
    front = Scene(w, h, **view)
    machine(front, speeds, progress, ink, sheet, drawing=progress < 1)
    in_front(front, out)

    # The sign
    px, py, pw, ph = 8, 22, 211, 60
    sign = np.asarray(out).copy()
    y, x = np.mgrid[0:h, 0:w]
    outer = (x >= px) & (x < px + pw) & (y >= py) & (y < py + ph)
    cut = lambda k: (np.minimum(x - px, px + pw - 1 - x) + np.minimum(y - py, py + ph - 1 - y)) < k
    outer &= ~cut(3)
    deep = (x >= px + 3) & (x < px + pw - 3) & (y >= py + 3) & (y < py + ph - 3)
    shade = np.roll(np.roll(outer, 3, 0), 2, 1) & ~outer
    sign[shade, :3] = sign[shade, :3] * 0.55
    sign[outer, :3] = np.where((y < py + 1)[..., None], GOLD[5], np.where((y > py + ph - 2)[..., None], GOLD[1], GOLD[3]))[outer]
    board = np.where((((y - py) // 8) % 2 == 0)[..., None], np.array(WOOD[1]), np.array((58, 36, 31)))
    board = np.where((((y - py) % 8) == 0)[..., None], np.array(WOOD[0]), board)
    sign[deep, :3] = board[deep]
    edge = deep & ~((x >= px + 4) & (x < px + pw - 4) & (y >= py + 4) & (y < py + ph - 4))
    sign[edge, :3] = GOLD[0]
    for bx, by in ((px + 6, py + 6), (px + pw - 8, py + 6), (px + 6, py + ph - 8), (px + pw - 8, py + ph - 8)):
        sign[by:by + 2, bx:bx + 2, :3] = GOLD[3]
        sign[by, bx, :3] = GOLD[5]
    out = Image.fromarray(sign, 'RGBA').copy()
    ramp = [GOLD[5]] * 4 + [GOLD[4]] * 7 + [GOLD[3]] * 5 + [GOLD[2]] * 4
    write(out, 'CREATE:', px + 12, py + 9, CREAM, edge=INK)
    write(out, 'HARMONOGRAPH', px + 11, py + 20, ramp, font=BIG, times=2, edge=INK)
    write(out, 'TWO SHAFTS. ONE PEN.', px + 12, py + 45, TEAL[3], edge=INK)
    return out


# The feature cards

CARD = (120, 84)


def framed(rgb):
    """Puts a golden frame around it."""
    w, h = CARD
    y, x = np.mgrid[0:h, 0:w]
    edge = np.minimum(np.minimum(x, w - 1 - x), np.minimum(y, h - 1 - y))
    corner = np.minimum(x, w - 1 - x) + np.minimum(y, h - 1 - y)
    rgb = np.where((edge < 2)[..., None], np.where((y < 2)[..., None], GOLD[4], np.where((y > h - 3)[..., None], GOLD[2], GOLD[3])), rgb)
    rgb = np.where((edge == 2)[..., None], np.array(INK, float), rgb)
    rgb = np.where((corner < 6)[..., None], np.array(GOLD[3], float), rgb)
    rgb = np.where((corner == 6)[..., None] & (edge >= 2)[..., None], np.array(INK, float), rgb)
    return picture(rgb)


def card(draw, background=(0, 0), size=13.5, tilt=22.0, horizon=44, behind=None, over=None):
    """An evening street with something on it."""
    w, h = CARD
    art = dusk(w, h, horizon)
    scene = Scene(w, h, tilt=tilt, middle=background, size=size)
    scene.floor(0, tiles, lambda x, z: z > -2.6)
    if behind:
        behind(scene)
    rgb, _ = scene.render(art)
    image = picture(rgb).convert('RGBA')
    front = Scene(w, h, tilt=tilt, middle=background, size=size)
    draw(front)
    in_front(front, image)
    if over:
        over(image)
    return framed(np.asarray(image.convert('RGB')).astype(float))


RATIOS = [((1, -2), 'red', ('32 RPM', '-64 RPM')), ((1, -4), 'blue', ('32 RPM', '-128 RPM')), ((1, 2), 'purple', ('32 RPM', '64 RPM'))]


def card_ratio(frame, frames=150):
    """Three patterns, each on new paper."""
    each = frames // len(RATIOS)
    speeds, ink, labels = RATIOS[frame // each]
    progress = min(1, frame % each / (each - 14))

    def over(image):
        for text, side in zip(labels, (-1, 1)):
            width = text_mask(text).shape[1]
            write(image, text, 6 if side < 0 else 120 - 6 - width, 71, CREAM, edge=INK)
    return card(lambda scene: machine(scene, speeds, progress, ink, [(line(speeds, progress), ink)], drawing=progress < 1,
                                      cogs=(0.7, 0.44)),
                (0, 1.0), size=31, tilt=48, horizon=30, over=over)


LAYERS = [((5, -7), (1, 1), 'blue'), ((1, -11), (0.56, 0.32), 'orange'), ((1, 13), (1.5, 0.22), 'teal')]


def card_layer(frame, frames=150):
    """One sheet that gets a new line three times. Here you look at it from straight above."""
    w, h = CARD
    y, x = np.mgrid[0:h, 0:w]
    mat = pick((x // 6 + y // 6) % 2, MAT[0], MAT[1])
    seams = ((x % 12) == 0) | ((y % 12) == 0)
    art = np.where(seams[..., None], np.array(MAT[1], float) * 1.25, mat)
    size, middle = 68, (60, 42)
    far = np.maximum(np.abs(x + 0.5 - middle[0]), np.abs(y + 0.5 - middle[1]))
    sheet = far < size / 2
    art = np.where((np.roll(np.roll(sheet, 2, 0), 2, 1) & ~sheet)[..., None], art * 0.6, art)
    art = np.where(sheet[..., None], pick(far > size / 2 - 1, PAPER[0], PAPER[1]), art)

    each = frames // len(LAYERS)
    current = frame // each
    progress = min(1, frame % each / (each - 12))
    radius = size / 2 - 3
    for i, (speeds, reach, color) in enumerate(LAYERS[:current + 1]):
        for ax, az in line(speeds, progress if i == current else 1, reach):
            art[int(middle[1] + az * radius), int(middle[0] + ax * radius)] = INK_COLORS[color]
    out = picture(art).convert('RGBA')

    # Three pots of ink at the left. The one that is in use has a golden edge.
    for i, (_, _, color) in enumerate(LAYERS):
        spot = np.hypot(x + 0.5 - 14, y + 0.5 - (22 + 20 * i))
        pixels = np.asarray(out).copy()
        pixels[spot < 7.5, :3] = INK
        pixels[spot < 6.5, :3] = GOLD[4] if i == current else GOLD[1]
        pixels[spot < 4.6, :3] = INK_COLORS[color]
        pixels[np.hypot(x + 0.5 - 12.5, y + 0.5 - (20.5 + 20 * i)) < 1.1, :3] = CREAM
        out = Image.fromarray(pixels, 'RGBA')

    speeds, reach, color = LAYERS[current]
    ax, az = pen_at(speeds, progress, reach)
    pen = middle[0] + ax * radius, middle[1] + az * radius
    top = np.zeros((h, w, 4), 'uint8')
    steps = 240
    for i in range(steps + 1):
        for start, tone in (((125, 20), 4), ((125, 64), 3)):
            cx, cy = start[0] + (pen[0] - start[0]) * i / steps, start[1] + (pen[1] - start[1]) * i / steps
            for d in (0, 1):
                if 0 <= int(cx) < w and 0 <= int(cy) + d < h:
                    top[int(cy) + d, int(cx)] = (*STEEL[tone - d * 2], 255)
    for r, tint in ((4.6, GOLD[2]), (3.7, GOLD[4]), (2.3, INK_COLORS[color])):
        top[np.hypot(x + 0.5 - pen[0], y + 0.5 - pen[1]) < r] = (*tint, 255)
    out.alpha_composite(outline(top[..., :3], top[..., 3] > 0))
    return framed(np.asarray(out.convert('RGB')).astype(float))


def card_hang(frame, frames=64):
    """A drawing that gets larger, and someone who likes that."""
    sizes = (1, 2, 3)
    phase, part = divmod(frame / frames * 4, 1)
    size = sizes[min(int(phase), 2)]
    pop = 1 + 0.12 * math.sin(min(1, part * 4) * math.pi) if phase < 3 else 1

    def behind(scene):
        studio(scene, -5, 5, 4.0, (-3.3, 3.3))
        hung(scene, 0, 2.0, -1.98, size * pop, [(line((5, -7), 1), 'blue'), (line((1, -11), 1, (0.56, 0.32)), 'orange')])

    def draw(scene):
        person(scene, -2.1, 0.2, 150, 'lady', stride=0)
        person(scene, 2.2, 0.0, 205, 'engineer', reach=2.5 if part < 0.35 and phase < 3 else 0)
    return card(draw, (0, 1.72), size=17, behind=behind)


def card_automate(frame, frames=96):
    """A deployer swaps the paper as soon as the comparator says that the drawing is done."""
    draw_time = 62
    progress = min(1, frame / draw_time)
    after = max(0, frame - draw_time)
    done = after > 0
    reach = max(0.0, math.sin(min(1, after / 30) * math.pi)) if done else 0.0
    swapped = after > 15
    speeds, ink = (1, -4), 'green'

    def draw(scene):
        sheet = [] if swapped else [(line(speeds, progress), ink)]
        machine(scene, speeds, 0 if swapped else progress, None if done else ink, sheet, drawing=not done, x=-0.6, cogs=(0.62, 0.42),
                turns=None if not done else (0, 0))
        # The deployer hangs above the table.
        down = reach * 0.92
        scene.box((-0.72, 3.05 - down, -0.12), (0.24, 0.6 + down, 0.24), solid(GOLD[4], GOLD[3], GOLD[2]))
        scene.box((-0.85, 2.85 - down, -0.25), (0.5, 0.22, 0.5), solid(GOLD[5], GOLD[4], GOLD[2]))
        if not swapped and done or frame > draw_time - 26 and not swapped:
            scene.box((-0.95, 2.78 - down, -0.35), (0.7, 0.06, 0.7), solid(PAPER[1], PAPER[1], PAPER[0]))
        scene.box((-1.05, 3.3, -0.45), (0.9, 0.9, 0.9), cased(WOOD[3], WOOD[2], WOOD[3]))
        # Finished drawings pile up in a crate, and a lamp shows the signal of the comparator.
        scene.box((1.75, 0, -0.45), (0.9, 0.7, 0.9), cased(WOOD[2], WOOD[1], WOOD[3], 0.07))
        for i in range(3 if swapped else 2):
            scene.box((1.9 + i * 0.04, 0.7 + i * 0.07, -0.3 + i * 0.03), (0.6, 0.06, 0.6), solid(PAPER[1], PAPER[1], PAPER[0]))
        lit = done and not swapped
        scene.box((-2.95, 0, -0.4), (0.8, 0.8, 0.8), lambda n, w, u, v: solid(
            *([(255, 226, 150), (255, 200, 104), (232, 160, 76)] if lit else [(128, 78, 48), (104, 60, 42), (82, 46, 38)]))(n, w, u, v)
            * np.where((np.abs(u - 0.4) > 0.32) | (np.abs(v - 0.4) > 0.32) | (np.abs(u - 0.4) < 0.05) | (np.abs(v - 0.4) < 0.05), 0.68, 1.0)[..., None])
    return card(draw, (-0.2, 1.88), size=19, tilt=36, horizon=36)


def recipe_picture(items, result, amount, view, time=0.0):
    """Nine slots, an arrow and what it makes. The items hop one by one, for a time that goes from 0 to 1."""
    n = 22
    w, h = 3 * n + 62, 3 * n + 12
    y, x = np.mgrid[0:h, 0:w]
    rgb = np.where((y // 8 % 2 == 0)[..., None], np.array(WOOD[1]), np.array((58, 36, 31)))
    edge = np.minimum(np.minimum(x, w - 1 - x), np.minimum(y, h - 1 - y))
    rgb = np.where((edge < 2)[..., None], np.array(GOLD[3]), np.where((edge == 2)[..., None], np.array(GOLD[0]), rgb))
    out = Image.fromarray(np.dstack([rgb, np.full((h, w), 255)]).astype('uint8'), 'RGBA').copy()

    def slot(px, py, size, draw, tilt=30, turn=35.0, middle=(0, 0.45), zoom=15.0, up=0):
        cell = np.zeros((size, size, 3)) + np.array((84, 60, 52))
        cell[0], cell[:, 0], cell[-1], cell[:, -1] = INK, INK, WOOD[3], WOOD[3]
        out.paste(Image.fromarray(np.dstack([cell, np.full((size, size), 255)]).astype('uint8'), 'RGBA'), (px, py))
        if draw is None:
            return
        scene = Scene(size, size, turn=turn, tilt=tilt, middle=middle, size=zoom)
        draw(scene)
        art, covered = scene.render(cell)
        out.alpha_composite(outline(art, covered), (px, py - up))

    turns = [i for i, item in enumerate(items) if item]
    for i, item in enumerate(items):
        up = int(item is not None and 0 <= time * 16 - 1 - turns.index(i) < 1)
        slot(6 + i % 3 * n, 6 + i // 3 * n, n - 1, item, turn=0 if item is feather else 35.0, tilt=0.01 if item is feather else 30, up=up)
    arrow = np.zeros((9, 13), bool)
    arrow[3:6, :8] = True
    for i in range(5):
        arrow[i:9 - i, 7 + i] = True
    stamp(out, arrow, 3 * n + 9 + round(1.4 * math.sin(4 * math.pi * time)), h // 2 - 4, CREAM)
    slot(3 * n + 26, h // 2 - 15, 30, result, **view)
    if amount > 1:
        write(out, str(amount), 3 * n + 48, h // 2 + 5, CREAM, edge=INK)
    return out


def alloy(scene):
    scene.box((-0.42, 0.1, -0.28), (0.84, 0.24, 0.56), solid(STONE[3], STONE[2], STONE[0]))
    scene.box((-0.3, 0.34, -0.2), (0.6, 0.2, 0.4), solid(STEEL[4], STONE[3], STONE[1]))


def plank_slab(scene):
    def paint(n, w, u, v):
        color = solid((186, 146, 92), (166, 126, 76), (134, 98, 58))(n, w, u, v)
        return np.where((np.abs(v * 4 % 1 - 0.5) > 0.4)[..., None], color * 0.82, color)
    scene.box((-0.42, 0.15, -0.42), (0.84, 0.42, 0.84), paint)


def casing(scene):
    scene.box((-0.42, 0.0, -0.42), (0.84, 0.84, 0.84), cased(WOOD[3], WOOD[2], (132, 92, 64), 0.12, True))


def iron_sheet(scene):
    scene.box((-0.45, 0.3, -0.38), (0.9, 0.08, 0.76), solid((226, 228, 230), (176, 180, 186), (138, 142, 150)))


def feather(scene):
    """Flat, just like the item."""
    for i in range(11):
        x, y = -0.38 + i * 0.07, 0.05 + i * 0.075
        wide = 0.0 if i < 2 else 0.17 if 3 < i < 9 else 0.1
        if wide:
            scene.box((x - wide, y, 0), (wide * 2, 0.08, 0.02), solid(*[(222, 226, 232)] * 3))
        scene.box((x - 0.035, y, 0.1), (0.07, 0.08, 0.02), solid(*[(150, 152, 164)] * 3))


def one_shaft(scene):
    shaft(scene, 0, 0, 0, 1)


def recipe_harmonograph(frame=0, frames=48):
    # The pen moves over the table in a figure of eight.
    time = frame / frames
    pen = 0.26 * math.sin(2 * math.pi * time), 0.2 * math.sin(4 * math.pi * time)

    def result(scene):
        scene.box((-0.44, 0.0, -0.44), (0.88, 0.62, 0.88), cased(WOOD[3], WOOD[2], WOOD[3]))
        scene.box((-0.5, 0.6, -0.5), (1.0, 0.2, 1.0), lambda n, w, u, v: solid(GOLD[3], GOLD[4], GOLD[2])(n, w, u, v) if n != 'y' else
                  pick(np.maximum(np.abs(u - 0.5), np.abs(v - 0.5)) > 0.42, GOLD[3], pick((texel(u) // 3 + texel(v) // 3) % 2, MAT[0], TEAL[1])))
        scene.box((pen[0] - 0.08, 0.8, pen[1] - 0.08), (0.16, 0.3, 0.16), solid(GOLD[5], GOLD[4], GOLD[2]))
    return recipe_picture([None, feather, None] + [plank_slab] * 3 + [alloy, casing, alloy], result, 1,
                          dict(tilt=30, turn=35.0, middle=(0, 0.47), zoom=17), time)


def recipe_arm(frame=0, frames=48):
    time = frame / frames
    swing = 40 * math.sin(2 * math.pi * time)

    def result(scene):
        scene.box((-0.44, 0.0, -0.44), (0.88, 0.5, 0.88), cased(WOOD[3], WOOD[2], WOOD[3]))
        scene.slab(0.5, 0.62, lambda a, b: np.maximum(np.maximum(np.abs(a), np.abs(b)), (np.abs(a) + np.abs(b)) * 0.72) < 0.4,
                   lambda a, b: pick(_slot(a, b, 180 + swing), INK, GOLD[4]), lambda a, b: pick(a < 0, GOLD[2], GOLD[1]))
        scene.box((-0.06, 0.6, 0.16), (0.12, 0.34, 0.12), solid(STEEL[4], STEEL[3], STEEL[2]), (0, 0), swing)
        scene.box((-0.04, 0.84, -0.6), (0.08, 0.08, 0.86), solid(STEEL[4], STEEL[3], STEEL[2]), (0, 0), swing)
    return recipe_picture([iron_sheet, iron_sheet, alloy, None, None, casing, None, None, one_shaft], result, 2,
                          dict(tilt=30, turn=35.0, middle=(0, 0.42), zoom=17), time)


# Badges

INKS = {'k': INK, 'w': CREAM, 'g': GOLD[4], 'G': GOLD[2], 'y': GOLD[5], 's': STEEL[3], 'S': STEEL[1], 'm': STEEL[2],
        'o': (240, 134, 58), 'O': (190, 88, 44), 't': TEAL[3], 'T': TEAL[1], 'r': RED[2], 'R': RED[1],
        'c': (222, 204, 168), 'C': (170, 146, 112), 'b': WOOD[3], 'B': WOOD[2], 'l': (132, 204, 116), 'L': (72, 140, 84)}
ICONS = {
    'anvil': """
..............
..............
ssssssssssss..
sssssssssssss.
.mmmmmmmmmmm..
...mmmmmmm....
.....SSS......
.....SSS......
.....SSS......
....mmmmm.....
...sssssss....
..mmmmmmmmm...
..SSSSSSSSS...
..............""",
    'fox': """
..............
.o..........o.
.oo........oo.
.oOo......oOo.
.oOoooooooOoo.
.oooooooooooo.
.oookooookooo.
.oookooookooo.
.wwooooooooww.
..wwwoooowww..
...wwwkkwww...
....wwwwww....
......ww......
..............""",
    'cloth': """
..............
........cc....
.......cccc...
......cccCcc..
.....cccCcCcc.
....cccCcCccc.
...cccCcCccC..
..cccCcCccC...
.cccCcCccC....
.ccCcCccC.....
..cccccC......
...cccC.......
....CC........
..............""",
    'cog': """
..............
.....bbb......
.bb..bbb..bb..
.bbbbbbbbbbb..
..bbbBBBbbb...
..bbBsssBbb...
bbbBssSssBbbb.
bbbBsSSSsBbbb.
bbbBssSssBbbb.
..bbBsssBbb...
..bbbBBBbbb...
.bbbbbbbbbbb..
.bb..bbb..bb..
.....bbb......""",
    'shield': """
..............
.tttttttttttt.
.tTTTTTTTTTTt.
.tTTTTTTTTwTt.
.tTTTTTTTwwTt.
.tTwTTTTwwTTt.
.tTwwTTwwTTTt.
.tTTwwwwTTTTt.
..tTTwwTTTTt..
..tTTTTTTTTt..
...tTTTTTTt...
....tTTTTt....
.....tttt.....
..............""",
    'scroll': """
..............
..yyyyyyyyyy..
.ywwwwwwwwwwy.
.yywwwwwwwwyy.
...wCCCCCCw...
...wwwwwwww...
...wCCCCCCw...
...wwwwwwww...
...wCCCCwww...
...wwwwwRRw...
...wwwwwRRw...
.yywwwwwwwwyy.
..yyyyyyyyyy..
..............""",
    'download': """
..............
.....oooo.....
.....oooo.....
.....oooo.....
.....oooo.....
..oooooooooo..
...oooooooo...
....oooooo....
.....oooo.....
......oo......
.yy........yy.
.yy........yy.
.yyyyyyyyyyyy.
..............""",
    'code': """
..............
..............
........ww....
...ww...ww....
..ww....ww....
.ww....ww..ww.
ww.....ww...ww
ww.....ww...ww
.ww....ww..ww.
..ww..ww..ww..
...ww.ww.ww...
......ww......
..............
..............""",
    'bug': """
..............
...k......k...
....k....k....
....kkkkkk....
...kkwkkwkk...
.k..rrkkrr..k.
..krrrkkrrrk..
...rkrkkrkr...
.kkrrrkkrrrkk.
...rrkkkkrr...
..krrrkkrrrk..
.k.rkrkkrkr.k.
....rrkkrr....
..............""",
}


def badge(icon, small, big, tint, light):
    """Two lines of text next to an icon."""
    a, b = text_mask(small), text_mask(big)
    w, h = 26 + max(a.shape[1], b.shape[1]) + 6, 24
    y, x = np.mgrid[0:h, 0:w]
    tint = np.array(tint, float)
    rgb = np.where((x < 22)[..., None], tint * 0.72, np.where((y < h / 2)[..., None], tint * 1.1, tint))
    edge = np.minimum(np.minimum(x, w - 1 - x), np.minimum(y, h - 1 - y))
    rgb = np.where((edge == 1)[..., None], np.where((y == 1)[..., None], GOLD[5], np.where((y == h - 2)[..., None], GOLD[2], GOLD[3])), rgb)
    rgb = np.where((edge == 0)[..., None], np.array(INK, float), rgb)
    corner = np.minimum(x, w - 1 - x) + np.minimum(y, h - 1 - y)
    rgb = np.where((corner == 1)[..., None], np.array(INK, float), rgb)
    alpha = np.where(corner == 0, 0, 255)
    out = Image.fromarray(np.dstack([rgb.clip(0, 255), alpha]).astype('uint8'), 'RGBA').copy()
    rows = ICONS[icon].strip().split('\n')
    for j, row in enumerate(rows):
        for i, ch in enumerate(row):
            if ch != '.':
                out.putpixel((5 + i, 5 + j), INKS[ch])
    write(out, small, 26, 4, light, shadow=INK)
    write(out, big, 26, 13, CREAM, shadow=INK)
    return out


BADGES = {
    'forge': ('anvil', 'AVAILABLE FOR', 'FORGE', (52, 60, 88), (158, 172, 208)),
    'neoforge': ('fox', 'AVAILABLE FOR', 'NEOFORGE', (112, 58, 44), (246, 184, 130)),
    'fabric': ('cloth', 'AVAILABLE FOR', 'FABRIC', (96, 80, 66), (224, 206, 170)),
    'create': ('cog', 'REQUIRES', 'CREATE', (106, 74, 40), (242, 208, 140)),
    'lts-1.20.1': ('shield', 'LTS VERSION', '1.20.1', (32, 74, 84), (138, 214, 202)),
    'lts-1.21.1': ('shield', 'LTS VERSION', '1.21.1', (32, 74, 84), (138, 214, 202)),
    'lts-26': ('shield', 'LTS VERSION', '26.X', (32, 74, 84), (138, 214, 202)),
    'license': ('scroll', 'LICENSE', 'MIT', (98, 50, 62), (240, 184, 176)),
    'curseforge': ('download', 'DOWNLOAD ON', 'CURSEFORGE', (92, 44, 38), (250, 178, 120)),
    'github': ('code', 'SOURCE ON', 'GITHUB', (56, 50, 78), (190, 180, 220)),
    'issues': ('bug', 'FOUND A BUG?', 'TELL ME', (62, 92, 66), (180, 222, 164)),
}


def _draw(job):
    name, frame = job
    return globals()[name](*frame)


ANIMATIONS = {
    # File name: the function, how many frames, how much larger, how long each frame takes, and which one is the still
    'banner': ('banner', 120, 3, 70, 112),
    'ratio': ('card_ratio', 150, 4, 70, 40),
    'layer': ('card_layer', 150, 4, 70, 148),
    'hang': ('card_hang', 64, 4, 80, 60),
    'automate': ('card_automate', 96, 4, 80, 40),
}

if __name__ == '__main__':
    what = sys.argv[1:] or ['icon', 'recipes', 'badges', *ANIMATIONS]
    if 'icon' in what:
        small = icon()
        scale(small, 8).save(os.path.join(HERE, 'icon.png'), optimize=True)
        scale(small, 4).save(ICON_IN_JAR, optimize=True)
        with Pool() as pool:
            save_icon_gif(pool.map(_draw, [('icon', (i, 60)) for i in range(60)]), os.path.join(HERE, 'icon.gif'), 8, 80)
    if 'recipes' in what:
        with Pool() as pool:
            for file, name in ('recipe-harmonograph', 'recipe_harmonograph'), ('recipe-drawing-arm', 'recipe_arm'):
                frames = pool.map(_draw, [(name, (i, 48)) for i in range(48)])
                scale(frames[0], 4).save(os.path.join(HERE, file + '.png'), optimize=True)
                save_icon_gif(frames, os.path.join(HERE, file + '.gif'), 4, 80)
    if 'badges' in what:
        os.makedirs(os.path.join(HERE, 'badges'), exist_ok=True)
        for file, content in BADGES.items():
            scale(badge(*content), 4).save(os.path.join(HERE, 'badges', file + '.png'), optimize=True)
    with Pool() as pool:
        for file, (name, count, times, ms, still) in ANIMATIONS.items():
            if file not in what:
                continue
            frames = pool.map(_draw, [(name, (i, count)) for i in range(count)])
            save_gif(frames, os.path.join(HERE, file + '.gif'), times, ms)
            if file == 'banner':
                scale(frames[still], 4).convert('RGB').save(os.path.join(HERE, 'banner.png'), optimize=True)
