package com.worldsbeyond.core;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** Bridges Origins' native selections to Worlds Beyond's existing saved progression. */
public final class OriginsProgressSync {
    private static final String LAST_FLOOR_KEY = "WorldsBeyondOriginsSyncedFloor";
    private static final String LEGACY_PATRON_RESTORED_KEY = "WorldsBeyondOriginsPatronRestored";
    private static final String LEGACY_PATRON_MIGRATION_KEY = "WorldsBeyondOriginsPatronMigrationRequired";
    private static final String RACE_LOCK_NOTICE_KEY = "WorldsBeyondRaceLockNoticeTick";
    private static final String PATRON_PROMPTED_KEY = "WorldsBeyondPatronSelectionPrompted";

    private OriginsProgressSync() {}

    private static int run(ServerPlayer player, String command) {
        return player.getServer().getCommands().performPrefixedCommand(
            player.createCommandSourceStack().withPermission(4).withSuppressedOutput(), command);
    }

    private static void notifyRaceLocked(ServerPlayer player,CompoundTag tag) {
        long now=player.level().getGameTime(), last=tag.getLong(RACE_LOCK_NOTICE_KEY);
        if(!tag.contains(RACE_LOCK_NOTICE_KEY,CompoundTag.TAG_LONG)
            || (now>=last && now-last>=40L)) {
            player.sendSystemMessage(Component.literal(
                "Раса уже выбрана и закреплена. Возвращена исходная раса Worlds Beyond."));
            tag.putLong(RACE_LOCK_NOTICE_KEY,now);
        }
    }

    /** Keep Origins' shared resource aligned with the authoritative Worlds Beyond floor. */
    public static void syncFloorResource(ServerPlayer player, int currentFloor) {
        int safeFloor = Math.max(1, Math.min(100, currentFloor));
        CompoundTag tag = player.getPersistentData();
        int previous = tag.contains(LAST_FLOOR_KEY, CompoundTag.TAG_INT)
            ? Math.max(1, Math.min(100, tag.getInt(LAST_FLOOR_KEY))) : 1;
        int difference = safeFloor - previous;
        if (difference == 0) return;
        int result = run(player, "resource change @s worldsbeyond:floor_progress " + difference);
        if (result > 0) tag.putInt(LAST_FLOOR_KEY, safeFloor);
    }

    public static boolean isPatronMigrationRequired(ServerPlayer player) {
        return player.getPersistentData().getBoolean(LEGACY_PATRON_MIGRATION_KEY);
    }

    /** Explicitly open the Origins patron layer for first selection or an approved legacy migration. */
    public static boolean openPatronSelection(ServerPlayer player) {
        if(DivineProgress.hasPatron(player) && !isPatronMigrationRequired(player)) return false;
        String raceId=player.getPersistentData().getCompound("WorldsBeyondRaceEvolution").getString("RaceId");
        if(!RaceEvolutionProgress.isKnownRace(raceId)) {
            player.sendSystemMessage(Component.literal("Сначала выбери расу Worlds Beyond в Origins."));
            return false;
        }
        int result=run(player,"origin gui @s worldsbeyond:patron");
        if(result>0) player.getPersistentData().putBoolean(PATRON_PROMPTED_KEY,true);
        return result>0;
    }

    /** Open once automatically after race selection; migration prompts override an old prompt flag. */
    public static void promptPatronIfMissing(ServerPlayer player) {
        boolean migration=isPatronMigrationRequired(player);
        if(DivineProgress.hasPatron(player) && !migration) return;
        CompoundTag tag=player.getPersistentData();
        if(tag.getBoolean(PATRON_PROMPTED_KEY) && !migration) return;
        openPatronSelection(player);
    }

    /** Origins is authoritative; existing patron IDs can change only during an incompatible legacy migration. */
    public static boolean syncChosenPatron(ServerPlayer player, String deityId) {
        DivineCatalog.Deity deity = DivineCatalog.byId(deityId);
        String raceId = player.getPersistentData().getCompound("WorldsBeyondRaceEvolution").getString("RaceId");
        if (deity==null) return false;
        if (!RacePatronCompatibility.isCompatible(raceId, deity)) {
            if(DivineProgress.hasPatron(player)) {
                String current=DivineProgress.getPatron(player);
                run(player,"origin set @s worldsbeyond:patron worldsbeyond:patrons/"+current);
                player.sendSystemMessage(Component.literal(
                    "Этот покровитель несовместим с выбранной расой. Возвращён сохранённый покровитель."));
            } else {
                run(player,"origin set @s worldsbeyond:patron origins:empty");
                player.sendSystemMessage(Component.literal(
                    "Этот покровитель несовместим с выбранной расой. Выбери бога из доступных для своей расы."));
                promptPatronIfMissing(player);
            }
            return false;
        }
        if (DivineProgress.hasPatron(player)) {
            String currentPatron=DivineProgress.getPatron(player);
            if(currentPatron.equals(deityId)) return true;
            CompoundTag root=player.getPersistentData();
            if (!root.getBoolean(LEGACY_PATRON_MIGRATION_KEY)) {
                int restored=run(player,"origin set @s worldsbeyond:patron worldsbeyond:patrons/"+currentPatron);
                if(restored>0) player.sendSystemMessage(Component.literal(
                    "Покровитель уже выбран. Возвращён прежний покровитель; смена требует отдельного игрового механизма."));
                else player.sendSystemMessage(Component.literal(
                    "Не удалось сменить покровителя: сохранённый выбор Worlds Beyond остаётся главным."));
                return false;
            }
            String previous = currentPatron;
            if (!DivineProgress.replacePatronForOriginsMigration(player, deityId)) return false;
            DivineEvolutionProgress.resetForPatronMigration(player,deityId);
            root.putBoolean(LEGACY_PATRON_MIGRATION_KEY, false);
            root.putBoolean(LEGACY_PATRON_RESTORED_KEY, true);
            root.putBoolean(PATRON_PROMPTED_KEY,true);
            player.sendSystemMessage(Component.literal("Старый покровитель «" + previous
                + "» не подходил выбранной расе. Прогресс Divine Path сохранён; божественное дерево нового покровителя начинается отдельно: "
                + deity.name() + "."));
            return true;
        }
        boolean chosen = DivineProgress.choosePatron(player, deityId);
        if (chosen) player.sendSystemMessage(Component.literal("Выбран покровитель: " + deity.name() + "."));
        return chosen;
    }

    /** Called from the selected race's Origins callback; restores a legacy patron only after its race is known. */
    public static boolean onRaceSelected(ServerPlayer player,String raceId) {
        if(!RaceEvolutionProgress.isKnownRace(raceId)) return false;
        CompoundTag root=player.getPersistentData();
        CompoundTag evolution=root.getCompound("WorldsBeyondRaceEvolution");
        String existingRace=evolution.getString("RaceId");
        if(!existingRace.isEmpty() && !existingRace.equals(raceId)) {
            if(RaceEvolutionProgress.isKnownRace(existingRace)) {
                run(player,"origin set @s origins:origin worldsbeyond:races/"+existingRace);
            }
            notifyRaceLocked(player,root);
            return false;
        }
        int selected=run(player,"origin has origin @s origins:origin worldsbeyond:races/"+raceId);
        if(selected<=0) return false;
        evolution.putString("RaceId",raceId);
        root.put("WorldsBeyondRaceEvolution",evolution);
        if(DivineProgress.hasPatron(player)) {
            restoreLegacyPatronOrigin(player,raceId);
        } else {
            promptPatronIfMissing(player);
        }
        return true;
    }

    /** Restore a pre-Origins save's existing patron without changing its Worlds Beyond patron ID. */
    public static void restoreLegacyPatronOrigin(ServerPlayer player,String raceId) {
        if(!DivineProgress.hasPatron(player) || !RaceEvolutionProgress.isKnownRace(raceId)) return;
        CompoundTag tag=player.getPersistentData();
        if(tag.getBoolean(LEGACY_PATRON_RESTORED_KEY)
            || tag.getBoolean(LEGACY_PATRON_MIGRATION_KEY)) return;
        String deityId=DivineProgress.getPatron(player);
        DivineCatalog.Deity legacyDeity=DivineCatalog.byId(deityId);
        if (!RacePatronCompatibility.isCompatible(raceId, legacyDeity)) {
            tag.putBoolean(LEGACY_PATRON_MIGRATION_KEY,true);
            tag.putBoolean(PATRON_PROMPTED_KEY,false);
            player.sendSystemMessage(Component.literal(
                "Старый покровитель несовместим с выбранной расой. Выбери совместимого бога в Origins; уровень, XP и навыки сохранятся."));
            promptPatronIfMissing(player);
            return;
        }
        int result=run(player,"origin set @s worldsbeyond:patron worldsbeyond:patrons/"+deityId);
        if(result>0) tag.putBoolean(LEGACY_PATRON_RESTORED_KEY,true);
        else {
            tag.putBoolean(LEGACY_PATRON_MIGRATION_KEY,true);
            tag.putBoolean(PATRON_PROMPTED_KEY,false);
            player.sendSystemMessage(Component.literal(
                "Старого покровителя не удалось восстановить в Origins. Выбери совместимого бога; уровень, XP и навыки сохранятся."));
            promptPatronIfMissing(player);
        }
    }
}
