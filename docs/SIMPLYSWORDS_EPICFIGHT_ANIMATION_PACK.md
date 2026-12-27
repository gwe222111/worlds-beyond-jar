# SimplySwords Epicfied Core animation profile

Target: Minecraft 1.20.1, Forge, Epic Fight 20.14.17+, SimplySwords Epicfied Core 1.5.

## What this adds

The main Worlds Beyond JAR keeps its existing neutral Epic Fight weapon capabilities and does not require SimplySwords Epicfied Core. The build also produces a separate opt-in datapack:

`worldsbeyond-simplyswords-epicfied-compat-1.20.1.zip`

When installed into a world's `datapacks` directory and enabled, this pack overrides only the Epic Fight weapon-type combo definitions used by the 65 divine weapons. It selects animation resource IDs from the installed Core library. The source animations themselves are not copied into or redistributed by Worlds Beyond.

The pack changes the baseline attack chains for nine archetypes. Divine tridents share the spear profile, so they receive the same thrusting and sweeping spear animations:
- Sword and greatsword
- Longsword
- Uchigatana and tachi
- Spear
- Staff
- Dagger
- Axe

The selected animation IDs are checked against the actual `SEpicfied-Core-1.5.jar` during the Gradle build. The check currently covers 27 individual animation files under the `reimportrob` animation namespace.

## Deliberate exclusions

- No `innate_skills`, skill-builder JSON, or key-combination abilities are added.
- Special techniques, mastery, stances and advanced combos remain the responsibility of Worlds Beyond skill books.
- Divine Path remains the source of supernatural god powers.
- Scythe keeps the neutral Epic Fight spear-family baseline because this Core release does not provide a dedicated scythe attack chain in the inspected assets.
- Bow and trident keep Epic Fight's native ranged presets.
- The SimplySwords Epicfied compatibility datapack's own Simply Swords weapon entries are not copied into Worlds Beyond; this profile targets only the divine weapon items.

## Install

1. Install Worlds Beyond, Epic Fight and SimplySwords Epicfied Core 1.5 (plus the Core release's own required dependencies) on both client and server.
2. Download `worldsbeyond-simplyswords-epicfied-compat-1.20.1.zip` from the GitHub Actions artifact.
3. Put the ZIP into the target world's `datapacks` folder. Do not extract it.
4. Start the world and run `/reload`, or enable the pack in the world's datapack selection.

To return to the base Epic Fight animations, disable or remove this datapack and reload the world. The Worlds Beyond mod itself remains playable without SimplySwords Epicfied Core when this optional pack is not installed.

## Attribution and validation

The Core library is authored by RobertOn and contains animation resources with per-file author credits. Worlds Beyond references the library's resource identifiers only and leaves the original animation files in the user's separately installed Core JAR. See the [SimplySwords Epicfied Core project](https://www.curseforge.com/minecraft/mc-mods/simplyswords-epicfied-core).

CI validates that the referenced resource files exist and packages the optional datapack ZIP. This is not a substitute for in-game testing: the final animation timing, collider alignment, client/server synchronization and weapon feel still need to be tested in a Forge instance with the full dependency set.
