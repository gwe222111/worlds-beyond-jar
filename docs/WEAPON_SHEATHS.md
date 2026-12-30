# Weapon sheaths and weapon durability

Target: Minecraft 1.20.1 Forge, Curios 5.14.1+.

## Sheaths

- Sheaths are worn in the existing Curios `back` slot. No new Curios slots are registered.
- Press **H** or use `/worldsbeyond weapon toggle` to instantly store the main-hand weapon or draw it again.
- The full original `ItemStack` is saved, including damage, enchantments and item NBT.
- The system intentionally has no custom sheath textures, back renderer or draw/sheathe animations. Inventory icons use a vanilla leather icon.
- There are now 44 registered sheath materials: the original 24 general materials plus 20 themed materials.

### Themed material families

- **Eternal Tales (4):** Pyronzyte, Amber, Ancienzyte and Basalt Fiber.
- **Dungeons & Combat (3):** Bronze, Cursed Silk and Crimson.
- **Iron's Spellbooks (9):** one sheath for each school — Fire, Ice, Lightning, Holy, Ender, Blood, Evocation, Nature and Eldritch.
- **Botania (2):** Manasteel and Terrasteel.
- **ExtraBotany (2):** Photonium and Orichalcos.

Optional-mod recipes are wrapped in Forge `mod_loaded` conditions, so a recipe is skipped when its source mod is absent. None of these integrations adds a mandatory dependency.

### Magical bonuses

When a matching sheath is equipped in the back slot and Iron's Spellbooks is loaded, its bonus is applied as a transient player attribute modifier. The modifier is removed when the player changes or removes the sheath.

- The nine school sheaths each grant **+7%** to the matching Iron's Spellbooks school spell power.
- Botania Manasteel grants **+0.10 mana regeneration**; Terrasteel grants **+4% general spell power**.
- ExtraBotany Photonium grants **+5% cast-time reduction**; Orichalcos grants **+50 maximum mana**.

Botania and ExtraBotany use mana/relic affinity concepts rather than Iron's Spellbooks-style spell schools, so their two variants provide general mana/casting synergies instead of pretending they are additional spell schools.

### Modularity status

The sheath materials carry a quality-based module-capacity value (one, two or three) for the planned artifact, potion and quiver modules. Installing/removing those three modules is not yet wired into gameplay; no extra Curios slots have been added.

## Combat durability

The requested 85% durability reduction is implemented as an 85% reduction in effective combat lifetime: before sheath protection, a successful weapon hit produces an average of 6.67 durability points of wear instead of the usual 1. The fractional part is saved on the weapon stack, preventing rounding exploits. A sheath reduces only this additional wear; its material multiplier ranges from 1.00 (rawhide) to 0.08 (ExtraBotany Orichalcos). Normal vanilla durability damage is not suppressed.

Weapons are recognized by vanilla weapon classes or a main-hand attack-damage attribute, so Simply Swords and other modded weapons do not require compile-time integrations.

## Sharpening

- Use the ordinary Minecraft grindstone block. Hold a damaged weapon in the main hand and right-click the grindstone.
- The weapon is fully repaired; there is no separate sharpening-stone item.
- The normal vanilla grindstone menu remains available when the player is not holding a recognized damageable weapon.
- Each weapon stack tracks how many times it has been sharpened.
- The cap is selected from 33 weapon profiles: the 15 Simply Swords archetypes, its Hammer and Dagger families, and 16 common Epic Fight weapon families. Each has its own cap (4–12 sharpenings); unknown modded weapons fall back to the generic sword profile.
- The item tooltip displays the current sharpening count and its profile limit.

## Validation boundary

This is a code-level implementation. The Forge build and tests must still be checked in CI, and actual Forge/Curios gameplay, third-party spell attributes, optional recipe IDs and all recipes still need verification in a Minecraft instance with the target modpack.
