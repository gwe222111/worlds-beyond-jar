# Worlds Beyond: combined blacksmithing and race progression

## Combined blacksmithing
Real Forging owns metallurgy (material preparation, heating, forging and quenching). Conditional Worlds Beyond bridge recipes pass supported blades/tool heads to Overgeared, whose own hammering mini-game, quality roll and polishing remain authoritative. Final assembly remains an Overgeared recipe. Bronze is kept on its separate Real Forging path because this Overgeared profile has no matching bronze component.

The compatibility handler archives the exact source metallurgy tag under \`WorldsBeyondMetallurgy\` on a finished tool. It does not replace Overgeared's quality fields. Neither third-party JAR is bundled into Worlds Beyond.

## Fourteen playable races
Origins Forge owns the initial selection UI. Worlds Beyond replaces the standard \`origins:origin\` choices with Humans, Elves, Dwarves, Orcs, Beastfolk, Dragonborn, Fairies, Undead, Constructs, Sea Folk, Winged, Giant Descendants, Shadowborn and Demonborn.

Every player begins in the base form. Exactly four evolutions are offered, on floors 15, 30, 45 and 60. No further race evolutions occur after floor 60, even when progressing to floor 100. At each milestone, the player picks one of three standard branches. A fourth branch is available only for compatible Divine Path patrons. Choices from previous milestones are retained and their passive bonuses stack. Race progression does not replace the Divine Path, skill books or equipment.

Commands: \`/worldsbeyond race list\`, \`/worldsbeyond race status\`, \`/worldsbeyond race choices\`, \`/worldsbeyond race evolve <branch_id>\`, \`/worldsbeyond race choose <race_id>\`.

The build generates base Origins entries and all hidden evolutionary forms from \`data/worldsbeyond/races/catalog.json\`.
