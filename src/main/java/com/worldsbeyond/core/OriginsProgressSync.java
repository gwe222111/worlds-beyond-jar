package com.worldsbeyond.core;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** Bridges Origins' native selections to Worlds Beyond's existing saved progression. */
public final class OriginsProgressSync {
    private static final String LAST_LEVEL_KEY = "WorldsBeyondOriginsSyncedLevel";
    private static final String LEGACY_PATRON_RESTORED_KEY = "WorldsBeyondOriginsPatronRestored";
    private static final String LEGACY_PATRON_MIGRATION_KEY = "WorldsBeyondOriginsPatronMigrationRequired";
    private static final String RACE_LOCK_NOTICE_KEY = "WorldsBeyondRaceLockNoticeTick";
    private static final String PATRON_PROMPTED_KEY = "WorldsBeyondPatronSelectionPrompted";
    private static final String RACES_DISABLED_KEY = "WorldsBeyondRacesTemporarilyDisabled";

    private OriginsProgressSync() {}

    private static int run(ServerPlayer player, String command) {
        return player.getServer().getCommands().performPrefixedCommand(
            player.createCommandSourceStack().withPermission(4).withSuppressedOutput(), command);
    }

    /** Clear active legacy Origins race powers once, while preserving all saved race NBT. */
    public static void disableLegacyRaceOrigins(ServerPlayer player) {
        CompoundTag tag=player.getPersistentData();
        if(tag.getBoolean(RACES_DISABLED_KEY)) return;
        boolean cleared=run(player,"origin set @s origins:origin origins:empty")>0;
        for(int phase=1;phase<=4;phase++) {
            if(run(player,"origin set @s worldsbeyond:race_evolution_"+phase+" origins:empty")<=0) cleared=false;
        }
        if(!cleared) return;
        tag.putBoolean(RACES_DISABLED_KEY,true);
        player.sendSystemMessage(Component.literal(
            "Расы Worlds Beyond временно отключены. Старые расовые данные сохранены; выбор покровителя и божественная эволюция доступны."));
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

    /** Keep Origins' shared resource aligned with the player's actual experience level. */
    public static void syncPlayerLevelResource(ServerPlayer player) {
        int currentLevel = Math.max(0, player.experienceLevel);
        CompoundTag tag = player.getPersistentData();
        int previous = tag.contains(LAST_LEVEL_KEY, CompoundTag.TAG_INT)
            ? Math.max(0, tag.getInt(LAST_LEVEL_KEY)) : 0;
        int difference = currentLevel - previous;
        if (difference == 0) return;
        int result = run(player, "resource change @s worldsbeyond:player_level_progress " + difference);
        if (result > 0) tag.putInt(LAST_LEVEL_KEY, currentLevel);
    }

    public static boolean isPatronMigrationRequired(ServerPlayer player) {
        return player.getPersistentData().getBoolean(LEGACY_PATRON_MIGRATION_KEY);
    }

    /** Explicitly open the Origins patron layer for first selection or an approved legacy migration. */
    public static boolean openPatronSelection(ServerPlayer player) {
        if(DivineProgress.hasPatron(player) && !isPatronMigrationRequired(player)) return false;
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
        if (deity==null) return false;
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
    /** Race selection is temporarily disabled; the stored legacy race record is left untouched. */
    public static boolean onRaceSelected(ServerPlayer player,String raceId) {
        player.sendSystemMessage(Component.literal("Выбор рас временно отключён."));
        return false;
    }

    /** Restore a pre-Origins save's existing patron without changing its Worlds Beyond patron ID. */
    public static void restoreLegacyPatronOrigin(ServerPlayer player) {
        if(!DivineProgress.hasPatron(player)) return;
        CompoundTag tag=player.getPersistentData();
        if(tag.getBoolean(LEGACY_PATRON_RESTORED_KEY)
            && !tag.getBoolean(LEGACY_PATRON_MIGRATION_KEY)) return;
        String deityId=DivineProgress.getPatron(player);
        if(DivineCatalog.byId(deityId)==null) return;
        int result=run(player,"origin set @s worldsbeyond:patron worldsbeyond:patrons/"+deityId);
        if(result>0) {
            tag.putBoolean(LEGACY_PATRON_MIGRATION_KEY,false);
            tag.putBoolean(LEGACY_PATRON_RESTORED_KEY,true);
            tag.putBoolean(PATRON_PROMPTED_KEY,true);
        }
    }
}
