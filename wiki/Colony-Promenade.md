# Colony Promenade

Since 0.12.0 NeroDecor ships a building for NeroColonies: the **Promenade**, a Chroma-lit street that a colony
can build in three levels, growing from a lamp-lined street into a plaza with a glowing centrepiece. It is the
place the colony's Nerans gather in the evening.

The Promenade is **data only**. It adds no new block, item or recipe to NeroDecor, and NeroDecor does not depend
on NeroColonies: without NeroColonies 1.0.0 or later the files are simply never read.

## The building

| Level | Size (W x D x H) | Stage | What it adds |
| --- | --- | --- | --- |
| Promenade I | 9 x 11 x 4 | Settled | A street: a tread-plate carriageway with a glowing centre line, planter runs, stools and four lamp posts |
| Promenade II | 13 x 13 x 4 | Growing | Wider pavements, two cafe tables with stools, a planter screen to the north, four more lamp posts and two Chroma Cube bollards at the entrance |
| Promenade III | 17 x 17 x 7 | Thriving | A square: a cross street, a ring of Floor Tiles, ten more lamp posts, corner planters and the centrepiece |

The street is paved in Panel Starsteel with a Hull Nero Alloy kerb and a Station Tread Plate carriageway. Its
lights are all NeroDecor's own:

- **Lamp posts**: two [Light Pillars](Chroma-Lights.md) under a Halo Ring.
- **The centre line and the plaza ring**: [Floor Tiles](Chroma-Lights.md), joined into one glowing strip.
- **The centrepiece** (level III): a column of four [Chroma Cubes](Chroma-Cube-And-Paint-Gun.md) painted cyan,
  light blue, blue and purple on a Hull Starsteel dais, crowned by a Halo Ring, with a Halo Ring on each corner of
  the dais and a planter on each side.
- **Furniture**: Planters, Lab Stools and Lab Benches from [Lab & Habitat](Lab-And-Habitat.md). A player can sit
  on a stool and cycle a planter's plant, as anywhere else.

Each level is an upgrade of the one before: every lamp, planter, stool, table and cube already standing stays
where it is, and the colony only adds what is new. The colony builds it like any other mod building: it starts
only when the whole bill (NeroDecor blocks only) is in colony storage. A colony may have one Promenade.

## What it does for the colony

- It is a **social** building: in the evening the colony's Nerans walk to it and spend time there, and children
  play there during the day, the same as at NeroColonies' own Well Plaza or Market Square.
- Every level opens a place in the colony's **Lamplighter** trade, the same as the Planning Hall. How many
  Lamplighters a colony may have is set by NeroColonies' Lamplighter trade, not by the Promenade.
- It **raises the colony's morale**. While the Promenade stands finished, the colony's morale target gains a
  bonus: **+2** for level I, **+3** for level II and **+4** for level III, in morale points on NeroColonies' 0 to
  100 scale. Morale moves toward the new target gradually, as it always does. Only the best morale building
  counts, never a sum, and a server can lower or turn off the bonus with NeroColonies' `moraleBuildingBonusCap`
  and `moraleBuildingBonus` settings. `/nerocolonies colony info` shows the bonus.

## The Chroma lights

The Promenade's lights are placed with no Chroma Hub. Unlinked, a Chroma light glows NeroDecor's idle cyan, and
a Chroma Cube shows the colour painted into it, so the whole street reads as one cyan-lit scheme with a coloured
centrepiece.

Anyone allowed to build in the colony can link the lights to their own hub with the Chroma Linker and recolour or
animate them, exactly as with lights they placed themselves (see the [Chroma Guide](Chroma-Guide.md)). Linking
asks the same build permission as breaking the block, so a claim that protects the colony also protects its
lights.

## What is not in it, and why

- **No Chroma Hub.** A hub records its owner, and one placed by a colony builder would have no owner and no
  network, so it would do nothing.
- **No doors, holograms, screens or globes.** These have block entities; a colony building keeps to plain blocks
  that store nothing.

You can still add any of them yourself: they work in a colony exactly as anywhere else.

## Privacy

The Promenade stores nothing about anyone. Linking its lights to a hub follows the hub's usual rules; see
[Privacy](Privacy.md).

## For pack makers

The blueprints are under `data/nerodecor/nerocolonies/blueprints/promenade_{1,2,3}.json`, and the morale bonus
is in `data/nerodecor/nerocolonies/morale/promenade.json`:

```json
{
  "buildings": [
    {"building": "nerodecor:promenade_1", "bonus": 2},
    {"building": "nerodecor:promenade_2", "bonus": 3},
    {"building": "nerodecor:promenade_3", "bonus": 4}
  ]
}
```

A data pack can replace them; NeroColonies checks them when it loads them and drops a file that breaks its rules, with the reason
in its log.
