"""
Furniture, part one: kitchen, dining and bedroom (10 blocks). Part two is furniture_cabin.

Every block is `custom` and drawn facing NORTH (front at z=0, back at z=16; the viewer's left is east).
Blockstate contract (the Java block exposes exactly these; `color` is a tint and is never named here):

  kitchen_counter  facing, shape (stairs shape, tall part = our back), look=drawers|cupboard|sink|shelf
  wall_cupboard    facing, open
  crew_fridge      facing, half, open
  dining_table     north, east, south, west (joined sides)
  dining_chair     facing
  tableware        facing, look=plates|mugs|place_setting|fruit_bowl
  bed              facing (foot -> head), part=head|foot, occupied
  bedside_table    facing, open
  wardrobe         facing, half, open, left, right (joined sides)
  rug              north, east, south, west (joined sides)

Paint: a face is either wholly tinted or not at all, so trim never needs a second, overlaid quad. The
textures in _TINTED are drawn in the near-white PNT ramp and take the paint; wood, steel, worktops and
contents keep their own colours. No model needs a cutout or translucent layer: all ten are solid.

Small props (food, crockery, clothes) are pixel maps, see _sprites(): each is packed into one 16x16
sheet and a box face names it as "@sprite".
"""
from ._kit import (Block, attach_recipes, half_loot, palette, ramp, ramp5, shaped)  # noqa: F401
from .lab_habitat import _C, _ROT, _duv, _EDGE, _tf

COLLECTION = "furniture_home"

# --- ramps (index 0 occlusion .. 4 glint) ------------------------------------------------------
BODY = ramp("body")
STEEL = ramp("starsteel")
ALLOY = ramp("nero_alloy")
PLASMA = ramp("plasma")
GLAC = ramp("glacira")
GREEN = ramp("greenxertz")
MARS = ramp("mars")
CIND = ramp("cindara")
NYX = ramp("nyxara")
CER = ramp5((204, 216, 230))
SHEET = ramp5((214, 212, 206))
WOOD = ramp5((168, 116, 80))        # warm cabin laminate
SLAB = ramp5((58, 70, 96))          # dark composite worktop
SUN = ramp5((222, 176, 66))
RED = ramp5((190, 56, 52))
LIT = ramp5((206, 228, 240))        # fridge liner, lit
PNT = [(134, 138, 158), (184, 188, 204), (222, 225, 234), (238, 241, 246), (249, 251, 254)]  # takes paint

TEXTURES = {}
BLOCKS = []
_TINTED = set()


def _tex(tid, tint=False):
    def deco(fn):
        TEXTURES[tid] = fn
        if tint:
            _TINTED.add(tid)
        return fn
    return deco


# =================================================================================================
# Sprite sheets: pixel maps for small props
# =================================================================================================
_KEY = {".": BODY[1]}
for _letters, _r in (("abcde", CER), ("fghij", STEEL), ("klmno", WOOD), ("pqrst", BODY), ("ABCDE", ALLOY),
                     ("FGHIJ", RED), ("KLMNO", GREEN), ("PQRST", CIND), ("UVWXY", SUN), ("01234", GLAC),
                     ("56789", SHEET), ("!#$%&", NYX), ("uvwxy", MARS)):
    for _ch, _col in zip(_letters, _r):
        _KEY[_ch] = _col
_SPRITES = {}


def _sprites(tid, **maps):
    """Pack pixel maps (rows separated by spaces) into the 16x16 sheet `tid`, first fit."""
    placed, used = [], set()
    for name, text in sorted(maps.items(), key=lambda kv: (-len(kv[1].split()), -len(kv[1]), kv[0])):
        rows = text.split()
        w, h = len(rows[0]), len(rows)
        if any(len(r) != w for r in rows):
            raise ValueError("sprite %s: ragged rows" % name)
        if name in _SPRITES:
            raise ValueError("sprite %s is declared twice" % name)
        spot = next(((x, y) for y in range(17 - h) for x in range(17 - w)
                     if not any((x + i, y + j) in used for i in range(w) for j in range(h))), None)
        if spot is None:
            raise ValueError("sprite sheet %s is full at %s" % (tid, name))
        x, y = spot
        used.update((x + i, y + j) for i in range(w) for j in range(h))
        placed.append((x, y, rows))
        _SPRITES[name] = (tid, [x, y, x + w, y + h])

    def paint():
        c = _C(BODY[1])
        for px, py, rows in placed:
            for j, row in enumerate(rows):
                for i, ch in enumerate(row):
                    c.p(px + i, py + j, _KEY[ch])
        return c.i
    TEXTURES[tid] = paint


# =================================================================================================
# Model builder
# =================================================================================================
_ALL = ("north", "east", "south", "west", "up", "down")


class _M:
    """Collects elements and the textures they use; `off` shifts a part (the item models put both
    halves of a two-block piece in one model). A face spec is "tid" (UV by position), "tid~" (mirrored
    in u), ("tid", uv) or "@sprite" (the whole sprite). faces may be one spec for all six sides, with
    `skip` naming hidden ones, or a dict where "side" stands for the four walls."""

    def __init__(self, ctx, particle):
        self.c, self.tx, self.els, self.off = ctx, {"particle": ctx.tex(particle)}, [], (0, 0, 0)
        self.display = None

    def box(self, f, t, faces, skip=(), emit=0, rot=None):
        if not isinstance(faces, dict):
            faces = {n: faces for n in _ALL}
        faces = dict(faces)
        if "side" in faces:
            s = faces.pop("side")
            for n in _ALL[:4]:
                faces.setdefault(n, s)
        fs = {}
        for name in _ALL:
            spec = faces.get(name)
            if spec is None or name in skip:
                continue
            uv = None
            if isinstance(spec, tuple):
                spec, uv = spec
            if spec.startswith("@"):
                spec, uv = _SPRITES[spec[1:]]
            mirror, tid = spec.endswith("~"), spec.rstrip("~")
            if uv is None:
                uv = _duv(name, f, t)
                for a, b in ((0, 2), (1, 3)):       # keep positions outside the block on the texture
                    lo, hi = min(uv[a], uv[b]), max(uv[a], uv[b])
                    d = -(lo // 16) * 16 if not 0 <= lo < 16 else 0
                    if hi + d > 16:
                        d -= hi + d - 16
                    uv[a] += d
                    uv[b] += d
            if mirror:
                uv = [uv[2], uv[1], uv[0], uv[3]]
            self.tx[tid] = self.c.tex(tid)
            face = {"texture": "#" + tid, "uv": [round(v, 3) for v in uv]}
            a, end, lim = _EDGE[name]
            if rot is None and self.off == (0, 0, 0) and (t if end else f)[a] == lim:
                face["cullface"] = name
            if tid in _TINTED:
                face["tintindex"] = 0
            fs[name] = face
        e = {"from": [f[i] + self.off[i] for i in range(3)], "to": [t[i] + self.off[i] for i in range(3)]}
        if rot:
            axis, angle, origin = rot
            e["rotation"] = {"origin": [origin[i] + self.off[i] for i in range(3)], "axis": axis, "angle": angle}
        if emit:
            e["shade"] = False
            e["light_emission"] = emit
        e["faces"] = fs
        self.els.append(e)
        return self

    def disc(self, x, y, z, d, h, side, top, cut=2, bottom=None):
        """A round-ish piece (octagon from three boxes, no overlaps) centred on x, z. `top` is a
        d x d sprite, `side` a spec for the walls."""
        r = d / 2.0
        tid, (u, v, _u1, _v1) = _SPRITES[top[1:]]
        for x0, x1, k in ((-r, -r + cut, cut), (-r + cut, r - cut, 0), (r - cut, r, cut)):
            f = [x + x0, y, z - r + k]
            t = [x + x1, y + h, z + r - k]
            uv = [u + r + x0, v + k, u + r + x1, v + d - k]
            fs = {"up": (tid, uv), "down": bottom or (tid, uv), "north": side, "south": side}
            if k == 0 or x0 < 0:                       # the middle box shows its sides at the cut corners
                fs["west"] = side
            if k == 0 or x1 > 0:
                fs["east"] = side
            self.box(f, t, fs)
        return self

    def json(self):
        m = {"parent": "minecraft:block/block", "textures": self.tx, "elements": self.els}
        if self.display:
            m["display"] = self.display
        return m


def _v(ctx, model, y=0):
    v = {"model": ctx.model(model)}
    if y % 360:
        v["y"] = y % 360
    return v


def _used(*models_fns):
    """textures= of a block, filled from the models it really builds."""
    class _Probe:
        def __init__(self):
            self.seen = set()

        def tex(self, tid):
            self.seen.add(tid)
            return tid

        def model(self, name):
            return name
    p = _Probe()
    for fn in models_fns:
        fn(p)
    return {t: t for t in sorted(p.seen)}


def _add(bid, models, blockstate, **kw):
    BLOCKS.append(Block(bid, shape="custom", textures=_used(models), model=models, blockstate=blockstate, **kw))


def _display(scale, ty=0.0, tz=0.0, yaw=225, gui=None):
    """Item poses for a piece larger than one block. The model is drawn about the block centre, so
    (ty, tz) is how far its own middle lies from there, in pixels."""
    import math
    g = gui or scale
    a, b = math.radians(30), math.radians(yaw)
    zz = tz * math.cos(b)
    xx = tz * math.sin(b)
    shift = [round(-xx * g, 2), round(-(ty * math.cos(a) - zz * math.sin(a)) * g, 2), 0]
    s, h = [round(scale, 3)] * 3, [round(scale * 0.6, 3)] * 3
    low = [0, round(2 - ty * h[0], 2), 0]
    return {"gui": {"rotation": [30, yaw, 0], "translation": shift, "scale": [g] * 3},
            "ground": {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": h},
            "fixed": {"rotation": [0, 0, 0], "translation": [0, round(-ty * s[0], 2), 0], "scale": s},
            "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": low, "scale": h},
            "firstperson_righthand": {"rotation": [0, 45, 0], "translation": [0, round(-ty * h[0], 2), 0],
                                      "scale": h},
            "firstperson_lefthand": {"rotation": [0, 225, 0], "translation": [0, round(-ty * h[0], 2), 0],
                                     "scale": h}}


# =================================================================================================
# Shared materials
# =================================================================================================
@_tex("home_paint", tint=True)
def _paint():
    """Plain painted sheet for edges and small parts."""
    c = _C(PNT[3])                       # no rows: it runs across the joint of the two-block pieces
    c.v(0, 0, 16, PNT[4]).v(15, 0, 16, PNT[2])
    return c.i


@_tex("home_paint_in", tint=True)
def _paint_in():
    """Inside of a painted cabinet: in shade."""
    c = _C(PNT[1])
    c.v(0, 0, 16, PNT[0]).v(15, 0, 16, PNT[0])
    return c.i


@_tex("home_laminate")
def _laminate():
    """Warm laminate, a quiet grain along u."""
    tone = {1: (168, 114, 80), 3: (198, 146, 106)}
    c = _C((184, 130, 92))
    for y, shade, runs in ((1, 1, ((0, 5), (9, 14))), (3, 3, ((3, 12),)), (4, 1, ((11, 16),)),
                           (6, 1, ((2, 8),)), (7, 3, ((8, 15),)), (9, 1, ((0, 3), (12, 16))),
                           (10, 3, ((2, 7),)), (12, 1, ((5, 13),)), (14, 3, ((0, 4), (10, 16)))):
        for x0, x1 in runs:
            c.h(x0, x1, y, tone[shade])
    return c.i


@_tex("home_laminate_v")
def _laminate_v():
    from ._kit import transpose
    return transpose(_laminate())


@_tex("home_steel")
def _steel():
    c = _C(STEEL[2])
    for y in range(0, 16, 4):
        c.h(0, 16, y, STEEL[3]).h(0, 16, y + 3, STEEL[1])
    return c.i


@_tex("home_handle")
def _handle():
    c = _C(STEEL[3])
    return c.i


@_tex("home_navy")
def _navy():
    c = _C(BODY[2])
    c.h(0, 16, 0, BODY[3]).h(0, 16, 15, BODY[1])
    for x in (3, 7, 11, 15):
        c.p(x, 14, BODY[1])
    return c.w("home_navy", BODY, 0.03)


def _door(c, x0, y0, x1, y1, inset=2):
    """A painted leaf with a sunk field."""
    c.b(x0, y0, x1, y1, PNT, 2)
    a, b, d, e = x0 + inset, y0 + inset, x1 - inset, y1 - inset
    c.r(a, b, d, e, PNT[2]).h(a, d, b, PNT[1]).v(a, b, e, PNT[1]).h(a, d, e - 1, PNT[4]).v(d - 1, b, e, PNT[4])
    c.p(d - 1, b, PNT[2]).p(a, e - 1, PNT[2])
    return c


# =================================================================================================
# kitchen_counter
# =================================================================================================
@_tex("counter_top")
def _counter_top():
    """Dark composite with pale flecks; no direction, so corners and runs join without a seam."""
    c = _C(SLAB[2])
    for x, y, v in ((1, 2, 3), (5, 1, 1), (9, 3, 3), (13, 1, 1), (3, 6, 1), (7, 5, 4), (11, 7, 1), (14, 5, 3),
                    (1, 9, 4), (5, 10, 1), (8, 9, 3), (12, 11, 4), (2, 13, 1), (6, 14, 3), (10, 13, 1), (15, 14, 1),
                    (0, 6, 3), (4, 3, 3), (10, 10, 1), (14, 8, 1), (3, 11, 3), (8, 12, 1), (12, 4, 1)):
        c.p(x, y, SLAB[v])
    return c.i


@_tex("counter_edge")
def _counter_edge():
    """Front edge of the worktop: a steel nosing over the composite."""
    c = _C(SLAB[2])
    c.h(0, 16, 0, STEEL[3]).h(0, 16, 1, SLAB[1])
    return c.i


@_tex("counter_nose")
def _counter_nose():
    return _C(STEEL[3]).i


@_tex("counter_drawers", tint=True)
def _counter_drawers():
    c = _C(PNT[1])
    for y0, y1 in ((2, 5), (5, 9), (9, 14)):
        c.b(0, y0, 16, y1, PNT, 2)
    return c.i


@_tex("counter_cupboard", tint=True)
def _counter_cupboard():
    c = _C(PNT[1])
    for x0 in (0, 8):
        _door(c, x0, 2, x0 + 8, 14)
    return c.i


@_tex("counter_sink", tint=True)
def _counter_sink():
    c = _C(PNT[1])
    c.b(0, 2, 16, 5, PNT, 2)
    for x0 in (0, 8):
        _door(c, x0, 5, x0 + 8, 14)
    return c.i


@_tex("counter_corner", tint=True)
def _counter_corner():
    """Corner fronts: a filler by the corner post (texture right), one wide door beside it."""
    c = _C(PNT[1])
    _door(c, 0, 2, 13, 14)
    c.b(13, 2, 16, 14, PNT, 2)
    return c.i


@_tex("counter_side", tint=True)
def _counter_side():
    c = _C(PNT[2])
    _door(c, 0, 2, 16, 14)
    return c.i


@_tex("counter_basin")
def _counter_basin():
    c = _C(STEEL[2])
    c.b(3, 3, 13, 11, STEEL, 2)
    c.r(4, 4, 12, 10, STEEL[2]).h(4, 12, 4, STEEL[1]).v(4, 4, 10, STEEL[1])
    c.ps([(7, 6), (8, 6), (7, 7), (8, 7)], BODY[2]).ps([(6, 5), (9, 8)], STEEL[3]).p(7, 6, BODY[0])
    return c.i


_sprites("home_props_kitchen",
         pot="jihhg fgggf ihhhg ihhhg hgggf", potlid="jihhg iqqqg hqrqg hqqqg ggggf",
         bowls="eddcc bbaab dCCCB bbaab cBBBA", bowltop="eddcc dbbbd dbaad dbbad cddcc",
         tin="nmml JIHH 9998 JIHG mlkk")
_sprites("home_props_jars", jarsun="jjih YXXW XWWV XWVV", jarred="jjih JIIH IHHG IHGG", jargreen="jjih ONNM NMML NMLL",
         jarlid="onnm nmml nmml mllk", mugA="eddc CCCB dccb", mugAtop="eedc dllc dlkb ccbb")


def _cabinet(m, front, side="counter_side", xs=(0, 16)):
    """Body, kick and nosed worktop of a straight counter."""
    m.box([0, 0, 3], [16, 2, 16], "home_navy", skip=("up",))
    if front:
        m.box([0, 2, 1], [16, 14, 16], {"north": front, "south": side, "west": side, "east": side,
                                        "down": "home_navy"})


def _worktop(m, hole=False):
    m.box([0, 14, 0], [16, 16, 1], {"north": "counter_edge", "west": "counter_edge", "east": "counter_edge",
                                    "up": "counter_nose", "down": "counter_top"})
    side = {"west": "counter_top", "east": "counter_top", "south": "counter_top"}
    if not hole:
        m.box([0, 14, 1], [16, 16, 16], dict(side, up="counter_top", down="counter_top"))
        return
    up = {"up": "counter_top"}
    m.box([0, 14, 1], [16, 16, 3], dict(up, south="counter_top", **{k: "counter_top" for k in ("west", "east", "down")}))
    m.box([0, 14, 11], [16, 16, 16], dict(up, north="counter_top", **side))
    for x in (0, 13):
        m.box([x, 14, 3], [x + 3, 16, 11], dict(up, west="counter_top", east="counter_top"))


def _hbar(m, x0, x1, y):
    m.box([x0, y, 0], [x1, y + 1, 1], "home_handle", skip=("south",))


def _vbar(m, x, y0, y1, z=0):
    m.box([x, y0, z], [x + 1, y1, z + 1], "home_handle", skip=("south",))


def _counter_models(ctx):
    out = {}
    m = _M(ctx, "counter_side")
    _cabinet(m, "counter_drawers")
    _worktop(m)
    for y in (12, 8.5, 4.5):
        _hbar(m, 5, 11, y)
    out["kitchen_counter_drawers"] = m.json()

    m = _M(ctx, "counter_side")
    _cabinet(m, "counter_cupboard")
    _worktop(m)
    _vbar(m, 6, 8, 12)
    _vbar(m, 9, 8, 12)
    out["kitchen_counter_cupboard"] = m.json()

    m = _M(ctx, "counter_side")
    _cabinet(m, "counter_sink")
    _worktop(m, hole=True)
    _vbar(m, 6, 6, 10)
    _vbar(m, 9, 6, 10)
    # basin: lining, floor and a steel rim standing a touch proud of the worktop's cut edge
    lin = "home_steel"
    m.box([3, 14, 3], [13, 15.5, 4], {"up": lin, "south": lin})
    m.box([3, 14, 10], [13, 15.5, 11], {"up": lin, "north": lin})
    m.box([3, 14, 4], [4, 15.5, 10], {"up": lin, "east": lin})
    m.box([12, 14, 4], [13, 15.5, 10], {"up": lin, "west": lin})
    m.box([4, 14, 4], [12, 14.25, 10], {"up": "counter_basin"})
    # tap: foot, post, arm, spout and a lever
    m.box([6.5, 16, 11.5], [9.5, 16.5, 14.5], "home_handle", skip=("down",))
    m.box([7.5, 16.5, 12.5], [8.5, 21, 13.5], "home_handle", skip=("down",))
    m.box([7.5, 20, 7], [8.5, 21, 12.5], "home_handle", skip=("south",))
    m.box([7.5, 19, 7], [8.5, 20, 8], "home_handle", skip=("up",))
    m.box([8.5, 17.5, 12.75], [10.5, 18.25, 13.25], "home_handle", skip=("west",))
    out["kitchen_counter_sink"] = m.json()

    m = _M(ctx, "counter_side")
    _cabinet(m, None)
    _worktop(m)
    P, I, S = "home_paint", "home_paint_in", "counter_side"
    m.box([0, 2, 1], [1, 14, 16], {"north": P, "west": S, "east": I, "south": S, "down": "home_navy"})
    m.box([15, 2, 1], [16, 14, 16], {"north": P, "east": S, "west": I, "south": S, "down": "home_navy"})
    m.box([1, 2, 15], [15, 14, 16], {"north": I, "south": S, "down": "home_navy"})
    m.box([1, 2, 1], [15, 3, 15], {"north": "home_laminate", "up": "home_laminate", "down": "home_navy"})
    m.box([1, 8, 2], [15, 9, 15], {"north": "home_laminate", "up": "home_laminate", "down": "home_laminate"})
    for x, z, s in ((11.5, 4, "jarsun"), (8.5, 5, "jarred"), (5.5, 4, "jargreen")):
        m.box([x, 9, z], [x + 2.5, 12, z + 2.5], {"side": "@" + s, "up": "@jarlid"})
    m.box([2, 9, 5], [5, 11, 8], {"side": "@mugA", "up": "@mugAtop"})
    m.box([9, 3, 3], [14, 6.5, 8], {"side": "@pot", "up": "@potlid"})
    m.box([11, 6.5, 5], [12, 7.25, 6], "home_handle", skip=("down",))
    m.box([2, 3, 3], [7, 6, 8], {"side": "@bowls", "up": "@bowltop"})
    out["kitchen_counter_shelf"] = m.json()

    # inner corner: both runs butt against it, only the nosing turns the corner (a single pixel)
    m = _M(ctx, "counter_side")
    m.box([0, 0, 0], [16, 2, 16], "home_navy", skip=("up",))
    m.box([0, 2, 0], [16, 14, 16], {"side": "counter_side"})
    T = "counter_top"
    m.box([0, 14, 0], [1, 16, 1], {"up": "counter_nose", "north": T, "west": T})
    m.box([1, 14, 0], [16, 16, 1], {"up": T, "north": T, "east": T})
    m.box([0, 14, 1], [16, 16, 16], {"up": T, "south": T, "west": T, "east": T})
    out["kitchen_counter_inner"] = m.json()

    # outer corner: two fronts, open to north and west
    m = _M(ctx, "counter_side")
    m.box([3, 0, 3], [16, 2, 16], "home_navy", skip=("up",))
    F = "counter_corner"
    m.box([1, 2, 1], [16, 14, 16], {"north": (F, [0, 2, 15, 14]), "west": (F + "~", [1, 2, 16, 14]),
                                    "south": "counter_side", "east": "counter_side", "down": "home_navy"})
    E = "counter_edge"
    m.box([0, 14, 0], [16, 16, 1], {"north": E, "west": E, "east": E, "up": "counter_nose", "down": T})
    m.box([0, 14, 1], [1, 16, 16], {"west": E, "south": E, "up": "counter_nose", "down": T})
    m.box([1, 14, 1], [16, 16, 16], {"up": T, "south": T, "east": T, "down": T})
    _vbar(m, 4, 8, 12)
    m.box([0, 8, 4], [1, 12, 5], "home_handle", skip=("east",))
    out["kitchen_counter_outer"] = m.json()
    return out


_LOOKS = ("drawers", "cupboard", "sink", "shelf")


def _counter_state(ctx):
    v = {}
    for f, y in _ROT.items():
        for look in _LOOKS:
            v["facing=%s,look=%s,shape=straight" % (f, look)] = _v(ctx, "kitchen_counter_" + look, y)
            for kind in ("inner", "outer"):
                v["facing=%s,look=%s,shape=%s_left" % (f, look, kind)] = _v(ctx, "kitchen_counter_" + kind, y)
                v["facing=%s,look=%s,shape=%s_right" % (f, look, kind)] = _v(ctx, "kitchen_counter_" + kind, y + 90)
    return {"variants": v}


_add("kitchen_counter", _counter_models, _counter_state, paintable=True, item_model="kitchen_counter_drawers",
     tags=("neroagriculture:kitchen",))


# =================================================================================================
# wall_cupboard
# =================================================================================================
@_tex("cupboard_doors", tint=True)
def _cupboard_doors():
    c = _C(PNT[1])
    for x0 in (0, 8):
        _door(c, x0, 0, x0 + 8, 16)
    return c.i


@_tex("cupboard_side", tint=True)
def _cupboard_side():
    c = _C(PNT[2])
    c.b(0, 0, 16, 16, PNT, 2)
    c.v(8, 0, 16, PNT[3]).v(7, 0, 16, PNT[1])
    return c.i


def _cupboard_models(ctx):
    D, S, I, P, L = "cupboard_doors", "cupboard_side", "home_paint_in", "home_paint", "home_laminate"
    shut = _M(ctx, S)
    shut.box([0, 0, 9], [16, 16, 16], {"west": S, "east": S + "~", "south": S, "up": P, "down": L})
    shut.box([0, 0, 8], [8, 16, 9], {"north": D, "west": P, "up": P, "down": P})
    shut.box([8, 0, 8], [16, 16, 9], {"north": D, "east": P, "up": P, "down": P})
    _vbar(shut, 6, 2, 6, 7)
    _vbar(shut, 9, 2, 6, 7)
    o = _M(ctx, S)
    o.box([0, 0, 9], [1, 16, 16], {"west": S, "east": I, "north": P, "south": S, "up": P, "down": L})
    o.box([15, 0, 9], [16, 16, 16], {"east": S + "~", "west": I, "north": P, "south": S, "up": P, "down": L})
    o.box([1, 15, 9], [15, 16, 16], {"north": P, "up": P, "down": I, "south": S})
    o.box([1, 0, 9], [15, 1, 16], {"north": L, "up": L, "down": L, "south": S})
    o.box([1, 1, 15], [15, 15, 16], {"north": I, "south": S})
    o.box([1, 7.5, 9.5], [15, 8.5, 15], {"north": L, "up": L, "down": L})
    # upper board: jars and a tin; lower board: bowls, mugs
    for x, s, h in ((11.5, "jarsun", 4), (8.5, "jargreen", 3), (5.5, "jarred", 4)):
        o.box([x, 8.5, 11], [x + 2.5, 8.5 + h, 13.5], {"side": "@" + s, "up": "@jarlid"})
    o.box([2, 8.5, 11], [4.5, 13, 13.5], {"side": "@tin", "up": "@potlid"})
    o.box([9, 1, 10.5], [13.5, 5, 14.5], {"side": "@bowls", "up": "@bowltop"})
    for x in (5.5, 2):
        o.box([x, 1, 11], [x + 2.5, 3.5, 13.5], {"side": "@mugA", "up": "@mugAtop"})
    # doors swung open on their outer edges
    o.box([0, 0, 1], [1, 16, 9], {"west": (D, [8, 0, 16, 16]), "east": I, "north": P, "up": P, "down": P})
    o.box([15, 0, 1], [16, 16, 9], {"east": (D, [0, 0, 8, 16]), "west": I, "north": P, "up": P, "down": P})
    return {"wall_cupboard": shut.json(), "wall_cupboard_open": o.json()}


def _open_state(base):
    def fn(ctx):
        return {"variants": {"facing=%s,open=%s" % (f, _tf(o)): _v(ctx, base + ("_open" if o else ""), y)
                             for f, y in _ROT.items() for o in (False, True)}}
    return fn


_add("wall_cupboard", _cupboard_models, _open_state("wall_cupboard"), paintable=True, item_model="wall_cupboard")


# =================================================================================================
# crew_fridge: two doors over a freezer drawer
# =================================================================================================
@_tex("fridge_doors_upper", tint=True)
def _fridge_up():
    c = _C(PNT[2])
    for x0 in (0, 8):
        c.v(x0, 0, 16, PNT[4]).v(x0 + 1, 0, 16, PNT[3]).v(x0 + 7, 0, 16, PNT[0]).v(x0 + 6, 0, 16, PNT[1])
        c.h(x0, x0 + 8, 1, PNT[4]).h(x0, x0 + 8, 0, PNT[0])
    return c.i


@_tex("fridge_doors_lower", tint=True)
def _fridge_low():
    c = _C(PNT[2])
    for x0 in (0, 8):
        c.v(x0, 0, 11, PNT[4]).v(x0 + 1, 0, 11, PNT[3]).v(x0 + 7, 0, 11, PNT[0]).v(x0 + 6, 0, 11, PNT[1])
        c.h(x0, x0 + 8, 10, PNT[0])
    c.b(0, 11, 16, 15, PNT, 2)
    c.h(0, 16, 15, PNT[0])
    return c.i


@_tex("fridge_side", tint=True)
def _fridge_side():
    c = _C(PNT[2])
    c.v(0, 0, 16, PNT[3]).v(15, 0, 16, PNT[1]).v(3, 0, 16, PNT[1]).v(4, 0, 16, PNT[3])
    return c.i


@_tex("fridge_back")
def _fridge_back():
    c = _C(BODY[1])
    for y in range(1, 16, 3):
        c.h(2, 14, y, STEEL[1]).h(2, 14, y + 1, BODY[0])
    c.v(2, 0, 16, STEEL[1]).v(13, 0, 16, STEEL[0])
    return c.i


@_tex("fridge_liner")
def _fridge_liner():
    c = _C(LIT[3])
    for x in (1, 5, 10, 14):
        c.v(x, 0, 16, LIT[2])
    c.h(0, 16, 15, LIT[2])
    return c.i


@_tex("fridge_rack")
def _fridge_rack():
    c = _C(GLAC[3])
    c.h(0, 16, 0, GLAC[4]).h(0, 16, 15, GLAC[2])
    for x in range(2, 16, 4):
        c.v(x, 1, 15, GLAC[2])
    return c.i


_sprites("home_props_fridge",
         milk="eed dcc BBA eed edd edc", milktop="ee dd", cheese="YYXX XWXX XXWW", cheesetop="YXXX XXWX XWXX",
         greens="ONNO NMNM MNML LMLK", greenstop="NOMN ONNM MNOM NMLN", melon="NMNMN MLMLM NMNMN LKLKL",
         juice="ii SR RR RQ QQ", juicetop="ji ih")
_sprites("home_props_food", box="JJIIH IeeeH IeeeH HHGGG", boxtop="JIIII IHHHI IHHHG IIGGG",
         cake="99988 yyxxw 99887 yxxwv", caketop="99999 9JI99 99998 98888", eggs="998987 mmllmm",
         eggstop="9m9m9m mmmmmm 8m8m8m")
_sprites("home_fridge_panel", readout="pppppp pDpDEp pDDpEp pppppp", leds="ON", lightbar="eeeeeeee")


def _fridge_half(m, upper, is_open):
    S, L, P = "fridge_side", "fridge_liner", "home_paint"
    D = "fridge_doors_upper" if upper else "fridge_doors_lower"
    y0 = 0 if upper else 5                                          # where the doors start
    if upper:
        m.box([0, 15, 3], [16, 16, 16], {"up": P, "north": S, "west": S, "east": S + "~", "south": "fridge_back",
                                         "down": L})
        top = 15
    else:
        m.box([0, 0, 3], [16, 1, 16], "home_navy", skip=("up",))
        m.box([0, 1, 3], [16, 5, 16], {"west": S, "east": S + "~", "south": "fridge_back", "down": "home_navy",
                                       "up": L})
        m.box([0, 1, 1], [16, 5, 3], {"north": D, "west": P, "east": P, "up": P, "down": P})
        _hbar(m, 4, 12, 3)
        top = 16
    if not is_open:
        m.box([0, y0, 3], [16, top, 16], {"west": S, "east": S + "~", "south": "fridge_back"})
        m.box([0, y0, 1], [8, 16, 3], dict({"north": D, "west": P}, **({"up": P} if upper else {"down": P})))
        m.box([8, y0, 1], [16, 16, 3], dict({"north": D, "east": P}, **({"up": P} if upper else {"down": P})))
        if upper:
            _vbar(m, 6, 0, 5)
            _vbar(m, 9, 0, 5)
            m.box([10, 9, 0.5], [14, 12, 1], {"north": "@readout", "side": "home_navy", "up": "home_navy",
                                              "down": "home_navy"}, skip=("south",), emit=10)
        else:
            _vbar(m, 6, 11, 16)
            _vbar(m, 9, 11, 16)
        return
    # cavity
    m.box([0, y0, 3], [1, top, 16], {"west": S, "north": P, "south": "fridge_back"})
    m.box([15, y0, 3], [16, top, 16], {"east": S + "~", "north": P, "south": "fridge_back"})
    m.box([1, y0, 15], [15, top, 16], {"south": "fridge_back"})
    m.box([1, y0, 3.5], [1.25, top, 15], {"east": L, "north": L}, emit=7)
    m.box([14.75, y0, 3.5], [15, top, 15], {"west": L, "north": L}, emit=7)
    m.box([1.25, y0, 14.75], [14.75, top, 15], {"north": L}, emit=7)
    R = "fridge_rack"
    if upper:
        m.box([3, 14.5, 5], [13, 15, 7], {"down": "@lightbar", "north": "@lightbar", "south": "@lightbar"}, emit=15)
        m.box([1.25, 7, 4], [14.75, 7.5, 14.75], {"up": R, "north": R, "down": R})
        m.box([1.25, 0, 4], [14.75, 0.5, 14.75], {"up": R, "north": R, "down": R})
        m.box([11, 7.5, 6], [13, 13.5, 8], {"side": "@milk", "up": "@milktop"})
        m.box([8.5, 7.5, 6], [10.5, 13.5, 8], {"side": "@juice", "up": "@juicetop"})
        m.box([2, 7.5, 6], [7, 11, 11], {"side": "@cake", "up": "@caketop"})
        m.box([8, 0.5, 6], [13, 4.5, 10], {"side": "@box", "up": "@boxtop"})
        m.box([2, 0.5, 6], [6, 3.5, 10], {"side": "@cheese", "up": "@cheesetop"})
    else:
        m.box([1.25, 10.5, 4], [14.75, 11, 14.75], {"up": R, "north": R, "down": R})
        m.box([8, 5, 6], [13, 9, 11], {"side": "@melon", "up": "@melon"})
        m.box([2, 5, 6], [6, 9, 10], {"side": "@greens", "up": "@greenstop"})
        m.box([8, 11, 5.5], [14, 13, 8.5], {"side": "@eggs", "up": "@eggstop"})
        m.box([5, 11, 6], [7, 15, 8], {"side": "@juice", "up": "@juicetop"})
        m.box([2, 11, 6], [4, 15, 8], {"side": "@milk", "up": "@milktop"})
    v0, v1 = 0, 16 - y0
    cap = {"up": P} if upper else {"down": P}
    m.box([0, y0, -5], [2, 16, 3], dict({"west": (D, [8, v0, 16, v1]), "east": L, "north": P, "south": P}, **cap))
    m.box([14, y0, -5], [16, 16, 3], dict({"east": (D, [0, v0, 8, v1]), "west": L, "north": P, "south": P}, **cap))
    hy = (0, 5) if upper else (11, 16)
    m.box([-1, hy[0], -4], [0, hy[1], -3], "home_handle", skip=("east",))
    m.box([16, hy[0], -4], [17, hy[1], -3], "home_handle", skip=("west",))
    # door bins with bottles
    for x0, x1 in ((2, 4), (12, 14)):
        y = 2 if upper else 8
        m.box([x0, y, -4], [x1, y + 2, 2], {"side": R, "up": R, "down": R},
              skip=("west",) if x0 == 2 else ("east",))
        m.box([x0 + 0.25, y + 2, -2], [x1 - 0.25, y + 5, -0.5], "@juice" if x0 == 2 else "@milk", skip=("down",))
    if upper:
        m.box([16, 9, -3], [16.5, 12, 1], {"east": "@readout", "north": "home_navy", "south": "home_navy",
                                           "up": "home_navy", "down": "home_navy"}, emit=10)


def _tall_models(ctx, base, half, particle, states, scale=0.4):
    """{base}_{lower|upper}[...] for every state, and {base}_inventory with both halves."""
    out = {}
    for suffix, kw in states:
        for up in (False, True):
            m = _M(ctx, particle)
            half(m, up, **kw)
            out["%s_%s%s" % (base, "upper" if up else "lower", suffix)] = m.json()
    m = _M(ctx, particle)
    half(m, False, **states[0][1])
    m.off = (0, 16, 0)
    half(m, True, **states[0][1])
    m.display = _display(0.5, ty=8, gui=scale)
    out[base + "_inventory"] = m.json()
    return out


def _fridge_models(ctx):
    return _tall_models(ctx, "crew_fridge", _fridge_half, "fridge_side",
                        [("", {"is_open": False}), ("_open", {"is_open": True})])


def _fridge_state(ctx):
    return {"variants": {"facing=%s,half=%s,open=%s" % (f, h, _tf(o)):
                         _v(ctx, "crew_fridge_%s%s" % (h, "_open" if o else ""), y)
                         for f, y in _ROT.items() for h in ("lower", "upper") for o in (False, True)}}


_add("crew_fridge", _fridge_models, _fridge_state, paintable=True, light=7, item_model="crew_fridge_inventory",
     loot=half_loot("crew_fridge", "half", "lower"))


# =================================================================================================
# Joined flat pieces: dining_table and rug. mask bits = sides that are NOT joined: n 8, s 4, w 2, e 1
# =================================================================================================
def _mask(m):
    return bool(m & 8), bool(m & 4), bool(m & 2), bool(m & 1)


def _joined_when(m):
    return {d: _tf(not free) for d, free in zip(("north", "south", "west", "east"), _mask(m))}


@_tex("table_top", tint=True)
def _table_top():
    """Painted board; a quiet weave that repeats without a seam."""
    c = _C(PNT[2])
    for x, y in ((3, 2), (11, 6), (6, 10), (14, 13)):
        c.h(x - 2, x + 2, y, PNT[3])
    for x, y in ((7, 4), (2, 8), (12, 10), (5, 14)):
        c.h(x - 1, x + 2, y, PNT[1])
    return c.i


def _ring(m, mask, w, y0, y1, xn, zn, inset=0, **other):
    """Edge strips of width w along the free sides (inset from them); xn / zn = spec for the strips
    along x / z. Strips along x take the corners. Returns the rectangle left in the middle."""
    n, s, we, e = _mask(mask)
    x0, x1 = (inset if we else 0), (16 - inset if e else 16)
    z0, z1 = (inset if n else 0), (16 - inset if s else 16)
    if n:
        m.box([x0, y0, z0], [x1, y1, z0 + w], xn, **other)
        z0 += w
    if s:
        m.box([x0, y0, z1 - w], [x1, y1, z1], xn, **other)
        z1 -= w
    if we:
        m.box([x0, y0, z0], [x0 + w, y1, z1], zn, **other)
        x0 += w
    if e:
        m.box([x1 - w, y0, z0], [x1, y1, z1], zn, **other)
        x1 -= w
    return x0, z0, x1, z1


def _table_parts(m, mask):
    x = {"side": "home_laminate", "up": "home_laminate", "down": "home_laminate"}
    z = {"side": "home_laminate", "up": "home_laminate_v", "down": "home_laminate_v"}
    x0, z0, x1, z1 = _ring(m, mask, 1, 14, 16, x, z)
    m.box([x0, 14, z0], [x1, 16, z1], {"up": "table_top", "down": "home_navy"})
    n = {"side": "home_navy", "down": "home_navy"}
    _ring(m, mask, 1, 12, 14, n, n, inset=2)


def _table_leg(m, x=0, z=0):
    """Leg for the north-west corner (shifted by x, z for the item)."""
    m.box([x + 1, 2, z + 1], [x + 3.5, 14, z + 3.5], {"side": "home_laminate_v"})
    m.box([x + 1.25, 0, z + 1.25], [x + 3.25, 2, z + 3.25], "home_handle", skip=("up",))


def _table_models(ctx):
    out = {}
    for mask in range(16):
        m = _M(ctx, "table_top")
        _table_parts(m, mask)
        out["dining_table_f%d" % mask] = m.json()
    m = _M(ctx, "table_top")
    _table_leg(m)
    out["dining_table_leg"] = m.json()
    m = _M(ctx, "table_top")
    _table_parts(m, 15)
    for x in (0, 11.5):
        for z in (0, 11.5):
            _table_leg(m, x, z)
    out["dining_table_inventory"] = m.json()
    return out


def _table_state(ctx):
    parts = [{"when": _joined_when(k), "apply": _v(ctx, "dining_table_f%d" % k)} for k in range(16)]
    for a, b, y in (("north", "west", 0), ("north", "east", 90), ("south", "east", 180), ("south", "west", 270)):
        parts.append({"when": {a: "false", b: "false"}, "apply": _v(ctx, "dining_table_leg", y)})
    return {"multipart": parts}


_add("dining_table", _table_models, _table_state, paintable=True, item_model="dining_table_inventory")


# =================================================================================================
# dining_chair
# =================================================================================================
@_tex("chair_pad", tint=True)
def _chair_pad():
    c = _C(PNT[2])
    c.b(2, 2, 14, 14, PNT, 2)
    c.h(4, 12, 7, PNT[1]).v(7, 4, 12, PNT[1]).p(7, 7, PNT[0]).h(4, 7, 8, PNT[3]).h(8, 12, 8, PNT[3])
    c.h(0, 16, 0, PNT[3]).h(0, 16, 1, PNT[1]).h(0, 16, 15, PNT[1])
    return c.i


def _chair_models(ctx):
    m = _M(ctx, "chair_pad")
    V, H, K, St = "home_laminate_v", "home_laminate", "chair_pad", "home_handle"
    for x in (2, 12):
        m.box([x, 0, 2], [x + 2, 6, 4], V, skip=("up",))
        m.box([x, 0, 12], [x + 2, 6, 14], V, skip=("up",))
        m.box([x + 0.5, 2, 4], [x + 1.5, 3, 12], St, skip=("north", "south"))
        m.box([x, 8, 12], [x + 2, 16, 14], V, skip=("down",))
    m.box([2, 6, 2], [14, 7, 14], H)
    edge = (K, [2, 0, 14, 1])
    m.box([2, 7, 2], [14, 8, 12], {"up": K, "side": edge})
    m.box([2, 7, 12], [14, 8, 14], {"side": H, "up": H}, skip=("north",))
    pad = (K, [3, 2, 13, 8])
    m.box([4, 10, 12], [12, 15.5, 13.5], {"north": pad, "south": pad, "up": edge, "down": edge}, skip=("west", "east"))
    return {"dining_chair": m.json()}


def _facing_state(model):
    return lambda ctx: {"variants": {"facing=%s" % f: _v(ctx, model, y) for f, y in _ROT.items()}}


_add("dining_chair", _chair_models, _facing_state("dining_chair"), paintable=True)


# =================================================================================================
# tableware
# =================================================================================================
_sprites("home_ware_plate", plate="..edddcc.. .edddddcc. eddBBBBdcc ddBccccBdc ddBccddBdc "
                                  "dcBccddBdb dcBcdddBcb dccBBBBcbb .ccdcccbb. ..ccccbb..",
         platerim="edcb", platefoot="ba", bowlrim="eddc CBBA",
         smallbowl="CDDCC DBABC DABBC CBBBB CCCBB")
_sprites("home_ware_setting", plateb="..eddc.. .eddddc. eddBBdcc ddBddBdc dcBddBcb ccdBBccb .ccccbb. ..cbbb..")
_sprites("home_ware_cups", mugT="EDDC DCCB CCCB CBBA", mugTtop="EDDC DlkC DkkB CCBA",
         mugS="YXXW XWWV WWWV WVVU", mugStop="YXXW XlkW XkkV WWVV", mugC="eddc dCCb dccb cbba", mugCtop="eddc dlkc dkkb ccbb",
         hT="DC", hS="XW", hC="dc", glass="4332 3221 3221 2110", glasstop="4433 4123 3112 3322",
         spoon="ji", tray="nmmmmmml", fork="jiih", knife="jjji", napkin="JII IHI IHH")
_sprites("home_ware_fruit", apple="JII IIH IHG", appletop="JIH IKI HIG", orange="TSS SSR SRR", orangetop="SSR SMS RSR",
         pear="ONN NNM NML", peartop="ONN NlM NMM", banana="YXXXWk", grape="%$# $## #$!",
         bowlout="nnnmm nmmml mmmll", bowlin="kkkkk kllkk klllk klmlk kkkkk")


@_tex("ware_mat")
def _ware_mat():
    """Woven mat, navy with a brass line."""
    c = _C(BODY[3])
    for y in range(16):
        for x in range(y % 2, 16, 2):
            c.p(x, y, BODY[2])
    c.h(2, 14, 3, SUN[2]).h(2, 14, 12, SUN[2]).v(2, 3, 13, SUN[2]).v(13, 3, 13, SUN[2])
    return c.i


def _mug(m, x, y, z, k, handle):
    """Mug 3 x 3.5 x 3 with its corner at x, z; handle = the side it is on."""
    m.box([x, y, z], [x + 3, y + 3.5, z + 3], {"side": "@mug" + k, "up": "@mug%stop" % k, "down": "@mug" + k})
    h = "@h" + k
    if handle in ("west", "east"):
        a = x - 1 if handle == "west" else x + 3
        skip = ("east",) if handle == "west" else ("west",)
        m.box([a, y + 2.25, z + 1], [a + 1, y + 3, z + 2], h, skip=skip)
        m.box([a, y + 0.5, z + 1], [a + 1, y + 1.25, z + 2], h, skip=skip)
        b = a if handle == "west" else a + 0.5
        m.box([b, y + 1.25, z + 1], [b + 0.5, y + 2.25, z + 2], h, skip=("up", "down"))


def _ware_models(ctx):
    out = {}
    m = _M(ctx, "home_ware_plate")
    for i in range(4):
        y = i * 1.0
        if i:
            m.box([7, y - 0.5, 4], [13, y, 10], {"side": "@platefoot"})
        m.disc(10, y, 7, 10, 0.5, "@platerim", "@plate")
    for i in range(2):
        m.disc(2.9, i * 1.5, 12.5, 5, 1.5 if i == 0 else 2, "@bowlrim", "@smallbowl", cut=1)
    m.display = _display(0.9, ty=-5, gui=0.9)
    out["tableware_plates"] = m.json()

    m = _M(ctx, "home_ware_cups")
    m.box([1, 0, 3], [15, 0.75, 13], {"side": "@tray", "up": "home_laminate", "down": "home_laminate"})
    m.box([1, 0.75, 3], [15, 1.5, 4], {"side": "home_laminate", "up": "home_laminate"})
    m.box([1, 0.75, 12], [15, 1.5, 13], {"side": "home_laminate", "up": "home_laminate"})
    _mug(m, 10.5, 0.75, 5, "T", "west")
    _mug(m, 3, 0.75, 4.75, "S", "east")
    _mug(m, 7, 0.75, 8.5, "C", "west")
    out["tableware_mugs"] = m.json()

    m = _M(ctx, "home_ware_plate")
    m.box([1, 0, 2], [15, 0.25, 14], {"side": "ware_mat", "up": "ware_mat", "down": "ware_mat"})
    m.disc(8, 0.25, 8, 8, 0.75, "@platerim", "@plateb")
    m.box([6.5, 1, 7], [9.5, 1.5, 10], {"side": "@napkin", "up": "@napkin"})
    m.box([12.75, 0.25, 5], [13.5, 0.6, 11], {"side": "@spoon", "up": "home_handle"})
    m.box([12.4, 0.25, 9], [13.85, 0.7, 11.25], {"side": "@spoon", "up": "home_handle"})
    m.box([2.6, 0.25, 5], [3.35, 0.6, 11.5], {"side": "@spoon", "up": "home_handle"})
    m.box([2, 0.25, 11.5], [4, 3.75, 13.5], {"side": "@glass", "up": "@glasstop"})
    out["tableware_place_setting"] = m.json()

    m = _M(ctx, "home_ware_fruit")
    m.box([5.5, 0, 5.5], [10.5, 1, 10.5], "@bowlout", skip=("up",))
    o, i = "@bowlout", "home_laminate"
    m.box([3, 1, 3], [13, 1.5, 13], {"side": o, "up": i, "down": i})
    m.box([3, 1.5, 3], [13, 4, 4], {"side": o, "up": i})
    m.box([3, 1.5, 12], [13, 4, 13], {"side": o, "up": i})
    m.box([3, 1.5, 4], [4, 4, 12], {"west": o, "east": o, "up": i})
    m.box([12, 1.5, 4], [13, 4, 12], {"west": o, "east": o, "up": i})
    for x, y, z, s in ((4.25, 1.5, 4.25, "apple"), (8.5, 1.5, 4.5, "orange"), (4.5, 1.5, 8.5, "pear"),
                       (8.5, 1.5, 8.25, "apple")):
        m.box([x, y, z], [x + 3.25, y + 3.25, z + 3.25], {"side": "@" + s, "up": "@" + s + "top"})
    m.box([6.25, 4.75, 6.25], [9.25, 7.5, 9.25], {"side": "@orange", "up": "@orangetop", "down": "@orange"})
    m.box([5.6, 4.75, 4.6], [6, 5.75, 5], "home_laminate", skip=("down",))
    m.box([9.9, 4.75, 9.6], [10.3, 5.75, 10], "home_laminate", skip=("down",))
    out["tableware_fruit_bowl"] = m.json()
    return out


def _ware_state(ctx):
    return {"variants": {"facing=%s,look=%s" % (f, k): _v(ctx, "tableware_" + k, y) for f, y in _ROT.items()
                         for k in ("plates", "mugs", "place_setting", "fruit_bowl")}}


_add("tableware", _ware_models, _ware_state, item_model="tableware_plates")


# =================================================================================================
# bed: facing runs from foot to head, so the headboard stands at z=0 of the head part
# =================================================================================================
@_tex("bed_blanket", tint=True)
def _bed_blanket():
    """Quilted cover; stitching repeats every 5 rows across the two halves."""
    c = _C(PNT[2])
    for y in range(16):
        for x in range(16):
            a, b = (x + y) % 8, (x - y) % 8
            if a == 0 or b == 0:
                c.p(x, y, PNT[1])
            elif a == 1 and b != 7:
                c.p(x, y, PNT[3])
    return c.i


@_tex("bed_blanket_side", tint=True)
def _bed_blanket_side():
    c = _C(PNT[2])
    for x in range(0, 16, 4):
        c.v(x, 0, 16, PNT[1]).v(x + 1, 0, 16, PNT[3])
    c.h(0, 16, 7, PNT[3]).h(0, 16, 10, PNT[1])
    return c.i


@_tex("bed_headboard", tint=True)
def _bed_headboard():
    """Padded headboard: three cushions."""
    c = _C(PNT[1])
    for x0, x1 in ((1, 6), (6, 10), (10, 15)):
        c.b(x0, 0, x1, 16, PNT, 2)
    c.h(0, 16, 1, PNT[4])
    return c.i


@_tex("bed_linen")
def _bed_linen():
    c = _C(SHEET[3])
    c.h(0, 16, 0, SHEET[4]).h(0, 16, 15, SHEET[2])
    c.ps([(3, 4), (4, 5), (12, 3), (11, 4), (6, 11), (7, 12), (13, 12)], SHEET[2])
    return c.i


@_tex("bed_throw")
def _bed_throw():
    """Knitted throw over the foot of the bed."""
    c = _C(SHEET[3])
    for y in range(16):
        k = y % 4
        for x in range(16):
            if k == 0:
                c.p(x, y, BODY[3])
            elif k == 2:
                c.p(x, y, SHEET[2] if x % 2 else SHEET[3])
            else:
                c.p(x, y, SHEET[3] if x % 2 else SHEET[2])
    return c.i


_sprites("home_bed_props", pillowside="9999988888 8888777777", pillowend="99888 88777",
         pillowtop="8999999998 9999999998 9999899998 9999999988 8999998887 7888888877",
         lampshade="YYX XXW", lampface="YY YX")


def _bed_head(m):
    H, V = "home_laminate", "home_laminate_v"
    m.box([0, 0, 0], [2, 15, 2], V, skip=("down",))
    m.box([14, 0, 0], [16, 15, 2], V, skip=("down",))
    m.box([2, 14, 0], [14, 15, 2], H, skip=("west", "east"))
    m.box([2, 2, 0], [14, 14, 1.5], {"north": H, "down": H, "south": ("bed_headboard", [2, 0, 14, 12])})
    m.box([0, 2, 2], [16, 5, 16], {"up": V, "west": H, "east": H, "down": "home_navy"})
    m.box([1, 5, 1.5], [15, 9, 8], {"side": "bed_linen", "up": "bed_linen"}, skip=("south",))
    m.box([0.5, 5, 10], [15.5, 9, 16], {"west": "bed_blanket_side", "east": "bed_blanket_side",
                                        "up": "bed_blanket"})
    m.box([0.25, 5, 8], [15.75, 9.5, 10], "bed_linen", skip=("down",))
    m.box([3, 9, 2], [13, 11, 7.5], {"up": "@pillowtop", "north": "@pillowside", "south": "@pillowside",
                                     "west": "@pillowend", "east": "@pillowend"},
          rot=("x", 22.5, [8, 9, 7.5]))


def _bed_foot(m):
    H, V, B = "home_laminate", "home_laminate_v", "bed_blanket"
    m.box([0, 2, 0], [16, 5, 14], {"up": V, "west": H, "east": H, "down": "home_navy"})
    m.box([0, 0, 14], [2, 10, 16], V, skip=("down",))
    m.box([14, 0, 14], [16, 10, 16], V, skip=("down",))
    m.box([2, 9, 14], [14, 10, 16], H, skip=("west", "east"))
    m.box([2, 2, 14.5], [14, 9, 16], {"south": "home_laminate", "down": H, "north": H})
    m.box([0.5, 5, 0], [15.5, 9, 14], {"west": B + "_side", "east": B + "_side", "up": B, "south": B})
    m.box([0.25, 4.5, 6], [15.75, 9.25, 11], {"side": "bed_throw", "up": "bed_throw", "down": "bed_throw"})


def _bed_models(ctx):
    h = _M(ctx, "home_laminate")
    _bed_head(h)
    f = _M(ctx, "home_laminate")
    _bed_foot(f)
    i = _M(ctx, "home_laminate")
    i.off = (0, 0, -8)
    _bed_head(i)
    i.off = (0, 0, 8)
    _bed_foot(i)
    i.display = _display(0.5, ty=-1, tz=0, yaw=45, gui=0.47)
    return {"bed_head": h.json(), "bed_foot": f.json(), "bed_inventory": i.json()}


def _bed_state(ctx):
    return {"variants": {"facing=%s,occupied=%s,part=%s" % (f, o, p): _v(ctx, "bed_" + p, y)
                         for f, y in _ROT.items() for o in ("false", "true") for p in ("head", "foot")}}


_add("bed", _bed_models, _bed_state, paintable=True, item_model="bed_inventory",
     loot=half_loot("bed", "part", "head"), tags=("minecraft:beds",))


# =================================================================================================
# bedside_table
# =================================================================================================
@_tex("bedside_front", tint=True)
def _bedside_front():
    c = _C(PNT[2])
    c.b(2, 2, 14, 7, PNT, 2)
    return c.i


@_tex("bedside_side", tint=True)
def _bedside_side():
    c = _C(PNT[2])
    c.b(1, 2, 16, 14, PNT, 2)
    c.r(3, 4, 14, 12, PNT[2]).h(3, 14, 4, PNT[1]).v(3, 4, 12, PNT[1]).h(3, 14, 11, PNT[3]).v(13, 4, 12, PNT[3])
    return c.i


_sprites("home_bedside_props", bookA="EDDDDDC DCCCCCB", bookB="JIIIIIH IHHHHHG", bookC="XWWWWV WVVVVU",
         pages="999888 877777", padtop="ppppp pDDBp pBBBp pDBBp ppppp", letter="9998 9878 8777",
         sock="%$ $#", torch="jih fgf")


def _bedside_models(ctx):
    out = {}
    S, I, P, H, N = "bedside_side", "home_paint_in", "home_paint", "home_laminate", "home_navy"
    F = "bedside_front"
    for is_open in (False, True):
        m = _M(ctx, S)
        m.box([0, 14, 0], [16, 16, 16], H)
        m.box([2, 0, 2], [14, 2, 15], N, skip=("up",))
        m.box([1, 2, 1], [2, 14, 16], {"west": S, "north": P, "east": I, "south": S, "down": N})
        m.box([14, 2, 1], [15, 14, 16], {"east": S + "~", "north": P, "west": I, "south": S, "down": N})
        m.box([2, 2, 15], [14, 14, 16], {"north": I, "south": S, "down": N})
        m.box([2, 2, 1], [14, 3, 15], {"north": P, "up": H, "down": N})
        m.box([2, 8, 1], [14, 9, 15], {"north": P, "up": I, "down": I})
        # books lying in the open bay, one leaning
        m.box([6, 3, 3], [13, 4.5, 8], {"side": "@bookA", "up": "@bookA"})
        m.box([6.5, 4.5, 3.5], [12.5, 6, 8], {"side": "@bookC", "up": "@bookC"})
        m.box([3, 3, 3], [4.5, 7.5, 8], {"side": "@bookB", "up": "@bookB", "north": "@bookB"})
        dz = -5 if is_open else 0
        m.box([2, 9, 1 + dz], [14, 14, 2 + dz], {"north": F, "up": P, "down": P, "west": P, "east": P, "south": I})
        m.box([5, 11, dz], [11, 12, 1 + dz], "home_handle", skip=("south",))
        if is_open:
            m.box([2.5, 9.25, -3], [13.5, 9.75, 14], {"up": H, "down": H})
            m.box([2.5, 9.75, -3], [3, 13, 14], {"west": H, "east": H, "up": H})
            m.box([13, 9.75, -3], [13.5, 13, 14], {"west": H, "east": H, "up": H})
            m.box([7.5, 9.75, -2.5], [12.5, 10.5, 2.5], {"side": N, "up": "@padtop"})
            m.box([3.5, 9.75, -2.25], [6.5, 10.25, 0.75], {"side": "@letter", "up": "@letter"})
            m.box([4, 9.75, 1], [6, 11.5, 3], {"side": "@sock", "up": "@sock"})
        out["bedside_table_open" if is_open else "bedside_table"] = m.json()
    return out


_add("bedside_table", _bedside_models, _open_state("bedside_table"), paintable=True, item_model="bedside_table")


# =================================================================================================
# wardrobe
# =================================================================================================
@_tex("wardrobe_upper", tint=True)
def _wardrobe_upper():
    c = _C(PNT[2])
    for x0 in (0, 8):
        c.v(x0, 0, 16, PNT[3]).v(x0 + 7, 0, 16, PNT[0])
        for y in (3, 5, 7):                                          # louvres
            c.h(x0 + 2, x0 + 6, y, PNT[0]).h(x0 + 2, x0 + 6, y + 1, PNT[4])
        c.h(x0 + 2, x0 + 6, 10, PNT[1]).v(x0 + 2, 10, 16, PNT[1]).v(x0 + 5, 11, 16, PNT[4])
    return c.i


@_tex("wardrobe_lower", tint=True)
def _wardrobe_lower():
    c = _C(PNT[2])
    for x0 in (0, 8):
        c.v(x0, 0, 16, PNT[3]).v(x0 + 7, 0, 16, PNT[0])
        c.v(x0 + 2, 0, 12, PNT[1]).v(x0 + 5, 0, 12, PNT[4]).h(x0 + 2, x0 + 6, 11, PNT[4])
        c.h(x0, x0 + 8, 13, PNT[0])
    return c.i


@_tex("wardrobe_side", tint=True)
def _wardrobe_side():
    c = _C(PNT[2])
    c.v(0, 0, 16, PNT[3]).v(15, 0, 16, PNT[1]).v(4, 0, 16, PNT[1]).v(5, 0, 16, PNT[3]).v(11, 0, 16, PNT[1])
    c.v(12, 0, 16, PNT[3])
    return c.i


@_tex("wardrobe_mirror")
def _wardrobe_mirror():
    c = _C(PNT[1])
    c.r(1, 0, 7, 16, GLAC[3]).v(1, 0, 16, STEEL[1]).v(6, 0, 16, STEEL[3])
    for y in range(16):
        x = 2 + (19 - y) % 16
        for k in (0, 1):
            if 2 <= x + k <= 5:
                c.p(x + k, y, GLAC[4])
    return c.i


_sprites("home_clothes_a", suit="SRRRRRRQ SRRSRRQQ SRRjRRQQ RRRRRRQQ RRRRRRQP 99999998 RRRRRRQQ RRRRRRQP",
         coat="DCCCCCCB DCCCCCBB DCCBCCBB CCCBCCBA CCCBCCBA CCCBCBBA CCCBCBBA CCCBCBBA")
_sprites("home_clothes_low", suitlow="SRRRRRRQ SRRRRRRQ SRRRRRRQ SRRRRRRP 99999998 SRRRRRRQ RRRRRRQQ QQQQQQPP",
         suitlowf="RQ RQ RQ RQ 98 RQ RQ QP",
         dresslow="$$$#$##! $$$#$##! $$$#$##! $$$#$##! $$$#$##! %%%%%%%$ ########",
         dresslowf="$# $# $# $# $# %$ ##")
_sprites("home_clothes_mid",
         coatlow="CCCBCBBA CCCBCBBA CCCBCBBA CCCBCBBA CCCBCBBA CCCBCBBA CCCBCBBA CCBBBBBA CBBABAAA AAAAAAAA",
         coatlowf="CB CB CB CB CB CB CB CB BA AA")
_sprites("home_clothes_b", shirt="98888887 98888877 88888877 88888777 88888776 87878786",
         dress="%$$$$$$# %$$$$### $$$$$### $$$#$##! $$$#$##!", boot="srq rqq rrr", hatbox="nnmmm JIIIH mmmll mmllk",
         suitf="SR RQ Rj RQ RQ 98 RQ RQ", coatf="DC CB Cj CB CB CB CB BA", shirtf="98 87 87 87 87 76",
         dressf="%$ $# $# $# #!", hatboxtop="nmmm mJJl mJIl mllk")


def _wardrobe_half(m, upper, is_open=False, left=False, right=False):
    """left / right: joined on the viewer's left (east) / right (west)."""
    S, I, P, V, H, N = ("wardrobe_side", "home_paint_in", "home_paint", "home_laminate_v", "home_laminate",
                        "home_navy")
    D = "wardrobe_upper" if upper else "wardrobe_lower"
    y0, y1 = (0, 15) if upper else (2, 16)
    x0, x1 = (0 if right else 1), (16 if left else 15)
    if upper:
        m.box([0, 15, 0], [16, 16, 16], H)
    else:
        m.box([0, 0, 1], [16, 2, 16], N, skip=("up",) if not is_open else ())
    if not right:
        m.box([0, 0 if upper else 0, 0], [1, y1, 1], V, skip=() if not upper else ("up", "down"))
    if not left:
        m.box([15, 0, 0], [16, y1, 1], V, skip=() if not upper else ("up", "down"))
    body = {"west": S, "east": S + "~", "south": S}
    if not is_open:
        m.box([0, y0, 1], [16, y1, 16], body)
        e = {} if upper else {"down": P}
        m.box([x0, y0, 0], [8, y1, 1], dict(e, north=D))
        m.box([8, y0, 0], [x1, y1, 1], dict(e, north=D))
        for x in (6, 9):
            m.box([x, 0 if upper else 12, -1], [x + 1, 3 if upper else 16, 0], "home_handle", skip=("south",))
        return
    m.box([0, y0, 1], [1, y1, 16], {"west": S, "east": I, "north": P, "south": S})
    m.box([15, y0, 1], [16, y1, 16], {"east": S + "~", "west": I, "north": P, "south": S})
    m.box([1, y0, 15], [15, y1, 16], {"north": I, "south": S})
    W = "wardrobe_mirror"
    hh = y1 - y0
    w = {"up": P, "down": P, "north": P, "south": P}
    L = 8 - x0
    m.box([x0, y0, 1 - L], [x0 + 1, y1, 1], dict(w, west=(D, [8, 16 - y1, 8 + L, 16 - y0]), east=I))
    R = x1 - 8
    m.box([x1 - 1, y0, 1 - R], [x1, y1, 1], dict(w, east=(D, [8 - R, 16 - y1, 8, 16 - y0]),
                                                 west=(W, [0, 0, 8, hh])))
    if upper:
        m.box([1, 12, 7.5], [15, 13, 8.5], "home_handle", skip=("west", "east"))
        for x, wd, s, low in ((11.5, 2.5, "suit", 0), (8, 2.5, "coat", 0), (5, 2, "shirt", 2), (2, 2, "dress", 0)):
            m.box([x, low, 4], [x + wd, 11.5, 12], {"west": "@" + s, "east": "@" + s, "north": "@" + s + "f",
                                                    "south": "@" + s + "f", "up": "@" + s + "f", "down": "@" + s + "f"})
            m.box([x + wd / 2 - 0.5, 11.5, 7], [x + wd / 2 + 0.5, 14, 7.5], "home_handle", skip=("down",))
    else:
        m.box([1, 2, 1], [15, 3, 15], {"up": H, "north": H})
        for x, wd, s, low in ((11.5, 2.5, "suitlow", 8), (8, 2.5, "coatlow", 6), (2, 2, "dresslow", 9)):
            m.box([x, low, 4], [x + wd, 16, 12], {"west": "@" + s, "east": "@" + s, "north": "@" + s + "f",
                                                  "south": "@" + s + "f", "down": "@" + s + "f"})
        for x in (11.5, 9):
            m.box([x, 3, 3], [x + 2, 4.5, 8], {"side": "@boot", "up": "@boot"})
            m.box([x, 4.5, 5.5], [x + 2, 6, 8], {"side": "@boot", "up": N}, skip=("down",))
        m.box([2, 3, 3.5], [7, 7, 8.5], {"side": "@hatbox", "up": "@hatboxtop"})


def _wardrobe_suffix(o, le, r):
    return ("_open" if o else "") + ("_l" if le else "") + ("_r" if r else "")


_LR = [(a, b) for a in (False, True) for b in (False, True)]


def _wardrobe_models(ctx):
    return _tall_models(ctx, "wardrobe", _wardrobe_half, "wardrobe_side",
                        [(_wardrobe_suffix(o, le, r), {"is_open": o, "left": le, "right": r})
                         for o in (False, True) for le, r in _LR])


def _wardrobe_state(ctx):
    return {"variants": {"facing=%s,half=%s,left=%s,open=%s,right=%s" % (f, h, _tf(le), _tf(o), _tf(r)):
                         _v(ctx, "wardrobe_%s%s" % (h, _wardrobe_suffix(o, le, r)), y)
                         for f, y in _ROT.items() for h in ("lower", "upper") for o in (False, True)
                         for le, r in _LR}}


_add("wardrobe", _wardrobe_models, _wardrobe_state, paintable=True, item_model="wardrobe_inventory",
     loot=half_loot("wardrobe", "half", "lower"))


# =================================================================================================
# rug
# =================================================================================================
@_tex("rug_field", tint=True)
def _rug_field():
    """Lozenges with a small star; 16 px repeat, so any size of rug runs on."""
    c = _C(PNT[2])
    for y in range(16):
        for x in range(16):
            d = abs(x - 7.5) + abs(y - 7.5)
            if 7.4 < d < 8.6:
                c.p(x, y, PNT[0])
            elif d > 14.5 or d < 1.5:
                c.p(x, y, PNT[0])
            elif 3.4 < d < 4.6:
                c.p(x, y, PNT[4])
            elif d < 7.4:
                c.p(x, y, PNT[3] if (x + y) % 2 else PNT[2])
            else:
                c.p(x, y, PNT[1] if (x + y) % 2 else PNT[2])
    return c.i


@_tex("rug_edge", tint=True)
def _rug_edge():
    c = _C(PNT[1])
    for i in range(0, 16, 2):
        for j in range(16):
            c.p(i + j % 2, j, PNT[0])
    return c.i


@_tex("rug_band")
def _rug_band():
    c = _C(SUN[3])
    for i in range(16):
        for j in range(16):
            if (i + j) % 4 == 0:
                c.p(i, j, SUN[2])
    return c.i


def _rug_models(ctx):
    out = {}
    for mask in range(16):
        m = _M(ctx, "rug_field")
        e, b = {"side": "rug_edge", "up": "rug_edge", "down": "rug_edge"}, {"up": "rug_band", "down": "rug_edge"}
        b.update(side="rug_band")
        _ring(m, mask, 1, 0, 1, e, e)
        x0, z0, x1, z1 = _ring(m, mask, 1, 0, 1, b, b, inset=1)
        m.box([x0, 0, z0], [x1, 1, z1], {"side": "rug_edge", "up": "rug_field", "down": "rug_edge"})
        out["rug_f%d" % mask] = m.json()
    return out


def _rug_state(ctx):
    return {"variants": {",".join("%s=%s" % kv for kv in sorted(_joined_when(k).items())): _v(ctx, "rug_f%d" % k)
                         for k in range(16)}}


_add("rug", _rug_models, _rug_state, paintable=True, item_model="rug_f15")


# =================================================================================================
# Recipes: vanilla and Neroland Core ingredients only
# =================================================================================================
_I, _P, _W, _CH = "minecraft:iron_ingot", "#minecraft:planks", "#minecraft:wool", "minecraft:chest"
_ST = "minecraft:stick"
attach_recipes(BLOCKS, {
    "kitchen_counter": shaped("kitchen_counter", 2, ["SSS", "PIP", "PPP"], S="minecraft:smooth_stone_slab", P=_P, I=_I),
    "wall_cupboard": shaped("wall_cupboard", 1, ["PPP", "ICI"], P=_P, I=_I, C=_CH),
    "crew_fridge": shaped("crew_fridge", 1, ["III", "GCG", "IRI"], I=_I, G="minecraft:glass_pane", C=_CH,
                          R="minecraft:redstone"),
    "dining_table": shaped("dining_table", 2, ["PPP", "I I", "S S"], P=_P, I=_I, S=_ST),
    "dining_chair": shaped("dining_chair", 2, ["S ", "WP", "SS"], S=_ST, W=_W, P=_P),
    "tableware": shaped("tableware", 2, ["B B", " B "], B="minecraft:brick"),
    "bed": shaped("bed", 1, ["S S", "PBP"], S=_ST, P=_P, B="#minecraft:beds"),
    "bedside_table": shaped("bedside_table", 1, ["PPP", "ICI", "S S"], P=_P, I=_I, C=_CH, S=_ST),
    "wardrobe": shaped("wardrobe", 1, ["PPP", "ICI", "PCP"], P=_P, I=_I, C=_CH),
    "rug": shaped("rug", 4, ["WWW", "TTT"], W=_W, T="minecraft:string"),
})
