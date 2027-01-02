package com.worldsbeyond.core;

import java.util.Objects;

/** Pure validation and counting rules for four ternary evolution phases. */
public final class EvolutionTreeRules {
    public static final int PHASE_COUNT = 4;
    public static final int CHOICES_PER_NODE = 3;

    private EvolutionTreeRules() {}

    public static boolean isValidBranch(int branch) {
        return branch >= 1 && branch <= CHOICES_PER_NODE;
    }

    /** A phase-N path contains exactly N choices, each in the range 1..3. */
    public static boolean isValidPath(String path, int phase) {
        if (path == null || phase < 1 || phase > PHASE_COUNT || path.length() != phase) return false;
        for (int i = 0; i < path.length(); i++) {
            char branch = path.charAt(i);
            if (branch < '1' || branch > '3') return false;
        }
        return true;
    }

    /** Phase one starts at the race/deity root; later paths must retain the exact parent prefix. */
    public static boolean extendsPrevious(String previousPath, String path, int phase) {
        if (!isValidPath(path, phase)) return false;
        if (phase == 1) return previousPath == null || previousPath.isEmpty();
        return isValidPath(previousPath, phase - 1) && path.startsWith(previousPath);
    }

    /**
     * Preserve an existing full path, or reconstruct an older branch-only save
     * by appending its selected branch to the previously migrated prefix.
     * Returns null if neither representation is valid.
     */
    public static String migrateLegacyPath(String previousPath,String storedPath,
                                           int legacyBranch,int phase) {
        if(extendsPrevious(previousPath,storedPath,phase)) return storedPath;
        if(!isValidBranch(legacyBranch)) return null;
        String prefix=phase==1?"":previousPath;
        if(prefix==null) return null;
        String migrated=prefix+legacyBranch;
        return extendsPrevious(previousPath,migrated,phase)?migrated:null;
    }

    /**
     * Normalize all four saved phases into one continuous parent-child path.
     * Valid full paths win; older branch-only entries are rebuilt from the prior
     * accepted path. A missing or corrupt parent invalidates that phase and all
     * descendants, but never changes earlier valid phases.
     */
    public static String[] normalizeEvolutionPaths(boolean[] chosen,String[] storedPaths,
                                                    int[] legacyBranches) {
        if(chosen==null || storedPaths==null || legacyBranches==null
            || chosen.length!=PHASE_COUNT || storedPaths.length!=PHASE_COUNT
            || legacyBranches.length!=PHASE_COUNT) {
            throw new IllegalArgumentException("Evolution path state must contain exactly four phases");
        }
        String[] normalized=new String[PHASE_COUNT];
        String previous="";
        for(int index=0;index<PHASE_COUNT;index++) {
            if(!chosen[index]) break;
            int phase=index+1;
            String path=migrateLegacyPath(previous,storedPaths[index],legacyBranches[index],phase);
            if(path==null) break;
            normalized[index]=path;
            previous=path;
        }
        return normalized;
    }

    /** Race inheritance has a fourth special branch; it is gated by a compatible patron on the server. */
    public static boolean isValidRacePath(String path, int phase) {
        if (path == null || phase < 1 || phase > PHASE_COUNT || path.length() != phase) return false;
        for (int i = 0; i < path.length(); i++) {
            char branch = path.charAt(i);
            if (branch < '1' || branch > '4') return false;
        }
        return true;
    }

    public static boolean extendsPreviousRacePath(String previousPath, String path, int phase) {
        if (!isValidRacePath(path, phase)) return false;
        if (phase == 1) return previousPath == null || previousPath.isEmpty();
        return isValidRacePath(previousPath, phase - 1) && path.startsWith(previousPath);
    }

    public static String[] normalizeRaceEvolutionPaths(boolean[] chosen, String[] storedPaths,
                                                        int[] legacyBranches) {
        if (chosen == null || storedPaths == null || legacyBranches == null
            || chosen.length != PHASE_COUNT || storedPaths.length != PHASE_COUNT
            || legacyBranches.length != PHASE_COUNT) {
            throw new IllegalArgumentException("Race evolution state must contain exactly four phases");
        }
        String[] normalized = new String[PHASE_COUNT];
        String previous = "";
        for (int index = 0; index < PHASE_COUNT; index++) {
            if (!chosen[index]) break;
            int phase = index + 1;
            String path = storedPaths[index];
            if (!extendsPreviousRacePath(previous, path, phase)) {
                int branch = legacyBranches[index];
                if (branch < 1 || branch > 4) break;
                path = previous + branch;
            }
            if (!extendsPreviousRacePath(previous, path, phase)) break;
            normalized[index] = path;
            previous = path;
        }
        return normalized;
    }

    public static int raceBranchAt(String path, int phase) {
        if (phase < 1 || phase > PHASE_COUNT || !isValidRacePath(path, path == null ? 0 : path.length())
            || phase > path.length()) return 0;
        return path.charAt(phase - 1) - '0';
    }

    /** An already committed evolution cannot be replaced with a sibling form. */
    public static boolean mustRestoreLockedSelection(boolean alreadyChosen, String selectedPath,
                                                      String attemptedPath) {
        return alreadyChosen && !Objects.equals(selectedPath, attemptedPath);
    }

    private static int boundedPhaseChoices(int choices) {
        return Math.max(0,Math.min(PHASE_COUNT,choices));
    }

    /** Dominion choices amplify the signature ability's direct damage by 2.5% per phase. */
    public static float divineDamageMultiplier(int dominionChoices) {
        return 1.0F + boundedPhaseChoices(dominionChoices) * 0.025F;
    }

    /** Ward choices add 18 ticks to the signature ability duration per phase. */
    public static int divineDurationBonusTicks(int wardChoices) {
        return boundedPhaseChoices(wardChoices) * 18;
    }

    /** Grace choices expand the signature ability radius by 0.15 blocks per phase. */
    public static double divineRadiusBonusBlocks(int graceChoices) {
        return boundedPhaseChoices(graceChoices) * 0.15D;
    }

    public static int branchAt(String path, int phase) {
        if (phase < 1 || phase > PHASE_COUNT || path == null || phase > path.length()
            || !isValidPath(path, path.length())) {
            return 0;
        }
        return path.charAt(phase - 1) - '0';
    }

    public static int formsInPhase(int phase) {
        if (phase < 1 || phase > PHASE_COUNT) return 0;
        int result = 1;
        for (int i = 0; i < phase; i++) result *= CHOICES_PER_NODE;
        return result;
    }

    public static int formsAcrossAllPhases() {
        int result = 0;
        for (int phase = 1; phase <= PHASE_COUNT; phase++) result += formsInPhase(phase);
        return result;
    }

    public static int completedPaths() {
        return formsInPhase(PHASE_COUNT);
    }
}
