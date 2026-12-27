package com.worldsbeyond.core;

import java.util.List;

/**
 * Canonical catalog of the 65 personal divine weapons.
 *
 * Weapon handling is delegated to Epic Fight's neutral base animations.
 * No deity weapon declares an Epic Fight innate skill: unlockable combat
 * techniques, stances and advanced combos remain the responsibility of
 * Worlds Beyond skill books.
 */
public final class DivineWeaponCatalog {
    public enum Archetype {
        SWORD("worldsbeyond:divine_sword", "sword", "one_hand",
            "sword", 3, 0.10, 0.08, 0.36, 0.0, 0.0, -0.36,
            List.of("epicfight:biped/combat/sword_auto1", "epicfight:biped/combat/sword_auto2", "epicfight:biped/combat/sword_auto3",
                "epicfight:biped/combat/sword_dash", "epicfight:biped/combat/sword_airslash"),
            8.0F, 1.6F, 2.2F, 3),
        GREATSWORD("worldsbeyond:divine_greatsword", "greatsword", "two_hand",
            "greatsword", 4, 0.13, 0.10, 0.55, 0.0, 0.0, -0.55,
            List.of("epicfight:biped/combat/greatsword_auto1", "epicfight:biped/combat/greatsword_auto2",
                "epicfight:biped/combat/greatsword_dash", "epicfight:biped/combat/greatsword_airslash"),
            10.5F, 0.95F, 3.8F, 4),
        LONGSWORD("worldsbeyond:divine_longsword", "longsword", "two_hand",
            "longsword", 3, 0.11, 0.08, 0.44, 0.0, 0.0, -0.44,
            List.of("epicfight:biped/combat/longsword_auto1", "epicfight:biped/combat/longsword_auto2",
                "epicfight:biped/combat/longsword_auto3", "epicfight:biped/combat/longsword_dash",
                "epicfight:biped/combat/longsword_airslash"),
            9.0F, 1.2F, 2.7F, 3),
        UCHIGATANA("worldsbeyond:divine_uchigatana", "uchigatana", "two_hand",
            "uchigatana", 5, 0.08, 0.06, 0.40, 0.0, 0.0, -0.40,
            List.of("epicfight:biped/combat/uchigatana_auto1", "epicfight:biped/combat/uchigatana_auto2",
                "epicfight:biped/combat/uchigatana_auto3", "epicfight:biped/combat/uchigatana_dash",
                "epicfight:biped/combat/uchigatana_airslash"),
            8.0F, 1.7F, 2.2F, 3),
        TACHI("worldsbeyond:divine_tachi", "tachi", "two_hand",
            "tachi", 3, 0.10, 0.075, 0.475, 0.0, 0.0, -0.475,
            List.of("epicfight:biped/combat/tachi_auto1", "epicfight:biped/combat/tachi_auto2",
                "epicfight:biped/combat/tachi_auto3", "epicfight:biped/combat/tachi_dash",
                "epicfight:biped/combat/longsword_airslash"),
            8.5F, 1.4F, 2.5F, 3),
        SPEAR("worldsbeyond:divine_spear", "spear", "two_hand",
            "spear", 4, 0.09, 0.09, 0.525, 0.0, 0.0, -0.525,
            List.of("epicfight:biped/combat/spear_twohand_auto1", "epicfight:biped/combat/spear_twohand_auto2",
                "epicfight:biped/combat/spear_dash", "epicfight:biped/combat/spear_twohand_airslash"),
            8.0F, 1.3F, 2.6F, 3),
        STAFF("worldsbeyond:divine_staff", "spear", "two_hand",
            "spear", 3, 0.11, 0.09, 0.425, 0.0, 0.0, -0.425,
            List.of("epicfight:biped/combat/spear_twohand_auto1", "epicfight:biped/combat/spear_twohand_auto2",
                "epicfight:biped/combat/spear_dash", "epicfight:biped/combat/spear_twohand_airslash"),
            7.0F, 1.2F, 2.0F, 2),
        DAGGER("worldsbeyond:divine_dagger", "dagger", "one_hand",
            "dagger", 3, 0.06, 0.05, 0.15, 0.0, 0.0, -0.15,
            List.of("epicfight:biped/combat/dagger_auto1", "epicfight:biped/combat/dagger_auto2",
                "epicfight:biped/combat/dagger_auto3", "epicfight:biped/combat/dagger_dash",
                "epicfight:biped/combat/dagger_airslash"),
            6.0F, 2.2F, 1.4F, 2),
        SCYTHE("worldsbeyond:divine_scythe", "spear", "two_hand",
            "spear", 4, 0.14, 0.10, 0.525, 0.0, 0.0, -0.525,
            List.of("epicfight:biped/combat/spear_twohand_auto1",
                "epicfight:biped/combat/spear_twohand_auto2",
                "epicfight:biped/combat/spear_dash",
                "epicfight:biped/combat/spear_twohand_airslash"),
            9.2F, 1.0F, 3.2F, 3),
        AXE("worldsbeyond:divine_axe", "axe", "one_hand",
            "tools", 3, 0.12, 0.09, 0.29, 0.0, 0.0, -0.29,
            List.of("epicfight:biped/combat/axe_auto1", "epicfight:biped/combat/axe_auto2",
                "epicfight:biped/combat/axe_dash", "epicfight:biped/combat/axe_airslash"),
            9.5F, 1.0F, 3.2F, 3),
        BOW("epicfight:bow", "bow", "common",
            "none", 1, 0.4, 0.4, 0.8, 0.0, 0.0, -0.3,
            List.of(), 3.0F, 1.0F, 0.5F, 1),
        TRIDENT("epicfight:trident", "trident", "common",
            "spear", 4, 0.10, 0.08, 0.475, 0.0, 0.0, -0.475,
            List.of(), 9.5F, 1.1F, 3.0F, 3);

        private final String epicFightType;
        private final String weaponCategory;
        private final String defaultStyle;
        private final String colliderPreset;
        private final int colliderNumber;
        private final double sizeX, sizeY, sizeZ, centerX, centerY, centerZ;
        private final List<String> comboAnimations;
        private final float attackDamage, attackSpeed, impact;
        private final int maxStrikes;

        Archetype(String epicFightType, String weaponCategory, String defaultStyle,
                  String colliderPreset, int colliderNumber,
                  double sizeX, double sizeY, double sizeZ,
                  double centerX, double centerY, double centerZ,
                  List<String> comboAnimations,
                  float attackDamage, float attackSpeed, float impact, int maxStrikes) {
            this.epicFightType = epicFightType;
            this.weaponCategory = weaponCategory;
            this.defaultStyle = defaultStyle;
            this.colliderPreset = colliderPreset;
            this.colliderNumber = colliderNumber;
            this.sizeX = sizeX;
            this.sizeY = sizeY;
            this.sizeZ = sizeZ;
            this.centerX = centerX;
            this.centerY = centerY;
            this.centerZ = centerZ;
            this.comboAnimations = comboAnimations;
            this.attackDamage = attackDamage;
            this.attackSpeed = attackSpeed;
            this.impact = impact;
            this.maxStrikes = maxStrikes;
        }

        public double armorNegation() {
            return switch (this) {
                case SWORD -> 8.0D;
                case GREATSWORD -> 16.0D;
                case LONGSWORD -> 12.0D;
                case UCHIGATANA -> 10.0D;
                case TACHI -> 12.0D;
                case SPEAR -> 9.0D;
                case STAFF -> 4.0D;
                case DAGGER -> 5.0D;
                case SCYTHE -> 14.0D;
                case AXE -> 15.0D;
                case BOW -> 2.0D;
                case TRIDENT -> 11.0D;
            };
        }
        public double reachBonus() {
            return switch (this) {
                case SWORD -> 0.10D;
                case GREATSWORD -> 0.20D;
                case LONGSWORD -> 0.18D;
                case UCHIGATANA -> 0.12D;
                case TACHI -> 0.18D;
                case SPEAR -> 0.50D;
                case STAFF -> 0.35D;
                case DAGGER -> 0.02D;
                case SCYTHE -> 0.48D;
                case AXE -> 0.12D;
                case BOW -> 0.0D;
                case TRIDENT -> 0.38D;
            };
        }
        public int durability() {
            return switch (this) {
                case DAGGER -> 2100;
                case UCHIGATANA -> 2500;
                case SWORD -> 2800;
                case TACHI, LONGSWORD -> 3000;
                case SPEAR, STAFF -> 3200;
                case AXE -> 3400;
                case SCYTHE, GREATSWORD, TRIDENT -> 3600;
                case BOW -> 2400;
            };
        }
        public String displayName() {
            return switch (this) {
                case SWORD -> "Одноручный меч";
                case GREATSWORD -> "Двуручный меч";
                case LONGSWORD -> "Длинный меч";
                case UCHIGATANA -> "Утигатана";
                case TACHI -> "Тати";
                case SPEAR -> "Копьё";
                case STAFF -> "Посох";
                case DAGGER -> "Кинжал";
                case SCYTHE -> "Коса";
                case AXE -> "Топор";
                case BOW -> "Лук";
                case TRIDENT -> "Трезубец";
            };
        } 
        /** Back-mounted visual profile for the Curios sheath renderer. */
        public String sheathStyle() {
            return switch (this) {
                case SWORD, LONGSWORD -> "sword";
                case GREATSWORD -> "greatsword";
                case UCHIGATANA, TACHI -> "katana";
                case DAGGER -> "dagger";
                case SPEAR, STAFF, SCYTHE -> "polearm";
                case AXE -> "axe";
                case BOW -> "bow";
                case TRIDENT -> "trident";
            };
        }
        public String epicFightType() { return epicFightType; }
        public String weaponCategory() { return weaponCategory; }
        public String defaultStyle() { return defaultStyle; }
        public String colliderPreset() { return colliderPreset; }
        public int colliderNumber() { return colliderNumber; }
        public double sizeX() { return sizeX; }
        public double sizeY() { return sizeY; }
        public double sizeZ() { return sizeZ; }
        public double centerX() { return centerX; }
        public double centerY() { return centerY; }
        public double centerZ() { return centerZ; }
        public List<String> comboAnimations() { return comboAnimations; }
        public float attackDamage() { return attackDamage; }
        public float attackSpeed() { return attackSpeed; }
        public float impact() { return impact; }
        public int maxStrikes() { return maxStrikes; }
        public boolean usesNativeRangedPreset() { return this == BOW || this == TRIDENT; }
    }

    public record Definition(String deityId, String name, Archetype archetype) {
        public String itemId() { return deityId + "_divine_weapon"; }
        public String epicFightType() { return archetype.epicFightType(); }
        public float attackDamage() { return archetype.attackDamage(); }
        public float attackSpeed() { return archetype.attackSpeed(); }
        public double armorNegation() { return archetype.armorNegation(); }
        public double reachBonus() { return archetype.reachBonus(); }
        public int durability() { return archetype.durability(); }
        public String weaponTypeName() { return archetype.displayName(); }
        public float impact() { return archetype.impact(); }
        public int maxStrikes() { return archetype.maxStrikes(); }
        public DivineCatalog.Deity deity() { return DivineCatalog.byId(deityId); }
    }

    private static final List<Definition> WEAPONS = List.of(
        new Definition("zeus", "Скипетр молний", Archetype.STAFF),
        new Definition("athena", "Копьё мудрости Паллада", Archetype.SPEAR),
        new Definition("ares", "Кровавый меч войны", Archetype.GREATSWORD),
        new Definition("poseidon", "Трезубец океанских глубин", Archetype.TRIDENT),
        new Definition("apollo", "Солнечный лук", Archetype.BOW),
        new Definition("hephaestus", "Молот божественной кузни", Archetype.AXE),
        new Definition("hermes", "Кадуцей ветров", Archetype.STAFF),
        new Definition("hades", "Скипетр подземного царства", Archetype.STAFF),
        new Definition("hecate", "Посох трёх лун", Archetype.STAFF),
        new Definition("odin", "Копьё Гунгнир", Archetype.SPEAR),
        new Definition("thor", "Мьёльнир", Archetype.AXE),
        new Definition("freya", "Клинок Брисингамен", Archetype.SWORD),
        new Definition("tyr", "Меч небесной клятвы", Archetype.LONGSWORD),
        new Definition("heimdall", "Хофунд", Archetype.LONGSWORD),
        new Definition("loki", "Посох обмана", Archetype.STAFF),
        new Definition("baldr", "Солнечный клинок", Archetype.SWORD),
        new Definition("hel", "Коса вечной тьмы", Archetype.SCYTHE),
        new Definition("ra", "Посох солнечного диска", Archetype.STAFF),
        new Definition("anubis", "Клинок загробного суда", Archetype.SWORD),
        new Definition("isis", "Скипетр магии жизни", Archetype.STAFF),
        new Definition("set", "Посох пустынной бури", Archetype.STAFF),
        new Definition("horus", "Копьё небесного сокола", Archetype.SPEAR),
        new Definition("thoth", "Посох древних знаний", Archetype.STAFF),
        new Definition("hathor", "Жезл небесной музыки", Archetype.STAFF),
        new Definition("sobek", "Топор речного крокодила", Archetype.AXE),
        new Definition("amaterasu", "Кусанаги", Archetype.UCHIGATANA),
        new Definition("susanoo", "Клинок небесной бури", Archetype.TACHI),
        new Definition("tsukuyomi", "Лунная катана", Archetype.UCHIGATANA),
        new Definition("izanagi", "Копьё Аме-но-Нубоко", Archetype.SPEAR),
        new Definition("izanami", "Серп пограничья", Archetype.DAGGER),
        new Definition("inari", "Посох девяти хвостов", Archetype.STAFF),
        new Definition("raijin", "Барабаны грома", Archetype.STAFF),
        new Definition("fuujin", "Копьё ветров", Archetype.SPEAR),
        new Definition("perun", "Топор небесной кары", Archetype.AXE),
        new Definition("veles", "Посох Нави", Archetype.STAFF),
        new Definition("mokosh", "Веретено судьбы", Archetype.DAGGER),
        new Definition("svarog", "Молот небесного кузнеца", Archetype.AXE),
        new Definition("dazhbog", "Солнечный диск", Archetype.TRIDENT),
        new Definition("stribog", "Копьё ветров", Archetype.SPEAR),
        new Definition("mara", "Коса зимы", Archetype.SCYTHE),
        new Definition("yarilo", "Серповидный клинок весны", Archetype.TACHI),
        new Definition("dagda", "Палица изобилия", Archetype.AXE),
        new Definition("morrigan", "Копьё ворона", Archetype.SPEAR),
        new Definition("lugh", "Копьё непобедимого света", Archetype.SPEAR),
        new Definition("cernunnos", "Рогатый посох природы", Archetype.STAFF),
        new Definition("jade_emperor", "Жезл небесного закона", Archetype.STAFF),
        new Definition("nezha", "Копьё огненного острия", Archetype.SPEAR),
        new Definition("dragon_king", "Трезубец морского дракона", Archetype.TRIDENT),
        new Definition("sun_wukong", "Жуи Цзиньгу Бан", Archetype.STAFF),
        new Definition("shiva", "Тришул", Archetype.SPEAR),
        new Definition("vishnu", "Сударшана", Archetype.TRIDENT),
        new Definition("durga", "Меч божественной победы", Archetype.GREATSWORD),
        new Definition("ganesha", "Топор устранения препятствий", Archetype.AXE),
        new Definition("quetzalcoatl", "Пернатое копьё ветров", Archetype.SPEAR),
        new Definition("huitzilopochtli", "Копьё солнечной войны", Archetype.SPEAR),
        new Definition("tezcatlipoca", "Обсидиановый клинок", Archetype.LONGSWORD),
        new Definition("tlaloc", "Жезл грозовых вод", Archetype.STAFF),
        new Definition("marduk", "Копьё победителя хаоса", Archetype.SPEAR),
        new Definition("ishtar", "Меч небесной любви и войны", Archetype.SWORD),
        new Definition("enki", "Посох первозданных вод", Archetype.STAFF),
        new Definition("shamash", "Солнечный клинок правосудия", Archetype.SWORD),
        new Definition("maui", "Крюк Манаиакалани", Archetype.AXE),
        new Definition("pele", "Посох вулканического пламени", Archetype.STAFF),
        new Definition("tangaroa", "Трезубец глубин", Archetype.TRIDENT),
        new Definition("tane", "Копьё живого леса", Archetype.SPEAR)
    );

    private DivineWeaponCatalog() {}

    public static List<Definition> all() { return WEAPONS; }

    public static Definition byDeityId(String deityId) {
        return WEAPONS.stream().filter(entry -> entry.deityId().equals(deityId)).findFirst().orElse(null);
    }
}
