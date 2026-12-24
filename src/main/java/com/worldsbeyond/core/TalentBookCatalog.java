package com.worldsbeyond.core;

import java.util.List;

/** Talent-book disciplines and their unique visual identities in the in-game book menu. */
public final class TalentBookCatalog {
    public record Appearance(int cover, int trim, int glow, String emblem, String subtitle) {}
    public record TalentBook(String id, String name, String chapterId, String requiredRank,
                             String weaponBonuses, String activeSkill, String skillDescription,
                             Appearance appearance) {}

    private static final List<TalentBook> BOOKS = List.of(
        new TalentBook("round_table", "Книга талантов Рыцарей Круглого стола",
            "round_table", "D",
            "Усиление длинного меча; улучшение боя мечом и щитом; повышенная устойчивость при блокировании.",
            "Клятва круглого стола",
            "Временная стойка: следующий обмен ударами усиливает рубящий удар и укрепляет блок щитом.",
            new Appearance(0xFF263B59, 0xFFD8B66A, 0xFF8FC7F2, "♜", "Сталь • честь • защита"))
    );

    private TalentBookCatalog() {}

    public static List<TalentBook> all() { return BOOKS; }

    public static TalentBook byId(String id) {
        return BOOKS.stream().filter(book -> book.id().equals(id)).findFirst().orElse(null);
    }
}
