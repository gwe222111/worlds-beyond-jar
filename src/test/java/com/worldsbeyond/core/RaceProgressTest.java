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
 @Test void everyRaceStartsWithThreeNormalAndOnePatronBranch(){
  assertEquals(14,RaceCatalog.all().size());
  for(var race:RaceCatalog.all()){
   var roots=RaceCatalog.options(race,"");
   assertEquals(4,roots.size());
   assertEquals(3,roots.stream().filter(b->b.patrons().isEmpty()).count());
   assertEquals(1,roots.stream().filter(b->!b.patrons().isEmpty()).count());
   for(var branch:roots) for(String patron:branch.patrons())
    assertNotNull(DivineCatalog.byId(patron),race.id()+"/"+branch.id()+" references unknown patron "+patron);
  }
 }
 @Test void eachChosenNodeOpensThreeFreshBranchesAndOnePatronBranch(){
  for(var race:RaceCatalog.all()){
   for(var root:RaceCatalog.options(race,"")){
    var children=RaceCatalog.options(race,root.id());
    assertEquals(4,children.size(),race.id()+"/"+root.id());
    assertEquals(3,children.stream().filter(b->b.patrons().isEmpty()).count());
    assertEquals(1,children.stream().filter(b->!b.patrons().isEmpty()).count());
    assertTrue(children.stream().allMatch(b->b.id().startsWith(root.id()+"-")));
   }
  }
 }
 @Test void eachRaceHasEightyOneOrdinaryFinalPaths(){
  for(var race:RaceCatalog.all()) assertEquals(81,countNormalLeaves(race,"",1),race.id());
 }
 private int countNormalLeaves(RaceCatalog.Race race,String parent,int nextStage){
  long normal=RaceCatalog.options(race,parent).stream().filter(b->b.patrons().isEmpty()).count();
  if(nextStage==4)return (int)normal;
  int total=0;
  for(var branch:RaceCatalog.options(race,parent))if(branch.patrons().isEmpty())
   total+=countNormalLeaves(race,branch.id(),nextStage+1);
  return total;
 }
 @Test void originIdsContainTheFullEvolutionPath(){
  assertEquals("beastfolk_t15_kitsune_blood",RaceCatalog.evolutionOriginPath("beastfolk",1,"kitsune_blood"));
  assertEquals("dwarf_t60_forgechosen-assault-warden-scout",
      RaceCatalog.evolutionOriginPath("dwarf",4,"forgechosen-assault-warden-scout"));
 }
 @Test void fourthBranchRequiresCompatiblePatron(){
  var kitsune=RaceCatalog.byId("beastfolk").branch("kitsune_blood");
  assertTrue(kitsune.isPatronCompatible("inari"));assertFalse(kitsune.isPatronCompatible("thor"));
 }
}
