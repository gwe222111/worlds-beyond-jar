# Divine Path abilities and skill upgrades

Target: Minecraft 1.20.1, Forge 47.x.

## Signature abilities

Each of the 65 patrons has one named active ability in `DivineAbilityCatalog`. The catalog is checked at startup so every deity in `DivineCatalog` has exactly one ability and duplicate or missing IDs fail fast.

Abilities are designed around their patron's mythology and focus. They can grant multiple self-buffs and, where appropriate, apply a short control/debuff effect to nearby hostile monsters. They use vanilla effects and server-side entity queries; Epic Fight and Iron's Spells 'n Spellbooks remain optional.

Examples:
- Zeus — **Громовой приговор**: combat power, movement and a slowing storm pulse.
- Athena — **Эгида мудрости**: resistance and absorption with a weakening aura.
- Poseidon — **Прилив бездны**: underwater breathing, swimming speed and resistance.
- Hades — **Владыка теней**: invisibility, resistance and an enemy-marking pulse.
- Amaterasu — **Рассвет Аматэрасу**: regeneration, fire protection and night vision.
- Sun Wukong — **Облачный прыжок**: speed, jump and slow falling.
- Shiva — **Танец разрушения**: combat power, resistance and fire protection.

## Ability progression

The active ability is first unlocked with `patron_awakening`. Four connected Divine Path upgrades then improve it:

| Node | Required path level | Cost | Upgrade |
|---|---:|---:|---|
| `divine_resonance` | 5 | 2 | Longer effects and a larger area |
| `divine_mastery` | 12 | 3 | Stronger effects |
| `divine_transcendence` | 24 | 4 | Shorter cooldown |
| `divine_avatar` | 36 | 6 | Maximum upgrade and 2 hearts of healing on activation |

Upgrade rank is independent from talent-book ranks. The Divine Path continues to use favor, its own level (maximum 40), skill points and server-owned unlock state. Existing NBT keys for patron, favor, points and unlocked nodes are retained.

## Commands

- `/worldsbeyond skills list` — shows the selected patron's signature ability, upgrade rank and available nodes.
- `/worldsbeyond skills unlock <node_id>` — spends Divine Path points after the server checks level, points and prerequisite.
- `/worldsbeyond skills invoke` — activates the selected deity's unique ability after `patron_awakening` is unlocked.

All activation and progression checks run on the server. Area effects target hostile `Monster` entities only; no terrain, blocks or player inventories are modified.
