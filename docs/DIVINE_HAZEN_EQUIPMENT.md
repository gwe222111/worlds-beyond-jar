# Divine Hazen 'N Stuff Loadouts

This is a second reward track for the 65-patron Divine Path. It does not replace, rename, consume, or modify any of the existing deity-bound relics.

## Unlock rules

- Divine Path level 75: grant the selected patron's Hazen 'N Stuff weapon or complete armor set once.
- Divine Path level 80: awaken its two divine effects while the corresponding weapon is held in either hand, or all four matching armor pieces are worn.
- Path level 211 strengthens both effects; level 364 unlocks their final strength.
- The tooltip states the exact activation condition and all three awakening milestones.
- Blessings refresh twice per second and last 20 ticks; after removing the required loadout, changing patron or dropping below the awakening level, they expire within one second.
- A stronger existing potion effect is never weakened; an equal-strength effect with more remaining time is allowed to finish before the blessing refreshes it.
- Divine effects show their normal HUD status icon without emitting particles; tooltips separate the patron theme from the exact effects granted by the loadout.
- The primary effect is selected from a pool matching the deity's Divine Path focus (combat, defense, magic, recovery, exploration, elemental or balanced); the secondary effect completes a globally unique pair.
- A reward is bound to the deity selected when it is granted. Only the currently selected patron's bound loadout can activate.
- Rewards are claimed once per deity. If the inventory cannot fit a complete reward, it is not marked as claimed and the player can make room before the next retry. Before retrying an unclaimed reward, the system scans inventory, equipped armor and offhand for already-tagged pieces and inserts only missing parts, recovering safely from interrupted saves without duplicating delivered items.

## Optional compatibility

Hazen 'N Stuff is optional. Worlds Beyond refers to registry IDs as strings and resolves items only after confirming that `hazennstuff` is loaded. Worlds Beyond has no compile-time reference to Hazen classes and remains launchable without Hazen installed.

The catalogue uses Forge 1.20.1 registry paths from Hazen 'N Stuff's 1.20.1 source branch. No Hazen textures, models, or item definitions are copied into Worlds Beyond.

## Assignment

| Deity | Additional reward |
|---|---|
| Zeus | Ionic Splitter |
| Athena | Atlas armor |
| Ares | Flesh Mass armor |
| Poseidon | Ice Pike |
| Apollo | Seraph armor |
| Hephaestus | Pyrium armor |
| Hermes | Fireblossom Rapier |
| Hades | Ender Dragon armor |
| Hecate | Insania Aeternus |
| Odin | Mithril Battlemage armor |
| Thor | Thunder Prowler armor |
| Freya | Fireblossom Battlemage armor |
| Tyr | Legionnaire Commander armor |
| Heimdall | Excalibur |
| Loki | Umbranova |
| Baldr | Divine Scepter |
| Hel | Cryogenic Ruler armor |
| Ra | Blazeborne armor |
| Anubis | Raven's Bane |
| Isis | O' Fortuna |
| Set | Hazel armor |
| Horus | Excalibur |
| Thoth | Alchemist Supreme armor |
| Hathor | Blossom of the Enchantress |
| Sobek | Legionnaire Warlock Axe |
| Amaterasu | Excalibur |
| Susanoo | Draconic Splitter |
| Tsukuyomi | Umbranova |
| Izanagi | Divine Scepter |
| Izanami | The Devourer |
| Inari | O' Fortuna |
| Raijin | Ionic Splitter |
| Fujin | Fireblossom Rapier |
| Perun | Ionic Splitter |
| Veles | Grimoire Staff |
| Mokosh | O' Fortuna |
| Svarog | Draconic Splitter |
| Dazhbog | Divine Scepter |
| Stribog | Fireblossom Rapier |
| Mara | Raven's Bane |
| Yarilo | Devastator |
| Dagda | O' Fortuna |
| Morrigan | Devastator |
| Lugh | Excalibur |
| Cernunnos | Creaking Sorcerer armor |
| Jade Emperor | Legionnaire Ruler armor |
| Nezha | Legionnaire Warlock Axe |
| Dragon King | Ice Pike |
| Sun Wukong | O' Fortuna |
| Shiva | Pyrium Battlemage armor |
| Vishnu | Divine Scepter |
| Durga | Devastator |
| Ganesha | Provocation |
| Quetzalcoatl | Fireblossom Rapier |
| Huitzilopochtli | Draconic Splitter |
| Tezcatlipoca | Infestation armor |
| Tlaloc | Ice Pike |
| Marduk | The Devourer |
| Ishtar | Excalibur |
| Enki | Grimoire Staff |
| Shamash | Divine Scepter |
| Maui | Legionnaire Warlock Axe |
| Pele | Draconic Splitter |
| Tangaroa | Ice Pike |
| Tane | Blossom of the Enchantress |

The armour allocation uses 17 full sets from Hazen 'N Stuff. The remaining 48 gods receive a weapon or staff; shared base items are intentional. Each patron receives a distinct pair of divine effect families (the same two effects cannot be reused in reverse order), plus an individual deity-themed tooltip description.

## Verification notes

Automated tests assert 65/65 patron coverage, 48 weapon rewards, 17 complete armor sets, unique effect pairs, valid 1.20.1 registry paths, and continued presence of all 65 existing relics. CI and in-game verification are separate; an in-game playtest is still required.
