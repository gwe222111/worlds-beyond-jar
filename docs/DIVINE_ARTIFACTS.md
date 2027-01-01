# Divine Artifacts

The Divine Path rewards one patron-bound artifact instead of a personal divine weapon. All 65 artifacts keep their existing registry IDs, but now have an individual display name, lore, passive blessing and rank-scaled power.

## Progression
- Level 5: first awakening.
- Artifact ranks 2–8 unlock at levels 57, 108, 159, 211, 262, 313 and 364.
- Eight ranks total; level 364 unlocks the artifact's true form alongside the final Divine Path level.
- A single level jump grants the highest reached rank rather than dropping multiple copies.
- Reaching level 364 grants exactly 729 upgrade points in total. The first point is available at level 1; each later level grants two or three points until the 729-point cap.
- The same point pool is shared by passive attribute increases, the 253-node skill tree and direct attribute training.

## Use
Hold the relic belonging to the selected patron and right-click to invoke that deity's signature ability. The `patron_awakening` node must be unlocked. Artifact rank scales duration, power, area and cooldown; Divine Path ability-upgrade nodes continue to add their own bonuses.

Each relic also has its own passive blessing while held in either hand. Passives refresh on the server every two seconds and scale at ranks 1, 5 and 8. Each deity has a distinct activation condition: combat hit, boss hit, kill, taking damage, spell cast, block breaking, swimming, sprinting, low/full health, airborne movement, day/night, rain, fire, moving, or nearby enemies. The deity preview screen also displays the passive relic blessing and its activation condition. Some relics project a short-range aura that marks, slows or weakens nearby hostile monsters. Proc-based blessings have their own internal cooldowns, so they cannot trigger every hit. The passive name and description are shown in the item's tooltip. Relics retain unique names and passive identities without changing their `worldsbeyond:<deity>_relic` IDs.

## Recovery
`/worldsbeyond artifact status` shows rank and next milestone.
`/worldsbeyond artifact claim` returns the current bound relic if it is missing from inventory.
The bound relic is removed from player death drops and restored after respawn.

## Compatibility
All 65 existing `worldsbeyond:<deity>_relic` registry IDs remain unchanged. Ten floor milestone relics (Forest Heart, Desert Seal, Ice Core and the other boss artifacts) retain their separate quest roles. Divine weapons are not reintroduced; generic weapon sheaths remain untouched.

## Divine Path improvements
- Memory increases training XP earned from combat and contracts, scaling up to +18%; earned XP advances the path level automatically.
- Charisma increases substantial patron-favor rewards by up to +15%; routine one-point kill favor is unchanged.
- Energy reduces long patron-ability cooldowns by up to 18%, while keeping the five-second minimum.
- Intelligence adds duration to the selected patron's active ability.
- Elite enemies and minibosses now give bonus training XP and favor based on health; the existing 500+ HP boss reward remains.
- The 500-gold respec is a full progression rebuild: level returns to 1, the starting point is restored, attributes and unlocked nodes reset, and the artifact becomes dormant. Lifetime XP history is retained; new XP is required to progress again.
