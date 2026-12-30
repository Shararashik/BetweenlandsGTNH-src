# The Betweenlands 1.7.10 — WoD build

The Betweenlands 1.0.6-alpha (Minecraft 1.7.10, Forge 10.13.4.1614) rebuilt on the GTNH template (RetroFuturaGradle),
with content of The Betweenlands 3.9.6 (1.12.2) backported and fixes for modern Java (lwjgl3ify) and Angelica.
Made for the Winds of Divinity modpack. modid `thebetweenlands`; the backported content keeps its own modid
`wodblbackport` (same jar), so worlds made with the separate WoDBetweenlandsBackport submod keep their blocks and items.

<img src="images/logo.png" alt="Slop Port 1.7.10" width="400">

## Installing

Almost all original textures and sounds are left out of this repository and its jar. They are read from the two original jars by
Dep Ensurer, so **all of these are required to run the mod**:

| File | Where to put it | Needed on |
| --- | --- | --- |
| `thebetweenlands-<version>.jar` (this mod) | `mods/` | client and server |
| [Dep Ensurer](https://github.com/AngelicIndustries/DepEnsurer) 0.0.1 or newer | `mods/` | client and server |
| [`TheBetweenlands-1.0.6-alpha-universal.jar`](https://www.curseforge.com/minecraft/mc-mods/angry-pixel-the-betweenlands-mod/files/2317389) (original, 1.7.10) | `depensurer/jars/` | client |
| [`TheBetweenlands-3.9.6-universal.jar`](https://www.curseforge.com/minecraft/mc-mods/angry-pixel-the-betweenlands-mod/files/4479688) (original, 1.12.2) | `depensurer/jars/` | client |

`depensurer/jars/` is in the game folder, next to `mods/`; create it if it is not there. Use exactly these two versions.
The original jars are only read for their textures and sounds, they are not loaded as mods.

Do not install `WoDBetweenlandsBackport-*.jar`: this mod replaces it.

## What is different from the original 1.0.6-alpha

Short version: content of The Betweenlands 3.9.6 (1.12.2) backported, the ASM coremod replaced by mixins, fixes for
cascading world generation, modern Java and Angelica. The full list is below; version history and technical notes are in
`WOD-NOTES.md`. Backport settings: `config/thebetweenlands/wodblbackport.cfg`.

### Mobs (from 3.9.6)

- Emberling Shaman: fire jet, ember vortex, glow; drops Undying Embers (furnace fuel).
- Wild Emberling: fire breath, swims; tamed with an Undying Ember into a pet that sits, sleeps, follows, fights and is
  healed with octine.
- Boulder Sprite: rolls, hides in cave walls, stalactites on its back.
- Root Sprite: follows sporelings; drops Root Pods (grow into small giant-root clusters).
- Bubbler Crab: melee and bubble attack; the bubble traps, lifts and pops.
- Anadia: fish with random head, body and tail, size and colour by biome.
- Olm: lays eggs when fed with snot. Cave Fish: schools with glowing leaders.
- Freshwater Urchin: grows and shoots spikes.
- Rock Snot: grabs creatures with tendrils and digests them; a placed one (from a Snot Pod) eats mobs and makes pearls.
- Jellyfish and Cave Jellyfish: sting and shock.
- Greebling: sits on ledges with lute or cup, plays music, vanishes when approached.
- Greebling Coracle: boat that flees players; can be searched for loot, then sinks.
- Shambler: tongue that catches and pulls in prey.
- Stalker: climbs walls and ceilings, hides from view, breaks light sources, drops from the ceiling, screams for help.
- Swarm: climbs walls, covers the player (insects on screen, damage), splits and merges.
- Smol Sludge: hides in the ground and jumps out.
- Chiromaw Greebling Rider: slingshot, Volarpad floater on death.
- Chiromaw Matriarch: nests on Raised Isles, grabs and carries, barb volleys, droppings.
- Chiromaw hatchlings: hatch from eggs on octine blocks, are fed and grow into tame chiromaws (sit on the head, double
  jump); lightning variant.
- Spirit Tree faces (boss): large face with spit, bite, breath, spike waves and root grabbers; small faces; tame face on a
  small spirit tree.
- Sludge Worm Dungeon mobs: Moving Spawner Hole, Sludge Worm, Tiny Sludge Worm and egg sacs, Wall Lamprey, Sludge Wall
  Jet turret, Wall Living Root, Splodeshroom, Crypt Crawler (three kinds, weapons and shields), Ash Sprite,
  Barrishee (boss), Large Sludge Worm, Sludge Menace (boss).
- "Them": figures from a simulacrum that walk up to the player and dissolve, with a screen distortion.

### World generation

- Raised Isles biome with floating islands and their giant roots.
- Swamplands Clearing and Sludge Plains Clearing sub-biomes.
- Giant roots (Coarse Islands), Coarse Swamp Dirt patches (Swamplands).
- Trees: Nibbletwig (Swamplands), Hearthgrove (Patchy Islands), rotten weedwood tree and dead trunk, Spirit Tree with
  wisp circles (Swamplands Clearing).
- Barnacles (Deep Waters), pebble piles, cave decoration (lyestone, cave moss and lichen, cave pebbles).
- Sunken idol heads, underwater ruins, underground ruins.
- Simulacra (deep, lake cavern, rootman).
- Loot urns in the mud ruins of the Sludge Plains.
- Chiromaw Matriarch nests.
- Sludge Worm Dungeon (Sludge Plains Clearing): light tower with the beam puzzle, 7-level maze, crypt, walkways, pit
  chambers, Decay Pit with the Sludge Menace; spike traps, rune doors, falling roofs, moving walls, crawler pits.
- Menhirs (waystones).
- Infested weedwood bushes.
- Extra Wight Fortress attempts in the Marsh, and a minimum distance between fortresses (`Wight Fortress Min Distance`, 384 blocks, 0 = none).
- Blood Sky crawler pits and Heavy Rain worm pits.

### Blocks and items

- Wood sets (planks, stairs, slabs, fence, gate, door, trapdoor) for Nibbletwig, Hearthgrove, rotten wood and giant root;
  treated variants (fish oil) of these and of weedwood and rubber wood.
- Stone: stairs, slabs and walls of betweenstone, cragrock, pitstone and polished limestone; scabyst blocks, bricks,
  carved variants, door and trapdoor; pitstone-scabyst patterns; mud brick shingles; rubber block; sulfur block; cragrock
  brick and tile variants.
- Mud dungeon blocks: carved and decaying mud bricks, pillars, tiles, carved rotten bark, compacted mud, collapsing blocks,
  mirages, wall candles, candle pots, support beams, brazier, alcoves, loot pots, climbable bricks, edge plants,
  cryptweed, string roots, pale grass, rotbulb, puffshroom.
- Shields for Battlegear 2 or Backhand: weedwood, living weedwood, bone, lurker skin (raft), dentrothyst, syrmorite (charge), octine
  (sets on fire), valonite (reflects).
- Food: barnacle, anadia, olm eggs and olmlet, mire snail eggs, mire scramble, weeping blue petal salad, sushi, spirit
  fruit, Pearled Pear, nibblesticks, puffshroom tendrils.
- Materials: pebbles, octine and syrmorite nuggets, urchin spikes, snot, pearls and pearl block, chiromaw barbs,
  sap spit, cremains, silk thread, silk grubs and cocoons, snot pods, glowing goop, anadia remains,
  fish oil bucket, lurker skin patches, sludge worm egg sacs, captured dragonflies and chiromaws, shambler tongue,
  dungeon herbs (ground and whole, with aspects), 16 dyes.
- Tools and weapons: simple slingshot, Chirobarb Erupter, Predator Bow, ancient battle axe, Bone Wayfinder, rune door key.
- Masks: spirit tree face masks (worn, hung on walls), silk mask (filters gas).
- Ring of Mire Walking (Betweenlands ring slot).
- Utility: moth house (silk from silk grubs), barrels, censer, offering table, wind chime, amate paper lanterns and panes,
  silt glass lantern, lattices, item frames in 16 colours.
- Decoration: filtered silt and filtered silt glass (plain and 16 colours, panes), reed mats, samite and canvas panels,
  stained shingles.
- Draeton airship with balloon, burner (sulfur fuel), leaks and patches, pullers (chiromaw, firefly, dragonfly) and
  upgrades (anchor, furnace, crafting table, pouch).
- Music disc Deep Water Theme.

### Events and environment

- Thunderstorm event during Heavy Rain, with lightning drawn to flyers and attracting simulacra.
- Heavy Rain: 1.12 rain rendering and sounds, splashes and ripples, faster decay outside.
- Blood Sky: 1.12 spawn entries, sporelings carrying splodeshrooms.
- Simulacrum effects: random, imitation, weakness, resurrection, sanctuary, fertility, wisp, wisdom, blessing, "Them",
  attraction.
- 1.12 ambience and music tracks; boss music for Barrishee, Sludge Menace and the Spirit Tree.

### Changes to original behaviour

- Mob spawner of the Betweenlands covers the whole area around the player (not two strips).
- Foreign mod spawns removed from Betweenlands biome lists.
- Fewer swamp plants, pitcher plants and mushrooms in Swamplands.
- Druid circles placed on a grid with a minimum distance; cragrock towers with a minimum distance.
- All ores are opaque cubes.
- Fireflies give less light under a shaderpack; glowing mob textures fixed for shaderpacks.
- Food of the backport does not rot in the Betweenlands.

### Technical

- Original textures and sounds are taken from the original jars by Dep Ensurer (`META-INF/depensurer.json`); the jar holds
  the ones made or changed for this build and a few copies that cannot be mapped.
- ASM coremod replaced by early mixins (UniMixins / GTNH mixin loader).
- Cascading world generation reduced: decorators and ores centred (+8), orphan chunks unloaded, ore veins skip unloaded
  chunks.
- World data file name without a colon (saves on Windows with threaded world data saving).
- Thread-safe plant and swamp water rendering for Angelica; shaderpack compatibility of the sky renderer and
  post-processing.
- Java 12+ compatible reflection (mixin accessors instead of changing `final` fields).
- Camera and water fixes for AquaAcrobatics and WitcheryExtras.

## Requirements

- Minecraft 1.7.10, Forge 10.13.4.1614, UniMixins (or another GTNH mixin loader).
- Dep Ensurer 0.0.1 or newer and, on the client, the two original Betweenlands jars (see Installing).
- Optional: NotEnoughItems (recipe pages for the mortar, purifier, animator, dark druid altar, compost bin and the special crafting recipes), Battlegear 2 (or its fork for Backhand) or Backhand (shields; with Backhand they are raised with the use key, in either hand), Waila (moth house info), Thaumcraft (warp from "Them"), More Fun Quicksand Mod
  (Mire Walking Ring on its blocks), Angelica (background block rendering), AquaAcrobatics / WitcheryExtras (camera fixes).

## Building

```
sh build.sh                      # VERSION=1.25-wod by default, JAVA_HOME defaults to C:/Program Files/Java/jdk-21
VERSION=1.26-wod sh build.sh
```

Needs JDK 21. The result is `build/libs/thebetweenlands-<version>.jar`. Versions are `<N>-wod`; `1.23-wod` follows `1.0.6-alpha-wod.22`.

`dependencies.gradle` takes the optional mods (Battlegear 2, Waila, More Fun Quicksand Mod, Angelica) compile-only from
`../../.minecraft/mods`, i.e. it expects this folder to sit two levels inside the Prism Launcher instance of the pack. Backhand and NotEnoughItems come from the GTNH maven. To build
elsewhere, point `modsDir` in `dependencies.gradle` to a folder with those jars.

## Credits and license

The Betweenlands is made by Angry Pixel (github.com/Angry-Pixel/The-Betweenlands); its code and assets belong to them.
The `1.7.10` branch of their repository carries no license file, so no redistribution rights are granted by it.
The build setup comes from the GTNH ExampleMod template (GTNewHorizons).
