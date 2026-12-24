package com.worldsbeyond.core;

import java.util.List;

/** Talent-book disciplines unlocked through story chapters and player quest rank. */
public final class TalentBookCatalog {
    public record TalentBook(String id, String name, String chapterId, String requiredRank,
                             String weaponBonuses, String activeSkill, String skillDescription) {}

    private static final List<TalentBook> BOOKS = List.of(
        new TalentBook("round_table", "Книга талантов Рыцарей Круглого стола",
            "round_table", "B",
            "Усиление длинного меча; улучшение боя мечом и щитом; повышенная устойчивость при блокировании.",
            "Клятва круглого стола",
            "Временная стойка: следующий обмен ударами усиливает рубящий удар и укрепляет блок щитом.")
    );

    private TalentBookCatalog() {}

    public static List<TalentBook> all() { return BOOKS; }

    public static TalentBook byId(String id) {
        return BOOKS.stream().filter(book -> book.id().equals(id)).findFirst().orElse(null);
    }
}
