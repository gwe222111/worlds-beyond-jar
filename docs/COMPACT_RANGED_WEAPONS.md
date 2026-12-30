# Compact vanilla and Eternal Tales bows and crossbows

Target: Minecraft 1.20.1, Forge 47.x, Curios 5.14.1+.

## Agreed behavior

- Compact variants are derived from the original vanilla or Eternal Tales bow/crossbow stacks. Vanilla support is limited to `minecraft:bow` and `minecraft:crossbow`; Eternal Tales retains its supported bow/crossbow family detection.
- Keep the original item type, registry ID, model, item components/NBT, enchantments and durability. Do not replace the source weapon with a generic Worlds Beyond bow/crossbow.
- Equip compact variants in Curios' existing preset `hands` slot. Worlds Beyond adds that preset to players but does not create a new slot type. The slot keeps Curios' native item-tag validator and adds a compact-weapon validator.
- The compact weapon is a true auxiliary weapon: the player must hold another recognized weapon in the main hand. Use the middle mouse button to draw/charge it. While a compact weapon is equipped, vanilla pick-block is suppressed so the same click does not also select blocks.
- Preserve the source weapon's bow/crossbow behavior and special projectile/mechanics wherever its item implementation supports it.
- Damage multiplier: **0.80** (20% less damage than the source weapon).
- Use/charge speed multiplier: **1.15** (15% faster than the source weapon).

## Implementation notes

The original ItemStack is temporarily moved from Curios' `hands` slot into the offhand only while the middle mouse button is held; its normal `use` and `releaseUsing` methods still perform firing/charging. Compact state should be stored as a small Worlds Beyond NBT marker on that stack, so the Eternal Tales item's own use/release code, model overrides and enchantment data remain intact.

Minecraft use durations are integer ticks. The shared profile rounds the adjusted duration to the nearest tick; for example, 20 ticks becomes 17 and 25 ticks becomes 22.

## Input and recovery

- Hold the middle mouse button to invoke the source item's normal use action; release it to invoke its normal release action.
- While using the weapon, any existing offhand stack is saved and restored; the compact weapon is returned to its original Curios slot (or the next empty `hands` slot). If no Curios slot remains, it goes to the inventory or drops if the inventory is full. Interrupted sessions are recovered on login, logout, death and dimension changes without accidentally firing a partially drawn bow.
- Projectile damage is scaled only for projectiles spawned while a compact Eternal Tales weapon is active.
- The Curios integration registers a slot predicate only; it does not replace any ICurioItem implementation supplied by Eternal Tales or another addon.
- The original Curios item renderer is left intact, preventing Worlds Beyond from overriding an Eternal Tales-owned renderer.
- The item tooltip displays the compact damage/speed modifiers and the middle-mouse control.

## Progress

- [x] Add a single balance profile with the agreed damage and use-speed values.
- [x] Include the vanilla bow and crossbow in the same compact conversion, Curios, input and projectile-balance flow without opting in unrelated modded bows.
- [x] Add unit tests for damage scaling and tick-duration rounding.
- [x] Add Curios' existing preset `hands` slot to players with both its native `curios:tag` validator and a compact-only validator; no slot type is created.
- [x] Add a conversion recipe that marks the original item stack in NBT, preserving its item ID and all existing data.
- [x] Add middle-mouse hold/release handling with server-authoritative use of the original item, restricted to an occupied weapon main hand and including vanilla pick-block conflict suppression.
- [x] Keep Curios' native rendering and avoid overriding Eternal Tales-owned Curio renderers.
- [x] Apply a 0.80 damage multiplier to projectiles created while a compact weapon is active.
- [x] Accelerate native use duration by 15% through Forge's item-use tick event, retaining original bow/crossbow logic.
- [x] Add recovery for interrupted use sessions and safe single-item recipe output.
- [ ] Verify vanilla and exact Eternal Tales item IDs/classes and test in a real Forge client with the exact mod JAR.
