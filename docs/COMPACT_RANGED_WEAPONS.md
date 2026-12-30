# Compact Eternal Tales bows and crossbows

Target: Minecraft 1.20.1, Forge 47.x, Curios 5.14.1+.

## Agreed behavior

- Compact variants are derived from the original Eternal Tales bow/crossbow stacks.
- Keep the original item type, registry ID, model, item components/NBT, enchantments and durability. Do not replace the source weapon with a generic Worlds Beyond bow/crossbow.
- Equip compact variants in Curios' shared preset `hands` slot. No new Curios slot or permanent vanilla offhand item is created; the item is returned to the Curios slot after use.
- Use the middle mouse button as the default activation control.
- Preserve the source weapon's bow/crossbow behavior and special projectile/mechanics wherever its item implementation supports it.
- Damage multiplier: **0.80** (20% less damage than the source weapon).
- Use/charge speed multiplier: **1.15** (15% faster than the source weapon).

## Implementation notes

The original ItemStack is temporarily moved from Curios' `hands` slot into the offhand only while the middle mouse button is held; its normal `use` and `releaseUsing` methods still perform firing/charging. Compact state should be stored as a small Worlds Beyond NBT marker on that stack, so the Eternal Tales item's own use/release code, model overrides and enchantment data remain intact.

Minecraft use durations are integer ticks. The shared profile rounds the adjusted duration to the nearest tick; for example, 20 ticks becomes 17 and 25 ticks becomes 22.

## Input and recovery

- Hold the middle mouse button to invoke the source item's normal use action; release it to invoke its normal release action.
- While using the weapon, any existing offhand stack is saved and restored; the compact weapon is returned to its original Curios slot (or the next empty `hands` slot). If no Curios slot remains, it goes to the inventory or drops if the inventory is full.
- Projectile damage is scaled only for projectiles spawned while a compact Eternal Tales weapon is active.

## Progress

- [x] Add a single balance profile with the agreed damage and use-speed values.
- [x] Add unit tests for damage scaling and tick-duration rounding.
- [x] Add the Curios preset `hands` slot to players and register a compact-only validator for Eternal Tales bows/crossbows.
- [x] Add a conversion recipe that marks the original item stack in NBT, preserving its item ID and all existing data.
- [x] Add middle-mouse hold/release handling with server-authoritative use of the original item.
- [x] Render the original Eternal Tales item model in the Curios hands slot.
- [x] Apply a 0.80 damage multiplier to projectiles created while a compact weapon is active.
- [x] Accelerate native use duration by 15% through Forge's item-use tick event, retaining original bow/crossbow logic.
- [ ] Verify Eternal Tales item IDs/classes and test in a real Forge client with the exact mod JAR.
