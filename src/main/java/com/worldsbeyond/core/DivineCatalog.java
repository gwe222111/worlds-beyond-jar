package com.worldsbeyond.core;

import java.util.List;
import java.util.Map;
import java.util.EnumMap;
import java.util.stream.Collectors;

/** Data catalogue for the Divine Path system. Gameplay effects are applied by server-authoritative handlers. */
public final class DivineCatalog {
    public enum Pantheon { GREEK, NORSE, EGYPTIAN, JAPANESE, SLAVIC, CELTIC, CHINESE, HINDU, AZTEC, MESOPOTAMIAN, POLYNESIAN }
    public enum Focus { COMBAT, MAGIC, DEFENSE, RECOVERY, EXPLORATION, ELEMENTAL, BALANCED }
    public record Deity(String id, String name, Pantheon pantheon, Focus focus, String blessingSummary) {}

    private static final List<Deity> DEITIES = List.of(
        deity("zeus","Зевс",Pantheon.GREEK,Focus.ELEMENTAL,"Молнии и усиление заклинаний"),
        deity("athena","Афина",Pantheon.GREEK,Focus.DEFENSE,"Защита и тактическая стойкость"),
        deity("ares","Арес",Pantheon.GREEK,Focus.COMBAT,"Усиление боевого урона"),
        deity("poseidon","Посейдон",Pantheon.GREEK,Focus.ELEMENTAL,"Вода и защита от утопления"),
        deity("apollo","Аполлон",Pantheon.GREEK,Focus.RECOVERY,"Свет и восстановление"),
        deity("hephaestus","Гефест",Pantheon.GREEK,Focus.COMBAT,"Мастерство оружия и огня"),
        deity("hermes","Гермес",Pantheon.GREEK,Focus.EXPLORATION,"Скорость и исследование"),
        deity("hades","Аид",Pantheon.GREEK,Focus.MAGIC,"Подземная энергия и сопротивление проклятиям"),
        deity("hecate","Геката",Pantheon.GREEK,Focus.MAGIC,"Мистическая магия"),
        deity("odin","Один",Pantheon.NORSE,Focus.MAGIC,"Руническая магия и опыт"),
        deity("thor","Тор",Pantheon.NORSE,Focus.COMBAT,"Молнии и тяжёлые атаки"),
        deity("freya","Фрейя",Pantheon.NORSE,Focus.RECOVERY,"Исцеление и жизненная сила"),
        deity("tyr","Тюр",Pantheon.NORSE,Focus.COMBAT,"Честь и сила в поединке"),
        deity("heimdall","Хеймдалль",Pantheon.NORSE,Focus.DEFENSE,"Бдительность и обнаружение угроз"),
        deity("loki","Локи",Pantheon.NORSE,Focus.EXPLORATION,"Хитрость и уклонение"),
        deity("baldr","Бальдр",Pantheon.NORSE,Focus.DEFENSE,"Свет и стойкость"),
        deity("hel","Хель",Pantheon.NORSE,Focus.MAGIC,"Сопротивление силам смерти"),
        deity("ra","Ра",Pantheon.EGYPTIAN,Focus.ELEMENTAL,"Солнце и огонь"),
        deity("anubis","Анубис",Pantheon.EGYPTIAN,Focus.DEFENSE,"Защита от проклятий"),
        deity("isis","Исида",Pantheon.EGYPTIAN,Focus.RECOVERY,"Исцеление и магическая поддержка"),
        deity("set","Сет",Pantheon.EGYPTIAN,Focus.COMBAT,"Буря и разрушительная сила"),
        deity("horus","Гор",Pantheon.EGYPTIAN,Focus.COMBAT,"Боевая зоркость"),
        deity("thoth","Тот",Pantheon.EGYPTIAN,Focus.MAGIC,"Знания и магическое мастерство"),
        deity("hathor","Хатхор",Pantheon.EGYPTIAN,Focus.RECOVERY,"Жизненная энергия"),
        deity("sobek","Собек",Pantheon.EGYPTIAN,Focus.DEFENSE,"Стойкость и сила воды"),
        deity("amaterasu","Аматэрасу",Pantheon.JAPANESE,Focus.RECOVERY,"Свет и восстановление"),
        deity("susanoo","Сусаноо",Pantheon.JAPANESE,Focus.COMBAT,"Шторм и атака"),
        deity("tsukuyomi","Цукуёми",Pantheon.JAPANESE,Focus.EXPLORATION,"Ночь и скрытность"),
        deity("izanagi","Идзанаги",Pantheon.JAPANESE,Focus.BALANCED,"Созидание и равновесие"),
        deity("izanami","Идзанами",Pantheon.JAPANESE,Focus.MAGIC,"Тайны загробного мира"),
        deity("inari","Инари",Pantheon.JAPANESE,Focus.EXPLORATION,"Удача и изобилие"),
        deity("raijin","Райдзин",Pantheon.JAPANESE,Focus.ELEMENTAL,"Гром и молнии"),
        deity("fuujin","Фудзин",Pantheon.JAPANESE,Focus.ELEMENTAL,"Ветер и мобильность"),
        deity("perun","Перун",Pantheon.SLAVIC,Focus.ELEMENTAL,"Гром и сила"),
        deity("veles","Велес",Pantheon.SLAVIC,Focus.MAGIC,"Магия и защита"),
        deity("mokosh","Мокошь",Pantheon.SLAVIC,Focus.RECOVERY,"Восстановление и выносливость"),
        deity("svarog","Сварог",Pantheon.SLAVIC,Focus.COMBAT,"Огонь и кузнечное мастерство"),
        deity("dazhbog","Даждьбог",Pantheon.SLAVIC,Focus.RECOVERY,"Солнечная энергия"),
        deity("stribog","Стрибог",Pantheon.SLAVIC,Focus.EXPLORATION,"Ветер и скорость"),
        deity("mara","Мара",Pantheon.SLAVIC,Focus.MAGIC,"Морок и сопротивление холоду"),
        deity("yarilo","Ярило",Pantheon.SLAVIC,Focus.COMBAT,"Весенняя сила и натиск"),
        deity("dagda","Дагда",Pantheon.CELTIC,Focus.RECOVERY,"Изобилие и восстановление"),
        deity("morrigan","Морриган",Pantheon.CELTIC,Focus.COMBAT,"Воинская ярость"),
        deity("lugh","Луг",Pantheon.CELTIC,Focus.COMBAT,"Мастерство и точность"),
        deity("cernunnos","Цернунн",Pantheon.CELTIC,Focus.EXPLORATION,"Природа и звери"),
        deity("jade_emperor","Нефритовый император",Pantheon.CHINESE,Focus.DEFENSE,"Небесная защита"),
        deity("nezha","Нэчжа",Pantheon.CHINESE,Focus.COMBAT,"Скорость и боевые связки"),
        deity("dragon_king","Король драконов",Pantheon.CHINESE,Focus.ELEMENTAL,"Вода и шторм"),
        deity("sun_wukong","Сунь Укун",Pantheon.CHINESE,Focus.EXPLORATION,"Проворство и уклонение"),
        deity("shiva","Шива",Pantheon.HINDU,Focus.MAGIC,"Разрушительная энергия"),
        deity("vishnu","Вишну",Pantheon.HINDU,Focus.DEFENSE,"Защита и сохранение жизни"),
        deity("durga","Дурга",Pantheon.HINDU,Focus.COMBAT,"Сила против опасных врагов"),
        deity("ganesha","Ганеша",Pantheon.HINDU,Focus.BALANCED,"Удача и преодоление препятствий"),
        deity("quetzalcoatl","Кетцалькоатль",Pantheon.AZTEC,Focus.EXPLORATION,"Ветер и движение"),
        deity("huitzilopochtli","Уицилопочтли",Pantheon.AZTEC,Focus.ELEMENTAL,"Солнце и огонь"),
        deity("tezcatlipoca","Тескатлипока",Pantheon.AZTEC,Focus.MAGIC,"Тёмная магия и ослабление врагов"),
        deity("tlaloc","Тлалок",Pantheon.AZTEC,Focus.ELEMENTAL,"Дождь и вода"),
        deity("marduk","Мардук",Pantheon.MESOPOTAMIAN,Focus.COMBAT,"Сила против боссов"),
        deity("ishtar","Иштар",Pantheon.MESOPOTAMIAN,Focus.COMBAT,"Натиск и жизненная сила"),
        deity("enki","Энки",Pantheon.MESOPOTAMIAN,Focus.MAGIC,"Мудрость и магическая энергия"),
        deity("shamash","Шамаш",Pantheon.MESOPOTAMIAN,Focus.EXPLORATION,"Свет и раскрытие тайн"),
        deity("maui","Мауи",Pantheon.POLYNESIAN,Focus.COMBAT,"Сила и выносливость"),
        deity("pele","Пеле",Pantheon.POLYNESIAN,Focus.ELEMENTAL,"Огонь и вулканическая энергия"),
        deity("tangaroa","Тангароа",Pantheon.POLYNESIAN,Focus.DEFENSE,"Океан и защита"),
        deity("tane","Тане",Pantheon.POLYNESIAN,Focus.RECOVERY,"Природа и восстановление")
    );

    private static final Map<String, Deity> BY_ID = DEITIES.stream()
        .collect(Collectors.toUnmodifiableMap(Deity::id, deity -> deity));
    private static final Map<Pantheon, List<Deity>> BY_PANTHEON = buildPantheonIndex();

    private static Map<Pantheon, List<Deity>> buildPantheonIndex() {
        Map<Pantheon, List<Deity>> index = new EnumMap<>(Pantheon.class);
        for (Pantheon pantheon : Pantheon.values()) {
            index.put(pantheon, DEITIES.stream()
                .filter(deity -> deity.pantheon() == pantheon)
                .toList());
        }
        return Map.copyOf(index);
    }

    private DivineCatalog() {}
    private static Deity deity(String id, String name, Pantheon pantheon, Focus focus, String summary) {
        return new Deity(id, name, pantheon, focus, summary);
    }
    public static List<Deity> all() { return DEITIES; }
    public static Deity byId(String id) {
        return id == null ? null : BY_ID.get(id);
    }
    public static List<Deity> byPantheon(Pantheon pantheon) {
        return pantheon == null ? List.of() : BY_PANTHEON.getOrDefault(pantheon, List.of());
    }
    public static String describe() {
        return "Божественный путь: " + DEITIES.size() + " божеств в "
            + Pantheon.values().length + " пантеонах.";
    }
}
