# Generic weapon sheaths

Target: Minecraft 1.20.1, Forge 47.x, Curios 5.14.1+.

## What stays in the mod

- One wearable sheath item registered as `worldsbeyond:weapon_sheath`.
- Equip it in the Curios `back` slot.
- Press **H** or use `/worldsbeyond weapon toggle` to store the main-hand weapon or draw it again.
- The sheath stores the full weapon `ItemStack`, including durability, enchantments and item NBT.
- The back renderer draws the stored weapon's own item sprite and layers a 2D sheath rig over it.
- Eight generic 2D sheath profiles are generated: sword, greatsword, katana, dagger, polearm, trident, axe and bow.

## Weapon compatibility

Sheaths are independent of Worlds Beyond's removed personal divine-weapon system.

- Vanilla swords, axes, bows, crossbows and tridents are recognized by their item classes.
- Modded weapons are accepted when they expose a main-hand attack-damage attribute.
- The back-rig style is selected from common registry-name fragments (for example `katana`, `dagger`, `spear`, `halberd`, `greatsword`, `bow` or `axe`). Unknown modded weapons fall back to the standard sword rig.
- The actual modded weapon item remains stored as its original stack; Worlds Beyond does not replace it with a custom item or require Epic Fight / CompatLink.

## Boundaries

The sheath is a 2D back overlay, not a 3D scabbard model. Its eight-tick draw/sheathe transition is visual only; it does not animate the player's arm to the weapon. In-game placement, Curios synchronization and compatibility with specific third-party weapon renderers still need testing in Minecraft with the relevant mods installed.
