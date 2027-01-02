#!/usr/bin/env python3
"""Generates the models and textures. Run from the project root: python3 tools/make_models.py

The moving parts are put together in the renderers, so the numbers here have to match MachineParts.java.
"""
import json
import random
from pathlib import Path

from PIL import Image

ASSETS = "shared/{}/resources/assets/create_harmonograph"

WOOD = ["#4b3319", "#5d4021", "#6f4f28", "#7f5d32", "#8f6b3c"]
BRASS = ["#7d4a34", "#c48a3f", "#e0ab53", "#f6cf6d", "#ffe88c"]
METAL = ["#3b3f3f", "#5c6262", "#767d7b", "#939b98", "#b2bab6"]
MAT = ["#1d3b3a", "#255049", "#2f6358", "#4c8474"]
PAPER = ["#d9cba6", "#e9dfc2", "#f2ead2", "#f7f1de"]


# Textures

class Texture:
    def __init__(self, seed):
        self.image = Image.new("RGBA", (16, 16))
        self.random = random.Random(seed)

    def fill(self, x0, y0, x1, y1, *colors):
        for y in range(y0, y1):
            for x in range(x0, x1):
                self.dot(x, y, self.random.choice(colors))

    def dot(self, x, y, color):
        self.image.putpixel((x, y), tuple(bytes.fromhex(color[1:])) + (255,))

    def save(self, name, folder="block"):
        path = Path(ASSETS.format("all")) / "textures" / folder / f"{name}.png"
        path.parent.mkdir(parents=True, exist_ok=True)
        self.image.save(path)


def table_top():
    """A green drawing mat in a wooden frame with brass corners."""
    t = Texture(1)
    t.fill(0, 0, 16, 16, WOOD[3], WOOD[3], WOOD[4])
    t.fill(0, 15, 16, 16, WOOD[2])
    t.fill(15, 0, 16, 16, WOOD[2])
    t.fill(1, 1, 15, 15, MAT[1], MAT[1], MAT[2])
    for i in range(1, 15):
        t.dot(i, 1, MAT[0])
        t.dot(1, i, MAT[0])
    for i in range(2, 15):
        for line in (4, 8, 12):
            t.dot(i, line, MAT[3] if i % 2 == 0 else MAT[2])
            t.dot(line, i, MAT[3] if i % 2 == 0 else MAT[2])
    for x, y, color in ((0, 0, 4), (15, 0, 3), (0, 15, 3), (15, 15, 2)):
        t.dot(x, y, BRASS[color])
    t.save("harmonograph/top")


def table_side():
    """The top 3 rows are the edge of the table top. The rest is the bottom of the table top."""
    t = Texture(2)
    t.fill(0, 0, 16, 16, WOOD[1], WOOD[2])
    t.fill(0, 0, 16, 1, WOOD[4])
    t.fill(0, 1, 16, 2, BRASS[2], BRASS[2], BRASS[3])
    t.fill(0, 2, 16, 3, WOOD[1])
    for x in (0, 15):
        t.dot(x, 0, BRASS[4])
        t.dot(x, 1, BRASS[3])
        t.dot(x, 2, BRASS[1])
    t.save("harmonograph/side")


def disc():
    """A brass disc with a slot for the pin. The bottom right corner is the side of the disc."""
    t = Texture(3)
    t.fill(0, 0, 16, 16, BRASS[2], BRASS[2], BRASS[3])
    for i in range(2, 14):
        t.dot(i, 2, BRASS[4])
        t.dot(2, i, BRASS[4])
        t.dot(i, 13, BRASS[1])
        t.dot(13, i, BRASS[1])
    t.fill(7, 7, 9, 14, METAL[0])
    t.fill(6, 6, 10, 7, BRASS[1])
    t.fill(0, 14, 16, 15, BRASS[3])
    t.fill(0, 15, 16, 16, BRASS[1])
    t.save("drawing_arm/disc")


def metal():
    t = Texture(4)
    for y in range(16):
        for x in range(16):
            t.dot(x, y, METAL[(4, 3, 2, 1)[x % 4]])
    t.save("drawing_arm/metal")


def paper():
    t = Texture(5)
    t.fill(0, 0, 16, 16, PAPER[2], PAPER[2], PAPER[3], PAPER[1])
    t.save("drawing/paper")


def white():
    """Gets the colour of the ink."""
    t = Texture(6)
    for y in range(16):
        for x in range(16):
            t.dot(x, y, ("#ffffff", "#ececec", "#dcdcdc", "#cccccc")[x % 4])
    t.save("harmonograph/ink")


def frame(name, seed, colors):
    """The bars around a drawing. FrameShape.java says what each row is for. The top half is for the bars in the light."""
    t = Texture(seed)
    for top, rows in ((0, (4, 3, 2, 1, 0)), (8, (2, 2, 1, 0, 3))):
        for row, color in enumerate(rows):
            # A few spots are a bit darker, or it would look like plastic.
            t.fill(0, top + row, 16, top + row + 1, *[colors[color]] * 4, colors[max(0, color - 1)])
    t.save(name, "entity/frame")


# Models

SIDES = ("north", "east", "south", "west")


def box(start, end, faces, turn=None, shade=None):
    """faces: the texture and optionally the uv for "up", "down" and "side", or for one of the four sides."""
    element = {"from": list(start), "to": list(end), "faces": {}}
    for face in SIDES + ("up", "down"):
        value = faces.get(face, faces.get("side") if face in SIDES else None)
        if value is None:
            continue
        texture, *uv = value
        element["faces"][face] = {"uv": uv, "texture": "#" + texture} if uv else {"texture": "#" + texture}
    if turn:
        element["rotation"] = {"origin": [8, 8, 8], "axis": "y", "angle": turn}
    if shade is not None:
        element["shade"] = shade
    return element


def moved(elements, x, z):
    """The same elements somewhere else, for the item models. Those have no renderer that moves things."""
    result = []
    for element in elements:
        element = json.loads(json.dumps(element))
        for corner in ("from", "to"):
            element[corner][0] = round(element[corner][0] + x, 3)
            element[corner][2] = round(element[corner][2] + z, 3)
        result.append(element)
    return result


TEXTURES = {
    "top": "create_harmonograph:block/harmonograph/top",
    "side": "create_harmonograph:block/harmonograph/side",
    "ink": "create_harmonograph:block/harmonograph/ink",
    "disc": "create_harmonograph:block/drawing_arm/disc",
    "metal": "create_harmonograph:block/drawing_arm/metal",
    "casing": "create:block/andesite_casing",
    "gearbox": "create:block/gearbox",
    "axis": "create:block/axis",
    "axis_top": "create:block/axis_top",
}


def used_textures(elements):
    names = sorted({face["texture"][1:] for element in elements for face in element["faces"].values()})
    return {name: TEXTURES[name] for name in names}


def model(name, elements, particle="casing", **extra):
    write(f"models/{name}", {"parent": "block/block", **extra,
                             "textures": {"particle": TEXTURES[particle], **used_textures(elements)},
                             "elements": elements})


def write(name, content, folder="all"):
    path = Path(ASSETS.format(folder)) / f"{name}.json"
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(content, indent="\t") + "\n")


table = [
    box((1, 0, 1), (15, 10, 15), {"side": ("casing", 1, 6, 15, 16), "down": ("casing", 1, 1, 15, 15)}),
    box((0, 10, 0), (16, 13, 16), {"side": ("side", 0, 0, 16, 3), "up": ("top", 0, 0, 16, 16),
                                   "down": ("side", 0, 3, 16, 16)}),
]

# These three stand in the corner of the block. The renderer moves them to where they should be.
pen = [
    box((-0.25, 13.1, -0.25), (0.25, 14.2, 0.25), {"side": ("metal", 3, 0, 3.5, 1), "down": ("metal", 3, 0, 3.5, 0.5)}),
    box((-0.75, 14.2, -0.75), (0.75, 16.4, 0.75), {"side": ("disc", 4, 4, 6, 6), "down": ("disc", 4, 4, 6, 6)}),
    box((-0.75, 18.4, -0.75), (0.75, 19, 0.75), {"side": ("disc", 0, 14, 2, 15), "up": ("disc", 4, 4, 6, 6),
                                                 "down": ("disc", 4, 4, 6, 6)}),
    box((-0.45, 16.4, -0.45), (0.45, 18.4, 0.45), {"side": ("metal", 1, 0, 2, 2)}),
]
pen_ink = [box((-0.65, 16.4, -0.65), (0.65, 18.4, 0.65), {"side": ("ink", 0, 0, 4, 4)})]
pin = [box((-0.6, 11.5, -0.6), (0.6, 16, 0.6), {"side": ("metal", 0, 0, 4, 8), "up": ("metal", 0, 0, 1, 1)})]

# An iron ingot that someone put on top of the pin. Two boxes make it look round, and one of them is a bit lower.
weight = [
    box((-2, 16, -1.3), (2, 18, 1.3), {"side": ("metal", 1, 0, 4, 2), "up": ("metal", 1, 0, 2, 1),
                                       "down": ("metal", 3, 0, 4, 1)}),
    box((-1.3, 16.02, -2), (1.3, 17.98, 2), {"side": ("metal", 1, 0, 4, 2), "up": ("metal", 1, 0, 2, 1),
                                             "down": ("metal", 3, 0, 4, 1)}),
    box((-0.6, 18, -0.6), (0.6, 18.6, 0.6), {"side": ("disc", 0, 14, 2, 15), "up": ("disc", 4, 4, 6, 6)}),
]

# One block long, so that the renderer can stretch it to the length it needs.
ROD_BOTTOM, ROD_TOP = 14.6, 15.2
rod = [box((-0.4, ROD_BOTTOM, 0), (0.4, ROD_TOP, 16),
           {"east": ("metal", 1, 0, 2, 1), "west": ("metal", 1, 0, 2, 1), "north": ("metal", 2, 0, 3, 1),
            "south": ("metal", 2, 0, 3, 1), "up": ("metal", 0, 0, 1, 1), "down": ("metal", 3, 0, 4, 1)})]

base = [
    box((1, 0, 1), (15, 2, 15), {"side": ("casing", 1, 14, 15, 16), "up": ("casing", 1, 1, 15, 15),
                                 "down": ("gearbox", 1, 1, 15, 15)}),
    box((2, 2, 2), (14, 8, 14), {"side": ("casing", 2, 5, 14, 11)}),
    box((1, 8, 1), (15, 10, 15), {"side": ("casing", 1, 0, 15, 2), "up": ("casing", 1, 1, 15, 15),
                                  "down": ("casing", 1, 1, 15, 15)}),
    # The plate that says where the Harmonograph is.
    box((5, 3, 1.5), (11, 7, 2), {"side": ("disc", 5, 3, 11, 6), "up": ("disc", 4, 4, 10, 5), "down": ("disc", 4, 4, 10, 5)}),
]

# An octagon out of four boxes. The one with the slot is on top. The others are a bit lower, because they overlap.
HALF = 2.485
plate = []
for number, turn in enumerate((None, None, 45, -45)):
    top = 12 - number * 0.02
    across = number == 1
    start = (2, 10.5, 8 - HALF) if across else (8 - HALF, 10.5, 2)
    end = (14, top, 8 + HALF) if across else (8 + HALF, top, 14)
    uv = (2, 8 - HALF, 14, 8 + HALF) if across else (8 - HALF, 2, 8 + HALF, 14)
    if turn:
        uv = (9.5, 3, 12.5, 12)
    ends = ("disc", 5, 14, 10, 16)
    faces = {"up": ("disc", *uv), "down": ("disc", 3, 3, 6, 12)}
    faces.update({"east": ends, "west": ends} if across else {"north": ends, "south": ends})
    plate.append(box(start, end, faces, turn))
axle = [box((6.5, 10, 6.5), (9.5, 10.5, 9.5), {"side": ("metal", 0, 0, 4, 1)})]

shaft = [box((6, -0.5, 6), (10, 1, 10), {"side": ("axis", 6, 0, 10, 1.5), "down": ("axis_top", 6, 6, 10, 10)})]


def rod_for_item(start, length):
    result = moved(rod, 8, start)
    result[0]["to"][2] = round(start + length, 3)
    return result


if __name__ == "__main__":
    for texture in (table_top, table_side, disc, metal, paper, white):
        texture()
    frame("wood", 7, WOOD)
    frame("brass", 8, BRASS)

    model("block/harmonograph/block", table)
    model("block/harmonograph/pen", pen, "metal")
    model("block/harmonograph/pen_ink", pen_ink, "ink")
    model("block/drawing_arm/block", base + axle)
    model("block/drawing_arm/disc", plate, "disc")
    model("block/drawing_arm/pin", pin, "metal")
    model("block/drawing_arm/weight", weight, "metal")
    model("block/drawing_arm/rod", rod, "metal")
    write("models/block/drawing", {"textures": {"particle": "create_harmonograph:block/drawing/paper"}})

    model("item/harmonograph", table + moved(pen, 8, 8))
    model("item/drawing_arm", base + axle + plate + shaft + moved(pin, 8, 12) + rod_for_item(-3, 16.5),
          display={"gui": {"rotation": [30, 225, 0], "translation": [0, -0.5, 0], "scale": [0.6, 0.6, 0.6]}})
    drawing = {
        "gui_light": "front",
        "textures": {"particle": "create_harmonograph:block/drawing/paper"},
        "display": {
            "ground": {"translation": [0, 2, 0], "scale": [0.5, 0.5, 0.5]},
            "head": {"rotation": [0, 180, 0], "translation": [0, 13, 7]},
            "thirdperson_righthand": {"translation": [0, 3, 1], "scale": [0.55, 0.55, 0.55]},
            "firstperson_righthand": {"rotation": [0, -90, 25], "translation": [1.13, 3.2, 1.13], "scale": [0.68, 0.68, 0.68]},
            "fixed": {"rotation": [0, 180, 0]},
        }}
    # Newer versions find out in "items" that code draws this one, and don't know this parent any more.
    write("models/item/drawing", {"parent": "builtin/entity", **drawing}, "create")
    write("models/item/drawing", drawing, "create-fly")
    write("items/drawing", {"model": {"type": "minecraft:special", "base": "create_harmonograph:item/drawing",
                                      "model": {"type": "create_harmonograph:drawing"}}}, "create-fly")

    write("blockstates/harmonograph", {"variants": {"": {"model": "create_harmonograph:block/harmonograph/block"}}})
    write("blockstates/drawing_arm", {"variants": {
        f"facing={side}": {"model": "create_harmonograph:block/drawing_arm/block", **({"y": 90 * turn} if turn else {})}
        for turn, side in enumerate(SIDES)}})
    write("blockstates/drawing", {"variants": {"": {"model": "create_harmonograph:block/drawing"}}})
