# Changelog

All notable changes to **NeroDecor** are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

## [0.19.0] - 2027-01-01

### Added

- **Room Planner**, a tool that saves a room and builds it again somewhere else.
  - Mark two corners and give the room a name. Save everything, or only the furniture.
  - A see-through room shows where it will stand. Turn it and move it until it fits.
  - It lists the materials and sets the blocks from your inventory. Paint is free, and it never breaks a block.
  - Use it on a finished room and it puts back what is missing.
- **Eight ready-made rooms**: Galley, Mess Room, Bedroom, Lounge, Crew Cabin, Captain's Cabin, Lab and Washroom.
- **Share codes**: send a room to a friend as a line of text, also to another server or Minecraft version.
- Data packs can add rooms. The wiki page Room Planner explains the files.
- Two quests in the Architect chapter: Move Right In, and Same Again, Please.
- Server settings: `planner.enabled`, `planner.maxRoomSide` and `planner.blocksPerSecond`.
- `/nerodecor gallery rooms` builds the eight rooms in a row.

## [0.18.0] - 2027-01-01

### Added

- **Furniture**, a new collection of 24 blocks.
  - Galley: Kitchen Counter, Wall Cupboard, Crew Fridge, Dining Table, Dining Chair and Tableware.
  - Cabins: Bed, Bedside Table, Wardrobe, Overhead Locker, Folding Table, Floor Lamp, Rug, Curtain and Picture.
  - Washroom: Wash Unit, Shower and Toilet.
  - Lounge: Sofa, Low Table and Shelf.
  - Lab: Microscope, Glassware and Whiteboard.
- Counters and sofas turn corners. Tables, rugs, curtains, wardrobes, overhead lockers and whiteboards join side by side.
- The Crew Fridge and Wardrobe store 18 stacks, the Wall Cupboard and Overhead Locker 9. Hoppers and item pipes work on them.
- Furniture can be painted with the Paint Gun. The Floor Lamp takes its colour from a Chroma Hub instead.
- With NeroAgriculture, Kitchen Counters are part of its kitchens.
- The showroom (`/nerodecor gallery`) has three new bays: a galley, crew quarters, and a lounge with a lab.
- The demo world has two new rooms: a galley and crew quarters.

### Changed

- The Crew Bunk is a real bed: you can sleep in it and it sets your spawn.
- Requires Neroland Core 1.42.0.
- Dependencies: NeoForge 26.4.1.9-beta, neroland-gradle 0.6.3.

### Fixed

- Errors that another mod's failed start causes in NeroDecor are no longer reported as NeroDecor's.

- For contributors: `tools/launch.py`, which the Run, Debug and Server tasks use, also starts on Python 3.8.

## [0.17.0] - 2026-12-28

### Changed

- Block textures have new, brighter shading. Every block keeps its own colours.
- These textures are unchanged: the see-through glass blocks (Luna Bead Glass did change), the Viewport Frame, glow layers,
  hologram beams, holo curtains, wall screens, the Void Crystal Lattice, and the plants and soil in planters. In the Seven
  Worlds collection, Ember Basalt, Ash Tile, Bubble Ice, Frost Plate, Snow Brick, Spore Tile, Regolith Brick, Spherule
  Stone, Dust Drift Tile, Faceted Crystal and Shard Mosaic are unchanged too.
- Requires Neroland Core 1.39.2.
- For contributors: block textures are finished by `tools/neroland_style.py` (`--check`).
- For contributors: the Run, Debug and Server tasks in the workspace now build the Neroland mods they need before the game
  starts, through `tools/launch.py`, and the Fabric jars Gradle asks for whichever loader you start. They also cover
  Minecraft 26.4.1.

## [0.16.1] - 2026-12-26

### Fixed

- For contributors: the asset tools run again. A folder named `tools/collections` hid Python's own `collections` module;
  it is now `tools/nerodecor_collections`. The recipe-unlock generator writes the same form as the shipped files.
- Crashes caused by another mod's broken mixin are no longer reported as NeroDecor's.

### Changed

- Requires Neroland Core 1.38.1.
- Dependencies: NeoForge 26.4.1.7-beta.

## [0.16.0] - 2026-12-24

### Added

- A NeroDecor exhibit in Neroland Core's demo world (Singleplayer, Nero Mods Demo) on Minecraft 26.3 and newer: a
  Chroma room whose hub anyone may open, a command bridge, a working airlock, and a wall of all seventeen paint colours
  with a globe of each world, each with a short sign.

### Changed

- Requires Neroland Core 1.37.3.
- Builds against NeroLink 1.9.1.
- Updated the Neroland build plugins to 0.6.1.
- Rewritten store page description: shorter, current, with a first-hour guide.

### Fixed

- The creative inventory no longer crashes when a Forge client joins a server without NeroDecor.

## [0.15.1] - 2026-12-24

### Fixed

- **The game no longer crashes at start-up on Minecraft 1.21.1, 1.21.3 and 1.21.4.** Painted walls had no shape in
  every colour but one, which stopped the game while it loaded.

### Changed

- Requires Neroland Core 1.37.1.
- Updated Forge for 1.20.6, 1.21.1, 1.21.11 and 26.1.2 to 26.4.1, NeoForge for 26.4.1 to 26.4.1.5-beta and Fabric API
  for 26.3 and 26.4.1.
- Crash report tags `dist` and `runtime` are now named `mc_side` and `build`.

## [0.15.0] - 2026-12-20

### Added

- Minecraft 26.4.1 on NeoForge, Fabric and Forge.

### Changed

- The Minecraft 26.4 builds now declare 26.4 only; 26.4.1 has its own builds.
- Requires Neroland Core 1.37.0.
- Updated NeoForge for 26.4 to 26.4.0.34-beta and Forge for 26.4 to 26.4-67.0.8.
- Updated the Neroland build plugins to 0.6.0.

## [0.14.7] - 2026-12-17

### Added

- Gallery images in `art/gallery/`, taken by the new `captureGallery` Gradle task (a Fabric 26.4 client game test that
  builds the gallery scene and saves 1920x1080 screenshots; see `art/gallery/README.md`).

### Changed

- Builds against Neroland Core 1.35.2, NeroLink 1.8.4. Neroland Core 1.35.2 or newer is now required.

## [0.14.6] - 2026-12-14

### Changed

- Build: Gradle 9.9.4 and the Neroland convention plugins 0.5.0 (Stonecutter 0.10.1, Fabric Loom 1.20.2,
  ForgeGradle 7.0.42).
- Dependencies: NeoForge 26.4.0.31-beta, Forge 26.2-65.1.8, Neroland Core 1.35.1, Fabric API 0.155.5+26.1.2, Fabric
  API 0.161.2+26.2, Fabric API 0.169.4+26.3, Fabric API 0.169.4+26.4, Sentry 8.68.0.
- CI: every GitHub Action now follows its latest major tag, so fixes and minor updates arrive without a change here.
- Tooling: markdownlint 0.42.2 for the local Gradle helper server.

## [0.14.5] - 2026-12-11

### Fixed

- Fabric 26.4: the game crashed while creating or loading a world, because one of the mod's commands used a check
  that Minecraft 26.4 no longer accepts. The command now checks it when it runs.

### Changed

- Dependencies: Neroland Core 1.33.0, NeoForge 26.4.0.19-beta, Forge 26.4-67.0.4.

## [0.14.4] - 2026-12-11

### Changed

- Renamed two blocks so their names no longer clash with blocks from other Neroland mods: the Blast Door is now the
  **Hangar Door** (NeroSecurity has its own Blast Door), and the Duct is now the **Vent Duct** (NeroLogistics has
  its own ducts). Only the English names changed: block ids, recipes, loot and tags are the same, so placed blocks
  and existing worlds are unaffected. The wiki uses the new names.
- Dependencies: Neroland Core 1.32.1, NeroLink 1.8.2 (dev runs only), NeoForge 26.4.0.16-beta, Forge 26.4-67.0.2.
- Build: the main development target is now Minecraft 26.4 (settings plugin 0.4.0); older lines are backports.

## [0.14.3] - 2026-12-10

### Fixed

- Minecraft 26.4: creating or loading a world no longer stops on "Preparing for world creation". Minecraft 26.4
  accepts only its own command argument types, and this mod's commands used Brigadier's text and number arguments,
  which crashed the command setup. They now use Neroland Core's `CommandArguments`, which picks the right type for
  each Minecraft version; the commands work as before.

### Changed

- Dependencies: Neroland Core 1.32.0.
- Store page: the NeroLink app is out of beta, so the description now links to the app instead of the beta sign-up.

## [0.14.2] - 2026-12-10

### Fixed

- Crash reporting could crash the game. When another mod logged an error whose exception chain loops back on
  itself (an exception suppressed by its own cause), NeroDecor's log listener followed the loop until the stack
  overflowed, and the logging call that should only have reported the error threw instead. The listener now walks
  each chain once, stops after 64 exceptions, and never lets a failure of its own reach the code that was logging.
- The check that skips other mods' mixin failures stops after 32 causes, so a looping cause chain cannot hang it.

### Changed

- Dependencies: Neroland Core 1.31.1.

## [0.14.1] - 2026-12-10

### Fixed

- Three recipes no longer clash with other recipes: the Pressure Trapdoor is now Iron Trapdoor, Heavy Weighted Pressure Plate, Iron Trapdoor in a row (it shared a grid with the Iris Hatch); the Locker now has Iron Bars at the top centre (it shared a grid with the NeroSecurity Secure Chest); the Truss Beam now has Iron Bars either side of its centre ingot (it shared a grid with the Nerospace Truss).

### Changed

- Optional NeroLink pin raised to 1.8.0.

## [0.14.0] - 2026-12-08

### Added

- Minecraft 26.4 on NeoForge, Fabric and Forge.
- The code is updated for the Minecraft 26.4 API (block sound sets, menu slot sections, the new screen, command permission and client registry calls).
- **Create compatibility (optional, data only).** The Chroma Hub is tagged `create:non_movable`, so a contraption
  cannot carry a hub away from the network recorded at its place in the world (break and re-place a hub to move
  it, as before). The tag loads only when Create is installed (Forge 1.20.1, Fabric 1.20.1, NeoForge 1.21.1);
  NeroDecor does not depend on Create. New wiki page `Create-Compatibility.md`.

### Changed

- Dependencies: Forge 26.4-67.0.0, NeoForge 26.4.0.4-beta, Fabric API 0.169.3+26.4, Neroland Core 1.31.0, Forge 26.2-65.1.7, Forge 26.3-66.1.11, JEI 29.54.0.123 (26.1.2), JEI 31.25.0.136
  (26.3), the Neroland convention plugins 0.3.0.
- Neroland Core 1.26.4 is the compiled version; dev runs use NeroLink 1.7.2.
- Loader patch updates: NeoForge 21.1.268 (1.21.1), 26.1.2.130, 26.2.0.95 and 26.3.0.119; Forge 66.1.9 (26.3); Fabric API 0.92.13 (1.20.1), 0.116.19 (1.21.1), 0.141.7 (1.21.11), 0.155.4 (26.1.2),
  0.161.1 (26.2) and 0.169.0 (26.3).

## [0.12.0] - 2026-12-04

### Added

- The **Promenade** for NeroColonies: three blueprint levels of a Chroma-lit street that grows into a plaza
  (`data/nerodecor/nerocolonies/blueprints/promenade_{1,2,3}.json`). Level I is a street with a glowing Floor Tile
  centre line, planters, stools and lamp posts (Light Pillars under Halo Rings); level II adds cafe tables, more
  lamps and Chroma Cube bollards; level III is a square with a cross street, a ring of Floor Tiles and a
  centrepiece of painted Chroma Cubes on a dais. Each level is a `social` building where Nerans gather in the
  evening and opens a place in the Lamplighter trade. A building morale file
  (`data/nerodecor/nerocolonies/morale/promenade.json`) gives a colony with a finished Promenade a morale bonus of
  2, 3 or 4 points for levels I, II and III (NeroColonies counts only the best one, never a sum, capped by its
  `moraleBuildingBonusCap`). Every block is a plain NeroDecor block with no block entity;
  the Chroma lights are placed unlinked (idle cyan) and no Chroma Hub is ever placed. Needs NeroColonies 1.0.0 or
  later. Data only: no new block, item or recipe, no Java or manifest dependency on NeroColonies, and nothing
  stored. Generated by `tools/gen_colony_blueprints.py` with the morale file (`--check` fails on drift); the display names are in
  `en_us` (through `tools/gen_resources.py`); `colony/ColonyBlueprintsTest` checks them; wiki page
  `Colony-Promenade.md`.

## [0.11.4] - 2026-12-03

### Fixed

- No more "Missing model for variant" warnings at resource load for the Light Strip, Neon Tube, Glyph Strip,
  Hazard Stripe, Pipe Bracket, Ticker Strip and Cable Tray. Their blockstates only listed states whose run axis
  lies in the mounting face, but the blocks also have states with the axis pointing out of the face (never
  produced by placement or rotation). Those states now reuse the model of the axis the block's shape already
  falls back to, so every state has a model.

## [0.11.3] - 2026-12-03

### Changed

- Build: the Gradle scripts use neroland-gradle 0.2.0. Maven Central dependencies are fetched through Google's
  mirror first, so release builds stall less often when Maven Central is slow (`-Pneroland.centralMirror=false`
  turns the mirror off).
- The GitHub wiki copy of each page now opens with a link to the same page on nerolandmc.net (wiki publish workflow only; the mod is unchanged).

## [0.11.2] - 2026-12-03

### Fixed

- Held blocks no longer render at full block size in the hand (#3). Hull, panel and glass cubes, the legacy
  neon blocks and the Luminous collection (Aurora Glass, Capacitor Bank, Circuit Plating and its slab, Crystal
  Lattice, Data Stream Panel, Fusion Lamp, Holo Grid Floor and its slab, Ion Vent, Lumen Panel and its slab,
  Plasma Conduit, Starfield Panel, Starsteel Pillar, Void Rift, Xeno Bloom) had block models without a parent,
  so they carried no display transforms. Their models now inherit `minecraft:block/block`, which gives them
  vanilla's hand, inventory, ground and item-frame sizes.

## [0.11.1] - 2026-12-02

### Changed

- Build: the Gradle scripts now use the shared Neroland convention plugins (`za.co.neroland.*` from
  [neroland-gradle](https://github.com/Neroland/neroland-gradle)), so they hold only what NeroDecor does
  differently.

### Fixed

- The 26.x jars now declare an upper Minecraft bound (for example `[26.3,26.4)` on NeoForge, `>=26.3 <26.4` on
  Fabric), so they no longer claim to load on newer Minecraft versions they were never built for.
- Forge: `mods.toml` now declares the minimum Forge build NeroDecor was compiled against, and the bundled
  Sentry is the same version (8.64.0) the mod compiles against instead of 8.45.0.
- Forge 1.20-1.20.4: the jar manifest now names the mixin config (with its refmap), as Forge before 1.20.5
  expects.

## [0.11.0]

### Added

- Minecraft 1.21.3, 26.1 and 26.1.1 on Fabric, Forge and NeoForge.

### Fixed

- Build: a comment-only root `build.gradle.kts` is back so Dependabot's Gradle updates work again; Gradle never
  evaluates it.

## [0.10.3] - 2026-12-01

### Changed

- Build: every Gradle script is now Kotlin DSL (`settings.gradle.kts`, `stonecutter.gradle.kts` and each loader's
  `build.gradle.kts`). The conversion is one to one: the jars, their contents and the build tasks are unchanged. The
  unused root `build.gradle` is gone.

## [0.10.2] - 2026-11-27

### Added

- Fabric supports Minecraft 1.20 through 1.20.6. Forge supports 1.20 through 1.20.4 and 1.20.6. NeoForge supports 1.20.2 through 1.20.6, with the Forge jar for legacy NeoForge 1.20.1.

## [0.10.1] - 2026-11-26

### Added

- Fabric supports Minecraft 1.20 through 1.20.6. Forge supports 1.20 through 1.20.4 and 1.20.6. NeoForge supports 1.20.2 through 1.20.6, with the Forge jar for legacy NeoForge 1.20.1.
- NeoForge 1.20.5 uses loader 20.5.21-beta with Neroland Core 1.24.0 or newer.

## [0.10.0] - 2026-11-24

### Added

- Minecraft 1.20.5 on Fabric and 1.20.6 on Fabric, Forge and NeoForge.

### Changed

- Requires Neroland Core 1.23.0 or newer.

## [0.9.0] - 2026-11-22

### Added

- Chroma data is now part of Neroland Core's combined export (`/neroland data exportme`). It matches
  `/nerodecor privacy export` except that it never names another player: hubs you own list how many players
  hold each role, not who. Built in memory; no file is written and nothing is logged.

### Changed

- Requires Neroland Core **1.20.1**.

### Fixed

- Crash reports could be silently dropped when another mod (any Nero mod included) started Sentry after
  NeroDecor: all of them share one bundled Sentry, and each global `Sentry.init` replaced the previous client.
  NeroDecor now reports through a client of its own and never touches the global hub.

## [0.8.4] - 2026-11-26

### Added

- Three player milestones for other mods to read: `nerodecor:scene_authored` (first scene saved on a Chroma hub), and `nerodecor:hub_linked/16` and `nerodecor:hub_linked/64` (a Chroma network you own reaches 16 or 64 linked blocks, by Linker, box, flood or auto-adopt). NeroTrophies can award the Light Show and Wired Up trophies from them. Only the player's UUID goes into Core's progression store; nothing is logged.

## [0.8.3] - 2026-11-21

### Changed

- Transitioning to stable versions: the alpha/beta label is dropped from the version number, so this release is **0.8.3** (previously 0.8.3-beta.1). Nothing else changes with the version label.

### Dependencies

- Updated Neroland Core from 1.17.0 to 1.17.6.
- Updated NeroLink from 1.0.0 to 1.2.2.
- Updated Fabric Loader from 0.19.5 to 0.20.1.
- Updated Fabric API (Minecraft 1.21.1) from 0.116.17+1.21.1 to 0.116.18+1.21.1.
- Updated Fabric API (Minecraft 26.3) from 0.162.0+26.3 to 0.166.2+26.3.
- Updated NeoForge (Minecraft 1.21.1) from 21.1.265 to 21.1.266.
- Updated NeoForge (Minecraft 26.1.2) from 26.1.2.116 to 26.1.2.126.
- Updated NeoForge (Minecraft 26.2) from 26.2.0.90 to 26.2.0.93.
- Updated NeoForge (Minecraft 26.3) from 26.3.0.76 to 26.3.0.103.
- Updated Forge (Minecraft 1.21.1) from 1.21.1-52.1.20 to 1.21.1-52.1.21.
- Updated Forge (Minecraft 1.21.11) from 1.21.11-61.2.4 to 1.21.11-61.2.5.
- Updated Forge (Minecraft 26.1.2) from 26.1.2-64.1.4 to 26.1.2-64.1.6.
- Updated Forge (Minecraft 26.2) from 26.2-65.1.4 to 26.2-65.1.6.
- Updated Forge (Minecraft 26.3) from 26.3-66.0.11 to 26.3-66.1.8.
- Updated JEI (Minecraft 26.1.2) from 29.47.0.109 to 29.53.0.115.
- Updated JEI (Minecraft 26.2) from 30.42.0.236 to 30.48.0.244.
- Updated JEI (Minecraft 26.3) from 31.12.0.65 to 31.17.0.113.
- Updated the EMI port for Minecraft 26.3 to build+62 on Fabric and NeoForge.
- Updated Stonecutter from 0.9.8 to 0.10.
- Updated the Gradle distribution from 9.8.1 to 9.9.1.
- Updated the Sentry Java SDK from 8.60.0 to 8.64.0.

## [0.8.3-beta.1] - 2026-11-14

### Fixed

- **Server crash when closing a double sliding door (`StackOverflowError`).** Closing one door of a pair told its
  partner to close, which told the first door to close again, without end, because a closing door counts as open
  until its animation finishes. The partner now follows once. Opening was not affected.

## [0.8.2-beta.1] - 2026-11-14

A small fix release. Still requires Neroland Core 1.17.0 or later; Core 1.17.6 also stops a damaged Chroma Hub
save file from erroring on every world load.

### Fixed

- **EMI: possible "Rendersystem called from wrong thread" crash while EMI reloads.** NeroDecor's EMI info pages
  (Chroma Hub, Chroma Linker, Paint Gun, Scene Chip) laid out their text while EMI was building its lists on a
  background thread, which can touch the renderer and crash. The text is now laid out the first time a page is
  shown. The pages look the same.

### Changed

- **Crash reporting stays off during automated test runs** (the GameTest server, client game tests and CI), so
  test runs no longer send reports. Normal play is unchanged. Start the game with
  `-Dnerodecor.telemetry.disabled=true` to turn crash reporting off for any run.

## [0.8.1-beta.1] - 2026-11-14

The "Chroma" release: a hub-driven colour and animation system, 106 new blocks in ten collections, block entities
for doors, holograms and screens, and a walkable showroom. Existing worlds load: 0.7.x neon cubes turn into Chroma
Cubes of the same colour on their own. Still requires Neroland Core 1.17.0 or later.

### Added

- **Chroma system.** A **Chroma Hub** owns a network of up to 4,096 linked blocks inside its volume (48 x 32 x 48 by
  default). The **Chroma Linker** binds to a hub (sneak-use) and links blocks one at a time, by box drag or by
  flood fill. Each network has up to 32 zones and a 256-colour palette; colours are RGB with a brightness level, and
  a Chroma Cube's light level follows its brightness. Hub data is saved per dimension with Neroland Core's recovery
  guard and a last-known-good backup.
- **Chroma Hub editor.** Empty-hand use on a hub opens it: Zones, Palette, Scenes, Access and a 3D View tab with
  orbit, pan, zoom, Y-slice, brush, box, fill, two-point and axis gradients, eyedropper and zone assignment; an
  HSV / hue / light / hex colour picker with A/B colours; Apply, Revert and 32-step undo/redo. Access roles are
  Owner, Admin, Painter and Viewer (at most 64 trusted players).
- **Scene composer.** The Scenes tab's **Compose** view authors a scene zone by zone: each zone gets either an
  effect (type, period, amplitude, axis, wavelength, density and two colours from the picker) or a keyframe
  timeline (up to 32 keys, each a tick offset, a colour from the picker and an easing: linear, ease in, ease out,
  ease in-out or step; add, remove and reorder keys; a length and a loop flag). A live preview samples the same
  effect and timeline code the blocks run (one cycle at the hub, a row of blocks along the axis, and a live
  swatch). **Store scene** saves to the selected slot and **Load** brings a slot back for editing. The flash
  limit is checked before sending and again on the server; a refused scene shows a red banner. The slot list
  marks the playing slot **LIVE** and its Play buttons read clearly as enabled.
- **Scenes and animation.** Eight scene slots per hub; each zone plays an effect (pulse, breathe, chase, axis wave,
  radial ripple, rainbow, sparkle, sky mirror) or a keyframe timeline (up to 32 keys), authored in the scene
  composer above, as a quick effect on every zone, or imported from a share code or Scene Chip. Triggers: manual, redstone
  (strength 0 = static, 1-15 pick slots), daylight (dawn/day/dusk/night) and music (client-side, note blocks and
  jukeboxes). Colours are computed on each client from the game time, so playing a scene sends no per-block
  traffic and never rebuilds chunks. Client options for reduced motion and turning animation off; server
  kill-switches.
- **Photosensitivity rule.** Scenes are sampled on the server before they are saved; a scene in which more than a
  quarter of the sampled positions flash more than three times in any second is rejected with an explanation.
- **Scene Chip** (stores one scene; use on a hub to load, sneak-use to copy) and **share codes** (`ND1-...`) to copy
  scenes between hubs and players. Scenes carry no author.
- **Paint Gun.** Recolours a paintable block in the world without breaking it.
- **106 new blocks** (165 registered, cap 200):
  - Chroma Lights (12): light strip, edge trim, floor tile + slab, step light, ceiling coffer, light pillar, neon
    tube, light pane, sconce bar, halo ring, cage lamp.
  - Bulkhead (12): sliding door (two side by side open together), iris hatch, 3x3 blast door, pressure trapdoor,
    airlock frame, door status light, access pad, viewport frame, porthole, canopy glass, roller shutter, smart
    glass (use or redstone toggles it opaque).
  - Holo (8): holo projector, holo sign (two editable lines), arrow sign, world globe (seven worlds), holo table,
    holo curtain, holo plinth, ticker strip.
  - Command (8): command console (straight, inner and outer corners), wall screen (N x M tiles read as one
    display), keyboard shelf, operator chair, server rack, drive rack, patch panel, blinkenlight panel.
  - Lab & Habitat (8): lab bench, fume hood, specimen tank, sample fridge, lab stool, crew bunk, locker, planter.
  - Gantry (8): catwalk, catwalk stairs, railing, gantry ladder, floor grate + slab, strut, truss beam.
  - Conduits (9): decor pipe, pipe valve, pipe gauge, cable tray, hanging cables, duct, duct fan, coolant tube,
    beam emitter prop.
  - Seven Worlds (24): three or four blocks for each of Station, Luna, Mars, Cindara, Glacira, Greenxertz and
    Nyxara (named after the Nerospace worlds; no dependency).
  - Ancients (7): glyph block (8 glyphs), ancient brick, cracked ancient brick, ancient pillar, dormant core,
    glyph strip, arch lintel.
  - Greebles (8): louvre vent, maintenance panel, hazard stripe, deck sign, warning placard, rivet plate, pipe
    bracket, floor arrow.
  - Chroma core (2): Chroma Hub and Chroma Cube.
- **Block entities** (11 types, none ticking): animated doors (sliding door, iris hatch, blast door, pressure
  trapdoor, shutter), holo projector, holo sign, world globe, holo table, wall screen and the Chroma Hub. The holo
  sign, holo table and wall screen accept Neroland Core `link.display` pushes; a wall screen group's anchor tile
  renders the whole display.
- **Seats.** Operator chairs and lab stools can be sat on (an invisible seat entity that is never saved).
- **Empty-hand use cycles looks** on many blocks: glyphs, deck sign numbers, placard symbols, arrow directions,
  planter plants, globe worlds, maintenance panel and cabinet doors, hazard stripe edge, sconce orientation.
- **Recipes** for every new block and tool from vanilla materials (Nero Alloy for the blast door): 195 recipes in
  all, each with a recipe-book unlock, plus stonecutter routes for slabs, Seven Worlds variants and Ancients
  shapes. See the wiki's Recipes page.
- **JEI and EMI** information pages for the hub, linker, paint gun and Scene Chip (26.x builds); the legacy neon
  items are hidden there.
- **NeroLink link schema 2.** The `nerodecor` link module adds a Chroma remote: the requester's own hubs, zones and
  scenes, a few safe actions and live events, scoped to hubs the requester owns or is trusted on. Details on the
  wiki's Link Module page.
- **Privacy.** Hub data is erased through Neroland Core's player-data erasure: the player leaves every trusted
  list and their hubs are orphaned (names reset, colours kept) for operators to reclaim with
  `/nerodecor chroma claim`. `/nerodecor privacy export` writes a player's own hub data to a JSON file. Orphaned
  hubs are deleted after 30 days, broken-hub networks after 90, exports after 7.
- **Showroom.** `/nerodecor gallery` (operators only) now builds a walkable showroom of eight staged bays, each
  with its own wall, floor and ceiling materials: reactor hall, observation deck, command bridge, server vault,
  airlock sequence, Chroma corridor (playing a slow wave scene), Seven Worlds museum and ancient vault.
  `/nerodecor gallery clear` removes the showroom remembered for this dimension (and refuses when there is none),
  reporting the blocks and hub networks it removed.
- **Block grid.** `/nerodecor gallery grid` (operators only) builds a catalogue of every obtainable NeroDecor block,
  read from the registry so new blocks appear on their own: one row per collection on a dark floor, each block in
  a sensible default state against a backing wall (doors closed, the blast door whole, connecting blocks as a run
  of three, connected surfaces as a 3 x 2 panel), a holo sign label per row, a paint swatch row in all 17 colours
  and a Chroma demo strip playing a slow wave. A block no collection claims is shown in an UNSORTED row and
  reported. `/nerodecor gallery grid clear` removes the grid remembered for this dimension.
- **`/nerodecor capture`.** A client command, `/nerodecor capture [showroom|grid|all|here] [count]`, that saves
  screenshots from fixed camera angles (a hero and a detail shot per showroom bay, six over the grid, or your
  current view) to `screenshots/nerodecor/<yyyyMMdd-HHmmss>_<view>.png`. It hides the HUD, sets each view's field
  of view, moves operators there (spectator mode, night) with the new operator-only `/nerodecor capture goto`,
  and restores everything afterwards. Works on every supported loader and version.
- **Test harnesses.** JUnit tests for the pure Chroma code, server GameTests on NeoForge 26.3 (placement, 0.7.1
  save fixture, Chroma links, scenes, privacy, recipes, showroom, block grid), and a Fabric client game test that
  screenshots the showcase, the block grid and the showroom from the capture viewpoints, runs a short capture,
  and shoots every hub tab and the scene composer, plus a Chroma layer performance pass (4,096 animated cubes on
  one hub).

### Changed

- **Neon folded into the Chroma Cube.** The twelve `neon_*` blocks are now hidden legacy blocks: placed neon,
  neon items in inventories, dropped items and containers in loaded chunks convert to a Chroma Cube of the same
  colour. The old neon recipes now dye and recolour Chroma Cubes. The fold never reads a container that still
  holds an unrolled loot table (dungeon and structure chests keep their loot until a player opens them) and skips
  freshly generated chunks.
- The per-dimension Chroma save file now carries a format version (`v`; files without it load as version 1), and
  one malformed network entry is skipped and counted instead of sending the whole file to recovery.
- Paintable slabs, stairs, walls and panes now show their paint colour, and pre-dyed items show it in the
  inventory.
- `/nerodecor gallery` builds the showroom; the old flat grid is replaced by the collection catalogue at
  `/nerodecor gallery grid`, and `gallery grid clear` now clears the remembered grid instead of the area around
  you. Every gallery command now needs operator rights (permission level 2):
  creative mode alone is no longer enough, because the showroom clears a large box and removes any hub network
  whose hub stood in it, whoever owns it.

### Upgrading from 0.7.x

- Back up the world first, as always.
- Neon cubes convert automatically the first time their chunk loads or the item ticks in an inventory; nothing
  needs to be done by hand. Items in ender chests and in chunks that are never loaded again stay as neon until
  they are.
- The `neon_*` ids remain registered (hidden) throughout 0.8.x so old saves keep loading. **They are removed in
  0.9.0**: load every world you care about in 0.8.x once before updating past it.

## [0.7.1-beta.2] - 2026-10-31

### Changed

- Release uploads now target CurseForge and GitHub Releases only.
- Removed automatic project description and gallery uploads.
- Renamed the website overview source to `art/description.md` and refreshed public documentation links.

## [0.7.0-beta.2] - 2026-10-30

Adds Minecraft 1.21.x builds next to the 26.x ones and fixes recipe-book unlocks. Existing worlds load
unchanged. **Now requires Neroland Core 1.17.0 or later** (was 1.15.0).

### Added

- **Minecraft 1.21.x builds.** NeroDecor now also builds for Minecraft 1.21.1, 1.21.4, 1.21.5, 1.21.8 (also
  runs on 1.21.7), 1.21.10 (also runs on 1.21.9) and 1.21.11, on NeoForge, Fabric and Forge, next to the 26.1.2,
  26.2 and 26.3 jars. The 1.21.x jars need Java 21. Every block, paint tint, connected texture, ambient effect
  and the `/nerodecor gallery` command is available on every version; nothing is left out. On 1.21.1, recipes
  are converted to that version's format when the mod is built. Nothing changes on 26.x. The 1.21.x builds
  have not been tested in a live game yet.

### Changed

- Now requires Neroland Core 1.17.0 or later, the first Core release with Minecraft 1.21.x builds. This applies
  to every build, 26.x included.

### Fixed

- Crafting recipes now unlock in the recipe book the first time a player picks up one of their ingredients (81 recipe-unlock advancements, generated by `tools/gen_recipe_unlocks.py`; run it again after adding a recipe, `--check` verifies).

## [0.6.0-beta.1] - 2026-10-20

Adds a read-only NeroLink companion module, gives NeroDecor its own creative tab and fixes drops on
Minecraft 26.3. Existing worlds load unchanged. **Now requires Neroland Core 1.15.0 or later** (was
1.13.0).

### Added

- **NeroLink companion module** — NeroDecor now registers a read-only module with Neroland Core's
  link API, closing the loop on the Core palette/decor contracts it already consumes. Two catalogue
  sections, both searchable via `q` and capped at 512 rows:
  - **`palette`** — Core's shared palette export (finish id, name, sRGB value and `#RRGGBB` string,
    channels, emissive flag and light level, source material tag) plus NeroDecor's own paint
    vocabulary, the 16 accents and `NATURAL` of `DecorColor`. Reports
    `finishes_registered_by_mod: 0` explicitly, since NeroDecor consumes the palette rather than
    contributing to it.
  - **`blocks`** — every registered block in registration order, the Luminous collection included,
    with its shape (cube/slab/stairs/wall/pane/pillar), collection (`decor` or `luminous`),
    paintable and emissive flags and translation key, plus CTM family and connected-texture style
    for the paintable families.
  - **No actions and no events, deliberately.** Everything NeroDecor can change is a block in the
    world, and nothing about a decor block is worth a push notification. The module registers a
    snapshot provider only, so companion clients see it as read-only.
- New config key **`enableLinkModule`** (default `true`, server-authoritative): off = the module is
  never registered and a companion client reports NeroDecor as absent.
- Documented in the new [Link Module](wiki/Link-Module.md) wiki page, linked from the wiki index.
- **Item highlights**: every NeroDecor block is now in Neroland Core's `neroland:highlight/materials`
  item tag, so its inventory slot gets Core's materials border like other Nero building materials.

### Changed

- **NeroDecor now has its own creative tab.** Its blocks no longer appear in Core's "Neroland Decor"
  tab; they are listed in a dedicated NeroDecor tab in the same order.
- **`PRIVACY.md`** now also covers the link module and states plainly that NeroDecor stores **no
  player-attributable game data** — a block's paint colour is world state and records nobody — which
  is why the mod is not registered with Core's data-erasure hook.

### Fixed

- **Block and loot drops work as intended on Minecraft 26.3** (NeoForge, Fabric and Forge). Minecraft
  26.3 changed the loot-table file format and silently ignores the old one, so conditions and drop
  modifiers (explosion survival, door/slab block-state checks, drop counts, random chances) were skipped.
  The 26.3 builds now ship every loot table in the new format. 26.1.2 and 26.2 were not affected.

_Not included:_ Core's **display surface** API is deliberately not wired up yet. A display surface
needs somewhere to store what was pushed to it, and NeroDecor still ships no block entities —
holograms, signs, panels and racks arrive with those, and the surfaces come with them.

## [0.5.0-beta.1] - 2026-10-11

Data-only release. No block, item or config changes; existing worlds load unchanged. Still requires
Neroland Core 1.13.0 or later (no new Core APIs are used).

### Added

- **NeroQuests quest pack**: ships the chapter `nerodecor:architect` "Architect" — 11 player-scope
  quests that appear in the quest book when NeroQuests is installed and stay inert otherwise.
  NeroDecor gains **no dependency** on NeroQuests: the pack is JSON under
  `data/nerodecor/neroquests/` plus `chapter.`/`quest.` lang keys. Four tag quests (First Light,
  Hull Plating, Clean Lines, Through the Glass) craft over the `neroland:decor/{neon,panel,hull,glass}`
  item tags added in 0.4.1; the rest are named Luminous crafts (Starsteel Frame, Circuitry, Power
  Aesthetic, Into the Void, Xeno Garden), the twelve-colour neon collection (Full Spectrum) and the
  Master Architect capstone. Rewards are XP, credits and plain vanilla items only — no gates, hooks
  or code; nothing new is stored about a player by this mod.
- Wiki page `Architect-Quests.md` listing the chapter, and a Quests section in the README.

## [0.4.1-beta.1] - 2026-10-11

Data-only release. No block, item or config changes; existing worlds load unchanged.

### Added

- **Item tags mirroring the block tags**: `neroland:decor/glass`, `decor/hull`, `decor/luminous`,
  `decor/neon` and `decor/panel` now exist as item tags too (`"replace": false`, every entry
  `"required": false`), listing the same block items. Mods that key on item tags (pricing, filters,
  sorting) can now cover a whole family at once, including blocks added later. Painted variants share
  their block's item id, so they are covered by the same tag.

## [0.4.0-beta.1] - 2026-10-01

The **Luminous collection** — NeroDecor's signature set. See the wiki page
`wiki/Luminous-Collection.md`. No existing block id, tag or config key changes; existing worlds
load unchanged.

### Added

- **17 new blocks** (59 total, well inside the 200-block registry cap): Circuit Plating, Holo-Grid Floor,
  Starfield Panel, Data Stream Panel, Aurora Glass, Lumen Panel, Void Rift, Void Crystal Lattice,
  Capacitor Bank, Xenobloom, Ion Vent, Plasma Conduit, Starsteel Pillar and Fusion Lamp, plus slabs
  of Circuit Plating, Holo-Grid Floor and Lumen Panel. All model-only: no block entities, no ticking.
- **Glow at night** via a cutout emissive model overlay (`"light_emission": 15`) so only the lit
  details glow (traces, stars, plasma, fractures, spores), not the whole block.
- **Model-conditioned connected textures** for the six surface blocks: six connection booleans pick,
  per face, one of 16 texture variants with the bezel baked in on the unconnected edges, so walls,
  floors and ceilings read as one panel. Pillars link along their axis and lose their inner
  collars. Pure vanilla JSON on every loader, and no coplanar overlay quads (no z-fighting).
- **Fusion Lamp**: a redstone lamp with power-up / power-down tones and a quiet hum while lit.
- **Ambient effects** (`content/fx/AmbientFx`) from `animateTick`: star motes, void-rift portal
  specks, conduit sparks, crystal glints, rising spores, vent wisps, lamp motes.
- **Nine sound events** with 17 synthesised sounds (`tools/gen_sounds.py`, no samples): circuit
  chirps, void hum, plasma crackle, crystal chimes, lamp power on/off/hum, vent hiss, capacitor
  charge. Each sound has a shared cooldown so large builds stay quiet. Subtitles included.
- **Config** (client-local, default on): `ambientParticles`, `ambientSounds`.
- **Gallery**: `/nerodecor gallery` adds a Luminous row: 3×3 walls for the connected surfaces, linked
  pillar columns, a lit Fusion Lamp and plinths for the rest.
- Recipes for every new block (vanilla and Core ingredients, no gates) and stonecutter routes for
  the slabs and the Starsteel Pillar. New `neroland:decor/luminous` block tag.
- Tools: `tools/gen_luminous.py` (deterministic textures with `--check` and `--preview`) and
  `tools/gen_sounds.py` (needs ffmpeg with libvorbis; skips gracefully without it).

### Changed

- The paint tint source is now registered only for blocks with the `COLOR` property
  (`DecorBlocks.paintableBlocks()`); the Luminous blocks keep their fixed finishes.
- `./gradlew genAssets` now also runs `gen_luminous.py` and `gen_sounds.py`.
- Docs: new wiki page `Luminous-Collection.md`, a Luminous section in `MODELS.md`, and the README
  and wiki index updated to 0.4.0; both now link only within this repository.

## [0.3.0-beta.1] - 2026-09-24

EMI compatibility. No gameplay, id, tag or config change.

### Added

- **EMI support.** Every NeroDecor recipe uses a vanilla recipe type, which EMI shows on its own, so
  nothing needed a plugin. The build now compiles against the community EMI Unofficial Port (Unstable),
  the only EMI build for Minecraft 26.x, and dev clients load it with `-PwithEmi` (default runs stay
  JEI-only). EMI stays optional.

## [0.2.0-beta.1] - 2026-09-20

Minecraft **26.3** support. No gameplay, id, tag or config change.

### Added

- **Minecraft 26.3** as a new Stonecutter node on every loader — NeoForge `26.3.0.7-beta`,
  Forge `26.3-66.0.2` and Fabric (fabric-api `0.161.0+26.3`, NeoForm `26.3-1`) — built alongside
  26.1.2 and 26.2, so every release now ships **nine** loader × version jars.

### Changed

- VS Code run/debug configurations (`.vscode/launch.json`, `.vscode/tasks.json`) gain the three
  26.3 cells; the "Build all" task now builds all nine.
- CI (`multiloader.yml`, `publish.yml`) builds, attaches and publishes the 26.3 jars.
- Requires **Neroland Core 1.13.0** (was `1.9.0`) — the first Core release with a 26.3
  build. The loader range still derives from the pin (`[${nerolandcore_version},2.0)`).
- JEI pins moved to the newest published builds on each Minecraft version: `29.40.0.101` (26.1.2), `30.35.0.223` (26.2) and `31.3.0.18` (26.3). Compile-time API only — JEI remains a soft dependency and the shipped jar gains no hard requirement.

### 26.3 port notes

- Build: the shared `common/` Java source is now preprocessed by Stonecutter for every non-active node (`stonecutterProcessCommon`), so common code can carry `//? if >=26.3 {` blocks, and `common/src/main/resources-<mc>` overlay folders are merged over the shared resources for matching nodes (`mergeCommonResources`). The active node still compiles the raw `common/` folder.
- Build plugins aligned with Neroland Core: ModDevGradle `2.0.147` (the older 2.0.141 cannot set up NeoForge 26.3), ForgeGradle `7.0.40`, Stonecutter `0.9.8`.
- NeoForge metadata: the deprecated `logoFile` property is replaced by `iconFile` on 26.2+ (the logo is a square 256x256 PNG) while 26.1.2, whose FML only understands the old key, still gets `logoFile` — the key is chosen per cell when the manifest is expanded. This clears NeoForge 26.2+'s dev-only "uses the deprecated `logoFile` property" warning screen. The Forge manifest is unchanged: `logoFile` is still the only key Forge supports.

## [0.1.0-beta.1]

First content release. NeroDecor moves from a barebones multiloader skeleton to a working
decorative block set with in-house connected textures, paint recolouring, and the ecosystem's
standard Core integration, config, and telemetry. Targets **MC 26.1.2 and 26.2** on **NeoForge,
Forge, and Fabric** (the six cells), **Java 25**, built on **Neroland Core 1.9.0** (the only hard
dependency).

### Added

**Decorative block families (42 blocks)**

- **Hull / structural** — `nero_alloy`, `starsteel`, `void_crystal`, each as cube + slab + stairs +
  wall (12 blocks).
- **Industrial panel** — the same three materials as cube + slab + stairs (9 blocks).
- **Reinforced glass** — `plasma_glass`, `cyan`, `light_blue` tints, each as cube + pane + slab
  (9 blocks), non-occluding with connected-glass rendering.
- **Neon light strips** — 12 colours (red, orange, yellow, lime, green, cyan, light_blue, blue,
  purple, magenta, pink, white), fullbright (light level 15).

**Connected textures (CTM)**

- Loader-agnostic tile-selection core and SPI (`client/ctm`): neighbourhood/quadrant solver with
  `FULL`, `GLASS`, and `STRIP` styles. Two faces connect on the same family **and** the same painted
  colour.
- Per-loader render binding on NeoForge, Forge, and Fabric via the client render seam.
- Client-local `connectedTextures` kill-switch (falls back to flat tiles for resource-pack conflicts
  or performance).

**Paint recolouring**

- Paintable `COLOR` block property backed by a `nerodecor:color` data component, carried on placement
  via the `DecorBlockItem` bridge (`NATURAL` = untinted).
- Colour applied through the 26.x `BlockTintSource` seam (`DecorColorTintSource`), registered per
  loader over every decor block; cube models carry `tintindex 0`.

**Assets**

- Black-and-blue futuristic theme with emissive glow accents and subtle looping animations
  (`.mcmeta` frame strips), produced by the deterministic `tools/gen_textures.py` pipeline.
- Regenerated mod logo / mods-list icon (`nerodecor_logo.png`).
- Committed, generated resources (blockstates, models, `items/` client-item JSON, loot, recipes,
  tags, lang) emitted by `tools/gen_resources.py`; both harnesses run via `./gradlew genAssets`.
- Crafting recipes for every block plus stonecutting routes (slab ×2, stairs, wall) from their base
  material.

**Neroland Core integration**

- Depends on **Neroland Core 1.9.0** (required, loads before NeroDecor); external interop stays
  Core-tag-mediated and dormant until third-party mods port to 26.1+.
- Signature blocks contributed to Core's shared `NEROLAND_DECOR` creative tab; blocks carry the
  `neroland:decor/*` common tags.

**Config** (`nerodecor`, via Core's config manager)

- `connectedTextures` (client-local, default on) — CTM render kill-switch.
- `emissiveRendering` (client-local, default on) — fullbright neon/glow layers.
- `telemetryEnabled` (default on, disclosed) — opt-out anonymous crash reporting.

**Telemetry**

- Opt-out Sentry crash reporting (EU ingest), matching the rest of the ecosystem: NeroDecor-only
  event filter (`za.co.neroland.nerodecor`), per-session de-duplication, a 10-event/session cap, and
  full PII scrubbing — no IP, hostname, username, UUID, world data, or chat; OS-account names stripped
  from file paths. Reports the loader/dist/runtime/MC version, the two render toggles, and the
  loaded-mod list (public ids + versions only). New `IPlatformHelper.getLoadedModIds()` seam on all
  three loaders.

**Commands**

- `/nerodecor gallery` — places a showcase of every family, shape, and paint colour; `/nerodecor
  clear` removes it.

### Notes

- NeroDecor stores no player-attributable data; POPIA/GDPR erasure is not applicable beyond the
  opt-out telemetry above.
- Every block is obtainable with or without other Nero mods — Core gating changes recipes, never
  availability.
- All six cells build cleanly (0 errors, 0 warnings; `ecjCheck` clean). On-screen verification of
  paint tint and CTM binding is pending a developer client run.
