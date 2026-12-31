# Worlds Beyond: combined blacksmithing and race progression

## Combined blacksmithing
Real Forging owns metallurgy (material preparation, heating, forging and quenching). Conditional Worlds Beyond bridge recipes pass supported blades/tool heads to Overgeared, whose own hammering mini-game, quality roll and polishing remain authoritative. Final assembly remains an Overgeared recipe. Bronze is kept on its separate Real Forging path because this Overgeared profile has no matching bronze component.

The compatibility handler archives the exact source metallurgy tag under `WorldsBeyondMetallurgy` on a finished tool. It does not replace Overgeared's quality fields. Neither third-party JAR is bundled into Worlds Beyond.

## Fourteen playable races and branching evolution
Origins Forge owns the initial selection UI. Worlds Beyond replaces the standard `origins:origin` choices with Humans, Elves, Dwarves, Orcs, Beastfolk, Dragonborn, Fairies, Undead, Constructs, Sea Folk, Winged, Giant Descendants, Shadowborn and Demonborn.

Every player begins in the base form. Exactly four evolution milestones are available: floors 15, 30, 45 and 60. No race evolution occurs after floor 60, even when progressing to floor 100.

This is a branching tree, not a repeated linear menu. At every node, three ordinary child paths open; a fourth divine child is additionally visible only to a player with a compatible Divine Path patron. Choosing any child determines the next node's own choices at the next milestone. Choices are cumulative and determine the final form. The ordinary tree has 3, 9, 27 and 81 nodes across its four tiers, giving 81 ordinary final paths per race; patron-gated branches add further deity-specific paths. All race bonuses remain separate from Divine Path, combat-skill books and equipment.

Commands: `/worldsbeyond race list`, `/worldsbeyond race status`, `/worldsbeyond race choices`, `/worldsbeyond race evolve <branch_path>`, `/worldsbeyond race choose <race_id>`.

The generator creates a unique Origins form for every node, from the race catalogue and each full selected path. With three ordinary plus one patron-gated child per node, it generates 4,774 Origins definitions in total (14 starting forms plus 4,760 evolutionary forms).