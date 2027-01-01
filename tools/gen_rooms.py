#!/usr/bin/env python3
"""The ready-made rooms of the Room Planner.

Writes ``common/src/main/resources/data/nerodecor/nerodecor/rooms/<id>.json`` from the drawings in this file, and checks
every room: known blocks and states, size, joined pieces, support, head room, light and a way to walk to every piece.
Edit the drawings here, never the JSON.

    python3 tools/gen_rooms.py           # write
    python3 tools/gen_rooms.py --check   # fail when a file is out of date or a room breaks a rule

Standard library only.

A drawing is a list of layers from the floor up, rows from north to south, characters from west to east, and ``.`` for
nothing. Only the first half of a two-block piece is drawn (the foot of a bed, the lower half of a door, shower or
wardrobe); its other cell stays ``.``. Joined states (corners, table legs, curtains, window frames) are worked out here,
by the rules of the blocks themselves.
"""
from __future__ import annotations

import json
import re
import sys
from collections import deque
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
RES = ROOT / "common" / "src" / "main" / "resources"
STATES = RES / "assets" / "nerodecor" / "blockstates"
OUT = RES / "data" / "nerodecor" / "nerodecor" / "rooms"
MAX_SIDE, MAX_HEIGHT, MAX_BLOCKS = 32, 16, 1024
DARKEST = 8

STEP = {"north": (0, 0, -1), "east": (1, 0, 0), "south": (0, 0, 1), "west": (-1, 0, 0), "up": (0, 1, 0), "down": (0, -1, 0)}
TURN = ["north", "east", "south", "west"]
COLOURS = ("natural", "white", "light_gray", "gray", "black", "red", "orange", "yellow", "lime", "green", "cyan",
           "light_blue", "blue", "purple", "magenta", "pink", "brown")

PAINTED = {"panel_nero_alloy", "hull_nero_alloy", "glass_light_blue", "glass_cyan", "kitchen_counter", "wall_cupboard",
           "crew_fridge", "dining_table", "dining_chair", "bed", "bedside_table", "wardrobe", "rug", "curtain", "sofa",
           "low_table", "shelf", "picture", "folding_table", "overhead_locker", "wash_unit", "shower", "toilet"}
# Left out of a file when a piece has them: the values a block starts with.
DEFAULTS = {"facing": "north", "axis": "x", "color": "natural", "shape": "straight", "plant": "0", "vertical": "true",
            "half": "lower", "part": "foot", "hinge": "left", "face": "down"}
FIRST_LOOK = {"kitchen_counter": "drawers", "tableware": "plates", "shelf": "books", "picture": "nebula",
              "glassware": "flasks", "whiteboard": "formulas"}
OWN_DEFAULTS = {("porthole", "axis"): "z", ("world_globe", "world"): None}

CONNECTED = {"viewport_frame", "lumen_panel"}
TABLES = {"dining_table", "low_table", "rug"}
CORNERS = {"kitchen_counter", "sofa"}
TALL = {"crew_fridge", "wardrobe", "wash_unit", "shower", "floor_lamp", "sliding_door"}
BEDS = {"bed", "crew_bunk"}
# Hangs on the wall behind it.
ON_WALL = {"wall_cupboard", "overhead_locker", "shelf", "picture", "whiteboard", "sconce_bar", "folding_table",
           "wash_unit", "shower", "toilet", "crew_fridge", "wardrobe", "fume_hood", "sample_fridge"}
# Stands on something whose top is at full height.
ON_TOP = {"tableware", "glassware", "microscope", "world_globe"}
FULL_TOP = {"dining_table", "kitchen_counter", "lab_bench", "bedside_table", "sample_fridge"}
THIN = {"rug", "curtain", "light_strip", "halo_ring", "sconce_bar", "picture", "whiteboard", "sliding_door"}
# A player walks up to these.
REACHED = {"kitchen_counter", "crew_fridge", "dining_chair", "bed", "crew_bunk", "bedside_table", "wardrobe", "sofa",
           "folding_table", "wash_unit", "shower", "toilet", "operator_chair", "lab_stool", "lab_bench", "fume_hood",
           "sample_fridge", "locker", "low_table", "dining_table", "microscope", "wall_cupboard", "overhead_locker"}
GLOW = {"light_strip": 12, "sconce_bar": 13, "halo_ring": 15, "lumen_panel": 15, "cage_lamp": 14, "specimen_tank": 6}
SOLID = {"panel_nero_alloy", "station_tread_plate", "viewport_frame", "lumen_panel", "porthole", "glass_light_blue"}
CLEAR = {"viewport_frame", "porthole", "glass_light_blue"}
# Plain full blocks of Minecraft that a survival player can make.
VANILLA = {"polished_diorite", "polished_andesite", "white_concrete", "light_gray_concrete", "gray_concrete",
           "light_blue_terracotta", "orange_terracotta", "cyan_terracotta", "white_terracotta", "purple_terracotta",
           "spruce_planks", "dark_oak_planks", "oak_planks", "smooth_stone", "smooth_quartz"}

COMMON = {
    "V": "viewport_frame", "G": "lumen_panel", "D": "sliding_door", "E": "sliding_door[hinge=right]",
    "L": "light_strip[axis=x,face=up]", "Z": "light_strip[axis=z,face=up]",
}


def room(order, name, floor, band, wall, roof, post, keys, layers):
    return {"order": order, "name": "room.nerodecor." + name, "floor": floor, "band": band, "wall": wall, "roof": roof,
            "keys": dict(COMMON, P=post, **keys), "layers": layers}


CHECKS = ("minecraft:polished_diorite", "minecraft:polished_andesite")
WHITE = "minecraft:white_concrete"

ROOMS = {
    "galley": room(10, "galley", CHECKS, "minecraft:light_blue_terracotta", WHITE, WHITE, "panel_nero_alloy[color=cyan]", {
        "1": "kitchen_counter[facing=south,look=drawers,color=white]",
        "2": "kitchen_counter[facing=south,look=cupboard,color=white]",
        "3": "kitchen_counter[facing=south,look=sink,color=white]",
        "5": "kitchen_counter[facing=east,look=cupboard,color=white]",
        "6": "kitchen_counter[facing=east,look=shelf,color=white]",
        "7": "kitchen_counter[facing=east,look=drawers,color=white]",
        "F": "crew_fridge[facing=south,color=white]",
        "u": "wall_cupboard[facing=south,color=cyan]", "c": "wall_cupboard[facing=east,color=cyan]",
        "h": "dining_chair[facing=east,color=cyan]", "t": "dining_table[color=white]",
        "d": "tableware[facing=west,look=place_setting]", "p": "tableware[facing=south,look=plates]",
        "f": "tableware[facing=south,look=fruit_bowl]", "m": "tableware[facing=east,look=mugs]",
        "r": "rug[color=cyan]",
    }, [
        ["#######", "#1231F#", "#5rr..#", "#6..ht#", "#7..ht#", "P.....P"],
        ["##VVV##", "#.p.f.#", "#m....#", "#....dV", "#....dV", "P.....P"],
        ["#######", "#.LLLu#", "#c....#", "#c....#", "#c....#", "P.....P"],
        ["#######", "#######", "###G###", "###G###", "###G###", "PPPPPPP"],
    ]),
    "mess_room": room(20, "mess_room", CHECKS[1:], "minecraft:orange_terracotta", WHITE, WHITE,
                      "panel_nero_alloy[color=orange]", {
        "1": "kitchen_counter[facing=south,look=drawers,color=white]",
        "2": "kitchen_counter[facing=south,look=cupboard,color=white]",
        "3": "kitchen_counter[facing=south,look=sink,color=white]",
        "F": "crew_fridge[facing=south,color=white]", "u": "wall_cupboard[facing=south,color=orange]",
        "s": "dining_chair[facing=south,color=orange]", "n": "dining_chair[facing=north,color=orange]",
        "t": "dining_table[color=white]", "q": "shelf[facing=north,look=plants,color=white]",
        "a": "tableware[facing=north,look=place_setting]", "b": "tableware[facing=south,look=place_setting]",
        "p": "tableware[facing=south,look=plates]", "f": "tableware[facing=south,look=fruit_bowl]",
        "m": "tableware[facing=south,look=mugs]",
        "w": "picture[facing=west,look=launch]", "x": "whiteboard[facing=west,look=star_map]",
        "y": "whiteboard[facing=west,look=rocket]", "z": "picture[facing=west,look=sunrise]",
    }, [
        ["P#######P", "#12321FF#", "#.......#", "#.sssss.#", "#.ttttt.#", "#.ttttt.#", "#.nnnnn.#", "#.......#",
         "P###D###P"],
        ["P#VVVV##P", "#p..mf..#", "#.......#", "V......w#", "V.aafaax#", "V.bbmbby#", "V......z#", "#.......#",
         "P#V#.#V#P"],
        ["P#######P", "#uuuuuuu#", "#.......#", "V.......#", "V.LLLLL.#", "V.LLLLL.#", "V.......#", "#q.....q#",
         "P#######P"],
        ["P#######P", "#########", "##G###G##", "#########", "#########", "#########", "#########", "##G###G##",
         "P#######P"],
    ]),
    "bedroom": room(30, "bedroom", ("minecraft:spruce_planks",), "minecraft:purple_terracotta",
                    "minecraft:white_terracotta", WHITE, "panel_nero_alloy[color=purple]", {
        "W": "wardrobe[facing=south,color=white]", "b": "bedside_table[facing=south,color=white]",
        "B": "bed[facing=north,color=purple]", "r": "rug[color=purple]", "C": "curtain[axis=z,color=purple]",
        "T": "dining_table[color=white]", "c": "dining_chair[facing=west,color=purple]",
        "q": "planter[axis=x,plant=2]", "s": "sconce_bar[facing=south]",
        "g": "picture[facing=south,look=galaxy]", "p": "picture[facing=south,look=ringed_planet]",
        "m": "tableware[facing=east,look=mugs]", "h": "shelf[facing=east,look=books,color=white]",
        "k": "shelf[facing=east,look=models,color=white]",
    }, [
        ["P######P", "#Wb..bW#", "#..BB..#", "#.rrrrC#", "#Tc...C#", "#.....q#", "P##DE##P"],
        ["P######P", "#.sgps.#", "#......#", "#.....CV", "#m....CV", "#......#", "P##..##P"],
        ["P######P", "#......#", "#......#", "#k....CV", "#h....CV", "#......#", "P######P"],
        ["P######P", "########", "########", "###GG###", "########", "########", "P######P"],
    ]),
    "lounge": room(40, "lounge", ("minecraft:oak_planks",), "minecraft:gray_concrete",
                   "minecraft:light_gray_concrete", WHITE, "panel_nero_alloy[color=blue]", {
        "a": "sofa[facing=south,color=blue]", "e": "sofa[facing=east,color=blue]", "w": "sofa[facing=west,color=blue]",
        "t": "low_table[color=white]", "r": "rug[color=light_blue]", "l": "floor_lamp",
        "q": "planter[axis=x,plant=3]", "o": "halo_ring",
        "1": "shelf[facing=east,look=plants,color=white]", "2": "shelf[facing=east,look=books,color=white]",
        "3": "shelf[facing=west,look=models,color=white]", "4": "shelf[facing=west,look=books,color=white]",
        "s": "sconce_bar[facing=east]", "x": "sconce_bar[facing=west]",
    }, [
        ["P#######P", "#aaaaaaa#", "#errrrrw#", "#ertttrw#", "#lrrrrrl#", "#q.....q#", "P.......P"],
        ["P#VVVVV#P", "#.......#", "#.......#", "#.......#", "#.......#", "#.......#", "P.......P"],
        ["P#VVVVV#P", "#.......#", "#1.....3#", "#2..o..4#", "#.......#", "#s.....x#", "P.......P"],
        ["P#######P", "#########", "#########", "#########", "#########", "#########", "PPPPPPPPP"],
    ]),
    "crew_cabin": room(50, "crew_cabin", ("station_tread_plate",), "minecraft:cyan_terracotta",
                       "minecraft:light_gray_concrete", "minecraft:light_gray_concrete", "panel_nero_alloy[color=gray]", {
        "K": "crew_bunk[facing=north]", "U": "wash_unit[facing=west,color=white]",
        "b": "bedside_table[facing=east,color=white]", "T": "folding_table[facing=west,color=white]",
        "c": "dining_chair[facing=north,color=cyan]", "k": "locker[facing=east]", "o": "porthole[axis=z]",
        "g": "picture[facing=west,look=moon_base]", "v": "overhead_locker[facing=east,color=white]",
        "m": "tableware[facing=east,look=mugs]",
    }, [
        ["P###P", "#..U#", "#K..#", "#b.T#", "#k.c#", "#...#", "P#D#P"],
        ["P#o#P", "#...#", "#K..#", "#m.g#", "#k..#", "#...#", "P#.#P"],
        ["P###P", "#vZ.#", "#vZ.#", "#.Z.#", "#.Z.#", "#.Z.#", "P###P"],
        ["P###P", "#####", "#####", "#####", "#####", "#####", "P###P"],
    ]),
    "captains_cabin": room(60, "captains_cabin", ("minecraft:dark_oak_planks",), "panel_nero_alloy[color=blue]",
                           WHITE, WHITE, "panel_nero_alloy[color=blue]", {
        "W": "wardrobe[facing=south,color=white]", "R": "crew_fridge[facing=south,color=white]",
        "o": "operator_chair[facing=south]", "b": "bedside_table[facing=east,color=white]",
        "t": "dining_table[color=brown]", "C": "curtain[axis=z,color=blue]", "n": "dining_chair[facing=north,color=blue]",
        "w": "sofa[facing=west,color=blue]", "B": "bed[facing=north,color=blue]", "r": "rug[color=red]",
        "q": "planter[axis=x,plant=1]", "s": "sconce_bar[facing=east]", "g": "world_globe[world=mars]",
        "m": "tableware[facing=north,look=mugs]", "1": "picture[facing=west,look=station]",
        "2": "picture[facing=west,look=comet]", "x": "whiteboard[facing=west,look=star_map]",
        "h": "shelf[facing=west,look=books,color=white]", "k": "shelf[facing=west,look=models,color=white]",
    }, [
        ["P#######P", "#W.....R#", "#...o...#", "#b.ttt..#", "#.Cn.n.w#", "#BCrrr.w#", "#q.rrr.q#", "P###D###P"],
        ["P#VVVVV#P", "#.......#", "#.......#", "#s.g.m.x#", "#.C....1#", "#.C....2#", "#.......#", "P###.###P"],
        ["P#VVVVV#P", "#.......#", "#.......#", "#..LLL..#", "#.C....h#", "#.C....k#", "#.......#", "P#######P"],
        ["P#######P", "####G####", "#########", "#########", "#########", "####G####", "#########", "P#######P"],
    ]),
    "lab": room(70, "lab", ("minecraft:smooth_stone",), "minecraft:light_blue_terracotta", WHITE, WHITE,
                "panel_nero_alloy[color=light_blue]", {
        "X": "specimen_tank", "b": "lab_bench[axis=x]", "f": "sample_fridge[facing=south]", "H": "fume_hood[facing=south]",
        "i": "lab_stool", "M": "microscope[facing=south]", "q": "planter[axis=x,plant=3]",
        "1": "kitchen_counter[facing=west,look=drawers,color=white]",
        "2": "kitchen_counter[facing=west,look=sink,color=white]",
        "3": "kitchen_counter[facing=west,look=cupboard,color=white]",
        "4": "glassware[facing=south,look=flasks]", "5": "glassware[facing=south,look=samples]",
        "6": "glassware[facing=south,look=test_tubes]", "7": "glassware[facing=south,look=burner]",
        "8": "glassware[facing=west,look=samples]", "9": "glassware[facing=west,look=flasks]",
        "w": "whiteboard[facing=east,look=formulas]", "x": "whiteboard[facing=east,look=star_map]",
        "u": "wall_cupboard[facing=west,color=light_blue]", "h": "shelf[facing=south,look=books,color=white]",
        "k": "shelf[facing=south,look=models,color=white]", "A": "glass_light_blue",
    }, [
        ["P#######P", "#Xbbbbff#", "#.......#", "#..bbb.1#", "#..i.i.2#", "#......3#", "#q.....X#", "PAAPDPAAP"],
        ["P#VVV###P", "#X4.5H..#", "#.......#", "#w.M67.8#", "#w......#", "#x.....9#", "#......X#", "PAAP.PAAP"],
        ["P#######P", "#.khh...#", "#.......#", "#..LLL.u#", "#......u#", "#......u#", "#.......#", "PAAPPPAAP"],
        ["P#######P", "####G####", "#########", "#########", "#########", "##G###G##", "#########", "P#######P"],
    ]),
    "washroom": room(80, "washroom", ("minecraft:polished_diorite", "minecraft:cyan_terracotta"),
                     "minecraft:cyan_terracotta", WHITE, WHITE, "panel_nero_alloy[color=white]", {
        "S": "shower[facing=south,color=white]", "U": "wash_unit[facing=south,color=white]",
        "T": "toilet[facing=south,color=white]", "I": "panel_nero_alloy[color=white]", "C": "curtain[axis=x,color=cyan]",
        "r": "rug[color=cyan]", "k": "locker[facing=east]", "q": "planter[axis=x,plant=2]",
        "h": "shelf[facing=east,look=empty,color=white]", "e": "shelf[facing=west,look=plants,color=white]",
    }, [
        ["P#####P", "#SUUIT#", "#rrrIC#", "#.....#", "#k...q#", "P##D##P"],
        ["P#####P", "#...I.#", "#...IC#", "#h....#", "#k...e#", "P##.##P"],
        ["P#VVV#P", "#.....#", "#.....#", "#LLLLL#", "#.....#", "P#####P"],
        ["P#####P", "#####G#", "#######", "#######", "#######", "P#####P"],
    ]),
}


# --- states ------------------------------------------------------------------------------------------------------------
def parse(text):
    """``id[a=b]`` to (id without our namespace, properties)."""
    found = re.fullmatch(r"([a-z0-9_:]+)(?:\[([^\]]*)\])?", text)
    if not found:
        raise ValueError("not a block: " + text)
    props = dict(part.split("=") for part in found.group(2).split(",")) if found.group(2) else {}
    return found.group(1), props


def text_of(block, props):
    """The text a file carries: our namespace, sorted properties, and nothing that a block starts with anyway."""
    kept = {}
    for name, value in props.items():
        first = FIRST_LOOK.get(block) if name == "look" else OWN_DEFAULTS.get((block, name), DEFAULTS.get(name, "false"))
        if value != first:
            kept[name] = value
    full = block if ":" in block else "nerodecor:" + block
    return full + ("[" + ",".join("%s=%s" % item for item in sorted(kept.items())) + "]" if kept else "")


def opposite(side):
    return TURN[(TURN.index(side) + 2) % 4]


def beside(pos, side, steps=1):
    dx, dy, dz = STEP[side]
    return pos[0] + dx * steps, pos[1] + dy * steps, pos[2] + dz * steps


def corner(cells, pos, block, props):
    back = opposite(props["facing"])

    def backs(side):
        there = cells.get(beside(pos, side))
        return opposite(there[1]["facing"]) if there and there[0] == block else None

    def across(a, b):
        return TURN.index(a) % 2 != TURN.index(b) % 2

    left = TURN[(TURN.index(back) + 3) % 4]
    behind = backs(back)
    if behind and across(behind, back) and backs(opposite(behind)) != back:
        return "outer_left" if behind == left else "outer_right"
    front = backs(opposite(back))
    if front and across(front, back) and backs(front) != back:
        return "inner_left" if front == left else "inner_right"
    return "straight"


def cells_of(spec):
    """Every cell of a drawing as (block, properties), with joined states worked out."""
    floor = spec["floor"]
    wide, deep = len(spec["layers"][0][0]), len(spec["layers"][0])
    cells = {(x, 0, z): parse(floor[(x + z) % len(floor)]) for x in range(wide) for z in range(deep)}
    for index, rows in enumerate(spec["layers"]):
        y = index + 1
        if len(rows) != deep or any(len(row) != wide for row in rows):
            raise ValueError("%s: layer %d is not %dx%d" % (spec["name"], y, wide, deep))
        shell = spec["band"] if y == 1 else spec["roof"] if y == len(spec["layers"]) else spec["wall"]
        for z, row in enumerate(rows):
            for x, mark in enumerate(row):
                if mark != ".":
                    cells[x, y, z] = parse(shell if mark == "#" else spec["keys"][mark])
    for pos, (block, props) in cells.items():
        def same(side):
            there = cells.get(beside(pos, side))
            return there is not None and there[0] == block

        if block in CONNECTED or block in TABLES:
            for side in STEP if block in CONNECTED else TURN:
                props[side] = "true" if same(side) else "false"
        if block in CORNERS:
            props["shape"] = corner(cells, pos, block, props)
        if block == "curtain":
            above = cells.get(beside(pos, "up"))
            props["up"] = "true" if above and above[0] == block and above[1]["axis"] == props["axis"] else "false"
    return cells, (wide, len(spec["layers"]) + 1, deep)


# --- the file ------------------------------------------------------------------------------------------------------------
LETTERS = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789#$%&*+-=@?!<>/:;^~|_()[]{}"


def document(spec):
    cells, (wide, high, deep) = cells_of(spec)
    letters = {}
    layers = []
    for y in range(high):
        rows = []
        for z in range(deep):
            row = ""
            for x in range(wide):
                cell = cells.get((x, y, z))
                if cell is None:
                    row += " "
                    continue
                text = text_of(*cell)
                if text not in letters:
                    letters[text] = LETTERS[len(letters)]
                row += letters[text]
            rows.append(row)
        layers.append(rows)
    return {"order": spec["order"], "name": spec["name"], "front": "south",
            "key": {letter: text for text, letter in letters.items()}, "layers": layers}


def dumps(doc):
    lines = ["{"]
    for field in ("order", "name", "front"):
        lines.append("  %s: %s," % (json.dumps(field), json.dumps(doc[field])))
    lines.append('  "key": {')
    keys = list(doc["key"].items())
    lines += ["    %s: %s%s" % (json.dumps(k), json.dumps(v), "," if i < len(keys) - 1 else "")
              for i, (k, v) in enumerate(keys)]
    lines += ["  },", '  "layers": [']
    for i, rows in enumerate(doc["layers"]):
        lines.append("    [")
        lines += ["      %s%s" % (json.dumps(row), "," if j < len(rows) - 1 else "") for j, row in enumerate(rows)]
        lines.append("    ]" + ("," if i < len(doc["layers"]) - 1 else ""))
    return "\n".join(lines + ["  ]", "}"]) + "\n"


# --- the rules -----------------------------------------------------------------------------------------------------------
def known(block):
    """The properties and values of one of our blocks, out of its blockstate file."""
    path = STATES / (block + ".json")
    if not path.is_file():
        return None
    data = json.loads(path.read_text(encoding="utf-8"))
    out = {}

    def add(when):
        for name, value in when.items():
            if name in ("OR", "AND"):
                for part in value:
                    add(part)
            else:
                out.setdefault(name, set()).update(str(value).split("|"))

    for name in data.get("variants", {}):
        add(dict(part.split("=") for part in name.split(",") if part))
    for part in data.get("multipart", []):
        add(part.get("when", {}))
    if block in PAINTED:
        out["color"] = set(COLOURS)
    return out


def solid(cell):
    return cell is not None and (cell[0].startswith("minecraft:") or cell[0] in SOLID)


def other_half(pos, cell):
    block, props = cell
    if block in BEDS:
        return beside(pos, props["facing"])
    return beside(pos, "up") if block in TALL else None


def check(name, spec):
    """Everything that is wrong with a room, and the cells a player can stand in."""
    wrong = []
    cells, (wide, high, deep) = cells_of(spec)

    def bad(pos, why):
        wrong.append("%s: %s at %s: %s" % (name, cells[pos][0], pos, why))

    halves = {}
    if wide > MAX_SIDE or deep > MAX_SIDE or high > MAX_HEIGHT:
        wrong.append(name + ": too large")
    for pos, cell in cells.items():
        half = other_half(pos, cell)
        if half:
            halves[half] = cell
            if half in cells or not (0 <= half[0] < wide and half[1] < high and 0 <= half[2] < deep):
                bad(pos, "no room for its other half")
    if len(cells) + len(halves) > MAX_BLOCKS:
        wrong.append(name + ": too many blocks")
    for pos, (block, props) in cells.items():
        if block.startswith("minecraft:"):
            if block[10:] not in VANILLA or props:
                bad(pos, "not on the list of plain blocks")
            continue
        states = known(block)
        if states is None:
            bad(pos, "no such block")
            continue
        for key, value in props.items():
            if value not in states.get(key, ()):
                bad(pos, "no state %s=%s" % (key, value))
        below, above = cells.get(beside(pos, "down")), cells.get(beside(pos, "up"))
        if block in ON_WALL and not (solid(cells.get(beside(pos, opposite(props["facing"]))))):
            bad(pos, "no wall behind it")
        if block in ON_TOP and (below is None or below[0] not in FULL_TOP):
            bad(pos, "nothing to stand on")
        if block in ("light_strip", "halo_ring") and not solid(above):
            bad(pos, "no ceiling above it")
        if block == "curtain" and not solid(above) and not (above and above[0] == "curtain") \
                and not any(solid(cells.get(beside(pos, side))) for side in TURN):
            bad(pos, "hangs on nothing")
        standing = block not in ON_WALL | ON_TOP | {"light_strip", "halo_ring", "curtain"} and not solid((block, props))
        if standing and below is None and beside(pos, "down") not in halves:
            bad(pos, "floats")

    def free(pos):
        cell = cells.get(pos)
        if cell is None:
            half = halves.get(pos)
            return half is None or half[0] in THIN
        return cell[0] in THIN

    def stands(x, z):
        return free((x, 1, z)) and free((x, 2, z))

    starts = [(x, deep - 1) for x in range(wide) if stands(x, deep - 1)]
    if not starts:
        wrong.append(name + ": no way in at the front")
    walked, queue = set(starts), deque(starts)
    while queue:
        x, z = queue.popleft()
        for side in TURN:
            dx, _, dz = STEP[side]
            there = (x + dx, z + dz)
            if 0 <= there[0] < wide and 0 <= there[1] < deep and there not in walked and stands(*there):
                walked.add(there)
                queue.append(there)
    for pos, cell in list(cells.items()) + [(p, c) for p, c in halves.items() if c[0] in BEDS]:
        if cell[0] in REACHED and not any((x - pos[0]) ** 2 + (z - pos[2]) ** 2 <= 4 for x, z in walked):
            bad(pos, "out of reach")
        front = cell[1].get("facing")
        if cell[0] in ("crew_fridge", "wardrobe", "wash_unit", "shower", "kitchen_counter", "sample_fridge") and pos in cells \
                and cell[1].get("shape", "straight") == "straight" and beside(pos, front)[::2] not in walked:
            bad(pos, "something stands in front of it")

    light = {}
    queue = deque()
    for pos, cell in cells.items():
        if cell[0] in GLOW:
            light[pos] = GLOW[cell[0]]
            queue.append(pos)
    while queue:
        pos = queue.popleft()
        for side in STEP:
            there = beside(pos, side)
            if not (0 <= there[0] < wide and 0 <= there[1] < high and 0 <= there[2] < deep):
                continue
            cell = cells.get(there)
            if solid(cell) and cell[0] not in CLEAR:
                continue
            if light.get(there, 0) < light[pos] - 1:
                light[there] = light[pos] - 1
                queue.append(there)
    dark = [spot for spot in walked if light.get((spot[0], 1, spot[1]), 0) < DARKEST]
    if dark:
        wrong.append("%s: too dark at %s" % (name, sorted(dark)))
    for x in range(wide):
        for z in range(deep):
            if (x, high - 1, z) not in cells or (x, 0, z) not in cells:
                wrong.append("%s: hole in the floor or the roof at %d, %d" % (name, x, z))
    return wrong, walked, len(cells) + len(halves)


def materials():
    """The rooms' materials as text, for wiki/Room-Planner.md."""
    lang = json.loads((RES / "assets" / "nerodecor" / "lang" / "en_us.json").read_text(encoding="utf-8"))
    for name, spec in ROOMS.items():
        doc = document(spec)
        signs = "".join(row for layer in doc["layers"] for row in layer)
        need = {}
        for sign, text in doc["key"].items():
            block = text.split("[")[0]
            path = block.split(":")[1]
            title = lang.get("block." + block.replace(":", "."), path.replace("_", " ").title())
            need[title] = need.get(title, 0) + signs.count(sign)
        listed = sorted(need.items(), key=lambda entry: (-entry[1], entry[0]))
        print("%s (%d): %s" % (name, sum(need.values()), ", ".join("%d %s" % (n, title) for title, n in listed)))


def main(argv):
    if "--materials" in argv:
        materials()
        return 0
    checking = "--check" in argv
    problems, stale = [], []
    files = {}
    for name, spec in ROOMS.items():
        wrong, _, blocks = check(name, spec)
        problems += wrong
        files[name + ".json"] = dumps(document(spec))
        cells, size = cells_of(spec)
        if not checking:
            print("%-16s %dx%d, %d high, %d blocks" % (name, size[0], size[2], size[1], blocks))
    for problem in problems:
        print("WRONG " + problem)
    if problems:
        return 1
    for name, text in files.items():
        path = OUT / name
        if checking:
            if not path.is_file() or path.read_text(encoding="utf-8") != text:
                stale.append(name)
        else:
            OUT.mkdir(parents=True, exist_ok=True)
            path.write_text(text, encoding="utf-8", newline="\n")
    if checking and OUT.is_dir():
        stale += [path.name + " (not in the script)" for path in sorted(OUT.glob("*.json")) if path.name not in files]
    for name in stale:
        print("STALE " + name)
    if stale:
        return 1
    print("%s %d rooms" % ("checked" if checking else "wrote", len(files)))
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
