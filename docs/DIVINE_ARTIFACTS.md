# Divine Artifacts

The Divine Path now rewards one patron-bound artifact instead of a personal divine weapon.

## Progression
- Level 5: first awakening.
- Levels 10, 15, 20, 25, 30, 35 and 40: artifact rank upgrades.
- Eight ranks total; level 40 unlocks the artifact's true form.
- A single level jump grants the highest reached rank rather than dropping multiple copies.

## Use
Hold the relic belonging to the selected patron and right-click to invoke that deity's existing signature ability. The `patron_awakening` node must be unlocked. Artifact rank scales duration, power, area and cooldown; Divine Path ability-upgrade nodes continue to add their own bonuses.

## Recovery
`/worldsbeyond artifact status` shows rank and next milestone.
`/worldsbeyond artifact claim` returns the current bound relic if it is missing from inventory.
The bound relic is removed from player death drops and restored after respawn.

## Compatibility
All 65 existing `worldsbeyond:<deity>_relic` registry IDs remain unchanged. Ten floor milestone relics (Forest Heart, Desert Seal, Ice Core and the other boss artifacts) retain their separate quest roles. Divine weapons are not reintroduced; generic weapon sheaths remain untouched.

## Divine Path improvements
- Memory increases banked training XP earned from kills and contracts, scaling up to +18%.
- Charisma increases substantial patron-favor rewards by up to +15%; routine one-point kill favor is unchanged.
- Energy reduces long patron-ability cooldowns by up to 18%, while keeping the five-second minimum.
- Intelligence adds duration to the selected patron's active ability.
- Elite enemies and minibosses now give bonus training XP and favor based on health; the existing 500+ HP boss reward remains.
- The 500-gold attribute respec is now a full progression rebuild: invested XP returns to the reserve, while level-funded skill points, unlocked skill nodes and artifact rank reset together. The same relic item remains owned and awakens again at level 5.
