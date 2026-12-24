# Worlds Beyond — artifact progression

Target platform: Minecraft 1.20.1, Forge 47.4.32, Java 17.

## Approved design

- Milestone bosses on floors 10, 20, ..., 90 drop their matching unique essence.
- The player crafts the matching progression artifact from that essence and additional materials.
- The ten artifacts are registered in the dedicated Curios slot type `worldsbeyond_artifact`.
- Each player receives exactly two slots of this type. Other Curios slot types are not restricted.
- A portal for a zone transition checks the correct equipped artifact in either artifact slot. The artifact is not consumed.
- All artifact abilities are passive and server-authoritative. Two equipped artifact effects may combine.
- The final boss on floor 100 drops the Architect Essence, used to craft the Heart of the First Architect.

## Artifact list

| Boss floor | Essence | Crafted artifact | Opens |
|---:|---|---|---:|
| 10 | Forest Essence | Heart of the Ancient Forest | 11 |
| 20 | Desert King Essence | Seal of the Sand King | 21 |
| 30 | Ice Essence | Ice Core | 31 |
| 40 | Jungle Essence | Seed of Ancient Life | 41 |
| 50 | Executioner Essence | Executioner's Medallion | 51 |
| 60 | Deep Essence | Heart of the Deep | 61 |
| 70 | Ash Essence | Ashen Shard | 71 |
| 80 | Rift Essence | Rift Shard | 81 |
| 90 | Archon Essence | Archon's Crown | 91 |
| 100 | Architect Essence | Heart of the First Architect | Campaign reward |

## Implementation status

- [x] Item registry entries for all essences and artifacts.
- [x] Curios dependency and dedicated two-slot type data.
- [x] Artifact item tag.
- [ ] Crafting recipes and item models/textures.
- [ ] Guaranteed essence drops wired to actual boss entity registry IDs.
- [ ] Passive artifact effects and balancing.
- [ ] Server-side portal proximity checks and floor-to-floor teleportation.
- [ ] Multiplayer and dedicated-server integration tests.

The boss drop and portal systems must not guess third-party entity IDs. They will be wired after the exact installed mod versions and registry IDs are verified.
