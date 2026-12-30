# Совместимость плащей и температурной системы

## Curios и Capes & Cloaks

Worlds Beyond добавляет отдельный слот `worldsbeyond_cloak` с собственным значком. Валидатор принимает обычные плащи и мантии из namespace `capesandcloaks`.

Планерные варианты не переносятся в отдельный Curios-слот. Они остаются в нагрудном слоте, чтобы Capes & Cloaks сохранял нативный полёт и использование фейерверков. Тепловой профиль применяется непосредственно к предмету в нагрудном слоте через Forge `LivingEquipmentChangeEvent`; если версия мода оставляет базовый registry ID у планера, он автоматически сохраняет профиль исходного плаща.

Косметические плащи в Curios используют приоритет: слот Worlds Beyond, официальный `body`, затем другие Curios-слоты. Предмет в нагрудном слоте имеет приоритет над косметическими плащами. Одновременно действует только один профиль — сопротивления никогда не суммируются.

## Индивидуальные профили 28 плащей

Проценты ниже — отдельные значения сопротивления холоду и жаре для Cold Sweat. Четыре варианта внешнего вида Shadow Cloak и три образа Wayward Cloak являются визуальными вариантами, поэтому используют профиль своей базовой модели.

| Плащ | Холод | Жара |
|---|---:|---:|
| Shadow Cloak | 18% | 10% |
| Mirage Cloak | 14% | 14% |
| Wayward Cloak | 16% | 18% |
| Dread Cloak | 7% | 22% |
| Inkblot Cloak | 11% | 16% |
| Eclipse Cloak | 16% | 13% |
| Raven Cloak | 20% | 8% |
| Ronin Cloak | 12% | 17% |
| Spider Cloak | 10% | 15% |
| Viper Cloak | 6% | 21% |
| Runic Cloak | 21% | 9% |
| Desert Wanderer's Cloak | 5% | 22% |
| Horizon Cloak | 13% | 15% |
| King's Cloak | 20% | 12% |
| Crimson King's Cloak | 14% | 19% |
| Commander's Cloak | 17% | 12% |
| Burgundy Commander's Cloak | 15% | 18% |
| Knight's Mantle | 8% | 8% |
| Silver Knight's Mantle | 10% | 12% |
| Cowboy Cloak | 11% | 20% |
| Wizard's Cloak | 19% | 15% |
| Elven Cloak | 21% | 8% |
| Ascetic's Cloak | 20% | 9% |
| Shellguard Cloak | 22% | 11% |
| Zenith Cloak | 12% | 21% |
| Mentor's Cloak | 18% | 13% |
| Traveler's Cloak | 12% | 12% |
| Umbral Coat | 17% | 17% |

Профили сбалансированы по назначению и не дают более 22% защиты от одного типа температуры. Неизвестные новые плащи получают скромный резервный профиль 10% / 10%, а не сильный бонус по случайному совпадению в названии. Все планерные версии наследуют профиль соответствующего базового дизайна. Crown, hat, turban и scarf не считаются плащами и не получают этот эффект.

## Cold Sweat

Cold Sweat остаётся необязательной зависимостью. Когда мод установлен, Worlds Beyond выдаёт два временных атрибута:

- `cold_sweat:freezing_point` — отрицательный сдвиг порога замерзания;
- `cold_sweat:burning_point` — положительный сдвиг порога перегрева.

Curios сообщает об изменении косметической экипировки. Forge `LivingEquipmentChangeEvent` обновляет температурные бонусы при надевании и снятии плаща в нагрудном слоте. Дополнительная сверка раз в секунду служит резервом для входа в мир, возрождения и нестандартных изменений инвентаря.

Подсказка предмета показывает точные проценты защиты от холода и жары, только если Cold Sweat установлен. Изменения используют постоянные UUID модификаторов, не складывают бонусы и снимают свои эффекты, когда подходящий плащ убран.

## Проверки перед выпуском

- Проверить все 28 профилей автоматическими тестами.
- Проверить в игре обычный плащ в `worldsbeyond_cloak` и штатном `body`.
- Проверить планерные варианты в нагрудном слоте: раскрытие крыльев, полёт, ускорение фейерверком, посадку и снятие.
- Убедиться, что подсказки показывают профиль конкретного названия плаща.
- Проверить, что два плаща не складывают сопротивления и нагрудный плащ имеет приоритет.
- Проверить вход, смерть/возрождение и выход из мира: временные атрибуты не должны оставаться.


## Гардероб внешности

Гардероб открывается клавишей **J**. Он перечисляет только обычные плащи Capes & Cloaks, уже находящиеся в основном инвентаре или Curios; нагрудный слот никогда не сканируется, чтобы не задеть планерную трансформацию. При выборе плащ перемещается в нативный Curios-слот `body`, который использует физика ткани Capes & Cloaks. Такой предмет помечается как косметический: в `body` он не даёт температурных бонусов. Если его позже надеть в функциональный слот Worlds Beyond или нагрудник, его профиль и подкладка работают как обычно. Предыдущий образ возвращается в инвентарь. Кнопка снятия образа очищает этот слот. Планерные плащи не предлагаются гардеробом и продолжают работать из нагрудного слота. Переключение внешности не изменяет идентификатор предмета, его прочность или пришитую подкладку.

## Тканевые подкладки и качество

Worlds Beyond сохраняет восемь основных подкладок: хлопковую, шерстяную, шёлковую, проклятую, морскую, штормовую, живого древа и ихора. К ним добавлены три исходные интеграции — Botania, ExtraBotany и Iron’s Spells ’n Spellbooks — восемь продвинутых специализаций из Dungeons & Combat, Eternal Tales, Botania и Iron’s Spells, а также пять новых ветвей: Frostbound, Pyrebound, Eldritch, Elementium и Shadowium. Всего это 13 дополнительных подкладок. Рецепты появляются только при наличии соответствующих модов:

| Подкладка | Материалы и условие |
|---|---|
| Хлопковая | Cotton Cloth / Cotton Cloth Block + нить + кожа; Weavers Paradise |
| Шерстяная | Wool Cloth / Wool Cloth Block + нить + кожа; Weavers Paradise |
| Шёлковая | Silk Cloth / Silk Cloth Block + нить + золотой самородок; Weavers Paradise |
| Проклятая | Шёлк + Cursed Silk + Cursed Soul; Weavers Paradise и Dungeons & Combat |
| Морская | Шёлк + Sea Prism + раковина наутилуса; Weavers Paradise и Eternal Tales |
| Штормовая | Шерсть + Storm Emblem + Sea Prism; Weavers Paradise и Eternal Tales |
| Живого древа | Хлопок + Livetree Sawdust + Storm Emblem; Weavers Paradise и Eternal Tales |
| Ихора | Шёлк + Ichor + Dark Ichor + Pyronzyte Ingot; Weavers Paradise и Eternal Tales |

Чтобы пришить подкладку, подойди к Clothcrafting Station Weavers Paradise, присядь и нажми ПКМ. Откроется обычная сетка 3×3 в режиме шитья: положи в неё один плащ Capes & Cloaks и одну подкладку. Более высокая ступень заменяет предыдущую; подкладка той же ступени может улучшить качество. При замене прежняя подкладка возвращается в сетку как остаток рецепта с исходным качеством и источником. Результат — тот же предмет плаща с исходной прочностью, зачарованиями, окраской и NBT плюс данными новой подкладки. Планерные плащи тоже могут иметь подкладку — они остаются в нагрудном слоте.

Качество ткани переносится из NBT именно предметов ткани Weavers Paradise (`*_cloth` и `*_cloth_block`), поэтому случайные поля качества у кожи, нитей или материалов других модов не влияют на результат. Поле `quality` использует шкалу 0–10: каждые два пункта дают одну звезду, поэтому `quality: 10` означает пять звёзд. Дополнительно поддерживаются вложенные поля `WeavingQuality` / `fabric_quality`, нормализованные значения 0–1, проценты 0–100 и отдельные поля `stars` / `rating` со шкалой 1–5. При нескольких тканевых ингредиентах берётся лучшее найденное качество; если оценка ткани отсутствует, подкладка получает базовые 65%. Источник качества и ранг показываются в подсказке. Множитель качества растёт от 0,65× до 1,40×. Итоговое сопротивление каждого типа температуры ограничено 32%; бонусы разных надетых плащей не складываются.

Профиль подкладки прибавляется к индивидуальному профилю конкретного плаща и действует через Cold Sweat. Без Cold Sweat предметы, рецепты и сохранение подкладок остаются доступны, но температурные атрибуты не применяются.


## Дополнительные подкладки: Botania, Dungeons & Combat, Eternal Tales и Iron’s Spells

К восьми базовым подкладкам добавлены ещё тринадцать независимых специализаций. Рецепты появляются только при наличии Weavers Paradise и указанного мода; обязательные зависимости мода не меняются.

| Подкладка | Материалы и условие |
|---|---|
| Маны и Живого леса (Botania) | Silk Cloth / Silk Cloth Block + Mana Pearl + Pixie Dust + Terrasteel Ingot + Mana String; Botania |
| Астральная (ExtraBotany) | Silk Cloth / Silk Cloth Block + Spirit Fragment + Orichalcos Ingot + Photonium Ingot + Gaia Quartz; ExtraBotany |
| Арканная (Iron’s Spells) | Silk Cloth / Silk Cloth Block + Arcane Cloth + Arcane Essence + Amethyst Shard + Glow Ink Sac; Iron’s Spells ’n Spellbooks |
| Кровавая (Dungeons & Combat) | Silk Cloth / Silk Cloth Block + Crimson Ingot + Blood Vial + Divine Blood Vial + Netherite Scrap; Dungeons & Combat |
| Эбеновая (Dungeons & Combat) | Silk Cloth / Silk Cloth Block + Ebony Ingot + Fractured Soul + Cursed Soul + Echo Shard; Dungeons & Combat |
| Пиронзитовая (Eternal Tales) | Silk Cloth / Silk Cloth Block + Pyronzyte Ingot + Flame Sphere + Storm Emblem + Blaze Powder; Eternal Tales |
| Духа Гайи (Botania) | Silk Cloth / Silk Cloth Block + Gaia Spirit Ingot + Terrasteel Ingot + Pixie Dust + Mana Pearl; Botania |
| Кровавой руны (Iron’s Spells) | Silk Cloth / Silk Cloth Block + Arcane Cloth + Arcane Ingot + Blood Rune + Arcane Essence; Iron’s Spells ’n Spellbooks |
| Вечной мерзлоты (Iron’s Spells) | Silk Cloth / Silk Cloth Block + Ice Rune + Frozen Bone + Permafrost Shard + Blue Ice; Iron’s Spells ’n Spellbooks |
| Пирия (Iron’s Spells) | Silk Cloth / Silk Cloth Block + Fire Rune + Cinder Essence + Pyrium Ingot + Blaze Powder; Iron’s Spells ’n Spellbooks |
| Эльдрическая (Iron’s Spells) | Silk Cloth / Silk Cloth Block + Magic Cloth + Eldritch Manuscript + Ancient Debris + Echo Shard; Iron’s Spells ’n Spellbooks |
| Элементиевая (Botania) | Silk Cloth / Silk Cloth Block + Elementium Ingot + Dragonstone + Pixie Dust + Mana Pearl; Botania |
| Шадоувиумовая (ExtraBotany) | Silk Cloth / Silk Cloth Block + Shadowium Ingot + Spirit Fuel + Echo Shard + Amethyst Shard; ExtraBotany: Reburn |

Подкладки не являются простыми цветовыми вариантами. Кровавая специализируется на уроне и жаростойкости; эбеновая — на броне и твёрдости; пиронзитовая — на жаростойкости и атаке; Дух Гайи — на защите; Кровавая руна — на смешанном арканном усилении. Вечная мерзлота — холод и броня; Пирий — огонь и атака; Эльдрическая — сбалансированная магическая сила; Элементиевая — живой металл и стойкость; Шадоувиумовый слиток — теневой урон и твёрдость. Каждый тип остаётся отдельной ступенью с собственными бонусами и рецептом.

Все дополнительные подкладки читают качество базовой ткани Weavers Paradise. Для каждого рецепта качество берётся только из хлопковой/шерстяной/шёлковой ткани или её блока, а не из дорогих реагентов. Поэтому редкие материалы задают специализацию, а качество ткани — силу получаемой версии. При отсутствии числовой оценки используется безопасная базовая оценка 65%.

Всего доступна **21 подкладка**: 8 базовых и 13 дополнительных специализаций. Все прежние 16 порядковых значений сохранены, а пять новых ступеней добавлены только в конец списка (индексы 16–20). Поэтому старые плащи с уже пришитыми подкладками продолжают загружаться по прежним номерам; новые версии дополнительно используют стабильный `TierId` и `SchemaVersion`. На плаще одновременно хранится одна подкладка: более высокая ступень заменяет предыдущую, а та же ступень может заменить её только при лучшем качестве. Сохранение теперь записывает стабильный ID подкладки и версию данных, одновременно оставляя старое числовое поле для совместимости; если ID отсутствует в старом сохранении, используется прежний порядковый номер.

### Снятие и повторный пошив

Подкладку можно вернуть, не уничтожая плащ и качество ткани. На Clothcrafting Station открой режим шитья через **Shift+ПКМ**, положи плащ с подкладкой и ножницы. Результат — исходный плащ без подкладки; сама подкладка возвращается в сетку как остаток рецепта, сохраняя свой тип, качество и источник. Ножницы остаются в сетке и теряют 1 единицу прочности за разборку. После этого можно изготовить другую специализацию или улучшенную по качеству версию.


## Боевые показатели плащей

Все 28 известных моделей плащей получают собственный небольшой профиль: дополнительный урон, защиту (броню) и, у отдельных тяжёлых моделей, твёрдость брони. Профиль отображается в подсказке предмета и применяется как временные атрибуты только пока плащ функционально надет. Неизвестные новые модели получают скромный резервный профиль.

Подкладка добавляет к базовым характеристикам плаща собственный набор боевых бонусов. Тип ткани задаёт специализацию: шёлк и проклятый шёлк усиливают урон, шерсть и живое древо ориентированы на защиту, штормовая и морская ткани дают смешанный вариант, а ихор сочетает высокий урон с защитой. Температурные бонусы подкладки сохраняются.

Качество влияет на все бонусы подкладки единым множителем от 0,65× до 1,40×. Шкала Weavers Paradise 0–10 переводится в 0–1 (10 = пять звёзд); отдельные поля рейтинга 1–5, доля качества 0–1 и проценты 0–100 также распознаются. Пять звёзд дают максимальный множитель 1,40×. Подсказка и сообщение при пришивании показывают процент качества, звёздный ранг и источник данных.

Парсер различает единицы измерения: `5%` и поле `quality_percent: 5` означают 5%, а не пять звёзд; `4/5`, `4 stars`, `★★★★☆` и десятичные значения с запятой поддерживаются. Число `quality: 10` из Weavers Paradise означает пять полных звёзд, а не 10%. Это не меняет уже пришитые подкладки: их сохранённое значение остаётся нормализованным числом 0–1.

Одновременно активен только один плащ: нагрудный (в том числе планерный) имеет приоритет, затем слот Worlds Beyond, далее штатный Curios body и другие слоты. Косметический образ, помеченный гардеробом, не даёт урон, защиту или температурные бонусы. Все эффекты снимаются при снятии плаща и при выходе игрока.


## Трёхэтапное изготовление плащей на одной станции

Для всех этапов используется один и тот же блок Weavers Paradise Clothcrafting Station. Обычный ПКМ сохраняет штатную мини-игру качества ткани; Shift+ПКМ открывает режим шитья с сеткой 3×3:

1. Сначала игрок производит ткань на Clothcrafting Station, затем в режиме шитья использует штатный рецепт Weavers Paradise, чтобы создать Cotton Cape, Wool Cape или Silk Cape. Станция мини-игры отвечает за качество ткани, а рецепт плаща сохраняет его в NBT.
2. На той же сетке базовый плащ используется как основа индивидуального рецепта Capes & Cloaks. Рецепты используют сериализатор `weaversparadise:quality_shapeless_crafting`, поэтому качество исходного плаща переносится на результат. Сами модели, капюшоны, физика ткани и полёт остаются реализацией Capes & Cloaks.
3. На той же станции положи готовый плащ и одну подкладку в сетку шитья. Динамический рецепт возвращает тот же тип плаща с исходными данными и пришитой подкладкой. Он не заменяет cloak другим общим предметом и не сбрасывает прочность, зачарования или пользовательский NBT.

Для каждой из 28 моделей добавлен собственный рецепт. Рецепты появляются только при наличии Weavers Paradise и Capes & Cloaks; каждый плащ требует хотя бы один тематический материал из Dungeons & Combat, Eternal Tales, Botania или ExtraBotany. Рецепты с материалами дополнений скрываются, если соответствующий мод не установлен.

| Плащ Capes & Cloaks | Основа Weavers Paradise | Особые материалы |
|---|---|---|
| Shadow Cloak | Silk Cape | Cursed Silk (Dungeons & Combat), Black Dye, Ender Pearl |
| Mirage Cloak | Cotton Cape | Sea Prism (Eternal Tales), Glass, Gold Nugget |
| Wayward Cloak | Wool Cape | Cursed Soul (Dungeons & Combat), Sea Prism (Eternal Tales), Phantom Membrane |
| Dread Cloak | Wool Cape | Cursed Silk и Cursed Soul (Dungeons & Combat), Coal |
| Inkblot Cloak | Silk Cape | Ink Sac, Black Dye, Cursed Silk (Dungeons & Combat) |
| Eclipse Cloak | Silk Cape | Dark Ichor (Eternal Tales), Amethyst Shard, Glow Ink Sac |
| Raven Cloak | Wool Cape | Cursed Soul (Dungeons & Combat), Feather, Black Dye |
| Ronin Cloak | Silk Cape | Cursed Silk (Dungeons & Combat), Iron Ingot, Paper |
| Spider Cloak | Cotton Cape | Cursed Soul (Dungeons & Combat), Spider Eye, Cobweb |
| Viper Cloak | Silk Cape | Spider Eye, Poisonous Potato, Pyronzyte Ingot (Eternal Tales) |
| Runic Cloak | Silk Cape | Storm Emblem (Eternal Tales), Lapis Lazuli, Amethyst Shard |
| Desert Wanderer's Cloak | Cotton Cape | Sand, Cactus, Pyronzyte Ingot (Eternal Tales) |
| Horizon Cloak | Cotton Cape | Sea Prism (Eternal Tales), Compass, Paper |
| King's Cloak | Silk Cape | Gold Ingot, Emerald, Mana Pearl (Botania) |
| Crimson King's Cloak | Silk Cape | Cursed Silk и Cursed Soul (Dungeons & Combat), Gold Ingot |
| Commander's Cloak | Wool Cape | Cursed Silk (Dungeons & Combat), Ominous Banner, Iron Ingot |
| Burgundy Commander's Cloak | Silk Cape | Ominous Banner, Red Dye, Cursed Silk (Dungeons & Combat) |
| Knight's Mantle | Wool Cape | Manasteel Ingot (Botania), Iron Nugget, Shield |
| Silver Knight's Mantle | Wool Cape | Manasteel Ingot и Mana String (Botania), Iron Nugget |
| Cowboy Cloak | Cotton Cape | Aerialite Ingot (ExtraBotany), Leather, Wheat |
| Wizard's Cloak | Silk Cape | Mana Pearl (Botania), Blaze Powder, Ender Pearl |
| Elven Cloak | Silk Cape | Pixie Dust, Life Essence и Mana String (Botania) |
| Ascetic's Cloak | Wool Cape | Terrasteel Ingot (Botania), Livetree Sawdust (Eternal Tales), Fern |
| Shellguard Cloak | Wool Cape | Sea Prism (Eternal Tales), Turtle Scute, Nautilus Shell |
| Zenith Cloak | Silk Cape | Pyronzyte Ingot (Eternal Tales), Photonium Ingot (ExtraBotany), Blaze Rod |
| Mentor's Cloak | Wool Cape | Life Essence (Botania), Spirit Fragment (ExtraBotany), Book |
| Traveler's Cloak | Cotton Cape | Ichor (Eternal Tales), Compass, String |
| Umbral Coat | Silk Cape | Orichalcos Ingot и Spirit Fragment (ExtraBotany), Cursed Soul (Dungeons & Combat) |

Качество не заменяет характеристики базового плаща: оно остаётся отдельным параметром ткани, а пришитая подкладка продолжает давать температурные и боевые бонусы. Все двадцать одна подкладка доступны в системе: восемь базовых и тринадцать интеграционных специализаций. Снимать и возвращать подкладку можно ножницами на том же столе, не теряя качество.


## Три температурные подкладки-источника

Дополнительно к 21 существующей тканевой подкладке добавлены ровно три самостоятельных предмета: **согревающая**, **охлаждающая** и **комбинированная**. Они хранятся в отдельном NBT-поле `WorldsBeyondCloakThermalSource` и не заменяют старую подкладку, её качество, температурную защиту, боевые бонусы или внешний вид плаща. Один плащ может одновременно иметь одну обычную тканевую подкладку и одну температурную подкладку-источник.

- Согревающая подкладка включает встроенный источник Warmth из Cold Sweat и постоянно согревает владельца, как находящийся рядом костёр.
- Охлаждающая подкладка включает Frigidness и постоянно охлаждает владельца, как холодная вода.
- Комбинированная подкладка включает оба источника одновременно. Cold Sweat сдвигает температуру к комфортной середине в зависимости от текущего перегрева или переохлаждения.

Эти источники работают только пока функционально надет плащ, выбранный общей системой приоритетов экипировки. При снятии плаща или выборе другого активного плаща источники от прежнего предмета удаляются. Собственные модификаторы Cold Sweat помечаются отдельным NBT-маркером Worlds Beyond; система удаляет только свои экземпляры, не затрагивая эффекты зелий и температурные источники других модов. При выходе игрока эффекты также очищаются.

### Дорогие рецепты на Clothcrafting Station

Все три рецепта доступны только в сетке пошива Weavers Paradise, открываемой через **Shift+ПКМ** по Clothcrafting Station. На обычном верстаке эти рецепты не работают.

| Подкладка | Состав |
|---|---|
| Согревающая | 1 Silk Cloth (или Silk Cloth Block), 1 Netherite Ingot, 2 Magma Cream, 2 Blaze Powder, 1 Blaze Rod, 1 Fire Charge, 1 Ghast Tear |
| Охлаждающая | 1 Silk Cloth (или Silk Cloth Block), 1 Heart of the Sea, 2 Blue Ice, 2 Prismarine Crystals, 1 Diamond, 1 Nautilus Shell, 1 Packed Ice |
| Комбинированная | 1 готовая согревающая, 1 готовая охлаждающая, 1 Nether Star, 2 Echo Shard, 1 Netherite Ingot, 1 Silk Cloth (или Silk Cloth Block), 1 Heart of the Sea |

Комбинированная подкладка намеренно самая дорогая: она требует обе специализированные подкладки и дополнительные редкие материалы. На плаще одновременно может быть только один температурный источник-подкладка; повторная пришивка другого типа заменяет её, возвращая прежний предмет в сетку как остаток рецепта. Её можно снять ножницами на той же станции отдельно от старой тканевой подкладки. При снятии сначала возвращается температурный источник, а при следующей операции — обычная тканевая подкладка.

Cold Sweat остаётся необязательной зависимостью Worlds Beyond. Без него три предмета и рецепты остаются доступными, но постоянные температурные источники не применяются; прежняя система температурного сопротивления плащей также не меняет своего поведения.
