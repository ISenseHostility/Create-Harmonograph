#!/usr/bin/env python3
"""Tests the finished jars on real servers, together with the newest Create that they allow.

Run "gradlew build" first, and then this from the project root:

    python3 tools/test_jars.py --accept-eula
    python3 tools/test_jars.py --accept-eula --only fabric-26.3 --only neoforge-1.20.1

Everything it downloads and makes is in build/test_jars. The names of the servers are the folders in "versions", and
neoforge-1.20.1 for the Forge jar on NeoForge. --accept-eula says that you agree to https://aka.ms/MinecraftEULA.

Every server starts three times, with the same world:
  1. with the last release (its commit is in releases.json), which builds tables, arms and drawings
  2. with the new jar, which has to keep all of that, and then draws lines of its own
  3. with the new jar again, which has to go on with the line that was half finished
"""
import argparse
import concurrent.futures
import hashlib
import json
import os
import re
import shutil
import subprocess
import sys
import threading
import time
import urllib.parse
import urllib.request
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
WORK = ROOT / "build" / "test_jars"
MOD = "create_harmonograph"
# The Forge jar is also for NeoForge, which was still almost the same as Forge back then.
NEOFORGE_1_20_1 = "47.1.106"
START_SECONDS = 600
WAIT_SECONDS = 240


class Failed(Exception):
    pass


# --- Files ---

downloads = threading.Lock()


def fetch(url):
    for attempt in range(4):
        try:
            request = urllib.request.Request(url, headers={"User-Agent": "test_jars.py"})
            with urllib.request.urlopen(request, timeout=120) as answer:
                return answer.read()
        except OSError as error:
            if attempt == 3:
                raise Failed(f"Could not download {url}: {error}") from error
            time.sleep(20 * (attempt + 1))


def download(url, sha512=None):
    """Remembers what it has already. One at a time, because the servers of others aren't ours to flood."""
    name = hashlib.sha1(url.encode()).hexdigest()[:10] + "-" + urllib.parse.unquote(url.rsplit("/", 1)[1])
    file = WORK / "downloads" / name
    with downloads:
        if not file.exists():
            data = fetch(url)
            if sha512 and hashlib.sha512(data).hexdigest() != sha512:
                raise Failed(f"{url} is damaged")
            file.parent.mkdir(parents=True, exist_ok=True)
            part = file.with_name(name + ".part")
            part.write_bytes(data)
            part.rename(file)
    return file


def properties(file):
    pairs = (line.split("=", 1) for line in file.read_text().splitlines() if "=" in line and line[0] != "#")
    return {key.strip(): value.strip() for key, value in pairs}


def numbers(version):
    """6.0.8.1+build.1744-mc1.20.1, mc1.20.1-6.0.8 and 26.3-6.0.9-3 all have the version of Create in them."""
    found = re.search(r"(?:^|-)(6\.\d+\.\d+)", version)
    return tuple(int(n) for n in found[1].split(".")) if found else None


def newest(project, loader, minecraft, allowed=None):
    """The newest version on Modrinth. Players get the same one from their launcher."""
    query = urllib.parse.urlencode({"loaders": json.dumps([loader]), "game_versions": json.dumps([minecraft])})
    versions = json.loads(fetch(f"https://api.modrinth.com/v2/project/{project}/version?{query}"))
    versions = [v for v in versions if minecraft in v["game_versions"] and (allowed is None or allowed(v))]
    if not versions:
        raise Failed(f"There is no {project} for {loader} {minecraft}")
    version = max(versions, key=lambda v: v["date_published"])
    file = next((f for f in version["files"] if f["primary"]), version["files"][0])
    return version["version_number"], download(file["url"], file["hashes"]["sha512"])


def in_range(create_range):
    """Both ways of writing it start with the lowest version, and only some have a highest one."""
    limits = [tuple(int(n) for n in v.split(".")) for v in re.findall(r"\d+\.\d+\.\d+", create_range)]

    def check(version):
        create = numbers(version["version_number"])
        return create is not None and create >= limits[0] and (len(limits) < 2 or create < limits[1])

    return check


def java(version):
    for folder in sorted(Path("/usr/lib/jvm").glob("*")) + [Path(os.environ.get("JAVA_HOME", "/none"))]:
        release = folder / "release"
        if release.exists() and re.search(rf'JAVA_VERSION="{version}[."]', release.read_text()):
            return str(folder / "bin" / "java")
    raise Failed(f"Java {version} is not in /usr/lib/jvm")


def finished_jar(root, folder):
    version = properties(root / "gradle.properties")["mod_version"]
    jars = [jar for jar in (root / "versions" / folder / "build" / "libs").glob(f"create-harmonograph-{version}+*.jar")
            if "-sources" not in jar.name and "-dev" not in jar.name]
    if len(jars) != 1:
        raise Failed(f"Expected one jar of {version} for {folder}, but found {len(jars)}. Run gradlew build first")
    return jars[0]


def last_release():
    """The commit of the last version that is on CurseForge."""
    releases = json.loads((ROOT / "releases.json").read_text())
    published = {v: r for v, r in releases.items() if r["status"] == "published"}
    if not published:
        raise Failed("releases.json has no published version")
    version = max(published, key=lambda v: tuple(int(n) for n in v.split(".")))
    return version, published[version]["commit"]


def build_last_release(folders):
    """Builds the jars of the last release from its own code, and keeps them for the next time."""
    version, commit = last_release()
    source = WORK / f"release-{version}-{commit}"
    if not source.exists():
        unpacked = source.with_name(source.name + ".part")
        shutil.rmtree(unpacked, ignore_errors=True)
        unpacked.mkdir(parents=True)
        archive = subprocess.run(["git", "archive", commit], cwd=ROOT, check=True, capture_output=True).stdout
        subprocess.run(["tar", "-x"], cwd=unpacked, input=archive, check=True)
        unpacked.rename(source)
    missing = []
    for folder in folders:
        try:
            finished_jar(source, folder)
        except Failed:
            missing.append(folder)
    if missing:
        print(f"Building {version} for {', '.join(missing)}", flush=True)
        log = WORK / "build-last-release.log"
        with log.open("w") as out:
            result = subprocess.run(["./gradlew", "--max-workers=2", "--console=plain",
                                     *(f":{folder}:assemble" for folder in missing)],
                                    cwd=source, stdout=out, stderr=subprocess.STDOUT)
        if result.returncode:
            raise Failed(f"Could not build {version}. See {log}")
    return version, {folder: finished_jar(source, folder) for folder in folders}


# --- What the game prints ---

def parse_snbt(text):
    """Turns the game's own way of writing data into Python's."""
    token = re.compile(r'\s*([{}\[\],:;]|"(?:\\.|[^"\\])*"|\'(?:\\.|[^\'\\])*\'|[^\s{}\[\],:;"\']+)')
    tokens, at = [], 0
    while at < len(text.rstrip()):
        match = token.match(text, at)
        if not match:
            raise Failed(f"Can't read {text!r}")
        tokens.append(match[1])
        at = match.end()

    def plain(word):
        if word[0] in "\"'":
            return re.sub(r"\\(.)", r"\1", word[1:-1])
        number = re.fullmatch(r"(-?(?:\d+\.?\d*|\.\d+)(?:[eE][-+]?\d+)?)[bBsSlLfFdD]?", word)
        return float(number[1]) if number else {"true": 1.0, "false": 0.0}.get(word, word)

    def value():
        word = tokens.pop(0)
        if word == "{":
            result = {}
            while tokens[0] != "}":
                key = plain(tokens.pop(0))
                tokens.pop(0)
                result[key if isinstance(key, str) else str(key)] = value()
                if tokens[0] == ",":
                    tokens.pop(0)
            tokens.pop(0)
            return result
        if word == "[":
            if len(tokens) > 1 and tokens[1] == ";":
                del tokens[:2]
            result = []
            while tokens[0] != "]":
                result.append(value())
                if tokens[0] == ",":
                    tokens.pop(0)
            tokens.pop(0)
            return result
        return plain(word)

    return value()


# --- Servers ---

class Server:
    """One run of a server. Everything goes through its console."""

    def __init__(self, folder, command, log):
        self.lines, self.log = [], log
        self.changed = threading.Condition()
        self.process = subprocess.Popen(command, cwd=folder, stdin=subprocess.PIPE, stdout=subprocess.PIPE,
                                        stderr=subprocess.STDOUT, text=True, errors="replace")
        self.reader = threading.Thread(target=self.read, daemon=True)
        self.reader.start()

    def read(self):
        with self.log.open("w") as out:
            for line in self.process.stdout:
                out.write(line)
                out.flush()
                with self.changed:
                    self.lines.append(line.rstrip("\n"))
                    self.changed.notify_all()

    def wait_for(self, pattern, start=0, seconds=60):
        """The first line that has the pattern in it."""
        pattern = re.compile(pattern)
        end = time.monotonic() + seconds
        with self.changed:
            while True:
                for line in self.lines[start:]:
                    match = pattern.search(line)
                    if match:
                        return match
                start = len(self.lines)
                if self.process.poll() is not None and not self.reader.is_alive():
                    raise Failed(f"The server stopped while waiting for {pattern.pattern!r}. See {self.log}")
                if time.monotonic() > end:
                    raise Failed(f"Nothing printed {pattern.pattern!r} in {seconds} seconds. See {self.log}")
                self.changed.wait(1)

    def send(self, command):
        self.process.stdin.write(command + "\n")
        self.process.stdin.flush()

    def ask(self, command, pattern):
        start = len(self.lines)
        self.send(command)
        return self.wait_for(pattern, start)

    def data(self, pos, path=""):
        """What a block has saved, or None if there is nothing like that."""
        x, y, z = pos
        answer = self.ask(f"data get block {x} {y} {z} {path}".rstrip(),
                          rf"{x}, {y}, {z} has the following block data: (.*)|Found no elements matching|"
                          r"The target block is not a block entity")
        return parse_snbt(answer[1]) if answer[1] else None

    def matches(self, condition):
        """Whether "execute if" says yes."""
        return "passed" in self.ask(f"execute if {condition}", r"Test passed|Test failed")[0]

    def until(self, what, check, seconds=WAIT_SECONDS):
        """Machines take as long as they take, so this doesn't count ticks."""
        end = time.monotonic() + seconds
        while time.monotonic() < end:
            if check():
                return
            time.sleep(0.5)
        raise Failed(f"Waited {seconds} seconds until {what}. See {self.log}")

    def stop(self):
        self.send("stop")
        try:
            self.process.wait(180)
        except subprocess.TimeoutExpired as error:
            raise Failed(f"The server doesn't stop. See {self.log}") from error
        self.reader.join(10)

    def kill(self):
        if self.process.poll() is None:
            self.process.kill()
            self.process.wait()


class Combination:
    """One mod loader with one version of Minecraft."""

    def __init__(self, name):
        self.name = name
        self.folder = "forge-1.20.1" if name == "neoforge-1.20.1" else name
        self.settings = properties(ROOT / "versions" / self.folder / "gradle.properties")
        self.loader = name.split("-")[0]
        self.minecraft = self.settings["minecraft_version"]
        self.java = java(self.settings["java_version"])
        self.home = WORK / "servers" / name
        self.command = None

    def install(self):
        """A clean server with Create, but without this mod."""
        shutil.rmtree(self.home, ignore_errors=True)
        mods = self.home / "mods"
        mods.mkdir(parents=True)
        loader = "forge" if self.name == "neoforge-1.20.1" else self.loader
        create = {"fabric": "create-fabric" if self.minecraft == "1.20.1" else "create-fly"}.get(self.loader, "create")
        found = [(create, *newest(create, loader, self.minecraft, in_range(self.settings["create_range"])))]
        if self.loader == "fabric":
            found.append(("fabric-api", *newest("fabric-api", "fabric", self.minecraft)))
        for _, _, file in found:
            shutil.copy(file, mods / file.name)

        memory = ["-Xms512M", "-Xmx2G"]
        if self.loader == "fabric":
            loader_version = self.settings["fabric_loader_version"]
            installer = json.loads(fetch("https://meta.fabricmc.net/v2/versions/installer"))[0]["version"]
            jar = download(f"https://meta.fabricmc.net/v2/versions/loader/{self.minecraft}/{loader_version}/{installer}"
                           "/server/jar")
            shutil.copy(jar, self.home / "server.jar")
            self.keep_downloads("libraries", "versions", ".fabric")
            self.command = [self.java, *memory, "-jar", "server.jar", "nogui"]
        else:
            if self.name == "neoforge-1.20.1":
                loader_version = f"{self.minecraft}-{NEOFORGE_1_20_1}"
                url = f"https://maven.neoforged.net/releases/net/neoforged/forge/{loader_version}/forge-"
            elif self.loader == "forge":
                loader_version = f"{self.minecraft}-{self.settings['forge_version']}"
                url = f"https://maven.minecraftforge.net/net/minecraftforge/forge/{loader_version}/forge-"
            else:
                loader_version = self.settings["neo_version"]
                url = f"https://maven.neoforged.net/releases/net/neoforged/neoforge/{loader_version}/neoforge-"
            installer = download(f"{url}{loader_version}-installer.jar")
            self.keep_downloads("libraries")
            pattern = f"libraries/net/*/*/{loader_version}/unix_args.txt"
            if not list(self.home.glob(pattern)):
                self.install_with(installer)
            arguments = next(self.home.glob(pattern))
            self.command = [self.java, *memory, f"@{arguments.relative_to(self.home)}", "nogui"]
        (self.home / "eula.txt").write_text("eula=true\n")
        (self.home / "server.properties").write_text("\n".join([
            "level-type=minecraft\\:flat", "generate-structures=false", "spawn-monsters=false", "spawn-animals=false",
            "spawn-npcs=false", "online-mode=false", "view-distance=4", "simulation-distance=4", "max-tick-time=-1",
            "server-ip=127.0.0.1", f"server-port={25600 + sum(map(ord, self.name)) % 300}",
            # Newer versions stop the world if nobody is there.
            "pause-when-empty-seconds=-1", ""]))
        return ", ".join(f"{project} {version}" for project, version, _ in found) + f", {self.loader} {loader_version}"

    def keep_downloads(self, *folders):
        """What the game downloads for itself stays the same, so it doesn't have to do that in every run."""
        for folder in folders:
            kept = WORK / "loaders" / self.name / folder
            kept.mkdir(parents=True, exist_ok=True)
            (self.home / folder).symlink_to(kept, target_is_directory=True)

    def install_with(self, installer):
        for attempt in range(4):
            result = subprocess.run([self.java, "-jar", str(installer), "--installServer"], cwd=self.home, text=True,
                                    stdout=subprocess.PIPE, stderr=subprocess.STDOUT)
            if result.returncode == 0:
                return
            time.sleep(30 * (attempt + 1))
        (self.home / "install.log").write_text(result.stdout)
        raise Failed(f"Could not install the server. See {self.home / 'install.log'}")

    def start(self, jar, run):
        for old in (self.home / "mods").glob("create-harmonograph-*.jar"):
            old.unlink()
        shutil.copy(jar, self.home / "mods" / jar.name)
        server = Server(self.home, self.command, self.home / f"run-{run}.log")
        try:
            server.wait_for(r"Done \([\d.,]+s\)!", seconds=START_SECONDS)
        except Failed:
            server.kill()
            raise
        return server


def check_log(server):
    """Every warning and error that has something to do with this mod."""
    bad, level = [], ""
    for line in server.lines:
        found = re.search(r"[/ \[](TRACE|DEBUG|INFO|WARN|ERROR|FATAL)\]", line)
        level = found[1] if found else level
        # Forge lists every mod that is newer than the one that made the world. That is what this tests.
        if re.fullmatch(rf"\s*{MOD} \(version \S+ -> \S+\)\s*", line):
            continue
        if level in ("WARN", "ERROR", "FATAL") and re.search(r"create_?harmonograph", line, re.I):
            bad.append(line)
    if bad:
        raise Failed("The log complains about this mod:\n      " + "\n      ".join(bad[:10]))


# --- The checks ---

Y = 100


def stroke(a, b, reach_a, reach_b, color, steps=None, **more):
    line = {"turns_a": a, "turns_b": b, "reach_a": reach_a, "reach_b": reach_b, "color": color,
            "steps": 64 * max(abs(a), abs(b)) if steps is None else steps, **more}
    return {key: float(value) if isinstance(value, int) else value for key, value in line.items()}


def snbt(lines):
    return "[" + ",".join("{" + ",".join(f'{key}:"{value}"' if isinstance(value, str) else
                                        f"{key}:{value}f" if key.startswith("start") else f"{key}:{int(value)}"
                                        for key, value in line.items()) + "}" for line in lines) + "]"


def set_block(server, pos, block):
    x, y, z = pos
    server.ask(f"setblock {x} {y} {z} {block}", rf"Changed the block at {x}, {y}, {z}")


def build_machine(server, x, west, east, reach_west=16, reach_east=16, weight_west=False):
    """A table with arms at the west and the east, a creative motor below each, and a comparator at the south."""
    table = (x, Y, 0)
    set_block(server, table, f"{MOD}:harmonograph")
    for side, facing, rpm, reach in ((-1, "east", west, reach_west), (1, "west", east, reach_east)):
        set_block(server, (x + side, Y - 1, 0), f"create:creative_motor[facing=up]{{ScrollValue:{rpm}}}")
        # The last release may not know about weights yet.
        weight = ",weighted=true" if weight_west and side == -1 else ""
        set_block(server, (x + side, Y, 0), f"{MOD}:drawing_arm[facing={facing}{weight}]{{ScrollValue:{reach}}}")
    for z in (1, 2):
        set_block(server, (x, Y - 1, z), "minecraft:stone")
    set_block(server, (x, Y, 1), "minecraft:comparator[facing=north]")
    set_block(server, (x, Y, 2), "minecraft:redstone_wire")
    return table


def fill(server, table, ink, paper=False):
    x, y, z = table
    server.ask(f"data merge block {x} {y} {z} {{{'Sheet:[],' if paper else ''}Ink:\"{ink}\"}}",
               r"Modified block data|Nothing changed")


def is_done(server, table):
    return server.data(table, "Ink") is None and server.data(table, "Line") is None


def signal(server, table, power):
    return server.matches(f"block {table[0]} {Y} 2 minecraft:redstone_wire[power={power}]")


def expect(actual, expected, what):
    if actual != expected:
        raise Failed(f"Expected {what} to be\n      {expected}, but it is\n      {actual}")


COLORS = ["white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray", "light_gray", "cyan", "purple",
          "blue", "brown", "green", "red", "black"]
FACINGS = {"north": (0, 0, 1), "south": (0, 0, -1), "west": (1, 0, 0), "east": (-1, 0, 0), "up": (0, -1, 0),
           "down": (0, 1, 0)}


def build_old_world(server):
    """Everything players can have from an older version. Returns what each block has to remember."""
    kept = {}
    # Drawings on all sides, in all sizes and colors, with whole, unfinished and bent lines.
    for size in range(1, 9):
        facing = list(FACINGS)[size % 6]
        pos = (20 * size, Y, 40)
        behind = tuple(a + b for a, b in zip(pos, FACINGS[facing]))
        lines = [stroke(size + 1, -size - 4, 17 - size, 2 * size, COLORS[2 * size - 2]),
                 stroke(-3, size, size, 16, COLORS[2 * size - 1], 11 * size, start_a=45.5, start_b=270.25)]
        set_block(server, behind, "minecraft:stone")
        set_block(server, pos, f"{MOD}:drawing[facing={facing}]{{ScrollValue:{size},Drawing:{snbt(lines)}}}")
        kept[pos] = {"ScrollValue": float(size), "Drawing": lines}
    # A table with a drawing and unused ink, but nothing that turns.
    table = build_machine(server, 60, 0, 0, 3, 11)
    lines = [stroke(1, -2, 16, 5, "lime"), stroke(5, 3, 9, 16, "black", 77)]
    x, y, z = table
    server.ask(f'data merge block {x} {y} {z} {{Sheet:{snbt(lines)},Ink:"pink"}}', "Modified block data")
    kept[table] = {"Sheet": lines, "Ink": "pink"}
    kept[59, Y, 0] = {"ScrollValue": 3.0}
    kept[61, Y, 0] = {"ScrollValue": 11.0}
    # And one that is halfway a line, and has to finish it with the new version.
    slow = build_machine(server, 80, 16, -32, 7, 12)
    fill(server, slow, "purple", paper=True)
    server.until("the old table draws", lambda: (server.data(slow, "Progress") or 0) > 10)
    for pos, saved in kept.items():
        check_kept(server, pos, saved)
    return kept, slow


def check_kept(server, pos, saved):
    data = server.data(pos)
    if data is None:
        raise Failed(f"The block at {pos} is gone")
    for key, value in saved.items():
        expect(data.get(key), value, f"{key} of the block at {pos}")


def find(data, name):
    """Everything with this name, however deep. Newer versions save items in another way."""
    if isinstance(data, list):
        return [found for part in data for found in find(part, name)]
    if isinstance(data, dict):
        return [part for key, part in data.items() if key == name] + find(list(data.values()), name)
    return []


def check_hoppers(server):
    """One hopper with everything above the table, and one for the drawings below it."""
    x, y, z = table = build_machine(server, 120, 128, -256)
    items = ",".join(f'{{Slot:{slot}b,id:"minecraft:{item}",Count:{count}b,count:{count}}}'
                     for slot, (item, count) in enumerate([("paper", 2), ("red_dye", 1), ("blue_dye", 1)]))
    set_block(server, (x, y - 1, z), "minecraft:hopper")
    set_block(server, (x, y + 1, z), f"minecraft:hopper{{Items:[{items}]}}")

    def drawings():
        saved = server.data((x, y - 1, z), "Items")
        return find(saved, "Drawing") + find(saved, f"{MOD}:drawing")

    server.until("the hopper has two drawings", lambda: len(drawings()) == 2)
    expect(drawings(), [[stroke(-2, 1, 16, 16, color)] for color in ("red", "blue")], "the drawings in the hopper")
    expect(server.data((x, y + 1, z), "Items") or [], [], "what is left in the other hopper")
    expect(server.data(table, "Sheet"), None, "the sheet on the table")


def check_display_link(server, minecraft):
    """A Display Link at the north of a table, which writes on a sign."""
    x, y, z = table = build_machine(server, 140, 128, -256)
    link, sign = (x, y, z - 1), (x, y, z - 2)
    set_block(server, (x, y - 1, z - 2), "minecraft:stone")
    set_block(server, sign, "minecraft:oak_sign")
    offset = "{X:0,Y:0,Z:-1}" if minecraft == "1.20.1" else "[I;0,0,-1]"

    def show(source):
        return f'{{TargetOffset:{offset},Source:{{Id:"{MOD}:{source}"}}}}'

    def says(text):
        return lambda: text in str(server.data(sign, "front_text"))

    set_block(server, link, f"create:display_link[facing=north]{show('progress')}")
    server.until("the sign says 0%", says("0%"))
    fill(server, table, "red", paper=True)
    server.until("the sign says 100%", says("100%"))
    for source, text in (("speed_ratio", "2 : -1"), ("pattern", "3 points")):
        server.ask(f"data merge block {link[0]} {link[1]} {link[2]} {show(source)}", "Modified block data")
        server.until(f"the sign says {text}", says(text))


def check_contraption(server):
    """A bearing that turns a block with a drawing on it, without super glue. The drawing has to go along."""
    x, y, z = 160, Y, 0
    wall, picture, motor = (x, y + 1, z), (x, y + 1, z - 1), (x, y - 1, z)
    lines = [stroke(3, -4, 16, 9, "cyan")]
    near = f"x={x},y={y},z={z},distance=..5"
    set_block(server, (x, y, z), "create:mechanical_bearing[facing=up]")
    set_block(server, wall, "minecraft:stone")
    set_block(server, picture, f'{MOD}:drawing[facing=north]{{ScrollValue:2,Frame:"wood",Drawing:{snbt(lines)}}}')
    set_block(server, motor, "create:creative_motor[facing=up]{ScrollValue:32}")

    def at(pos, block):
        return server.matches(f"block {pos[0]} {pos[1]} {pos[2]} {block}")

    def dropped():
        return server.matches(f"entity @e[type=minecraft:item,{near}]")

    server.until("the bearing turns", lambda: at(wall, "minecraft:air"))
    if not at(picture, "minecraft:air") or dropped():
        raise Failed("The contraption left the drawing behind")
    server.ask(f"setblock {motor[0]} {motor[1]} {motor[2]} minecraft:air", "Changed the block")
    server.until("the bearing stops", lambda: at(wall, "minecraft:stone"))
    found = [data for dx, dz in ((0, -1), (1, 0), (0, 1), (-1, 0)) if (data := server.data((x + dx, y + 1, z + dz)))]
    if len(found) != 1 or dropped():
        raise Failed(f"Expected the drawing at one side of the block, but found {len(found)}")
    for key, value in {"ScrollValue": 2.0, "Frame": "wood", "Drawing": lines}.items():
        expect(found[0].get(key), value, f"{key} of the drawing that turned")


def check_old_arms(server):
    """Nobody put a weight on the arms of an older world, and they have to be able to get one."""
    for x in (59, 61, 79, 81):
        if not server.matches(f"block {x} {Y} 0 {MOD}:drawing_arm[weighted=false]"):
            raise Failed(f"The old arm at {x} {Y} 0 is not an arm without a weight")


FIRST = stroke(-2, 1, 12, 7, "red")
SECOND = stroke(-2, 1, 12, 7, "blue")


def run(combination, old_jar, new_jar, report):
    report("has " + combination.install())
    server = None
    try:
        server = combination.start(old_jar, "1-last-release")
        server.ask("forceload add 0 -16 175 47", r"(?i)force.?load")
        kept, old_slow = build_old_world(server)
        server.stop()
        report("made a world with the last release")

        server = combination.start(new_jar, "2-new")
        for pos, saved in kept.items():
            check_kept(server, pos, saved)
        check_old_arms(server)
        report("kept the tables, arms and drawings of the last release")

        # Drawings only glow after someone used glow ink. That has to survive the restart too.
        pictures = [pos for pos, saved in kept.items() if "Drawing" in saved]
        for x, y, z in pictures:
            expect(server.data((x, y, z), "Glowing"), None, f"Glowing of the old drawing at {(x, y, z)}")
        for x, y, z in pictures[::2]:
            server.ask(f"data merge block {x} {y} {z} {{Glowing:1b}}", r"Modified block data")
            kept[x, y, z]["Glowing"] = 1.0
        # The same goes for frames.
        for number, (x, y, z) in enumerate(pictures):
            expect(server.data((x, y, z), "Frame"), None, f"Frame of the old drawing at {(x, y, z)}")
            if number % 3:
                frame = ("wood", "brass")[number % 3 - 1]
                server.ask(f'data merge block {x} {y} {z} {{Frame:"{frame}"}}', r"Modified block data")
                kept[x, y, z]["Frame"] = frame
        for pos, saved in kept.items():
            check_kept(server, pos, saved)
        report("made drawings glow and gave them frames")

        check_contraption(server)
        report("took a drawing along on a contraption")

        check_display_link(server, combination.minecraft)
        report("told a Display Link the progress, the speed ratio and the pattern")

        check_hoppers(server)
        report("made drawings with only hoppers around it")

        table = build_machine(server, 5, 128, -256, 7, 12)
        slow = build_machine(server, 100, 16, -32, 7, 12)
        weighted = build_machine(server, 40, 64, -128, 7, 12, weight_west=True)
        fill(server, weighted, "green", paper=True)
        fill(server, slow, "red", paper=True)
        fill(server, table, "red", paper=True)
        server.until("the line closes", lambda: is_done(server, table))
        expect(server.data(table, "Sheet"), [FIRST], "the drawing")
        server.until("the comparator gives 15", lambda: signal(server, table, 15), 30)
        report("drew the right line, stopped by itself and gave 15")

        fill(server, table, "blue")
        server.until("the second line closes", lambda: is_done(server, table))
        expect(server.data(table, "Sheet"), [FIRST, SECOND], "the drawing with a second line")
        report("added a second line and kept the first one")

        if is_done(server, slow):
            raise Failed("The slow table was done before the restart, so that can't be tested")
        server.until("the slow table is on its way", lambda: (server.data(slow, "Progress") or 0) > 5)
        server.until("the table with a weight is on its way", lambda: (server.data(weighted, "Progress") or 0) > 5)
        if is_done(server, weighted):
            raise Failed("The table with a weight was done before the restart, so that can't be tested")
        server.stop()
        check_log(server)

        server = combination.start(new_jar, "3-restart")
        for pos, saved in kept.items():
            check_kept(server, pos, saved)
        for unfinished, color in ((slow, "red"), (old_slow, "purple")):
            server.until("the unfinished line closes", lambda: is_done(server, unfinished))
            expect(server.data(unfinished, "Sheet"), [stroke(-2, 1, 12, 7, color)], "the drawing after a restart")
        report("went on with unfinished lines after a restart")
        server.until("the line with a weight is done", lambda: is_done(server, weighted))
        expect(server.data(weighted, "Sheet"), [stroke(-2, 1, 12, 7, "green", 1024, weight_b=1)],
               "the drawing with a weight after a restart")
        server.until("the comparator gives 15", lambda: signal(server, weighted, 15), 30)
        report("drew a line that spirals inwards, also after a restart")
        server.stop()
        check_log(server)
        report("has nothing to complain about in its log")
    finally:
        if server:
            server.kill()


def main():
    folders = sorted(folder.name for folder in (ROOT / "versions").iterdir() if folder.is_dir())
    names = folders + ["neoforge-1.20.1"]
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--accept-eula", action="store_true", help="you agree to the Minecraft EULA")
    parser.add_argument("--only", action="append", choices=names, help="test only this one; can be used more than once")
    parser.add_argument("--jobs", type=int, default=3, help="how many servers run at the same time (3)")
    options = parser.parse_args()
    if not options.accept_eula:
        sys.exit("Servers only run with --accept-eula. Read https://aka.ms/MinecraftEULA first.")

    WORK.mkdir(parents=True, exist_ok=True)
    chosen = [Combination(name) for name in options.only or names]
    try:
        version, old_jars = build_last_release(sorted({c.folder for c in chosen}))
        new_jars = {c.folder: finished_jar(ROOT, c.folder) for c in chosen}
    except Failed as error:
        sys.exit(f"FAILED {error}")
    print(f"Last release: {version}. New: {', '.join(sorted(jar.name for jar in new_jars.values()))}", flush=True)

    def test(combination):
        def report(what):
            print(f"ok     {combination.name} {what}", flush=True)

        try:
            run(combination, old_jars[combination.folder], new_jars[combination.folder], report)
            return True
        except Exception as error:  # One broken server shouldn't hide what the others find.
            print(f"FAILED {combination.name}: {error or type(error).__name__}", flush=True)
            return False

    with concurrent.futures.ThreadPoolExecutor(options.jobs) as pool:
        results = list(pool.map(test, chosen))
    print(f"{sum(results)} of {len(results)} servers passed", flush=True)
    sys.exit(0 if all(results) else 1)


if __name__ == "__main__":
    main()
