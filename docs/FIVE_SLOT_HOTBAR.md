# Five-slot quick-access bar

Worlds Beyond replaces the vanilla nine-cell HUD hotbar with five active cells.

- Only inventory indices 0-4 are selectable from the HUD.
- Mouse-wheel selection wraps across those five slots only.
- Selection of indices 5-8 is clamped client-side and server-side.
- The offhand remains visible in a separate, unnumbered cell.
- The atlas inventory screen shows only five hotbar cells; indices 5-8 are disabled and not rendered as slots.
- Any stacks left in removed indices 5-8 are moved into empty or compatible stacks in the main inventory (indices 9-35). If the main inventory has no room, the remainder stays safe in the original slot and is retried on subsequent server ticks.

The native 36-slot player inventory data structure is retained for Minecraft compatibility. The four removed quick-access cells are no longer part of the usable UI, and their contents are migrated rather than deleted.
