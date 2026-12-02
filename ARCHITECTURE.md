# Architecture

Game Drops Backport brings Minecraft's 26.x game drops (26.1 to 26.4) to 1.12.2. The plan is in
[docs/PLAN.md](docs/PLAN.md) and [docs/PLAN_26_4.md](docs/PLAN_26_4.md); this file only says where things are.

Code: `src/main/java/com/exiledradio/gamedropsbackport/`. Entry points: `GameDropsBackport` (the `@Mod` class) and
`ModConfig` (`config/gamedropsbackport.cfg`).

## Layout

| Class | Path | Notes |
| --- | --- | --- |
| `ModConfig` | `ModConfig.java` | One category per stream, each with an `enabled` switch. |
| `Content` | `poplar/Content.java` | Not at the root: it lives in `poplar/`. `iceblocks`, `icecaves` and `sulfur` register through their own `Reg` instead. |
| `ClientSetup` | none | No central client class. Each stream has its own (`babies/client/BabiesClient`, `poplar/client/PoplarClient`, `camps/CampsClient`, `sulfur/client/SulfurClient`, ...); `PoplarClient` registers `Content.itemModels()`. `GameDropsBackport` reaches the few it calls directly by name. |
| `Owners` | `poplar/Owners.java` | Not at the root: it lives in `poplar/`. |
| `NetworkHandler` | `network/NetworkHandler.java` | The one channel; each stream owns a block of five packet ids. |
| `LookAndFeel` | `lookfeel/LookAndFeel.java` | Client side in `lookfeel/client`. |

Other top-level classes:
- `PatchCheck`: with `-Dgamedropsbackport.loadPatched=true`, loads every patched class on a started server and logs
  `PATCHCHECK ok` or `PATCHCHECK FAIL` (used by `tools/release/boot-server.sh`).
- `GameDropsBackport.BIOME_WEIGHTS`: registers this mod's biomes with Backport Core's one `biomes.weights` list and reads
  them (Core 1.6.0 `worldgen.BiomeWeights`, set on Core's Biome Weights page).

## Features

| Package | What it is | Vanilla version |
| --- | --- | --- |
| `asm` | The coremod: loading plugin, transformers, helpers | - |
| `babies` | Golden dandelion, new baby models, age lock, sound variants, note block trumpet | 26.1 |
| `sulfur` | Sulfur and cinnabar blocks, potent sulfur, sulfur spikes, the sulfur disc | 26.2 |
| `sulfurcube` | The sulfur cube and its archetypes (the `cold` one is 26.4) | 26.2 |
| `sulfurcaves` | Sulfur caves biome and springs | 26.2 |
| `music` | 26.2's game music tracks, as a built-in sounds pack (`music/client/GameMusicPack`) | 26.2 |
| `poplar` | Poplar wood set (`poplar/wood`), boats (`poplar/boat`), the dappled forest, leaf litter, shelf mushrooms | 26.3 |
| `softblocks` | Wool and concrete shapes, cushions, straw beds | 26.3 |
| `camps` | Abandoned camps and explorer maps | 26.3 |
| `icecaves` | Ice caves biome, icicles, ice crystals, brittle ice | 26.4 |
| `frostbite` | The frostbite, ice balls, the Freezing effect | 26.4 |
| `iceblocks` | Packed ice bricks, snow bricks, the calcite set, chiseled soulshale | 26.4 |
| `jukebox` | Jukebox playlists and the disc Flurry | 26.4 |
| `changes` | Changes to existing things: commands, game rules, mobs, blocks (`DeepFreezeChanges` for 26.4) | 26.1-26.4 |
| `lookfeel` | Menus, panoramas, world options screen, vanilla text | - |
| `network` | The network channel | - |

26.4 follows Pre-Release 2 until the release ships ([docs/PLAN_26_4.md](docs/PLAN_26_4.md)).

## What comes from Backport Core

From the imports and fully qualified calls under `src/main/java`:
- structures: `structure.*` (jigsaw pieces, pools, templates, palettes, scattered structures, terrain adaptation) for
  the camps;
- worldgen and terrain: `worldgen.*` (deferred placement, flat worlds, underground biomes), `terrain.*` (modern
  generation, terrain and world heights), `locate.*` (biome and structure locate, structure claims);
- game events: `gameevent.*` (emit, contexts, dampener tags);
- waterlogging: `waterlog.*`;
- look system: `presentation.*` (contributions, look areas, vanilla revisions, `presentation.client.GameMusic`,
  `presentation.client.MenuBackground`), `gamerules.client.GameRulesScreen`;
- settings screen: `settings.*`;
- ownership: `ownership.BlockOwnership`, `ownership.ItemOwnership`;
- creative tabs: `creative.CreativePlacement`;
- trades: `trade.TradeRegistry`;
- boats: `boat.*` (`Boats`, `ItemWoodBoat`, `BoatWood`);
- smaller pieces: `speleothem.*`, `freeze.FreezeTicks`, `mechanics.AgeLockable`, `map.MapIcons`, `copper.Oxidation`,
  `block.ModernWall`, `advancement.MonsterHunter`, `water.WaterColors`, `compat.DynamicTrees`.

Details: [Core's API](https://github.com/ExiledRadio/BackportCore/blob/main/docs/API.md).

## Moving into Core 1.6.0

- Q1, mob-model and animation library (still testing, branch `claude/q1-model-lib`): from `babies/client/model`,
  `ModelPart`, `Cube`, `CubeDeformation`, `CubeListBuilder`, `MeshDefinition`, `PartDefinition`, `PartPose`,
  `LayerDefinition`, `BabyModel` and `HeadedModel` move to Core `client.model`; `AnimationChannel`,
  `AnimationDefinition`, `AnimationState`, `Keyframe`, `KeyframeAnimations` and `KeyframeAnimation` (used by the
  rabbits) move to Core `client.anim`. The per-mob models and `babies/client/BabyRenderers` stay.
- Q2, coremod helpers (merged into Core `release-1128`; this repo's `claude/q2-asm-helpers` not merged yet):
  `asm/Asm` is deleted, the transformers use Core `asm.AsmUtil`; `PatchCheck` calls Core
  `util.PatchCheck.verifyPatchedClasses`.
- Q3, helpers (merged into Core `release-1128`; this repo's `claude/q3-helpers` not merged yet): the poplar wood set
  (`poplar/wood/WoodSet`, `WoodBlocks`, `WoodKind`, `WoodSign`, `VanillaWoodRecipes`, `poplar/wood/client/WoodSignRenderer`)
  becomes a Core `wood.WoodSet` call; `poplar/boat/BoatWood` gives way to Core `boat.BoatItems`; `BiomeWeights`
  becomes Core `worldgen.BiomeWeights`.

## Coremod

Loading plugin `asm/GameDropsCore` (named in the jar manifest, and with `fml.coreMods.load` in dev runs). Transformers
in `asm/`: `ChangesTransformer`, `LootOriginTransformer`, `DeepFreezeTransformer`, plus the `Asm` helpers. Every
patch is in [docs/PATCHES.md](docs/PATCHES.md).

## Self-tests

Tests live in `src/selftest/java/com/exiledradio/gamedropsbackport/selftest/` (plus
`src/selftest/java/.../sulfurcaves/SulfurCavesSelfTest`). `build.gradle` adds that source directory only when
`-Pselftest` has a value, and passes the value to the run as `gamedropsbackport.selftest`; it is a comma-separated list
of test names.

```
./gradlew runServer -Pselftest=all            # every server test except jigsawdump
./gradlew runServer -Pselftest=poplar,camps   # named tests
./gradlew runServer -Pselftest=jigsawdump     # only by name: builds structures far out, large files
./gradlew runClient -Pselftest=client         # the client suite (ClientSelfTest), unattended
```

Test names: `scaffold`, `sulfur`, `softblocks`, `babies`, `poplar`, `camps`, `jigsawdump`, `sulfurcube`, `changes`,
`sulfurcaves`, `lookfeel`, `waterlog`, `iceblocks`, `icecaves`, `frostbite`, `coldcube`, `jukebox`, `changes264`.
Results go to the run directory: `selftest-report.txt`, `selftest-states.txt`, `selftest-items.txt`.

A test run puts the tests in the jar. Build the release jar after the last test run.

Suites (each deletes the world, runs the whole self-test on a fresh dev server, the asset and language checks, then
the release build; started with `cmd //c "start /affinity FFFF0000 /b /wait bash tools/<suite>.sh"`):
- `tools/changes_suite.sh`: the changes stream; log in `build/changes-suite.log`.
- `tools/lookfeel_suite.sh`: stream 8, look and feel; `build/lookfeel-suite.log`.
- `tools/poplar_suite.sh`: stream 5, poplar; `build/poplar-suite.log`.
- `tools/release_suite.sh`: the release run; `FAMILY=1` adds the other backports' dev jars, `NOBUILD=1` skips the
  release build; `build/release-suite.log`.

## tools/

| Folder / script | What it does |
| --- | --- |
| `babies/`, `sulfur/`, `sulfurcube/`, `sulfurcaves/`, `poplar/`, `softblocks/`, `camps/`, `icecaves/`, `frostbite/`, `iceblocks/`, `jukebox/`, `lookfeel/` | `generate.py`: asset and model generators for each feature |
| `changes264/` | 26.4's ice sound sets and ambient sound |
| `lookfeel264/` | 26.4's Deep Freeze title panorama |
| `babies/models.py` | Baby model textures from 26.3 for `BabyRenderers` |
| `poplar/sprouts.py` | Shelf mushroom sprout models and blockstate, with a 1:1 texture check |
| `lookfeel/high_contrast.py` | The parts of 26.3's High Contrast pack Core uses |
| `camps/oracle/` | Vanilla 26.3 oracle: runs a vanilla server and records every abandoned camp, for `-Pselftest=camps` to compare |
| `lang/` | `build_langs.py` writes and checks the 18 languages; `vanilla_text.py` writes the vanilla-text files |
| `release/boot-server.sh` | Boots release jars on a plain dedicated Forge server and checks it starts (`PatchCheck`) |
| `assets.py` | Shared helpers for the generators: textures, sounds and names from modern Minecraft jars |
| `check_assets.py` | Checks every block state and item has a model, texture and name, without a client |
| `png_rgba.py` | Rewrites keyed-transparency PNGs as RGBA so 1.12.2 reads them |
| `*_suite.sh` | Test suites (see Self-tests) |

## docs/

Plain Markdown: hand-written plans, API notes, patch notes and checklists, read on GitHub and in the editor and diffed
with the code. Nothing is generated.

- [PLAN.md](docs/PLAN.md): the plan for 26.1-26.3, streams, owners, decisions.
- [PLAN_26_4.md](docs/PLAN_26_4.md): the 26.4 (Deep Freeze) plan, as built.
- [26.4/](docs/26.4/): exact 26.4 numbers: [blocks and changes](docs/26.4/blocks-and-changes.md),
  [ice caves](docs/26.4/ice-caves.md), [frostbite and Freezing](docs/26.4/frostbite-and-freezing.md),
  [Pre-Release 2](docs/26.4/pre-release-2.md).
- [streams/](docs/streams/): per-stream notes: [changes](docs/streams/changes.md),
  [lookfeel](docs/streams/lookfeel.md), [poplar](docs/streams/poplar.md),
  [sulfurcaves](docs/streams/sulfurcaves.md).
- [PATCHES.md](docs/PATCHES.md): every bytecode patch.
- [CORE_REQUESTS.md](docs/CORE_REQUESTS.md): what this mod asked Backport Core for.
- [curseforge/](docs/curseforge/): [CHANGELOG.md](docs/curseforge/CHANGELOG.md),
  [DESCRIPTION.md](docs/curseforge/DESCRIPTION.md), [SCREENSHOTS.md](docs/curseforge/SCREENSHOTS.md), the gallery
  and icons.
