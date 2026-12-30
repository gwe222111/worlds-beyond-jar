# Five-slot quick-access bar

Worlds Beyond replaces the vanilla nine-cell HUD hotbar with five active cells.

- Slots 1-5 (inventory indices 0-4) remain the active quick-access slots.
- Mouse-wheel selection wraps across those five slots only.
- Selection of indices 5-8 is clamped client-side and server-side.
- The offhand remains visible in a separate, unnumbered cell.
- The four reserve stacks (indices 5-8) are preserved and remain accessible from the full inventory screen. They are not deleted or migrated.

This deliberately keeps Minecraft's native 36-slot inventory and inventory menu intact, avoiding world/player-data migration and preventing stored items from being lost.
