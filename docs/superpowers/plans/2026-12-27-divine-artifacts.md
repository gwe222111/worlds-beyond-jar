# Divine Artifacts Implementation Plan

> **For agentic workers:** Execute inline in the current GitHub feature branch. Steps use checkbox syntax.

**Goal:** Replace personal deity weapon rewards with one unique, eight-rank deity artifact tied to the selected patron.

**Architecture:** Reuse all 65 existing `*_relic` item IDs. A server-owned progression service grants/upgrades the selected deity's relic at every five-level milestone, while the item uses the existing patron ability pipeline on right-click. The artifact catalogue supplies unique identity/lore; generated item textures provide pantheon-specific iconography.

**Tech Stack:** Minecraft Forge 1.20.1, Java 17, Gradle, JUnit 5, GitHub Actions.

**Spec:** `docs/superpowers/specs/2026-12-27-divine-artifacts-design.md`

## Global Constraints
- Keep the branch `feature/epicfight-ars-nouveau-divine-compat`; do not merge PR #11.
- Keep the 65 existing `*_relic` registry IDs and the ten milestone artifact IDs.
- The Divine Path level cap remains 40; first relic rank at 5, then one rank every five levels, maximum rank 8.
- Do not restore divine weapons or weapon animation assets.
- Preserve player patron, attribute, favor, skill point and unlocked-node data.

## Review Focus
- Level jumps over multiple milestones grant only one item with the highest reached rank.
- Existing matching relic stacks are upgraded rather than duplicated.
- Full inventory safely drops the first awarded artifact.
- An artifact for a different patron cannot activate the selected patron's ability.
- Death/respawn preserves the granted artifact without leaving a duplicate death drop.

---

### Task 1: Artifact catalogue and progression reward service

**Files:**
- Create: `src/main/java/com/worldsbeyond/core/DivineArtifactCatalog.java`
- Create: `src/main/java/com/worldsbeyond/core/DivineArtifactSystem.java`
- Modify: `src/main/java/com/worldsbeyond/core/DivineProgress.java`
- Test: `src/test/java/com/worldsbeyond/core/DivineArtifactProgressionTest.java`

**Interfaces:**
- `DivineArtifactSystem.tierForLevel(int level)` returns 0 before level 5, otherwise `min(8, floor(level / 5))`.
- `DivineArtifactSystem.updateForProgress(ServerPlayer player)` awards/updates the selected deity relic on newly reached ranks.
- `DivineArtifactCatalog.byDeityId(String id)` returns the unique display name and lore for each of the 65 deities.

- [ ] Write JUnit tests for tier boundaries and complete 65-deity catalogue coverage.
- [ ] Run `./gradlew test` and confirm RED before production implementation.
- [ ] Implement the catalogue, reward service, and hooks for patron selection, training level-up, max-progress test command, login and respawn.
- [ ] Run `./gradlew test` and confirm GREEN.

### Task 2: Artifact item interaction and power scaling

**Files:**
- Modify: `src/main/java/com/worldsbeyond/core/ArtifactItem.java`
- Modify: `src/main/java/com/worldsbeyond/core/DivineSkillIntegrations.java`
- Modify: `src/main/java/com/worldsbeyond/core/DivineSkillCommands.java`

- [ ] Show the unique name, lore, artifact tier, next milestone, and existing patron ability in the tooltip.
- [ ] Activate the selected patron ability on right-click only when the held relic matches the selected deity and the awakening node is unlocked.
- [ ] Add `/worldsbeyond artifact status` and `/worldsbeyond artifact claim`.
- [ ] Scale ability duration, power, area and cooldown using artifact tier without removing skill-tree upgrades.
- [ ] Run `./gradlew test build`.

### Task 3: Original artifact visuals and resource validation

**Files:**
- Modify: `build.gradle`
- Modify: `src/main/resources/assets/worldsbeyond/models/item/*_relic.json` (65 models)
- Modify: `src/main/resources/assets/worldsbeyond/lang/ru_ru.json`
- Create: `docs/DIVINE_ARTIFACTS.md`

- [ ] Add all 65 divine relics to the generated item texture pipeline with pantheon-specific colours and individual motifs.
- [ ] Point each existing item model at its generated Worlds Beyond texture.
- [ ] Give all 65 items unique Russian names.
- [ ] Run JSON validation and `./gradlew test build`; verify the produced JAR artifact in GitHub Actions.

## Final checks
- Confirm all 65 deity relic IDs still register and each canonical deity has exactly one artifact definition.
- Confirm no divine weapon registrations or assets were reintroduced.
- Confirm PR #11 remains draft/open/unmerged.
- In-game activation, Curios compatibility, and visual inspection remain explicitly unverified until tested in Minecraft.
