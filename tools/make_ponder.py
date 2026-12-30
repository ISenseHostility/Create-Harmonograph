#!/usr/bin/env python3
"""Generates the schematics for the Ponder scenes. Run from the project root: python3 tools/make_ponder.py

The scenes themselves are in HarmonographScenes.java, which refers to blocks here by position.
"""
import gzip
import struct
from pathlib import Path

OUT = Path("shared/all/resources/assets/create_harmonograph/ponder/harmonograph")
DATA_VERSION = 3955  # Minecraft 1.21.1

TABLE = (2, 2, 2)


def encode(value):
    """A value as its NBT type number and payload."""
    if isinstance(value, int):
        return 3, struct.pack(">i", value)
    if isinstance(value, str):
        raw = value.encode()
        return 8, struct.pack(">H", len(raw)) + raw
    if isinstance(value, list):
        items = [encode(v) for v in value]
        return 9, struct.pack(">bi", items[0][0] if items else 0, len(items)) + b"".join(p for _, p in items)
    out = b""
    for key, v in value.items():
        kind, payload = encode(v)
        out += bytes([kind]) + encode(key)[1] + payload
    return 10, out + b"\0"


class Schematic:
    def __init__(self, width, height, depth):
        self.size, self.palette, self.blocks = [width, height, depth], [], {}
        for x in range(width):
            for z in range(depth):
                self.put(x, 0, z, "minecraft:snow_block" if (x + z) % 2 else "minecraft:white_concrete")

    def put(self, x, y, z, name, nbt=None, /, **properties):
        # Ponder reads schematics as they are, without Minecraft's usual conversion to the running version.
        # Minecraft 26.3 renamed these keys, so both spellings are written and each version finds its own.
        state = {"Name": name, "id": name}
        if properties:
            state["Properties"] = state["properties"] = {k: str(v) for k, v in properties.items()}
        if state not in self.palette:
            self.palette.append(state)
        block = {"pos": [x, y, z], "state": self.palette.index(state)}
        if nbt:
            block["nbt"] = nbt
        self.blocks[x, y, z] = block

    def machine(self):
        """A table with an arm at both sides. Each arm has its own shaft, which comes from the back."""
        x, y, z = TABLE
        self.put(x, y - 1, z, "create:andesite_casing")
        self.put(x, y, z, "create_harmonograph:harmonograph", {"id": "create_harmonograph:harmonograph"})
        for side, facing in ((-1, "east"), (1, "west")):
            self.put(x + side, y, z, "create_harmonograph:drawing_arm",
                     {"id": "create_harmonograph:drawing_arm", "ScrollValue": 16}, facing=facing)
            self.put(x + side, y - 1, z, "create:gearbox", axis="x")
            for behind in (1, 2):
                self.put(x + side, y - 1, z + behind, "create:shaft", axis="z")

    def save(self, name):
        root = {"DataVersion": DATA_VERSION, "size": self.size, "palette": self.palette,
                "blocks": list(self.blocks.values()), "entities": []}
        OUT.mkdir(parents=True, exist_ok=True)
        # mtime=0 keeps the file identical from one run to the next
        (OUT / name).write_bytes(gzip.compress(b"\x0a\0\0" + encode(root)[1], mtime=0))
        print(name, len(self.blocks), "blocks")


drawing = Schematic(5, 5, 5)
drawing.machine()
for x in (1, 2, 3):
    for y in (2, 3, 4):
        drawing.put(x, y, 4, "minecraft:spruce_planks")
# The same line that the machine draws in this scene.
line = {"turns_a": -4, "turns_b": 3, "reach_a": 16, "reach_b": 16, "color": "blue", "steps": 256}
drawing.put(2, 3, 3, "create_harmonograph:drawing",
            {"id": "create_harmonograph:drawing", "ScrollValue": 1, "Drawing": [line]}, facing="north")
drawing.save("drawing.nbt")

patterns = Schematic(5, 4, 5)
patterns.machine()
patterns.save("patterns.nbt")

automation = Schematic(5, 4, 5)
automation.machine()
# Behind the table: a barrel with paper and dye, and a hopper that puts them on the table.
automation.put(2, 1, 3, "create:andesite_casing")
automation.put(2, 2, 3, "minecraft:hopper", {"id": "minecraft:hopper"}, enabled="true", facing="north")
automation.put(2, 3, 3, "minecraft:barrel", {"id": "minecraft:barrel"}, facing="up", open="false")
# In front of it: a funnel that takes the drawings, and a depot where they end up.
automation.put(2, 2, 1, "create:andesite_funnel", {"id": "create:funnel"}, facing="north", extracting="true",
               powered="false", waterlogged="false")
automation.put(2, 1, 1, "create:depot", {"id": "create:depot"})
automation.save("automation.nbt")
