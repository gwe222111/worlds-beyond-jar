# SRTG integration for 100 Worlds Beyond floors

## Why the stock Java wrapper is not used

SRTG 1.0.2's Java-side `TerrainWorld` keeps one static `current` world and one save-wide `terraintool/world.json`. Its cache key is based on seed and dimension height, not on the dimension key, and the settings argument is not part of that cache key. Its biome source also consults the global current world.

That wrapper is unsuitable for 100 dimensions with independent profiles. Worlds Beyond therefore uses SRTG's public native-handle API directly instead of routing the campaign dimensions through `TerrainWorld.current()`.

## Current implementation

- `FloorSrtgContext` opens one native SRTG handle for each floor, world seed and dimension height. Each floor seed is derived deterministically from the save seed.
- A floor's complete SRTG definition is saved independently at `<save>/worldsbeyond/terrain/floor_N.json`. Existing definitions are reused, so a later mod update does not silently rewrite a floor that has already generated.
- `FloorSrtgChunkGenerator` and `FloorSrtgBiomeSource` carry the same floor number and use the matching context for chunk terrain, 3D biomes, height queries, spawn position and structure marks.
- Native structure data is restored for block entities (including container/sign data) and safe non-hostile entities. Unsafe entity and block-entity types are rejected.
- `FloorSrtgFauna` reads each continent's native fauna table and supplies the corresponding animal spawn lists. Vanilla hostile mob spawning remains available.
- The generator runs registered third-party placed features in the lakes, local modifications, underground/surface structures, underground ores, underground decoration, fluid springs and vegetal decoration steps. Minecraft and SRTG namespaces are excluded, so SRTG's native terrain, vegetation and structures are not duplicated.
- Registered vanilla and modded structure sets are enabled through Minecraft's biome-compatible structure-state selection. Structure starts, references, pieces and map/locate searches use the normal structure APIs. The custom decoration pass places those starts in their generation step alongside the supported third-party ore features.
- Native contexts are cached while in use, with a hard limit of four open native handles. When the limit is exceeded, the least-recently-used context is evicted if it has no active native call. A handle may also be closed after five minutes without use. The saved JSON is reopened on the next visit. Active calls prevent eviction. Closing a context also drops its block-state, per-thread direct-buffer and fauna caches.
- Floor 1 has a checked-in dimension definition. The Gradle `generateFloorDimensions` task adds matching definitions for floors 2–100 during resource processing. Each generated definition contains its own floor id.

## Terrain parameters

SRTG's 1.20.1 overworld dimension type uses minimum Y -64 and height 1088. Worlds Beyond reuses that dimension type for its campaign floors. Region weights are selected by floor zone and receive deterministic per-floor variation. The seed and profile for the same floor remain stable in the same save.

## Verification status

GitHub Actions has successfully compiled and packaged:
- the isolated per-floor native generator and separate floor dimension definitions;
- idle-context cleanup and the per-floor save files;
- the SRTG fauna integration;
- third-party placed-feature processing in eight selected biome-decoration steps;
- biome-compatible vanilla and modded structure placement and structure references;
- the four-handle LRU limit, including deterministic regeneration after context eviction;
- an integration test that opens two or more floor contexts, alternates chunk generation, verifies separate saved profiles, evicts/reopens a floor, and checks that its block/biome data remains stable;
- a resource test that verifies all 100 dimension JSON definitions are packaged with matching floor IDs.

The CI suite verifies Java compilation, the real SRTG native API, per-floor profile persistence, deterministic chunk/biome results after switching and reopening contexts, generated dimension resources, resource processing and JAR packaging. It does **not** substitute for launching a full Minecraft server and generating a real play world. Runtime smoke testing is still required for datapack dimension loading, structure starts in-game, animal spawning, modded features with their owning mods installed, block-entity contents, and multiplayer travel.

## Known integration boundary

The custom generator intentionally omits vanilla vegetation and ordinary feature decoration because SRTG's own native chunks already include their own vegetation and surface features. It currently restores third-party placed features in selected decoration steps and registered modded/vanilla structure sets whose biome requirements match the floor's biomes. Placed features registered in RAW_GENERATION and TOP_LAYER_MODIFICATION are not run by the custom pass yet. Those two categories, modded carvers, and any mod feature that assumes a specific third-party chunk generator still need compatibility work and in-game validation before claiming full compatibility with every installed world-generation mod.
