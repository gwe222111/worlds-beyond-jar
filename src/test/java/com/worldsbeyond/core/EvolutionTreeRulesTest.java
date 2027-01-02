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
    void eachSelectedParentHasExactlyThreeUniqueChildren() {
        for(int phase=1;phase<=4;phase++) {
            int parentCount=phase==1?1:EvolutionTreeRules.formsInPhase(phase-1);
            Set<String> parents=new HashSet<>();
            for(int i=0;i<parentCount;i++) {
                String parent=phase==1?"":pathForIndex(i,phase-1);
                Set<String> children=new HashSet<>();
                for(int branch=1;branch<=3;branch++) {
                    String child=parent+branch;
                    assertTrue(EvolutionTreeRules.extendsPrevious(parent,child,phase));
                    children.add(child);
                }
                assertEquals(3,children.size());
                parents.add(parent);
            }
            assertEquals(parentCount,parents.size());
        }
    }

    private static String pathForIndex(int index,int length) {
        StringBuilder value=new StringBuilder();
        for(int i=0;i<length;i++) {
            value.insert(0,(char)('1'+(index%3)));
            index/=3;
        }
        return value.toString();
    }

    @Test
    void migratesLegacyBranchDigitsIntoTheExactSelectedPrefix() {
        assertEquals("1", EvolutionTreeRules.migrateLegacyPath("", "", 1, 1));
        assertEquals("13", EvolutionTreeRules.migrateLegacyPath("1", "", 3, 2));
        assertEquals("132", EvolutionTreeRules.migrateLegacyPath("13", "", 2, 3));
        assertEquals("132", EvolutionTreeRules.migrateLegacyPath("13", "21", 2, 3));
        assertEquals("132", EvolutionTreeRules.migrateLegacyPath("13", "132", 4, 3));
        assertNull(EvolutionTreeRules.migrateLegacyPath("13", "13x", 4, 3));
        assertNull(EvolutionTreeRules.migrateLegacyPath("13", "", 0, 3));
        assertNull(EvolutionTreeRules.migrateLegacyPath("1", "21", 0, 2));
    }

    @Test
    void divineEvolutionBranchesScaleSignatureAbilitySafely() {
        assertEquals(1.0F,EvolutionTreeRules.divineDamageMultiplier(0),0.0001F);
        assertEquals(1.025F,EvolutionTreeRules.divineDamageMultiplier(1),0.0001F);
        assertEquals(1.10F,EvolutionTreeRules.divineDamageMultiplier(4),0.0001F);
        assertEquals(1.10F,EvolutionTreeRules.divineDamageMultiplier(99),0.0001F);
        assertEquals(0,EvolutionTreeRules.divineDurationBonusTicks(-1));
        assertEquals(36,EvolutionTreeRules.divineDurationBonusTicks(2));
        assertEquals(72,EvolutionTreeRules.divineDurationBonusTicks(4));
        assertEquals(0.0D,EvolutionTreeRules.divineRadiusBonusBlocks(-1),0.0001D);
        assertEquals(0.30D,EvolutionTreeRules.divineRadiusBonusBlocks(2),0.0001D);
        assertEquals(0.60D,EvolutionTreeRules.divineRadiusBonusBlocks(4),0.0001D);
    }

    @Test
    void normalizesFourPhasesIntoOneContinuousEvolutionPath() {
        assertArrayEquals(new String[]{"1","13","132",null},
            EvolutionTreeRules.normalizeEvolutionPaths(
                new boolean[]{true,true,true,false},
                new String[]{"","","",""},
                new int[]{1,3,2,0}));

        // A valid full route remains authoritative even if an old branch digit disagrees.
        assertArrayEquals(new String[]{"1","13","132","1321"},
            EvolutionTreeRules.normalizeEvolutionPaths(
                new boolean[]{true,true,true,true},
                new String[]{"1","13","132","1321"},
                new int[]{3,1,1,2}));

        // A missing phase two invalidates phases three and four.
        assertArrayEquals(new String[]{"1",null,null,null},
            EvolutionTreeRules.normalizeEvolutionPaths(
                new boolean[]{true,false,true,true},
                new String[]{"1","","132","1321"},
                new int[]{1,0,2,1}));

        // A damaged branch can be reconstructed from its valid parent and legacy digit.
        assertArrayEquals(new String[]{"1","13","132",null},
            EvolutionTreeRules.normalizeEvolutionPaths(
                new boolean[]{true,true,true,false},
                new String[]{"1","23","132",""},
                new int[]{1,3,1,0}));

        // If neither the full route nor its legacy digit is valid, descendants are discarded.
        assertArrayEquals(new String[]{"1",null,null,null},
            EvolutionTreeRules.normalizeEvolutionPaths(
                new boolean[]{true,true,true,true},
                new String[]{"1","23","132","1321"},
                new int[]{1,0,2,1}));
    }

    @Test
    void unfinishedPhasePromptCooldownIsIndependentOfPathNormalization() {
        // The pure path normalizer leaves the current unchosen phase null and
        // does not mutate any server-side cooldown state or the earlier path.
        String[] result=EvolutionTreeRules.normalizeEvolutionPaths(
            new boolean[]{true,false,false,false},
            new String[]{"1","","",""},
            new int[]{1,0,0,0});
        assertArrayEquals(new String[]{"1",null,null,null},result);
    }

    @Test
    void normalizeRejectsIncorrectPhaseArraySizes() {
        assertThrows(IllegalArgumentException.class,()->EvolutionTreeRules.normalizeEvolutionPaths(
            new boolean[]{true},new String[]{""},new int[]{1}));
    }

    @Test
    void raceTreeAllowsPatronGatedFourthBranchWithoutChangingDivineTreeRules() {
        assertFalse(EvolutionTreeRules.isValidPath("4", 1));
        assertTrue(EvolutionTreeRules.isValidRacePath("4", 1));
        assertTrue(EvolutionTreeRules.isValidRacePath("1432", 4));
        assertFalse(EvolutionTreeRules.isValidRacePath("5", 1));
        assertTrue(EvolutionTreeRules.extendsPreviousRacePath("14", "143", 3));
        assertFalse(EvolutionTreeRules.extendsPreviousRacePath("14", "133", 3));
        assertEquals(4, EvolutionTreeRules.raceBranchAt("1432", 2));
        assertEquals(0, EvolutionTreeRules.raceBranchAt("1432", 5));
        assertArrayEquals(new String[]{"4", "41", "413", "4132"},
            EvolutionTreeRules.normalizeRaceEvolutionPaths(
                new boolean[]{true, true, true, true},
                new String[]{"4", "41", "413", "4132"},
                new int[]{4, 1, 3, 2}));
        assertArrayEquals(new String[]{"4", "41", "413", "4132"},
            EvolutionTreeRules.normalizeRaceEvolutionPaths(
                new boolean[]{true, true, true, true},
                new String[]{"", "", "", ""},
                new int[]{4, 1, 3, 2}));
    }

    @Test
    void rejectsMalformedOrDisconnectedPaths() {
        assertFalse(EvolutionTreeRules.isValidPath("4",1));
        assertFalse(EvolutionTreeRules.isValidPath("11",1));
        assertFalse(EvolutionTreeRules.isValidPath("12x",3));
        assertFalse(EvolutionTreeRules.extendsPrevious("1","21",2));
        assertFalse(EvolutionTreeRules.extendsPrevious("12","132",3));
        assertTrue(EvolutionTreeRules.extendsPrevious("13","132",3));
        assertEquals(2,EvolutionTreeRules.branchAt("132",3));
        assertEquals(3,EvolutionTreeRules.branchAt("132",2));
        assertEquals(1,EvolutionTreeRules.branchAt("132",1));
        assertEquals(0,EvolutionTreeRules.branchAt("132",4));
        assertFalse(EvolutionTreeRules.mustRestoreLockedSelection(false,"1","2"));
        assertFalse(EvolutionTreeRules.mustRestoreLockedSelection(true,"132","132"));
        assertTrue(EvolutionTreeRules.mustRestoreLockedSelection(true,"132","133"));
        assertTrue(EvolutionTreeRules.mustRestoreLockedSelection(true,"132",""));
        assertEquals(0,EvolutionTreeRules.formsInPhase(5));
    }
}
