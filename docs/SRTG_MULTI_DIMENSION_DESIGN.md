# SRTG multi-dimension integration notes

## Verified behavior in SRTG 1.0.2 (Forge 1.20.1)

The current SRTG implementation is not dimension-isolated:

- `TerrainWorld` has one static `current` instance.
- `TerrainWorld.get(seed, minY, height, settings)` reuses that instance when seed and height match; the `settings` argument is not part of its cache key.
- The world definition is persisted at one save-wide path: `<save>/terraintool/world.json`.
- Once that file exists, `TerrainWorld.definition(...)` reads it and does not apply the dimension's `ContinentsSettings`.
- `ContinentsBiomeSource` also asks the global `TerrainWorld.current()` for biome lookups.

With 100 dimensions using the same world seed and height, copying the first dimension JSON 100 times is therefore unsafe. It can reuse a previous floor's profile or reopen the one save-wide profile for every floor.

## Required upstream/fork changes

A safe implementation needs all of the following, not just a larger cache:

1. Give each SRTG generator/biome source a stable dimension profile key (the dimension resource location).
2. Keep independent native terrain handles keyed by that profile key, with safe lifecycle and concurrency handling.
3. Persist definitions separately, e.g. `<save>/terraintool/dimensions/<namespace>/<path>.json`.
4. Route chunk generation, biome lookup, spawn lookup, and structure lookup through the matching dimension context. Do not rely on a single global `current()`.
5. Add regression tests that generate chunks in alternating dimensions and verify that each profile remains stable after switching between dimensions and restarting the server.

## Campaign profile data

`FloorTerrainProfiles` defines the intended continent-region weights for all ten floor zones. Floors in a zone share its landform family, but each floor receives a deterministic regional weight variation so neighboring floors do not have identical continent mixes. The floor seed and weights are reproducible for the same save and floor. These profiles are preparatory data only and are intentionally not connected to the dimension JSONs until the SRTG isolation work is implemented and tested.

SRTG's current 1.20.1 source was inspected at:
- `dev.terraintool.world.TerrainWorld`
- `dev.terraintool.world.ContinentsChunkGenerator`
- `dev.terraintool.world.ContinentsBiomeSource`
- `dev.terraintool.world.KeptDefinition`
