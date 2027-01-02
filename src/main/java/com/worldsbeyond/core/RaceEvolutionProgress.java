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

    /** Race tree has three normal choices and a fourth patron-gated special branch. */
    private static boolean isValidRacePath(String path, int phase) {
        if (path == null || phase < 1 || phase > PHASE_COUNT || path.length() != phase) return false;
        for (int i = 0; i < path.length(); i++) {
            char branch = path.charAt(i);
            if (branch < '1' || branch > '4') return false;
        }
        return true;
    }

    private static boolean extendsPreviousRacePath(String previous, String path, int phase) {
        if (!isValidRacePath(path, phase)) return false;
        if (phase == 1) return previous == null || previous.isEmpty();
        return isValidRacePath(previous, phase - 1) && path.startsWith(previous);
    }

    private static int raceBranchAt(String path, int phase) {
        return isValidRacePath(path, path == null ? 0 : path.length())
            && phase >= 1 && phase <= path.length() ? path.charAt(phase - 1) - '0' : 0;
    }

    private static String[] normalizeRacePaths(boolean[] chosen, String[] paths, int[] branches) {
        if (chosen == null || paths == null || branches == null
            || chosen.length != PHASE_COUNT || paths.length != PHASE_COUNT
            || branches.length != PHASE_COUNT) {
            throw new IllegalArgumentException("Race evolution requires exactly four phases");
        }
        String[] result = new String[PHASE_COUNT];
        String previous = "";
        for (int i = 0; i < PHASE_COUNT; i++) {
            if (!chosen[i]) break;
            int phase = i + 1;
            String candidate = paths[i];
            if (!extendsPreviousRacePath(previous, candidate, phase)) {
                int branch = branches[i];
                if (branch < 1 || branch > 4) break;
                candidate = previous + branch;
            }
            if (!extendsPreviousRacePath(previous, candidate, phase)) break;
            result[i] = candidate;
            previous = candidate;
        }
        return result;
    }

    public static String getRaceId(ServerPlayer player) {
        return player == null ? "" : data(player).getString("RaceId");
    }

    /** The first race choice is permanent. A legacy patron constrains migration to compatible races. */
    public static boolean chooseRace(ServerPlayer player, String raceId) {
        if (player == null || !isKnownRace(raceId)) return false;
        CompoundTag tag = data(player);
        String current = tag.getString("RaceId");
        if (isKnownRace(current)) return current.equals(raceId);
        if (DivineProgress.hasPatron(player)
            && !RacePatronCompatibility.isCompatible(raceId,
                DivineCatalog.byId(DivineProgress.getPatron(player)))) {
            player.sendSystemMessage(Component.literal(
                "Эта раса несовместима с уже сохранённым покровителем. Выбери совместимую расу."));
            return false;
        }
        tag.putString("RaceId", raceId);
        player.serverLevel().sendParticles(ParticleTypes.TOTEM_OF_UNDYING,
            player.getX(), player.getY() + player.getBbHeight() * 0.5D, player.getZ(),
            24, 0.45D, 0.65D, 0.45D, 0.08D);
        player.sendSystemMessage(Component.literal("Выбрана раса: " + displayRaceName(raceId) + ". Этот выбор постоянный."));
        return true;
    }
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
        String[] normalized=normalizeRacePaths(chosen,storedPaths,legacyBranches);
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
        if(!isKnownRace(raceId) || !isValidRacePath(selectedPath,phase)) return;
        String noticeKey="Phase"+phase+"LastLockNoticeTick";
        long now=player.level().getGameTime(), last=tag.getLong(noticeKey);
        if(!tag.contains(noticeKey,CompoundTag.TAG_LONG)
            || (now>=last && now-last>=LOCK_NOTICE_COOLDOWN_TICKS)) {
            player.sendSystemMessage(Component.literal(
                "Эта расовая эволюция уже закреплена. Твой выбор: "+selectedPath+"."));
            tag.putLong(noticeKey,now);
        }
    }

    /** The submitted code identifies one exact node, not merely its final branch digit. */
    public static boolean markChosen(ServerPlayer player,String raceId,int phase,String path) {
        CompoundTag tag=data(player);
        if(!isKnownRace(raceId) || !raceId.equals(tag.getString("RaceId"))
            || !isValidRacePath(path,phase)) return false;
        migrateLegacyPaths(tag);
        String key="Phase"+phase+"Path";
        if(tag.getBoolean("Phase"+phase+"Chosen")) {
            String selectedPath=tag.getString(key);
            if(EvolutionTreeRules.mustRestoreLockedSelection(true,selectedPath,path)) {
                restoreLockedSelection(player,raceId,phase,selectedPath,tag);
                return false;
            }
            return true;
        }
        if(FloorProgress.get(player)<phase*15) return false;
        String previous=phase==1?"":tag.getString("Phase"+(phase-1)+"Path");
        if(phase>1 && !isChosen(tag,phase-1)) return false;
        if(!extendsPreviousRacePath(previous,path,phase)) return false;

        int branch=raceBranchAt(path,phase);
        if (branch == 4) {
            DivineCatalog.Deity patron = DivineCatalog.byId(DivineProgress.getPatron(player));
            if (!DivineProgress.hasPatron(player)
                || !RacePatronCompatibility.isCompatible(raceId, patron)) {
                player.sendSystemMessage(Component.literal(
                    "Особая ветвь доступна только с совместимым богом-покровителем."));
                return false;
            }
        }
        tag.putString(key,path);
        tag.putInt("Phase"+phase+"Branch",branch);
        tag.putBoolean("Phase"+phase+"Chosen",true);
        player.serverLevel().sendParticles(ParticleTypes.TOTEM_OF_UNDYING,
            player.getX(), player.getY()+player.getBbHeight()*0.5D, player.getZ(),
            24, 0.45D, 0.65D, 0.45D, 0.08D);
        String next=phase==PHASE_COUNT?"расовая ветвь завершена":"следующая фаза откроется на этаже "+((phase+1)*15);
        player.sendSystemMessage(Component.literal("Расовая эволюция закреплена: "+path+" ("+phase+"/4); "+next+"."));
        return true;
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
        int currentFloor=FloorProgress.get(player);
        int completed=chosenPhaseCount(tag);
        StringBuilder text=new StringBuilder("Расовая эволюция — ").append(raceName)
            .append(" (").append(completed).append("/4): ");
        for(int phase=1;phase<=PHASE_COUNT;phase++) {
            if(phase>1) text.append(" | ");
            String path=tag.getString("Phase"+phase+"Path");
            int requiredFloor=phase*15;
            text.append("Ф").append(phase).append(": ");
            if(tag.getBoolean("Phase"+phase+"Chosen")) text.append(path);
            else if(currentFloor>=requiredFloor) text.append("доступна");
            else text.append("откроется на этаже ").append(requiredFloor);
        }
        return text.toString();
    }

    public static int branchCount(ServerPlayer player,int branch) {
        if(branch < 1 || branch > 4) return 0;
        CompoundTag tag=data(player);
        migrateLegacyPaths(tag);
        int n=0;
        for(int phase=1;phase<=PHASE_COUNT;phase++) {
            String path=tag.getString("Phase"+phase+"Path");
            if(tag.getBoolean("Phase"+phase+"Chosen")
                && raceBranchAt(path,phase)==branch) n++;
        }
        return n;
    }

    /** Race phase opens first; the corresponding deity phase is opened after it is saved. */
    public static void promptIfReady(ServerPlayer player,int currentFloor) {
        CompoundTag tag=data(player);
        if(!isKnownRace(tag.getString("RaceId"))) return;
        migrateLegacyPaths(tag);
        int phaseToOpen=0;
        for(int phase=1;phase<=PHASE_COUNT;phase++) {
            if(isChosen(tag,phase)) continue;
            if(currentFloor<phase*15) return;
            if(phase>1 && !isChosen(tag,phase-1)) return;
            phaseToOpen=phase; break;
        }
        if(phaseToOpen==0) return;
        String key="Phase"+phaseToOpen+"LastPromptTick";
        long now=player.level().getGameTime(), last=tag.getLong(key);
        if(last>0L && now>=last && now-last<PROMPT_COOLDOWN_TICKS) return;
        String previousPath = phaseToOpen == 1 ? "" : tag.getString("Phase" + (phaseToOpen - 1) + "Path");
        WorldsBeyondNetwork.openRaceEvolution(player, phaseToOpen, previousPath);
        tag.putLong(key,now);
    }
}
