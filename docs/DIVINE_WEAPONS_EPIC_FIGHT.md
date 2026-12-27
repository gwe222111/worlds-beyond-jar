# Divine weapons and Epic Fight integration

Target: Minecraft 1.20.1, Forge 47.x, Epic Fight 20.14.17+.

## Design rules

- Every deity in `DivineCatalog` has exactly one personal, equippable item in `DivineWeaponCatalog`.
- The older `*_relic` items remain untouched quest/lore artifacts. The new `*_divine_weapon` items are separate equipment.
- Worlds Beyond owns the weapon's identity, name, item stats, durability, acquisition and divine-patron association.
- Epic Fight owns attack animation execution, hitboxes/colliders, combat mode and weapon capability handling.
- EpicFight-Extra is an optional runtime addon that adds more animation content to Epic Fight. The supplied Extra Scythe preset carries an innate skill, so Hel and Mara use a separate neutral custom scythe type until a skill-free Extra animation adapter is verified.
- CompatLink is an optional runtime addon. A generated datapack mapping connects each item to its Epic Fight weapon type.
- No `innate_skills` are written into the custom Epic Fight types. Advanced techniques, stances, special moves and weapon mastery remain controlled by the player's skill books.
- Optional Epic Fight dependencies are not mandatory for the Worlds Beyond mod to load; the item registry and vanilla item behavior still exist.

## Weapon archetypes

The 65 weapon designs are currently grouped into basic Epic Fight-compatible archetypes. Every individual item has a separate registry ID, display name, model and detailed 64×64 pixel-art texture. The refreshed finish adds finer steel bevels, specular cutting edges, recessed fullers, leather grain, grip stitching, polished fittings, crystal facets and a deterministic maker's rune unique to the deity weapon. Its base and accent colours now follow the canonical pantheon palette (11 coherent families) with a small deity-specific variation, rather than unrelated random hues. The 64px texture resolution adds detail without changing the model's silhouette, length, display size or palm anchor. Weapon length and the original Epic Fight item-display transforms are preserved. The earlier uniform compaction also scaled the display translations, shifting the sprite pivot away from the palm; that is removed. Instead, the blade faces are narrower, crossguards are more restrained, leather grips and pommels are slimmer, and polearm shafts/axe hafts are reduced in thickness. This changes realistic width and thickness without shortening the overall weapon or moving its grip anchor. The type controls the baseline wield category, collider, neutral combo animation chain, armor negation, reach and archetype-specific impact response. Each generated item has its own Epic Fight swing-trail skin with a deity-tinted trail colour and weapon-length endpoints; bows and tridents explicitly select Epic Fight's `ranged` and `trident` renderers. Individual item capabilities carry the shared combat attributes while Java item properties preserve vanilla damage, speed and durability when Epic Fight is absent. The scythe type uses the Epic Fight spear-family neutral animations for now; it does not inherit the Extra preset's innate skill. Divine tridents also use the spear moveset for melee combat while retaining the vanilla TridentItem throwing behavior. Deity-specific supernatural effects will be developed as Divine Path abilities rather than hidden weapon innate skills. Weapon types also use Epic Fight's own `swing_sound` and `hit_sound` fields: sharp whooshes for swords and katanas, a heavier sweep for greatswords and axes, a short swish for daggers, a rod-like sweep for spears and staves, and distinct blade or blunt impact sounds on contact.

| Archetype | Epic Fight category | Base behavior |
|---|---|---|
| Sword | `sword` | One-handed neutral sword chain |
| Greatsword | `greatsword` | Two-handed heavy chain |
| Longsword | `longsword` | Two-handed longsword chain |
| Uchigatana | `uchigatana` | Two-handed katana chain |
| Tachi | `tachi` | Two-handed tachi chain |
| Spear | `spear` | Two-handed reach / thrust chain |
| Staff | `spear` | Neutral staff baseline using spear handling |
| Dagger | `dagger` | One-handed quick chain |
| Scythe | `spear` | Two-handed neutral polearm chain; no Extra innate skill |
| Axe | `axe` | One-handed heavy tool chain |
| Bow | `bow` | Native BowItem + Epic Fight ranged preset |
| Trident | `spear` | Native TridentItem throw + Epic Fight spear melee animations |

## All 65 personal weapons

| God | Deity ID | Archetype | Item ID |
|---|---|---|---|
| Скипетр молний | `zeus` | staff | `zeus_divine_weapon` |
| Копьё мудрости Паллада | `athena` | spear | `athena_divine_weapon` |
| Кровавый меч войны | `ares` | greatsword | `ares_divine_weapon` |
| Трезубец океанских глубин | `poseidon` | trident | `poseidon_divine_weapon` |
| Солнечный лук | `apollo` | bow | `apollo_divine_weapon` |
| Молот божественной кузни | `hephaestus` | axe | `hephaestus_divine_weapon` |
| Кадуцей ветров | `hermes` | staff | `hermes_divine_weapon` |
| Скипетр подземного царства | `hades` | staff | `hades_divine_weapon` |
| Посох трёх лун | `hecate` | staff | `hecate_divine_weapon` |
| Копьё Гунгнир | `odin` | spear | `odin_divine_weapon` |
| Мьёльнир | `thor` | axe | `thor_divine_weapon` |
| Клинок Брисингамен | `freya` | sword | `freya_divine_weapon` |
| Меч небесной клятвы | `tyr` | longsword | `tyr_divine_weapon` |
| Хофунд | `heimdall` | longsword | `heimdall_divine_weapon` |
| Посох обмана | `loki` | staff | `loki_divine_weapon` |
| Солнечный клинок | `baldr` | sword | `baldr_divine_weapon` |
| Коса вечной тьмы | `hel` | scythe | `hel_divine_weapon` |
| Посох солнечного диска | `ra` | staff | `ra_divine_weapon` |
| Клинок загробного суда | `anubis` | sword | `anubis_divine_weapon` |
| Скипетр магии жизни | `isis` | staff | `isis_divine_weapon` |
| Посох пустынной бури | `set` | staff | `set_divine_weapon` |
| Копьё небесного сокола | `horus` | spear | `horus_divine_weapon` |
| Посох древних знаний | `thoth` | staff | `thoth_divine_weapon` |
| Жезл небесной музыки | `hathor` | staff | `hathor_divine_weapon` |
| Топор речного крокодила | `sobek` | axe | `sobek_divine_weapon` |
| Кусанаги | `amaterasu` | uchigatana | `amaterasu_divine_weapon` |
| Клинок небесной бури | `susanoo` | tachi | `susanoo_divine_weapon` |
| Лунная катана | `tsukuyomi` | uchigatana | `tsukuyomi_divine_weapon` |
| Копьё Аме-но-Нубоко | `izanagi` | spear | `izanagi_divine_weapon` |
| Серп пограничья | `izanami` | dagger | `izanami_divine_weapon` |
| Посох девяти хвостов | `inari` | staff | `inari_divine_weapon` |
| Барабаны грома | `raijin` | staff | `raijin_divine_weapon` |
| Копьё ветров | `fuujin` | spear | `fuujin_divine_weapon` |
| Топор небесной кары | `perun` | axe | `perun_divine_weapon` |
| Посох Нави | `veles` | staff | `veles_divine_weapon` |
| Веретено судьбы | `mokosh` | dagger | `mokosh_divine_weapon` |
| Молот небесного кузнеца | `svarog` | axe | `svarog_divine_weapon` |
| Солнечный диск | `dazhbog` | trident | `dazhbog_divine_weapon` |
| Копьё ветров | `stribog` | spear | `stribog_divine_weapon` |
| Коса зимы | `mara` | scythe | `mara_divine_weapon` |
| Серповидный клинок весны | `yarilo` | tachi | `yarilo_divine_weapon` |
| Палица изобилия | `dagda` | axe | `dagda_divine_weapon` |
| Копьё ворона | `morrigan` | spear | `morrigan_divine_weapon` |
| Копьё непобедимого света | `lugh` | spear | `lugh_divine_weapon` |
| Рогатый посох природы | `cernunnos` | staff | `cernunnos_divine_weapon` |
| Жезл небесного закона | `jade_emperor` | staff | `jade_emperor_divine_weapon` |
| Копьё огненного острия | `nezha` | spear | `nezha_divine_weapon` |
| Трезубец морского дракона | `dragon_king` | trident | `dragon_king_divine_weapon` |
| Жуи Цзиньгу Бан | `sun_wukong` | staff | `sun_wukong_divine_weapon` |
| Тришул | `shiva` | spear | `shiva_divine_weapon` |
| Сударшана | `vishnu` | trident | `vishnu_divine_weapon` |
| Меч божественной победы | `durga` | greatsword | `durga_divine_weapon` |
| Топор устранения препятствий | `ganesha` | axe | `ganesha_divine_weapon` |
| Пернатое копьё ветров | `quetzalcoatl` | spear | `quetzalcoatl_divine_weapon` |
| Копьё солнечной войны | `huitzilopochtli` | spear | `huitzilopochtli_divine_weapon` |
| Обсидиановый клинок | `tezcatlipoca` | longsword | `tezcatlipoca_divine_weapon` |
| Жезл грозовых вод | `tlaloc` | staff | `tlaloc_divine_weapon` |
| Копьё победителя хаоса | `marduk` | spear | `marduk_divine_weapon` |
| Меч небесной любви и войны | `ishtar` | sword | `ishtar_divine_weapon` |
| Посох первозданных вод | `enki` | staff | `enki_divine_weapon` |
| Солнечный клинок правосудия | `shamash` | sword | `shamash_divine_weapon` |
| Крюк Манаиакалани | `maui` | axe | `maui_divine_weapon` |
| Посох вулканического пламени | `pele` | staff | `pele_divine_weapon` |
| Трезубец глубин | `tangaroa` | trident | `tangaroa_divine_weapon` |
| Копьё живого леса | `tane` | spear | `tane_divine_weapon` |

## Generated runtime resources

The deterministic generator `tools/generate_divine_weapons.py` reads the Java catalogs and produces:

- `assets/worldsbeyond/models/item/*_divine_weapon.json` — all 65 weapons use flat 2D generated item sprites, never 3D block geometry. Per-archetype third-person and first-person display transforms retain the original Epic Fight 1.20.1 weapon-model values; they are not uniformly scaled, because changing translation and scale together can pull the grip pivot out of the palm. Sword blades, guards, grips, pommels, axe heads and polearm shafts are narrowed directly in the sprite while preserving overall weapon length. Divine tridents also use a flat 2D sprite while keeping `TridentItem` throwing behavior.
- `assets/worldsbeyond/textures/item/*_divine_weapon.png` — individually coloured 64×64 Epic Fight-inspired pixel-art equipment sprites with 11 pantheon-coherent base palettes, per-deity colour variations, metallic facets, edge glints, leather grain, stitched grips, ornate guards, faceted patron gems and unique engraved deity runes.
- `assets/worldsbeyond/item_skins/*_divine_weapon.json` — 65 Epic Fight item-skin definitions with custom, deity-tinted swing trails. Bow and trident items use the dedicated Epic Fight `ranged` and `trident` renderers instead of the generic item-in-hand renderer.
- `weapon_sheath` — a Curios back-slot sheath item with a 64×64 leather-grain inventory icon. The back renderer now selects dedicated 64×64 2D rig art for sword, greatsword, katana/tachi, dagger, polearm, trident, axe and bow silhouettes, with distinct straps, throat plates, reinforcement bands and stitching. It can store one full weapon ItemStack (including enchantments, durability and NBT), render the matching rig on the player's back, and draw it with an eight-tick third-person transition. Press **H** or run `/worldsbeyond weapon toggle` with a sheath equipped; drawing requires an empty main hand.
- `assets/worldsbeyond/item_skins/*_divine_weapon.json` — 65 Epic Fight item-skin entries with deity-tinted swing trails and weapon-length endpoints; bows explicitly use the `ranged` renderer and tridents use the `trident` renderer so their two-handed draw and trident poses are retained.
- Weapon balance profiles define archetype-based armor negation, reach and durability: quick weapons trade impact for speed; greatswords and axes emphasize stagger/armor penetration; spears and scythes receive longer reach; staff impact remains blunt. Tooltips show type, attack damage, attack speed, armor negation, reach and remaining durability.
- `data/worldsbeyond/capabilities/weapons/*_divine_weapon.json`
- `data/worldsbeyond/capabilities/weapons/types/*.json` — includes archetype-specific Epic Fight swing and hit sounds (`swing_sound` / `hit_sound`) using native Epic Fight sound events; no custom audio files or mandatory Epic Fight dependency are added.
- `data/worldsbeyond/compatlink/mappings/divine_weapons.json`

The generator checks that the 65 weapon IDs match the 65 deity IDs exactly, validates all four hand-view transforms for every generated item model, requires an exact one-to-one set of 65 Epic Fight item skins, validates the bow/trident renderer choices, swing-trail endpoints and particles, and verifies all Epic Fight combat attributes. It also generates the reusable 2D sheath texture and item model. Gradle runs it before `processResources`.

## Acquisition

This change registers the personal weapons and provides a server-side accessor for the chosen patron's weapon stack. It does not silently grant the weapon on player level 75 or floor 75: the exact reward milestone needs to be tied to the intended progression event separately. Existing player patron selection, path favor and old quest relics are not reset.

## Validation boundary

The project build can validate Java compilation, item registration source, generated PNG/JSON resources, and that all deity IDs have a weapon. A real Forge test with Epic Fight, EpicFight-Extra and CompatLink installed is still required to confirm in-game held poses, attack animation execution, hitboxes and server/client reload synchronization.


## Revised physical silhouettes and grip alignment

- Extend blade silhouettes on ordinary swords, longswords, greatswords and katana/tachi profiles while moving the guard lower and lengthening the wrapped grip. Daggers retain a compact blade/handle ratio; polearms, scythes, bows and axes receive their own head/limb and shaft proportions.
- Rebuild Epic Fight third-person and first-person display transforms per archetype around the revised grip anchors. Left/right hand pairs use matched scale and translation values with mirrored rotations instead of inheriting oversized offsets from unrelated weapon classes.
- Add braided leather grip texture, brass pommel rivets, engraved guard details, segmented polearm collars and bow-limb inlays. All added marks are clipped to the sprite alpha silhouette.
- These are generated 2D item-sprite and display-transform revisions. Their final palm alignment and motion still need a real Minecraft + Epic Fight in-game check; the CI build does not prove runtime pose alignment.


## Hand placement correction

- Revert the earlier invented per-class offsets that had drifted away from the Epic Fight 1.20.1 reference item models. Sword and axe sprites use the vanilla handheld profile; dagger, greatsword, longsword, spear, uchigatana and tachi use the corresponding upstream Epic Fight 1.20.1 model display transforms.
- Staff, scythe and trident reuse the spear display baseline while retaining their own sprite profiles and item renderer choices. Bows keep the vanilla bow parent and handheld display baseline.
- Add generator checks that prevent ordinary swords, axes and bows from accidentally inheriting the dagger pose, and ensure the Epic Fight-specific archetypes keep their canonical profiles.
- Epic Fight's hand renderer attaches to the Tool_R / Tool_L armature joints and applies item-skin correction transforms before rendering the selected third-person item model. This is why the item-model display profile must match the sprite's physical grip point.
- In-game palm contact still needs direct visual confirmation in Minecraft with the target Epic Fight build; successful CI verifies generated resources and compilation, not the live hand pose.


## Full visual identity pass

- Every generated divine weapon keeps its own deity tint and now receives a pantheon heraldic mark drawn from one of 11 geometric motif families: Greek, Norse, Egyptian, Japanese, Slavic, Celtic, Chinese, Hindu, Aztec, Mesopotamian and Polynesian.
- Added separate back-rig silhouettes for eight practical carrying profiles. Katana saya, broad greatsword scabbards, short dagger sheaths, polearm retention straps, trident collars, axe head guards and bow slings no longer share one generic sheath overlay.
- The Curios renderer reads the stored weapon archetype and selects its matching sprite and silhouette dimensions, so short weapons, wide weapons and long weapons do not all render inside the same narrow rectangle.
- These are still flat 2D inventory/back sprites, not 3D scabbard meshes. The live player-back placement and draw animation need in-game visual review.

## Physical dimensions and in-use hitboxes

- The generated 64×64 sprite is fitted to a physical baseline for each weapon class, using the third-person model scale as the reference. Blade weapons keep the guard/grip anchor fixed while the exposed blade is resized; polearms are shortened around their normal two-hand grip point. The silhouette is also narrowed to avoid oversized flat blades.
- Dimensions below are realistic gameplay baselines in metres (approximately Minecraft blocks), not claims that every historical weapon had one exact standard size:

| Archetype | Overall length | Active strike length |
| --- | ---: | ---: |
| Dagger | 0.42 m | 0.30 m |
| One-handed sword | 0.84 m | 0.72 m |
| Axe | 0.82 m | 0.58 m |
| Longsword | 1.15 m | 0.88 m |
| Uchigatana | 1.20 m | 0.80 m |
| Tachi | 1.20 m | 0.95 m |
| Greatsword | 1.45 m | 1.10 m |
| Staff | 1.85 m | 0.85 m |
| Scythe | 2.00 m | 1.05 m |
| Trident | 2.00 m | 0.95 m |
| Spear | 2.15 m | 1.05 m |
| Bow | 0.85 m | Native ranged handling |

- Epic Fight 1.20.1 supports a collider override in each item capability. The generator now writes the matching collider to all melee entries in the 65-item catalog, including a dedicated trident collider instead of relying only on the shared spear type. Epic Fight's `size` tuple stores half-extents: the generator therefore writes half the physical strike length as `size[2]` and offsets the box by the same amount, so the active box runs from the grip joint to the tip rather than extending beyond it. Cross-section values are also half-width/half-height values. Collider cross-section, strike length and interpolation count are derived from the same dimension profile as the weapon type defaults.
- Swing-trail endpoints now terminate at the defined strike length. Generator validation compares each item's collider and trail against its physical profile, so a future texture, hitbox or trail edit cannot silently drift away from the others.
- The separate Forge reach attribute remains a balance value; it is not used as a substitute for the physical hitbox. The live combat feel, hand contact and collision accuracy still require an in-game Minecraft + Epic Fight check.


## Screenshot-referenced longsword pose
- Use the supplied Minecraft screenshot of the Rune Long Sword as the third-person visual reference: the right hand closes around the lower grip and the blade projects diagonally forward/down.
- Calibrate the longsword third-person Z rotation to +55° on the right and -55° on the left. Keep Epic Fight's existing translation and scale values unchanged; first-person display transforms, physical weapon dimensions, colliders, swing trails and attack animation data are not altered by this visual adjustment.
- The generator validates the mirrored 55° pose and equal left/right translations and scales. This is a source-level transform adjustment; actual wrist contact and animated pose still require checking in Minecraft with Epic Fight loaded.
