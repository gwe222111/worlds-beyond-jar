# Divine Artifacts

The Divine Path now rewards one patron-bound artifact instead of a personal divine weapon.

## Progression
- Level 5: first awakening.
- Levels 10, 15, 20, 25, 30, 35 and 40: artifact rank upgrades.
- Eight ranks total; level 40 unlocks the artifact's true form. The Divine Path itself continues to level 129.
- A single level jump grants the highest reached rank rather than dropping multiple copies.
- Reaching level 129 grants exactly 250 upgrade points in total. The first point is available at level 1; each later level grants one or two points until the 250-point cap.
- The same point pool is shared by passive attribute increases, passive tree upgrades and the selected patron's active ability unlock/upgrades.

## Use
Hold the relic belonging to the selected patron and right-click to invoke that deity's existing signature ability. The `patron_awakening` node must be unlocked. Artifact rank scales duration, power, area and cooldown; Divine Path ability-upgrade nodes continue to add their own bonuses.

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
