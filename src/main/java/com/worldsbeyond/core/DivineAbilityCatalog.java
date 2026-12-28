package com.worldsbeyond.core;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * One signature active ability for every patron. The catalogue is intentionally
 * independent of weapon archetypes and talent-book ranks.
 */
public final class DivineAbilityCatalog {
    public record EffectSpec(MobEffect effect, int durationTicks, int amplifier) {
        public EffectSpec {
            if (effect == null || durationTicks <= 0 || amplifier < 0) {
                throw new IllegalArgumentException("Invalid divine effect specification");
            }
        }
    }

    public record Ability(String deityId, String name, String description, int cooldownTicks,
                          List<EffectSpec> selfEffects, MobEffect hostileEffect,
                          int hostileDurationTicks, int hostileAmplifier, double radius) {
        public Ability {
            selfEffects = List.copyOf(selfEffects);
            if (deityId == null || deityId.isBlank() || name == null || name.isBlank()
                || description == null || cooldownTicks < 200 || selfEffects.isEmpty()
                || (hostileEffect == null && (hostileDurationTicks != 0 || radius != 0.0))
                || (hostileEffect != null && (hostileDurationTicks <= 0 || radius <= 0.0))) {
                throw new IllegalArgumentException("Invalid divine ability");
            }
        }
    }

    private static final Map<String, Ability> ABILITIES = create();

    private DivineAbilityCatalog() {}

    private static EffectSpec fx(MobEffect effect, int duration, int amplifier) {
        return new EffectSpec(effect, duration, amplifier);
    }

    /** Base cooldown reflects the impact and role of each patron's signature action. */
    public static int cooldownTicksForDeityId(String id) {
        if (id == null) return 1200;
        return switch (id) {
            // Mobility and escape abilities: frequent use, lower direct damage.
            case "hermes", "loki", "horus", "tsukuyomi", "fuujin",
                 "stribog", "nezha", "sun_wukong", "quetzalcoatl" -> 900;
            // Reconnaissance, knowledge and utility abilities.
            case "odin", "hecate", "heimdall", "thoth", "inari",
                 "veles", "cernunnos", "enki", "shamash" -> 1050;
            // Strong area damage, control and elemental devastation.
            case "zeus", "ares", "poseidon", "hephaestus", "hades", "thor", "hel",
                 "ra", "set", "susanoo", "izanami", "raijin", "perun", "svarog", "mara",
                 "yarilo", "morrigan", "lugh", "dragon_king", "shiva", "durga",
                 "huitzilopochtli", "tezcatlipoca", "marduk", "ishtar", "maui", "pele" -> 1350;
            // Group healing, cleansing and sustained protection.
            case "athena", "apollo", "amaterasu", "freya", "tyr", "baldr", "anubis", "isis",
                 "hathor", "sobek", "izanagi", "mokosh", "dazhbog", "dagda",
                 "jade_emperor", "vishnu", "ganesha", "tlaloc", "tangaroa", "tane" -> 1500;
            default -> 1200;
        };
    }

    private static Ability a(String id, String name, String description,
                             MobEffect hostile, int hostileDuration, int hostileAmplifier,
                             double radius, EffectSpec... selfEffects) {
        return new Ability(id, name, description, cooldownTicksForDeityId(id), List.of(selfEffects),
            hostile, hostileDuration, hostileAmplifier, radius);
    }

    private static Map<String, Ability> create() {
        Map<String, Ability> result = new LinkedHashMap<>();

        add(result, a("zeus", "Громовой приговор",
            "Усиливает удары и скорость; грозовая волна замедляет врагов.",
            MobEffects.MOVEMENT_SLOWDOWN, 100, 1, 7.0,
            fx(MobEffects.DAMAGE_BOOST, 220, 1), fx(MobEffects.MOVEMENT_SPEED, 180, 0),
            fx(MobEffects.SLOW_FALLING, 220, 0)));
        add(result, a("athena", "Эгида мудрости",
            "Создаёт защитный барьер и ослабляет ближайших противников.",
            MobEffects.WEAKNESS, 120, 0, 6.5,
            fx(MobEffects.DAMAGE_RESISTANCE, 240, 1), fx(MobEffects.ABSORPTION, 240, 1)));
        add(result, a("ares", "Неистовство войны",
            "Дарует мощь берсерка и прорывает сопротивление врагов.",
            MobEffects.WEAKNESS, 100, 1, 7.5,
            fx(MobEffects.DAMAGE_BOOST, 200, 2), fx(MobEffects.MOVEMENT_SPEED, 180, 1)));
        add(result, a("poseidon", "Прилив бездны",
            "Дарует дыхание под водой и стремительность морского течения.",
            MobEffects.MOVEMENT_SLOWDOWN, 140, 1, 8.0,
            fx(MobEffects.WATER_BREATHING, 320, 0), fx(MobEffects.DOLPHINS_GRACE, 260, 0),
            fx(MobEffects.DAMAGE_RESISTANCE, 180, 0)));
        add(result, a("apollo", "Сияние Феба",
            "Возвращает жизненные силы и позволяет видеть сквозь тьму.",
            MobEffects.WEAKNESS, 100, 0, 6.0,
            fx(MobEffects.REGENERATION, 240, 1), fx(MobEffects.NIGHT_VISION, 320, 0),
            fx(MobEffects.FIRE_RESISTANCE, 220, 0)));
        add(result, a("hephaestus", "Сердце кузни",
            "Закаляет тело огнём и ускоряет работу инструментов.",
            MobEffects.MOVEMENT_SLOWDOWN, 100, 0, 6.5,
            fx(MobEffects.DAMAGE_BOOST, 220, 1), fx(MobEffects.FIRE_RESISTANCE, 320, 0),
            fx(MobEffects.DIG_SPEED, 220, 1)));
        add(result, a("hermes", "Крылатый рывок",
            "На короткое время превращает движение в стремительный полёт.",
            MobEffects.MOVEMENT_SLOWDOWN, 100, 0, 7.0,
            fx(MobEffects.MOVEMENT_SPEED, 240, 2), fx(MobEffects.JUMP, 240, 1),
            fx(MobEffects.SLOW_FALLING, 260, 0)));
        add(result, a("hades", "Владыка теней",
            "Скрывает избранного и укрывает его поглощающим щитом.",
            MobEffects.GLOWING, 120, 0, 7.0,
            fx(MobEffects.INVISIBILITY, 200, 0), fx(MobEffects.DAMAGE_RESISTANCE, 220, 0),
            fx(MobEffects.ABSORPTION, 220, 1)));
        add(result, a("hecate", "Тройная луна",
            "Усиливает магическое чутьё и ослепляет врагов мистическим светом.",
            MobEffects.BLINDNESS, 80, 0, 6.5,
            fx(MobEffects.LUCK, 260, 1), fx(MobEffects.ABSORPTION, 220, 1),
            fx(MobEffects.NIGHT_VISION, 260, 0)));

        add(result, a("odin", "Око Всеотца",
            "Открывает взору скрытые угрозы и усиливает волю к битве.",
            MobEffects.GLOWING, 180, 0, 8.0,
            fx(MobEffects.ABSORPTION, 260, 2), fx(MobEffects.LUCK, 260, 1),
            fx(MobEffects.DAMAGE_BOOST, 180, 0)));
        add(result, a("thor", "Мощь Мьёльнира",
            "Наполняет тело силой грома и защищает от пламени.",
            MobEffects.MOVEMENT_SLOWDOWN, 120, 1, 7.5,
            fx(MobEffects.DAMAGE_BOOST, 240, 2), fx(MobEffects.FIRE_RESISTANCE, 260, 0),
            fx(MobEffects.DAMAGE_RESISTANCE, 180, 0)));
        add(result, a("freya", "Благословение Ванов",
            "Возвращает здоровье, создаёт щит и ускоряет движения.",
            MobEffects.MOVEMENT_SLOWDOWN, 100, 0, 6.5,
            fx(MobEffects.REGENERATION, 260, 2), fx(MobEffects.ABSORPTION, 240, 1),
            fx(MobEffects.MOVEMENT_SPEED, 180, 0)));
        add(result, a("tyr", "Клятва непобедимого",
            "Укрепляет защиту и точность каждого ответного удара.",
            MobEffects.WEAKNESS, 120, 0, 6.5,
            fx(MobEffects.DAMAGE_RESISTANCE, 240, 1), fx(MobEffects.DAMAGE_BOOST, 220, 1)));
        add(result, a("heimdall", "Страж Биврёста",
            "Дарует зоркость стража и раскрывает местоположение врагов.",
            MobEffects.GLOWING, 200, 0, 9.0,
            fx(MobEffects.NIGHT_VISION, 320, 0), fx(MobEffects.DAMAGE_RESISTANCE, 220, 1),
            fx(MobEffects.MOVEMENT_SPEED, 180, 0)));
        add(result, a("loki", "Обманчивый облик",
            "Позволяет исчезнуть из поля зрения и быстро сменить позицию.",
            MobEffects.GLOWING, 120, 0, 6.5,
            fx(MobEffects.INVISIBILITY, 220, 0), fx(MobEffects.MOVEMENT_SPEED, 240, 1),
            fx(MobEffects.JUMP, 180, 0)));
        add(result, a("baldr", "Свет нерушимости",
            "Окружает избранного светлой защитой и ускоряет восстановление.",
            MobEffects.WEAKNESS, 100, 0, 6.0,
            fx(MobEffects.DAMAGE_RESISTANCE, 240, 1), fx(MobEffects.REGENERATION, 220, 0),
            fx(MobEffects.FIRE_RESISTANCE, 220, 0)));
        add(result, a("hel", "Холод Хельхейма",
            "Сдерживает натиск врагов и защищает от опасных падений.",
            MobEffects.WEAKNESS, 140, 0, 7.0,
            fx(MobEffects.DAMAGE_RESISTANCE, 240, 1), fx(MobEffects.ABSORPTION, 220, 1),
            fx(MobEffects.SLOW_FALLING, 260, 0)));

        add(result, a("ra", "Корона полудня",
            "Солнечный жар усиливает атаки, защищает от огня и рассеивает тьму.",
            MobEffects.MOVEMENT_SLOWDOWN, 100, 0, 7.0,
            fx(MobEffects.DAMAGE_BOOST, 220, 1), fx(MobEffects.FIRE_RESISTANCE, 300, 0),
            fx(MobEffects.NIGHT_VISION, 300, 0)));
        add(result, a("anubis", "Весы загробного суда",
            "Создаёт поглощающий щит и отмечает живых противников.",
            MobEffects.GLOWING, 180, 0, 8.0,
            fx(MobEffects.DAMAGE_RESISTANCE, 240, 1), fx(MobEffects.ABSORPTION, 240, 1),
            fx(MobEffects.NIGHT_VISION, 260, 0)));
        add(result, a("isis", "Крылья Исиды",
            "Дарует мощное восстановление, защиту и дыхание жизни.",
            MobEffects.WEAKNESS, 100, 0, 6.0,
            fx(MobEffects.REGENERATION, 260, 2), fx(MobEffects.ABSORPTION, 260, 1),
            fx(MobEffects.WATER_BREATHING, 220, 0)));
        add(result, a("set", "Буря красной пустыни",
            "Ветер пустыни ускоряет избранного и подавляет врагов.",
            MobEffects.MOVEMENT_SLOWDOWN, 120, 1, 7.5,
            fx(MobEffects.DAMAGE_BOOST, 220, 1), fx(MobEffects.MOVEMENT_SPEED, 220, 1),
            fx(MobEffects.FIRE_RESISTANCE, 220, 0)));
        add(result, a("horus", "Взгляд небесного сокола",
            "Обостряет зрение и повышает боевую реакцию.",
            MobEffects.GLOWING, 160, 0, 8.0,
            fx(MobEffects.DAMAGE_BOOST, 220, 1), fx(MobEffects.NIGHT_VISION, 320, 0),
            fx(MobEffects.MOVEMENT_SPEED, 180, 0)));
        add(result, a("thoth", "Печать мудрости",
            "Ускоряет работу и усиливает магическое чутьё.",
            MobEffects.WEAKNESS, 100, 0, 6.0,
            fx(MobEffects.DIG_SPEED, 260, 1), fx(MobEffects.LUCK, 260, 1),
            fx(MobEffects.ABSORPTION, 220, 0)));
        add(result, a("hathor", "Песнь жизни",
            "Возвращает силы и наполняет избранного жизненной энергией.",
            null, 0, 0, 0.0,
            fx(MobEffects.REGENERATION, 260, 1), fx(MobEffects.MOVEMENT_SPEED, 220, 0),
            fx(MobEffects.ABSORPTION, 220, 0)));
        add(result, a("sobek", "Покровитель глубин",
            "Укрепляет тело и позволяет свободно двигаться под водой.",
            MobEffects.MOVEMENT_SLOWDOWN, 120, 0, 7.0,
            fx(MobEffects.DAMAGE_RESISTANCE, 240, 1), fx(MobEffects.WATER_BREATHING, 320, 0),
            fx(MobEffects.DAMAGE_BOOST, 180, 0)));

        add(result, a("amaterasu", "Рассвет Аматэрасу",
            "Солнечный свет исцеляет, рассеивает тьму и защищает от огня.",
            MobEffects.WEAKNESS, 100, 0, 6.5,
            fx(MobEffects.REGENERATION, 240, 1), fx(MobEffects.FIRE_RESISTANCE, 280, 0),
            fx(MobEffects.NIGHT_VISION, 300, 0)));
        add(result, a("susanoo", "Штормовой танец",
            "Ускоряет атаки и движения, словно буря над морем.",
            MobEffects.MOVEMENT_SLOWDOWN, 120, 1, 7.5,
            fx(MobEffects.DAMAGE_BOOST, 220, 1), fx(MobEffects.MOVEMENT_SPEED, 220, 1),
            fx(MobEffects.JUMP, 200, 0)));
        add(result, a("tsukuyomi", "Лунное затмение",
            "Скрывает избранного в ночи и ослепляет ближайших противников.",
            MobEffects.BLINDNESS, 100, 0, 6.5,
            fx(MobEffects.INVISIBILITY, 220, 0), fx(MobEffects.NIGHT_VISION, 300, 0),
            fx(MobEffects.SLOW_FALLING, 240, 0)));
        add(result, a("izanagi", "Сотворение мира",
            "Соединяет защиту, восстановление и жизненную энергию.",
            MobEffects.WEAKNESS, 100, 0, 6.0,
            fx(MobEffects.ABSORPTION, 240, 1), fx(MobEffects.DAMAGE_RESISTANCE, 220, 0),
            fx(MobEffects.REGENERATION, 200, 0)));
        add(result, a("izanami", "Зов потустороннего мира",
            "Скрывает присутствие и наделяет зрением в мире духов.",
            MobEffects.GLOWING, 160, 0, 7.0,
            fx(MobEffects.INVISIBILITY, 220, 0), fx(MobEffects.DAMAGE_RESISTANCE, 200, 0),
            fx(MobEffects.NIGHT_VISION, 300, 0)));
        add(result, a("inari", "Удача кицунэ",
            "Притягивает удачу и усиливает ловкость и восстановление.",
            null, 0, 0, 0.0,
            fx(MobEffects.LUCK, 300, 2), fx(MobEffects.MOVEMENT_SPEED, 220, 1),
            fx(MobEffects.REGENERATION, 180, 0)));
        add(result, a("raijin", "Барабаны грома",
            "Наполняет удары силой грозы и защищает от жара.",
            MobEffects.MOVEMENT_SLOWDOWN, 120, 1, 7.0,
            fx(MobEffects.DAMAGE_BOOST, 220, 1), fx(MobEffects.MOVEMENT_SPEED, 180, 0),
            fx(MobEffects.FIRE_RESISTANCE, 220, 0)));
        add(result, a("fuujin", "Вихрь Фудзина",
            "Поднимает избранного потоком ветра и усиливает прыжки.",
            MobEffects.MOVEMENT_SLOWDOWN, 100, 0, 7.0,
            fx(MobEffects.MOVEMENT_SPEED, 260, 2), fx(MobEffects.JUMP, 240, 1),
            fx(MobEffects.SLOW_FALLING, 280, 0)));

        add(result, a("perun", "Кара Перуна",
            "Громовая ярость усиливает атаки, стойкость и защиту от огня.",
            MobEffects.WEAKNESS, 120, 0, 7.0,
            fx(MobEffects.DAMAGE_BOOST, 240, 1), fx(MobEffects.DAMAGE_RESISTANCE, 200, 0),
            fx(MobEffects.FIRE_RESISTANCE, 240, 0)));
        add(result, a("veles", "Тайна Нави",
            "Окружает избранного магическим щитом и раскрывает скрытое.",
            MobEffects.GLOWING, 160, 0, 7.0,
            fx(MobEffects.LUCK, 260, 1), fx(MobEffects.ABSORPTION, 240, 1),
            fx(MobEffects.NIGHT_VISION, 280, 0)));
        add(result, a("mokosh", "Нить жизни",
            "Восстанавливает жизненные силы и создаёт защитный покров.",
            null, 0, 0, 0.0,
            fx(MobEffects.REGENERATION, 260, 1), fx(MobEffects.ABSORPTION, 220, 0),
            fx(MobEffects.DAMAGE_RESISTANCE, 200, 0)));
        add(result, a("svarog", "Пламя небесной кузни",
            "Закаляет тело пламенем и ускоряет добычу и создание вещей.",
            MobEffects.MOVEMENT_SLOWDOWN, 100, 0, 6.5,
            fx(MobEffects.DAMAGE_BOOST, 220, 1), fx(MobEffects.FIRE_RESISTANCE, 300, 0),
            fx(MobEffects.DIG_SPEED, 220, 1)));
        add(result, a("dazhbog", "Солнечный дар",
            "Приносит свет, восстановление и защиту от пламени.",
            null, 0, 0, 0.0,
            fx(MobEffects.REGENERATION, 220, 0), fx(MobEffects.NIGHT_VISION, 320, 0),
            fx(MobEffects.FIRE_RESISTANCE, 240, 0)));
        add(result, a("stribog", "Дыхание ветров",
            "Дарует лёгкость, высокий прыжок и безопасное падение.",
            MobEffects.MOVEMENT_SLOWDOWN, 100, 0, 7.0,
            fx(MobEffects.MOVEMENT_SPEED, 260, 2), fx(MobEffects.JUMP, 220, 1),
            fx(MobEffects.SLOW_FALLING, 280, 0)));
        add(result, a("mara", "Морок зимней ночи",
            "Скрывает избранного и ослабляет тех, кто оказался рядом.",
            MobEffects.BLINDNESS, 80, 0, 6.5,
            fx(MobEffects.INVISIBILITY, 220, 0), fx(MobEffects.DAMAGE_RESISTANCE, 200, 0),
            fx(MobEffects.FIRE_RESISTANCE, 220, 0)));
        add(result, a("yarilo", "Весенний натиск",
            "Усиливает натиск, ускоряет движения и восстанавливает силы.",
            MobEffects.WEAKNESS, 100, 0, 6.0,
            fx(MobEffects.DAMAGE_BOOST, 220, 1), fx(MobEffects.MOVEMENT_SPEED, 220, 0),
            fx(MobEffects.REGENERATION, 180, 0)));

        add(result, a("dagda", "Пир изобилия",
            "Наполняет тело жизненной силой, удачей и защитной энергией.",
            null, 0, 0, 0.0,
            fx(MobEffects.REGENERATION, 260, 1), fx(MobEffects.LUCK, 260, 1),
            fx(MobEffects.ABSORPTION, 220, 0)));
        add(result, a("morrigan", "Воронья ярость",
            "Дарует боевую мощь и стойкость перед лицом опасности.",
            MobEffects.WEAKNESS, 120, 1, 7.0,
            fx(MobEffects.DAMAGE_BOOST, 220, 2), fx(MobEffects.DAMAGE_RESISTANCE, 220, 0),
            fx(MobEffects.MOVEMENT_SPEED, 180, 0)));
        add(result, a("lugh", "Совершенное мастерство",
            "Обостряет реакцию и ускоряет работу и точные удары.",
            MobEffects.WEAKNESS, 100, 0, 6.0,
            fx(MobEffects.DAMAGE_BOOST, 220, 1), fx(MobEffects.DIG_SPEED, 260, 1),
            fx(MobEffects.MOVEMENT_SPEED, 180, 0)));
        add(result, a("cernunnos", "Дух дикого леса",
            "Укрепляет связь с природой, даруя лёгкость и восстановление.",
            null, 0, 0, 0.0,
            fx(MobEffects.MOVEMENT_SPEED, 220, 0), fx(MobEffects.SLOW_FALLING, 280, 0),
            fx(MobEffects.REGENERATION, 200, 0)));

        add(result, a("jade_emperor", "Небесный мандат",
            "Небесный закон укрепляет защиту и создаёт мощный щит.",
            MobEffects.WEAKNESS, 120, 0, 7.0,
            fx(MobEffects.DAMAGE_RESISTANCE, 260, 2), fx(MobEffects.ABSORPTION, 260, 1),
            fx(MobEffects.LUCK, 200, 0)));
        add(result, a("nezha", "Колёса огненного ветра",
            "Ускоряет стремительные атаки и позволяет высоко прыгать.",
            MobEffects.MOVEMENT_SLOWDOWN, 120, 1, 7.0,
            fx(MobEffects.DAMAGE_BOOST, 220, 1), fx(MobEffects.MOVEMENT_SPEED, 240, 1),
            fx(MobEffects.JUMP, 240, 1)));
        add(result, a("dragon_king", "Воля морского дракона",
            "Дарует дыхание глубин, скорость плавания и крепкую защиту.",
            MobEffects.MOVEMENT_SLOWDOWN, 140, 1, 8.0,
            fx(MobEffects.WATER_BREATHING, 320, 0), fx(MobEffects.DOLPHINS_GRACE, 280, 0),
            fx(MobEffects.DAMAGE_RESISTANCE, 240, 1)));
        add(result, a("sun_wukong", "Облачный прыжок",
            "Позволяет стремительно перемещаться и безопасно приземляться.",
            MobEffects.WEAKNESS, 100, 0, 6.5,
            fx(MobEffects.MOVEMENT_SPEED, 260, 2), fx(MobEffects.JUMP, 240, 1),
            fx(MobEffects.SLOW_FALLING, 280, 0)));

        add(result, a("shiva", "Танец разрушения",
            "Наполняет тело разрушительной мощью и защищает от стихий.",
            MobEffects.MOVEMENT_SLOWDOWN, 120, 1, 7.5,
            fx(MobEffects.DAMAGE_BOOST, 240, 1), fx(MobEffects.DAMAGE_RESISTANCE, 220, 1),
            fx(MobEffects.FIRE_RESISTANCE, 260, 0)));
        add(result, a("vishnu", "Сохранение мироздания",
            "Создаёт мощную защиту и быстро восстанавливает здоровье.",
            MobEffects.WEAKNESS, 120, 0, 7.0,
            fx(MobEffects.DAMAGE_RESISTANCE, 260, 2), fx(MobEffects.REGENERATION, 240, 1),
            fx(MobEffects.ABSORPTION, 240, 1)));
        add(result, a("durga", "Львиный натиск",
            "Дарует непоколебимую мощь и позволяет выдерживать тяжёлые удары.",
            MobEffects.WEAKNESS, 140, 1, 7.5,
            fx(MobEffects.DAMAGE_BOOST, 240, 2), fx(MobEffects.DAMAGE_RESISTANCE, 240, 1)));
        add(result, a("ganesha", "Преодоление преград",
            "Притягивает удачу, укрепляет тело и возвращает здоровье.",
            null, 0, 0, 0.0,
            fx(MobEffects.LUCK, 300, 2), fx(MobEffects.DAMAGE_RESISTANCE, 220, 0),
            fx(MobEffects.REGENERATION, 220, 0)));

        add(result, a("quetzalcoatl", "Пернатое восхождение",
            "Поднимает избранного потоками ветра и облегчает движение.",
            MobEffects.MOVEMENT_SLOWDOWN, 100, 0, 7.0,
            fx(MobEffects.MOVEMENT_SPEED, 240, 1), fx(MobEffects.SLOW_FALLING, 300, 0),
            fx(MobEffects.JUMP, 240, 1)));
        add(result, a("huitzilopochtli", "Пылающий солнечный щит",
            "Соединяет мощь солнца, защиту от огня и зоркость в бою.",
            MobEffects.WEAKNESS, 100, 0, 7.0,
            fx(MobEffects.DAMAGE_BOOST, 220, 1), fx(MobEffects.FIRE_RESISTANCE, 300, 0),
            fx(MobEffects.NIGHT_VISION, 260, 0)));
        add(result, a("tezcatlipoca", "Зеркало ночи",
            "Скрывает избранного, усиливает его и ослепляет противников.",
            MobEffects.BLINDNESS, 100, 0, 7.0,
            fx(MobEffects.INVISIBILITY, 220, 0), fx(MobEffects.DAMAGE_BOOST, 180, 0),
            fx(MobEffects.NIGHT_VISION, 300, 0)));
        add(result, a("tlaloc", "Дождь плодородия",
            "Дарует дыхание под водой и постепенно возвращает здоровье.",
            MobEffects.MOVEMENT_SLOWDOWN, 120, 0, 7.0,
            fx(MobEffects.WATER_BREATHING, 320, 0), fx(MobEffects.REGENERATION, 220, 0),
            fx(MobEffects.DAMAGE_RESISTANCE, 180, 0)));

        add(result, a("marduk", "Победа над хаосом",
            "Сочетает сокрушительную силу и защиту перед сильными врагами.",
            MobEffects.WEAKNESS, 140, 1, 8.0,
            fx(MobEffects.DAMAGE_BOOST, 240, 2), fx(MobEffects.DAMAGE_RESISTANCE, 240, 1)));
        add(result, a("ishtar", "Звезда любви и войны",
            "Усиливает удары, возвращает здоровье и создаёт защитный щит.",
            MobEffects.WEAKNESS, 100, 0, 6.5,
            fx(MobEffects.DAMAGE_BOOST, 220, 1), fx(MobEffects.REGENERATION, 240, 1),
            fx(MobEffects.ABSORPTION, 200, 0)));
        add(result, a("enki", "Источник первозданной мудрости",
            "Дарует магическое чутьё, ускоряет работу и позволяет дышать под водой.",
            MobEffects.MOVEMENT_SLOWDOWN, 100, 0, 6.5,
            fx(MobEffects.LUCK, 260, 1), fx(MobEffects.DIG_SPEED, 240, 1),
            fx(MobEffects.WATER_BREATHING, 260, 0)));
        add(result, a("shamash", "Свет правосудия",
            "Раскрывает тьму, усиливает удары и возвращает жизненные силы.",
            MobEffects.GLOWING, 180, 0, 8.0,
            fx(MobEffects.NIGHT_VISION, 320, 0), fx(MobEffects.DAMAGE_BOOST, 180, 0),
            fx(MobEffects.REGENERATION, 220, 0)));

        add(result, a("maui", "Сила великого рыбака",
            "Дарует силу, стойкость и необычайную ловкость в воде.",
            MobEffects.MOVEMENT_SLOWDOWN, 120, 0, 7.0,
            fx(MobEffects.DAMAGE_BOOST, 220, 1), fx(MobEffects.DAMAGE_RESISTANCE, 240, 1),
            fx(MobEffects.DOLPHINS_GRACE, 240, 0)));
        add(result, a("pele", "Сердце вулкана",
            "Пробуждает вулканическую мощь, защищает от огня и ускоряет работу.",
            MobEffects.MOVEMENT_SLOWDOWN, 120, 0, 7.0,
            fx(MobEffects.DAMAGE_BOOST, 220, 1), fx(MobEffects.FIRE_RESISTANCE, 320, 0),
            fx(MobEffects.DIG_SPEED, 180, 0)));
        add(result, a("tangaroa", "Владыка океана",
            "Открывает дыхание глубин, скорость плавания и защиту волн.",
            MobEffects.MOVEMENT_SLOWDOWN, 140, 1, 8.0,
            fx(MobEffects.WATER_BREATHING, 320, 0), fx(MobEffects.DOLPHINS_GRACE, 280, 0),
            fx(MobEffects.DAMAGE_RESISTANCE, 240, 1)));
        add(result, a("tane", "Дыхание вечного леса",
            "Возвращает здоровье, смягчает падения и ускоряет движения.",
            null, 0, 0, 0.0,
            fx(MobEffects.REGENERATION, 260, 1), fx(MobEffects.SLOW_FALLING, 300, 0),
            fx(MobEffects.MOVEMENT_SPEED, 180, 0)));

        for (DivineCatalog.Deity deity : DivineCatalog.all()) {
            if (!result.containsKey(deity.id())) {
                throw new IllegalStateException("Missing active divine ability for " + deity.id());
            }
        }
        if (result.size() != DivineCatalog.all().size()) {
            throw new IllegalStateException("Divine ability catalogue must contain exactly one entry per deity");
        }
        return Map.copyOf(result);
    }

    private static void add(Map<String, Ability> target, Ability ability) {
        if (target.putIfAbsent(ability.deityId(), ability) != null) {
            throw new IllegalStateException("Duplicate divine ability: " + ability.deityId());
        }
    }

    public static Ability byDeityId(String deityId) {
        return ABILITIES.get(deityId);
    }

    public static List<Ability> all() {
        return List.copyOf(ABILITIES.values());
    }
}
