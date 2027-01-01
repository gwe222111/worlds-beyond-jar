package com.worldsbeyond.core;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.particles.ParticleTypes;
import java.util.Set;

/** Server-owned progression for four independent racial evolution layers. */
public final class RaceEvolutionProgress {
    private static final String DATA_KEY = "WorldsBeyondRaceEvolution";
    private static final int PHASE_COUNT = EvolutionTreeRules.PHASE_COUNT;
    private static final int PROMPT_COOLDOWN_TICKS = 200;
    private static final int LOCK_NOTICE_COOLDOWN_TICKS = 40;
    private static final Set<String> RACES = Set.of(
        "human","elf","dwarf","orc","beastfolk","dragonborn","fairy",
        "undead","construct","sea_folk","winged","giant_descendant","shadowborn","demonborn");

    private RaceEvolutionProgress() {}

    private static CompoundTag data(ServerPlayer player) {
        CompoundTag root=player.getPersistentData();
        if (!root.contains(DATA_KEY,CompoundTag.TAG_COMPOUND)) root.put(DATA_KEY,new CompoundTag());
        return root.getCompound(DATA_KEY);
    }

    public static boolean isKnownRace(String id) { return id!=null && RACES.contains(id); }
    private static boolean isChosen(CompoundTag tag, int phase) {
        return phase >= 1 && phase <= PHASE_COUNT
            && tag.getBoolean("Phase" + phase + "Chosen");
    }

    private static int chosenPhaseCount(CompoundTag tag) {
        int count = 0;
        for (int phase = 1; phase <= PHASE_COUNT; phase++) {
            if (isChosen(tag, phase)) count++;
        }
        return count;
    }

    public static boolean isChosen(ServerPlayer player,int phase) {
        if(phase<1 || phase>PHASE_COUNT) return false;
        CompoundTag tag=data(player);
        migrateLegacyPaths(tag);
        return isChosen(tag, phase);
    }

    public static int chosenPhaseCount(ServerPlayer player) {
        CompoundTag tag = data(player);
        migrateLegacyPaths(tag);
        return chosenPhaseCount(tag);
    }

    /** Rebuild full paths for saves created by early previews that stored only branch digits. */
    /** Drop a corrupted phase and all descendants; none can be valid without this parent. */
    private static void clearEvolutionFrom(CompoundTag tag,int firstPhase) {
        for(int phase=firstPhase;phase<=PHASE_COUNT;phase++) {
            tag.remove("Phase"+phase+"Chosen");
            tag.remove("Phase"+phase+"Branch");
            tag.remove("Phase"+phase+"Path");
            tag.remove("Phase"+phase+"LastPromptTick");
            tag.remove("Phase"+phase+"LastLockNoticeTick");
        }
    }

    private static void clearEvolutionFromPreservingPrompt(CompoundTag tag,int firstPhase) {
        String promptKey="Phase"+firstPhase+"LastPromptTick";
        boolean hadPrompt=tag.contains(promptKey,CompoundTag.TAG_LONG);
        long lastPrompt=tag.getLong(promptKey);
        clearEvolutionFrom(tag,firstPhase);
        if(hadPrompt) tag.putLong(promptKey,lastPrompt);
    }

    private static void migrateLegacyPaths(CompoundTag tag) {
        boolean[] chosen=new boolean[PHASE_COUNT];
        String[] storedPaths=new String[PHASE_COUNT];
        int[] legacyBranches=new int[PHASE_COUNT];
        for(int phase=1;phase<=PHASE_COUNT;phase++) {
            String prefix="Phase"+phase;
            chosen[phase-1]=tag.getBoolean(prefix+"Chosen");
            storedPaths[phase-1]=tag.getString(prefix+"Path");
            legacyBranches[phase-1]=tag.getInt(prefix+"Branch");
        }
        String[] normalized=EvolutionTreeRules.normalizeEvolutionPaths(
            chosen,storedPaths,legacyBranches);
        for(int phase=1;phase<=PHASE_COUNT;phase++) {
            String path=normalized[phase-1];
            if(path==null) {
                clearEvolutionFromPreservingPrompt(tag,phase);
                break;
            }
            if(!path.equals(storedPaths[phase-1])) {
                tag.putString("Phase"+phase+"Path",path);
            }
        }
    }

    private static void restoreLockedSelection(ServerPlayer player,String raceId,int phase,
                                               String selectedPath,CompoundTag tag) {
        if(!isKnownRace(raceId) || !EvolutionTreeRules.isValidPath(selectedPath,phase)) return;
        String layer="worldsbeyond:race_evolution_"+phase;
        String origin="worldsbeyond:race_evolution/"+raceId+"/p"+phase+"_"+selectedPath;
        player.getServer().getCommands().performPrefixedCommand(
            player.createCommandSourceStack().withPermission(4).withSuppressedOutput(),
            "origin set @s "+layer+" "+origin);
        String noticeKey="Phase"+phase+"LastLockNoticeTick";
        long now=player.level().getGameTime(), last=tag.getLong(noticeKey);
        if(!tag.contains(noticeKey,CompoundTag.TAG_LONG)
            || (now>=last && now-last>=LOCK_NOTICE_COOLDOWN_TICKS)) {
            player.sendSystemMessage(Component.literal(
                "Эта расовая эволюция уже закреплена. Возвращена выбранная форма: "+selectedPath+"."));
            tag.putLong(noticeKey,now);
        }
    }

    /** The submitted code identifies one exact node, not merely its final branch digit. */
    /** Racial evolution is temporarily disabled; saved phase paths are retained unchanged. */
    public static boolean markChosen(ServerPlayer player,String raceId,int phase,String path) {
        return false;
    }

    /** Localized race label for player-facing status output. */
    private static String displayRaceName(String raceId) {
        return switch(raceId) {
            case "human" -> "Человек";
            case "elf" -> "Эльф";
            case "dwarf" -> "Дварф";
            case "orc" -> "Орк";
            case "beastfolk" -> "Зверолюд";
            case "dragonborn" -> "Драконорождённый";
            case "fairy" -> "Фея";
            case "undead" -> "Нежить";
            case "construct" -> "Конструкт";
            case "sea_folk" -> "Морской народ";
            case "winged" -> "Крылатый";
            case "giant_descendant" -> "Потомок великанов";
            case "shadowborn" -> "Рождённый тенью";
            case "demonborn" -> "Демонорождённый";
            default -> "не выбрана";
        };
    }

    /** Player-facing summary of the saved race and its four selected path codes. */
    public static String describe(ServerPlayer player) {
        CompoundTag tag=data(player);
        migrateLegacyPaths(tag);
        String raceId=tag.getString("RaceId");
        String raceName=displayRaceName(raceId);
        int currentLevel=player.experienceLevel;
        int completed=chosenPhaseCount(tag);
        StringBuilder text=new StringBuilder("Сохранённые данные расы (система временно отключена) — ").append(raceName)
            .append(" (").append(completed).append("/4): ");
        for(int phase=1;phase<=PHASE_COUNT;phase++) {
            if(phase>1) text.append(" | ");
            String path=tag.getString("Phase"+phase+"Path");
            int requiredLevel=phase*40;
            text.append("Ф").append(phase).append(": ");
            if(tag.getBoolean("Phase"+phase+"Chosen")) text.append(path);
            else if(currentLevel>=requiredLevel) text.append("доступна");
            else text.append("откроется на уровне ").append(requiredLevel);
        }
        return text.toString();
    }

    public static int branchCount(ServerPlayer player,int branch) {
        if(!EvolutionTreeRules.isValidBranch(branch)) return 0;
        CompoundTag tag=data(player);
        migrateLegacyPaths(tag);
        int n=0;
        for(int phase=1;phase<=PHASE_COUNT;phase++) {
            String path=tag.getString("Phase"+phase+"Path");
            if(tag.getBoolean("Phase"+phase+"Chosen")
                && EvolutionTreeRules.branchAt(path,phase)==branch) n++;
        }
        return n;
    }

    /** Race phase opens first; the corresponding deity phase is opened after it is saved. */
    /** No racial evolution screen is opened while the race system is disabled. */
    public static void promptIfReady(ServerPlayer player,int currentLevel) {
        // Intentionally empty; legacy NBT is preserved for future reactivation.
    }
}
