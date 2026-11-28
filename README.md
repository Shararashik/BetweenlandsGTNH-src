# The Betweenlands 1.7.10 — WoD build

The Betweenlands 1.0.6-alpha (Minecraft 1.7.10, Forge 10.13.4.1614) rebuilt on the GTNH template (RetroFuturaGradle),
with content of The Betweenlands 3.9.6 (1.12.2) backported and fixes for modern Java (lwjgl3ify) and Angelica.
Made for the Winds of Divinity modpack. modid `thebetweenlands`; the backported content keeps its own modid
`wodblbackport` (same jar), so worlds made with the separate WoDBetweenlandsBackport submod keep their blocks and items.

**Do not install together with** the original `TheBetweenlands-1.0.6-alpha-universal.jar` or `WoDBetweenlandsBackport-*.jar`:
this jar replaces both.

## What is different from the original 1.0.6-alpha

- Backported 1.12 content: mobs, plants, trees, Raised Isles, clearings with the Spirit Tree and the Sludge Worm Dungeon,
  shields for Battlegear 2, Draeton, simulacra, Blood Sky and Heavy Rain additions, thunderstorm, music, ambience and more.
- The ASM coremod of the original is replaced by early mixins (UniMixins / GTNH mixin loader).
- Fixes: chunk loading from block ticks and world generation (cascading generation), orphaned chunks in the
  Betweenlands are unloaded, spawning area of the Betweenlands spawner, world data file name on Windows, several renderers
  for Angelica (thread-safe plant and water rendering, shaderpack compatibility), Java 12+ reflection.
- Version history and technical notes: `WOD-NOTES.md`.

## Requirements

- Minecraft 1.7.10, Forge 10.13.4.1614, UniMixins (or another GTNH mixin loader).
- Optional: Battlegear 2 (shields), Waila (moth house info), Thaumcraft (warp from "Them"), More Fun Quicksand Mod
  (Mire Walking Ring on its blocks), Angelica (background block rendering), AquaAcrobatics / WitcheryExtras (camera fixes).

## Building

```
sh build.sh                      # VERSION=1.0.6-alpha-wod.16 by default, JAVA_HOME defaults to C:/Program Files/Java/jdk-21
VERSION=1.0.6-alpha-wod.17 sh build.sh
```

Needs JDK 21. The result is `build/libs/thebetweenlands-<version>.jar`, also copied to `build/libs/thebetweenlands-1.7-wod.jar`.

`dependencies.gradle` takes the optional mods (Battlegear 2, Waila, More Fun Quicksand Mod, Angelica) compile-only from
`../.minecraft/mods`, i.e. it expects this folder to sit inside the Prism Launcher instance of the pack. To build
elsewhere, point `modsDir` in `dependencies.gradle` to a folder with those jars.

## Credits and license

The Betweenlands is made by Angry Pixel (github.com/Angry-Pixel/The-Betweenlands); its code and assets belong to them.
The `1.7.10` branch of their repository carries no license file, so no redistribution rights are granted by it.
Check the terms of The Betweenlands before making this repository or its jars public.
The build setup comes from the GTNH ExampleMod template (GTNewHorizons).
