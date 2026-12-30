# Weapon sheaths and weapon durability

Target: Minecraft 1.20.1 Forge, Curios 5.14.1+.

## Sheaths

- Sheaths are worn in the Curios `back` slot.
- Press **H** or use `/worldsbeyond weapon toggle` to instantly store the main-hand weapon or draw it again.
- The full original `ItemStack` is saved, including damage, enchantments and item NBT.
- The first implementation intentionally has no custom textures, back renderer or draw/sheathe animations. Inventory icons temporarily reuse a vanilla leather icon.
- Twenty-four separately registered sheath materials are available: rawhide, leather, tanned leather, studded leather, wool, canvas, reinforced canvas, copper, bronze, chainmail, iron, gold, silver, steel, obsidian, amethyst, prismarine, scute, phantom membrane, quartz, diamond, netherite, echo crystal and dragon scale.
- Material recipes use vanilla ingredients only; no new mod dependencies are added.

## Combat durability

The requested 85% durability reduction is implemented as an 85% reduction in effective combat lifetime: before sheath protection, a successful weapon hit produces an average of 6.67 durability points of wear instead of the usual 1. The fractional part is saved on the weapon stack, preventing rounding exploits. A sheath reduces only this additional wear; its material multiplier ranges from 1.00 (rawhide) to 0.12 (dragon scale). Normal vanilla durability damage is not suppressed.

Weapons are recognized by vanilla weapon classes or a main-hand attack-damage attribute, so Simply Swords and other modded weapons do not require compile-time integrations.

## Sharpening

- Use the ordinary Minecraft grindstone block. Hold a damaged weapon in the main hand and right-click the grindstone.
- The weapon is fully repaired; there is no separate sharpening-stone item.
- The normal vanilla grindstone menu remains available when the player is not holding a recognized damageable weapon.
- Each weapon stack tracks how many times it has been sharpened.
- The cap is selected from 33 weapon profiles: the 15 Simply Swords archetypes, its Hammer and Dagger families, and 16 common Epic Fight weapon families. Each has its own cap (4–12 sharpenings); unknown modded weapons fall back to the generic sword profile.
- The item tooltip displays the current sharpening count and its profile limit.

## Validation boundary

This change is code-level implementation. Actual Forge/Curios gameplay, weapon hit events for each third-party weapon, and recipe loading still need verification in a Minecraft instance with the target modpack.
