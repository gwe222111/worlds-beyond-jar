# Five-slot quick-access bar

Worlds Beyond replaces the vanilla nine-cell HUD hotbar with five active cells.

- Only inventory indices 0-4 are selectable from the HUD.
- Mouse-wheel selection wraps across those five slots only; the selected slot is clamped on both client and server.
- The offhand remains visible in a separate, unnumbered cell.
- The four removed indices (5-8) are hidden and non-interactive in vanilla and Forge container screens built on `AbstractContainerScreen`, including the atlas inventory, chests, furnaces and crafting stations.
- The same slot restrictions are applied to the server's active menu, so normal click and quick-move operations cannot put items back into removed cells.
- Legacy stacks in indices 5-8 are moved into compatible stacks or empty slots in the main inventory (indices 9-35). Migration runs once per second instead of scanning and rewriting inventory contents every game tick.
- If the main inventory is full, the unmoved remainder stays safely in its old saved slot and is retried later when space becomes available. No item is deleted or dropped.

Minecraft's native 36-slot player inventory structure is retained for save-file and mod compatibility. The four removed quick-access cells are no longer available through supported container interfaces; the underlying legacy indices are only temporary safe storage for data that still needs to be migrated. Mods that implement entirely custom non-container screens may need their own UI compatibility.
