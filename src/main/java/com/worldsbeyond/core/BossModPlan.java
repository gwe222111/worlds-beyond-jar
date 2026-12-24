package com.worldsbeyond.core;

/**
 * Authoritative source-mod plan for the 100-floor campaign.
 * Milestone floors keep their established Worlds Beyond custom bosses;
 * the listed mod pools apply to the other main-boss and mini-boss encounters.
 */
public final class BossModPlan {
    private BossModPlan() {}

    public static String sourceForFloor(int floor) {
        if (floor < 1 || floor > 100) return "Неизвестный этаж";
        if (floor == 100) return "Worlds Beyond — Первый Архитектор";
        if (floor % 10 == 0) return "Worlds Beyond — уникальный босс рубежа";
        if (floor <= 10) return "Mowzie's Mobs";
        if (floor <= 20) return "Eternal Tales";
        if (floor <= 30) return "Alex's Caves";
        if (floor <= 40) return "EEEAB's Mobs";
        if (floor <= 50) return "Block Factory's Bosses";
        if (floor <= 60) return "L_Ender's Cataclysm";
        if (floor <= 70) return "Eternal Tales";
        if (floor <= 80) return "L_Ender's Cataclysm";
        if (floor <= 90) return "Сильнейшие боссы всех подключённых модов";
        return "Уникальные усиленные боссы Worlds Beyond";
    }

    public static String describe(int floor) {
        if (floor < 1 || floor > 100) return "Этаж должен быть от 1 до 100.";
        String source = sourceForFloor(floor);
        if (floor == 100) {
            return "Финальный этаж: Первый Архитектор (Worlds Beyond). Unahzaal может быть отдельным сюжетным/рейдовым противником, но не заменяет утверждённого финального босса.";
        }
        if (floor % 10 == 0) {
            return "Рубежный этаж " + floor + ": " + source
                + ". Босс рубежа остаётся уникальным и не заменяется боссом стороннего мода.";
        }
        if (floor <= 80) {
            return "Этаж " + floor + ": основной пул боссов и мини-боссов — " + source
                + ". Точные сущности и registry ID подключаются после проверки установленных версий модов.";
        }
        if (floor <= 90) {
            return "Этаж " + floor + ": пул сильнейших боссов разных модов. Рубежный босс 90-го этажа остаётся Архонтом Ста Этажей.";
        }
        return "Этаж " + floor + ": уникальные усиленные противники Worlds Beyond; на 100-м этаже ждёт Первый Архитектор.";
    }
}
