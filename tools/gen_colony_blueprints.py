#!/usr/bin/env python3
"""Generate NeroDecor's colony building for NeroColonies: the Promenade (a mod building).

Run from the repository root:

    python3 tools/gen_colony_blueprints.py           # write the JSON, then check it
    python3 tools/gen_colony_blueprints.py --check   # check the shipped JSON only (fails on drift)

NeroColonies (1.0.0+) builds blueprints another mod ships under ``data/<modid>/nerocolonies/blueprints/``.
NeroDecor ships one chain there, the Promenade, levels I to III, and a building morale file
(``data/nerodecor/nerocolonies/morale/promenade.json``, NeroColonies 1.0.0+) that raises the morale target of a
colony with a finished Promenade, more for each level. Both are data only: NeroDecor never depends on NeroColonies,
and nothing here gates a NeroDecor block, recipe or item.

What it is: an open, Chroma-lit street that grows into a plaza. Level I is a street piece: starsteel paving, a
tread-plate carriageway with a glowing Floor Tile centre line, planter runs, stools and four lamp posts (two Light
Pillars under a Halo Ring). Level II widens it with cafe tables, a north planter screen, more lamps and two Chroma
Cube bollards at the entrance. Level III is a square with a cross street, a ring of Floor Tiles and a centrepiece: a
column of painted Chroma Cubes on a starsteel dais, crowned and cornered by Halo Rings, with a planter on each
side. Each level only adds: every fitting of a lower level stands on the same plot cell, in the same state, above.

It has the ``social`` role (Nerans gather there in the evening) and opens a place in the Lamplighter trade
(``nerocolonies:lamplighter``), whose work is lighting the colony's streets.

Every block is a plain NeroDecor block with no block entity, nothing placed by ``setPlacedBy``, no ticking and no
stored data. The Chroma lights and cubes are placed with no hub: an unlinked Chroma light glows NeroDecor's idle
cyan, and a Chroma Cube shows the colour painted into its state. A Chroma Hub is never placed: it records its
owner's UUID (player data), and a hub placed by a colony builder has no owner and no network, so it would do
nothing. Doors, holograms, screens and globes (block entities) are never placed either.

Connection properties (Floor Tile and Chroma Cube faces, Light Pillar and Planter links) are written exactly as the
blocks compute them from their neighbours, so a finished level matches its blueprint cell for cell.

The rules checked (``check``): the mod-building purity rule NeroColonies applies (only ``nerodecor:`` blocks
plus air here, materials only ``nerodecor:`` items, at least one material, never ``"stage": "founding"``,
``upgrade_to`` only inside ``nerodecor``); every block a registered NeroDecor block with an item, on the safe list,
and every property it is given one the blockstate (or the block's own code) knows; NeroColonies' default size
limits; a full floor; a south entrance; every standing cell of the street reachable on foot from it; block light of
at least 1 on every standing cell, open or roofed; no floating block; upgrades never shrink; lower fittings standing
in every higher level; more fittings and a rising bill per level; the role and the trade on every level; display
names in ``en_us``; and the building morale file, one entry per level with a rising ``bonus`` of 1 to 10. ``--check``
also fails on drift.

Coordinates: x runs west -> east, z runs north -> south, y up. The FRONT is the +Z (south) side, where the
entrance is. Layer 0 is the floor. The plot of the chain is its top level's footprint; a lower level stands
centred on X and flush with the plot's south edge, as NeroColonies places an upgrade. Standard library only.
"""
import sys

# tools/collections (NeroDecor's collection kit) would shadow the standard library's collections module.
if sys.path and sys.path[0].replace("\\", "/").rstrip("/").endswith("tools"):
    del sys.path[0]

import json  # noqa: E402
import math  # noqa: E402
import os  # noqa: E402
from collections import deque  # noqa: E402

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, "common", "src", "main", "resources")
DATA = os.path.join(RES, "data", "nerodecor", "nerocolonies")
OUT_DIR = os.path.join(DATA, "blueprints")
MORALE_FILE = os.path.join(DATA, "morale", "promenade.json")
LANG = os.path.join(RES, "assets", "nerodecor", "lang", "en_us.json")
BLOCKSTATES = os.path.join(RES, "assets", "nerodecor", "blockstates")
ITEMS = os.path.join(RES, "assets", "nerodecor", "items")

OWN = "nerodecor"
AIR = "minecraft:air"
MAX_W, MAX_H = 32, 40          # NeroColonies' default maxBlueprintFootprint / maxBlueprintHeight
CLEAR_UP_TO = 3                # unset cells up to this layer are air (clears the plot and the level below)
LEVELS = (1, 2, 3)
LAMPLIGHTER = "nerocolonies:lamplighter"
SOCIAL = "social"


def ns(s):
    return OWN + ":" + s


def rng(a, b):
    return range(min(a, b), max(a, b) + 1)


def block_id(state):
    return state.split("[")[0]


def props_of(state):
    if "[" not in state:
        return {}
    inner = state[state.index("[") + 1:-1]
    return dict(kv.split("=", 1) for kv in inner.split(",") if kv)


# --------------------------------------------------------------------------- blocks

# Paving: plain full cubes, no block entity (the hulls and panels carry the paint property, left natural).
PAVING = ns("panel_starsteel")       # the plaza
KERB = ns("hull_nero_alloy")         # the outer ring of each level
STREET = ns("station_tread_plate")   # the carriageway
DAIS = ns("hull_starsteel")          # the centrepiece's base

# Lights and fittings. The Chroma lights glow NeroDecor's idle cyan with no hub linked.
TILE = ns("floor_tile")              # Chroma Lights floor tile, light 8, joins neighbouring tiles
PILLAR = ns("light_pillar")          # Chroma Lights pillar, light 15, links along its axis
HALO = ns("halo_ring")               # Chroma Lights ring, light 15, the lamp head
CUBE = ns("chroma_cube")             # Chroma Cube, light 15, its painted colour without a hub
PLANTER = ns("planter")              # Lab & Habitat planter, a run along its axis, four plant looks
STOOL = ns("lab_stool")              # Lab & Habitat stool; a player may sit on it (the seat entity is never saved)
TABLE = ns("lab_bench")              # Lab & Habitat bench, a run along its axis, used as a cafe table

# Block light each light source gives (from the block classes).
LIGHTS = {TILE: 8, PILLAR: 15, HALO: 15, CUBE: 15}

# Every block the Promenade may place, with the properties it may set and their values (from the block classes;
# the blockstate JSON lists the rest). Nothing here has a block entity or records anything.
COLOURS = ("natural", "white", "light_gray", "gray", "black", "red", "orange", "yellow", "lime", "green", "cyan",
           "light_blue", "blue", "purple", "magenta", "pink", "brown")
BOOL = ("true", "false")
SIX = {d: BOOL for d in ("north", "east", "south", "west", "up", "down")}
SAFE = {
    PAVING: {"color": COLOURS},
    KERB: {"color": COLOURS},
    DAIS: {"color": COLOURS},
    STREET: {},
    TILE: dict(SIX),
    CUBE: dict(SIX, color=COLOURS, light=tuple(str(i) for i in range(16))),
    PILLAR: {"axis": ("x", "y", "z"), "pos_link": BOOL, "neg_link": BOOL},
    HALO: {},
    PLANTER: {"axis": ("x", "z"), "pos_link": BOOL, "neg_link": BOOL, "plant": ("0", "1", "2", "3")},
    STOOL: {},
    TABLE: {"axis": ("x", "z"), "pos_link": BOOL, "neg_link": BOOL},
}
# Fittings: priced one for one for what a level adds, never moved between levels.
FIXTURES = {PILLAR, HALO, CUBE, PLANTER, STOOL, TABLE}
# Priced for what a level adds: the fittings, plus the Floor Tiles (they stay; only their faces re-join).
PRICED_BY_ADDITION = FIXTURES | {TILE}
CONNECTED = {TILE, CUBE}             # six face booleans, true towards the same block
RUNS = {PLANTER, TABLE}              # horizontal runs: links along their axis to the same block on the same axis

# --------------------------------------------------------------------------- the chain

PLOT = (17, 17)
CX = 8                                # the centre column of the plot
# Each level's footprint in plot cells: (x0, z0, x1, z1). Centred on X, flush with the south edge (z = 16).
FOOTPRINTS = {1: (4, 6, 12, 16), 2: (2, 4, 14, 16), 3: (0, 0, 16, 16)}
HEIGHT = {1: 4, 2: 4, 3: 7}

NAMES = {1: "Promenade I", 2: "Promenade II", 3: "Promenade III"}
STAGE = {1: "settled", 2: "growing", 3: "thriving"}
MAX_PER_COLONY = 1
# Morale points a finished level adds to its colony's morale target while it is the colony's best morale building.
MORALE_BONUS = {1: 2, 2: 3, 3: 4}
MAX_MORALE_BONUS = 10         # NeroColonies' MoraleBonusRules.MAX_BONUS

# A lamp post: two Light Pillars under a Halo Ring.
POSTS = {
    1: [(5, 7), (11, 7), (5, 15), (11, 15)],
    2: [(3, 5), (13, 5), (3, 15), (13, 15)],
    3: [(1, 1), (15, 1), (6, 1), (10, 1), (1, 6), (1, 10), (15, 6), (15, 10), (1, 15), (15, 15)],
}
# Planter runs: (level, axis, fixed coordinate, from, to). Plant looks cycle along the run.
PLANTER_RUNS = [
    (1, "z", 5, 9, 13), (1, "z", 11, 9, 13),
    (2, "x", 5, 5, 7), (2, "x", 5, 9, 11),
    (3, "x", 1, 2, 4), (3, "x", 1, 12, 14),
    (3, "z", 1, 2, 4), (3, "z", 15, 2, 4), (3, "z", 1, 12, 14), (3, "z", 15, 12, 14),
]
# Cafe tables: (level, axis, fixed coordinate, from, to).
TABLE_RUNS = [(2, "z", 3, 9, 10), (2, "z", 13, 9, 10)]
STOOLS = {
    1: [(6, 10), (6, 12), (10, 10), (10, 12)],
    2: [(4, 9), (4, 10), (12, 9), (12, 10)],
    3: [],
}
BOLLARDS = {2: [(5, 16, "light_blue"), (11, 16, "light_blue")]}
# The level III centrepiece: a 3x3 dais, a column of painted cubes, Halo Rings and planters on the dais.
DAIS_CELLS = [(x, z) for x in rng(CX - 1, CX + 1) for z in rng(CX - 1, CX + 1)]
COLUMN = ["cyan", "light_blue", "blue", "purple"]          # y = 2.. from the bottom


def bid_of(level):
    return "promenade_%d" % level


class B:
    """A voxel grid in plot coordinates (block id + set properties). Unset cells at or below CLEAR_UP_TO are air."""

    def __init__(self, level):
        self.level = level
        self.x0, self.z0, self.x1, self.z1 = FOOTPRINTS[level]
        self.h = HEIGHT[level]
        self.c = {}

    def inside(self, x, z):
        return self.x0 <= x <= self.x1 and self.z0 <= z <= self.z1

    def set(self, x, y, z, bid, **props):
        if not self.inside(x, z) or y < 0 or y >= self.h:
            raise SystemExit("%s: cell (%d,%d,%d) outside the level" % (bid_of(self.level), x, y, z))
        if y > 0 and (x, y, z) in self.c and self.c[(x, y, z)][0] != AIR:
            raise SystemExit("%s: two fittings at (%d,%d,%d)" % (bid_of(self.level), x, y, z))
        self.c[(x, y, z)] = (bid, dict(props))

    def get(self, x, y, z):
        cell = self.c.get((x, y, z))
        return cell[0] if cell else None


def floor_at(level, x, z):
    """The paving under plot cell (x, z) in this level."""
    x0, z0, x1, z1 = FOOTPRINTS[level]
    if level == 3 and (x, z) in DAIS_CELLS:
        return DAIS
    if level == 3 and (x, z) != (CX, CX) and max(abs(x - CX), abs(z - CX)) == 2:
        return TILE                                    # the ring round the dais
    street_ns = CX - 2 <= x <= CX + 2
    street_ew = level == 3 and CX - 1 <= z <= CX + 1
    if x == CX or (street_ew and z == CX):
        return TILE                                    # the glowing centre lines
    if street_ns or street_ew:
        return STREET
    if x in (x0, x1) or z in (z0, z1):
        return KERB
    return PAVING


def promenade(level):
    """One level of the Promenade, in plot coordinates."""
    b = B(level)
    for x in rng(b.x0, b.x1):
        for z in rng(b.z0, b.z1):
            b.set(x, 0, z, floor_at(level, x, z))
            for y in range(1, CLEAR_UP_TO + 1):
                b.c[(x, y, z)] = (AIR, {})
    for tier in range(1, level + 1):
        for (x, z) in POSTS[tier]:
            b.set(x, 1, z, PILLAR, axis="y")
            b.set(x, 2, z, PILLAR, axis="y")
            b.set(x, 3, z, HALO)
        for (t, axis, fixed, a, c) in PLANTER_RUNS:
            if t == tier:
                for i, v in enumerate(rng(a, c)):
                    x, z = (v, fixed) if axis == "x" else (fixed, v)
                    b.set(x, 1, z, PLANTER, axis=axis, plant=str(i % 4))
        for (t, axis, fixed, a, c) in TABLE_RUNS:
            if t == tier:
                for v in rng(a, c):
                    x, z = (v, fixed) if axis == "x" else (fixed, v)
                    b.set(x, 1, z, TABLE, axis=axis)
        for (x, z) in STOOLS[tier]:
            b.set(x, 1, z, STOOL)
        for (x, z, colour) in BOLLARDS.get(tier, []):
            b.set(x, 1, z, CUBE, color=colour)
    if level == 3:
        for (x, z) in DAIS_CELLS:
            b.set(x, 1, z, DAIS)
        for y, colour in enumerate(COLUMN, start=2):
            b.set(CX, y, CX, CUBE, color=colour)
        b.set(CX, 2 + len(COLUMN), CX, HALO)
        for (x, z) in DAIS_CELLS:
            if (x, z) == (CX, CX):
                continue
            if x != CX and z != CX:
                b.set(x, 2, z, HALO)                   # the four corners
            else:
                b.set(x, 2, z, PLANTER, axis="x" if z != CX else "z", plant=str((x + z) % 4))
    connect(b)
    return b


def connect(b):
    """Writes the connection properties each block computes from its neighbours."""
    dirs = {"north": (0, 0, -1), "south": (0, 0, 1), "west": (-1, 0, 0), "east": (1, 0, 0),
            "up": (0, 1, 0), "down": (0, -1, 0)}
    for (x, y, z), (bid, props) in list(b.c.items()):
        if bid in CONNECTED:
            for d, (dx, dy, dz) in dirs.items():
                props[d] = "true" if b.get(x + dx, y + dy, z + dz) == bid else "false"
        elif bid == PILLAR or bid in RUNS:
            axis = props["axis"]
            step = {"x": (1, 0, 0), "y": (0, 1, 0), "z": (0, 0, 1)}[axis]

            def links(dx, dy, dz):
                n = b.c.get((x + dx, y + dy, z + dz))
                return "true" if n and n[0] == bid and n[1].get("axis") == axis else "false"
            props["pos_link"] = links(*step)
            props["neg_link"] = links(-step[0], -step[1], -step[2])


def state_text(bid, props):
    if not props:
        return bid
    return bid + "[" + ",".join("%s=%s" % (k, props[k]) for k in sorted(props)) + "]"


# --------------------------------------------------------------------------- materials

def materials_for(states, lower_states):
    """The bill. Fittings and Floor Tiles are priced for what this level adds over the level below, one for one:
    the standing ones are kept, never re-laid. Bulk paving at 45 % (rounded up), as NeroColonies prices its own.
    Largest first."""
    counts = {}
    for s in states:
        bid = block_id(s)
        if bid != AIR:
            counts[bid] = counts.get(bid, 0) + 1
    before = {}
    for s in lower_states:
        bid = block_id(s)
        if bid in PRICED_BY_ADDITION:
            before[bid] = before.get(bid, 0) + 1
    out = []
    for bid, n in counts.items():
        if bid in PRICED_BY_ADDITION:
            cnt = n - before.get(bid, 0)
        else:
            cnt = max(1, int(math.ceil(n * 0.45)))
        if cnt > 0:
            out.append((bid, cnt))
    out.sort(key=lambda t: (-t[1], t[0]))
    return [{"item": bid, "count": cnt} for (bid, cnt) in out]


# --------------------------------------------------------------------------- emit

POOL = "#ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789$%&+=-~<>/|!?:;@,'`()[]{}"


def to_doc(level, b, lower_states):
    W, D, H = b.x1 - b.x0 + 1, b.z1 - b.z0 + 1, b.h
    grid = {(x - b.x0, y, z - b.z0): state_text(bid, props) for (x, y, z), (bid, props) in b.c.items()}
    states = sorted(set(grid.values()), key=lambda s: (s != AIR, s))
    palette = {}
    pool = [ch for ch in POOL if ch != "."]
    for s in states:
        palette[s] = "_" if s == AIR else pool.pop(0)
    layers = []
    for y in range(H):
        rows = []
        for z in range(D):
            rows.append("".join(palette[grid[(x, y, z)]] if (x, y, z) in grid else "." for x in range(W)))
        layers.append(rows)
    doc = {"name": "blueprint.nerodecor.%s" % bid_of(level), "category": "civic", "stage": STAGE[level],
           "priority": 55 + level, "max": MAX_PER_COLONY, "level": level}
    if level < 3:
        doc["upgrade_to"] = "nerodecor:%s" % bid_of(level + 1)
    doc["unlocks"] = [LAMPLIGHTER]
    doc["roles"] = [SOCIAL]
    doc["capacity"] = {"housing": 0, "storage": 0, "jobs": 0}
    doc["palette"] = {ch: s for s, ch in sorted(palette.items(), key=lambda kv: kv[1])}
    doc["layers"] = layers
    doc["materials"] = materials_for(grid.values(), lower_states)
    doc["rotate"] = True
    return doc


def dumps(doc):
    lines = ["{"]
    keys = list(doc.keys())
    for i, k in enumerate(keys):
        v = doc[k]
        comma = "," if i < len(keys) - 1 else ""
        if k == "palette":
            lines.append('  "palette": {')
            items = list(v.items())
            for j, (ch, s) in enumerate(items):
                lines.append("    %s: %s%s" % (json.dumps(ch), json.dumps(s), "," if j < len(items) - 1 else ""))
            lines.append("  }" + comma)
        elif k == "layers":
            lines.append('  "layers": [')
            for j, layer in enumerate(v):
                lines.append("    [")
                for r, row in enumerate(layer):
                    lines.append("      %s%s" % (json.dumps(row), "," if r < len(layer) - 1 else ""))
                lines.append("    ]" + ("," if j < len(v) - 1 else ""))
            lines.append("  ]" + comma)
        elif k == "materials":
            lines.append('  %s: [' % json.dumps(k))
            for j, m in enumerate(v):
                lines.append("    %s%s" % (json.dumps(m), "," if j < len(v) - 1 else ""))
            lines.append("  ]" + comma)
        else:
            lines.append("  %s: %s%s" % (json.dumps(k), json.dumps(v), comma))
    lines.append("}")
    return "\n".join(lines) + "\n"


# --------------------------------------------------------------------------- checks

ALLOWED_NS = (OWN, "nerolandcore", "nerocolonies")
MOD_AIR = {"minecraft:air", "minecraft:cave_air", "minecraft:void_air"}
STAGES = ("settled", "growing", "thriving")


def grid_of(doc):
    pal = doc["palette"]
    g = {}
    for y, layer in enumerate(doc["layers"]):
        for z, row in enumerate(layer):
            for x, ch in enumerate(row):
                if ch in pal:
                    g[(x, y, z)] = pal[ch]
    return g


def dims(doc):
    L = doc["layers"]
    return len(L[0][0]), len(L[0]), len(L)


def passable(s):
    return s is None or block_id(s) in MOD_AIR


def stand_fn(g, W, D):
    def stand(x, y, z):
        if not (0 <= x < W and 0 <= z < D) or y < 1:
            return False
        if not passable(g.get((x, y, z))) or not passable(g.get((x, y + 1, z))):
            return False
        below = g.get((x, y - 1, z))
        return below is not None and block_id(below) not in MOD_AIR
    return stand


def standing_cells(doc, g):
    W, D, Hh = dims(doc)
    stand = stand_fn(g, W, D)
    return [(x, y, z) for x in range(W) for z in range(D) for y in range(1, Hh) if stand(x, y, z)]


def walk(doc):
    """Cells a walker reaches from the south edge, stepping up or down one block. Every fitting blocks the way
    (stools, planters and tables are counted as walls even where a mob could climb them)."""
    g = grid_of(doc)
    W, D, _ = dims(doc)
    stand = stand_fn(g, W, D)
    seen = set()
    q = deque()
    for x in range(W):
        if stand(x, 1, D - 1):
            seen.add((x, 1, D - 1))
            q.append((x, 1, D - 1))
    while q:
        x, y, z = q.popleft()
        for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            for dy in (0, 1, -1):
                n = (x + dx, y + dy, z + dz)
                if n in seen:
                    continue
                if dy == 1 and not passable(g.get((x, y + 2, z))):
                    continue
                if stand(*n):
                    seen.add(n)
                    q.append(n)
    return seen, g


def light_at(lights, x, y, z):
    """Block light at a cell: the brightest light less its Manhattan distance (occlusion ignored; it is open)."""
    best = 0
    for (lx, ly, lz), lv in lights:
        best = max(best, lv - abs(lx - x) - abs(ly - y) - abs(lz - z))
    return best


def dark_cells(doc, g):
    """Every cell a mob could stand on, open or roofed, whose feet get no block light."""
    lights = [(p, LIGHTS[block_id(s)]) for p, s in g.items() if block_id(s) in LIGHTS]
    return [c for c in standing_cells(doc, g) if light_at(lights, *c) < 1]


def known_states():
    """Per NeroDecor block: the properties its blockstate JSON names, with their values."""
    out = {}
    for bid in SAFE:
        name = bid.split(":", 1)[1]
        path = os.path.join(BLOCKSTATES, name + ".json")
        if not os.path.exists(path):
            continue
        with open(path, encoding="utf-8") as f:
            d = json.load(f)
        props = {}

        def add(cond):
            if "OR" in cond or "AND" in cond:
                for c in cond.get("OR", []) + cond.get("AND", []):
                    add(c)
                return
            for p, v in cond.items():
                props.setdefault(p, set()).update(str(v).split("|"))
        if "variants" in d:
            for key in d["variants"]:
                for kv in key.split(","):
                    if "=" in kv:
                        p, v = kv.split("=", 1)
                        props.setdefault(p, set()).add(v)
        for part in d.get("multipart", []):
            if "when" in part:
                add(part["when"])
        out[bid] = props
    return out


def check(bid, doc, lang, all_docs, states):
    problems = []
    pal = doc["palette"]
    W, D, Hh = dims(doc)
    if doc.get("stage") not in STAGES:
        problems.append("stage %r (settled, growing or thriving; never founding)" % doc.get("stage"))
    if not doc.get("materials"):
        problems.append("no materials")
    if doc.get("unlocks") != [LAMPLIGHTER]:
        problems.append("unlocks %r, not the Lamplighter trade" % doc.get("unlocks"))
    if doc.get("roles") != [SOCIAL]:
        problems.append("roles %r, not %s" % (doc.get("roles"), SOCIAL))
    if W > MAX_W or D > MAX_W or Hh > MAX_H:
        problems.append("size %dx%dx%d over %dx%dx%d" % (W, D, Hh, MAX_W, MAX_W, MAX_H))
    for k, s in pal.items():
        if len(k) != 1:
            problems.append("palette key %r" % k)
        b = block_id(s)
        if b in MOD_AIR:
            continue
        nsp, name = b.split(":", 1)
        if nsp not in ALLOWED_NS:
            problems.append("impure block %s" % b)
        elif nsp != OWN:
            problems.append("unexpected %s block %s" % (nsp, b))
        elif not (os.path.exists(os.path.join(BLOCKSTATES, name + ".json"))
                  and os.path.exists(os.path.join(ITEMS, name + ".json"))):
            problems.append("unknown NeroDecor block or block without an item: %s" % b)
        elif b not in SAFE:
            problems.append("NeroDecor block %s is not on the safe list" % b)
        else:
            for p, v in props_of(s).items():
                allowed = set(SAFE[b].get(p, ()))
                if p not in SAFE[b]:
                    problems.append("%s has no property %s" % (b, p))
                elif v not in allowed:
                    problems.append("%s: %s=%s is not a value" % (b, p, v))
                elif p in states.get(b, {}) and v not in states[b][p]:
                    problems.append("%s: %s=%s is not in its blockstate file" % (b, p, v))
    for m in doc.get("materials", []):
        if m["item"].split(":", 1)[0] not in ALLOWED_NS:
            problems.append("impure material %s" % m["item"])
        if m.get("count", 0) <= 0:
            problems.append("material %s with no count" % m["item"])
    up = doc.get("upgrade_to")
    if up:
        if not up.startswith(OWN + ":"):
            problems.append("upgrade_to %s leaves the namespace" % up)
        target = all_docs.get(up.split(":", 1)[1])
        if target is None:
            problems.append("upgrade_to %s missing" % up)
        else:
            tw, td, _ = dims(target)
            if tw < W or td < D:
                problems.append("upgrade_to %s shrinks" % up)
    g = grid_of(doc)
    for x in range(W):
        for z in range(D):
            s = g.get((x, 0, z))
            if s is None or block_id(s) in MOD_AIR:
                problems.append("floor hole at %d,%d" % (x, z))
    for (x, y, z), s in g.items():
        if y == 0 or block_id(s) in MOD_AIR:
            continue
        if not any((g.get(p) is not None and block_id(g[p]) not in MOD_AIR) for p in (
                (x + a, y + b2, z + c2) for a in (-1, 0, 1) for b2 in (-1, 0, 1) for c2 in (-1, 0, 1)
                if (a, b2, c2) != (0, 0, 0))):
            problems.append("%s at %d,%d,%d floats" % (block_id(s), x, y, z))
    if not any(block_id(s) in LIGHTS for s in pal.values()):
        problems.append("no light")
    dark = dark_cells(doc, g)
    if dark:
        problems.append("%d standing cells at block light 0, e.g. %d,%d,%d" % ((len(dark),) + dark[0]))
    seen, g = walk(doc)
    if not seen:
        problems.append("no south (+Z) entrance")
    cut_off = [c for c in standing_cells(doc, g) if c[1] == 1 and c not in seen]
    if cut_off:
        problems.append("%d street cells cannot be reached on foot, e.g. %d,%d,%d" % ((len(cut_off),) + cut_off[0]))
    if doc["name"] not in lang:
        problems.append("display name %s missing from en_us" % doc["name"])
    return problems


def fitted_cells(doc, plot_w, plot_d):
    """Every fitted cell as (state, plot x, y, plot z): the level centred on X, flush with the south edge."""
    W, D, _ = dims(doc)
    x0, z0 = (plot_w - W) // 2, plot_d - D
    return {(s, x + x0, y, z + z0) for (x, y, z), s in grid_of(doc).items() if block_id(s) in FIXTURES}


def count(doc, blocks):
    return sum(1 for s in grid_of(doc).values() if block_id(s) in blocks)


def check_chain(docs):
    """A lower level's fittings stand, in the same state, in every higher level; each level adds fittings; the
    bill rises."""
    problems = []
    top = docs[bid_of(3)]
    pw, pd, _ = dims(top)
    if (pw, pd) != PLOT:
        problems.append("the plot is %dx%d, not %dx%d" % (pw, pd, PLOT[0], PLOT[1]))
    for lower in LEVELS:
        for upper in LEVELS:
            if upper <= lower:
                continue
            a = fitted_cells(docs[bid_of(lower)], pw, pd)
            b = fitted_cells(docs[bid_of(upper)], pw, pd)
            if not a <= b:
                problems.append("%s: fittings move in %s: %s" % (bid_of(lower), bid_of(upper), sorted(a - b)[:3]))
    for level in LEVELS[1:]:
        doc, below = docs[bid_of(level)], docs[bid_of(level - 1)]
        if count(doc, FIXTURES) <= count(below, FIXTURES):
            problems.append("%s: no more fittings than the level below" % bid_of(level))
        if sum(m["count"] for m in doc["materials"]) <= sum(m["count"] for m in below["materials"]):
            problems.append("%s: the bill does not rise" % bid_of(level))
    return problems


def morale_doc():
    """The building morale file: one entry per level, its bonus rising with the level."""
    return {"buildings": [{"building": "%s:%s" % (OWN, bid_of(level)), "bonus": MORALE_BONUS[level]}
                          for level in LEVELS]}


def morale_dumps(doc):
    lines = ["{", '  "buildings": [']
    entries = doc["buildings"]
    for i, entry in enumerate(entries):
        lines.append("    %s%s" % (json.dumps(entry), "," if i < len(entries) - 1 else ""))
    lines.append("  ]")
    lines.append("}")
    return "\n".join(lines) + "\n"


def check_morale(doc, docs):
    """The building morale file: every level named once, in its own namespace, with a rising bonus of 1 to 10."""
    problems = []
    entries = doc.get("buildings", [])
    named = [e.get("building") for e in entries]
    if sorted(named) != sorted("%s:%s" % (OWN, bid) for bid in docs):
        problems.append("building morale names %s, not every Promenade level" % named)
    last = 0
    for entry in entries:
        bonus = entry.get("bonus")
        if not isinstance(bonus, int) or isinstance(bonus, bool) or bonus < 1 or bonus > MAX_MORALE_BONUS:
            problems.append("building morale %s: bonus must be 1 to %d" % (entry.get("building"), MAX_MORALE_BONUS))
        elif bonus <= last:
            problems.append("building morale %s: bonus does not rise" % entry.get("building"))
        else:
            last = bonus
    return problems


def load_lang():
    with open(LANG, encoding="utf-8") as f:
        return json.load(f)


def summary(docs):
    print("%-12s %-6s %-9s %-8s %5s %s" % ("id", "cat", "stage", "WxDxH", "bill", "fittings / lights"))
    for bid in sorted(docs):
        d = docs[bid]
        W, D, Hh = dims(d)
        g = grid_of(d)
        lights = [(p, LIGHTS[block_id(s)]) for p, s in g.items() if block_id(s) in LIGHTS]
        low = min((light_at(lights, *c) for c in standing_cells(d, g)), default=0)
        print("%-12s %-6s %-9s %-8s %5d %d fittings, %d lights, darkest standing cell %d" % (
            bid, d["category"], d["stage"], "%dx%dx%d" % (W, D, Hh), sum(x["count"] for x in d["materials"]),
            count(d, FIXTURES), len(lights), low))


def build():
    docs = {}
    lower_states = []
    for level in LEVELS:
        doc = to_doc(level, promenade(level), lower_states)
        docs[bid_of(level)] = doc
        lower_states = list(grid_of(doc).values())
    return docs


def main(argv):
    check_only = "--check" in argv
    docs = build()
    texts = {os.path.join(OUT_DIR, bid + ".json"): dumps(doc) for bid, doc in docs.items()}
    morale_text = morale_dumps(morale_doc())
    drift = 0
    if check_only:
        for path, text in sorted(list(texts.items()) + [(MORALE_FILE, morale_text)]):
            if not os.path.exists(path) or open(path, encoding="utf-8").read() != text:
                print("DRIFT %s" % os.path.relpath(path, ROOT))
                drift += 1
        if os.path.isdir(OUT_DIR):
            for f in sorted(os.listdir(OUT_DIR)):
                if f.endswith(".json") and os.path.join(OUT_DIR, f) not in texts:
                    print("DRIFT %s (no longer generated)" % os.path.relpath(os.path.join(OUT_DIR, f), ROOT))
                    drift += 1
    else:
        os.makedirs(OUT_DIR, exist_ok=True)
        for f in os.listdir(OUT_DIR):
            if f.endswith(".json") and os.path.join(OUT_DIR, f) not in texts:
                os.remove(os.path.join(OUT_DIR, f))
        for path, text in texts.items():
            with open(path, "w", encoding="utf-8", newline="\n") as f:
                f.write(text)
        os.makedirs(os.path.dirname(MORALE_FILE), exist_ok=True)
        with open(MORALE_FILE, "w", encoding="utf-8", newline="\n") as f:
            f.write(morale_text)
        print("wrote %d blueprints and the building morale file" % len(docs))
    for path in list(texts) + [MORALE_FILE]:
        if os.path.exists(path):
            with open(path, encoding="utf-8") as f:
                json.load(f)
    lang = load_lang()
    missing = 0
    for level in LEVELS:
        k = "blueprint.nerodecor.%s" % bid_of(level)
        if lang.get(k) != NAMES[level]:
            print("LANG en_us needs %s: %s (add it to COLONY_LANG in tools/gen_resources.py)"
                  % (json.dumps(k), json.dumps(NAMES[level])))
            missing += 1
    summary(docs)
    failed = drift + missing
    states = known_states()
    for bid in sorted(docs):
        for p in check(bid, docs[bid], lang, docs, states):
            print("ERROR %s: %s" % (bid, p))
            failed += 1
    for p in check_chain(docs) + check_morale(morale_doc(), docs):
        print("ERROR %s" % p)
        failed += 1
    print("%d blueprints, %d problems" % (len(docs), failed))
    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
