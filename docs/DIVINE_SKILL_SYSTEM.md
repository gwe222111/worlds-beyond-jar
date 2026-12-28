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

## Attribute training and level progression

The progression loop is inspired by Dimraeth's spend-to-level structure, adapted to the Worlds Beyond patron system:

- Hostile kills and completed patron contracts award banked Divine Training XP.
- Banked XP does not directly increase level. The player spends it to raise one of eight patron attributes: Strength, Physique, Agility, Intelligence, Memory, Charisma, Energy or Adventure.
- Each patron's focus and deity ID influence the base XP price of each attribute. Repeated investment in the same attribute and higher path level increase its next cost.
- XP spent on attributes fills the level bar. The path level is capped at **129**. The skill tree contains **26 connected nodes**, including 12 passive upgrades. Its cumulative point budget starts at 1 point on level 1 and reaches exactly **250 points at level 129**; each level adds 1 or 2 points according to the level entitlement curve and grants one free skill-tree refund.
- Attribute values are capped at 99. The Atlas UI exposes the eight training cards and the skill tree as separate tabs.

The skill-point balance is independent of talent-book ranks. Attribute respec costs 500 gold coins, returns invested training XP and resets the path level to 1; earned skill points and already unlocked nodes remain. Skill-tree respec returns all invested node points and consumes a level-earned free refund, then charges a gradually increasing gold price.

## Ability progression

The active ability is first unlocked with `patron_awakening`. Four connected Divine Path upgrades then improve it:

| Node | Required path level | Cost | Upgrade |
|---|---:|---:|---|
| `divine_resonance` | 5 | 2 | Longer effects and a larger area |
| `divine_mastery` | 12 | 3 | Stronger effects |
| `divine_transcendence` | 24 | 4 | Shorter cooldown |
| `divine_avatar` | 36 | 6 | Maximum upgrade and 2 hearts of healing on activation |

Upgrade rank is independent from talent-book ranks. Existing NBT keys for patron, favor, points and unlocked nodes are retained. The one-time migration transfers the old favor-derived path level and preserves current point and node state.

## Commands

- `/worldsbeyond divine stats` — shows training XP, current level bar, all attributes and next costs.
- `/worldsbeyond divine train <attribute>` — spends XP on one attribute.
- `/worldsbeyond divine refund_attributes` — resets attribute training for 500 gold coins.
- `/worldsbeyond skills list` — shows the selected patron's signature ability, upgrade rank and available nodes.
- `/worldsbeyond skills unlock <node_id>` — spends Divine Path points after the server checks level, points and prerequisite.
- `/worldsbeyond skills refund` — refunds all node points, using one free level-earned refund or a gold payment.
- `/worldsbeyond skills invoke` — activates the selected deity's unique ability after `patron_awakening` is unlocked.

All activation and progression checks run on the server. Area effects target hostile `Monster` entities only; no terrain, blocks or player inventories are modified.