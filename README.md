# Lifeforged

Lifeforged (formerly *Still Life x FreeTerraForged Bridge*) puts the biomes of
[Still Life](https://modrinth.com/datapack/still-life) on the terrain of
[FreeTerraForged](https://modrinth.com/mod/freeterraforged) (FTF), for Minecraft 1.21.1 on NeoForge. Still Life was made
for another terrain mod, Lithosphere; on FreeTerraForged alone it puts beaches inland and deserts on peaks. Lifeforged
places every biome where it belongs and makes the ground, rock, snow and plants follow the shape of the land.

**Read the [guide](docs/guide.md)**: install, settings, existing worlds and common problems.

> [!WARNING]
> **This project is AI-generated.** The code, scripts and documents were written by Claude (an AI made by Anthropic),
> directed and tested in game by one person, starting from version 3.0.1 of the bridge by Sondre. It changes world
> generation: **back up your worlds** and report problems with your `logs/latest.log`.

> [!IMPORTANT]
> **Still Life is not in this repository** (All Rights Reserved), and Jayzet, its author, is not involved in Lifeforged.
> Download the original Still Life 0.3 from Modrinth; Lifeforged adapts it in memory when a world loads and never changes
> the file. Please report problems here, not to Jayzet.

## What you get

- **Biomes and climate**: every Still Life biome where it belongs, a climate with one warm equator, one biome set per
  landmass; optionally VanillaBackport's Pale Garden, Dappled Forest and Sulfur Caves (off by default).
- **Mountains and snow**: a snow line that follows the climate, Still Life's mountain biomes under it, and snow where
  weather would put it.
- **Ground and rock**: scree below cliffs, each mountain region with its own rock, tilted and folded rock layers through
  the whole land.
- **Plants**: a ragged treeline with small trees and alpine plants above it, forest clearings.
- **Water and wetlands**: rocky shores, low beaches, swamps and salt lakes with water at any height, no coastal cliff on
  UPLIFT presets.
- **Settings saved per world**, so new chunks always match old ones.
- **Terrain data for datapacks**: the filter and surface condition `stilllife_ftf_bridge:terrain`.

## Requirements

| Mod | Needed? | Version |
|---|---|---|
| Minecraft | required | 1.21.1 |
| NeoForge | required | 21.1 (tested 21.1.265) |
| Java | required | 21 or newer |
| FreeTerraForged | required | 1.0.0054 or newer |
| Still Life | required | the original 0.3 mod jar from Modrinth (`still-life-0.3.jar`) |
| VanillaBackport | required | 1.2.2 or newer (tested 1.2.2) |
| Platform | required (by VanillaBackport) | tested 1.4.2 |
| Lifeforged | required | 6.0.0 (`stilllife_ftf_bridge-6.0.0-neoforge.jar`) |
| Nature's Spirit | optional | tested 2.3.2 |
| Still Life Naturalized | optional (needs Nature's Spirit) | FTF build 1.3.2-ftf (ready-made, no patching) |
| Create | optional | tested 6.0.10 |

The 6.0 Fabric jar has only been tested on a dedicated server (Fabric Loader 0.20.1, Fabric API 0.116.18), not played on
a client. It needs Fabric API. Still Life Naturalized's FTF build is NeoForge only.

Not together with Lithosphere or MoreDensityFunctions (Modrinth lists both as needed by Still Life; with Lifeforged they are not). Exactly what changes with Nature's Spirit, Still Life
Naturalized, Create and other mods: [guide, section 6](docs/guide.md#6-compatibility-with-other-mods).

## Install

1. Download the mod jar of [Still Life 0.3](https://modrinth.com/datapack/still-life/version/0.3+mod). Modrinth lists it for
   Minecraft 1.21.5-1.21.8; that is the right file, Lifeforged converts it for 1.21.1.
   Still Life Naturalized: use its FTF build 1.3.2-ftf as it is.
2. Put FreeTerraForged, VanillaBackport, Platform, Still Life and
   `stilllife_ftf_bridge-6.0.0-neoforge.jar` in `mods/` (on a server, the server's `mods/`).
3. Start the game once: `config/stilllife_ftf_bridge.properties` is written, with every setting explained.
4. Create a **new world** with the FreeTerraForged world type. For a dedicated server, create it in single player and
   copy it over ([why](docs/guide.md#mountains-are-cut-off-flat-at-y-511)).

## Documents

- [`docs/guide.md`](docs/guide.md): the guide for players and server owners.
- [`docs/bridge.md`](docs/bridge.md): what every feature changes, why, and how it was checked.
- [`docs/still-life-ftf-edition.md`](docs/still-life-ftf-edition.md): what the Still Life patch changes.
- [`docs/ftf-terrain-notes.md`](docs/ftf-terrain-notes.md): what testing showed about FreeTerraForged's terrain.
- [`CHANGELOG.md`](CHANGELOG.md): every version.

## Building from source

Needs a JDK 21 or newer. Copy FreeTerraForged's jars into `libs/` as described in [`libs/README.md`](libs/README.md),
then run `./gradlew build` (or, offline once the dependencies are cached,
`./gradlew --offline -Pftf_fabric_jar=freeterraforged.jar :neoforge:build`). Jars land in `neoforge/build/libs/` and
`fabric/build/libs/`; all code is in `common/`. Earlier releases were built with
[`tools/build-javac.sh`](tools/build-javac.sh) (plain `javac`, see `libs/README.md`).

## Credits and licence

- **Still Life** by Jayzet (All Rights Reserved; not included). **FreeTerraForged** by the FreeTerraForged team.
  **Lithosphere**, whose climate layout Still Life follows. **VanillaBackport**.
- Bridge 3.0.1 by Sondre; later versions, the patch scripts and these documents written by Claude (Anthropic) for and
  with the repository owner, who directed and tested them in game.
- The code in this repository is MIT licensed (see [`LICENSE`](LICENSE)).
