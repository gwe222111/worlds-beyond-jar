package com.worldsbeyond.core;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;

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

    /** One active title grants one controlled passive profile; profiles never stack. */
    public enum Bonus {
        NONE("Без усиления", "Этот титул — знак пройденного испытания без боевого эффекта.",
            null, -1, null, -1),
        TRAVELER("Скорость I", "Скорость I: немного быстрее передвижение по этажам.",
            MobEffects.MOVEMENT_SPEED, 0, null, -1),
        SCOUT("Ночное зрение I + Медленное падение I",
            "Ночное зрение I и Медленное падение I помогают исследовать высоту и темноту.",
            MobEffects.NIGHT_VISION, 0, MobEffects.SLOW_FALLING, 0),
        VANGUARD("Сила I", "Сила I: небольшой прирост урона в ближнем бою.",
            MobEffects.DAMAGE_BOOST, 0, null, -1),
        WARDEN("Сопротивление I", "Сопротивление I: уменьшает получаемый урон.",
            MobEffects.DAMAGE_RESISTANCE, 0, null, -1),
        PATHFINDER("Скорость I + Прыгучесть I",
            "Скорость I и Прыгучесть I делают перемещение по опасным местам удобнее.",
            MobEffects.MOVEMENT_SPEED, 0, MobEffects.JUMP, 0),
        CARTOGRAPHER("Ночное зрение I + Удача I",
            "Ночное зрение I и Удача I — бонус для исследователя и собирателя.",
            MobEffects.NIGHT_VISION, 0, MobEffects.LUCK, 0),
        CHRONICLER("Удача I + Спешка I",
            "Удача I и Спешка I помогают находить полезное и быстрее добывать ресурсы.",
            MobEffects.LUCK, 0, MobEffects.DIG_SPEED, 0),
        STORYKEEPER("Регенерация I + Поглощение I",
            "Регенерация I и Поглощение I дают устойчивость в долгих приключениях.",
            MobEffects.REGENERATION, 0, MobEffects.ABSORPTION, 0),
        DIVINE("Сопротивление I + Поглощение I",
            "Сопротивление I и Поглощение I отражают благословение покровителя.",
            MobEffects.DAMAGE_RESISTANCE, 0, MobEffects.ABSORPTION, 0),
        ELITE("Сила I + Скорость I",
            "Сила I и Скорость I подходят для активного боевого стиля.",
            MobEffects.DAMAGE_BOOST, 0, MobEffects.MOVEMENT_SPEED, 0),
        BOSS("Сила II + Сопротивление I",
            "Сила II и Сопротивление I помогают против сильных противников.",
            MobEffects.DAMAGE_BOOST, 1, MobEffects.DAMAGE_RESISTANCE, 0),
        ASCENDANT("Сила II + Сопротивление II",
            "Сила II и Сопротивление II — сильный, но ограниченный бонус высшего титула.",
            MobEffects.DAMAGE_BOOST, 1, MobEffects.DAMAGE_RESISTANCE, 1),
        MASTER("Регенерация I + Сопротивление I",
            "Регенерация I и Сопротивление I повышают выживаемость.",
            MobEffects.REGENERATION, 0, MobEffects.DAMAGE_RESISTANCE, 0),
        RANK("Спешка I + Скорость I",
            "Спешка I и Скорость I усиливают темп добычи и перемещения.",
            MobEffects.DIG_SPEED, 0, MobEffects.MOVEMENT_SPEED, 0);

        private final String displayName;
        private final String description;
        private final MobEffect primaryEffect;
        private final int primaryAmplifier;
        private final MobEffect secondaryEffect;
        private final int secondaryAmplifier;

        Bonus(String displayName, String description, MobEffect primaryEffect, int primaryAmplifier,
              MobEffect secondaryEffect, int secondaryAmplifier) {
            this.displayName = displayName;
            this.description = description;
            this.primaryEffect = primaryEffect;
            this.primaryAmplifier = primaryAmplifier;
            this.secondaryEffect = secondaryEffect;
            this.secondaryAmplifier = secondaryAmplifier;
        }

        public String displayName() { return displayName; }
        public String description() { return description; }
        public MobEffect primaryEffect() { return primaryEffect; }
        public int primaryAmplifier() { return primaryAmplifier; }
        public MobEffect secondaryEffect() { return secondaryEffect; }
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
        eliteKillTitle("elite_breaker", "Крушитель элиты", "Ты победил десять особо сильных существ.", 10,
            Rarity.RARE, Bonus.ELITE),
        eliteKillTitle("apex_predator", "Вершинный хищник", "Пятьдесят элитных противников пали от твоей руки.", 50,
            Rarity.LEGENDARY, Bonus.BOSS),
        eliteKillTitle("apex_conqueror", "Покоритель сильнейших", "Ты одолел сотню элитных противников.", 100,
            Rarity.MYTHIC, Bonus.ASCENDANT),
        bossKillTitle("boss_breaker", "Разрушитель боссов", "Пять противников высшего класса повержены.", 5,
            Rarity.EPIC, Bonus.BOSS),
        bossKillTitle("boss_executioner", "Палач титанов", "Двадцать пять боссов больше не угрожают мирам.", 25,
            Rarity.LEGENDARY, Bonus.MASTER),
        bossKillTitle("world_end_hunter", "Гроза мировых чудовищ", "Пятьдесят боссов стали частью твоей летописи.", 50,
            Rarity.MYTHIC, Bonus.ASCENDANT)
    );

    private TitleCatalog() {}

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
