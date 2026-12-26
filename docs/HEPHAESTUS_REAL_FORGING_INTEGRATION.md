# Hephaestus × Real Forging integration

Status: design/compatibility investigation. No runtime integration is claimed by this document.

## Selected foundation

Use **Real Forging 1.0.0 for Minecraft 1.20.1 / Forge 47+** as the blacksmithing foundation:
- heat billets in a forge with bellows;
- carry hot metal with tongs;
- shape parts on an anvil using directional hammer strikes while the metal is in its working-temperature window;
- quench and temper steel;
- make bronze/steel alloys and forge-weld patterned billets;
- use the mod's workmanship grades (Poor through Masterwork).

The project listing currently identifies Real Forging as MIT-licensed and server/client. Its 1.20.1 Forge file is `realforging-1.0.0-mc1.20.1.jar` (CurseForge project 1892668, file 10508894). It is a very new 1.0.0 release, so its internal registry IDs, metadata schema, and any Java integration API must be verified from the actual JAR before code is written.

## Design ownership

- **Real Forging owns the physical smithing loop**: heat, hammering, shaping, quenching, tempering, alloys, and base workmanship.
- **Worlds Beyond owns divine progression and rewards**: Hephaestus patron state, favor, unlocks, divine materials/recipes, and any divine blessing.
- Do not copy or fork Real Forging code into Worlds Beyond.
- Keep the dependency optional. A player without Real Forging must still be able to play the 100-floor adventure and use the normal divine path.
- Do not modify the combat-style or talent-book systems. Hephaestus is a crafting/forging patron, not a weapon-style unlock.

## Hephaestus design

Deity ID already present in `DivineCatalog`: `hephaestus`.

Personal relic: **Молот божественной кузни**. It is a Hephaestus relic and ritual focus; it must not replace the ordinary Real Forging hammer or grant a combat style.

Proposed progression:
1. **Мастер божественной кузни (passive)** — unlocks Hephaestus-only smithing knowledge and divine forging recipes. It should improve the quality result only if Real Forging exposes a supported hook for workmanship calculation; never silently rewrite its NBT/data.
2. **Пламя Гефеста (active)** — a server-authoritative, cooldown-based blessing used at a compatible forge. It temporarily assists the forging process (for example, maintains working heat or grants one controlled recovery from a cooling mistake) only if the Real Forging API supports that safely. Otherwise it becomes a separate Worlds Beyond forge ritual, not a fake modification of Real Forging internals.
3. **Кузница Олимпа (ultimate)** — unlocks a special divine forge ritual/recipe set and the ability to awaken eligible equipment with a Hephaestus property. This is separate from Real Forging's ordinary workmanship grade.

## Integration phases

### Phase A — inspect and identify
- Obtain the exact 1.20.1 JAR and inspect `META-INF/mods.toml`, mod ID, registries, item/block IDs, saved item data, advancements, and public classes.
- Check whether a documented API or capability exists for heat, anvil work, tempering, and workmanship.
- Verify that Real Forging loads on the project's Forge 1.20.1 / 47.4.32 runtime with current dependencies.
- Do not guess the mod ID or NBT keys from the display name.

### Phase B — optional compatibility layer
- Detect the mod safely with Forge's loaded-mod list after its real mod ID is confirmed.
- Put all references behind a dedicated compatibility adapter; no hard class references from common startup code.
- Prefer a documented API. If none exists, use only stable public Forge events, data-pack recipes/tags, and public registries. Avoid reflection into private implementation details and avoid mixins/coremods.
- Keep all progression, rewards, and ability activation server-authoritative and synchronize only the minimum UI state to clients.

### Phase C — Hephaestus gameplay
- Add Hephaestus-specific smithing quests/advancements and patron progression rewards.
- Add a small, curated set of divine materials and recipes after the base smithing loop is proven stable.
- Gate divine recipes behind Hephaestus path milestones; ordinary forged gear remains available to all patrons.
- Preserve Real Forging workmanship as the base quality system. Divine awakening is a separate, explicit layer with caps and no infinite stat stacking.

### Phase D — tests
- Build with Real Forging absent and present.
- Test server startup, client startup, multiplayer smithing, save/reload, recipe visibility, and item persistence.
- Test the standard realism preset first; do not force Hardcore settings globally.
- Verify no duplicate recipes, broken vanilla fallbacks, or client-only authority over quality/rewards.

## Compatibility note

Real Forging's public description states that it has no commands, keybinds, or network channels of its own and is server-friendly. That is not evidence of a public Java API. Until the JAR is inspected, direct changes to its heat/quality internals are explicitly out of scope.

## Current repository state

The main branch already has a 65-deity `DivineCatalog`, server-side `DivineProgress`, and `DivineBlessingEvents`. Hephaestus is already catalogued under ID `hephaestus`, currently summarized as weapon mastery and fire. This integration should extend that existing deity rather than add a duplicate god or reset player progress.
