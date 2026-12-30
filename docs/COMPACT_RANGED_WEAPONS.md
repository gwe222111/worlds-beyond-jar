# Compact Eternal Tales bows and crossbows

Target: Minecraft 1.20.1, Forge 47.x, Curios 5.14.1+.

## Agreed behavior

- Compact variants are derived from the original Eternal Tales bow/crossbow stacks.
- Keep the original item type, registry ID, model, item components/NBT, enchantments and durability. Do not replace the source weapon with a generic Worlds Beyond bow/crossbow.
- Equip compact variants in the Curios API `hands` slot. Do not create a second vanilla inventory/offhand slot for them.
- Use the middle mouse button as the default activation control.
- Preserve the source weapon's bow/crossbow behavior and special projectile/mechanics wherever its item implementation supports it.
- Damage multiplier: **0.80** (20% less damage than the source weapon).
- Use/charge speed multiplier: **1.15** (15% faster than the source weapon).

## Implementation notes

The original ItemStack must remain the object used for firing. Compact state should be stored as a small Worlds Beyond NBT marker on that stack, so the Eternal Tales item's own use/release code, model overrides and enchantment data remain intact.

Minecraft use durations are integer ticks. The shared profile rounds the adjusted duration to the nearest tick; for example, 20 ticks becomes 17 and 25 ticks becomes 22.

## Progress

- [x] Add a single balance profile with the agreed damage and use-speed values.
- [x] Add unit tests for damage scaling and tick-duration rounding.
- [x] Add the Curios preset `hands` slot to players and register a compact-only validator for Eternal Tales bows/crossbows.
- [x] Add a conversion recipe that marks the original item stack in NBT, preserving its item ID and all existing data.
- [ ] Add middle-mouse start/release handling and server-authoritative use.
- [ ] Render the original item model in the Curios slot.
- [ ] Apply damage scaling to projectiles from compact variants only.
- [ ] Accelerate bow draw and crossbow charge without bypassing the original item's special mechanics.
- [ ] Verify Eternal Tales item IDs/classes and test in a real Forge client with the exact mod JAR.
