package com.worldsbeyond.core;

import org.junit.jupiter.api.Test;
import java.util.HashSet;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;

class EvolutionTreeRulesTest {
    @Test
    void eachPhaseHasTheExpectedNumberOfForms() {
        assertEquals(3, EvolutionTreeRules.formsInPhase(1));
        assertEquals(9, EvolutionTreeRules.formsInPhase(2));
        assertEquals(27, EvolutionTreeRules.formsInPhase(3));
        assertEquals(81, EvolutionTreeRules.formsInPhase(4));
        assertEquals(120, EvolutionTreeRules.formsAcrossAllPhases());
        assertEquals(81, EvolutionTreeRules.completedPaths());
    }

    @Test
    void allEightyOneCompletedPathsAreUniqueAndBranchThreeTimes() {
        Set<String> paths = new HashSet<>();
        for (int a=1; a<=3; a++) for (int b=1; b<=3; b++)
            for (int c=1; c<=3; c++) for (int d=1; d<=3; d++) paths.add("" + a+b+c+d);
        assertEquals(81, paths.size());
        for (String path : paths) for (int phase=1; phase<=4; phase++) {
            String prefix=path.substring(0,phase);
            assertTrue(EvolutionTreeRules.isValidPath(prefix,phase));
            if (phase>1) assertTrue(EvolutionTreeRules.extendsPrevious(path.substring(0,phase-1),prefix,phase));
        }
    }

    @Test
    void rejectsMalformedOrDisconnectedPaths() {
        assertFalse(EvolutionTreeRules.isValidPath("4",1));
        assertFalse(EvolutionTreeRules.isValidPath("11",1));
        assertFalse(EvolutionTreeRules.isValidPath("12x",3));
        assertFalse(EvolutionTreeRules.extendsPrevious("1","21",2));
        assertTrue(EvolutionTreeRules.extendsPrevious("1","13",2));
        assertEquals(0,EvolutionTreeRules.formsInPhase(5));
    }
}
