package com.worldsbeyond.core;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/** Unique passive blessing profiles for every deity-bound relic. */
public final class DivineArtifactPowerCatalog {
    public record Power(String name, String description,
                        MobEffect primary, int primaryAmplifier,
                        MobEffect secondary, int secondaryAmplifier,
                        MobEffect aura, int auraAmplifier, double auraRadius) {}

    public enum Trigger { ALWAYS, ON_HIT, ON_BOSS_HIT, ON_BLOCK_BREAK, ON_KILL, ON_HURT, UNDERWATER, SPRINTING, LOW_HEALTH, FULL_HEALTH, AIRBORNE, NIGHT, DAYLIGHT, RAIN, SURROUNDED, BURNING, SPELL_CAST, MOVING }

    /** Each patron has a distinct passive activation condition. */
    public static Trigger triggerForDeityId(String id) {
        if (id == null) return null;
        return switch (id) {
            case "zeus" -> Trigger.ON_HIT;
            case "athena" -> Trigger.ON_HURT;
            case "ares" -> Trigger.ON_KILL;
            case "poseidon" -> Trigger.UNDERWATER;
            case "apollo" -> Trigger.DAYLIGHT;
            case "hephaestus" -> Trigger.ON_BLOCK_BREAK;
            case "hermes" -> Trigger.SPRINTING;
            case "hades" -> Trigger.ON_KILL;
            case "hecate" -> Trigger.NIGHT;
            case "odin" -> Trigger.SPELL_CAST;
            case "thor" -> Trigger.ON_HIT;
            case "freya" -> Trigger.ON_KILL;
            case "tyr" -> Trigger.ON_HURT;
            case "heimdall" -> Trigger.SURROUNDED;
            case "loki" -> Trigger.SPRINTING;
            case "baldr" -> Trigger.FULL_HEALTH;
            case "hel" -> Trigger.LOW_HEALTH;
            case "ra" -> Trigger.DAYLIGHT;
            case "anubis" -> Trigger.ON_KILL;
            case "isis" -> Trigger.ON_HURT;
            case "set" -> Trigger.MOVING;
            case "horus" -> Trigger.AIRBORNE;
            case "thoth" -> Trigger.SPELL_CAST;
            case "hathor" -> Trigger.ON_KILL;
            case "sobek" -> Trigger.UNDERWATER;
            case "amaterasu" -> Trigger.DAYLIGHT;
            case "susanoo" -> Trigger.ON_HIT;
            case "tsukuyomi" -> Trigger.NIGHT;
            case "izanagi" -> Trigger.ON_HURT;
            case "izanami" -> Trigger.NIGHT;
            case "inari" -> Trigger.ALWAYS;
            case "raijin" -> Trigger.ON_HIT;
            case "fuujin" -> Trigger.AIRBORNE;
            case "perun" -> Trigger.ON_HIT;
            case "veles" -> Trigger.SPELL_CAST;
            case "mokosh" -> Trigger.ON_HURT;
            case "svarog" -> Trigger.ON_BLOCK_BREAK;
            case "dazhbog" -> Trigger.DAYLIGHT;
            case "stribog" -> Trigger.SPRINTING;
            case "mara" -> Trigger.NIGHT;
            case "yarilo" -> Trigger.ON_KILL;
            case "dagda" -> Trigger.ON_KILL;
            case "morrigan" -> Trigger.ON_HIT;
            case "lugh" -> Trigger.SPRINTING;
            case "cernunnos" -> Trigger.MOVING;
            case "jade_emperor" -> Trigger.ON_HURT;
            case "nezha" -> Trigger.SPRINTING;
            case "dragon_king" -> Trigger.UNDERWATER;
            case "sun_wukong" -> Trigger.AIRBORNE;
            case "shiva" -> Trigger.ON_HIT;
            case "vishnu" -> Trigger.ON_HURT;
            case "durga" -> Trigger.ON_KILL;
            case "ganesha" -> Trigger.ALWAYS;
            case "quetzalcoatl" -> Trigger.AIRBORNE;
            case "huitzilopochtli" -> Trigger.BURNING;
            case "tezcatlipoca" -> Trigger.NIGHT;
            case "tlaloc" -> Trigger.RAIN;
            case "marduk" -> Trigger.ON_BOSS_HIT;
            case "ishtar" -> Trigger.ON_KILL;
            case "enki" -> Trigger.SPELL_CAST;
            case "shamash" -> Trigger.NIGHT;
            case "maui" -> Trigger.ON_HIT;
            case "pele" -> Trigger.BURNING;
            case "tangaroa" -> Trigger.UNDERWATER;
            case "tane" -> Trigger.MOVING;
            default -> null;
        };
    }

    public static String triggerDescription(String id) {
        Trigger trigger = triggerForDeityId(id);
        if (trigger == null) return "Условие пробуждения не определено.";
        return switch (trigger) {
            case ALWAYS -> "Пока реликвия находится в руке.";
            case ON_HIT -> "Срабатывает при успешном попадании по врагу; имеет внутреннюю перезарядку.";
            case ON_BOSS_HIT -> "Усиливает попадания по элитным врагам и боссам.";
            case ON_BLOCK_BREAK -> "Срабатывает при разрушении блока и на короткое время пробуждает силу ремесла.";
            case ON_KILL -> "Срабатывает после победы над противником и восстанавливает силы.";
            case ON_HURT -> "Срабатывает при получении урона и помогает пережить следующий удар.";
            case UNDERWATER -> "Усиливается, пока владелец находится в воде.";
            case SPRINTING -> "Активируется во время бега.";
            case LOW_HEALTH -> "Пробуждается, когда здоровье опускается ниже 40%.";
            case FULL_HEALTH -> "Пока здоровье почти полностью восстановлено, поддерживает защитный эффект.";
            case AIRBORNE -> "Активируется во время прыжка или падения.";
            case NIGHT -> "Пробуждается в ночное время.";
            case DAYLIGHT -> "Пробуждается в дневное время.";
            case RAIN -> "Усиливается во время дождя.";
            case SURROUNDED -> "Активируется, когда рядом несколько противников.";
            case BURNING -> "Пробуждается рядом с огнём или в лаве.";
            case SPELL_CAST -> "Срабатывает после сотворения заклинания.";
            case MOVING -> "Активируется во время активного перемещения.";
        };
    }

    private DivineArtifactPowerCatalog() {}

    private static Power p(String name, String description, MobEffect primary, int primaryAmp,
                            MobEffect secondary, int secondaryAmp,
                            MobEffect aura, int auraAmp, double radius) {
        return new Power(name, description, primary, primaryAmp, secondary, secondaryAmp,
            aura, auraAmp, radius);
    }

    /** Metadata-only accessor for unit tests and UI that must not bootstrap Minecraft's effect registry. */
    public static String passiveNameForDeityId(String id) {
        if (id == null) return null;
        return switch (id) {
            case "zeus" -> "Сердце грозы";
            case "athena" -> "Эгида мудрости";
            case "ares" -> "Жажда битвы";
            case "poseidon" -> "Жемчужина бездны";
            case "apollo" -> "Солнечный диск";
            case "hephaestus" -> "Искра первокузни";
            case "hermes" -> "Крылатая сандалия";
            case "hades" -> "Ключ царства теней";
            case "hecate" -> "Лунный трискелион";
            case "odin" -> "Руна Всеотца";
            case "thor" -> "Осколок Мьёльнира";
            case "freya" -> "Слеза Ванов";
            case "tyr" -> "Клятва правой руки";
            case "heimdall" -> "Око Биврёста";
            case "loki" -> "Маска перевёртыша";
            case "baldr" -> "Свет Бальдра";
            case "hel" -> "Ледяная печать Хель";
            case "ra" -> "Корона солнечного диска";
            case "anubis" -> "Весы Маат";
            case "isis" -> "Узел жизни Исиды";
            case "set" -> "Песчаное сердце";
            case "horus" -> "Перо небесного сокола";
            case "thoth" -> "Папирус мудрости";
            case "hathor" -> "Систр жизни";
            case "sobek" -> "Клык речного царя";
            case "amaterasu" -> "Зеркало Аматэрасу";
            case "susanoo" -> "Клинок шторма";
            case "tsukuyomi" -> "Лунный осколок";
            case "izanagi" -> "Первозданный камень";
            case "izanami" -> "Зеркало Йоми";
            case "inari" -> "Лисья монета удачи";
            case "raijin" -> "Барабанный талисман";
            case "fuujin" -> "Веер четырёх ветров";
            case "perun" -> "Громовой камень Перуна";
            case "veles" -> "Посох Нави";
            case "mokosh" -> "Прядь судьбы";
            case "svarog" -> "Наковальня небес";
            case "dazhbog" -> "Солнечный колос";
            case "stribog" -> "Перст ветра";
            case "mara" -> "Зеркало зимнего морока";
            case "yarilo" -> "Венец весеннего солнца";
            case "dagda" -> "Котёл изобилия";
            case "morrigan" -> "Воронье перо войны";
            case "lugh" -> "Копьё мастерства";
            case "cernunnos" -> "Рог дикого леса";
            case "jade_emperor" -> "Нефритовый мандат";
            case "nezha" -> "Огненные колёса";
            case "dragon_king" -> "Жемчужина драконьего моря";
            case "sun_wukong" -> "Золотой обруч Великого мудреца";
            case "shiva" -> "Третий глаз Шивы";
            case "vishnu" -> "Диск Сударшана";
            case "durga" -> "Львиный медальон";
            case "ganesha" -> "Сломанный бивень Ганеши";
            case "quetzalcoatl" -> "Пернатый плащ ветра";
            case "huitzilopochtli" -> "Солнечный щит колибри";
            case "tezcatlipoca" -> "Дымящееся зеркало";
            case "tlaloc" -> "Маска дождя";
            case "marduk" -> "Печать победителя хаоса";
            case "ishtar" -> "Звезда Иштар";
            case "enki" -> "Чаша первозданных вод";
            case "shamash" -> "Солнечная печать суда";
            case "maui" -> "Крюк Мауи";
            case "pele" -> "Вулканическое сердце";
            case "tangaroa" -> "Раковина океанского владыки";
            case "tane" -> "Семя мирового дерева";
            default -> null;
        };
    }

    public static Power byDeityId(String id) {
        if (id == null) return null;
        return switch (id) {
            case "zeus" -> p("Сердце грозы", "Пока реликвия в руке, усиливает скорость и удар; иногда сдерживает ближайших врагов.", MobEffects.MOVEMENT_SPEED, 0, MobEffects.DAMAGE_BOOST, 0, MobEffects.MOVEMENT_SLOWDOWN, 0, 3.5);
            case "athena" -> p("Эгида мудрости", "Постоянно поддерживает защитный покров и ослабляет натиск рядом стоящих врагов.", MobEffects.DAMAGE_RESISTANCE, 0, MobEffects.ABSORPTION, 0, MobEffects.WEAKNESS, 0, 4.0);
            case "ares" -> p("Жажда битвы", "Усиливает атаки и ускоряет восстановление после побед над противниками.", MobEffects.DAMAGE_BOOST, 0, MobEffects.MOVEMENT_SPEED, 0, null, 0, 0);
            case "poseidon" -> p("Жемчужина бездны", "Даёт дыхание под водой и ловкость в водной среде.", MobEffects.WATER_BREATHING, 0, MobEffects.DOLPHINS_GRACE, 0, MobEffects.MOVEMENT_SLOWDOWN, 0, 3.5);
            case "apollo" -> p("Солнечный диск", "Постепенно восстанавливает жизненные силы и защищает от огня.", MobEffects.REGENERATION, 0, MobEffects.FIRE_RESISTANCE, 0, MobEffects.GLOWING, 0, 3.0);
            case "hephaestus" -> p("Искра первокузни", "Ускоряет работу инструментами и защищает владельца от жара.", MobEffects.DIG_SPEED, 0, MobEffects.FIRE_RESISTANCE, 0, null, 0, 0);
            case "hermes" -> p("Крылатая сандалия", "Повышает скорость передвижения и смягчает падения.", MobEffects.MOVEMENT_SPEED, 0, MobEffects.SLOW_FALLING, 0, null, 0, 0);
            case "hades" -> p("Ключ царства теней", "Защищает от ослабления и позволяет видеть скрытые угрозы.", MobEffects.DAMAGE_RESISTANCE, 0, MobEffects.NIGHT_VISION, 0, MobEffects.WEAKNESS, 0, 3.5);
            case "hecate" -> p("Лунный трискелион", "Усиливает магическое чутьё, удачу и защиту от тёмных чар.", MobEffects.LUCK, 1, MobEffects.ABSORPTION, 0, MobEffects.BLINDNESS, 0, 3.0);
            case "odin" -> p("Руна Всеотца", "Укрепляет волю, даёт поглощающий щит и раскрывает врагов.", MobEffects.ABSORPTION, 0, MobEffects.LUCK, 0, MobEffects.GLOWING, 0, 4.5);
            case "thor" -> p("Осколок Мьёльнира", "Усиливает физическую мощь и стойкость к огню.", MobEffects.DAMAGE_BOOST, 0, MobEffects.FIRE_RESISTANCE, 0, MobEffects.MOVEMENT_SLOWDOWN, 0, 3.5);
            case "freya" -> p("Слеза Ванов", "Ускоряет регенерацию и создаёт дополнительный защитный запас.", MobEffects.REGENERATION, 0, MobEffects.ABSORPTION, 0, null, 0, 0);
            case "tyr" -> p("Клятва правой руки", "Усиливает стойкость и боевую силу в прямом столкновении.", MobEffects.DAMAGE_RESISTANCE, 0, MobEffects.DAMAGE_BOOST, 0, null, 0, 0);
            case "heimdall" -> p("Око Биврёста", "Обостряет зрение и заранее показывает приближающиеся угрозы.", MobEffects.NIGHT_VISION, 0, MobEffects.MOVEMENT_SPEED, 0, MobEffects.GLOWING, 0, 5.0);
            case "loki" -> p("Маска перевёртыша", "Дарует ловкость, удачу и краткие окна скрытности при исследовании.", MobEffects.MOVEMENT_SPEED, 0, MobEffects.LUCK, 0, null, 0, 0);
            case "baldr" -> p("Свет Бальдра", "Укрепляет защиту, восстановление и стойкость к пламени.", MobEffects.DAMAGE_RESISTANCE, 0, MobEffects.REGENERATION, 0, null, 0, 0);
            case "hel" -> p("Ледяная печать Хель", "Создаёт поглощающий щит и замедляет врагов, подошедших слишком близко.", MobEffects.ABSORPTION, 0, MobEffects.SLOW_FALLING, 0, MobEffects.MOVEMENT_SLOWDOWN, 1, 3.5);
            case "ra" -> p("Корона солнечного диска", "Усиливает жар и защищает от огня, освещая тёмные места.", MobEffects.FIRE_RESISTANCE, 0, MobEffects.NIGHT_VISION, 0, null, 0, 0);
            case "anubis" -> p("Весы Маат", "Укрепляет защиту и помечает живых противников рядом.", MobEffects.DAMAGE_RESISTANCE, 0, MobEffects.ABSORPTION, 0, MobEffects.GLOWING, 0, 4.5);
            case "isis" -> p("Узел жизни Исиды", "Поддерживает регенерацию и защиту, помогая пережить затяжные бои.", MobEffects.REGENERATION, 0, MobEffects.ABSORPTION, 0, null, 0, 0);
            case "set" -> p("Песчаное сердце", "Усиливает подвижность в жарких землях и ослабляет ближайших врагов.", MobEffects.MOVEMENT_SPEED, 0, MobEffects.FIRE_RESISTANCE, 0, MobEffects.WEAKNESS, 0, 3.5);
            case "horus" -> p("Перо небесного сокола", "Улучшает боевую зоркость и ускоряет реакцию.", MobEffects.MOVEMENT_SPEED, 0, MobEffects.NIGHT_VISION, 0, MobEffects.GLOWING, 0, 4.0);
            case "thoth" -> p("Папирус мудрости", "Ускоряет добычу и усиливает удачу исследователя.", MobEffects.DIG_SPEED, 0, MobEffects.LUCK, 0, null, 0, 0);
            case "hathor" -> p("Систр жизни", "Поддерживает здоровье и помогает союзникам рядом.", MobEffects.REGENERATION, 0, MobEffects.ABSORPTION, 0, null, 0, 0);
            case "sobek" -> p("Клык речного царя", "Даёт водную стойкость и укрепляет тело владельца.", MobEffects.WATER_BREATHING, 0, MobEffects.DAMAGE_RESISTANCE, 0, null, 0, 0);
            case "amaterasu" -> p("Зеркало Аматэрасу", "Дарует восстановление и огненную защиту солнечного божества.", MobEffects.REGENERATION, 0, MobEffects.FIRE_RESISTANCE, 0, null, 0, 0);
            case "susanoo" -> p("Клинок шторма", "Ускоряет движения и усиливает натиск, когда реликвия в руке.", MobEffects.MOVEMENT_SPEED, 0, MobEffects.DAMAGE_BOOST, 0, MobEffects.MOVEMENT_SLOWDOWN, 0, 3.5);
            case "tsukuyomi" -> p("Лунный осколок", "Усиливает скрытность и зрение в темноте.", MobEffects.NIGHT_VISION, 0, MobEffects.LUCK, 0, MobEffects.BLINDNESS, 0, 3.0);
            case "izanagi" -> p("Первозданный камень", "Поддерживает баланс защиты, поглощения и восстановления.", MobEffects.DAMAGE_RESISTANCE, 0, MobEffects.ABSORPTION, 0, null, 0, 0);
            case "izanami" -> p("Зеркало Йоми", "Защищает от угроз и раскрывает ближайших противников.", MobEffects.INVISIBILITY, 0, MobEffects.NIGHT_VISION, 0, MobEffects.GLOWING, 0, 3.5);
            case "inari" -> p("Лисья монета удачи", "Повышает удачу, скорость и восстановление.", MobEffects.LUCK, 1, MobEffects.MOVEMENT_SPEED, 0, null, 0, 0);
            case "raijin" -> p("Барабанный талисман", "Усиливает натиск и подвижность, как раскаты грома.", MobEffects.DAMAGE_BOOST, 0, MobEffects.MOVEMENT_SPEED, 0, MobEffects.MOVEMENT_SLOWDOWN, 0, 3.5);
            case "fuujin" -> p("Веер четырёх ветров", "Ускоряет бег, усиливает прыжки и смягчает падение.", MobEffects.MOVEMENT_SPEED, 0, MobEffects.JUMP, 0, null, 0, 0);
            case "perun" -> p("Громовой камень Перуна", "Усиливает удары и стойкость, аура грома сдерживает врагов.", MobEffects.DAMAGE_BOOST, 0, MobEffects.DAMAGE_RESISTANCE, 0, MobEffects.WEAKNESS, 0, 4.0);
            case "veles" -> p("Посох Нави", "Даёт удачу и поглощение, помогая выдерживать магические столкновения.", MobEffects.LUCK, 0, MobEffects.ABSORPTION, 0, MobEffects.GLOWING, 0, 4.0);
            case "mokosh" -> p("Прядь судьбы", "Поддерживает здоровье и защитный покров.", MobEffects.REGENERATION, 0, MobEffects.ABSORPTION, 0, null, 0, 0);
            case "svarog" -> p("Наковальня небес", "Ускоряет ремесло и защищает от огня.", MobEffects.DIG_SPEED, 0, MobEffects.FIRE_RESISTANCE, 0, null, 0, 0);
            case "dazhbog" -> p("Солнечный колос", "Дарует свет, восстановление и устойчивость к огню.", MobEffects.NIGHT_VISION, 0, MobEffects.REGENERATION, 0, null, 0, 0);
            case "stribog" -> p("Перст ветра", "Ускоряет движение и делает падения безопаснее.", MobEffects.MOVEMENT_SPEED, 0, MobEffects.SLOW_FALLING, 0, null, 0, 0);
            case "mara" -> p("Зеркало зимнего морока", "Скрывает владельца от чужого взгляда и ослабляет близких врагов.", MobEffects.DAMAGE_RESISTANCE, 0, MobEffects.INVISIBILITY, 0, MobEffects.WEAKNESS, 0, 3.0);
            case "yarilo" -> p("Венец весеннего солнца", "Усиливает натиск и ускоряет восстановление.", MobEffects.DAMAGE_BOOST, 0, MobEffects.REGENERATION, 0, null, 0, 0);
            case "dagda" -> p("Котёл изобилия", "Увеличивает жизненную силу и удачу, поддерживает щит.", MobEffects.REGENERATION, 0, MobEffects.LUCK, 0, MobEffects.ABSORPTION, 0, 3.0);
            case "morrigan" -> p("Воронье перо войны", "Усиливает удар и ускоряет движение в опасности.", MobEffects.DAMAGE_BOOST, 1, MobEffects.MOVEMENT_SPEED, 0, MobEffects.WEAKNESS, 0, 3.5);
            case "lugh" -> p("Копьё мастерства", "Улучшает точность натиска и скорость работы.", MobEffects.DAMAGE_BOOST, 0, MobEffects.DIG_SPEED, 0, null, 0, 0);
            case "cernunnos" -> p("Рог дикого леса", "Возвращает жизненную силу и облегчает движение по пересечённой местности.", MobEffects.REGENERATION, 0, MobEffects.SLOW_FALLING, 0, MobEffects.MOVEMENT_SLOWDOWN, 0, 3.0);
            case "jade_emperor" -> p("Нефритовый мандат", "Создаёт постоянный малый щит и укрепляет защиту.", MobEffects.DAMAGE_RESISTANCE, 0, MobEffects.ABSORPTION, 1, MobEffects.WEAKNESS, 0, 4.0);
            case "nezha" -> p("Огненные колёса", "Повышают скорость и силу стремительного натиска.", MobEffects.MOVEMENT_SPEED, 0, MobEffects.DAMAGE_BOOST, 0, null, 0, 0);
            case "dragon_king" -> p("Жемчужина драконьего моря", "Укрепляет защиту и позволяет свободно двигаться под водой.", MobEffects.WATER_BREATHING, 0, MobEffects.DAMAGE_RESISTANCE, 0, MobEffects.MOVEMENT_SLOWDOWN, 0, 4.0);
            case "sun_wukong" -> p("Золотой обруч Великого мудреца", "Дарует ловкость, высокий прыжок и защиту от падений.", MobEffects.MOVEMENT_SPEED, 0, MobEffects.JUMP, 1, MobEffects.GLOWING, 0, 3.0);
            case "shiva" -> p("Третий глаз Шивы", "Усиливает мощь и сопротивление разрушительным ударам.", MobEffects.DAMAGE_BOOST, 0, MobEffects.DAMAGE_RESISTANCE, 0, MobEffects.WEAKNESS, 0, 4.0);
            case "vishnu" -> p("Диск Сударшана", "Поддерживает защиту и постепенно восстанавливает здоровье.", MobEffects.DAMAGE_RESISTANCE, 1, MobEffects.REGENERATION, 0, null, 0, 0);
            case "durga" -> p("Львиный медальон", "Усиливает силу и стойкость против сильных противников.", MobEffects.DAMAGE_BOOST, 1, MobEffects.DAMAGE_RESISTANCE, 0, null, 0, 0);
            case "ganesha" -> p("Сломанный бивень Ганеши", "Приносит удачу, защищает и помогает пережить опасность.", MobEffects.LUCK, 1, MobEffects.ABSORPTION, 0, null, 0, 0);
            case "quetzalcoatl" -> p("Пернатый плащ ветра", "Облегчает полёт, прыжки и быстрое перемещение.", MobEffects.SLOW_FALLING, 0, MobEffects.MOVEMENT_SPEED, 0, null, 0, 0);
            case "huitzilopochtli" -> p("Солнечный щит колибри", "Дарует огненную стойкость и усиливает атаки.", MobEffects.FIRE_RESISTANCE, 0, MobEffects.DAMAGE_BOOST, 0, null, 0, 0);
            case "tezcatlipoca" -> p("Дымящееся зеркало", "Скрывает присутствие и ослабляет ближайших противников.", MobEffects.INVISIBILITY, 0, MobEffects.LUCK, 0, MobEffects.WEAKNESS, 0, 3.5);
            case "tlaloc" -> p("Маска дождя", "Поддерживает дыхание, восстановление и спокойствие водной стихии.", MobEffects.WATER_BREATHING, 0, MobEffects.REGENERATION, 0, MobEffects.MOVEMENT_SLOWDOWN, 0, 3.5);
            case "marduk" -> p("Печать победителя хаоса", "Усиливает тяжёлые удары и выдержку против могучих врагов.", MobEffects.DAMAGE_BOOST, 1, MobEffects.DAMAGE_RESISTANCE, 0, MobEffects.WEAKNESS, 0, 4.0);
            case "ishtar" -> p("Звезда Иштар", "Соединяет воинскую мощь и восстановление жизненной силы.", MobEffects.DAMAGE_BOOST, 0, MobEffects.REGENERATION, 0, null, 0, 0);
            case "enki" -> p("Чаша первозданных вод", "Усиливает удачу, магическую стойкость и дыхание под водой.", MobEffects.LUCK, 0, MobEffects.WATER_BREATHING, 0, null, 0, 0);
            case "shamash" -> p("Солнечная печать суда", "Раскрывает угрозы во тьме и укрепляет жизненную силу.", MobEffects.NIGHT_VISION, 0, MobEffects.REGENERATION, 0, MobEffects.GLOWING, 0, 4.0);
            case "maui" -> p("Крюк Мауи", "Усиливает силу, сопротивление и свободу движения в воде.", MobEffects.DAMAGE_BOOST, 0, MobEffects.DAMAGE_RESISTANCE, 0, MobEffects.MOVEMENT_SLOWDOWN, 0, 3.5);
            case "pele" -> p("Вулканическое сердце", "Защищает от огня и усиливает мощь владельца.", MobEffects.FIRE_RESISTANCE, 0, MobEffects.DAMAGE_BOOST, 0, null, 0, 0);
            case "tangaroa" -> p("Раковина океанского владыки", "Укрепляет защиту и сохраняет дыхание под водой.", MobEffects.WATER_BREATHING, 0, MobEffects.DAMAGE_RESISTANCE, 0, null, 0, 0);
            case "tane" -> p("Семя мирового дерева", "Возвращает здоровье и смягчает падения среди дикой природы.", MobEffects.REGENERATION, 0, MobEffects.SLOW_FALLING, 0, null, 0, 0);
            default -> null;
        };
    }

    /**
     * Passive resonance grows in three deliberate awakenings across the eight relic ranks:
     * rank 3 (level 108), rank 6 (level 262), and the true form at rank 8 (level 364).
     */
    public static int passiveRankBonusForTier(int tier) {
        int rank = Math.max(0, Math.min(8, tier));
        if (rank >= 8) return 3;
        if (rank >= 6) return 2;
        if (rank >= 3) return 1;
        return 0;
    }

    /**
     * Triggered relic passives recover faster as the relic awakens and its owner
     * masters the matching Divine branch. The 2-second floor prevents proc spam.
     */
    public static int scaledProcCooldownTicks(int baseCooldownTicks, int artifactTier,
                                               int masteryTier) {
        int base = Math.max(40, baseCooldownTicks);
        int rankProgress = Math.max(0, Math.min(8, artifactTier) - 1);
        int mastery = Math.max(0, Math.min(3, masteryTier));
        double factor = 1.0D / (1.0D + rankProgress * 0.035D + mastery * 0.02D);
        return Math.max(40, (int) Math.ceil(base * factor));
    }

    private static void applySelfBlessing(ServerPlayer player, Power power, int tier, int duration) {
        int affinity = DivineSkillTree.patronMasteryTier(player);
        int rankBonus = passiveRankBonusForTier(tier) + (affinity >= 2 ? 1 : 0);
        int resonantDuration = duration + affinity * 20;
        player.addEffect(new MobEffectInstance(power.primary(), resonantDuration,
            Math.min(3, power.primaryAmplifier() + rankBonus), true, false, false));
        if (power.secondary() != null) {
            player.addEffect(new MobEffectInstance(power.secondary(), resonantDuration,
                Math.min(3, power.secondaryAmplifier() + rankBonus), true, false, false));
        }
    }

    private static void applyAura(ServerPlayer player, Power power, int tier, int duration) {
        if (power.aura() == null) return;
        int affinity = DivineSkillTree.patronMasteryTier(player);
        double radius = power.auraRadius() + tier * 0.25D + affinity * 0.35D;
        int rankBonus = passiveRankBonusForTier(tier) + (affinity >= 2 ? 1 : 0);
        int resonantDuration = duration + affinity * 15;
        for (LivingEntity target : DivineTargeting.nearbyHostiles(player, radius)) {
            target.addEffect(new MobEffectInstance(power.aura(), resonantDuration,
                Math.min(2, power.auraAmplifier() + rankBonus), true, true, true));
        }
    }

    private static boolean procReady(ServerPlayer player, String id,
                                     int baseCooldownTicks, int artifactTier) {
        String key = "WorldsBeyondRelicProc_" + id;
        long now = player.level().getGameTime();
        long nextUse = player.getPersistentData().getLong(key);
        if (now < nextUse) return false;
        int mastery = DivineSkillTree.patronMasteryTier(player);
        int cooldown = scaledProcCooldownTicks(baseCooldownTicks, artifactTier, mastery);
        player.getPersistentData().putLong(key, now + cooldown);
        return true;
    }

    /** Triggered blessing for aggressive relics; the returned multiplier is deliberately capped. */
    public static float applyOnHit(ServerPlayer player, int tier, net.minecraft.world.entity.LivingEntity target) {
        String id = DivineProgress.getPatron(player);
        Trigger trigger = triggerForDeityId(id);
        boolean hostileTarget = DivineTargeting.isHostile(player, target);
        boolean bossTarget = hostileTarget && target.getMaxHealth() >= 100.0F;
        if (tier <= 0 || !hostileTarget
            || (trigger != Trigger.ON_HIT && trigger != Trigger.ON_BOSS_HIT)
            || (trigger == Trigger.ON_BOSS_HIT && !bossTarget)
            || !procReady(player, id, trigger == Trigger.ON_BOSS_HIT ? 140 : 100, tier)) return 1.0F;
        Power power = byDeityId(id);
        if (power == null) return 1.0F;
        applySelfBlessing(player, power, tier, 100 + tier * 10);
        if (power.aura() != null && DivineTargeting.isHostile(player, target)) {
            int affinity = DivineSkillTree.patronMasteryTier(player);
            target.addEffect(new MobEffectInstance(power.aura(), 80 + tier * 8 + affinity * 15,
                Math.min(2, power.auraAmplifier() + passiveRankBonusForTier(tier)
                    + (affinity >= 2 ? 1 : 0)), true, true, true));
        }
        float affinityBonus = DivineSkillTree.patronMasteryTier(player) * 0.003F;
        return trigger == Trigger.ON_BOSS_HIT
            ? 1.06F + tier * 0.006F + affinityBonus
            : 1.035F + tier * 0.004F + affinityBonus;
    }

    /** Artisan relics briefly awaken when their owner breaks a block. */
    public static void applyOnBlockBreak(ServerPlayer player, int tier) {
        String id = DivineProgress.getPatron(player);
        if (tier <= 0 || triggerForDeityId(id) != Trigger.ON_BLOCK_BREAK
            || !procReady(player, id, 60, tier)) return;
        Power power = byDeityId(id);
        if (power != null) applySelfBlessing(player, power, tier, 100 + tier * 10);
    }

    /** Finishing a hostile foe can trigger the relic's recovery/empowerment blessing. */
    public static void applyOnKill(ServerPlayer player, int tier) {
        String id = DivineProgress.getPatron(player);
        if (tier <= 0 || triggerForDeityId(id) != Trigger.ON_KILL
            || !procReady(player, id, 120, tier)) return;
        Power power = byDeityId(id);
        if (power == null) return;
        player.heal(1.5F + tier * 0.35F);
        applySelfBlessing(player, power, tier, 120 + tier * 12);
    }

    /** Defensive relics create a short emergency ward after a meaningful hit. */
    public static void applyOnHurt(ServerPlayer player, int tier) {
        String id = DivineProgress.getPatron(player);
        if (tier <= 0 || triggerForDeityId(id) != Trigger.ON_HURT
            || !procReady(player, id, 160, tier)) return;
        Power power = byDeityId(id);
        if (power == null) return;
        applySelfBlessing(player, power, tier, 100 + tier * 10);
        player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 80 + tier * 8,
            tier >= 5 ? 1 : 0, true, false, false));
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60 + tier * 6,
            0, true, false, false));
    }

    /** Arcane patrons receive a brief blessing after a spell is successfully cast. */
    public static void applyOnSpellCast(ServerPlayer player, int tier) {
        String id = DivineProgress.getPatron(player);
        if (tier <= 0 || triggerForDeityId(id) != Trigger.SPELL_CAST
            || !procReady(player, id, 100, tier)) return;
        Power power = byDeityId(id);
        if (power != null) applySelfBlessing(player, power, tier, 100 + tier * 12);
    }

    private static boolean environmentalTriggerActive(ServerPlayer player, Trigger trigger) {
        long time = Math.floorMod(player.level().getDayTime(), 24000L);
        return switch (trigger) {
            case ALWAYS -> true;
            case UNDERWATER -> player.isInWater();
            case SPRINTING -> player.isSprinting();
            case LOW_HEALTH -> player.getHealth() <= player.getMaxHealth() * 0.40F;
            case FULL_HEALTH -> player.getHealth() >= player.getMaxHealth() * 0.95F;
            case AIRBORNE -> !player.onGround() && !player.isFallFlying();
            case NIGHT -> time >= 13000L && time < 23000L;
            case DAYLIGHT -> time < 12000L;
            case RAIN -> player.level().isRaining();
            case SURROUNDED -> DivineTargeting.nearbyHostiles(player, 7.0D).size() >= 3;
            case BURNING -> player.isOnFire() || player.isInLava();
            case MOVING -> player.getDeltaMovement().horizontalDistanceSqr() > 0.015D;
            case ON_HIT, ON_BOSS_HIT, ON_BLOCK_BREAK, ON_KILL, ON_HURT, SPELL_CAST -> false;
        };
    }

    /** Applies continuous or condition-based effects only while the matching relic is held. */
    public static void applyHeldPassive(ServerPlayer player, int tier) {
        String id = DivineProgress.getPatron(player);
        Power power = byDeityId(id);
        Trigger trigger = triggerForDeityId(id);
        if (power == null || trigger == null || tier <= 0
            || !environmentalTriggerActive(player, trigger)) return;
        applySelfBlessing(player, power, tier, 60);
        applyAura(player, power, tier, 50);
    }
}
