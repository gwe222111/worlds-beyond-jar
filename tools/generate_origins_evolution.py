#!/usr/bin/env python3
"""Build Origins race/patron choices, 1,680 racial and 7,800 divine evolution forms."""
import json, re, shutil, sys
from collections import defaultdict
from itertools import product
from pathlib import Path

NS = "worldsbeyond"
# Three deity-specific spiritual aspects. The full route is retained in every child form.
THEMES = {
"zeus": ("Громовержец", "Небесный владыка", "Грозовой суд"),
"athena": ("Мудрость", "Эгида", "Тактика"),
"ares": ("Ярость", "Кровавый натиск", "Победа"),
"poseidon": ("Прилив", "Морская бездна", "Шторм"),
"apollo": ("Сияние", "Исцеление", "Пророчество"),
"hephaestus": ("Кузня", "Закалка", "Пламя"),
"hermes": ("Скорость", "Путь вестника", "Уловка"),
"hades": ("Подземное царство", "Тени", "Суд мёртвых"),
"hecate": ("Тройная луна", "Колдовство", "Перекрёсток"),
"odin": ("Руны", "Всевидение", "Мудрость Всеотца"),
"thor": ("Гром", "Мьёльнир", "Буря"),
"freya": ("Сейд", "Любовь и жизнь", "Соколиный полёт"),
"tyr": ("Клятва", "Правосудие", "Доблесть"),
"heimdall": ("Биврёст", "Бдительность", "Стража"),
"loki": ("Обман", "Перевоплощение", "Хаос"),
"baldr": ("Свет", "Нерушимость", "Возрождение"),
"hel": ("Холод смерти", "Загробный мир", "Неотвратимость"),
"ra": ("Солнце", "Полдень", "Жар пустыни"),
"anubis": ("Погребальный страж", "Весы суда", "Путь души"),
"isis": ("Исцеление", "Магия уз", "Крылья защиты"),
"set": ("Пустынная буря", "Хаос", "Разрушение"),
"horus": ("Соколиный взор", "Небесная власть", "Защита царя"),
"thoth": ("Знание", "Письмена", "Лунный разум"),
"hathor": ("Жизненная песнь", "Радость", "Материнская сила"),
"sobek": ("Крокодилья мощь", "Речная броня", "Хищник глубин"),
"amaterasu": ("Солнечный свет", "Очищение", "Золотое сияние"),
"susanoo": ("Шторм", "Меч бури", "Громовой натиск"),
"tsukuyomi": ("Лунная тень", "Ночная тайна", "Лунное затмение"),
"izanagi": ("Сотворение", "Жизненный поток", "Первозданный порядок"),
"izanami": ("Ёми", "Духовный мир", "Тихая смерть"),
"inari": ("Кицунэ", "Лисья удача", "Духовное пламя"),
"raijin": ("Барабаны грома", "Молнии", "Грозовой танец"),
"fuujin": ("Ветер", "Воздушный поток", "Небесный вихрь"),
"perun": ("Громовержец", "Дубовая сила", "Молниеносный суд"),
"veles": ("Подземная мудрость", "Звериная магия", "Золотой путь"),
"mokosh": ("Нить судьбы", "Земная защита", "Жизненная ткань"),
"svarog": ("Небесная кузня", "Закалка", "Первый огонь"),
"dazhbog": ("Солнечный дар", "Изобилие", "Золотой рассвет"),
"stribog": ("Ветер", "Свободный полёт", "Штормовой зов"),
"mara": ("Морок", "Зимний сон", "Туман смерти"),
"yarilo": ("Весенний жар", "Рост", "Солнечный натиск"),
"dagda": ("Изобилие", "Дубовая мощь", "Котёл жизни"),
"morrigan": ("Воронья тень", "Боевая судьба", "Королева битвы"),
"lugh": ("Мастерство", "Солнечное копьё", "Искусство победы"),
"cernunnos": ("Дикий лес", "Рога жизни", "Звериный владыка"),
"jade_emperor": ("Небесный мандат", "Золотой приказ", "Императорская эгида"),
"nezha": ("Колесо ветра", "Божественное копьё", "Алый лотос"),
"dragon_king": ("Владыка прилива", "Драконья чешуя", "Морской шторм"),
"sun_wukong": ("Облачный прыжок", "Золотой посох", "72 превращения"),
"shiva": ("Третий глаз", "Танец разрушения", "Космическое обновление"),
"vishnu": ("Хранитель миров", "Аватара", "Небесная защита"),
"durga": ("Львиная мощь", "Божественное оружие", "Победа над тьмой"),
"ganesha": ("Мудрость", "Устранение преград", "Благословение пути"),
"quetzalcoatl": ("Пернатый змей", "Небесный ветер", "Знание рассвета"),
"huitzilopochtli": ("Солнечный воин", "Огненный щит", "Воинский рассвет"),
"tezcatlipoca": ("Дымящееся зеркало", "Ночная власть", "Судьба и хаос"),
"tlaloc": ("Грозовой дождь", "Живая вода", "Горный источник"),
"marduk": ("Победитель хаоса", "Царская власть", "Драконья буря"),
"ishtar": ("Звезда войны", "Любовь и страсть", "Небесная власть"),
"enki": ("Мудрость бездны", "Воды созидания", "Тайное знание"),
"shamash": ("Солнечный суд", "Открытое зрение", "Правда света"),
"maui": ("Герой-полубог", "Крюк созидания", "Сила океана"),
"pele": ("Вулканический огонь", "Лава", "Пепельное возрождение"),
"tangaroa": ("Океан", "Морская жизнь", "Первозданный прилив"),
"tane": ("Forest Light", "World Tree", "Growth of Life"),
}
THEMES_EN = {
"zeus": ("Thunder Lord", "Sky Sovereign", "Storm Judgment"),
"athena": ("Wisdom", "Aegis", "Tactics"),
"ares": ("Fury", "Blood Assault", "Victory"),
"poseidon": ("Tide", "Ocean Abyss", "Tempest"),
"apollo": ("Radiance", "Healing", "Prophecy"),
"hephaestus": ("Forge", "Tempering", "Flame"),
"hermes": ("Speed", "Messenger's Path", "Trickery"),
"hades": ("Underworld", "Shadows", "Judgment of the Dead"),
"hecate": ("Triple Moon", "Witchcraft", "Crossroads"),
"odin": ("Runes", "All-Seeing Eye", "Wisdom of the All-Father"),
"thor": ("Thunder", "Mjolnir", "Storm"),
"freya": ("Seidr", "Love and Life", "Falcon Flight"),
"tyr": ("Oath", "Justice", "Valor"),
"heimdall": ("Bifrost", "Vigilance", "Guardianship"),
"loki": ("Deception", "Shapeshifting", "Chaos"),
"baldr": ("Light", "Invulnerability", "Rebirth"),
"hel": ("Death's Chill", "Afterlife", "Inevitability"),
"ra": ("Sun", "Noon", "Desert Heat"),
"anubis": ("Grave Warden", "Scales of Judgment", "Path of Souls"),
"isis": ("Healing", "Binding Magic", "Wings of Protection"),
"set": ("Desert Storm", "Chaos", "Destruction"),
"horus": ("Falcon's Gaze", "Heavenly Rule", "King's Protection"),
"thoth": ("Knowledge", "Script", "Lunar Mind"),
"hathor": ("Song of Life", "Joy", "Mother's Strength"),
"sobek": ("Crocodile Might", "River Armor", "Deep Predator"),
"amaterasu": ("Sunlight", "Purification", "Golden Radiance"),
"susanoo": ("Storm", "Storm Sword", "Thunder Assault"),
"tsukuyomi": ("Lunar Shadow", "Night Mystery", "Lunar Eclipse"),
"izanagi": ("Creation", "Flow of Life", "Primordial Order"),
"izanami": ("Yomi", "Spirit World", "Quiet Death"),
"inari": ("Kitsune", "Fox's Fortune", "Spirit Flame"),
"raijin": ("Thunder Drums", "Lightning", "Storm Dance"),
"fuujin": ("Wind", "Airflow", "Heavenly Whirlwind"),
"perun": ("Thunder Lord", "Oak Strength", "Lightning Judgment"),
"veles": ("Underworld Wisdom", "Beast Magic", "Golden Path"),
"mokosh": ("Thread of Fate", "Earth's Protection", "Web of Life"),
"svarog": ("Heavenly Forge", "Tempering", "First Flame"),
"dazhbog": ("Solar Gift", "Abundance", "Golden Dawn"),
"stribog": ("Wind", "Free Flight", "Storm's Call"),
"mara": ("Glamour", "Winter Sleep", "Mist of Death"),
"yarilo": ("Spring Heat", "Growth", "Solar Assault"),
"dagda": ("Abundance", "Oak Might", "Cauldron of Life"),
"morrigan": ("Raven Shadow", "War Fate", "Battle Queen"),
"lugh": ("Mastery", "Solar Spear", "Art of Victory"),
"cernunnos": ("Wild Forest", "Horns of Life", "Beast Lord"),
"jade_emperor": ("Mandate of Heaven", "Golden Decree", "Imperial Aegis"),
"nezha": ("Wind Wheels", "Divine Spear", "Red Lotus"),
"dragon_king": ("Tide Lord", "Dragon Scales", "Sea Storm"),
"sun_wukong": ("Cloud Leap", "Golden Staff", "Seventy-Two Transformations"),
"shiva": ("Third Eye", "Dance of Destruction", "Cosmic Renewal"),
"vishnu": ("World Keeper", "Avatar", "Heavenly Protection"),
"durga": ("Lion's Might", "Divine Weapon", "Victory over Darkness"),
"ganesha": ("Wisdom", "Remover of Obstacles", "Blessing of the Path"),
"quetzalcoatl": ("Feathered Serpent", "Sky Wind", "Dawn Knowledge"),
"huitzilopochtli": ("Solar Warrior", "Flame Shield", "Warrior's Dawn"),
"tezcatlipoca": ("Smoking Mirror", "Night Rule", "Fate and Chaos"),
"tlaloc": ("Thunder Rain", "Living Water", "Mountain Spring"),
"marduk": ("Chaos Slayer", "Royal Power", "Dragon Storm"),
"ishtar": ("Star of War", "Love and Passion", "Heavenly Rule"),
"enki": ("Wisdom of the Abyss", "Creative Waters", "Hidden Knowledge"),
"shamash": ("Solar Judgment", "Open Sight", "Light of Truth"),
"maui": ("Demigod Hero", "Hook of Creation", "Ocean Strength"),
"pele": ("Volcanic Fire", "Lava", "Ashen Rebirth"),
"tangaroa": ("Ocean", "Marine Life", "Primordial Tide"),
"tane": ("Forest Light", "World Tree", "Growth of Life"),
}
# Race -> compatible pantheons. Beastfolk are deliberately Japanese-only.
RACES = {
"human": ("Люди", "Гибкость и обучаемость", ["greek","egyptian","norse"], "minecraft:iron_sword", "minecraft:generic.attack_damage", 0.15),
"elf": ("Эльфы", "Чуткость к природе и магии", ["celtic","norse","slavic","japanese"], "minecraft:bow", "minecraft:generic.movement_speed", 0.008),
"dwarf": ("Дварфы", "Крепкое телосложение и мастерство кузни", ["norse","greek","slavic","mesopotamian"], "minecraft:iron_pickaxe", "minecraft:generic.armor", 0.8),
"orc": ("Орки", "Сила и стойкость в бою", ["slavic","aztec","hindu","norse"], "minecraft:iron_axe", "minecraft:generic.attack_damage", 0.3),
"beastfolk": ("Зверолюди", "Инстинкты, ловкость и связь с японскими ками", ["japanese"], "minecraft:fox_spawn_egg", "minecraft:generic.movement_speed", 0.009),
"dragonborn": ("Драконорождённые", "Драконья кровь и врождённая стойкость", ["chinese","aztec","greek","polynesian"], "minecraft:dragon_head", "minecraft:generic.max_health", 1.0),
"fairy": ("Феи", "Лёгкость, природная магия и быстрый полёт", ["celtic","japanese","greek","norse"], "minecraft:allay_spawn_egg", "minecraft:generic.movement_speed", 0.012),
"undead": ("Нежить", "Сопротивление смерти и связь с загробным миром", ["egyptian","greek","japanese","norse"], "minecraft:skeleton_skull", "minecraft:generic.armor", 0.5),
"construct": ("Конструкты", "Руническая прочность и точность механизмов", ["chinese","greek","mesopotamian","slavic"], "minecraft:iron_block", "minecraft:generic.max_health", 1.2),
"sea_folk": ("Морской народ", "Приспособленность к воде и морским глубинам", ["polynesian","greek","japanese","aztec"], "minecraft:trident", "minecraft:generic.armor", 0.3),
"winged": ("Крылатые", "Контроль высоты и воздушная манёвренность", ["egyptian","greek","norse","celtic"], "minecraft:feather", "minecraft:generic.movement_speed", 0.009),
"giant_descendant": ("Потомки великанов", "Мощь древней крови и выносливость", ["norse","greek","polynesian","slavic"], "minecraft:stone", "minecraft:generic.max_health", 1.0),
"shadowborn": ("Рождённые тенью", "Скрытность и связь с ночными силами", ["greek","egyptian","japanese","mesopotamian"], "minecraft:ender_eye", "minecraft:generic.movement_speed", 0.006),
"demonborn": ("Демонорождённые", "Сила хаоса и сопротивление адскому пламени", ["mesopotamian","hindu","aztec","egyptian"], "minecraft:blaze_powder", "minecraft:generic.attack_damage", 0.25),
}
RACE_BRANCHES = {
"human": ("Высший человек", "Боевой человек", "Мистический человек"),
"elf": ("Высший эльф", "Лесной эльф", "Арканный эльф"),
"dwarf": ("Горный дварф", "Кузнечный дварф", "Рунный дварф"),
"orc": ("Воин орков", "Берсерк орков", "Шаман орков"),
"beastfolk": ("Кицунэ", "Тэнгу", "Тануки"),
"dragonborn": ("Пламенный драконорождённый", "Ледяной драконорождённый", "Штормовой драконорождённый"),
"fairy": ("Цветочная фея", "Звёздная фея", "Сумеречная фея"),
"undead": ("Восставшая нежить", "Костяной рыцарь", "Призрак"),
"construct": ("Каменный голем", "Железный страж", "Рунный автоматон"),
"sea_folk": ("Тритон", "Страж кораллов", "Житель бездны"),
"winged": ("Гарпия", "Крыло ворона", "Небесный странник"),
"giant_descendant": ("Каменная кровь", "Ледяная кровь", "Грозовая кровь"),
"shadowborn": ("Ночной охотник", "Пустотный странник", "Фантом"),
"demonborn": ("Пепельный демон", "Огненный демон", "Кровавый демон"),
}
RACE_NAMES_EN = {
"human":"Human","elf":"Elf","dwarf":"Dwarf","orc":"Orc","beastfolk":"Beastfolk",
"dragonborn":"Dragonborn","fairy":"Fairy","undead":"Undead","construct":"Construct",
"sea_folk":"Sea Folk","winged":"Winged","giant_descendant":"Giant Descendant",
"shadowborn":"Shadowborn","demonborn":"Demonborn",
}
RACE_DESCRIPTIONS_EN = {
"human":"Adaptability and quick learning.",
"elf":"Sensitivity to nature and magic.",
"dwarf":"A sturdy body and mastery of the forge.",
"orc":"Strength and resilience in battle.",
"beastfolk":"Instinct, agility and a bond with Japanese kami.",
"dragonborn":"Dragon blood and innate resilience.",
"fairy":"Lightness, nature magic and swift flight.",
"undead":"Resistance to death and a bond with the afterlife.",
"construct":"Runic durability and mechanical precision.",
"sea_folk":"Adaptation to water and the ocean depths.",
"winged":"Control of altitude and aerial manoeuvrability.",
"giant_descendant":"Ancient blood, power and endurance.",
"shadowborn":"Stealth and a bond with nocturnal forces.",
"demonborn":"Chaos power and resistance to infernal fire.",
}
RACE_ABILITIES_RU = {
"human":"Адаптивность — удача",
"elf":"Лесная связь — скорость в лесных биомах",
"dwarf":"Глубинная кузня — ускоренная добыча в темноте под землёй",
"orc":"Боевая ярость — сила при низком здоровье",
"beastfolk":"Звериные инстинкты — скорость и прыжок",
"dragonborn":"Драконья кровь — сопротивление огню",
"fairy":"Крылья феи — замедленное падение и скорость",
"undead":"Смертестойкость — сопротивление и восстановление в темноте",
"construct":"Живой механизм — сопротивление и ускоренная добыча",
"sea_folk":"Приливное дыхание — дыхание под водой и скорость плавания",
"winged":"Небесное рождение — замедленное падение и прыжок",
"giant_descendant":"Великанья кровь — сопротивление и прыжок",
"shadowborn":"Теневой шаг — ночное зрение и скорость во тьме",
"demonborn":"Адское сердце — сопротивление огню и сила в Незере",
}
RACE_ABILITIES_EN = {
"human":"Adaptability — luck",
"elf":"Forest affinity — movement speed in forest biomes",
"dwarf":"Deep forge — faster mining underground in darkness",
"orc":"Battle fury — strength at low health",
"beastfolk":"Beast instincts — movement speed and jump",
"dragonborn":"Dragon blood — fire resistance",
"fairy":"Fairy wings — slow falling and movement speed",
"undead":"Deathless — resistance and recovery in darkness",
"construct":"Living construct — resistance and faster mining",
"sea_folk":"Tidal breath — underwater breathing and swimming speed",
"winged":"Sky-born — slow falling and jump",
"giant_descendant":"Giant blood — resistance and jump",
"shadowborn":"Shadow step — night vision and speed in darkness",
"demonborn":"Infernal heart — fire resistance and strength in the Nether",
}
RACE_BRANCHES_EN = {
"human": ("Higher Human", "Combat Human", "Mystic Human"),
"elf": ("High Elf", "Woodland Elf", "Arcane Elf"),
"dwarf": ("Mountain Dwarf", "Smith Dwarf", "Runic Dwarf"),
"orc": ("Orc Warrior", "Orc Berserker", "Orc Shaman"),
"beastfolk": ("Kitsune", "Tengu", "Tanuki"),
"dragonborn": ("Flame Dragonborn", "Frost Dragonborn", "Storm Dragonborn"),
"fairy": ("Flower Fairy", "Star Fairy", "Twilight Fairy"),
"undead": ("Risen Undead", "Bone Knight", "Wraith"),
"construct": ("Stone Golem", "Iron Guardian", "Runic Automaton"),
"sea_folk": ("Triton", "Coral Guardian", "Abyss Dweller"),
"winged": ("Harpy", "Ravenwing", "Sky Wanderer"),
"giant_descendant": ("Stoneblood", "Frostblood", "Stormblood"),
"shadowborn": ("Night Hunter", "Void Wanderer", "Phantom"),
"demonborn": ("Ash Demon", "Fire Demon", "Blood Demon"),
}
RACE_STAGE_ASPECTS = {
"human": {
2: ("Мастерство клинка", "Несокрушимая воля", "Пробуждённый разум"),
3: ("Герой легенд", "Непоколебимый бастион", "Молниеносный стратег"),
4: ("Вершина человечества", "Живая легенда защиты", "Астральный первопроходец"),
},
"elf": {
2: ("Лунный стрелок", "Древесный хранитель", "Бегущий по ветру"),
3: ("Король чащи", "Древний страж рощи", "Танцующий с ветром"),
4: ("Звёздный лучник", "Сердце мирового древа", "Владыка небесных троп"),
},
"dwarf": {
2: ("Мастер оружия", "Горный бастион", "Рунный следопыт"),
3: ("Легендарный кузнец", "Неприступная цитадель", "Рунный странник"),
4: ("Архимастер стали", "Живая крепость", "Ходок древних рун"),
},
"orc": {
2: ("Кровавый натиск", "Несгибаемый громила", "Охотничий инстинкт"),
3: ("Вождь войны", "Несокрушимый воевода", "Теневой охотник"),
4: ("Легендарный завоеватель", "Оплот клана", "Первобытный охотник"),
},
"beastfolk": {
2: ("Духовный охотник", "Хранитель святилища", "Ловкач ки"),
3: ("Священный хищник", "Непоколебимый защитник ками", "Мастер иллюзий"),
4: ("Небесный зверь", "Бессмертный страж духов", "Дух лунного пути"),
},
"dragonborn": {
2: ("Сердце дракона", "Чешуя древнего змея", "Крылатый охотник"),
3: ("Пожиратель пламени", "Непробиваемая чешуя", "Повелитель воздушных потоков"),
4: ("Древний дракон", "Небесная драконья броня", "Астральный дракон"),
},
"fairy": {
2: ("Фейский дуэлянт", "Цветочная эгида", "Искра ветра"),
3: ("Королева шипов", "Неприкосновенный цветок", "Танец светлячка"),
4: ("Владыка фейского двора", "Вечная цветочная защита", "Звёздный мотылёк"),
},
"undead": {
2: ("Жнец душ", "Костяная крепость", "Бестелесный скиталец"),
3: ("Владыка могил", "Нерушимый легион", "Призрачный охотник"),
4: ("Вестник смерти", "Вечная гробница", "Тень загробного мира"),
},
"construct": {
2: ("Осадный автоматон", "Адамантовый корпус", "Точный механизм"),
3: ("Разрушитель бастионов", "Непробиваемый голем", "Мастер часовых рун"),
4: ("Титан древней ковки", "Живая крепость", "Совершенный механизм"),
},
"sea_folk": {
2: ("Копьё прилива", "Панцирь рифа", "Течение глубин"),
3: ("Владыка волн", "Непробиваемый коралл", "Охотник бездны"),
4: ("Душа океана", "Вечный рифовый страж", "Повелитель течений"),
},
"winged": {
2: ("Небесный налётчик", "Крылатый страж", "Вихревой танцор"),
3: ("Владыка высоты", "Небесная крепость", "Штормовой сокол"),
4: ("Солнечный архонт", "Неприступный небесный бастион", "Астральное крыло"),
},
"giant_descendant": {
2: ("Сокрушитель гор", "Каменная кожа", "Громовой бегун"),
3: ("Титан войны", "Непоколебимый колосс", "Властелин грозы"),
4: ("Первозданный великан", "Живая гора", "Небесный исполин"),
},
"shadowborn": {
2: ("Клинок сумрака", "Теневая броня", "Шаг сквозь мрак"),
3: ("Палач бездны", "Непроницаемая тень", "Призрачный следопыт"),
4: ("Владыка ночи", "Вечная завеса", "Астральная тень"),
},
"demonborn": {
2: ("Палач преисподней", "Адская броня", "Пепельный охотник"),
3: ("Князь разрушения", "Непробиваемая демоническая кожа", "Огненный скиталец"),
4: ("Архидемон войны", "Вечный адский бастион", "Демон астрального пламени"),
},
}
RACE_STAGE_ASPECTS_EN = {
"human": {
2: ("Blade Mastery", "Unbroken Will", "Awakened Mind"),
3: ("Legendary Hero", "Immovable Bastion", "Lightning Strategist"),
4: ("Pinnacle of Humanity", "Living Aegis", "Astral Pathfinder"),
},
"elf": {
2: ("Moon Archer", "Woodland Keeper", "Windrunner"),
3: ("Forest Sovereign", "Ancient Grove Warden", "Wind Dancer"),
4: ("Starbound Archer", "Heart of the World Tree", "Skyway Sovereign"),
},
"dwarf": {
2: ("Weapon Master", "Mountain Bastion", "Runic Pathfinder"),
3: ("Legendary Smith", "Unbreachable Citadel", "Runic Wanderer"),
4: ("Archmaster of Steel", "Living Fortress", "Ancient Rune Walker"),
},
"orc": {
2: ("Blood Assault", "Unyielding Brute", "Hunter's Instinct"),
3: ("War Chieftain", "Unbreakable Warlord", "Shadow Hunter"),
4: ("Legendary Conqueror", "Clan Bastion", "Primal Stalker"),
},
"beastfolk": {
2: ("Spirit Hunter", "Shrine Keeper", "Ki Trickster"),
3: ("Sacred Predator", "Unshaken Kami Guardian", "Illusion Master"),
4: ("Celestial Beast", "Eternal Spirit Warden", "Moonpath Spirit"),
},
"dragonborn": {
2: ("Dragonheart", "Ancient Serpent Scales", "Winged Hunter"),
3: ("Flame Devourer", "Impenetrable Scales", "Wind Sovereign"),
4: ("Elder Dragon", "Heavenly Dragon Armor", "Astral Dragon"),
},
"fairy": {
2: ("Fey Duelist", "Flower Aegis", "Wind Spark"),
3: ("Thorn Queen", "Untouchable Blossom", "Firefly Dance"),
4: ("Fey Court Sovereign", "Eternal Floral Ward", "Starlit Moth"),
},
"undead": {
2: ("Soul Reaper", "Bone Bastion", "Incorporeal Wanderer"),
3: ("Grave Sovereign", "Unbroken Legion", "Phantom Hunter"),
4: ("Harbinger of Death", "Eternal Tomb", "Shadow of the Afterlife"),
},
"construct": {
2: ("Siege Automaton", "Adamantine Frame", "Precision Mechanism"),
3: ("Bastion Breaker", "Impenetrable Golem", "Runic Clockmaster"),
4: ("Titan of the First Forge", "Living Fortress", "Perfect Mechanism"),
},
"sea_folk": {
2: ("Tide Spear", "Reef Carapace", "Abyssal Current"),
3: ("Wave Sovereign", "Unbreakable Coral", "Abyss Hunter"),
4: ("Ocean Soul", "Eternal Reef Warden", "Current Sovereign"),
},
"winged": {
2: ("Sky Raider", "Winged Guardian", "Whirlwind Dancer"),
3: ("High Sovereign", "Sky Fortress", "Storm Falcon"),
4: ("Solar Archon", "Unassailable Sky Bastion", "Astral Wing"),
},
"giant_descendant": {
2: ("Mountain Crusher", "Stonehide", "Thunder Runner"),
3: ("War Titan", "Unyielding Colossus", "Storm Sovereign"),
4: ("Primordial Giant", "Living Mountain", "Sky Colossus"),
},
"shadowborn": {
2: ("Duskblade", "Shadow Armor", "Step Through Darkness"),
3: ("Abyssal Executioner", "Veil Unbroken", "Phantom Pathfinder"),
4: ("Night Sovereign", "Eternal Shroud", "Astral Shade"),
},
"demonborn": {
2: ("Infernal Executioner", "Hellforged Armor", "Ashen Stalker"),
3: ("Prince of Ruin", "Unbreakable Demonic Hide", "Flame Wanderer"),
4: ("Archfiend of War", "Eternal Hellbastion", "Astral Flame Demon"),
},
}
BEASTFOLK_PATRONS = {"inari", "amaterasu", "susanoo", "tsukuyomi"}
# Subtle built-in Origins model-color tints: race identity plus the chosen pantheon.
RACE_MODEL_COLORS = {
"human": (1.00,1.00,1.00), "elf": (0.90,1.00,0.88),
"dwarf": (1.00,0.90,0.78), "orc": (0.80,0.94,0.78),
"beastfolk": (1.00,0.88,0.76), "dragonborn": (1.00,0.84,0.78),
"fairy": (0.98,0.90,1.00), "undead": (0.82,0.88,1.00),
"construct": (0.88,0.92,1.00), "sea_folk": (0.78,0.95,1.00),
"winged": (0.92,0.97,1.00), "giant_descendant": (0.96,0.88,0.78),
"shadowborn": (0.82,0.78,1.00), "demonborn": (1.00,0.78,0.78),
}
PANTHEON_MODEL_COLORS = {
"greek": (0.86,0.92,1.00), "norse": (0.82,0.92,0.98),
"egyptian": (1.00,0.94,0.78), "japanese": (1.00,0.88,0.92),
"slavic": (0.88,1.00,0.86), "celtic": (0.86,1.00,0.90),
"chinese": (1.00,0.86,0.78), "hindu": (0.92,0.86,1.00),
"aztec": (0.82,1.00,0.96), "mesopotamian": (0.98,0.90,0.82),
"polynesian": (0.82,0.96,1.00),
}
# The three racial branches have their own physical identity.
RACE_STAT_ATTRIBUTES = {
"human": ("minecraft:generic.attack_damage","minecraft:generic.armor","minecraft:generic.movement_speed"),
"elf": ("minecraft:generic.movement_speed","minecraft:generic.attack_speed","minecraft:generic.max_health"),
"dwarf": ("minecraft:generic.armor","minecraft:generic.armor_toughness","minecraft:generic.max_health"),
"orc": ("minecraft:generic.attack_damage","minecraft:generic.knockback_resistance","minecraft:generic.max_health"),
"beastfolk": ("minecraft:generic.movement_speed","minecraft:generic.attack_speed","minecraft:generic.knockback_resistance"),
"dragonborn": ("minecraft:generic.attack_damage","minecraft:generic.armor_toughness","minecraft:generic.max_health"),
"fairy": ("minecraft:generic.movement_speed","minecraft:generic.attack_speed","minecraft:generic.max_health"),
"undead": ("minecraft:generic.armor","minecraft:generic.max_health","minecraft:generic.knockback_resistance"),
"construct": ("minecraft:generic.armor","minecraft:generic.armor_toughness","minecraft:generic.max_health"),
"sea_folk": ("minecraft:generic.armor","minecraft:generic.movement_speed","minecraft:generic.max_health"),
"winged": ("minecraft:generic.movement_speed","minecraft:generic.attack_speed","minecraft:generic.knockback_resistance"),
"giant_descendant": ("minecraft:generic.max_health","minecraft:generic.attack_damage","minecraft:generic.knockback_resistance"),
"shadowborn": ("minecraft:generic.movement_speed","minecraft:generic.attack_damage","minecraft:generic.armor"),
"demonborn": ("minecraft:generic.attack_damage","minecraft:generic.armor_toughness","minecraft:generic.max_health"),
}
STAT_VALUES = {
"minecraft:generic.attack_damage": (0.10,0.15,0.20,0.25),
"minecraft:generic.max_health": (0.5,1.0,1.5,2.0),
"minecraft:generic.movement_speed": (0.0015,0.0025,0.0035,0.0045),
"minecraft:generic.armor": (0.4,0.6,0.8,1.0),
"minecraft:generic.armor_toughness": (0.2,0.3,0.4,0.5),
"minecraft:generic.knockback_resistance": (0.05,0.075,0.10,0.125),
"minecraft:generic.attack_speed": (0.01,0.015,0.02,0.025),
}
ATTRIBUTE_LABELS = {
"minecraft:generic.attack_damage": ("Урон атаки", "Attack Damage"),
"minecraft:generic.max_health": ("Максимальное здоровье", "Maximum Health"),
"minecraft:generic.movement_speed": ("Скорость передвижения", "Movement Speed"),
"minecraft:generic.armor": ("Броня", "Armor"),
"minecraft:generic.armor_toughness": ("Твёрдость брони", "Armor Toughness"),
"minecraft:generic.knockback_resistance": ("Сопротивление отбрасыванию", "Knockback Resistance"),
"minecraft:generic.attack_speed": ("Скорость атаки", "Attack Speed"),
}
# Deity focus assigns a different trio of physical/defensive manifestations to its powers.
DEITY_ROLE_ATTRIBUTES = {
"COMBAT": ("minecraft:generic.attack_damage","minecraft:generic.armor","minecraft:generic.attack_speed"),
"MAGIC": ("minecraft:generic.max_health","minecraft:generic.attack_damage","minecraft:generic.movement_speed"),
"DEFENSE": ("minecraft:generic.armor","minecraft:generic.max_health","minecraft:generic.knockback_resistance"),
"RECOVERY": ("minecraft:generic.max_health","minecraft:generic.armor","minecraft:generic.movement_speed"),
"EXPLORATION": ("minecraft:generic.movement_speed","minecraft:generic.attack_speed","minecraft:generic.max_health"),
"ELEMENTAL": ("minecraft:generic.attack_damage","minecraft:generic.knockback_resistance","minecraft:generic.movement_speed"),
"BALANCED": ("minecraft:generic.armor","minecraft:generic.attack_damage","minecraft:generic.max_health"),
}
PANTHEONS = {"GREEK":"greek","NORSE":"norse","EGYPTIAN":"egyptian","JAPANESE":"japanese",
"SLAVIC":"slavic","CELTIC":"celtic","CHINESE":"chinese","HINDU":"hindu","AZTEC":"aztec",
"MESOPOTAMIAN":"mesopotamian","POLYNESIAN":"polynesian"}
FOCUS = {
"COMBAT": ("minecraft:generic.attack_damage", 0.15),
"MAGIC": ("minecraft:generic.max_health", 0.25),
"DEFENSE": ("minecraft:generic.armor", 0.25),
"RECOVERY": ("minecraft:generic.max_health", 0.35),
"EXPLORATION": ("minecraft:generic.movement_speed", 0.003),
"ELEMENTAL": ("minecraft:generic.attack_damage", 0.10),
"BALANCED": ("minecraft:generic.armor", 0.15),
}
PHASES = {1:"Пробуждение",2:"Возвышение",3:"Трансценденция",4:"Воплощение"}
PHASES_EN = {1:"Awakening",2:"Ascension",3:"Transcendence",4:"Incarnation"}
ROLE = {
"dominion": ("Власть","minecraft:generic.attack_damage",(0.20,0.25,0.30,0.35),"minecraft:lightning_rod"),
"ward": ("Эгида","minecraft:generic.armor",(0.25,0.35,0.45,0.55),"minecraft:shield"),
"grace": ("Грация","minecraft:generic.movement_speed",(0.003,0.004,0.005,0.006),"minecraft:feather"),
}
def put(root, rel, value):
    path = root / rel
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
def oid(path): return f"{NS}:{path}"
def pid(path): return f"{NS}:{path}"
def origin_cond(origin, layer): return {"type":"origins:origin","origin":origin,"layer":layer}
def level_cond(level): return {"type":"origins:resource","resource":pid("player_level_progress"),"comparison":">=","compare_to":level}
def and_cond(items): return items[0] if len(items)==1 else {"type":"origins:and","conditions":items}
def attr_power(attr, value, label):
    return {"type":"origins:attribute","modifier":{"attribute":attr,"operation":"addition","value":value,"name":label}}
def model_color_power(rgb):
    return {"type":"origins:model_color","red":rgb[0],"green":rgb[1],"blue":rgb[2],"alpha":1.0}
def validate_race_stage_aspects():
    expected_races = set(RACES)
    for label, mapping in (("ru", RACE_STAGE_ASPECTS), ("en", RACE_STAGE_ASPECTS_EN)):
        if set(mapping) != expected_races:
            raise SystemExit(f"Race stage aspects ({label}) do not cover the exact race catalog")
        for race, phases in mapping.items():
            if set(phases) != {2, 3, 4}:
                raise SystemExit(f"Race stage aspects ({label}) for {race} must define phases 2, 3 and 4")
            for phase, names in phases.items():
                if len(names) != 3 or len(set(names)) != 3 or any(not name.strip() for name in names):
                    raise SystemExit(f"Race stage aspects ({label}) for {race} phase {phase} need three distinct names")


def validate_stat_progression():
    """Catch missing, duplicate or non-monotonic passive stat profiles before resources are emitted."""
    expected_races = set(RACES)
    race_maps = {
        "race branch names": RACE_BRANCHES,
        "race stat attributes": RACE_STAT_ATTRIBUTES,
        "race model colors": RACE_MODEL_COLORS,
    }
    for label, mapping in race_maps.items():
        if set(mapping) != expected_races:
            raise SystemExit(f"{label} do not cover the exact race catalog")
    for attribute, values in STAT_VALUES.items():
        if len(values) != 4 or any(value < 0 for value in values):
            raise SystemExit(f"Stat profile {attribute} must have four non-negative phase values")
        if any(values[index] > values[index + 1] for index in range(3)):
            raise SystemExit(f"Stat profile {attribute} decreases between evolution phases")
    for race in RACES:
        attributes = RACE_STAT_ATTRIBUTES[race]
        if len(attributes) != 3 or len(set(attributes)) != 3:
            raise SystemExit(f"Race {race} must have three distinct branch attributes")
        if any(attribute not in STAT_VALUES for attribute in attributes):
            raise SystemExit(f"Race {race} references an unknown stat profile")
        names = RACE_BRANCHES[race]
        if len(names) != 3 or len(set(names)) != 3 or any(not name.strip() for name in names):
            raise SystemExit(f"Race {race} must have three distinct initial forms")
    for focus, attributes in DEITY_ROLE_ATTRIBUTES.items():
        if focus not in FOCUS or len(attributes) != 3 or len(set(attributes)) != 3:
            raise SystemExit(f"Deity focus {focus} must map to three distinct stat attributes")
        if any(attribute not in STAT_VALUES for attribute in attributes):
            raise SystemExit(f"Deity focus {focus} references an unknown stat profile")


def validate_deity_ability_coverage(repo_root, catalog_ids):
    """Ensure every deity has one active ability, cooldown profile and execution branch."""
    core = repo_root / "src" / "main" / "java" / "com" / "worldsbeyond" / "core"
    ability_path = core / "DivineAbilityCatalog.java"
    cooldown_path = core / "DivineAbilityCooldowns.java"
    execution_path = core / "DivineAbilityExecution.java"
    rules_path = core / "EvolutionTreeRules.java"
    for path in (ability_path, cooldown_path, execution_path, rules_path):
        if not path.is_file():
            raise SystemExit(f"Missing deity ability source file: {path}")

    ability_source = ability_path.read_text(encoding="utf-8")
    cooldown_source = cooldown_path.read_text(encoding="utf-8")
    execution_source = execution_path.read_text(encoding="utf-8")
    rules_source = rules_path.read_text(encoding="utf-8")

    ability_ids = re.findall(r'\ba\("([^"]+)"\s*,', ability_source)
    cooldown_blocks = re.findall(r'add\(profiles,\s*\d+,([\s\S]*?)\);', cooldown_source)
    cooldown_ids = [identifier for block in cooldown_blocks
                    for identifier in re.findall(r'"([a-z][a-z0-9_]*)"', block)]
    # The first switch maps deity IDs to particles; the final switch executes the unique ability.
    switch_start = execution_source.rfind("switch (deityId)")
    if switch_start < 0:
        raise SystemExit("DivineAbilityExecution has no deityId execution switch")
    execution_ids = re.findall(r'case\s+"([a-z][a-z0-9_]*)"\s*->',
                               execution_source[switch_start:])

    expected = set(catalog_ids)
    groups = {
        "active ability": ability_ids,
        "cooldown profile": cooldown_ids,
        "signature execution": execution_ids,
    }
    for label, identifiers in groups.items():
        found = set(identifiers)
        missing = sorted(expected - found)
        extra = sorted(found - expected)
        duplicates = sorted({value for value in identifiers if identifiers.count(value) > 1})
        if missing or extra or duplicates or len(identifiers) != len(expected):
            raise SystemExit(
                f"Deity {label} coverage mismatch: missing={missing}, extra={extra}, duplicates={duplicates}")
    for method in ("divineDamageMultiplier", "divineDurationBonusTicks", "divineRadiusBonusBlocks"):
        if method not in rules_source or method not in execution_source:
            raise SystemExit(f"Deity evolution branch scaling is not connected: {method}")
    return {
        "deity_abilities": len(ability_ids),
        "deity_cooldown_profiles": len(cooldown_ids),
        "deity_signature_executions": len(execution_ids),
    }


def validate_evolution_layer_groups(data, label, layers, expected_groups, expected_forms, lang_ru, lang_en):
    """Fail the build if a parent has anything other than three unique direct children."""
    for phase in range(1, 5):
        groups = layers[phase]
        if len(groups) != expected_groups[phase]:
            raise SystemExit(f"{label} phase {phase}: {len(groups)} parent groups != {expected_groups[phase]}")
        seen = set()
        for group_index, group in enumerate(groups):
            children = group.get("origins", [])
            if len(children) != 3 or len(set(children)) != 3:
                raise SystemExit(f"{label} phase {phase}, group {group_index}: expected exactly 3 unique children")
            if label == "Divine evolution" and phase == 4:
                condition = group.get("condition", {})
                conditions = condition.get("conditions", [condition])
                level_gate = [item for item in conditions
                              if item.get("type") == "origins:resource"
                              and item.get("resource") == pid("player_level_progress")]
                parent_gate = [item for item in conditions
                               if item.get("type") == "origins:origin"]
                if len(conditions) != 2 or len(level_gate) != 1 or level_gate[0].get("compare_to") != 160:
                    raise SystemExit(f"{label} phase 4, group {group_index}: expected only the level-160 and parent gates")
                if len(parent_gate) != 1 or "layer" in parent_gate[0]:
                    raise SystemExit(f"{label} phase 4, group {group_index}: parent gate must use the unique origin ID without a redundant layer ID")
                child_match = re.fullmatch(r"divine/([^/]+)/p4_([123]+)", children[0].split(":", 1)[1])
                if child_match is None:
                    raise SystemExit(f"{label} phase 4, group {group_index}: malformed deity child path")
                expected_parent = oid(f"divine/{child_match.group(1)}/p3_{child_match.group(2)[:-1]}")
                if parent_gate[0].get("origin") != expected_parent:
                    raise SystemExit(f"{label} phase 4, group {group_index}: parent gate does not match the exact previous deity path")
            parent_code = None
            child_titles = []
            for origin_id in children:
                namespace, path = origin_id.split(":", 1)
                match = re.search(rf"/p{phase}_([123]+)$", path)
                if namespace != NS or match is None:
                    raise SystemExit(f"{label} phase {phase}: malformed child origin {origin_id}")
                code = match.group(1)
                if len(code) != phase:
                    raise SystemExit(f"{label} phase {phase}: wrong path length in {origin_id}")
                current_parent = code[:-1]
                if parent_code is None:
                    parent_code = current_parent
                elif parent_code != current_parent:
                    raise SystemExit(f"{label} phase {phase}: one group mixes different parent paths")
                if origin_id in seen:
                    raise SystemExit(f"{label} phase {phase}: duplicate child origin {origin_id}")
                seen.add(origin_id)
                origin_file = data / namespace / "origins" / f"{path}.json"
                if not origin_file.is_file():
                    raise SystemExit(f"{label} phase {phase}: missing generated origin {origin_file}")
                translation_key = f"origin.{NS}.{path}"
                for locale, language in (("ru_ru", lang_ru), ("en_us", lang_en)):
                    if translation_key + ".name" not in language or translation_key + ".description" not in language:
                        raise SystemExit(f"{label} phase {phase}: missing {locale} translation for {origin_id}")
                child_titles.append(lang_ru[translation_key + ".name"])
                origin = json.loads(origin_file.read_text(encoding="utf-8"))
                for power_id in origin.get("powers", []):
                    power_namespace, power_path = power_id.split(":", 1)
                    power_file = data / power_namespace / "powers" / f"{power_path}.json"
                    if not power_file.is_file():
                        raise SystemExit(f"{label} phase {phase}: {origin_id} references missing power {power_id}")
                    power = json.loads(power_file.read_text(encoding="utf-8"))
                    if power.get("type") == "origins:action_on_callback" and "chosen" in power_path:
                        actions = [power.get(field) for field in
                            ("entity_action_gained", "entity_action_added", "entity_action_chosen")]
                        if any(not isinstance(action, dict) or action.get("type") != "origins:execute_command"
                               for action in actions):
                            raise SystemExit(f"{label} phase {phase}: callback {power_id} is missing a lifecycle action")
                        commands = {action.get("command", "") for action in actions}
                        if len(commands) != 1:
                            raise SystemExit(f"{label} phase {phase}: callback {power_id} has inconsistent lifecycle commands")
                        if code not in next(iter(commands)).split():
                            raise SystemExit(f"{label} phase {phase}: callback {power_id} does not carry its exact path")
            if len(set(child_titles)) != 3:
                raise SystemExit(f"{label} phase {phase}, group {group_index}: child names are not unique")
        if len(seen) != expected_forms[phase]:
            raise SystemExit(f"{label} phase {phase}: {len(seen)} unique forms != {expected_forms[phase]}")


def validate_json_resources(data):
    """Parse every generated JSON resource before Gradle packages it into the mod JAR."""
    for resource in data.rglob("*.json"):
        try:
            json.loads(resource.read_text(encoding="utf-8"))
        except (OSError, json.JSONDecodeError) as error:
            raise SystemExit(f"Invalid generated JSON {resource}: {error}") from error


def _local_resource_path(data, identifier, resource_kind):
    namespace, path = identifier.split(":", 1)
    if namespace != NS:
        return None
    return data / namespace / resource_kind / f"{path}.json"


def _iter_origin_ids(entries):
    for entry in entries or []:
        if isinstance(entry, str):
            yield entry
        elif isinstance(entry, dict):
            yield from _iter_origin_ids(entry.get("origins", []))


def _validate_local_condition_refs(data, condition, owner):
    if not isinstance(condition, dict):
        return
    if condition.get("type") == "origins:origin":
        value = condition.get("origin")
        for identifier in value if isinstance(value, list) else [value]:
            if isinstance(identifier, str):
                target = _local_resource_path(data, identifier, "origins")
                if target is not None and not target.is_file():
                    raise SystemExit(f"{owner} references missing origin condition {identifier}")
    resource = condition.get("resource")
    if isinstance(resource, str):
        target = _local_resource_path(data, resource, "powers")
        if target is not None and not target.is_file():
            raise SystemExit(f"{owner} references missing resource power {resource}")
    for value in condition.values():
        if isinstance(value, dict):
            _validate_local_condition_refs(data, value, owner)
        elif isinstance(value, list):
            for item in value:
                if isinstance(item, dict):
                    _validate_local_condition_refs(data, item, owner)


def validate_all_origin_resources(data, lang_ru, lang_en):
    """Validate all Origins, powers, layer entries, local conditions and language keys."""
    origin_count = 0
    power_reference_count = 0
    layer_count = 0
    for namespace_dir in data.iterdir():
        if not namespace_dir.is_dir():
            continue
        namespace = namespace_dir.name
        origin_root = namespace_dir / "origins"
        if origin_root.is_dir():
            for origin_file in origin_root.rglob("*.json"):
                origin_count += 1
                relative = origin_file.relative_to(origin_root).with_suffix("")
                origin_id = f"{namespace}:{relative.as_posix()}"
                origin = json.loads(origin_file.read_text(encoding="utf-8"))
                for power_id in origin.get("powers", []):
                    power_namespace, power_path = power_id.split(":", 1)
                    if power_namespace == NS:
                        power_file = data / power_namespace / "powers" / f"{power_path}.json"
                        if not power_file.is_file():
                            raise SystemExit(f"{origin_id} references missing power {power_id}")
                        power_reference_count += 1
                if namespace == NS:
                    translation_key = f"origin.{NS}.{relative.as_posix()}"
                    for locale, language in (("ru_ru", lang_ru), ("en_us", lang_en)):
                        if translation_key + ".name" not in language:
                            raise SystemExit(f"{origin_id} is missing {locale} name")
                        if translation_key + ".description" not in language:
                            raise SystemExit(f"{origin_id} is missing {locale} description")
        layer_root = namespace_dir / "origin_layers"
        if layer_root.is_dir():
            for layer_file in layer_root.rglob("*.json"):
                layer_count += 1
                relative = layer_file.relative_to(layer_root).with_suffix("")
                layer_id = f"{namespace}:{relative.as_posix()}"
                layer = json.loads(layer_file.read_text(encoding="utf-8"))
                for origin_id in _iter_origin_ids(layer.get("origins", [])):
                    target = _local_resource_path(data, origin_id, "origins")
                    if target is not None and not target.is_file():
                        raise SystemExit(f"{layer_id} references missing origin {origin_id}")
                for group in layer.get("origins", []):
                    if isinstance(group, dict):
                        _validate_local_condition_refs(data, group.get("condition"), layer_id)
                layer_name = layer.get("name")
                if namespace == NS or layer_name in ("layer.origins.origin.name",):
                    for locale, language in (("ru_ru", lang_ru), ("en_us", lang_en)):
                        if isinstance(layer_name, str) and layer_name.startswith("layer.") and layer_name not in language:
                            raise SystemExit(f"{layer_id} is missing {locale} layer name {layer_name}")
    return origin_count, power_reference_count, layer_count



def main(out, catalog):
    validate_race_stage_aspects()
    validate_stat_progression()
    source = catalog.read_text(encoding="utf-8")
    entries = re.findall(r'deity\(\s*"([^"]+)"\s*,\s*"([^"]+)"\s*,\s*Pantheon\.([A-Z_]+)\s*,\s*Focus\.([A-Z_]+)', source)
    if len(entries) != 65 or len({e[0] for e in entries}) != 65:
        raise SystemExit(f"DivineCatalog mismatch: expected 65 unique entries, got {len(entries)}")
    deities = []
    for deity_id, name, pantheon, focus in entries:
        slug = PANTHEONS.get(pantheon)
        if slug is None or deity_id not in THEMES:
            raise SystemExit(f"Missing theme/pantheon mapping for {deity_id}/{pantheon}")
        deities.append((deity_id, name, slug, focus))
    catalog_ids={d[0] for d in deities}
    if set(THEMES) != catalog_ids:
        raise SystemExit("THEMES and DivineCatalog IDs are not identical")
    if set(THEMES_EN) != catalog_ids:
        raise SystemExit("THEMES_EN and DivineCatalog IDs are not identical")
    if set(RACE_BRANCHES_EN) != set(RACES):
        raise SystemExit("RACE_BRANCHES_EN and RACES are not identical")
    if set(RACE_NAMES_EN) != set(RACES) or set(RACE_DESCRIPTIONS_EN) != set(RACES):
        raise SystemExit("English race names/descriptions and RACES are not identical")
    repo_root=Path(__file__).resolve().parents[1]
    ability_coverage=validate_deity_ability_coverage(repo_root,{d[0] for d in deities})
    if out.exists(): shutil.rmtree(out)
    out.mkdir(parents=True, exist_ok=True)
    data, lang_ru, lang_en = out/"data", {}, {}
    put(data, f"{NS}/powers/player_level_progress.json", {"type":"origins:resource","min":0,"max":21863,"start_value":0,"hud_render":{"should_render":False}})
    race_ids = []
    for i, (race, (name, desc, _pantheons, icon, attr, val)) in enumerate(RACES.items()):
        rid = oid(f"races/{race}"); race_ids.append(rid)
        put(data, f"{NS}/powers/races/{race}_heritage.json", attr_power(attr,val,f"Наследие: {name}"))
        put(data, f"{NS}/powers/races/{race}_appearance.json", model_color_power(RACE_MODEL_COLORS[race]))
        race_sync_action={"type":"origins:execute_command","command":f"worldsbeyond origins_race_selected {race}","permission_level":4}
        put(data, f"{NS}/powers/races/{race}_sync.json", {
            "type":"origins:action_on_callback",
            "entity_action_gained":race_sync_action,
            "entity_action_added":race_sync_action,
            "entity_action_chosen":race_sync_action})
        put(data, f"{NS}/origins/races/{race}.json", {"powers":[pid("player_level_progress"),pid(f"races/{race}_heritage"),pid(f"races/{race}_appearance"),pid(f"races/{race}_sync")],"icon":icon,"order":i,"impact":1})
        lang_ru[f"origin.worldsbeyond.races/{race}.name"] = name
        attribute_ru, attribute_en = ATTRIBUTE_LABELS[attr]
        lang_ru[f"origin.worldsbeyond.races/{race}.description"] = (
            desc + f" Наследие: +{val:g} к характеристике «{attribute_ru}». "
            f" Расовая особенность: {RACE_ABILITIES_RU[race]}. "
            "Четыре независимые фазы собственной эволюции.")
        lang_en[f"origin.worldsbeyond.races/{race}.name"] = RACE_NAMES_EN[race]
        lang_en[f"origin.worldsbeyond.races/{race}.description"] = (
            RACE_DESCRIPTIONS_EN[race] + f" Heritage: +{val:g} to {attribute_en}. "
            f" Racial trait: {RACE_ABILITIES_EN[race]}. "
            "Four independent racial evolution phases.")
    put(data,"origins/origin_layers/origin.json",{"replace":True,"order":0,"name":"layer.origins.origin.name","origins":race_ids,"allow_random":False})
    lang_ru["layer.origins.origin.name"]="расы Worlds Beyond"
    lang_en["layer.origins.origin.name"]="Worlds Beyond races"
    eligible = defaultdict(list)
    for race, (_n,_d,pantheons,*_rest) in RACES.items():
        for deity_id, name, pantheon, focus in deities:
            compatible = pantheon in pantheons
            if race == "beastfolk":
                compatible = deity_id in BEASTFOLK_PATRONS
            if compatible:
                eligible[race].append(oid(f"patrons/{deity_id}"))
    patron_groups=[]
    for race, origins in eligible.items():
        patron_groups.append({"condition":origin_cond(oid(f"races/{race}"),"origins:origin"),"origins":origins})
    put(data,f"{NS}/origin_layers/patron.json",{"order":1,"name":"layer.worldsbeyond.patron.name","origins":patron_groups,"allow_random":False})
    lang_ru["layer.worldsbeyond.patron.name"]="божественного покровителя"
    lang_en["layer.worldsbeyond.patron.name"]="divine patron"
    for index,(deity_id,name,pantheon,focus) in enumerate(deities):
        aspects=THEMES[deity_id]
        attr,val=FOCUS[focus]
        dp=f"patrons/{deity_id}_boon"
        sp=f"patrons/{deity_id}_sync"
        put(data,f"{NS}/powers/{dp}.json",attr_power(attr,val,f"Дар {name}"))
        put(data,f"{NS}/powers/patrons/{deity_id}_appearance.json",
            model_color_power(PANTHEON_MODEL_COLORS[pantheon]))
        action={"type":"origins:execute_command","command":f"worldsbeyond deity origins_sync {deity_id}","permission_level":4}
        put(data,f"{NS}/powers/{sp}.json",{"type":"origins:action_on_callback","entity_action_gained":action,"entity_action_added":action,"entity_action_chosen":action})
        path=f"patrons/{deity_id}"
        put(data,f"{NS}/origins/{path}.json",{"powers":[pid(dp),pid(f"patrons/{deity_id}_appearance"),pid(sp)],"icon":"minecraft:amethyst_shard","order":index,"impact":1})
        lang_ru[f"origin.worldsbeyond.{path}.name"]=name
        attribute_ru, attribute_en = ATTRIBUTE_LABELS[attr]
        deity_name_en=deity_id.replace("_"," ").title()
        aspects_en=THEMES_EN[deity_id]
        lang_ru[f"origin.worldsbeyond.{path}.description"]=(
            f"Покровительство {name}. Дар: +{val:g} к характеристике «{attribute_ru}». "
            f"Четыре фазы и 81 завершённый путь. Аспекты: {', '.join(aspects)}.")
        lang_en[f"origin.worldsbeyond.{path}.name"]=deity_name_en
        lang_en[f"origin.worldsbeyond.{path}.description"]=(
            f"Patronage of {deity_name_en}. Boon: +{val:g} to {attribute_en}. "
            f"Four phases and 81 completed paths. Aspects: {', '.join(aspects_en)}.")
    # Independent racial trees: 14 races × (3 + 9 + 27 + 81).
    race_phase_layers={p:[] for p in range(1,5)}
    race_phase_counts=defaultdict(int)
    for race,(race_name,_desc,_pantheons,_icon,_attr,_val) in RACES.items():
        for phase in range(1,5):
            for branch,(role,(label,attribute,values,icon)) in enumerate(ROLE.items(),start=1):
                race_attribute=RACE_STAT_ATTRIBUTES[race][branch-1]
                race_value=STAT_VALUES[race_attribute][phase-1]
                put(data,f"{NS}/powers/race_evolution/{race}/phase_{phase}_{role}.json",
                    attr_power(race_attribute,race_value,f"{race_name}: {label} — фаза {phase}"))
        for phase in range(1,5):
            threshold=phase*40
            parents=[""] if phase==1 else ["".join(map(str,p)) for p in product((1,2,3),repeat=phase-1)]
            for parent in parents:
                children=[]
                for branch,(role,(label,attribute,values,icon)) in enumerate(ROLE.items(),start=1):
                    code=f"{parent}{branch}"
                    path=f"race_evolution/{race}/p{phase}_{code}"
                    children.append(oid(path))
                    route=[RACE_BRANCHES[race][int(code[0])-1]] + [
                        RACE_STAGE_ASPECTS[race][stage][int(ch)-1]
                        for stage,ch in enumerate(code[1:],start=2)]
                    race_attribute=RACE_STAT_ATTRIBUTES[race][branch-1]
                    race_value=STAT_VALUES[race_attribute][phase-1]
                    attribute_ru,attribute_en=ATTRIBUTE_LABELS[race_attribute]
                    title=f"{PHASES[phase]}: {' → '.join(route)} — {attribute_ru}"
                    callback_name=f"race_evolution/{race}/phase_{phase}_{code}_chosen"
                    callback_action={"type":"origins:execute_command",
                        "command":f"worldsbeyond race evolution_chosen {race} {phase} {code}","permission_level":4}
                    put(data,f"{NS}/powers/{callback_name}.json",
                        {"type":"origins:action_on_callback","entity_action_gained":callback_action,
                         "entity_action_added":callback_action,"entity_action_chosen":callback_action})
                    callback=pid(callback_name)
                    put(data,f"{NS}/origins/{path}.json",
                        {"powers":[pid(f"race_evolution/{race}/phase_{phase}_{role}"),callback],
                         "icon":icon,"order":branch-1,"impact":1})
                    lang_ru[f"origin.worldsbeyond.{path}.name"]=title
                    lang_ru[f"origin.worldsbeyond.{path}.description"]=(
                        f"Уровень {threshold}. Путь: {' → '.join(route)}. "
                        f"Пассивный бонус: +{race_value:g} к характеристике «{attribute_ru}». "
                        "Это продолжение именно выбранной формы; соседние ветви закрыты.")
                    route_en=[RACE_BRANCHES_EN[race][int(code[0])-1]] + [
                        RACE_STAGE_ASPECTS_EN[race][stage][int(ch)-1]
                        for stage,ch in enumerate(code[1:],start=2)]
                    lang_en[f"origin.worldsbeyond.{path}.name"]=(
                        f"{PHASES_EN[phase]}: {' -> '.join(route_en)} — {attribute_en}")
                    lang_en[f"origin.worldsbeyond.{path}.description"]=(
                        f"Player level {threshold}. Path: {' -> '.join(route_en)}. "
                        f"Passive bonus: +{race_value:g} to {attribute_en}. "
                        "This is a continuation of the selected form; sibling branches are locked.")
                    race_phase_counts[phase]+=1
                conditions=[origin_cond(oid(f"races/{race}"),"origins:origin"),level_cond(threshold)]
                if phase>1:
                    conditions.append(origin_cond(oid(f"race_evolution/{race}/p{phase-1}_{parent}"),
                        f"{NS}:race_evolution_{phase-1}"))
                race_phase_layers[phase].append({"condition":and_cond(conditions),"origins":children})
    for phase in range(1,5):
        layer=f"race_evolution_{phase}"
        put(data,f"{NS}/origin_layers/{layer}.json",{
            "order":phase+1,"name":f"layer.{NS}.{layer}.name",
            "origins":race_phase_layers[phase],"allow_random":False})
        lang_ru[f"layer.{NS}.{layer}.name"]=f"расовой эволюции — фаза {phase}"
        lang_en[f"layer.{NS}.{layer}.name"]=f"racial evolution — phase {phase}"

    # Each deity has its own dependent 3^4 tree.
    phase_layers={p:[] for p in range(1,5)}
    phase_counts=defaultdict(int)
    for deity_id,name,pantheon,focus in deities:
        deity_name_en=deity_id.replace("_"," ").title()
        aspects=THEMES[deity_id]
        for phase in range(1,5):
            for branch,(role,(label,attribute,values,icon)) in enumerate(ROLE.items(),start=1):
                deity_attribute=DEITY_ROLE_ATTRIBUTES[focus][branch-1]
                deity_value=STAT_VALUES[deity_attribute][phase-1]
                put(data,f"{NS}/powers/evolution/{deity_id}/phase_{phase}_{role}.json",
                    attr_power(deity_attribute,deity_value,f"{name}: {label} — фаза {phase}"))
        for phase in range(1,5):
            threshold=phase*40
            parents=[""] if phase==1 else ["".join(map(str,p)) for p in product((1,2,3),repeat=phase-1)]
            for parent in parents:
                children=[]
                for branch,(role,(label,attribute,values,icon)) in enumerate(ROLE.items(),start=1):
                    code=f"{parent}{branch}"
                    path=f"divine/{deity_id}/p{phase}_{code}"
                    children.append(oid(path))
                    route=[aspects[int(ch)-1] for ch in code]
                    deity_attribute=DEITY_ROLE_ATTRIBUTES[focus][branch-1]
                    deity_value=STAT_VALUES[deity_attribute][phase-1]
                    attribute_ru,attribute_en=ATTRIBUTE_LABELS[deity_attribute]
                    title=f"{PHASES[phase]}: {' → '.join(route)} — {attribute_ru}"
                    callback_name=f"evolution/{deity_id}/phase_{phase}_{code}_chosen"
                    callback_action={"type":"origins:execute_command",
                        "command":f"worldsbeyond deity evolution_chosen {phase} {code} {deity_id}","permission_level":4}
                    put(data,f"{NS}/powers/{callback_name}.json",
                        {"type":"origins:action_on_callback","entity_action_gained":callback_action,
                         "entity_action_added":callback_action,"entity_action_chosen":callback_action})
                    callback=pid(callback_name)
                    put(data,f"{NS}/origins/{path}.json",
                        {"powers":[pid(f"evolution/{deity_id}/phase_{phase}_{role}"),callback],
                         "icon":icon,"order":branch-1,"impact":1})
                    lang_ru[f"origin.worldsbeyond.{path}.name"]=title
                    lang_ru[f"origin.worldsbeyond.{path}.description"]=(
                        f"Уровень {threshold}. Аспект {name}: {' → '.join(route)}. "
                        f"Пассивный бонус: +{deity_value:g} к характеристике «{attribute_ru}». "
                        "Выбор продолжает именно эту божественную ветвь.")
                    route_en=[THEMES_EN[deity_id][int(ch)-1] for ch in code]
                    lang_en[f"origin.worldsbeyond.{path}.name"]=(
                        f"{PHASES_EN[phase]}: {' -> '.join(route_en)} — {attribute_en}")
                    lang_en[f"origin.worldsbeyond.{path}.description"]=(
                        f"Player level {threshold}. {deity_name_en}'s aspect path: {' -> '.join(route_en)}. "
                        f"Passive bonus: +{deity_value:g} to {attribute_en}. "
                        "This choice continues this exact divine branch.")
                    phase_counts[phase]+=1
                # Phase 4's parent origin is globally unique to its deity and path.
                # The patron check is therefore redundant once that parent exists; omitting it
                # keeps this single dynamic-registry entry below Calio's 1 MiB packet ceiling.
                conditions=[level_cond(threshold)]
                if phase<4:
                    conditions.insert(0,origin_cond(oid(f"patrons/{deity_id}"),f"{NS}:patron"))
                if phase>1:
                    parent_condition=origin_cond(oid(f"divine/{deity_id}/p{phase-1}_{parent}"),
                        f"{NS}:divine_evolution_{phase-1}")
                    if phase==4:
                        # OriginCondition without "layer" checks the unique parent across all layers.
                        parent_condition.pop("layer")
                    conditions.append(parent_condition)
                phase_layers[phase].append({"condition":and_cond(conditions),"origins":children})
    for phase in range(1,5):
        layer=f"divine_evolution_{phase}"
        layer_data={
            "order":phase+5,"name":f"layer.{NS}.{layer}.name",
            "origins":phase_layers[phase],"allow_random":False}
        if phase==4:
            # Calio serializes one origin-layer registry entry per packet chunk. Keep this
            # entry comfortably below the 1 MiB payload limit; whitespace is excluded.
            compact_size=len(json.dumps(layer_data,ensure_ascii=False,separators=(",",":")).encode("utf-8"))
            if compact_size>700_000:
                raise SystemExit(f"Divine evolution phase 4 exceeds the safe registry payload budget: {compact_size} bytes")
            print(f"Divine evolution phase 4 compact registry payload: {compact_size} bytes")
        put(data,f"{NS}/origin_layers/{layer}.json",layer_data)
        lang_ru[f"layer.{NS}.{layer}.name"]=f"божественной эволюции — фаза {phase}"
        lang_en[f"layer.{NS}.{layer}.name"]=f"divine evolution — phase {phase}"
    overlays=out/"origins_lang_overlay"; overlays.mkdir(parents=True,exist_ok=True)
    (overlays/"ru_ru.json").write_text(json.dumps(lang_ru,ensure_ascii=False,indent=2)+"\n",encoding="utf-8")
    (overlays/"en_us.json").write_text(json.dumps(lang_en,ensure_ascii=False,indent=2)+"\n",encoding="utf-8")
    expected={1:195,2:585,3:1755,4:5265}
    for phase,count in expected.items():
        if phase_counts[phase]!=count: raise SystemExit(f"Deity phase {phase}: {phase_counts[phase]} != {count}")
    parent_counts={p:len(phase_layers[p]) for p in range(1,5)}
    if parent_counts!={1:65,2:195,3:585,4:1755}: raise SystemExit(f"Deity parent groups wrong: {parent_counts}")
    expected_race={1:42,2:126,3:378,4:1134}
    for phase,count in expected_race.items():
        if race_phase_counts[phase]!=count: raise SystemExit(f"Race phase {phase}: {race_phase_counts[phase]} != {count}")
    race_parent_counts={p:len(race_phase_layers[p]) for p in range(1,5)}
    if race_parent_counts!={1:14,2:42,3:126,4:378}: raise SystemExit(f"Race parent groups wrong: {race_parent_counts}")
    validate_evolution_layer_groups(data, "Racial evolution", race_phase_layers,
        race_parent_counts, expected_race, lang_ru, lang_en)
    validate_evolution_layer_groups(data, "Divine evolution", phase_layers,
        parent_counts, expected, lang_ru, lang_en)
    validate_json_resources(data)
    validated_origins, validated_power_refs, validated_layers = validate_all_origin_resources(
        data, lang_ru, lang_en)
    beastfolk_ids={x.split(":",1)[1].split("/",1)[1] for x in eligible["beastfolk"]}
    if len(beastfolk_ids)!=4 or beastfolk_ids!=BEASTFOLK_PATRONS:
        raise SystemExit("Beastfolk must have exactly Inari, Amaterasu, Susanoo and Tsukuyomi")
    covered={d[0] for d in deities if any(oid(f"patrons/{d[0]}") in origins for origins in eligible.values())}
    if covered != {d[0] for d in deities}: raise SystemExit("Every deity must be compatible with at least one race")
    manifest={"races":14,"deities":65,"forms_per_race":120,"forms_per_deity":120,
        "completed_paths_per_race":81,"completed_paths_per_deity":81,
        "completed_race_paths":1134,"completed_deity_paths":5265,"all_completed_paths":6399,
        "race_evolution_forms":1680,"deity_evolution_forms":7800,"total_evolution_forms":9480,
        "race_phase_forms":expected_race,"deity_phase_forms":expected,
        "race_layer_parent_groups":race_parent_counts,"deity_layer_parent_groups":parent_counts,
        "generated_race_stat_powers":168,"generated_race_callback_powers":1680,
        "generated_deity_stat_powers":780,"generated_deity_callback_powers":7800,
        "validated_race_parent_groups":race_parent_counts,
        "validated_deity_parent_groups":parent_counts,
        "validated_json_resources":sum(1 for _ in data.rglob("*.json")),
        "validated_origin_resources":validated_origins,
        "validated_power_references":validated_power_refs,
        "validated_origin_layers":validated_layers,
        **ability_coverage}
    (out/"origins_evolution_manifest.json").write_text(json.dumps(manifest,ensure_ascii=False,indent=2)+"\n",encoding="utf-8")
    print(json.dumps(manifest,ensure_ascii=False))
if __name__=="__main__":
    if len(sys.argv)<3: raise SystemExit("usage: generate_origins_evolution.py OUTPUT_DIR DIVINE_CATALOG_JAVA")
    main(Path(sys.argv[1]),Path(sys.argv[2]))
