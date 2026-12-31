package com.worldsbeyond.core;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Set;

/** Server-owned progression for four independent racial evolution layers. */
public final class RaceEvolutionProgress {
    private static final String DATA_KEY = "WorldsBeyondRaceEvolution";
    private static final int PHASE_COUNT = EvolutionTreeRules.PHASE_COUNT;
    private static final int PROMPT_COOLDOWN_TICKS = 200;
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
    public static boolean isChosen(ServerPlayer player,int phase) {
        return phase>=1 && phase<=PHASE_COUNT && data(player).getBoolean("Phase"+phase+"Chosen");
    }
    public static int chosenPhaseCount(ServerPlayer player) {
        int n=0; for(int p=1;p<=PHASE_COUNT;p++) if(isChosen(player,p)) n++; return n;
    }

    /** Called only by the Origins callback power belonging to the selected race form. */
    public static boolean markChosen(ServerPlayer player,String raceId,int phase,int branch) {
        CompoundTag tag=data(player);
        if (!isKnownRace(raceId) || !raceId.equals(tag.getString("RaceId"))
            || !EvolutionTreeRules.isValidBranch(branch) || !DivineProgress.hasPatron(player)) return false;
        if (phase<1 || phase>PHASE_COUNT || FloorProgress.get(player)<phase*15) return false;
        if (phase>1 && !isChosen(player,phase-1)) return false;
        String key="Phase"+phase+"Branch";
        if (tag.getBoolean("Phase"+phase+"Chosen")) return tag.getInt(key)==branch;
        tag.putInt(key,branch);
        tag.putBoolean("Phase"+phase+"Chosen",true);
        String next=phase==PHASE_COUNT?"расовая ветвь завершена":"следующая фаза откроется на этаже "+((phase+1)*15);
        player.sendSystemMessage(Component.literal("Расовая эволюция закреплена: "+phase+"/4, вариант "+branch+"/3; "+next+"."));
        return true;
    }

    public static int branchCount(ServerPlayer player,int branch) {
        if(!EvolutionTreeRules.isValidBranch(branch)) return 0;
        CompoundTag tag=data(player); int n=0;
        for(int p=1;p<=PHASE_COUNT;p++)
            if(tag.getBoolean("Phase"+p+"Chosen") && tag.getInt("Phase"+p+"Branch")==branch) n++;
        return n;
    }

    /** Race phase opens first; the corresponding deity phase is opened after it is saved. */
    public static void promptIfReady(ServerPlayer player,int currentFloor) {
        CompoundTag tag=data(player);
        if(!isKnownRace(tag.getString("RaceId")) || !DivineProgress.hasPatron(player)) return;
        int phaseToOpen=0;
        for(int phase=1;phase<=PHASE_COUNT;phase++) {
            if(isChosen(player,phase)) continue;
            if(currentFloor<phase*15) return;
            if(phase>1 && !isChosen(player,phase-1)) return;
            phaseToOpen=phase; break;
        }
        if(phaseToOpen==0) return;
        String key="Phase"+phaseToOpen+"LastPromptTick";
        long now=player.level().getGameTime(), last=tag.getLong(key);
        if(last>0L && now>=last && now-last<PROMPT_COOLDOWN_TICKS) return;
        int result=player.getServer().getCommands().performPrefixedCommand(
            player.createCommandSourceStack().withPermission(4).withSuppressedOutput(),
            "origin gui @s worldsbeyond:race_evolution_"+phaseToOpen);
        tag.putLong(key,now);
        if(result<=0) player.sendSystemMessage(Component.literal("Не удалось открыть расовую эволюцию; повторная попытка будет позже."));
    }
}
