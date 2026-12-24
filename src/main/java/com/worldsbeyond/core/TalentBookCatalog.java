package com.worldsbeyond.core;

import java.util.List;

/** Talent-book disciplines and their unique visual identities in the in-game book menu. */
public final class TalentBookCatalog {
    public record Appearance(int cover, int trim, int glow, String emblem, String subtitle) {}
    public record TalentBook(String id, String name, String chapterId, String requiredRank,
                             String weaponBonuses, String activeSkill, String skillDescription,
                             Appearance appearance) {}

    private static final List<TalentBook> BOOKS = List.of(
        book("round_table", "Книга талантов Рыцарей Круглого стола", "round_table", "D",
            "Усиление длинного меча; улучшение боя мечом и щитом; повышенная устойчивость при блокировании.",
            "Клятва круглого стола", "Временная стойка: следующий рубящий удар сильнее, а блок щитом крепче.",
            0xFF263B59, 0xFFD8B66A, 0xFF8FC7F2, "♜", "Сталь • честь • защита"),
        book("sand_kingdom", "Книга песчаного царства", "sand_kingdom", "C",
            "Специализация на копьях и тяжёлых клинках; бонусы против бронированных врагов.",
            "Печать дюн", "Порыв песка ослабляет врагов перед мощным выпадом.",
            0xFF8B552B, 0xFFE7BD62, 0xFFFFD98A, "☼", "Песок • руины • власть"),
        book("frost_path", "Книга ледяного пути", "frost_path", "C",
            "Усиление быстрых клинков и точных ударов; сопротивление замедлению.",
            "Ледяной след", "Серия ударов замедляет противника и усиливает следующий выпад.",
            0xFF244C68, 0xFFBDEBFA, 0xFF83DDF5, "❄", "Лёд • выдержка • точность"),
        book("ancient_jungle", "Книга древних джунглей", "ancient_jungle", "B",
            "Усиление парных клинков и луков; бонусы при атаке из укрытия.",
            "Зов лиан", "Корни на короткое время удерживают ближайшего противника.",
            0xFF285334, 0xFFB5D46A, 0xFF83E58B, "❧", "Рост • охота • жизнь"),
        book("dark_cult", "Книга тёмного культа", "dark_cult", "B",
            "Усиление тяжёлого оружия; дополнительный урон по ослабленным целям.",
            "Клеймо палача", "Метка повышает урон следующего тяжёлого удара.",
            0xFF38243E, 0xFFB45B66, 0xFFE17B8A, "†", "Клятва • тень • расплата"),
        book("depths", "Книга глубин", "depths", "A",
            "Специализация на молотах и щитах; стойкость к отбрасыванию.",
            "Гул бездны", "Удар по земле создаёт волну, сбивающую врагов с шага.",
            0xFF173E4A, 0xFF58C5B7, 0xFF6CE7D5, "◈", "Бездна • камень • сила"),
        book("ash_warrior", "Книга пепельного воина", "ash_warrior", "A",
            "Усиление топоров и двуручного оружия; огненный урон сериями.",
            "Пепельный вихрь", "Круговой удар обжигает противников вокруг героя.",
            0xFF593326, 0xFFE18A45, 0xFFFFB45C, "♨", "Пепел • ярость • огонь"),
        book("rift", "Книга разлома", "rift", "S",
            "Усиление быстрых клинков; уклонения открывают окно для контратаки.",
            "Шаг сквозь грань", "Короткое смещение позволяет избежать атаки и ответить ударом.",
            0xFF30265C, 0xFF9D8BFA, 0xFFC1A7FF, "✧", "Пустота • скорость • грань"),
        book("archon", "Книга Архонта", "archon", "S",
            "Универсальная защита для выбранного стиля оружия; усиление точных попаданий.",
            "Приговор Архонта", "Мощная направленная атака после короткой подготовки.",
            0xFF594A24, 0xFFFFD66E, 0xFFFFE9A3, "♛", "Закон • испытание • власть"),
        book("first_architect", "Книга Первого Архитектора", "first_architect", "S",
            "Высшая специализация выбранного оружейного стиля; усиливает освоенные приёмы.",
            "Переписывание мира", "На короткое время усиливает выбранный стиль и защищает от прерывания.",
            0xFF242B35, 0xFFE6F0FF, 0xFFB7D7FF, "✥", "Начало • творение • предел")
    );

    private static TalentBook book(String id, String name, String chapter, String rank,
                                   String bonuses, String skill, String description,
                                   int cover, int trim, int glow, String emblem, String subtitle) {
        return new TalentBook(id, name, chapter, rank, bonuses, skill, description,
            new Appearance(cover, trim, glow, emblem, subtitle));
    }

    private TalentBookCatalog() {}
    public static List<TalentBook> all() { return BOOKS; }
    public static TalentBook byId(String id) {
        return BOOKS.stream().filter(book -> book.id().equals(id)).findFirst().orElse(null);
    }
}
