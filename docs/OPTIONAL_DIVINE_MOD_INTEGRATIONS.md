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

- `MODIFY_DAMAGE_EVENT`: `combat_edge` (+8%) and `combat_flow` (+7%) modify the attacker's Epic Fight damage.
- Strength adds up to +11.88% physical damage and Agility adds up to +5.94% attack precision scaling.
- Holding the selected patron's relic adds +0.75% damage per relic rank (up to +6% at rank 8); combined offensive bonuses are capped at +40%.
- `TAKE_DAMAGE_EVENT_HURT`: `divine_guard` and `unyielding_soul` reduce incoming damage multiplicatively; Physique adds up to 11.88% damage reduction and a held relic adds 0.5% per rank.
- Stacked Epic Fight defense is capped at 45% damage reduction so it cannot make the player invulnerable.
- The adapter does not register weapons, skills, movesets, animations or combat styles.

The Epic Fight Forge 1.20.1 main artifact is used as a compile-only API source and development-only runtime dependency for this Divine Path adapter. It is not bundled into the Worlds Beyond jar. The production mod dependency remains optional in `mods.toml`.

## Iron's Spells 'n Spellbooks

The bridge listens reflectively to `io.redspace.ironsspellbooks.api.events.SpellOnCastEvent` on Forge's event bus. This event is fired for an accepted spell cast (after the spell's pre-cast checks), so the Divine Path reward is not granted for a rejected cast.

- Energy discounts the native `SpellOnCastEvent` mana cost by up to 15%; the adjusted cost is still paid through Iron's own mana system and never falls below 1 for a positive-cost spell.
- Intelligence increases damage from Iron's `SpellDamageSource` by up to 19.8%, without changing spell levels, cooldowns or schools.
- `arcane_resonance`: after an accepted cast, grants an absorption ward, 1 Divine Favor and 8 banked Divine Training XP, with a 200-tick server-time cooldown.
- `arcane_mastery` strengthens the ward; Intelligence and the held relic's current server-owned rank extend its duration, while relic rank can also increase its amplifier.
- Player and mana-cost accessors are discovered reflectively (`getPlayer`/`getEntity`, `getManaCost`/`setManaCost`) to tolerate the optional API's event accessor variants.

Iron's Spells 'n Spellbooks 3.16.5 for Forge 1.20.1 is included only in the development runtime. Production dependency remains optional.

## Safe loading

- Optional mod classes are not referenced by the main mod constructor or common event subscribers.
- The Epic Fight adapter is loaded with `Class.forName` only after checking `ModList`.
- Iron's Spells event registration is reflective and is attempted only when the mod is installed.
- Missing optional mods leave their corresponding skill nodes dormant without preventing Worlds Beyond from loading.

## Validation still required

The source/API contract was checked against the 1.20.1 branches and published Forge artifacts. CI compilation and in-game testing with (1) neither mod, (2) Epic Fight only, (3) Iron's Spells only, and (4) both mods are still required before calling the integration fully verified.
