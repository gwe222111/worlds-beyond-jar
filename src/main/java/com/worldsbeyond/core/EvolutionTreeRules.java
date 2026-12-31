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

    /** An already committed evolution cannot be replaced with a sibling form. */
    public static boolean mustRestoreLockedSelection(boolean alreadyChosen, String selectedPath,
                                                      String attemptedPath) {
        return alreadyChosen && !Objects.equals(selectedPath, attemptedPath);
    }

    public static int branchAt(String path, int phase) {
        return isValidPath(path, phase) ? path.charAt(phase - 1) - '0' : 0;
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
