"""
Furniture, cabin half (14 blocks) -- soft furnishings, tables, wall pieces, lab ware and the wet cell.

The other ten furniture blocks are in furniture_home.py. Both share one blockstate contract with the Java
blocks (content/block/furniture); models are drawn facing NORTH, `facing` is the side the front looks at, the
wall is at z=16 and a viewer's left is EAST.

  curtain          axis=x|z, open, pos_link, neg_link, up (the same curtain above: no rail then)
  sofa             facing, shape (stairs shape of the back), left, right
  low_table        north, east, south, west (joined sides)
  shelf            facing, look=books|models|plants|empty
  floor_lamp       half, lit                           chroma glow in the upper half
  picture          facing, look=eight scenes
  microscope       facing
  glassware        facing, look=flasks|test_tubes|burner|samples
  whiteboard       facing, left, right, look=formulas|star_map|rocket|blank
  folding_table    facing, open
  overhead_locker  facing, open, left, right
  wash_unit        facing, half, running
  shower           facing, half, running
  toilet           facing, open

Paint: a face spec ending in "!" takes the block's paint (tintindex 0). Painted textures use the near-white
ramps below, so NATURAL shows clean ceramic or linen and every dye stays clear; trim is never painted.

Two-block pieces have an `_inventory` model with both halves. Nothing here shows through softly: every glass
and water texture is cutout.
"""
from ._kit import (Block, animate, attach_recipes, det, half_loot, lerp, ramp, ramp5,
                   shaped)
from .lab_habitat import (ALL4, ALLOY, AMBER, BODY, CER, CIND, CUTOUT, GLAC, GREEN, MARS, NYX, PLASMA, SOIL,
                          STATION, STEEL, _C, _EDGE, _duv, _M, _ROT, _tf, _variant)

COLLECTION = "furniture_cabin"

# Painted ramps (0 occlusion .. 4 glint): bright and nearly neutral, so that a dye multiplies cleanly.
PAINT = [(126, 134, 154), (170, 180, 198), (210, 218, 231), (231, 237, 245), (247, 250, 253)]
LINEN = [(138, 143, 158), (176, 182, 194), (207, 212, 221), (226, 230, 236), (243, 245, 249)]
WHITE = ramp5((226, 233, 242))
GLOW = [(190, 204, 222), (208, 220, 234), (224, 234, 244), (238, 245, 250), (250, 252, 254)]
INK = (38, 52, 92)
VOID = ramp("void_crystal")
SPACE = [(8, 11, 30), (14, 19, 46), (24, 32, 72), (42, 54, 108)]

TEXTURES = {}
BLOCKS = []


def _tex(tid, *args):
    def deco(fn):
        TEXTURES[tid] = (lambda: fn(*args)) if args else fn
        return fn
    return deco


class _F(_M):
    """_M plus: "tid!" faces take the paint, and `spin`=(axis, angle, origin) turns an element about any axis."""

    def box(self, f, t, faces, tint=False, emit=0, rot=None, spin=None):
        plain, painted = {}, set()
        for name, spec in faces.items():
            uv = None
            if isinstance(spec, tuple):
                spec, uv = spec
            if spec.endswith("!"):
                painted.add(name)
                spec = spec[:-1]
            plain[name] = (spec, uv or _clip(_duv(name, f, t)))
        super().box(f, t, plain, tint=tint, emit=emit, rot=rot)
        e = self.els[-1]
        for name in painted:
            e["faces"][name]["tintindex"] = 0
        if spin:
            axis, angle, origin = spin
            e["rotation"] = {"origin": list(origin), "axis": axis, "angle": angle}
            for face in e["faces"].values():
                face.pop("cullface", None)
        return self

    def prop(self, f, t, colour, faces=(*ALL4, "up"), spin=None):
        """A small thing in one colour of the prop sheet."""
        i = _PROPS.index(colour)
        u, v = i % 4 * 4, i // 4 * 4
        d = [t[k] - f[k] for k in range(3)]
        size = {"up": (d[0], d[2]), "down": (d[0], d[2]), "north": (d[0], d[1]), "south": (d[0], d[1]),
                "west": (d[2], d[1]), "east": (d[2], d[1])}
        return self.box(f, t, {n: ("cabin_props", [u, v, u + min(4, size[n][0]), v + min(4, size[n][1])])
                               for n in faces}, spin=spin)


def _clip(uv):
    """Boxes that reach past the block take their texture from the near end of it."""
    u0, v0, u1, v1 = uv
    for lo, hi in ((0, 2), (1, 3)):
        a, b = (u0, u1) if lo == 0 else (v0, v1)
        shift = -a if a < 0 else (16 - b if b > 16 else 0)
        if lo == 0:
            u0, u1 = a + shift, b + shift
        else:
            v0, v1 = a + shift, b + shift
    return [u0, v0, u1, v1]


class _Probe:
    """Stands in for the kit's context to ask a model function which textures it uses."""

    @staticmethod
    def tex(tid):
        return tid

    model = tex


def _block(bid, name, models, state, item=None, **kw):
    used = set()
    for m in models(_Probe()).values():
        used |= set(m["textures"].values())
    BLOCKS.append(Block(bid, shape="custom", name=name, textures={t: t for t in sorted(used)}, model=models,
                        blockstate=state, item_model=item or bid, **kw))


def _gui(model, scale, y=0.0, turn=225, hand=None, rx=30):
    """Display transforms for tall or flat pieces (the rest keep the block pose)."""
    hand = hand or scale * 0.62
    model["display"] = {
        "gui": {"rotation": [rx, turn, 0], "translation": [0, y, 0], "scale": [scale] * 3},
        "ground": {"rotation": [0, 0, 0], "translation": [0, 3, 0], "scale": [hand * 0.7] * 3},
        "fixed": {"rotation": [0, 180, 0], "translation": [0, y * 0.8, 0], "scale": [scale * 0.8] * 3},
        "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 2.5, 0], "scale": [hand] * 3},
        "firstperson_righthand": {"rotation": [0, 45, 0], "translation": [0, y * 0.5, 0], "scale": [hand] * 3},
        "firstperson_lefthand": {"rotation": [0, 225, 0], "translation": [0, y * 0.5, 0], "scale": [hand] * 3},
    }
    return model


def _stack(lower, upper):
    """Both halves of a two-block piece in one model, for the item."""
    out = {"parent": "minecraft:block/block", "textures": {**upper["textures"], **lower["textures"]},
           "elements": []}
    for dy, half in ((0, lower), (16, upper)):
        for e in half["elements"]:
            e = dict(e, **{"from": [e["from"][0], e["from"][1] + dy, e["from"][2]],
                           "to": [e["to"][0], e["to"][1] + dy, e["to"][2]]})
            if "rotation" in e:
                o = e["rotation"]["origin"]
                e["rotation"] = dict(e["rotation"], origin=[o[0], o[1] + dy, o[2]])
            e["faces"] = {n: {k: v for k, v in fc.items() if k != "cullface"} for n, fc in e["faces"].items()}
            out["elements"].append(e)
    if "render_type" in lower or "render_type" in upper:
        out["render_type"] = CUTOUT
    return out


def _all(tid):
    return {n: tid for n in _EDGE}


def _facing(ctx, pick, *props):
    """Variants for `facing` plus every combination of `props` = (name, values); pick(**values) -> model."""
    out, combos = {}, [{}]
    for name, values in props:
        combos = [dict(c, **{name: v}) for c in combos for v in values]
    for face, y in _ROT.items():
        for c in combos:
            key = ",".join("%s=%s" % kv for kv in sorted([("facing", face), *c.items()]))
            out[key] = _variant(ctx, pick(**c), y)
    return {"variants": out}


TF = ("false", "true")
T, D, P = "cabin_steel", "cabin_dark", "cabin_paint"


# =================================================================================================
# Shared textures
# =================================================================================================
@_tex("cabin_steel")
def _steel():
    c = _C(STEEL[2])
    for y in range(0, 16, 4):
        c.h(0, 16, y, lerp(STEEL[2], STEEL[3], 0.45)).h(0, 16, y + 3, lerp(STEEL[1], STEEL[2], 0.82))
    return c.w("cabin_steel", [lerp(STEEL[2], k, 0.35) for k in STEEL], 0.03)


@_tex("cabin_dark")
def _dark():
    c = _C(BODY[3])
    for y in range(0, 16, 4):
        c.h(0, 16, y, BODY[4]).h(0, 16, y + 3, BODY[2])
    return c.w("cabin_dark", BODY, 0.05)


@_tex("cabin_paint")
def _paint():
    c = _C(PAINT[3])
    for y in range(0, 16, 8):
        c.h(0, 16, y, PAINT[4])
    return c.w("cabin_paint", PAINT[1:] + [PAINT[4]], 0.04)


@_tex("cabin_ceramic")
def _ceramic():
    c = _C(WHITE[3])
    c.h(0, 16, 0, WHITE[4]).h(0, 16, 15, WHITE[2])
    return c.w("cabin_ceramic", WHITE, 0.03)


_PROPS = ["red", "amber", "cream", "green", "teal", "cyan", "blue", "violet",
          "clay", "leaf", "white", "steel", "navy", "rose", "soil", "sand"]
_PROP_RGB = {"red": (196, 62, 58), "amber": (232, 160, 58), "cream": (236, 226, 202), "green": (86, 158, 92),
             "teal": (44, 138, 150), "cyan": (96, 204, 222), "blue": (62, 98, 184), "violet": (132, 86, 190),
             "clay": (186, 104, 72), "leaf": (72, 146, 74), "white": (232, 238, 246), "steel": (152, 184, 210),
             "navy": (44, 58, 92), "rose": (216, 120, 150), "soil": (84, 58, 62), "sand": (206, 172, 122)}


@_tex("cabin_props")
def _props():
    c = _C()
    for i, name in enumerate(_PROPS):
        x, y, b = i % 4 * 4, i // 4 * 4, _PROP_RGB[name]
        lo, hi = lerp(b, (18, 24, 52), 0.28), lerp(b, (250, 252, 255), 0.3)
        c.r(x, y, x + 4, y + 4, b).h(x, x + 4, y, hi).h(x, x + 4, y + 3, lo).v(x + 3, y + 1, y + 4, lo)
    return c.i


# =================================================================================================
# curtain -- pleated cloth in the middle of the block, hung from a steel rail with sliders
# =================================================================================================
@_tex("curtain_cloth")
def _curtain_cloth():
    c = _C(LINEN[3])
    for x in range(0, 16, 4):                      # two pleats forward, two back
        c.v(x, 0, 16, LINEN[3]).v(x + 1, 0, 16, LINEN[4])
        c.v(x + 2, 0, 16, LINEN[2]).v(x + 3, 0, 16, LINEN[1])
    for x, y in ((1, 3), (5, 11), (9, 7), (13, 15)):
        c.p(x, y, LINEN[3]).p(x + 1, (y + 5) % 16, LINEN[3])
    return c.i


@_tex("curtain_tape")
def _curtain_tape():
    c = _C(LINEN[2])
    for x in range(16):
        c.p(x, 0, LINEN[3]).p(x, 1, LINEN[1])
    return c.i


def _pleats(m, x0, x1, step, top, z, deep):
    """Strips standing forward and back in turn; each shows its front, its back and the sides of its fold."""
    cloth = "curtain_cloth!"
    n = int(round((x1 - x0) / step))
    for i in range(n):
        a = x0 + i * step
        dz = 0 if i % 2 == 0 else deep
        m.box([a, 0, z + dz], [a + step, top, z + dz + 1.5],
              {"north": cloth, "south": cloth, "west": cloth, "east": cloth, "down": "curtain_tape!",
               "up": "curtain_tape!"})


def _curtain_models(ctx):
    out = {}
    for up in (0, 1):
        top = 16 if up else 14
        for p in (0, 1):                           # p / n = linked at the +x / -x end
            for n in (0, 1):
                closed, opened = _F(ctx, "curtain_cloth", CUTOUT), _F(ctx, "curtain_cloth", CUTOUT)
                for m in (closed, opened):
                    if not up:
                        x0, x1 = (0 if n else 0.5), (16 if p else 15.5)
                        faces = {"north": T, "south": T, "up": T, "down": T}
                        if not n:
                            faces["west"] = T
                        if not p:
                            faces["east"] = T
                        m.box([x0, 14, 7.25], [x1, 15, 8.75], faces)
                        m.box([7.5, 15, 7.5], [8.5, 16, 8.5], {k: D for k in ALL4})
                        if not n:
                            m.box([0, 14, 6.5], [0.5, 15.5, 9.5], _all(D))
                        if not p:
                            m.box([15.5, 14, 6.5], [16, 15.5, 9.5], _all(D))
                _pleats(closed, 0, 16, 2, top, 6.75, 1)
                for linked, x0 in ((n, 0.5), (p, 10.5)):
                    if linked:
                        continue
                    _pleats(opened, x0, x0 + 5, 1, top, 6.25, 1.75)
                    if not up:
                        opened.box([x0 - 0.2, 2.5, 6], [x0 + 5.2, 3.5, 9.75], _all("cabin_tie"))
                out["curtain_closed_%d%d%d" % (p, n, up)] = closed.json()
                out["curtain_open_%d%d%d" % (p, n, up)] = opened.json()
    for m in out.values():
        m.pop("render_type")
    inv = dict(out["curtain_open_000"])
    out["curtain_inventory"] = inv
    return out


@_tex("cabin_tie")
def _tie():
    c = _C(ALLOY[2])
    for y in range(0, 16, 2):
        c.h(0, 16, y, ALLOY[3])
    return c.i


def _curtain_state(ctx):
    v = {}
    for axis, y in (("x", 0), ("z", 90)):          # a quarter turn carries +x to +z
        for is_open in TF:
            for n in TF:
                for p in TF:
                    for up in TF:
                        name = "curtain_%s_%d%d%d" % ("open" if is_open == "true" else "closed",
                                                      p == "true", n == "true", up == "true")
                        v["axis=%s,neg_link=%s,open=%s,pos_link=%s,up=%s" % (axis, n, is_open, p, up)] = \
                            _variant(ctx, name, y)
    return {"variants": v}


_block("curtain", "Curtain", _curtain_models, _curtain_state, "curtain_inventory", paintable=True)


# =================================================================================================
# sofa -- plinth on steel feet, cushions with real gaps, back and armrests
# =================================================================================================
def _sofa_cloth(seam):
    c = _C(LINEN[3])
    for y in range(16):
        for x in range(16):
            if (x + y * 3) % 7 == 0:
                c.p(x, y, LINEN[2] if det("sofa", x, y) < 0.5 else LINEN[4])
    if seam:
        c.h(0, 16, 0, LINEN[4]).h(0, 16, 15, LINEN[1])
        c.v(0, 0, 16, LINEN[2]).v(15, 0, 16, LINEN[2])
    return c.i


TEXTURES["sofa_cloth"] = lambda: _sofa_cloth(False)


@_tex("sofa_cushion")
def _sofa_cushion():
    """Edges of a cushion, stretched over whatever size it has: border one pixel, buttons in the middle."""
    c = _C(LINEN[3])
    c.r(1, 1, 15, 15, LINEN[3]).h(0, 16, 0, LINEN[4]).v(0, 0, 16, LINEN[4])
    c.h(0, 16, 15, LINEN[1]).v(15, 0, 16, LINEN[1]).h(1, 15, 14, LINEN[2]).v(14, 1, 15, LINEN[2])
    for y in range(2, 14, 3):
        for x in range(2 + y % 2, 14, 4):
            c.p(x, y, LINEN[2] if (x + y) % 3 else LINEN[4])
    return c.i


def _cushion(m, f, t):
    """One cushion: every face shows the border of the cushion texture at its own edges."""
    def uv(w, h):
        return [0, 0, 16, 16] if w > 8 and h > 8 else [0, 16 - h, 16, 16] if w > 8 else [16 - w, 16 - h, 16, 16]
    dx, dy, dz = (t[i] - f[i] for i in range(3))
    s = "sofa_cushion!"
    m.box(f, t, {"north": (s, uv(dx, dy)), "south": (s, uv(dx, dy)), "west": (s, uv(dz, dy)),
                 "east": (s, uv(dz, dy)), "up": (s, uv(dx, dz)), "down": (s, uv(dx, dz))})


def _sofa_base(m, x0=0.0, z0=1.0):
    m.box([x0, 1, z0], [16, 3, 16], _all("sofa_plinth"))


@_tex("sofa_plinth")
def _sofa_plinth():
    c = _C(BODY[3])
    c.h(0, 16, 12, BODY[4])
    c.h(0, 16, 13, ALLOY[2]).h(0, 16, 14, BODY[1])
    for x in range(1, 16, 4):
        c.p(x, 13, ALLOY[3])
    return c.w("sofa_plinth", BODY, 0.04)


def _feet(m, spots):
    for x, z in spots:
        m.box([x, 0, z], [x + 1.5, 1, z + 1.5], _all(T))


S = "sofa_cloth!"


def _sofa_models(ctx):
    out = {}
    for left in (0, 1):                            # left = EAST (+x)
        for right in (0, 1):
            m = _F(ctx, "sofa_cloth")
            _sofa_base(m)
            x0, x1 = (0 if right else 3), (16 if left else 13)
            _cushion(m, [x0 + 0.2, 3, 0.5], [x1 - 0.2, 7, 11.4])
            _cushion(m, [x0 + 0.2, 7, 10.6], [x1 - 0.2, 15, 13.6])
            m.box([0, 3, 13.6], [16, 13.5, 16], _all(S))
            if not right:
                _arm(m, 0)
                _feet(m, ((0.75, 1.5), (0.75, 13.5)))
            if not left:
                _arm(m, 13)
                _feet(m, ((13.75, 1.5), (13.75, 13.5)))
            out["sofa_%d%d" % (left, right)] = m.json()
    for hand in ("left", "right"):
        m = _F(ctx, "sofa_cloth")                  # inner: back along the south and one side
        _sofa_base(m, 0, 0)
        _cushion(m, [0.2, 3, 0.2], [11.4, 7, 11.4])
        _cushion(m, [0.2, 7, 10.6], [10.4, 15, 13.6])
        _cushion(m, [10.6, 7, 0.2], [13.6, 15, 13.6])
        m.box([0, 3, 13.6], [16, 13.5, 16], _all(S))
        m.box([13.6, 3, 0], [16, 13.5, 13.6], {k: S for k in ("west", "east", "north", "up")})
        _feet(m, ((13.5, 13.5),))
        out["sofa_inner_" + hand] = m.json()
        m = _F(ctx, "sofa_cloth")                  # outer: only the corner post of the back is tall
        m.box([1, 1, 1], [16, 3, 16], _all("sofa_plinth"))
        _cushion(m, [0.5, 3, 0.5], [15.8, 7, 15.8])
        _cushion(m, [10.6, 7, 10.6], [13.6, 15, 13.6])
        m.box([13.6, 7, 13.6], [16, 13.5, 16], _all(S))
        m.box([10.6, 7, 13.6], [13.6, 15, 16], _all(S))
        m.box([13.6, 7, 10.6], [16, 15, 13.6], _all(S))
        _feet(m, ((1.5, 1.5),))
        out["sofa_outer_" + hand] = m.json()
    for kind in ("inner", "outer"):
        out["sofa_%s_right" % kind] = _mirror(out["sofa_%s_left" % kind])
    return out


def _mirror(model):
    """The same model seen in a mirror across x."""
    swap = {"west": "east", "east": "west"}
    out = dict(model, elements=[])
    for e in model["elements"]:
        f, t = e["from"], e["to"]
        faces = {}
        for n, fc in e["faces"].items():
            fc = dict(fc, uv=[fc["uv"][2], fc["uv"][1], fc["uv"][0], fc["uv"][3]])
            if "cullface" in fc:
                fc["cullface"] = swap.get(fc["cullface"], fc["cullface"])
            faces[swap.get(n, n)] = fc
        out["elements"].append(dict(e, **{"from": [16 - t[0], f[1], f[2]], "to": [16 - f[0], t[1], t[2]],
                                          "faces": faces}))
    return out


def _arm(m, x):
    m.box([x, 3, 0.5], [x + 3, 9.5, 13.6], {k: S for k in ALL4})
    m.box([x - (0 if x == 0 else 0.25), 9.5, 0.25], [x + 3 + (0.25 if x == 0 else 0), 10.5, 13.6],
          {k: "sofa_trim" for k in ("north", "west", "east", "up", "down")})


@_tex("sofa_trim")
def _sofa_trim():
    c = _C(BODY[4])
    c.v(0, 0, 16, BODY[3]).v(2, 0, 16, BODY[3]).v(13, 0, 16, BODY[3]).v(15, 0, 16, BODY[3])
    return c.w("sofa_trim", BODY, 0.05)


def _sofa_state(ctx):
    def pick(shape, left, right):
        if shape == "straight":
            return "sofa_%d%d" % (left == "true", right == "true")
        return "sofa_" + shape
    return _facing(ctx, pick, ("shape", ("straight", "inner_left", "inner_right", "outer_left", "outer_right")),
                   ("left", TF), ("right", TF))


_block("sofa", "Sofa", _sofa_models, _sofa_state, "sofa_00", paintable=True)


# =================================================================================================
# low_table -- painted top in a steel rim; the rim and the legs stop where tables join
# =================================================================================================
@_tex("low_table_top")
def _low_table_top():
    c = _C(PAINT[3])
    c.h(0, 16, 0, PAINT[2]).v(0, 0, 16, PAINT[2])
    c.r(4, 4, 12, 12, PAINT[2]).r(5, 5, 11, 11, PAINT[3])
    for a, b in ((4, 4), (11, 4), (4, 11), (11, 11)):
        c.p(a, b, PAINT[3])
    c.h(6, 10, 7, PAINT[4]).h(6, 10, 9, PAINT[2])
    for a, b in ((2, 2), (13, 2), (2, 13), (13, 13)):
        c.p(a, b, PAINT[1])
    return c.w("low_table_top", PAINT, 0.03)


def _low_table_models(ctx):
    out = {}
    for n in (0, 1):
        for e in (0, 1):
            for s in (0, 1):
                for w in (0, 1):
                    m = _F(ctx, "low_table_top")
                    x0, x1, z0, z1 = (0 if w else 1), (16 if e else 15), (0 if n else 1), (16 if s else 15)
                    m.box([x0, 5, z0], [x1, 7, z1], {"up": "low_table_top!", "down": D})
                    if not n:
                        m.box([0, 5, 0], [16, 7, 1], _all(T))
                    if not s:
                        m.box([0, 5, 15], [16, 7, 16], _all(T))
                    if not w:
                        m.box([0, 5, z0], [1, 7, z1], {k: T for k in ("west", "east", "up", "down")})
                    if not e:
                        m.box([15, 5, z0], [16, 7, z1], {k: T for k in ("west", "east", "up", "down")})
                    m.box([x0 + (0 if w else 1), 4, z0 + (0 if n else 1)],
                          [x1 - (0 if e else 1), 5, z1 - (0 if s else 1)], _all(D))
                    for free, x, z in ((not (n or w), 1, 1), (not (n or e), 13, 1), (not (s or w), 1, 13),
                                       (not (s or e), 13, 13)):
                        if free:
                            m.box([x, 1, z], [x + 2, 5, z + 2], {k: P + "!" for k in ALL4})
                            m.box([x - 0.25, 0, z - 0.25], [x + 2.25, 1, z + 2.25], _all(D))
                    out["low_table_%d%d%d%d" % (n, e, s, w)] = m.json()
    _gui(out["low_table_0000"], 0.625, 2.0)
    return out


def _low_table_state(ctx):
    v = {}
    for n in TF:
        for e in TF:
            for s in TF:
                for w in TF:
                    v["east=%s,north=%s,south=%s,west=%s" % (e, n, s, w)] = _variant(
                        ctx, "low_table_%d%d%d%d" % tuple(q == "true" for q in (n, e, s, w)))
    return {"variants": v}


_block("low_table", "Low Table", _low_table_models, _low_table_state, "low_table_0000", paintable=True)


# =================================================================================================
# shelf -- two painted boards on steel uprights, with four fillings
# =================================================================================================
@_tex("shelf_board")
def _shelf_board():
    c = _C(PAINT[3])
    for y in (0, 3, 8, 13):
        c.h(0, 16, y, PAINT[4])
    for y in (2, 7, 12, 15):
        c.h(0, 16, y, PAINT[2])
    c.v(15, 0, 16, PAINT[2])
    return c.w("shelf_board", PAINT, 0.03)


@_tex("shelf_edge")
def _shelf_edge():
    c = _C(PAINT[3])
    for y in range(16):
        c.h(0, 16, y, PAINT[4] if y % 2 == 0 else PAINT[2])
    return c.i


def _shelf_frame(m):
    edge = "shelf_edge!"
    for y in (2, 9):
        m.box([0, y, 9], [16, y + 1, 15], {"up": "shelf_board!", "down": "shelf_board!", "north": edge,
                                          "west": edge, "east": edge, "south": edge})
        for x in (2.5, 12.5):
            m.box([x, y - 1, 11], [x + 1, y, 15], {k: D for k in ("north", "west", "east", "down")})
    for x in (2.5, 12.5):
        m.box([x, 0.5, 15], [x + 1, 15.5, 16], _all(T))


# x from the viewer's left (east), width, height, colour
_ROW_LOW = ((15.5, 1.5, 5.5, "teal"), (14, 1, 5, "cream"), (13, 2, 5.5, "navy"), (11, 1, 4.5, "amber"),
            (10, 1.5, 5, "teal"), (4.5, 1.5, 5, "red"), (3, 1, 5.5, "cream"), (2, 1.5, 5, "blue"))
_ROW_HIGH = ((12, 1, 5, "violet"), (11, 1.5, 5.5, "cream"), (9.5, 1, 4.5, "green"), (8.5, 2, 5.5, "blue"),
             (6.5, 1, 5, "amber"), (5.5, 1.5, 5.5, "teal"), (4, 1, 4.5, "red"))


def _book(m, x, w, h, y, colour):
    m.prop([x - w, y, 10.5], [x, y + h, 14.5], colour)
    if w >= 1.5:
        m.box([x - w, y + h - 1.5, 10.4], [x, y + h - 1, 10.5], {"north": ("cabin_props", [8, 0.5, 8 + w, 1])})


def _shelf_books(m):
    for row, y in ((_ROW_LOW, 3), (_ROW_HIGH, 10)):
        for x, w, h, colour in row:
            _book(m, x, w, h, y, colour)
    m.prop([5, 3, 10.5], [8.25, 4, 14.5], "green")            # two lying flat with a model moon on top
    m.prop([5.25, 4, 10.75], [8, 4.75, 14.25], "cream")
    m.prop([5.75, 4.75, 11.5], [7.5, 6.5, 13.25], "sand")
    m.prop([1, 10, 11], [2.5, 11.5, 12.5], "clay")
    m.prop([0.9, 11.5, 10.9], [2.6, 13, 12.6], "leaf")


def _shelf_things(m):
    # a rocket on its stand
    m.prop([11, 10, 10.5], [14, 10.5, 13.5], "navy")
    m.prop([11.75, 11, 11.25], [13.25, 14.5, 12.75], "white")
    m.prop([12, 14.5, 11.5], [13, 15.5, 12.5], "red")
    m.prop([11, 10.5, 11.75], [14, 12, 12.25], "red")
    m.prop([12.25, 10.5, 10.5], [12.75, 11.9, 13.5], "red")
    m.prop([12.25, 12.75, 11.1], [12.75, 13.25, 11.25], "cyan", ("north", "up"))
    # a ringed planet
    m.prop([3.25, 10, 11], [5.75, 10.5, 13.5], "navy")
    m.prop([4.25, 10.5, 12], [4.75, 11.5, 12.5], "steel")
    m.prop([3, 11.5, 10.75], [6, 14.5, 13.75], "amber", (*ALL4, "up", "down"))
    m.box([1.75, 12.85, 10.5], [7.25, 13.15, 14], {k: ("cabin_steel", [0, 4, 8, 8]) for k in ("up", "down")}
          | {k: ("cabin_steel", [0, 4, 8, 4.5]) for k in ALL4}, spin=("z", 22.5, [4.5, 13, 12.25]))
    # a lander on the lower board, a sample rock and a small satellite
    m.prop([11, 5, 10.75], [14, 7, 13.75], "amber", (*ALL4, "up", "down"))
    m.prop([11.75, 7, 11.5], [13.25, 8, 13], "steel")
    for x in (10.5, 14):
        for z in (10.25, 13.75):
            m.prop([x, 3, z], [x + 0.5, 6, z + 0.5], "steel")
    m.prop([6.5, 3, 11], [9, 3.5, 13.5], "navy")
    m.prop([6.75, 3.5, 11.25], [8.75, 5.5, 13.25], "violet")
    m.prop([2, 3, 11.5], [4, 3.5, 13.5], "navy")
    m.prop([2.75, 3.5, 12.25], [3.25, 5, 12.75], "steel")
    m.prop([2.25, 5, 11.75], [3.75, 6.5, 13.25], "white", (*ALL4, "up", "down"))
    m.prop([0.5, 5.25, 12.25], [2.25, 6.25, 12.5], "blue", (*ALL4, "up", "down"))
    m.prop([3.75, 5.25, 12.25], [5.5, 6.25, 12.5], "blue", (*ALL4, "up", "down"))


def _leafy(seed, tall, r, flowers=None):
    c = _C()
    for x in range(1, 15):
        h = int(tall * (1 - abs(x - 7.5) / 11.0) + 3 * det(seed, x))
        bend = 1 if det(seed, "b", x) < 0.5 else -1
        for k in range(h):
            if k > 2 or abs(x - 7.5) < 4:
                c.p(max(0, min(15, x + (bend if k > h * 0.65 else 0))), 15 - k, r[1 + min(3, k * 4 // max(1, h))])
        if flowers and h > 4 and x % 3 == 1:
            c.p(max(0, min(15, x + bend)), 15 - h, flowers[4]).p(x, 16 - h, flowers[3])
    return c.i


TEXTURES["shelf_plant_fern"] = lambda: _leafy("fern", 13, GREEN)
TEXTURES["shelf_plant_bloom"] = lambda: _leafy("bloom", 11, GREEN, NYX)


@_tex("shelf_plant_vine")
def _vine():
    c = _C()
    for x in range(1, 16, 2):
        n = 5 + int(10 * det("vine", x))
        for y in range(n):
            c.p(x, y, GREEN[2 + (y % 3 == 0)])
            if y % 3 == 1:
                c.p(x + (1 if y % 2 else -1), y, GREEN[3])
        c.p(x, n, GREEN[4])
    return c.i


def _pot(m, x, y, w, colour, plant, size):
    z = 12 - w / 2
    m.prop([x - w / 2, y, z], [x + w / 2, y + w * 0.7, z + w], colour)
    m.prop([x - w / 2 - 0.25, y + w * 0.7, z - 0.25], [x + w / 2 + 0.25, y + w * 0.7 + 0.75, z + w + 0.25], colour,
           (*ALL4, "up", "down"))
    top = y + w * 0.7 + 0.75
    for a in (45, -45):
        m.box([x - size / 2, top, 12], [x + size / 2, top + size * 0.8, 12],
              {"north": (plant, [0, 3, 16, 16]), "south": (plant, [0, 3, 16, 16])}, spin=("y", a, [x, 8, 12]))


def _shelf_plants(m):
    _pot(m, 13, 10, 3, "clay", "shelf_plant_fern", 5.5)
    _pot(m, 3, 10, 2.5, "teal", "shelf_plant_bloom", 5)
    _pot(m, 8, 3, 2.5, "white", "shelf_plant_fern", 4.5)
    _pot(m, 13, 3, 2.5, "sand", "shelf_plant_bloom", 4.5)
    m.prop([7, 10, 10.5], [9.5, 12, 13], "navy")             # a trailing plant, hanging over the upper board
    m.box([6.75, 11.9, 8.9], [9.75, 12.5, 13.25], {k: ("cabin_props", [4, 8, 7, 11])
                                                   for k in ("up", "north", "west", "east", "down")})
    m.box([6.25, 4.5, 8.8], [10.25, 12.25, 8.8], {k: ("shelf_plant_vine", [0, 0, 8, 16]) for k in ("north", "south")})
    m.prop([2, 3, 11], [4.5, 4.5, 13.5], "sand")
    m.prop([2.4, 4.5, 11.4], [4.1, 6.5, 13.1], "leaf")
    m.prop([2.9, 6.5, 11.9], [3.6, 7.2, 12.6], "rose")


def _shelf_models(ctx):
    out = {}
    for look, fill in (("books", _shelf_books), ("models", _shelf_things), ("plants", _shelf_plants), ("empty", None)):
        m = _F(ctx, "shelf_board", CUTOUT)
        _shelf_frame(m)
        if fill:
            fill(m)
        out["shelf_" + look] = m.json()
    _gui(out["shelf_books"], 0.64, 0.4, turn=200, rx=22)
    return out


_block("shelf", "Shelf", _shelf_models,
       lambda ctx: _facing(ctx, lambda look: "shelf_" + look, ("look", ("books", "models", "plants", "empty"))),
       "shelf_books", paintable=True, render_type=CUTOUT)


# =================================================================================================
# floor_lamp -- weighted foot, slim pole, a ribbed light drum. The hub colours the glow.
# =================================================================================================
@_tex("floor_lamp_drum")
def _lamp_drum():
    c = _C()
    d = ramp5((222, 232, 242))
    c.r(0, 0, 16, 16, d[3])
    for x in range(1, 16, 3):
        c.v(x, 0, 16, d[2])
    return c.i


@_tex("floor_lamp_drum_glow")
def _lamp_drum_glow():
    c = _C(GLOW[3])
    for x in range(1, 16, 3):
        c.v(x, 0, 16, GLOW[2])
    c.h(0, 16, 6, GLOW[4]).h(0, 16, 7, GLOW[4])
    return c.i


def _lamp_models(ctx):
    low = _F(ctx, T)
    low.box([4, 0, 4], [12, 1, 12], _all(D)).box([5, 1, 5], [11, 1.75, 11], _all(T))
    low.box([7.25, 1.75, 7.25], [8.75, 16, 8.75], {k: T for k in ALL4})
    low.box([6.75, 9, 6.75], [9.25, 11, 9.25], _all("cabin_tie"))
    out = {"floor_lamp_lower": low.json()}
    for lit in (0, 1):
        m = _F(ctx, T, CUTOUT)
        m.box([7.25, 0, 7.25], [8.75, 3, 8.75], {k: T for k in ALL4})
        m.box([5, 3, 5], [11, 4, 11], _all(D))
        for a, b in (([4.5, 4, 5.5], [11.5, 13, 10.5]), ([5.5, 4, 4.5], [10.5, 13, 11.5])):
            faces = {k: "floor_lamp_drum" for k in ALL4}
            m.box(a, b, faces)
            if lit:
                m.glow(a, b, {k: "floor_lamp_drum_glow" for k in ALL4}, tint=True)
        for x, z in ((4.5, 4.5), (10.5, 4.5), (4.5, 10.5), (10.5, 10.5)):
            m.box([x, 4, z], [x + 1, 13, z + 1], {k: T for k in ALL4})
        m.box([4, 8, 4], [12, 8.75, 12], _all(T))
        m.box([4, 13, 4], [12, 14, 12], _all(D)).box([6, 14, 6], [10, 14.75, 10], _all("cabin_tie"))
        out["floor_lamp_upper" + ("_lit" if lit else "")] = m.json()
    out["floor_lamp_inventory"] = _gui(_stack(out["floor_lamp_lower"], out["floor_lamp_upper_lit"]), 0.44, -3.5)
    return out


def _lamp_state(ctx):
    return {"variants": {"half=%s,lit=%s" % (h, lit): _variant(
        ctx, "floor_lamp_lower" if h == "lower" else "floor_lamp_upper" + ("_lit" if lit == "true" else ""))
        for h in ("lower", "upper") for lit in TF}}


_block("floor_lamp", "Floor Lamp", _lamp_models, _lamp_state, "floor_lamp_inventory", chroma=True, emissive=True,
       light=14, render_type=CUTOUT, loot=half_loot("floor_lamp", "half", "lower"))


# =================================================================================================
# picture -- a painted frame round one of eight scenes, 14x14 pixels each
# =================================================================================================
def _stars(c, seed, n=9, y1=15):
    for i in range(n):
        x, y = 1 + int(14 * det(seed, "x", i)), 1 + int((y1 - 1) * det(seed, "y", i))
        c.p(x, y, (236, 240, 252) if i % 3 == 0 else (142, 158, 208))
    return c


def _disc(c, cx, cy, r, shade):
    """shade(nx, ny) -> colour; nx, ny in -1..1."""
    for y in range(1, 15):
        for x in range(1, 15):
            dx, dy = x + 0.5 - cx, y + 0.5 - cy
            if dx * dx + dy * dy <= r * r:
                c.p(x, y, shade(dx / r, dy / r))
    return c


def _sky(rows):
    c = _C()
    for y in range(16):
        k = y / 15.0 * (len(rows) - 1)
        i = min(int(k), len(rows) - 2)
        c.h(0, 16, y, lerp(rows[i], rows[i + 1], k - i))
    return c


@_tex("picture_nebula")
def _pic_nebula():
    c = _C(SPACE[1])
    rose, blue = (222, 96, 164), (74, 128, 226)
    for y in range(1, 15):
        for x in range(1, 15):
            a = (x - y * 0.55 - 3.5) / 3.6
            k = max(0.0, 1 - a * a) * (0.62 + 0.38 * det("neb", x // 2, y // 2))
            b = max(0.0, 1 - ((x + y - 17) / 5.0) ** 2) * 0.55
            c.p(x, y, lerp(lerp(SPACE[1], blue, b), rose, k * 0.9))
    c.ps([(7, 6), (8, 7), (9, 9)], (255, 214, 226)).ps([(8, 8), (6, 5)], (255, 244, 236))
    return _stars(c, "nebula", 8).i


@_tex("picture_ringed_planet")
def _pic_ringed():
    c = _stars(_C(SPACE[1]), "ringed", 10)
    bands = ((246, 214, 152), (226, 172, 104), (240, 196, 130), (198, 134, 82))
    _disc(c, 8, 7.5, 4.3, lambda nx, ny: lerp(bands[int((ny + 1) * 3.9) % 4], SPACE[0], max(0, nx + ny - 0.15) * 0.55))
    ring = [(1, 11), (2, 11), (3, 10), (4, 10), (5, 9), (6, 9), (7, 8), (8, 8), (9, 7), (10, 7), (11, 6), (12, 6),
            (13, 5), (14, 5)]
    c.ps(ring, (222, 232, 250)).ps([(x, y + 1) for x, y in ring[1:-1]], (134, 150, 200))
    c.ps([(1, 10), (14, 4)], (134, 150, 200))
    return c.i


@_tex("picture_station")
def _pic_station():
    c = _stars(_C(SPACE[1]), "orbit", 7, 9)
    _disc(c, 8, 21, 9.6, lambda nx, ny: (150, 222, 250) if nx * nx + ny * ny > 0.84 else (40, 98, 180))
    c.ps([(5, 13), (6, 13), (7, 13), (6, 14), (11, 14), (12, 14), (11, 13)], (72, 150, 112))
    c.h(8, 11, 13, (214, 232, 246)).h(3, 5, 14, (214, 232, 246))
    c.h(3, 13, 6, (206, 220, 236)).r(7, 4, 9, 9, (232, 240, 248)).p(8, 8, (150, 172, 200))
    for x in (2, 4, 10, 12):
        c.r(x, 2, x + 2, 5, (76, 118, 214)).r(x, 8, x + 2, 11, (58, 92, 182))
        c.v(x, 2, 5, (136, 172, 246)).v(x, 8, 11, (104, 140, 222))
    c.p(7, 5, (255, 206, 110)).p(7, 7, (255, 206, 110))
    return c.i


@_tex("picture_comet")
def _pic_comet():
    c = _stars(_C(SPACE[0]), "comet", 11)
    for i in range(10):
        w = 1 + i // 3
        for k in range(-w, w + 1):
            x, y = 4 + i + (k + 1) // 2, 11 - i + k // 2
            if 1 <= x <= 14 and 1 <= y <= 14:
                c.p(x, y, lerp((120, 226, 244), SPACE[1], min(1.0, i / 11.0 + abs(k) * 0.16)))
    _disc(c, 4, 12, 1.9, lambda nx, ny: (238, 254, 255) if nx + ny < 0.6 else (168, 232, 246))
    return c.i


@_tex("picture_launch")
def _pic_launch():
    c = _sky([(28, 44, 96), (88, 104, 176), (236, 150, 128), (255, 206, 140)])
    c.r(7, 2, 9, 9, (240, 244, 250)).v(8, 3, 9, (184, 198, 218)).p(7, 1, (214, 72, 62)).p(8, 1, (178, 54, 52))
    c.p(7, 4, (62, 130, 210)).ps([(6, 7), (6, 8), (9, 7), (9, 8)], (214, 72, 62))
    c.r(7, 9, 9, 12, (255, 236, 160)).r(7, 11, 9, 13, (255, 176, 70))
    for x, y, w in ((5, 12, 6), (3, 13, 10), (1, 14, 14)):
        c.h(x, x + w, y, (252, 244, 240))
    c.ps([(5, 13), (9, 13), (12, 14), (3, 14)], (220, 196, 202))
    c.r(11, 5, 12, 13, (64, 66, 104)).ps([(10, 6), (10, 9)], (64, 66, 104))
    return c.i


@_tex("picture_moon_base")
def _pic_moon_base():
    c = _stars(_C(SPACE[0]), "moonbase", 8, 6)
    _disc(c, 4.5, 4, 2.3, lambda nx, ny: (86, 152, 226) if (nx * 3 + ny * 5) % 2 < 1.2 else (122, 194, 140))
    for x in range(1, 15):
        top = 10 + (1 if x in (1, 2, 8, 9) else 0) - (1 if x in (12, 13, 14) else 0)
        c.v(x, top, 15, (178, 182, 198)).p(x, top, (220, 224, 234))
    c.ps([(3, 13), (4, 13), (10, 13), (12, 12)], (138, 142, 164))
    _disc(c, 5, 11, 3.1, lambda nx, ny: (232, 240, 248) if nx < 0.1 else (182, 200, 222))
    c.r(1, 11, 9, 12, (120, 138, 170)).ps([(4, 10), (6, 10)], (255, 200, 92))
    c.r(1, 12, 15, 15, (178, 182, 198)).ps([(3, 13), (4, 13), (10, 13), (7, 14)], (138, 142, 164))
    c.v(10, 7, 12, (206, 218, 234)).ps([(9, 6), (11, 6), (10, 7)], (232, 92, 82))
    return c.i


@_tex("picture_galaxy")
def _pic_galaxy():
    import math
    c = _stars(_C(SPACE[0]), "galaxy", 8)
    for y in range(1, 15):
        for x in range(1, 15):
            dx, dy = x - 7.5, (y - 7.5) * 1.35
            d = math.hypot(dx, dy)
            arm = math.cos(2 * math.atan2(dy, dx) + d * 0.95)
            k = max(0.0, 1 - d / 8.4)
            if arm > 0.05 and d < 8:
                c.p(x, y, lerp(SPACE[2], lerp((92, 128, 240), (206, 148, 244), k), 0.3 + k * 0.7 * arm + 0.15))
    _disc(c, 8, 8, 1.9, lambda nx, ny: (255, 244, 212))
    return c.i


@_tex("picture_sunrise")
def _pic_sunrise():
    c = _stars(_C(SPACE[0]), "sunrise", 8, 6)
    for y in range(1, 15):                                     # the light spreads along the edge of the world
        for x in range(1, 15):
            d = (((x - 7.5) / 1.5) ** 2 + (y - 8) ** 2) ** 0.5
            if d < 5.4:
                c.p(x, y, lerp((255, 190, 96), SPACE[1], (d / 5.4) ** 0.7))
    _disc(c, 8, 8, 2.6, lambda nx, ny: (255, 250, 222))
    _disc(c, 8, 19, 11, lambda nx, ny: (150, 232, 252) if nx * nx + ny * ny > 0.84 else
          (44, 110, 196) if nx * nx + ny * ny > 0.66 else (22, 52, 118))
    c.h(6, 10, 8, (255, 250, 222))
    return c.i


@_tex("picture_frame")
def _pic_frame():
    c = _C(PAINT[3])
    c.h(0, 16, 0, PAINT[4]).v(0, 0, 16, PAINT[4]).h(0, 16, 15, PAINT[1]).v(15, 0, 16, PAINT[1])
    return c.i


LOOKS = ("nebula", "ringed_planet", "station", "comet", "launch", "moon_base", "galaxy", "sunrise")


def _picture_models(ctx):
    out = {}
    fr = "picture_frame!"
    for look in LOOKS:
        m = _F(ctx, "picture_" + look)
        m.box([1, 1, 15.5], [15, 15, 16], {"north": "picture_" + look})
        for a, b in (([0, 15, 15], [16, 16, 16]), ([0, 0, 15], [16, 1, 16])):
            m.box(a, b, _all(fr))
        for x in (0, 15):
            m.box([x, 1, 15], [x + 1, 15, 16], {k: fr for k in ("north", "south", "west", "east")})
        out["picture_" + look] = m.json()
    inv = dict(out["picture_ringed_planet"])
    out["picture_inventory"] = _flat(inv)
    return out


def _flat(model, scale=0.9):
    """A wall piece, shown face on in the inventory."""
    _gui(model, scale, 0, turn=180, rx=0, hand=0.45)
    return model


_block("picture", "Picture", _picture_models,
       lambda ctx: _facing(ctx, lambda look: "picture_" + look, ("look", LOOKS)), "picture_inventory",
       paintable=True)


# =================================================================================================
# microscope
# =================================================================================================
def _microscope_models(ctx):
    m = _F(ctx, T, CUTOUT)
    m.box([4.5, 0, 3.5], [11.5, 1.5, 12.5], _all("cabin_ceramic"))
    m.box([5.5, 1.5, 4], [10.5, 1.75, 5.5], _all(D))
    m.prop([9, 1.75, 4.25], [10, 2, 5.25], "teal").prop([6, 1.75, 4.25], [7, 2, 5.25], "amber")
    m.box([6.5, 1.5, 9.5], [9.5, 8, 11.75], _all("cabin_ceramic"))
    m.box([6.75, 1.5, 5.5], [9.25, 2.5, 8], _all(D))
    m.glow([7.25, 2.5, 6], [8.75, 2.75, 7.5], {k: ("microscope_lamp_glow", [7, 7, 8.5, 8.5])
                                              for k in (*ALL4, "up")})
    m.box([4.75, 4, 4.5], [11.25, 4.75, 9.5], _all(D))
    m.prop([6.5, 4.75, 6], [9.5, 5, 7.5], "cyan")
    m.box([5.5, 4.75, 5.75], [6.5, 5.25, 8], _all(T)).box([9.5, 4.75, 5.75], [10.5, 5.25, 8], _all(T))
    for x0, x1 in ((5.25, 6.5), (9.5, 10.75)):                # focus wheels
        m.box([x0, 5.5, 9.75], [x1, 7.75, 11.75], _all(T))
    m.box([7.25, 5.5, 6], [8.75, 7.25, 7.5], _all(T))         # lens
    m.box([6.75, 7.25, 5.5], [9.25, 8, 8], _all("cabin_tie"))
    m.box([6.5, 8, 5.25], [9.5, 10.5, 12], _all("cabin_ceramic"))
    tilt = ("x", 22.5, [8, 10, 8])
    m.box([7, 9.5, 6.75], [9, 13.5, 8.75], _all("cabin_ceramic"), spin=tilt)
    m.box([6.75, 13.5, 6.5], [9.25, 15, 9], _all(D), spin=tilt)
    out = {"microscope": m.json()}
    _gui(out["microscope"], 0.85, 0.5, turn=215)
    return out


@_tex("microscope_lamp_glow")
def _scope_glow():
    c = _C()
    return c.r(6, 6, 10, 10, PLASMA[3]).r(7, 7, 9, 9, PLASMA[4]).i


_block("microscope", "Microscope", _microscope_models, lambda ctx: _facing(ctx, lambda: "microscope"), emissive=True,
       render_type=CUTOUT)


# =================================================================================================
# glassware -- clear glass is an outline and a few highlights; the liquid stands inside it
# =================================================================================================
def _glass(w, h):
    """Outline of a pane drawn w x h in the top left corner. Panes are drawn finer than the block's own pixels
    (ten across a flask), or the outline would hide the liquid."""
    c = _C()
    e, hi = (150, 196, 220), (232, 248, 252)
    c.v(0, 0, h, e).v(w - 1, 0, h, e).h(0, w, 0, hi).h(0, w, h - 1, e)
    c.v(min(2, w - 2), 2, h // 2, hi)
    return c.i


TEXTURES["glassware_glass"] = lambda: _glass(12, 12)
TEXTURES["glassware_tube"] = lambda: _glass(5, 16)


@_tex("glassware_liquid")
def _liquid():
    """Nine 5x5 fields of coloured liquid with a bright surface line."""
    c = _C()
    for i, r in enumerate((GLAC, NYX, GREEN, MARS, CIND, VOID)):
        x, y = i % 3 * 5, i // 3 * 5
        c.r(x, y, x + 5, y + 5, r[3]).h(x, x + 5, y, r[4]).h(x, x + 5, y + 4, r[2]).p(x + 1, y + 2, r[4])
    return c.i


LIQ = {"cyan": (0, 0), "violet": (5, 0), "green": (10, 0), "red": (0, 5), "amber": (5, 5), "purple": (10, 5)}


def _pour(m, f, t, colour):
    u, v = LIQ[colour]
    dx, dy, dz = (min(5, t[i] - f[i]) for i in range(3))
    faces = {"up": ("glassware_liquid", [u, v, u + dx, v + 1])}
    for k in ALL4:
        w = dx if k in ("north", "south") else dz
        faces[k] = ("glassware_liquid", [u, v, u + w, v + dy])
    m.box(f, t, faces)


def _vessel(m, f, t, tid, uv, top=False):
    faces = {k: (tid, uv) for k in ALL4}
    if top:
        faces["up"] = (tid, [uv[0], uv[1], uv[2], min(uv[3], uv[1] + uv[2] - uv[0])])
    m.box(f, t, faces)
    # the far walls, seen through the near ones
    inner = {"north": [[f[0], f[1], t[2] - 0.05], [t[0], t[1], t[2] - 0.05]],
             "south": [[f[0], f[1], f[2] + 0.05], [t[0], t[1], f[2] + 0.05]],
             "west": [[t[0] - 0.05, f[1], f[2]], [t[0] - 0.05, t[1], t[2]]],
             "east": [[f[0] + 0.05, f[1], f[2]], [f[0] + 0.05, t[1], t[2]]]}
    for k, (a, b) in inner.items():
        m.box(a, b, {k: (tid, uv)})


def _flask(m, x, z, colour, level, y=0.0):
    """Stepped cone: wide foot, shoulder, neck with a lip."""
    _pour(m, [x - 2.5, y + 0.4, z - 2.5], [x + 2.5, y + level, z + 2.5], colour)
    _vessel(m, [x - 3, y, z - 3], [x + 3, y + 3.25, z + 3], "glassware_glass", [0, 0, 12, 12], top=True)
    _vessel(m, [x - 2, y + 3.25, z - 2], [x + 2, y + 4.75, z + 2], "glassware_glass", [0, 0, 12, 12], top=True)
    _vessel(m, [x - 1, y + 4.75, z - 1], [x + 1, y + 8, z + 1], "glassware_tube", [0, 0, 5, 9])
    m.box([x - 1.35, y + 7.5, z - 1.35], [x + 1.35, y + 8, z + 1.35],
          {k: ("cabin_props", [8, 8, 10, 8.5]) for k in ALL4})


def _tube(m, x, z, y, colour, level):
    _pour(m, [x - 0.6, y + 0.2, z - 0.6], [x + 0.6, y + level, z + 0.6], colour)
    m.box([x - 0.85, y, z - 0.85], [x + 0.85, y + 6.5, z + 0.85],
          {k: ("glassware_tube", [0, 0, 5, 16]) for k in ALL4})


def _glass_flasks(m):
    m.box([1, 0, 2], [15, 0.5, 14], _all("cabin_ceramic"))
    _flask(m, 11.5, 9.5, "cyan", 3, 0.5)
    _pour(m, [2.9, 0.9, 7.9], [6.1, 4.5, 11.1], "violet")      # measuring beaker
    _vessel(m, [2.5, 0.5, 7.5], [6.5, 7, 11.5], "glassware_glass", [0, 0, 12, 12])
    _pour(m, [6.4, 0.9, 3.4], [8.6, 2.4, 5.6], "amber")
    _vessel(m, [6, 0.5, 3], [9, 3.5, 6], "glassware_glass", [0, 0, 12, 12])
    m.prop([11, 0.5, 3.5], [13.5, 1.5, 5], "teal").prop([11.25, 1.5, 3.75], [13.25, 1.75, 4.75], "white")


def _glass_tubes(m):
    m.box([1.5, 0, 5], [14.5, 1, 11], _all("cabin_ceramic"))
    for x in (1.5, 13.5):
        m.box([x, 1, 6.5], [x + 1, 6, 9.5], _all("cabin_ceramic"))
    m.box([2.5, 4.5, 6.5], [13.5, 5.25, 9.5], {k: T for k in ("north", "south", "up", "down")})
    for x, colour, level in ((4, "cyan", 4.6), (6.67, "red", 3.2), (9.33, "green", 5.2), (12, "violet", 3.9)):
        _tube(m, x, 8, 1, colour, level)


def _glass_burner(m):
    m.box([5.5, 0, 5.5], [10.5, 1, 10.5], _all(D))
    m.box([7, 1, 7], [9, 3.5, 9], _all(T)).box([6.5, 1.5, 6.5], [9.5, 2.25, 9.5], _all("cabin_tie"))
    m.box([2.5, 1.5, 7.5], [6.5, 2, 8.5], _all("cabin_props_hose"))
    for a in (45, -45):
        m.glow([6.5, 3.5, 8], [9.5, 6.5, 8], {"north": ("glassware_flame_glow", [0, 0, 16, 16]),
                                             "south": ("glassware_flame_glow", [0, 0, 16, 16])},
               rot=None).els[-1]["rotation"] = {"origin": [8, 8, 8], "axis": "y", "angle": a}
    for x, z in ((4, 4), (11.25, 4), (4, 11.25), (11.25, 11.25)):
        m.box([x, 0, z], [x + 0.75, 6.5, z + 0.75], {k: T for k in ALL4})
    m.box([3.75, 6.5, 3.75], [12.25, 7, 12.25], _all("glassware_gauze"))
    _flask(m, 8, 8, "amber", 2.8, 7)


@_tex("cabin_props_hose")
def _hose():
    c = _C(MARS[3])
    for x in range(0, 16, 2):
        c.v(x, 0, 16, MARS[2])
    return c.i


@_tex("glassware_gauze")
def _gauze():
    c = _C(STEEL[2])
    for i in range(0, 16, 2):
        c.h(0, 16, i, STEEL[1]).v(i, 0, 16, STEEL[1])
    c.r(5, 5, 11, 11, STEEL[3])
    return c.i


def _flame(t):
    c = _C()
    k = int(t * 4)
    for x, top in ((5, 7), (6, 4), (7, 2), (8, 1), (9, 3), (10, 6)):
        top += (x + k) % 3 - 1
        for y in range(max(0, top), 16):
            core = x in (7, 8) and y > 7
            c.p(x, y, PLASMA[4] if core else PLASMA[3] if y > 9 else PLASMA[2])
    return c.i


TEXTURES["glassware_flame_glow"] = lambda: animate("glassware_flame_glow", "flicker", _flame)


def _glass_samples(m):
    m.box([1, 0, 2], [15, 0.5, 14], _all("cabin_ceramic"))
    for x, colour, thing in ((4, "cream", "leaf"), (8.25, "steel", "violet"), (12.5, "amber", "clay")):
        m.prop([x - 0.9, 1.25, 9.1], [x + 0.9, 4.5, 10.9], thing)
        m.prop([x - 0.5, 4.5, 9.5], [x + 0.6, 5.25, 10.5], thing)
        _vessel(m, [x - 1.75, 0.5, 8.25], [x + 1.75, 6, 11.75], "glassware_glass", [0, 0, 12, 12])
        m.prop([x - 1.9, 6, 8.1], [x + 1.9, 7, 11.9], colour, (*ALL4, "up", "down"))
    for x, colour in ((4.5, "green"), (10.5, "rose")):        # culture dishes
        m.prop([x - 1.5, 0.5, 3.5], [x + 1.5, 0.9, 6.5], "white")
        m.prop([x - 1.1, 0.9, 3.9], [x + 1.1, 1.1, 6.1], colour)


def _glassware_models(ctx):
    out = {}
    for look, fill in (("flasks", _glass_flasks), ("test_tubes", _glass_tubes), ("burner", _glass_burner),
                       ("samples", _glass_samples)):
        m = _F(ctx, "cabin_ceramic", CUTOUT)
        fill(m)
        out["glassware_" + look] = m.json()
    _gui(out["glassware_flasks"], 0.85, 2.2, turn=205)
    return out


_block("glassware", "Glassware", _glassware_models,
       lambda ctx: _facing(ctx, lambda look: "glassware_" + look,
                           ("look", ("flasks", "test_tubes", "burner", "samples"))),
       "glassware_flasks", emissive=True, light=5, render_type=CUTOUT)


# =================================================================================================
# whiteboard
# =================================================================================================
def _board(look):
    c = _C(WHITE[4])
    red, blue, teal, green = (206, 62, 66), (52, 92, 190), (30, 138, 156), (62, 150, 84)
    for x, y in ((2, 13), (9, 3), (13, 8), (5, 6)):           # faint wipe marks
        c.h(x, min(16, x + 3), y, WHITE[3])
    if look == "formulas":
        c.ps([(2, 3), (2, 4), (2, 5), (3, 3), (4, 3), (3, 4)], INK)                    # F
        c.h(6, 8, 3, INK).h(6, 8, 5, INK)                                               # =
        c.ps([(10, 3), (10, 4), (10, 5), (11, 4), (12, 3), (12, 4), (12, 5)], INK).p(14, 2, red).p(14, 3, red)
        c.h(2, 14, 7, blue).ps([(3, 8), (6, 8), (9, 8), (12, 8)], blue)
        c.v(3, 9, 14, teal).h(3, 14, 13, teal)
        c.ps([(4, 12), (5, 12), (6, 11), (7, 11), (8, 10), (9, 9), (10, 9), (11, 10), (12, 11)], red)
    elif look == "star_map":
        for x, y in ((6, 3), (7, 3), (8, 3), (9, 4), (10, 5), (10, 6), (10, 7), (9, 8), (8, 9), (7, 9), (6, 9), (5, 8),
                     (4, 7), (4, 6), (4, 5), (5, 4)):          # an orbit around a sun, and the way out of it
            c.p(x, y, (134, 164, 222))
        c.r(6, 5, 9, 8, AMBER[1]).r(4, 8, 6, 10, blue).ps([(11, 4), (12, 3), (13, 3)], red)
        c.ps([(13, 2), (14, 3), (13, 4)], red).r(12, 7, 14, 9, teal)
        c.h(2, 7, 12, INK).h(2, 5, 13, INK).h(9, 14, 11, green).h(9, 12, 13, green)
    elif look == "rocket":
        c.ps([(7, 2), (8, 2), (6, 3), (9, 3)], INK).v(6, 4, 11, INK).v(9, 4, 11, INK).h(6, 10, 11, INK)
        c.r(7, 5, 9, 7, blue).ps([(5, 9), (4, 10), (4, 11), (10, 9), (11, 10), (11, 11)], red)
        c.ps([(7, 12), (8, 12), (7, 13)], AMBER[0]).p(8, 13, red)
        c.ps([(10, 4), (11, 4), (12, 3), (13, 3), (14, 3), (12, 6), (13, 6), (14, 6)], green)
        c.v(2, 3, 12, teal).ps([(1, 4), (3, 4), (1, 10), (3, 10)], teal)
    return c.i


for _look in ("formulas", "star_map", "rocket", "blank"):
    TEXTURES["whiteboard_" + _look] = lambda k=_look: _board(k)


def _whiteboard_models(ctx):
    out = {}
    for look in ("formulas", "star_map", "rocket", "blank"):
        for left in (0, 1):
            for right in (0, 1):
                m = _F(ctx, "whiteboard_" + look)
                x0, x1 = (0 if right else 1), (16 if left else 15)
                m.box([x0, 2, 15.25], [x1, 15, 16], {"north": "whiteboard_" + look, "south": T})
                ends = {} if right else {"west": T}
                ends |= {} if left else {"east": T}
                m.box([0, 15, 15], [16, 16, 16], {k: T for k in ("north", "south", "up", "down")} | ends)
                m.box([0, 1, 15], [16, 2, 16], {k: T for k in ("north", "south", "up", "down")} | ends)
                for joined, x in ((right, 0), (left, 15)):
                    if not joined:
                        m.box([x, 2, 15], [x + 1, 15, 16], {k: T for k in ALL4})
                m.box([2, 1, 13.75], [14, 1.5, 15], _all(D))
                m.prop([10.5, 1.5, 14.1], [13, 2, 14.6], "blue").prop([7.5, 1.5, 14.1], [10, 2, 14.6], "red")
                m.prop([3, 1.5, 13.9], [5.5, 2.4, 14.9], "teal")
                out["whiteboard_%s_%d%d" % (look, left, right)] = m.json()
    out["whiteboard_inventory"] = _flat(dict(out["whiteboard_rocket_00"]))
    return out


_block("whiteboard", "Whiteboard", _whiteboard_models,
       lambda ctx: _facing(ctx, lambda look, left, right: "whiteboard_%s_%d%d" % (look, left == "true", right == "true"),
                           ("look", ("formulas", "star_map", "rocket", "blank")), ("left", TF), ("right", TF)),
       "whiteboard_inventory")


# =================================================================================================
# folding_table -- a leaf on a wall bracket; folded it lies flat under its hinge
# =================================================================================================
@_tex("folding_table_leaf")
def _leaf():
    c = _C(PAINT[3])
    c.h(0, 16, 0, PAINT[4]).v(0, 0, 16, PAINT[4]).h(0, 16, 15, PAINT[1]).v(15, 0, 16, PAINT[1])
    c.h(2, 14, 2, PAINT[2]).h(2, 14, 13, PAINT[4]).v(2, 2, 14, PAINT[2]).v(13, 2, 14, PAINT[4])
    c.ps([(4, 4), (11, 4), (4, 11), (11, 11)], PAINT[1])
    return c.w("folding_table_leaf", PAINT, 0.03)


@_tex("folding_table_back")
def _leaf_back():
    c = _C(BODY[3])
    c.h(0, 16, 0, STEEL[2]).h(0, 16, 15, STEEL[1]).v(0, 0, 16, STEEL[2]).v(15, 0, 16, STEEL[1])
    for x in (4, 11):
        c.v(x, 1, 15, BODY[1]).v(x + 1, 1, 15, BODY[4])
    return c.w("folding_table_back", BODY, 0.04)


def _folding_models(ctx):
    leaf, edge = "folding_table_leaf!", "shelf_edge!"
    m = _F(ctx, "folding_table_leaf")
    m.box([0, 14.5, 0], [16, 16, 15], {"up": leaf, "down": "folding_table_back", "north": edge, "west": edge,
                                       "east": edge, "south": edge})
    m.box([0, 14.5, 15], [16, 16, 16], _all(T))
    for x in (2.5, 11.5):
        m.box([x, 1, 15], [x + 2, 14.5, 16], _all(T))
        m.box([x + 0.5, 8.25, 2.25], [x + 1.5, 9.75, 15], _all(D), spin=("x", 45, [8, 9, 9]))
    m.box([4.5, 2, 15.25], [11.5, 4, 16], _all(D))
    out = {"folding_table_open": m.json()}
    m = _F(ctx, "folding_table_leaf")
    m.box([0, 0, 14], [16, 14.5, 15.25], {"north": ("folding_table_leaf!", [0, 0, 16, 16]), "south": "folding_table_back",
                                         "west": edge, "east": edge, "down": edge, "up": edge})
    m.box([0, 14.5, 14], [16, 16, 16], _all(T))
    for x in (2.5, 11.5):
        m.box([x, 1, 15.25], [x + 2, 14.5, 16], _all(T))
    m.box([6, 2, 13.5], [10, 3.25, 14], _all(D))
    m.prop([7.25, 2.35, 13.4], [8.75, 2.9, 13.5], "amber", ("north",))
    out["folding_table_closed"] = m.json()
    return out


_block("folding_table", "Folding Table", _folding_models,
       lambda ctx: _facing(ctx, lambda open: "folding_table_" + ("open" if open == "true" else "closed"), ("open", TF)),
       "folding_table_open", paintable=True)


# =================================================================================================
# overhead_locker -- hangs in the upper back of its block; the flap swings up
# =================================================================================================
def _flap(left, right):
    """Front elevation, rows 0..10 of a door 10 high; the border stops at a joined side."""
    c = _C(PAINT[3])
    c.h(0, 16, 0, PAINT[4]).h(0, 16, 9, PAINT[1])
    c.r(2, 2, 14, 7, PAINT[2]).r(3, 3, 14, 7, PAINT[3]).h(3, 14, 6, PAINT[4])
    c.v(0, 0, 10, PAINT[4] if not left else PAINT[2]).v(15, 0, 10, PAINT[1])
    return c.w("overhead_locker_flap", PAINT, 0.03)


TEXTURES["overhead_locker_flap"] = lambda: _flap(0, 0)


@_tex("overhead_locker_inside")
def _locker_inside():
    c = _C(STATION[3])
    for x in (3, 8, 12):
        c.v(x, 0, 16, STATION[2])
    c.h(0, 16, 0, STATION[2]).h(0, 16, 9, STATION[2])
    return c.w("overhead_locker_inside", STATION, 0.05)


@_tex("overhead_locker_strip_glow")
def _locker_glow():
    c = _C()
    return c.h(2, 14, 0, GLAC[4] if _sat(GLAC[4]) else GLOW[4]).i


def _sat(rgb):
    return max(rgb) - min(rgb) > 20


def _locker_models(ctx):
    out = {}
    pt, inside = P + "!", "overhead_locker_inside"
    for left in (0, 1):                                       # left = EAST (+x)
        for right in (0, 1):
            x0, x1 = (0 if right else 1), (16 if left else 15)
            for is_open in (0, 1):
                m = _F(ctx, P, CUTOUT)
                ends = ({} if right else {"west": T}) | ({} if left else {"east": T})
                long = ("north", "south", "up", "down")
                m.box([0, 15, 6], [16, 16, 16], {k: pt for k in long} | {k: P + "!" for k in ends})
                m.box([0, 6, 6], [16, 7, 16], {k: pt for k in long} | {k: P + "!" for k in ends})
                m.box([x0, 7, 15], [x1, 15, 16], {"north": inside, "south": T})
                for joined, x in ((right, 0), (left, 15)):
                    if not joined:
                        m.box([x, 7, 6], [x + 1, 15, 15], {k: pt for k in ("north", "west", "east")})
                        m.box([x, 7, 15], [x + 1, 15, 16], {k: pt for k in ("south", "west", "east")})
                m.box([0, 5.5, 14], [16, 6, 16], {k: D for k in ("north", "down", "south")} | {k: D for k in ends})
                if is_open:
                    flap = ("x", -22.5, [8, 15.5, 6])
                    m.box([0.25, 14.75, -3.5], [15.75, 15.75, 6],
                          {"up": ("overhead_locker_flap!", [0, 0, 16, 10]), "down": ("overhead_locker_inside", [0, 0, 16, 10]),
                           "north": pt, "west": pt, "east": pt}, spin=flap)
                    m.box([6, 15.75, -2.5], [10, 16.25, -1.5], _all(T), spin=flap)
                    for x in (1.25, 14.25):
                        if (x < 8 and not right) or (x > 8 and not left):
                            m.box([x, 10.5, 0.75], [x + 0.5, 11, 8], _all(T), spin=("x", 22.5, [8, 10.75, 7.5]))
                    m.glow([1, 14.5, 7], [15, 15, 7.75], {k: ("overhead_locker_strip_glow", [2, 0, 14, 1])
                                                        for k in ("north", "down", "south")})
                    m.prop([9.5, 7, 8], [14.5, 11.5, 14], "amber").prop([11.25, 11.5, 10.5], [12.75, 12.25, 11.5], "navy")
                    m.prop([5.5, 7, 8.5], [8.75, 10, 14], "teal").prop([5.75, 10, 9], [8.5, 12, 13.5], "cream")
                    m.prop([1.5, 7, 9], [4.5, 13, 14], "blue").prop([2.25, 9, 8.9], [3.75, 10.5, 9], "white", ("north",))
                else:
                    m.box([0.25, 6.25, 5], [15.75, 15.75, 6], {
                        "north": ("overhead_locker_flap!", [0, 0, 16, 10]), "up": pt, "down": pt, "west": pt, "east": pt,
                        "south": inside})
                    m.box([5, 7.25, 4.5], [11, 8, 5], _all(T))
                    m.prop([12.5, 7.25, 4.9], [13.5, 8, 5], "cyan", ("north",))
                out["overhead_locker_%s_%d%d" % ("open" if is_open else "closed", left, right)] = m.json()
    inv = dict(out["overhead_locker_closed_00"])
    out["overhead_locker_inventory"] = _gui(inv, 0.62, -1.6, turn=215)
    return out


_block("overhead_locker", "Overhead Locker", _locker_models,
       lambda ctx: _facing(ctx, lambda open, left, right: "overhead_locker_%s_%d%d" % (
           "open" if open == "true" else "closed", left == "true", right == "true"),
           ("open", TF), ("left", TF), ("right", TF)),
       "overhead_locker_inventory", paintable=True, emissive=True, render_type=CUTOUT)


# =================================================================================================
# Water (wash_unit, shower): bright streaks, nothing half-clear
# =================================================================================================
def _streaks(seed, xs, length, gap):
    def paint(t):
        c = _C()
        for i, x in enumerate(xs):
            off = int(det(seed, x) * 16)
            for y in range(16):
                k = (y - int(t * 16) * (1 if i % 2 else 1) + off) % 16
                if k % (length + gap) < length or k > 16 - gap:
                    head = k % (length + gap) == length - 1
                    c.p(x, y, GLAC[4] if head else (150, 214, 240) if k % 2 else (112, 190, 230))
        return c.i
    return paint


TEXTURES["wash_unit_water"] = lambda: animate("wash_unit_water", "flow", _streaks("tap", (6, 7, 8, 9), 6, 2))
TEXTURES["shower_water"] = lambda: animate("shower_water", "flow",
                                           _streaks("rain", (0, 2, 5, 7, 9, 11, 14), 5, 3))


@_tex("wash_unit_pool")
def _pool():
    c = _C((92, 176, 222))
    for y in range(0, 16, 3):
        for x in range(y % 2, 16, 5):
            c.h(x, min(16, x + 2), y, (170, 224, 244))
    return c.i


# =================================================================================================
# wash_unit
# =================================================================================================
@_tex("wash_unit_doors")
def _wash_doors():
    c = _C(PAINT[3])
    for x0 in (1, 8):
        c.r(x0, 5, x0 + 7, 14, PAINT[3]).h(x0, x0 + 7, 5, PAINT[4]).h(x0, x0 + 7, 13, PAINT[1])
        c.v(x0, 5, 14, PAINT[4]).v(x0 + 6, 5, 14, PAINT[1])
    c.v(0, 0, 16, PAINT[2]).v(15, 0, 16, PAINT[2])
    return c.i


@_tex("wash_unit_mirror")
def _mirror_glass():
    c = _sky([(188, 222, 238), (148, 190, 218), (112, 156, 194)])
    for i in range(16):
        for k, col in ((0, (232, 246, 252)), (1, (232, 246, 252)), (4, (212, 234, 246))):
            x = 14 - i + k - 3
            if 0 <= x < 16:
                c.p(x, i, col)
    c.h(0, 16, 15, (92, 132, 172))
    return c.i


@_tex("wash_unit_light_glow")
def _wash_glow():
    return _C().h(3, 13, 1, GLOW[4]).i


@_tex("cabin_drain")
def _drain():
    c = _C(STEEL[2])
    for i in range(1, 16, 2):
        c.v(i, 0, 16, BODY[2])
    return c.i


def _basin(m, water):
    ce = "cabin_ceramic"
    for a, b in (([0.5, 11, 2], [15.5, 14, 4]), ([0.5, 11, 12], [15.5, 14, 16]),
                 ([0.5, 11, 4], [3, 14, 12]), ([13, 11, 4], [15.5, 14, 12])):
        side = ("west", "east") if a[2] == 4 else ALL4
        m.box(a, b, {k: ce for k in (*side, "up", "down")})
    m.box([3, 11, 4], [13, 11.75, 12], {"up": "cabin_ceramic_deep", "down": ce})
    m.box([7, 11.75, 7.25], [9, 11.9, 9.25], {"up": ("cabin_drain", [0, 0, 2, 2])})
    if water:
        m.box([3, 11.9, 4], [13, 12.25, 12], {"up": "wash_unit_pool"})


@_tex("cabin_ceramic_deep")
def _ceramic_deep():
    c = _C(WHITE[2])
    c.r(4, 5, 12, 11, WHITE[3])
    return c.w("cabin_ceramic_deep", WHITE, 0.03)


def _stream(m, x, z, y0, y1, w, tid, uv):
    for a in (45, -45):
        m.box([x - w / 2, y0, z], [x + w / 2, y1, z], {"north": (tid, uv), "south": (tid, uv)},
              spin=("y", a, [x, 8, z]))


def _wash_models(ctx):
    pt = P + "!"
    out = {}
    for run in (0, 1):
        sfx = "_running" if run else ""
        m = _F(ctx, P, CUTOUT)
        m.box([2, 0, 5], [14, 2, 16], {k: D for k in (*ALL4, "down")})
        m.box([1, 2, 3.5], [15, 11, 16], {"north": "wash_unit_doors!", "west": pt, "east": pt, "south": pt, "down": D})
        for x in (6, 9):
            m.box([x, 6, 3], [x + 1, 9, 3.5], _all(T))
        m.box([1.5, 10, 3.25], [14.5, 10.5, 3.5], {k: "cabin_tie" for k in ("north", "down", "up", "west", "east")})
        _basin(m, run)
        m.prop([13.25, 14, 12.75], [14.75, 16, 14.25], "teal").prop([1.5, 14, 12.5], [4, 14.75, 14.5], "rose")
        if run:
            _stream(m, 8, 8.25, 12.25, 16, 2, "wash_unit_water", [6, 0, 10, 8])
        out["wash_unit_lower" + sfx] = m.json()

        m = _F(ctx, P, CUTOUT)
        m.box([2, 4, 15.25], [14, 13, 16], {"north": "wash_unit_mirror", "south": T})
        for a, b in (([1, 13, 15], [15, 14, 16]), ([1, 3, 15], [15, 4, 16])):
            m.box(a, b, _all(pt))
        for x in (1, 14):
            m.box([x, 4, 15], [x + 1, 13, 16], {k: pt for k in ALL4})
        m.box([3, 14, 14], [13, 15, 16], _all(T))
        m.box([3, 14, 13.9], [13, 15, 13.9], {"north": "floor_lamp_drum"})
        m.glow([3, 14, 13.9], [13, 15, 13.9], {"north": "wash_unit_light_glow"})
        m.box([1, 0, 15.25], [15, 3, 16], {k: pt for k in ALL4})
        m.box([5.5, 0, 14.5], [10.5, 2.5, 15.25], {k: D for k in (*ALL4, "up", "down")})       # tap: plate, spout, two taps
        m.box([7.25, 1, 7.5], [8.75, 2, 14.5], _all(T)).box([7.4, 0.25, 7.5], [8.6, 1, 8.75], _all(T))
        m.prop([9.25, 0.75, 13.75], [10.25, 1.75, 14.5], "red").prop([5.75, 0.75, 13.75], [6.75, 1.75, 14.5], "blue")
        if run:
            _stream(m, 8, 8.25, 0, 0.25, 2, "wash_unit_water", [6, 0, 10, 0.5])
        out["wash_unit_upper" + sfx] = m.json()
    out["wash_unit_inventory"] = _gui(_stack(out["wash_unit_lower"], out["wash_unit_upper"]), 0.43, -3.4, turn=215)
    return out


def _half_run(base):
    return lambda ctx: _facing(ctx, lambda half, running: "%s_%s%s" % (base, half, "_running" if running == "true" else ""),
                               ("half", ("lower", "upper")), ("running", TF))


_block("wash_unit", "Wash Unit", _wash_models, _half_run("wash_unit"), "wash_unit_inventory", paintable=True,
       emissive=True, render_type=CUTOUT, loot=half_loot("wash_unit", "half", "lower"))


# =================================================================================================
# shower
# =================================================================================================
def _pane(top):
    c = _C()
    e, hi = (150, 196, 220), (226, 246, 252)
    for x0, y0, n in ((3, 9, 6), (4, 10, 5), (8, 6, 4)):
        for i in range(n):
            c.p(x0 + i, (y0 - i) % 16, hi if x0 < 8 else e)
    if top:
        c.h(0, 16, 1, e)
    else:
        for y in (9, 11, 13, 14):                             # frosted bands at the foot
            c.h(0, 16, y, lerp(e, hi, 0.5))
    return c.i


TEXTURES["shower_pane_upper"] = lambda: _pane(True)
TEXTURES["shower_pane_lower"] = lambda: _pane(False)


@_tex("shower_wall")
def _shower_wall():
    c = _C(PAINT[3])
    for y in range(0, 16, 4):
        c.h(0, 16, y, PAINT[2])
        for x in range(0 if y % 8 else 4, 16, 8):
            c.v(x, y, y + 4, PAINT[2])
        for x in range(1, 16, 4):
            c.p(x, y + 1, PAINT[4])
    return c.i


@_tex("shower_tray")
def _shower_tray():
    c = _C(WHITE[3])
    c.r(0, 0, 16, 1, WHITE[4]).r(0, 15, 16, 16, WHITE[4]).v(0, 0, 16, WHITE[4]).v(15, 0, 16, WHITE[4])
    c.r(2, 2, 14, 14, WHITE[2]).r(3, 3, 14, 14, WHITE[3])
    for y in (4, 11):
        for x in range(4, 12, 2):
            c.p(x + (y > 8), y, WHITE[1]).p(y, x + (y > 8), WHITE[1])
    c.r(6, 6, 10, 10, STEEL[1]).r(7, 7, 9, 9, BODY[2])
    c.ps([(6, 6), (9, 6), (6, 9), (9, 9)], STEEL[3])
    return c.i


def _shower_models(ctx):
    pt, out = P + "!", {}
    for run in (0, 1):
        sfx = "_running" if run else ""
        for half in ("lower", "upper"):
            low = half == "lower"
            m = _F(ctx, "shower_wall", CUTOUT)
            y0, y1 = (2, 16) if low else (0, 15)
            if low:
                m.box([0, 0, 0], [16, 2, 16], {"up": "shower_tray", "down": D, **{k: "cabin_ceramic" for k in ALL4}})
            else:
                m.box([0, 15, 15], [16, 16, 16], _all(T))
                for x in (0, 15):
                    m.box([x, 15, 0], [x + 1, 16, 15], _all(T))
                m.box([1, 15, 0], [15, 16, 1], {k: T for k in ("north", "south", "up", "down")})
            m.box([1, y0, 15], [15, y1, 16], {"north": "shower_wall!", "south": "shower_wall!"})
            for x in (0, 15):
                for z in (0, 15):
                    m.box([x, y0, z], [x + 1, y1, z + 1], {k: pt for k in ALL4})
                pane = "shower_pane_" + half
                m.box([x + 0.5, y0, 1], [x + 0.5, y1, 15], {"west": pane, "east": pane})
            if low:                                            # mixer and a soap rest
                m.box([5.5, 11, 14.25], [10.5, 12.5, 15], _all(T))
                m.prop([5, 11.1, 13.75], [6, 12.4, 14.9], "red").prop([10, 11.1, 13.75], [11, 12.4, 14.9], "blue")
                m.box([7.5, 12.5, 14.25], [8.5, 16, 15], {k: T for k in ALL4})
            else:
                m.box([7.5, 0, 14.25], [8.5, 12, 15], {k: T for k in ALL4})
                m.box([7.5, 12, 7.5], [8.5, 13, 15], _all(T))
                m.box([5, 11, 5.5], [11, 12, 11.5], _all(D)).box([5.5, 10.75, 6], [10.5, 11, 11], {"down": "cabin_drain"})
                m.box([2, 3, 12.5], [5.5, 3.5, 15], _all(T))
                m.prop([2.5, 3.5, 13], [3.5, 6, 14], "teal").prop([4, 3.5, 13], [5, 5.25, 14], "amber")
            if run:
                top = 16 if low else 10.75
                for z in (6.5, 8.5, 10.5):
                    m.box([5.5, y0, z], [10.5, top, z], {k: ("shower_water", [1, 16 - min(16, top - y0), 11, 16])
                                                       for k in ("north", "south")})
                for x in (6, 8, 10):
                    m.box([x, y0, 6], [x, top, 11], {k: ("shower_water", [1, 16 - min(16, top - y0), 11, 16])
                                                     for k in ("west", "east")})
                if low:
                    m.box([5, 2.05, 5], [11, 2.05, 11], {"up": "wash_unit_pool"})
            out["shower_%s%s" % (half, sfx)] = m.json()
    out["shower_inventory"] = _gui(_stack(out["shower_lower"], out["shower_upper"]), 0.41, -3.2, turn=205, rx=24)
    return out


_block("shower", "Shower", _shower_models, _half_run("shower"), "shower_inventory", paintable=True,
       render_type=CUTOUT, loot=half_loot("shower", "half", "lower"))


# =================================================================================================
# toilet
# =================================================================================================
@_tex("toilet_lid")
def _toilet_lid():
    c = _C(PAINT[3])
    c.h(0, 16, 0, PAINT[4]).v(0, 0, 16, PAINT[4]).h(0, 16, 15, PAINT[1]).v(15, 0, 16, PAINT[1])
    c.h(3, 13, 3, PAINT[2]).v(3, 3, 13, PAINT[2]).h(3, 13, 12, PAINT[4]).v(12, 3, 13, PAINT[4])
    return c.i


def _toilet_models(ctx):
    pt, out = P + "!", {}
    for is_open in (0, 1):
        m = _F(ctx, P)
        m.box([4.5, 0, 4], [11.5, 1, 14], _all(D))
        m.box([5, 1, 4.5], [11, 4, 14], {k: pt for k in ALL4})
        # bowl: four walls round a hollow
        for a, b in (([3.5, 4, 1.5], [12.5, 7, 3.5]), ([3.5, 4, 10.5], [12.5, 7, 12])):
            m.box(a, b, _all(pt))
        for x in (3.5, 10.5):
            m.box([x, 4, 3.5], [x + 2, 7, 10.5], {k: pt for k in ("west", "east", "up", "down")})
        m.box([5.5, 4, 3.5], [10.5, 5, 10.5], {"up": "toilet_bowl", "down": pt})
        # seat ring
        seat = "cabin_ceramic"
        m.box([3.25, 7, 1.25], [12.75, 8, 3.25], _all(seat)).box([3.25, 7, 10], [12.75, 8, 11.5], _all(seat))
        for x in (3.25, 10.75):
            m.box([x, 7, 3.25], [x + 2, 8, 10], {k: seat for k in ("west", "east", "up", "down")})
        # tank with panel
        m.box([2.5, 4, 12], [13.5, 14, 16], _all(pt))
        m.box([2, 14, 11.5], [14, 15, 16], _all(T))
        m.box([2.5, 9.25, 11.9], [13.5, 10, 12], {"north": "cabin_tie"})
        m.prop([6.25, 15, 13], [7.75, 15.25, 14.5], "cyan").prop([8.25, 15, 13], [9.75, 15.25, 14.5], "teal")
        if is_open:
            m.box([3.25, 8, 10.9], [12.75, 17, 11.65], {"north": ("toilet_lid!", [0, 0, 16, 16]),
                                                       "south": ("toilet_lid!", [0, 0, 16, 16]),
                                                       **{k: pt for k in ("up", "down", "west", "east")}},
                  spin=None)
        else:
            m.box([3.25, 8, 1.25], [12.75, 8.75, 11.5], {"up": ("toilet_lid!", [0, 0, 16, 16]),
                                                        **{k: pt for k in (*ALL4, "down")}})
        out["toilet_" + ("open" if is_open else "closed")] = m.json()
    _gui(out["toilet_closed"], 0.68, 0.2, turn=215)
    return out


@_tex("toilet_bowl")
def _toilet_bowl():
    c = _C(WHITE[2])
    c.r(6, 4, 10, 10, (126, 190, 222)).h(7, 9, 5, (206, 238, 248)).r(7, 7, 9, 9, (72, 132, 178))
    return c.i


_block("toilet", "Toilet", _toilet_models,
       lambda ctx: _facing(ctx, lambda open: "toilet_" + ("open" if open == "true" else "closed"), ("open", TF)),
       "toilet_closed", paintable=True)


# =================================================================================================
# Recipes: vanilla + Neroland Core ingredients only
# =================================================================================================
_I, _Q, _W = "minecraft:iron_ingot", "minecraft:quartz", "#minecraft:wool"
_SLAB, _PANE = "minecraft:smooth_stone_slab", "minecraft:glass_pane"
_ALLOY, _STAR, _PG = ("nerolandcore:nero_alloy_ingot", "nerolandcore:starsteel_ingot",
                      "nerolandcore:plasma_glass_block")
attach_recipes(BLOCKS, {
    "curtain": shaped("curtain", 3, ["III", "W W", "W W"], I=_I, W=_W),
    "sofa": shaped("sofa", 2, ["W  ", "WWW", "IAI"], W=_W, I=_I, A=_ALLOY),
    "low_table": shaped("low_table", 2, ["SSS", "I I"], S=_SLAB, I=_I),
    "shelf": shaped("shelf", 2, ["SSS", "I I", "SSS"], S=_SLAB, I=_I),
    "floor_lamp": shaped("floor_lamp", 1, [" P ", " I ", "IRI"], P=_PG, I=_I, R="minecraft:redstone"),
    "picture": shaped("picture", 2, ["III", "IPI", "III"], I="minecraft:iron_nugget", P="minecraft:painting"),
    "microscope": shaped("microscope", 1, ["G ", "I ", "QQ"], G=_PANE, I=_I, Q=_Q),
    "glassware": shaped("glassware", 2, ["G G", "GQG"], G=_PANE, Q=_Q),
    "whiteboard": shaped("whiteboard", 2, ["III", "QQQ", "BRG"], I="minecraft:iron_nugget", Q=_Q,
                         B="minecraft:blue_dye", R="minecraft:red_dye", G="minecraft:green_dye"),
    "folding_table": shaped("folding_table", 1, ["SSS", " AI"], S=_SLAB, A=_ALLOY, I=_I),
    "overhead_locker": shaped("overhead_locker", 1, ["III", "ACA"], I=_I, A=_ALLOY, C="minecraft:chest"),
    "wash_unit": shaped("wash_unit", 1, ["GGG", "QBQ", "III"], G=_PANE, Q=_Q, B="minecraft:bucket", I=_I),
    "shower": shaped("shower", 1, ["GIG", "GBG", "QAQ"], G=_PANE, I=_I, B="minecraft:bucket", Q=_Q, A=_ALLOY),
    "toilet": shaped("toilet", 1, ["  Q", "QBQ", " I "], Q=_Q, B="minecraft:bucket", I=_I),
})
