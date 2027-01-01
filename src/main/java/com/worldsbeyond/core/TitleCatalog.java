package com.worldsbeyond.core;

import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.function.Predicate;

/** Server-owned title definitions. The catalogue itself is safe to display on the client. */
public final class TitleCatalog {
    public enum Rarity {
        COMMON("Обычный", 0xA7A7A7),
        UNCOMMON("Необычный", 0x55B65B),
        RARE("Редкий", 0x4C8FD9),
        EPIC("Эпический", 0xA66AE0),
        LEGENDARY("Легендарный", 0xE2A83B),
        MYTHIC("Мифический", 0xE66AAE);

        private final String displayName;
        private final int color;

        Rarity(String displayName, int color) {
            this.displayName = displayName;
            this.color = color;
        }

        public String displayName() { return displayName; }
        public int color() { return color; }
    }

    public enum Category {
        ALL("Все титулы"),
        FLOORS("Этажи"),
        EXPLORATION("Атлас"),
        STORIES("Истории"),
        DIVINE("Божественный путь"),
        GUILD("Гильдия"),
        COMBAT("Сражения");

        private final String label;
        Category(String label) { this.label = label; }
        public String label() { return label; }
    }

    /** Snapshot of one title's server-calculated unlock progress. */
    public record Progress(int current, int target) {
        public Progress {
            target = Math.max(1, target);
            current = Math.max(0, Math.min(current, target));
        }
        public float fraction() { return (float) current / (float) target; }
    }

    /** One active title grants one controlled passive profile; profiles never stack. */
    public enum Bonus {
        NONE("Без усиления", "Этот титул — знак пройденного испытания без боевого эффекта.", null, -1, null, -1),
        TRAVELER("Скорость I", "Скорость I: немного быстрее передвижение по этажам.", "minecraft:speed", 0, null, -1),
        SCOUT("Ночное зрение I + Медленное падение I", "Ночное зрение I и Медленное падение I помогают исследовать высоту и темноту.", "minecraft:night_vision", 0, "minecraft:slow_falling", 0),
        VANGUARD("Сила I", "Сила I: небольшой прирост урона в ближнем бою.", "minecraft:strength", 0, null, -1),
        WARDEN("Сопротивление I", "Сопротивление I: уменьшает получаемый урон.", "minecraft:resistance", 0, null, -1),
        PATHFINDER("Скорость I + Прыгучесть I", "Скорость I и Прыгучесть I делают перемещение по опасным местам удобнее.", "minecraft:speed", 0, "minecraft:jump_boost", 0),
        CARTOGRAPHER("Ночное зрение I + Удача I", "Ночное зрение I и Удача I — бонус для исследователя и собирателя.", "minecraft:night_vision", 0, "minecraft:luck", 0),
        CHRONICLER("Удача I + Спешка I", "Удача I и Спешка I помогают находить полезное и быстрее добывать ресурсы.", "minecraft:luck", 0, "minecraft:haste", 0),
        STORYKEEPER("Регенерация I + Поглощение I", "Регенерация I и Поглощение I дают устойчивость в долгих приключениях.", "minecraft:regeneration", 0, "minecraft:absorption", 0),
        DIVINE("Сопротивление I + Поглощение I", "Сопротивление I и Поглощение I отражают благословение покровителя.", "minecraft:resistance", 0, "minecraft:absorption", 0),
        ELITE("Сила I + Скорость I", "Сила I и Скорость I подходят для активного боевого стиля.", "minecraft:strength", 0, "minecraft:speed", 0),
        BOSS("Сила I + Сопротивление I", "Сила I и Сопротивление I помогают против сильных противников.", "minecraft:strength", 0, "minecraft:resistance", 0),
        ASCENDANT("Сила II + Сопротивление II", "Сила II и Сопротивление II — сильный, но ограниченный бонус высшего титула.", "minecraft:strength", 1, "minecraft:resistance", 1),
        MASTER("Регенерация I + Сопротивление I", "Регенерация I и Сопротивление I повышают выживаемость.", "minecraft:regeneration", 0, "minecraft:resistance", 0),
        RANK("Спешка I + Скорость I", "Спешка I и Скорость I усиливают темп добычи и перемещения.", "minecraft:haste", 0, "minecraft:speed", 0),
        DIVER("Подводное дыхание I + Ночное зрение I", "Подводное дыхание I и Ночное зрение I помогают исследовать затопленные руины.", "minecraft:water_breathing", 0, "minecraft:night_vision", 0),
        EMBER_GUARDIAN("Огнестойкость I + Сопротивление I", "Огнестойкость I и Сопротивление I помогают пережить опасные жаркие области.", "minecraft:fire_resistance", 0, "minecraft:resistance", 0),
        BATTLEMAGE("Сила I + Спешка I", "Сила I и Спешка I усиливают бой и скорость подготовки к следующему удару.", "minecraft:strength", 0, "minecraft:haste", 0);

        private final String displayName;
        private final String description;
        private final String primaryEffectId;
        private final int primaryAmplifier;
        private final String secondaryEffectId;
        private final int secondaryAmplifier;

        Bonus(String displayName, String description, String primaryEffectId, int primaryAmplifier,
              String secondaryEffectId, int secondaryAmplifier) {
            this.displayName = displayName;
            this.description = description;
            this.primaryEffectId = primaryEffectId;
            this.primaryAmplifier = primaryAmplifier;
            this.secondaryEffectId = secondaryEffectId;
            this.secondaryAmplifier = secondaryAmplifier;
        }

        public String displayName() { return displayName; }
        public String description() { return description; }
        public String primaryEffectId() { return primaryEffectId; }
        public int primaryAmplifier() { return primaryAmplifier; }
        public String secondaryEffectId() { return secondaryEffectId; }
        public int secondaryAmplifier() { return secondaryAmplifier; }
    }

    public record Title(String id, String name, String description, String requirement,
                        Rarity rarity, Bonus bonus, Predicate<ServerPlayer> unlockCondition) {}

    private static final List<Title> TITLES = List.of(
        // Existing IDs are preserved so old player saves keep their unlocked titles.
        title("first_steps", "Начинающий странник",
            "Ты сделал первые шаги за пределами привычного мира.",
            "Открыть доступ к первому этажу.", Rarity.COMMON, Bonus.TRAVELER,
            player -> FloorProgress.getHighestUnlocked(player) >= 1),
        title("woodland_vanguard", "Страж древнего леса",
            "Преодолей первые испытания Дальних миров.",
            "Открыть 5-й этаж.", Rarity.UNCOMMON, Bonus.VANGUARD,
            player -> FloorProgress.getHighestUnlocked(player) >= 5),
        title("first_bastion", "Покоритель рубежа",
            "Первый большой рубеж больше не кажется недостижимым.",
            "Открыть 10-й этаж.", Rarity.RARE, Bonus.WARDEN,
            player -> FloorProgress.getHighestUnlocked(player) >= 10),
        title("quarterway_pioneer", "Идущий сквозь миры",
            "Ты прошёл четверть пути через Башню миров.",
            "Открыть 25-й этаж.", Rarity.RARE, Bonus.PATHFINDER,
            player -> FloorProgress.getHighestUnlocked(player) >= 25),
        title("halfway_pioneer", "Путник половины пути",
            "Половина пути позади. Впереди ждут ещё более опасные земли.",
            "Открыть 50-й этаж.", Rarity.EPIC, Bonus.ELITE,
            player -> FloorProgress.getHighestUnlocked(player) >= 50),
        title("hundredth_ascendant", "Взошедший на сотый этаж",
            "Ты достиг вершины ста этажей.",
            "Открыть 100-й этаж.", Rarity.LEGENDARY, Bonus.ASCENDANT,
            player -> FloorProgress.getHighestUnlocked(player) >= 100),
        title("cartographer", "Картограф неизведанного",
            "Твои карты хранят множество открытых мест.",
            "Открыть 10 отметок в Атласе.", Rarity.UNCOMMON, Bonus.CARTOGRAPHER,
            player -> AtlasDiscovery.discovered(player).size() >= 10),
        title("boss_hunter", "Охотник на исполинов",
            "Ты обнаружил место, где обитает один из главных противников.",
            "Обнаружить арену босса.", Rarity.RARE, Bonus.BOSS,
            player -> AtlasDiscovery.discovered(player).stream()
                .anyMatch(marker -> marker.kind() != null && marker.kind().contains("BOSS"))),
        title("story_seeker", "Искатель историй",
            "Ты начал распутывать одну из дополнительных историй этажей.",
            "Начать хотя бы одну дополнительную историю.", Rarity.UNCOMMON, Bonus.CHRONICLER,
            player -> AdditionalStoryProgress.startedCount(player) >= 1),
        title("story_chronicler", "Летописец странствий",
            "Ты начал собирать истории разных этажей в собственную летопись.",
            "Начать 3 дополнительные истории.", Rarity.EPIC, Bonus.STORYKEEPER,
            player -> AdditionalStoryProgress.startedCount(player) >= 3),
        title("story_legend", "Хранитель преданий",
            "Ты открыл множество историй и собрал немало следов прошлого.",
            "Начать 10 дополнительных историй.", Rarity.LEGENDARY, Bonus.MASTER,
            player -> AdditionalStoryProgress.startedCount(player) >= 10),
        title("divine_chosen", "Избранный божеством",
            "Божество признало тебя своим последователем.",
            "Выбрать божественного покровителя.", Rarity.RARE, Bonus.DIVINE,
            DivineProgress::hasPatron),
        title("relic_awakened", "Пробудивший реликвию",
            "Твоя связь с покровителем пробудила силу его реликвии.",
            "Достичь 5-го уровня Божественного пути.", Rarity.EPIC, Bonus.VANGUARD,
            player -> DivineProgress.hasPatron(player) && DivineProgress.getPathLevel(player) >= 5),
        title("divine_core", "Сердцевина силы",
            "Божественная энергия стала частью твоего существа.",
            "Достичь 108-го уровня Божественного пути.", Rarity.LEGENDARY, Bonus.BOSS,
            player -> DivineProgress.hasPatron(player) && DivineProgress.getPathLevel(player) >= 108),
        title("divine_avatar", "Аватар покровителя",
            "Твоя сила приблизилась к воплощению воли божества.",
            "Достичь 211-го уровня Божественного пути.", Rarity.LEGENDARY, Bonus.ASCENDANT,
            player -> DivineProgress.hasPatron(player) && DivineProgress.getPathLevel(player) >= 211),
        title("divine_perfection", "Божественное совершенство",
            "Ты достиг высшей ступени пути своего покровителя.",
            "Достичь 364-го уровня Божественного пути.", Rarity.MYTHIC, Bonus.ASCENDANT,
            player -> DivineProgress.hasPatron(player) && DivineProgress.getPathLevel(player) >= 364),

        // Floor milestones: the titles remain permanently unlocked after reaching a floor.
        floorTitle("first_bloom", "Первый рассвет", "Ты покинул стартовый рубеж и увидел новый мир.", 2,
            Rarity.COMMON, Bonus.SCOUT),
        floorTitle("young_explorer", "Юный исследователь", "Первые опасности больше не сбивают тебя с пути.", 3,
            Rarity.COMMON, Bonus.TRAVELER),
        floorTitle("forest_wayfarer", "Тропами чащи", "Ты научился проходить через дикие земли.", 7,
            Rarity.UNCOMMON, Bonus.PATHFINDER),
        floorTitle("fifteenth_step", "Пятнадцатый рубеж", "Башня уже показала тебе несколько своих лиц.", 15,
            Rarity.UNCOMMON, Bonus.WARDEN),
        floorTitle("twentieth_gate", "За двадцатой дверью", "Ты пересёк первый большой участок пути.", 20,
            Rarity.RARE, Bonus.VANGUARD),
        floorTitle("deep_walker", "Странник глубин", "Дальние этажи стали твоей новой дорогой.", 30,
            Rarity.RARE, Bonus.PATHFINDER),
        floorTitle("forty_mark", "Покоритель сорокового", "Ты прошёл через четыре десятка испытаний.", 40,
            Rarity.EPIC, Bonus.ELITE),
        floorTitle("sixty_mark", "Шестидесятый знак", "Ты приблизился к последним главам Башни.", 60,
            Rarity.EPIC, Bonus.BOSS),
        floorTitle("seventy_fifth_mark", "Хранитель семидесяти пяти", "Большая часть Башни осталась позади.", 75,
            Rarity.LEGENDARY, Bonus.MASTER),
        floorTitle("ninety_mark", "Предвестник вершины", "До вершины осталось совсем немного.", 90,
            Rarity.LEGENDARY, Bonus.ASCENDANT),
        floorTitle("eleventh_horizon", "Новый горизонт", "Ты преодолел первую десятку этажей.", 11,
            Rarity.UNCOMMON, Bonus.PATHFINDER),
        floorTitle("third_tier", "Покоритель трёх десятков", "Три десятка этажей больше не пугают тебя.", 33,
            Rarity.RARE, Bonus.VANGUARD),
        floorTitle("upper_reaches", "Высокие пределы", "Ты поднялся выше двух третей Башни.", 66,
            Rarity.EPIC, Bonus.ELITE),
        floorTitle("skyline", "Над облаками", "Ты достиг высот, куда доходят немногие.", 88,
            Rarity.LEGENDARY, Bonus.BOSS),
        floorTitle("last_gate", "Последние врата", "Тебя отделяет от вершины всего один рубеж.", 99,
            Rarity.LEGENDARY, Bonus.MASTER),
        floorTitle("floor_fifty_five", "Покоритель пятидесяти пяти", "Ты прошёл через ещё один суровый участок Башни.", 55,
            Rarity.EPIC, Bonus.BATTLEMAGE),
        floorTitle("floor_eighty", "Страж восьмидесятого рубежа", "Ты выдержал испытания верхних этажей.", 80,
            Rarity.LEGENDARY, Bonus.EMBER_GUARDIAN),
        floorTitle("floor_ninety_five", "Почти у вершины", "До последнего этажа остались считаные шаги.", 95,
            Rarity.LEGENDARY, Bonus.ASCENDANT),

        // Atlas achievements reward actual discoveries, not merely opening the book.
        markerTitle("boss_scout", "Следопыт боссов", "Ты отметил в Атласе несколько опасных мест.", 3,
            Rarity.UNCOMMON, Bonus.SCOUT),
        markerTitle("warden_of_atlas", "Страж карт", "Твои карты уже хранят множество секретов.", 8,
            Rarity.RARE, Bonus.CARTOGRAPHER),
        markerTitle("pathfinder_cartographer", "Мастер ориентиров", "Ты связал десятки мест в единую карту.", 20,
            Rarity.EPIC, Bonus.PATHFINDER),
        markerTitle("master_cartographer", "Великий картограф", "Тебе знакомы многие тайные уголки миров.", 35,
            Rarity.LEGENDARY, Bonus.CHRONICLER),
        markerTitle("atlas_sentinel", "Хранитель атласа", "Ты собрал внушительную летопись открытий.", 50,
            Rarity.LEGENDARY, Bonus.MASTER),
        markerTitle("world_mapper", "Нанёсший миры на карту", "Твои открытия охватили почти все известные земли.", 75,
            Rarity.MYTHIC, Bonus.ASCENDANT),
        markerTitle("atlas_legend", "Легенда карт", "Ты собрал сто открытий и превратил Атлас в летопись миров.", 100,
            Rarity.MYTHIC, Bonus.DIVER),

        // Stories have separate milestones for starting and truly completing them.
        startedStoryTitle("story_collector", "Собиратель сюжетов", "Ты начал большую коллекцию историй.", 25,
            Rarity.LEGENDARY, Bonus.CHRONICLER),
        completedStoryTitle("first_tale_finished", "Закрывший первую главу", "Одна из историй получила достойное завершение.", 1,
            Rarity.RARE, Bonus.STORYKEEPER),
        completedStoryTitle("five_tales_finished", "Голос летописца", "Пять историй теперь навсегда вписаны в твою память.", 5,
            Rarity.EPIC, Bonus.MASTER),
        completedStoryTitle("twenty_tales_finished", "Архивариус миров", "Ты завершил двадцать историй разных этажей.", 20,
            Rarity.LEGENDARY, Bonus.CHRONICLER),
        completedStoryTitle("fifty_tales_finished", "Живая легенда", "Пятьдесят историй завершены твоими руками.", 50,
            Rarity.MYTHIC, Bonus.ASCENDANT),
        completedStoryTitle("ten_tales_finished", "Мастер десяти историй", "Десять завершённых историй стали частью твоего наследия.", 10,
            Rarity.LEGENDARY, Bonus.STORYKEEPER),
        completedStoryTitle("one_hundred_tales_finished", "Вечный летописец", "Сто историй завершены и сохранены в памяти миров.", 100,
            Rarity.MYTHIC, Bonus.MASTER),

        // Divine Path milestones use the actual 364-level progression cap.
        pathTitle("divine_disciple", "Ученик покровителя", "Ты освоил первые ступени Божественного пути.", 12,
            Rarity.UNCOMMON, Bonus.DIVINE),
        pathTitle("divine_vessel", "Сосуд божественной силы", "Божественная энергия стала устойчивой частью тебя.", 40,
            Rarity.RARE, Bonus.ELITE),
        pathTitle("divine_guardian", "Божественный страж", "Твой путь уже способен выдержать тяжёлые испытания.", 80,
            Rarity.EPIC, Bonus.BOSS),
        pathTitle("divine_pillar", "Опора пантеона", "Ты поднялся на одну из великих ступеней своего покровителя.", 159,
            Rarity.LEGENDARY, Bonus.MASTER),
        pathTitle("divine_sovereign", "Владыка благословения", "Твоя воля почти сравнялась с волей божества.", 262,
            Rarity.LEGENDARY, Bonus.ASCENDANT),
        pathTitle("divine_transcendent", "За гранью смертных", "Ты приблизился к предельной силе Божественного пути.", 313,
            Rarity.MYTHIC, Bonus.ASCENDANT),

        // Rank milestones are independent from Divine Path level.
        rankTitle("rank_e", "Новобранец гильдии", "Ты вступил на путь искателя и получил первый знак гильдии.", "E",
            Rarity.COMMON, Bonus.TRAVELER),
        rankTitle("rank_d", "Подмастерье гильдии", "Твои первые задания принесли признание.", "D",
            Rarity.COMMON, Bonus.RANK),
        rankTitle("rank_c", "Проверенный искатель", "Гильдия доверяет тебе более серьёзные поручения.", "C",
            Rarity.UNCOMMON, Bonus.RANK),
        rankTitle("rank_b", "Опытный авантюрист", "Ты стал надёжным участником отряда.", "B",
            Rarity.RARE, Bonus.VANGUARD),
        rankTitle("rank_a", "Герой гильдии", "Твои достижения знают далеко за пределами одного этажа.", "A",
            Rarity.EPIC, Bonus.ELITE),
        rankTitle("rank_s", "Герой высшего класса", "Тебе доверяют самые опасные задания.", "S",
            Rarity.LEGENDARY, Bonus.BOSS),
        rankTitle("rank_t", "Легенда гильдии", "Твоё имя стало знаком исключительного мастерства.", "T",
            Rarity.LEGENDARY, Bonus.MASTER),
        rankTitle("rank_u", "Миф гильдии", "Истории о твоих подвигах вдохновляют новых странников.", "U",
            Rarity.MYTHIC, Bonus.ASCENDANT),
        rankTitle("rank_v", "Вершитель контрактов", "Почти ни одно испытание не осталось тебе не по силам.", "V",
            Rarity.MYTHIC, Bonus.ASCENDANT),
        rankTitle("rank_w", "Непревзойдённый", "Ты достиг предельного ранга гильдии.", "W",
            Rarity.MYTHIC, Bonus.ASCENDANT),

        // Combat records are persisted independently and counted only for eligible hostile mobs.
        killTitle("first_blood", "Первая сотня", "Сто побед над враждебными существами закалили тебя.", 100,
            Rarity.UNCOMMON, Bonus.VANGUARD),
        killTitle("monster_slayer", "Истребитель чудовищ", "Ты одолел сотни противников.", 500,
            Rarity.RARE, Bonus.ELITE),
        killTitle("thousand_souls", "Тысяча побед", "Ты пережил тысячу встреч с враждебными существами.", 1000,
            Rarity.EPIC, Bonus.BOSS),
        killTitle("two_thousand_souls", "Бесконечная охота", "Две тысячи побед — доказательство твоего опыта.", 2000,
            Rarity.LEGENDARY, Bonus.MASTER),
        killTitle("five_thousand_souls", "Легенда истребления", "Пять тысяч враждебных существ пали в твоих странствиях.", 5000,
            Rarity.MYTHIC, Bonus.ASCENDANT),
        eliteKillTitle("elite_breaker", "Крушитель элиты", "Ты победил десять особо сильных существ.", 10,
            Rarity.RARE, Bonus.ELITE),
        eliteKillTitle("apex_predator", "Вершинный хищник", "Пятьдесят элитных противников пали от твоей руки.", 50,
            Rarity.LEGENDARY, Bonus.BOSS),
        eliteKillTitle("apex_conqueror", "Покоритель сильнейших", "Ты одолел сотню элитных противников.", 100,
            Rarity.MYTHIC, Bonus.ASCENDANT),
        eliteKillTitle("elite_master", "Гроза элиты", "Двести пятьдесят элитных противников не смогли тебя остановить.", 250,
            Rarity.MYTHIC, Bonus.BATTLEMAGE),
        bossKillTitle("boss_breaker", "Разрушитель боссов", "Пять противников высшего класса повержены.", 5,
            Rarity.EPIC, Bonus.BOSS),
        bossKillTitle("boss_executioner", "Палач титанов", "Двадцать пять боссов больше не угрожают мирам.", 25,
            Rarity.LEGENDARY, Bonus.MASTER),
        bossKillTitle("world_end_hunter", "Гроза мировых чудовищ", "Пятьдесят боссов стали частью твоей летописи.", 50,
            Rarity.MYTHIC, Bonus.ASCENDANT),
        bossKillTitle("hundred_bosses", "Палач сотни боссов", "Сто великих противников повержены твоей рукой.", 100,
            Rarity.MYTHIC, Bonus.EMBER_GUARDIAN)
    );

    private TitleCatalog() {}

    public static Category categoryOf(Title title) {
        if (title == null) return Category.ALL;
        String id = title.id();
        if (id.startsWith("rank_")) return Category.GUILD;
        if (id.startsWith("story_") || (id.contains("tale") && id.endsWith("_finished"))) return Category.STORIES;
        if (id.startsWith("divine_") || id.equals("relic_awakened")) return Category.DIVINE;
        if (id.equals("cartographer") || id.equals("boss_hunter")
                || id.equals("boss_scout") || id.endsWith("_of_atlas")
                || id.contains("cartographer") || id.equals("atlas_sentinel")
                || id.equals("world_mapper") || id.startsWith("atlas_")) return Category.EXPLORATION;
        if (id.equals("first_blood") || id.equals("monster_slayer")
                || id.endsWith("_souls") || id.startsWith("elite_")
                || id.startsWith("apex_") || id.startsWith("boss_breaker")
                || id.startsWith("boss_executioner") || id.equals("world_end_hunter")
                || id.endsWith("_bosses")) {
            return Category.COMBAT;
        }
        return Category.FLOORS;
    }

    /** Calculates useful progress for every milestone; unknown legacy milestones stay binary. */
    public static Progress progress(ServerPlayer player, Title title) {
        if (player == null || title == null) return new Progress(0, 1);
        String id = title.id();

        int floorTarget = switch (id) {
            case "first_steps" -> 1;
            case "woodland_vanguard" -> 5;
            case "first_bastion" -> 10;
            case "quarterway_pioneer" -> 25;
            case "halfway_pioneer" -> 50;
            case "hundredth_ascendant" -> 100;
            case "first_bloom" -> 2;
            case "young_explorer" -> 3;
            case "forest_wayfarer" -> 7;
            case "fifteenth_step" -> 15;
            case "twentieth_gate" -> 20;
            case "deep_walker" -> 30;
            case "forty_mark" -> 40;
            case "sixty_mark" -> 60;
            case "seventy_fifth_mark" -> 75;
            case "ninety_mark" -> 90;
            case "eleventh_horizon" -> 11;
            case "third_tier" -> 33;
            case "upper_reaches" -> 66;
            case "skyline" -> 88;
            case "last_gate" -> 99;
            case "floor_fifty_five" -> 55;
            case "floor_eighty" -> 80;
            case "floor_ninety_five" -> 95;
            default -> 0;
        };
        if (floorTarget > 0) {
            return new Progress(FloorProgress.getHighestUnlocked(player), floorTarget);
        }

        int markerTarget = switch (id) {
            case "cartographer" -> 10;
            case "boss_scout" -> 3;
            case "warden_of_atlas" -> 8;
            case "pathfinder_cartographer" -> 20;
            case "master_cartographer" -> 35;
            case "atlas_sentinel" -> 50;
            case "world_mapper" -> 75;
            case "atlas_legend" -> 100;
            default -> 0;
        };
        if (markerTarget > 0) {
            return new Progress(AtlasDiscovery.discovered(player).size(), markerTarget);
        }
        if (id.equals("boss_hunter")) {
            boolean found = AtlasDiscovery.discovered(player).stream()
                .anyMatch(marker -> marker.kind() != null && marker.kind().contains("BOSS"));
            return new Progress(found ? 1 : 0, 1);
        }

        int startedTarget = switch (id) {
            case "story_seeker" -> 1;
            case "story_chronicler" -> 3;
            case "story_legend" -> 10;
            case "story_collector" -> 25;
            default -> 0;
        };
        if (startedTarget > 0) {
            return new Progress(AdditionalStoryProgress.startedCount(player), startedTarget);
        }
        int completedTarget = switch (id) {
            case "first_tale_finished" -> 1;
            case "five_tales_finished" -> 5;
            case "twenty_tales_finished" -> 20;
            case "fifty_tales_finished" -> 50;
            case "ten_tales_finished" -> 10;
            case "one_hundred_tales_finished" -> 100;
            default -> 0;
        };
        if (completedTarget > 0) {
            return new Progress(AdditionalStoryProgress.completedCount(player), completedTarget);
        }

        if (id.equals("divine_chosen")) {
            return new Progress(DivineProgress.hasPatron(player) ? 1 : 0, 1);
        }
        int pathTarget = switch (id) {
            case "relic_awakened" -> 5;
            case "divine_core" -> 108;
            case "divine_avatar" -> 211;
            case "divine_perfection" -> 364;
            case "divine_disciple" -> 12;
            case "divine_vessel" -> 40;
            case "divine_guardian" -> 80;
            case "divine_pillar" -> 159;
            case "divine_sovereign" -> 262;
            case "divine_transcendent" -> 313;
            default -> 0;
        };
        if (pathTarget > 0) {
            return new Progress(DivineProgress.hasPatron(player)
                ? DivineProgress.getPathLevel(player) : 0, pathTarget);
        }

        if (id.startsWith("rank_")) {
            String requiredRank = id.substring("rank_".length()).toUpperCase(java.util.Locale.ROOT);
            int currentRank = PlayerQuestProgress.getRankIndex(PlayerQuestProgress.getRank(player));
            return new Progress(currentRank + 1,
                Math.max(1, PlayerQuestProgress.getRankIndex(requiredRank) + 1));
        }

        int killTarget = switch (id) {
            case "first_blood" -> 100;
            case "monster_slayer" -> 500;
            case "thousand_souls" -> 1000;
            case "two_thousand_souls" -> 2000;
            case "five_thousand_souls" -> 5000;
            default -> 0;
        };
        if (killTarget > 0) return new Progress(TitleProgress.getMobKills(player), killTarget);

        int eliteTarget = switch (id) {
            case "elite_breaker" -> 10;
            case "apex_predator" -> 50;
            case "apex_conqueror" -> 100;
            case "elite_master" -> 250;
            default -> 0;
        };
        if (eliteTarget > 0) return new Progress(TitleProgress.getEliteKills(player), eliteTarget);

        int bossTarget = switch (id) {
            case "boss_breaker" -> 5;
            case "boss_executioner" -> 25;
            case "world_end_hunter" -> 50;
            case "hundred_bosses" -> 100;
            default -> 0;
        };
        if (bossTarget > 0) return new Progress(TitleProgress.getBossKills(player), bossTarget);

        return new Progress(title.unlockCondition().test(player) ? 1 : 0, 1);
    }

    private static Title title(String id, String name, String description, String requirement,
                               Rarity rarity, Bonus bonus, Predicate<ServerPlayer> condition) {
        return new Title(id, name, description, requirement, rarity, bonus, condition);
    }

    private static Title floorTitle(String id, String name, String description, int floor,
                                    Rarity rarity, Bonus bonus) {
        return title(id, name, description, "Открыть " + floor + "-й этаж.", rarity, bonus,
            player -> FloorProgress.getHighestUnlocked(player) >= floor);
    }

    private static Title markerTitle(String id, String name, String description, int count,
                                     Rarity rarity, Bonus bonus) {
        return title(id, name, description, "Открыть " + count + " отметок в Атласе.",
            rarity, bonus, player -> AtlasDiscovery.discovered(player).size() >= count);
    }

    private static Title startedStoryTitle(String id, String name, String description, int count,
                                           Rarity rarity, Bonus bonus) {
        return title(id, name, description, "Начать " + count + " дополнительных историй.",
            rarity, bonus, player -> AdditionalStoryProgress.startedCount(player) >= count);
    }

    private static Title completedStoryTitle(String id, String name, String description, int count,
                                             Rarity rarity, Bonus bonus) {
        return title(id, name, description, "Завершить " + count + " дополнительных историй.",
            rarity, bonus, player -> AdditionalStoryProgress.completedCount(player) >= count);
    }

    private static Title pathTitle(String id, String name, String description, int level,
                                   Rarity rarity, Bonus bonus) {
        return title(id, name, description, "Достичь " + level + "-го уровня Божественного пути.",
            rarity, bonus, player -> DivineProgress.hasPatron(player)
                && DivineProgress.getPathLevel(player) >= level);
    }

    private static Title rankTitle(String id, String name, String description, String rank,
                                   Rarity rarity, Bonus bonus) {
        int requiredRank = PlayerQuestProgress.getRankIndex(rank);
        return title(id, name, description, "Достичь ранга " + rank + ".",
            rarity, bonus, player -> PlayerQuestProgress.getRankIndex(
                PlayerQuestProgress.getRank(player)) >= requiredRank);
    }

    private static Title killTitle(String id, String name, String description, int count,
                                   Rarity rarity, Bonus bonus) {
        return title(id, name, description, "Победить " + count + " враждебных существ.",
            rarity, bonus, player -> TitleProgress.getMobKills(player) >= count);
    }

    private static Title eliteKillTitle(String id, String name, String description, int count,
                                        Rarity rarity, Bonus bonus) {
        return title(id, name, description, "Победить " + count + " элитных существ.",
            rarity, bonus, player -> TitleProgress.getEliteKills(player) >= count);
    }

    private static Title bossKillTitle(String id, String name, String description, int count,
                                       Rarity rarity, Bonus bonus) {
        return title(id, name, description, "Победить " + count + " боссов.",
            rarity, bonus, player -> TitleProgress.getBossKills(player) >= count);
    }

    public static List<Title> all() {
        return TITLES;
    }

    public static Title byId(String id) {
        if (id == null || id.isBlank()) return null;
        return TITLES.stream().filter(title -> title.id().equals(id)).findFirst().orElse(null);
    }
}
