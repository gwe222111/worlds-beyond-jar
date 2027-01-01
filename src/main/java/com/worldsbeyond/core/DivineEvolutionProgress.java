package com.worldsbeyond.core;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.particles.ParticleTypes;

/** Server-owned progression for the four native Origins divine evolution layers. */
public final class DivineEvolutionProgress {
    private static final String DATA_KEY = "WorldsBeyondDivineEvolution";
    private static final String DEITY_KEY = "DeityId";
    private static final int PHASE_COUNT = EvolutionTreeRules.PHASE_COUNT;
    private static final int PROMPT_COOLDOWN_TICKS = 200;
    private static final int LOCK_NOTICE_COOLDOWN_TICKS = 40;

    private DivineEvolutionProgress() {}

    private static void clearEvolutionChoices(CompoundTag tag) {
        for(int phase=1;phase<=PHASE_COUNT;phase++) {
            tag.remove("Phase"+phase+"Chosen");
            tag.remove("Phase"+phase+"Branch");
            tag.remove("Phase"+phase+"Path");
            tag.remove("Phase"+phase+"LastPromptTick");
            tag.remove("Phase"+phase+"LastLockNoticeTick");
        }
    }

    /** Clear stale Origins choices as well as saved paths when a patron's tree is replaced. */
    private static void clearOriginsSelections(ServerPlayer player) {
        if(player.getServer()==null) return;
        for(int phase=1;phase<=PHASE_COUNT;phase++) {
            player.getServer().getCommands().performPrefixedCommand(
                player.createCommandSourceStack().withPermission(4).withSuppressedOutput(),
                "origin set @s worldsbeyond:divine_evolution_"+phase+" origins:empty");
        }
    }

    private static CompoundTag data(ServerPlayer player) {
        CompoundTag root = player.getPersistentData();
        if (!root.contains(DATA_KEY, CompoundTag.TAG_COMPOUND)) root.put(DATA_KEY, new CompoundTag());
        CompoundTag tag=root.getCompound(DATA_KEY);
        String currentPatron=DivineProgress.hasPatron(player)?DivineProgress.getPatron(player):"";
        if(!tag.contains(DEITY_KEY)) {
            // Older saves did not record the patron beside this tree; associate their data once.
            tag.putString(DEITY_KEY,currentPatron);
        } else if(!currentPatron.isEmpty() && !currentPatron.equals(tag.getString(DEITY_KEY))) {
            // A new patron gets a new divine tree; race evolution and Divine Path are untouched.
            clearOriginsSelections(player);
            clearEvolutionChoices(tag);
            tag.putString(DEITY_KEY,currentPatron);
        }
        return tag;
    }

    /** Reset only the deity-specific tree when a legacy patron is replaced during save migration. */
    public static void resetForPatronMigration(ServerPlayer player,String newDeityId) {
        if(DivineCatalog.byId(newDeityId)==null) return;
        CompoundTag root=player.getPersistentData();
        if(!root.contains(DATA_KEY,CompoundTag.TAG_COMPOUND)) root.put(DATA_KEY,new CompoundTag());
        CompoundTag tag=root.getCompound(DATA_KEY);
        clearOriginsSelections(player);
        clearEvolutionChoices(tag);
        tag.putString(DEITY_KEY,newDeityId);
    }

    public static int floorForPhase(int phase) {
        return phase >= 1 && phase <= PHASE_COUNT ? phase * 15 : 0;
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

    public static boolean isChosen(ServerPlayer player, int phase) {
        if (phase < 1 || phase > PHASE_COUNT) return false;
        CompoundTag tag = data(player);
        migrateLegacyPaths(tag);
        return isChosen(tag, phase);
    }

    public static int chosenPhaseCount(ServerPlayer player) {
        CompoundTag tag = data(player);
        migrateLegacyPaths(tag);
        return chosenPhaseCount(tag);
    }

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

    private static void restoreLockedSelection(ServerPlayer player,String deityId,int phase,
                                               String selectedPath,CompoundTag tag) {
        if(DivineCatalog.byId(deityId)==null || !EvolutionTreeRules.isValidPath(selectedPath,phase)) return;
        String layer="worldsbeyond:divine_evolution_"+phase;
        String origin="worldsbeyond:divine/"+deityId+"/p"+phase+"_"+selectedPath;
        player.getServer().getCommands().performPrefixedCommand(
            player.createCommandSourceStack().withPermission(4).withSuppressedOutput(),
            "origin set @s "+layer+" "+origin);
        String noticeKey="Phase"+phase+"LastLockNoticeTick";
        long now=player.level().getGameTime(), last=tag.getLong(noticeKey);
        if(!tag.contains(noticeKey,CompoundTag.TAG_LONG)
            || (now>=last && now-last>=LOCK_NOTICE_COOLDOWN_TICKS)) {
            player.sendSystemMessage(Component.literal(
                "Эта божественная эволюция уже закреплена. Возвращена выбранная форма: "+selectedPath+"."));
            tag.putLong(noticeKey,now);
        }
    }

    /** The submitted code must descend from the exact previous form of this patron. */
    public static boolean markChosen(ServerPlayer player,int phase,String path,String deityId) {
        if(!DivineProgress.hasPatron(player) || !DivineProgress.getPatron(player).equals(deityId)
            || !EvolutionTreeRules.isValidPath(path,phase)) return false;
        CompoundTag tag=data(player);
        migrateLegacyPaths(tag);
        String key="Phase"+phase+"Path";
        if(tag.getBoolean("Phase"+phase+"Chosen")) {
            String selectedPath=tag.getString(key);
            if(EvolutionTreeRules.mustRestoreLockedSelection(true,selectedPath,path)) {
                restoreLockedSelection(player,deityId,phase,selectedPath,tag);
                return false;
            }
            return true;
        }
        if(FloorProgress.get(player)<floorForPhase(phase)
            || !RaceEvolutionProgress.isChosen(player,phase)) return false;
        String previous=phase==1?"":tag.getString("Phase"+(phase-1)+"Path");
        if(phase>1 && !isChosen(tag,phase-1)) return false;
        if(!EvolutionTreeRules.extendsPrevious(previous,path,phase)) return false;

        int branch=EvolutionTreeRules.branchAt(path,phase);
        tag.putString(key,path);
        tag.putInt("Phase"+phase+"Branch",branch);
        tag.putBoolean("Phase"+phase+"Chosen",true);
        player.serverLevel().sendParticles(ParticleTypes.END_ROD,
            player.getX(), player.getY()+player.getBbHeight()*0.5D, player.getZ(),
            20, 0.35D, 0.55D, 0.35D, 0.025D);
        String next=phase==PHASE_COUNT?"финальная фаза пройдена":"следующая фаза откроется на этаже "+floorForPhase(phase+1);
        player.sendSystemMessage(Component.literal("Божественная эволюция закреплена: "+path+" ("+phase+"/4); "+next+"."));
        return true;
    }

    /** Player-facing summary of the selected patron's independent evolution tree. */
    public static String describe(ServerPlayer player) {
        CompoundTag tag=data(player);
        migrateLegacyPaths(tag);
        String deityId=DivineProgress.hasPatron(player)?DivineProgress.getPatron(player):"";
        DivineCatalog.Deity deity=DivineCatalog.byId(deityId);
        String deityName=deity==null?"не выбран":deity.name();
        int currentFloor=FloorProgress.get(player);
        int completed=chosenPhaseCount(tag);
        StringBuilder text=new StringBuilder("Божественная эволюция — ").append(deityName)
            .append(" (").append(completed).append("/4): ");
        for(int phase=1;phase<=PHASE_COUNT;phase++) {
            if(phase>1) text.append(" | ");
            String path=tag.getString("Phase"+phase+"Path");
            int requiredFloor=floorForPhase(phase);
            text.append("Ф").append(phase).append(": ");
            if(tag.getBoolean("Phase"+phase+"Chosen")) text.append(path);
            else if(currentFloor>=requiredFloor) text.append("доступна после расовой фазы");
            else text.append("откроется на этаже ").append(requiredFloor);
        }
        return text.toString();
    }

    public static int branchCount(ServerPlayer player,int branch) {
        if(!EvolutionTreeRules.isValidBranch(branch)) return 0;
        CompoundTag tag=data(player);
        migrateLegacyPaths(tag);
        int count=0;
        for(int phase=1;phase<=PHASE_COUNT;phase++) {
            String path=tag.getString("Phase"+phase+"Path");
            if(tag.getBoolean("Phase"+phase+"Chosen")
                && EvolutionTreeRules.branchAt(path,phase)==branch) count++;
        }
        return count;
    }

    /** Opens the next eligible Origins layer, with a cooldown when the player closes the screen. */
    public static void promptIfReady(ServerPlayer player, int currentFloor) {
        if (!DivineProgress.hasPatron(player)) return;
        CompoundTag tag = data(player);
        migrateLegacyPaths(tag);
        int phaseToOpen = 0;
        for (int phase = 1; phase <= PHASE_COUNT; phase++) {
            if (isChosen(tag, phase)) continue;
            if (currentFloor < floorForPhase(phase)) return;
            if (phase > 1 && !isChosen(tag, phase - 1)) return;
            phaseToOpen = phase;
            break;
        }
        if (phaseToOpen == 0 || !RaceEvolutionProgress.isChosen(player, phaseToOpen)) return;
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
