# Lifeforged

Lifeforged puts the biomes of [Still Life](https://modrinth.com/datapack/still-life) on the terrain of
[FreeTerraForged](https://modrinth.com/mod/freeterraforged), for Minecraft 1.21.1 on NeoForge and Fabric. Every biome goes
where it belongs, and the ground, rock, snow, water and plants follow the shape of the land.

![Snowy mountains behind a flowering meadow, in game](docs/images/mountains.jpg)
*In game, with shaders.*

- **Climate**: one warm equator, colder to the north and south, and one set of biomes per landmass.
- **Mountains**: a snow line that follows the climate, and snow that lies in gullies and shade, not on cliffs.
- **Rock**: scree below cliffs, each region with its own tilted and folded rock, terracotta in painted deserts.
- **Water**: marshes along rivers and deltas, pools, salt lakes, rocky shores and low beaches.
- **Plants**: a ragged treeline with alpine plants above it, and clearings in forests.

## Install

| You need | Version |
|---|---|
| Minecraft, Java | 1.21.1, Java 21 |
| NeoForge, or Fabric with Fabric API | NeoForge 21.1; Fabric Loader 0.15 or newer |
| FreeTerraForged | **1.0.0054 or newer**, from [its GitHub releases](https://github.com/ETcodehome/FreeTerraForged/releases) (Modrinth only has the older 1.0.0) |
| Still Life | the mod jar of [version 0.3](https://modrinth.com/datapack/still-life/version/0.3+mod) |
| VanillaBackport, Platform | 1.2.2 or newer; any version that works with it |

1. Download Lifeforged for your loader from [Releases](../../releases). Put it and all of the above in `mods` (on a
   server, the server's `mods`).
2. Use Still Life exactly as you download it. Modrinth lists it for Minecraft 1.21.5-1.21.8; that is right, Lifeforged
   adapts it in memory and never changes the file.
3. Do **not** install Lithosphere or MoreDensityFunctions, even if a launcher offers them with Still Life.
4. Create a **new world** with the FreeTerraForged world type.

> [!IMPORTANT]
> **Dedicated server? Create the world in single player first, then copy it to the server.** A world the server creates
> itself can have every mountain cut off flat at Y 511, and that cannot be repaired
> ([why](docs/guide.md#mountains-are-cut-off-flat)).

Optional: Nature's Spirit, Create and Still Life Naturalized ([what they add](docs/guide.md#other-mods)).

> [!WARNING]
> Lifeforged changes world generation: **back up your worlds**. 6.1.3 has been tested on servers with both loaders, 6.1.1
> also briefly in the game on Fabric.

![Patchy snow above green slopes, in game](docs/images/snow-line-in-game.jpg)
*Snow lies in the gullies; steep rock stays bare.*

## More

- [Guide](docs/guide.md): settings, existing worlds, other mods, problems.
- [How it works](docs/how-it-works.md): every system, for the curious and for developers.
- [Terrain data for datapacks](docs/datapacks.md).
- [Changelog](CHANGELOG.md).

**Build it yourself:** put FreeTerraForged's jars in `libs/` ([details](libs/README.md)) and run `./gradlew build` with a JDK 21.
The jars land in `neoforge/build/libs/` and `fabric/build/libs/`.

## Credits

**Still Life** by Jayzet, who is not involved in Lifeforged: please report problems here, not there. It is All Rights
Reserved and not included. **FreeTerraForged** by the FreeTerraForged team. **Lithosphere**, whose climate layout Still Life
follows. **VanillaBackport**.

Lifeforged began as Sondre's *Still Life x FreeTerraForged Bridge* 3.0.1. It is made with help from Claude Code. The code and
documents here are under the [MIT licence](LICENSE), which does not cover Still Life.
