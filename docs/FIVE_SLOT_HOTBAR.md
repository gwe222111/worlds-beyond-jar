# Five-slot quick-access bar

Worlds Beyond replaces the vanilla nine-cell HUD hotbar with five active cells.

- Only inventory indices 0-4 are selectable from the HUD and keyboard hotkeys.
- Mouse-wheel selection wraps across those five slots only.
- Selection of indices 5-8 is clamped client-side and server-side.
- The offhand remains visible in a separate, unnumbered cell.
- The atlas inventory screen shows exactly five centered hotbar cells; legacy indices 5-8 are disabled and are not drawn as slots.
- Existing stacks in legacy indices 5-8 are migrated into compatible stacks or empty backpack slots (indices 9-35).
- If the backpack is completely full, any remainder is retained internally rather than deleted, then migration is retried when space becomes available.

The vanilla 36-slot player inventory container is retained for Minecraft and mod compatibility. Indices 5-8 are not part of the usable hotbar or visible backpack UI; they serve only as a temporary compatibility fallback if an old save contains items there and the backpack has no room yet.
