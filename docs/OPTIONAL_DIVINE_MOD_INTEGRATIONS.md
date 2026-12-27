# Optional divine integrations: Epic Fight and Ars Nouveau

Target: Minecraft 1.20.1, Forge 47.x.

## Separation of responsibilities

- Worlds Beyond owns patron selection, Divine Path progression, node unlocks, cooldowns and rewards.
- Epic Fight owns combat mode, animation, weapon capability, stamina and combat style.
- Ars Nouveau owns spell construction, validation, mana costs and spell effects.
- Skill books remain the only source of player weapon techniques, stances, combos and fighting styles.
- A player can complete the Divine Path without installing either optional mod.

## Epic Fight

The optional adapter is loaded reflectively only when mod id `epicfight` is present. It attaches Divine Path modifiers to Epic Fight 1.20.1's own player event listener:

- `MODIFY_DAMAGE_EVENT`: `combat_edge` (+8%) and `combat_flow` (+7%) modify the attacker's Epic Fight base damage.
- `TAKE_DAMAGE_EVENT_HURT`: `divine_guard` (-8%) and `unyielding_soul` (-7%) modify incoming Epic Fight damage.
- The adapter does not register weapons, skills, movesets, animations or combat styles.

The Epic Fight 20.14.14 Forge 1.20.1 main artifact is used as a compile-only API source and as a development-only runtime dependency. It is not bundled into the Worlds Beyond jar. The production mod dependency remains optional in `mods.toml`.

## Ars Nouveau

The bridge listens to `SpellResolveEvent.Post`, not the pre-cast `SpellCastEvent`. This means the resonance reward is granted after Ars Nouveau has resolved the spell effects, rather than merely when a cast is attempted.

- `arcane_resonance`: after a resolved Ars Nouveau spell, grants a short absorption ward and 1 Divine Favor, with a 200-tick cooldown tracked using persistent world game time.
- `arcane_mastery`: strengthens the ward (longer duration and higher amplifier).
- The bridge reads the public `shooter` field from the 1.20.1 event and does not change spell components, mana cost or spell behavior.

Ars Nouveau 4.12.7 is included only in the development runtime. Production dependency remains optional.

## Safe loading

- Optional mod classes are not referenced by the main mod constructor or common event subscribers.
- The Epic Fight adapter is loaded with `Class.forName` only after checking `ModList`.
- Ars Nouveau event registration is reflective and is attempted only when the mod is installed.
- Missing optional mods leave their corresponding skill nodes dormant without preventing Worlds Beyond from loading.

## Validation still required

The source/API contract was checked against the 1.20.1 branches and published Forge artifacts. CI compilation and in-game testing with (1) neither mod, (2) Epic Fight only, (3) Ars Nouveau only, and (4) both mods are still required before calling the integration fully verified.
