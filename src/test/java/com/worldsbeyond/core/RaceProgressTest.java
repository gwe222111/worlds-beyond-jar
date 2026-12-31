package com.worldsbeyond.core;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class RaceProgressTest {
 @Test void stageUnlocksAtFourFifteenFloorBoundaries(){
  assertEquals(0,RaceCatalog.stageForFloor(14));assertEquals(1,RaceCatalog.stageForFloor(15));
  assertEquals(1,RaceCatalog.stageForFloor(29));assertEquals(2,RaceCatalog.stageForFloor(30));
  assertEquals(2,RaceCatalog.stageForFloor(44));assertEquals(3,RaceCatalog.stageForFloor(45));
  assertEquals(3,RaceCatalog.stageForFloor(59));assertEquals(4,RaceCatalog.stageForFloor(60));
  assertEquals(4,RaceCatalog.stageForFloor(75));assertEquals(4,RaceCatalog.stageForFloor(90));
  assertEquals(4,RaceCatalog.stageForFloor(100));
 }
 @Test void catalogueHasFourteenRacesAndFourBranchesEach(){
  assertEquals(14,RaceCatalog.all().size());
  for(var race:RaceCatalog.all()){
   assertEquals(4,race.branches().size());
   assertEquals(3,race.branches().stream().filter(b->b.patrons().isEmpty()).count());
   assertEquals(1,race.branches().stream().filter(b->!b.patrons().isEmpty()).count());
   for(var branch:race.branches()) for(String patron:branch.patrons())
    assertNotNull(DivineCatalog.byId(patron),race.id()+"/"+branch.id()+" references unknown patron "+patron);
  }
 }
 @Test void originIdsIncludeRaceFloorAndBranch(){
  assertEquals("beastfolk_t15_kitsune_blood",RaceCatalog.evolutionOriginPath("beastfolk",1,"kitsune_blood"));
  assertEquals("dwarf_t60_forgechosen",RaceCatalog.evolutionOriginPath("dwarf",4,"forgechosen"));
 }
 @Test void fourthBranchRequiresCompatiblePatron(){
  var kitsune=RaceCatalog.byId("beastfolk").branch("kitsune_blood");
  assertTrue(kitsune.isPatronCompatible("inari"));assertFalse(kitsune.isPatronCompatible("thor"));
 }
}
