# Optional divine integrations: Epic Fight and Iron's Spells 'n Spellbooks

Target: Minecraft 1.20.1, Forge 47.x.

## Separation of responsibilities

- Worlds Beyond owns patron selection, Divine Path progression, node unlocks, cooldowns and rewards.
- Epic Fight remains an optional combat-engine integration for Divine Path damage modifiers; Worlds Beyond no longer registers custom divine weapons or weapon animation packs.
- Iron's Spells 'n Spellbooks owns spellbooks, spell casting, mana costs, spell schools and spell effects.
- Skill books remain the only source of player weapon techniques, stances, combos and fighting styles.
- A player can complete the Divine Path without installing either optional mod.

## Epic Fight

The optional adapter is loaded reflectively only when mod id `epicfight` is present. It attaches Divine Path modifiers to Epic Fight 1.20.1's own player event listener:

- `MODIFY_DAMAGE_EVENT`: `combat_edge` (+8%) and `combat_flow` (+7%) modify the attacker's Epic Fight base damage.
- `TAKE_DAMAGE_EVENT_HURT`: `divine_guard` (-8%) and `unyielding_soul` (-7%) modify incoming Epic Fight damage.
- The adapter does not register weapons, skills, movesets, animations or combat styles.

The Epic Fight Forge 1.20.1 main artifact is used as a compile-only API source and development-only runtime dependency for this Divine Path adapter. It is not bundled into the Worlds Beyond jar. The production mod dependency remains optional in `mods.toml`.

## Iron's Spells 'n Spellbooks

The bridge listens reflectively to `io.redspace.ironsspellbooks.api.events.SpellOnCastEvent` on Forge's event bus. This event is fired for an accepted spell cast (after the spell's pre-cast checks), so the Divine Path reward is not granted for a rejected cast.

- `arcane_resonance`: after an accepted Iron's spell cast, grants a short absorption ward and 1 Divine Favor, with a 200-tick cooldown tracked using persistent world game time.
- `arcane_mastery`: strengthens the ward (longer duration and higher amplifier).
- The bridge reads the event's `getPlayer()` accessor reflectively and does not change spell level, mana cost, spell school or spell behavior.

Iron's Spells 'n Spellbooks 3.16.5 for Forge 1.20.1 is included only in the development runtime. Production dependency remains optional.

## Safe loading

- Optional mod classes are not referenced by the main mod constructor or common event subscribers.
- The Epic Fight adapter is loaded with `Class.forName` only after checking `ModList`.
- Iron's Spells event registration is reflective and is attempted only when the mod is installed.
- Missing optional mods leave their corresponding skill nodes dormant without preventing Worlds Beyond from loading.

## Validation still required

The source/API contract was checked against the 1.20.1 branches and published Forge artifacts. CI compilation and in-game testing with (1) neither mod, (2) Epic Fight only, (3) Iron's Spells only, and (4) both mods are still required before calling the integration fully verified.
