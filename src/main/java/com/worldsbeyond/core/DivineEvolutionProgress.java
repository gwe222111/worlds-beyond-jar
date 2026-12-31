package com.worldsbeyond.core;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** Server-owned progression for the four native Origins divine evolution layers. */
public final class DivineEvolutionProgress {
    private static final String DATA_KEY = "WorldsBeyondDivineEvolution";
    private static final int PHASE_COUNT = 4;
    private static final int PROMPT_COOLDOWN_TICKS = 200;

    private DivineEvolutionProgress() {}

    private static CompoundTag data(ServerPlayer player) {
        CompoundTag root = player.getPersistentData();
        if (!root.contains(DATA_KEY, CompoundTag.TAG_COMPOUND)) root.put(DATA_KEY, new CompoundTag());
        return root.getCompound(DATA_KEY);
    }

    public static int floorForPhase(int phase) {
        return phase >= 1 && phase <= PHASE_COUNT ? phase * 15 : 0;
    }

    public static boolean isChosen(ServerPlayer player, int phase) {
        return phase >= 1 && phase <= PHASE_COUNT
            && data(player).getBoolean("Phase" + phase + "Chosen");
    }

    public static int chosenPhaseCount(ServerPlayer player) {
        int count = 0;
        for (int phase = 1; phase <= PHASE_COUNT; phase++) if (isChosen(player, phase)) count++;
        return count;
    }

    /** Called only by the Origins callback power attached to a chosen phase form. */
    public static boolean markChosen(ServerPlayer player,int phase,int branch,String deityId) {
        if(phase<1 || phase>PHASE_COUNT || !EvolutionTreeRules.isValidBranch(branch)
            || !DivineProgress.hasPatron(player) || !DivineProgress.getPatron(player).equals(deityId)) return false;
        if(FloorProgress.get(player)<floorForPhase(phase)) return false;
        // A deity form is only valid after the matching phase of the selected race tree.
        if(!RaceEvolutionProgress.isChosen(player,phase)) return false;
        if(phase>1 && !isChosen(player,phase-1)) return false;
        CompoundTag tag=data(player);
        String key="Phase"+phase+"Branch";
        if(tag.getBoolean("Phase"+phase+"Chosen")) return tag.getInt(key)==branch;
        tag.putInt(key,branch);
        tag.putBoolean("Phase"+phase+"Chosen",true);
        String next=phase==PHASE_COUNT?"финальная фаза пройдена":"следующая фаза откроется на этаже "+floorForPhase(phase+1);
        player.sendSystemMessage(Component.literal("Божественная эволюция закреплена: фаза "+phase+"/4, вариант "+branch+"/3; "+next+"."));
        return true;
    }

    /** Number of selected phases which followed one of the three deity branches. */
    public static int branchCount(ServerPlayer player,int branch) {
        if(!EvolutionTreeRules.isValidBranch(branch)) return 0;
        CompoundTag tag=data(player); int count=0;
        for(int phase=1;phase<=PHASE_COUNT;phase++)
            if(tag.getBoolean("Phase"+phase+"Chosen") && tag.getInt("Phase"+phase+"Branch")==branch) count++;
        return count;
    }

    /** Opens the next eligible Origins layer, with a cooldown when the player closes the screen. */
    public static void promptIfReady(ServerPlayer player, int currentFloor) {
        if (!DivineProgress.hasPatron(player)) return;
        int phaseToOpen = 0;
        for (int phase = 1; phase <= PHASE_COUNT; phase++) {
            if (isChosen(player, phase)) continue;
            if (currentFloor < floorForPhase(phase)) return;
            if (phase > 1 && !isChosen(player, phase - 1)) return;
            phaseToOpen = phase;
            break;
        }
        if (phaseToOpen == 0 || !RaceEvolutionProgress.isChosen(player, phaseToOpen)) return;
        CompoundTag tag = data(player);
        String key = "Phase" + phaseToOpen + "LastPromptTick";
        long now = player.level().getGameTime();
        long last = tag.getLong(key);
        if (last > 0L && now >= last && now - last < PROMPT_COOLDOWN_TICKS) return;
        String command = "origin gui @s worldsbeyond:divine_evolution_" + phaseToOpen;
        int result = player.getServer().getCommands().performPrefixedCommand(
            player.createCommandSourceStack().withPermission(4).withSuppressedOutput(), command);
        tag.putLong(key, now);
        if (result <= 0) player.sendSystemMessage(Component.literal(
            "Не удалось открыть выбор божественной эволюции; повторная попытка будет позже."));
    }
}
