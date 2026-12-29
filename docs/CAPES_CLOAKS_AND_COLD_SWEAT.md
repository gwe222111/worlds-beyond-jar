# Совместимость плащей и температурной системы

## Curios и Capes & Cloaks

Worlds Beyond добавляет отдельный слот `worldsbeyond_cloak` с собственным значком. Валидатор принимает обычные плащи и мантии из namespace `capesandcloaks`.

Планерные варианты не переносятся в отдельный Curios-слот. Они остаются в нагрудном слоте, чтобы Capes & Cloaks сохранял нативный полёт и использование фейерверков. Тепловой профиль применяется непосредственно к предмету в нагрудном слоте через Forge `LivingEquipmentChangeEvent`; если версия мода оставляет базовый registry ID у планера, он автоматически сохраняет профиль исходного плаща.

Косметические плащи в Curios используют приоритет: слот Worlds Beyond, официальный `body`, затем другие Curios-слоты. Предмет в нагрудном слоте имеет приоритет над косметическими плащами. Одновременно действует только один профиль — сопротивления никогда не суммируются.

## Индивидуальные профили 27 плащей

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

Профили сбалансированы по назначению и не дают более 22% защиты от одного типа температуры. Неизвестные новые плащи получают скромный резервный профиль 10% / 10%, а не сильный бонус по случайному совпадению в названии. Все планерные версии наследуют профиль соответствующего базового дизайна. Crown, hat, turban и scarf не считаются плащами и не получают этот эффект.

## Cold Sweat

Cold Sweat остаётся необязательной зависимостью. Когда мод установлен, Worlds Beyond выдаёт два временных атрибута:

- `cold_sweat:freezing_point` — отрицательный сдвиг порога замерзания;
- `cold_sweat:burning_point` — положительный сдвиг порога перегрева.

Curios сообщает об изменении косметической экипировки. Forge `LivingEquipmentChangeEvent` обновляет температурные бонусы при надевании и снятии плаща в нагрудном слоте. Дополнительная сверка раз в секунду служит резервом для входа в мир, возрождения и нестандартных изменений инвентаря.

Подсказка предмета показывает точные проценты защиты от холода и жары, только если Cold Sweat установлен. Изменения используют постоянные UUID модификаторов, не складывают бонусы и снимают свои эффекты, когда подходящий плащ убран.

## Проверки перед выпуском

- Проверить все 27 профилей автоматическими тестами.
- Проверить в игре обычный плащ в `worldsbeyond_cloak` и штатном `body`.
- Проверить планерные варианты в нагрудном слоте: раскрытие крыльев, полёт, ускорение фейерверком, посадку и снятие.
- Убедиться, что подсказки показывают профиль конкретного названия плаща.
- Проверить, что два плаща не складывают сопротивления и нагрудный плащ имеет приоритет.
- Проверить вход, смерть/возрождение и выход из мира: временные атрибуты не должны оставаться.


## Гардероб внешности

Гардероб открывается клавишей **J**. Он перечисляет только обычные плащи Capes & Cloaks, уже находящиеся в основном инвентаре или Curios; нагрудный слот никогда не сканируется, чтобы не задеть планерную трансформацию. При выборе плащ перемещается в нативный Curios-слот `body`, который использует физика ткани Capes & Cloaks. Такой предмет помечается как косметический: в `body` он не даёт температурных бонусов. Если его позже надеть в функциональный слот Worlds Beyond или нагрудник, его профиль и подкладка работают как обычно. Предыдущий образ возвращается в инвентарь. Кнопка снятия образа очищает этот слот. Планерные плащи не предлагаются гардеробом и продолжают работать из нагрудного слота. Переключение внешности не изменяет идентификатор предмета, его прочность или пришитую подкладку.

## Тканевые подкладки и качество

Worlds Beyond сохраняет восемь основных подкладок: хлопковую, шерстяную, шёлковую, проклятую, морскую, штормовую, живого древа и ихора. К ним добавлены три отдельные интеграционные подкладки — Botania, ExtraBotany и Iron’s Spells ’n Spellbooks. Рецепты появляются только при наличии соответствующих модов:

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
| Маны и Живого леса (Botania) | Silk Cloth / Silk Cloth Block + Mana Pearl + Pixie Dust + Terrasteel Ingot + Mana String; Weavers Paradise и Botania |
| Астральная (ExtraBotany) | Silk Cloth / Silk Cloth Block + Spirit Fragment + Orichalcos Ingot + Photonium Ingot + Gaia Quartz; Weavers Paradise и ExtraBotany |
| Арканная (Iron’s Spells) | Silk Cloth / Silk Cloth Block + Arcane Cloth + Arcane Essence + Amethyst Shard + Glow Ink Sac; Weavers Paradise и Iron’s Spells ’n Spellbooks |

Чтобы пришить подкладку, подойди к Clothcrafting Station Weavers Paradise, присядь и нажми ПКМ. Откроется обычная сетка 3×3 в режиме шитья: положи в неё один плащ Capes & Cloaks и одну подкладку. Более высокая ступень заменяет предыдущую; подкладка той же ступени может улучшить качество. Результат — тот же предмет плаща с исходной прочностью, зачарованиями, окраской и NBT плюс данными подкладки. Планерные плащи тоже могут иметь подкладку — они остаются в нагрудном слоте.

Качество ткани переносится из NBT именно предметов ткани Weavers Paradise (`*_cloth` и `*_cloth_block`), поэтому случайные поля качества у кожи, нитей или материалов других модов не влияют на результат. Поле `quality` использует шкалу 0–10: каждые два пункта дают одну звезду, поэтому `quality: 10` означает пять звёзд. Дополнительно поддерживаются вложенные поля `WeavingQuality` / `fabric_quality`, нормализованные значения 0–1, проценты 0–100 и отдельные поля `stars` / `rating` со шкалой 1–5. При нескольких тканевых ингредиентах берётся лучшее найденное качество; если оценка ткани отсутствует, подкладка получает базовые 65%. Источник качества и ранг показываются в подсказке. Множитель качества растёт от 0,65× до 1,40×. Итоговое сопротивление каждого типа температуры ограничено 32%; бонусы разных надетых плащей не складываются.

Профиль подкладки прибавляется к индивидуальному профилю конкретного плаща и действует через Cold Sweat. Без Cold Sweat предметы, рецепты и сохранение подкладок остаются доступны, но температурные атрибуты не применяются.


## Подкладки Botania, ExtraBotany и Iron’s Spells

Существующие восемь подкладок сохранены. Добавлены три необязательные интеграционные ступени; каждая доступна только при установленном соответствующем моде и Weavers Paradise:

| Подкладка | Материалы и условие |
|---|---|
| Маны и Живого леса (Botania) | Silk Cloth / Silk Cloth Block + Mana Pearl + Pixie Dust + Terrasteel Ingot + Mana String; Weavers Paradise и Botania |
| Астральная (ExtraBotany: Reburn) | Silk Cloth / Silk Cloth Block + Spirit Fragment + Orichalcos Ingot + Photonium Ingot + Gaia Quartz; Weavers Paradise и ExtraBotany: Reburn |
| Арканная (Iron’s Spells ’n Spellbooks) | Silk Cloth / Silk Cloth Block + Arcane Cloth (`irons_spellbooks:magic_cloth`) + Arcane Essence + Amethyst Shard + Glow Ink Sac; Weavers Paradise и Iron’s Spells ’n Spellbooks |

Все три интеграционные подкладки сохраняют качество ткани Weavers Paradise. Botania даёт сбалансированную защиту; ExtraBotany остаётся одной из сильнейших ступеней; арканная подкладка использует магическую ткань и эссенцию Iron’s Spells и ориентирована на защиту от жары с умеренным боевым усилением. Бонусы умножаются на качество ткани и действуют только на функционально надетый плащ.

Существующие порядковые номера восьми базовых подкладок и двух уже добавленных интеграций не меняются: Arcane добавлена последней, поэтому NBT уже пришитых Botania/ExtraBotany подкладок остаётся совместимым.

## Боевые показатели плащей

Все 27 известных моделей плащей получают собственный небольшой профиль: дополнительный урон, защиту (броню) и, у отдельных тяжёлых моделей, твёрдость брони. Профиль отображается в подсказке предмета и применяется как временные атрибуты только пока плащ функционально надет. Неизвестные новые модели получают скромный резервный профиль.

Подкладка добавляет к базовым характеристикам плаща собственный набор боевых бонусов. Тип ткани задаёт специализацию: шёлк и проклятый шёлк усиливают урон, шерсть и живое древо ориентированы на защиту, штормовая и морская ткани дают смешанный вариант, а ихор сочетает высокий урон с защитой. Температурные бонусы подкладки сохраняются.

Качество влияет на все бонусы подкладки единым множителем от 0,65× до 1,40×. Шкала Weavers Paradise 0–10 переводится в 0–1 (10 = пять звёзд); отдельные поля рейтинга 1–5, доля качества 0–1 и проценты 0–100 также распознаются. Пять звёзд дают максимальный множитель 1,40×. Подсказка и сообщение при пришивании показывают процент качества, звёздный ранг и источник данных.

Парсер различает единицы измерения: `5%` и поле `quality_percent: 5` означают 5%, а не пять звёзд; `4/5`, `4 stars`, `★★★★☆` и десятичные значения с запятой поддерживаются. Число `quality: 10` из Weavers Paradise означает пять полных звёзд, а не 10%. Это не меняет уже пришитые подкладки: их сохранённое значение остаётся нормализованным числом 0–1.

Одновременно активен только один плащ: нагрудный (в том числе планерный) имеет приоритет, затем слот Worlds Beyond, далее штатный Curios body и другие слоты. Косметический образ, помеченный гардеробом, не даёт урон, защиту или температурные бонусы. Все эффекты снимаются при снятии плаща и при выходе игрока.


## Трёхэтапное изготовление плащей на одной станции

Для всех этапов используется один и тот же блок Weavers Paradise Clothcrafting Station. Обычный ПКМ сохраняет штатную мини-игру качества ткани; Shift+ПКМ открывает режим шитья с сеткой 3×3:

1. Сначала игрок производит ткань на Clothcrafting Station, затем в режиме шитья использует штатный рецепт Weavers Paradise, чтобы создать Cotton Cape, Wool Cape или Silk Cape. Станция мини-игры отвечает за качество ткани, а рецепт плаща сохраняет его в NBT.
2. На той же сетке базовый плащ используется как основа индивидуального рецепта Capes & Cloaks. Рецепты используют сериализатор `weaversparadise:quality_shapeless_crafting`, поэтому качество исходного плаща переносится на результат. Сами модели, капюшоны, физика ткани и полёт остаются реализацией Capes & Cloaks.
3. На той же станции положи готовый плащ и одну подкладку в сетку шитья. Динамический рецепт возвращает тот же тип плаща с исходными данными и пришитой подкладкой. Он не заменяет cloak другим общим предметом и не сбрасывает прочность, зачарования или пользовательский NBT.

Для каждого из 27 профилей добавлен собственный рецепт. Рецепты появляются только при наличии Weavers Paradise и Capes & Cloaks; дополнительные моды требуются только для тех рецептов, в которых используются их материалы.

| Плащ Capes & Cloaks | Основа Weavers Paradise | Особые материалы |
|---|---|---|
| Shadow Cloak | Silk Cape | Echo Shard, Black Dye, Ender Pearl |
| Mirage Cloak | Cotton Cape | Sea Prism (Eternal Tales), Glass, Gold Nugget |
| Wayward Cloak | Wool Cape | Cursed Soul (Dungeons & Combat), Phantom Membrane |
| Dread Cloak | Wool Cape | Cursed Silk и Cursed Soul (Dungeons & Combat), Coal |
| Inkblot Cloak | Silk Cape | Ink Sac, Black Dye, Cursed Silk (Dungeons & Combat) |
| Eclipse Cloak | Silk Cape | Dark Ichor (Eternal Tales), Amethyst Shard, Glow Ink Sac |
| Raven Cloak | Wool Cape | Feather, Black Dye, Coal |
| Ronin Cloak | Silk Cape | Iron Ingot, Paper, String |
| Spider Cloak | Cotton Cape | Spider Eye, String, Cobweb |
| Viper Cloak | Silk Cape | Spider Eye, Poisonous Potato, Pyronzyte Ingot (Eternal Tales) |
| Runic Cloak | Silk Cape | Storm Emblem (Eternal Tales), Lapis Lazuli, Amethyst Shard |
| Desert Wanderer's Cloak | Cotton Cape | Sand, Cactus, Pyronzyte Ingot (Eternal Tales) |
| Horizon Cloak | Cotton Cape | Compass, Gold Ingot, Paper |
| King's Cloak | Silk Cape | Gold Ingot, Emerald, Mana Pearl (Botania) |
| Crimson King's Cloak | Silk Cape | Cursed Silk и Cursed Soul (Dungeons & Combat), Gold Ingot |
| Commander's Cloak | Wool Cape | Ominous Banner, Iron Ingot, Arrow |
| Burgundy Commander's Cloak | Silk Cape | Ominous Banner, Red Dye, Cursed Silk (Dungeons & Combat) |
| Knight's Mantle | Wool Cape | Iron Ingot, Iron Nugget, Shield |
| Silver Knight's Mantle | Wool Cape | Manasteel Ingot и Mana String (Botania), Iron Nugget |
| Cowboy Cloak | Cotton Cape | Leather, Brown Dye, Wheat |
| Wizard's Cloak | Silk Cape | Mana Pearl (Botania), Blaze Powder, Ender Pearl |
| Elven Cloak | Silk Cape | Pixie Dust, Life Essence и Mana String (Botania) |
| Ascetic's Cloak | Wool Cape | Terrasteel Ingot (Botania), Livetree Sawdust (Eternal Tales), Fern |
| Shellguard Cloak | Wool Cape | Sea Prism (Eternal Tales), Turtle Scute, Nautilus Shell |
| Zenith Cloak | Silk Cape | Pyronzyte Ingot (Eternal Tales), Photonium Ingot (ExtraBotany), Blaze Rod |
| Mentor's Cloak | Wool Cape | Life Essence (Botania), Spirit Fragment (ExtraBotany), Book |
| Traveler's Cloak | Cotton Cape | Leather, Compass, String |

Качество не заменяет характеристики базового плаща: оно остаётся отдельным параметром ткани, а пришитая подкладка продолжает давать температурные и боевые бонусы. Все одиннадцать подкладок доступны в системе: восемь базовых, затем Botania, ExtraBotany и Arcane (Iron’s Spells).
