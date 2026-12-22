# Still Life patch scripts

**Players don't need these.** Lifeforged adapts the original Still Life 0.3 in memory. The scripts make the same changes to
your own copy of the jar and are the reference the Java version is checked against:

```
python3 make_ftf_edition.py path/to/still-life-0.3.jar
```

writes a `-ftf` jar next to it (Python 3.8 or newer). Still Life is All Rights Reserved: this folder contains none of its
files, and the resulting jar is only for you.

| File | What it does |
|---|---|
| `make_ftf_edition.py` | Everything: removes the Lithosphere terrain, then runs the three below. |
| `patch_sl.py` | Ground rules: rock, snow, salt lakes, aspen swamps, river beds. |
| `patch_terrain.py` | The terrain filter on trees and plants; removes the obsidian monoliths. Also works on add-ons: `python3 patch_terrain.py in.jar out.jar`. |
| `patch_tags.py` | Biome tags for the American biomes. |

What the changes are for: [How it works](../docs/how-it-works.md#adapting-still-life). Compare both versions with
`tools/CheckStillLifePatch.java`.
