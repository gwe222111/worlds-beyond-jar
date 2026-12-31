# Divine Path abilities and skill upgrades

Target: Minecraft 1.20.1, Forge 47.x.

## Signature abilities

Each of the 65 patrons has one named active ability in `DivineAbilityCatalog` and a dedicated server-side signature action in `DivineAbilityExecution`. The catalog is checked at startup so every deity in `DivineCatalog` has exactly one ability and duplicate or missing IDs fail fast.

The signature action is specific to the patron: lightning strikes, ally healing and cleansing, defensive wards, dashes, fire novas, curses, reveals, tidal knockback, and boss-focused judgement are among the mechanics. The existing per-deity buffs remain as the ability's supporting layer. All actions use vanilla server-side APIs; Epic Fight and Iron's Spells 'n Spellbooks remain optional. Each action scales with artifact rank and Divine Path ability/passive ranks.

Examples:
- Zeus — **Громовой приговор**: combat power, movement and a slowing storm pulse.
- Athena — **Эгида мудрости**: resistance and absorption with a weakening aura.
- Poseidon — **Прилив бездны**: underwater breathing, swimming speed and resistance.
- Hades — **Владыка теней**: invisibility, resistance and an enemy-marking pulse.
- Amaterasu — **Рассвет Аматэрасу**: regeneration, fire protection and night vision.
- Sun Wukong — **Облачный прыжок**: speed, jump and slow falling.
- Shiva — **Танец разрушения**: combat power, resistance and fire protection.

### Cooldown profiles and mastery scaling

Each patron has a role-based base cooldown: mobility and escape abilities start at 45 seconds, reconnaissance and utility at 52.5 seconds, strong damage/control at 67.5 seconds, and group healing/protection at 75 seconds. Artifact rank and mastery reduce cooldown through a diminishing-return curve; Energy, Celestial Reserve and Divine passives then apply their own reductions. This preserves the difference between a quick movement ability and a powerful group-support ability even at endgame. The active ability's power rank continues to add artifact tier and earned mastery rather than stopping at an arbitrary rank ceiling.

## Patron focus and path stages

The path has seven automatic stages at levels 1, 25, 75, 129, 211, 313 and 364. Each stage raises a focus rank for the selected deity. Combat, magic, defense, recovery, exploration, elemental and balanced patrons receive different bonuses; these are derived from the chosen deity's existing `Focus` and do not spend upgrade points. The Atlas shows the current stage, next milestone and focus bonus.

The 60 passive nodes are six specialization branches. Every three purchased passives unlock one mastery seal at ranks 3, 6 and 9. Combat seals improve damage against elites, wounded targets and bosses. Defense seals mitigate projectiles and bosses, then create a once-per-minute emergency ward at critical health. Mobility seals add movement speed. Magic seals improve spell resonance, absorption and regeneration. Recovery seals add healing, periodic cleansing and nearby ally support. Divine seals strengthen the selected patron ability. The mastery tier is calculated from already-unlocked passive nodes, so old saves keep their unlock IDs and automatically benefit from the new branch milestones. The branch matching the chosen patron's Focus also resonates with the relic and signature ability: its mastery deepens effect duration, area and passive aura strength.

Adventure now has a concrete gameplay effect: attribute values 25, 60 and 90 periodically grant Luck I, II and III. This fills out the previously descriptive-only exploration attribute.

## Attribute training and level progression

Combat progression and point spending are separate:

- Hostile kills and completed patron contracts award Divine Path XP. The XP automatically fills the level bar and raises the path level when its threshold is reached.
- The level curve is `ceil(22 × level^1.5 + 150)`; the full path requires about 22.2 million XP, scaling progression with the larger level and point budgets. The maximum level is **364**.
- The shared upgrade budget starts at 1 point on level 1 and reaches exactly **729 points at level 364**. Every level after the first grants 2 or 3 points by a deterministic entitlement curve and one free skill-tree refund.
- The same point pool is spent on the eight attributes (Strength, Physique, Agility, Intelligence, Memory, Charisma, Energy and Adventure) and the connected 253-node skill tree. Attribute values are capped at 99. The tree has exactly 3 active skills, 60 passive upgrades and 190 permanent +1 attribute nodes. Buying every tree node costs 377 points, leaving 352 of the full 729-point budget for direct attribute training.
- The next direct attribute-training increment costs `1 + floor(attributeValue / 20)` upgrade points, where attributeValue includes bonuses from already unlocked attribute nodes. The Atlas UI exposes attribute training and the skill tree as separate tabs. The skill tree is filtered into Active, Passive and Attribute categories, with 25 nodes per page.

Upgrade points are independent of talent-book ranks. The attribute respec costs 500 gold coins, resets the path level to 1, restores the starting point, clears attributes and skill-tree nodes, and returns the bound artifact to its dormant rank. Earned XP history is preserved; XP invested by older save versions is returned to the reserve. A skill-tree-only respec returns points spent on nodes and consumes a free refund or paid gold.

## Ability progression

The active ability is first unlocked with `patron_awakening`. Four connected Divine Path upgrades then improve it:

| Node | Required path level | Cost | Upgrade |
|---|---:|---:|---|
| `patron_awakening` | 4 | 10 | Unlocks the selected deity's active ability |
| `divine_resonance` | 36 | 2 | Longer effects and a larger area |
| `divine_mastery` | 108 | 3 | Stronger effects |
| `divine_transcendence` | 211 | 4 | Shorter cooldown |
| `divine_avatar` | 313 | 6 | Maximum upgrade and 2 hearts of healing on activation |

The bound relic's first rank awakens at path level 5, so the active ability can be used once both the relic is held and `patron_awakening` is unlocked. The two shared active skills unlock later: `divine_burst` at level 129 and `divine_ward` at level 262. `celestial_reserve`, the final passive cooldown reserve, unlocks at level 364. Every patron also has a distinct signature action; the active ability is not only a shared set of potion effects.

Upgrade rank is independent from talent-book ranks. Existing NBT keys for patron, favor, points and unlocked nodes are retained. The one-time XP-curve migration converts old 100x-curve XP to the new 22x curve while preserving the player's relative progress within the current level. The one-time migration transfers the old favor-derived path level and preserves current point and node state.

## Commands

- `/worldsbeyond divine stats` — shows earned combat XP, the automatic level bar, all attributes and available upgrade points.
- `/worldsbeyond divine train <attribute>` — spends upgrade points on one attribute.
- `/worldsbeyond divine refund_attributes` — resets attribute training for 500 gold coins.
- `/worldsbeyond skills list` — shows compact progress summaries for active, passive and attribute nodes, including currently available nodes and full-tree point cost.
- `/worldsbeyond skills unlock <node_id>` — spends Divine Path points after the server checks level, points and prerequisite.
- `/worldsbeyond skills refund` — refunds all node points, using one free level-earned refund or a gold payment.
- `/worldsbeyond skills invoke` — activates the selected deity's unique ability after `patron_awakening` is unlocked.
- `/worldsbeyond skills invoke divine_burst` — activates the offensive active skill.
- `/worldsbeyond skills invoke divine_ward` — activates the defensive active skill.

All activation and progression checks run on the server. Area effects use a shared server-side hostile-target selector: vanilla enemies and modded living entities implementing `Enemy` or actively targeting the caster are supported. Player allies are excluded. Strength scales direct patron damage, Physique strengthens wards, Agility improves dashes, and Charisma expands group healing and support.