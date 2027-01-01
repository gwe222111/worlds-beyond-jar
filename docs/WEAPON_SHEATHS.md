# Weapon sheaths and weapon durability

Target: Minecraft 1.20.1 Forge, Curios 5.14.1+.

## Sheaths

- Sheaths are worn in the existing Curios `body` slot. The legacy `back` item tag is retained temporarily so previously equipped sheaths remain recoverable; `canEquip` now rejects new back-slot equips. No new Curios slots are registered.
- Press **H** or use `/worldsbeyond weapon toggle` to instantly store the main-hand weapon or draw it again.
- The full original `ItemStack` is saved, including damage, enchantments and item NBT.
- Permanent sheaths use generated **64×64** pixel-art textures with a fitted silhouette for each weapon category and a palette/texture for each material. Blade scabbards vary in length, taper and curvature (including the katana, cutlass and rapier); greatswords have broader padded cases; axes and hammers have head hoods joined to haft sleeves; polearms have long sleeves with shaped head covers; the scythe, glaive and trident have dedicated curved or forked hoods; the bow and crossbow use shaped travel cases; chakrams use a round carrier; flails use a head pouch and handle sleeve; whips are coiled in an oval roll; and fist weapons use a broad padded carrier. Sprites include a soft cast shadow, dark silhouette contour, raised bevels, metallic throat and end caps, angled retaining straps, stitches, rivets, embossed details, grain/weave/scale texture and controlled highlights. The disposable paper wrap has its own folded 64×64 parchment texture with shadow, folds, twine and a wax seal. There is no custom body renderer or draw/sheathe animation yet.
- Every weapon category has its own sheath for all 44 materials: 33 × 44 = **1,452 permanent variants**. The generic one-size-fits-all permanent sheath has been removed.
- Permanent sheaths only accept their matching weapon category. For example, a dagger sheath cannot store a greatsword.
- One extra disposable paper sheath is crafted from a single sheet of paper. It accepts any recognized weapon, provides no cleaning, potion storage or wear reduction, and is destroyed when the weapon is drawn.
- Each permanent sheath recipe uses the actual weapon as a reusable pattern, plus a unique material token, Weavers Paradise cotton cloth, a wooden support stick and string. The weapon is returned to the grid unchanged. The crafted insert keeps its Weavers Paradise quality (0–10).
- Press **H** or use `/worldsbeyond weapon toggle` to store/draw the main-hand weapon.
- Press **K** or use `/worldsbeyond weapon menu` to open the sheath's four potion cells and status panel.
- The four potion cells accept potion items. Each cell stores 16–64 potions depending on the sheath material (rawhide = 16; ExtraBotany Orichalcos = 64).
- Potion stacks are saved in the equipped Curios sheath NBT and survive closing the screen, changing dimensions and reconnecting.

### Themed material families

- **Eternal Tales (4):** Pyronzyte, Amber, Ancienzyte and Basalt Fiber.
- **Dungeons & Combat (3):** Bronze, Cursed Silk and Crimson.
- **Iron's Spellbooks (9):** one sheath for each school — Fire, Ice, Lightning, Holy, Ender, Blood, Evocation, Nature and Eldritch.
- **Botania (2):** Manasteel and Terrasteel.
- **ExtraBotany (2):** Photonium and Orichalcos.

Optional-mod recipes are wrapped in Forge `mod_loaded` conditions, so a recipe is skipped when its source mod is absent. None of these integrations adds a mandatory dependency.

### Magical bonuses

When a matching sheath is equipped in the body slot and Iron's Spellbooks is loaded, its bonus is applied as a transient player attribute modifier. The modifier is removed when the player changes or removes the sheath.

- The nine school sheaths each grant **+7%** to the matching Iron's Spellbooks school spell power.
- Botania Manasteel grants **+0.10 mana regeneration**; Terrasteel grants **+4% general spell power**.
- ExtraBotany Photonium grants **+5% cast-time reduction**; Orichalcos grants **+50 maximum mana**.

Botania and ExtraBotany use mana/relic affinity concepts rather than Iron's Spellbooks-style spell schools, so their two variants provide general mana/casting synergies instead of pretending they are additional spell schools.

### Sheath status panel

When a sheath is equipped, a compact HUD panel appears directly above the hotbar. It shows the four potion item icons and counts, carried arrows/bolts, stored weapon durability wear, weapon grime, fabric grime and cloth quality. The panel hides automatically when the sheath is removed.


The K / `/worldsbeyond weapon menu` panel shows the four potion compartments, their per-cell capacity, carried arrow/bolt count, the loaded-projectile count for vanilla crossbows, weapon dirt, cloth dirt and the selected god artifact's remaining ability cooldown. The complete original weapon ItemStack is stored in sheath NBT, preserving enchantments, durability, crossbow loaded-projectile state and mod-owned NBT (including reload data stored by a ranged-weapon mod). Arrows remain in the player's inventory while the weapon is stored, so they are available again when it is drawn.

## Cloth condition and weapon cleanliness

Weapons carried in the player's inventory without being stored in a sheath gain one dirt point every 1,200 ticks and lose one durability point every 12,000 ticks. Dirt ranges from 0 to 100. Every successful combat hit adds more dirt; the dirt multiplier increases additional combat wear from 1.0x (clean) to 1.75x (fully dirty).

Stowing a dirty weapon cleans it only when the sheath cloth is below 100 dirt. The grime transfers to the cloth insert. The insert also gains one dirt point per in-game day while worn. Once cloth dirt reaches 100, it can no longer clean weapons: weapons stowed in it remain dirty. Replace the cloth by crafting the sheath with one Weavers Paradise textile: cotton, silk, wool or jeans cloth. Its quality (0–10) is saved in the sheath; higher quality slows grime buildup (one dirt point per 1–3 in-game days). The dynamic replacement recipe preserves the sheath material, stored weapon and potion cells while resetting cloth dirt to zero.

## Combat durability

The requested 85% durability reduction is implemented as an 85% reduction in effective combat lifetime: before sheath protection, a successful weapon hit produces an average of 6.67 durability points of wear instead of the usual 1. The fractional part is saved on the weapon stack, preventing rounding exploits. A sheath reduces only this additional wear; its material multiplier ranges from 1.00 (rawhide) to 0.08 (ExtraBotany Orichalcos). Normal vanilla durability damage is not suppressed.

Weapons are recognized by vanilla weapon classes or a main-hand attack-damage attribute, so Simply Swords and other modded weapons do not require compile-time integrations.

## Sheath wear, repair and reinforcement

- A permanent sheath gains structural wear during successful weapon hits. Material quality and reinforcement level reduce how quickly it wears.
- Structural condition appears in the sheath tooltip as condition and wear from 0 to 100. At 100 wear, the sheath still stores weapons and potion cells, but its combat-wear protection is disabled.
- Repair at an anvil with leather, string or one Weavers Paradise cloth. Each repair restores up to 35 condition points and preserves the stored weapon, potion compartments, textile quality and specialization.
- Install the paired compact-weapon mount at an anvil with a dedicated **Sheath Pairing Mount** item (crafted from two iron nuggets, two leather and one string); the upgrade costs 4 experience levels and is available only on permanent sheaths. The second loop accepts compatible daggers, knives/kunai and sais.
- Reinforce at an anvil in three stages: iron ingot (level I), diamond (level II), netherite ingot (level III). Each level slows sheath wear and improves weapon-wear mitigation.
- A sheath can have one special specialization. Apply it at an anvil; specializations are stored on the existing item stack, so the 1,452 weapon/material variants and paper wrap remain unchanged. Specializations and upgrades show an enchantment glint.

## Special sheath specializations

- **Runic** — apply an echo shard. The sheath prevents carried weapons from accumulating grime and cleans the weapon when it is stored without transferring the grime to the textile.
- **Cursed** — apply a wither rose. While worn, it grants Strength I but also Hunger I.
- **Royal** — apply a gold block. It reduces additional combat wear by a further 25% and adds up to 16 items to each potion compartment, up to the normal 64-item cap. It also slows structural sheath wear.
- **Elemental** — apply one catalyst to choose an element: blaze powder for Fire (burns the target), packed ice for Ice (Slowness), lightning rod for Lightning (Glowing), or moss block for Nature (Poison). Effects trigger on a successful weapon hit.

## Sharpening

- Use the ordinary Minecraft grindstone block. Hold a damaged weapon in the main hand and right-click the grindstone.
- The weapon is fully repaired; there is no separate sharpening-stone item.
- The normal vanilla grindstone menu remains available when the player is not holding a recognized damageable weapon.
- Each weapon stack tracks how many times it has been sharpened.
- The cap is selected from 33 weapon profiles: the 15 Simply Swords archetypes, its Hammer and Dagger families, and 16 common Epic Fight weapon families. Each has its own cap (4–12 sharpenings); unknown modded weapons fall back to the generic sword profile.
- The item tooltip displays the current sharpening count and its profile limit.

## Validation boundary

This is a code-level implementation. The Forge build and tests must still be checked in CI, and actual Forge/Curios gameplay, third-party spell attributes, optional recipe IDs and all recipes still need verification in a Minecraft instance with the target modpack.


## Weapon fit and disposable wrap

The permanent sheath matrix is generated from the 33 registered weapon profiles and 44 material profiles. Each pair gets its own registered item ID, recipe, translation and Curios body-slot entry. The 44 existing materials are retained, including the optional Eternal Tales, Dungeons & Combat, Iron's Spellbooks, Botania and ExtraBotany variants. The matrix therefore contains 33 × 44 = 1,452 permanent items.

A permanent sheath is made by placing the actual weapon, a unique token for the selected sheath material, Weavers Paradise cotton cloth, leather and string in a crafting grid. The dynamic recipe recognizes the weapon category through the same registry-name classifier used by weapon durability and sharpening, produces the matching sheath, and returns the original weapon to the same grid slot unchanged, including enchantments, durability and NBT. Each of the 44 material recipes uses a unique ingredient so recipes cannot overlap. The disposable paper sheath is the exception: it can wrap any recognized weapon, but cannot clean it, hold potions or grant material bonuses. The paper wrap remains equipped while the weapon is stored and is consumed when the weapon is drawn.
