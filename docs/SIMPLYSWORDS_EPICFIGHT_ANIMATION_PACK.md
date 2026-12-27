# SimplySwords Epicfied Core animation profile

Target: Minecraft 1.20.1, Forge, Epic Fight 20.14.17+, SimplySwords Epicfied Core 1.5.

## What this adds

The main Worlds Beyond JAR contains the compatibility datapack under `resources/worldsbeyond/epicfied`. Forge discovers and automatically enables it as a built-in server datapack when Epic Fight and the SimplySwords Epicfied Core animation assets are both installed. No separate ZIP download or manual datapack installation is required.

The embedded pack overrides only the Epic Fight weapon-type combo definitions used by the 65 divine weapons. It selects animation resource IDs from the installed Core library. The source animations themselves are not copied into or redistributed by Worlds Beyond. When either optional dependency is absent, Worlds Beyond does not register the pack and retains its neutral Epic Fight profiles.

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
2. Install the single `worlds-beyond` mod JAR as usual.
3. Create or load a world. Forge automatically discovers and enables the bundled compatibility datapack when both optional animation dependencies are present.

There is no second ZIP to download or copy into `datapacks`. If the Core library is removed, the embedded pack is not registered and the base Epic Fight profiles remain active. The mod's built-in pack is marked required while registered to prevent accidental disabling of the animation definitions that the divine weapons are using.

## Attribution and validation

The Core library is authored by RobertOn and contains animation resources with per-file author credits. Worlds Beyond references the library's resource identifiers only and leaves the original animation files in the user's separately installed Core JAR. See the [SimplySwords Epicfied Core project](https://www.curseforge.com/minecraft/mc-mods/simplyswords-epicfied-core).

CI validates that the referenced resource files exist and that the built-in datapack resources are staged into the main mod JAR. This is not a substitute for in-game testing: the final animation timing, collider alignment, client/server synchronization and weapon feel still need to be tested in a Forge instance with the full dependency set.
