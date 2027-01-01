package com.worldsbeyond.core;

import com.google.gson.*;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;

public final class RaceCatalog {
    private static final String RESOURCE="/data/worldsbeyond/races/catalog.json";
    private static final Map<String,Race> RACES=load();
    private static final List<Archetype> ARCHETYPES=List.of(
        new Archetype("assault","Натиск","Усиление наступления и прямого давления.","minecraft:iron_sword","assault"),
        new Archetype("warden","Страж","Развитие стойкости и защитных способностей.","minecraft:shield","warden"),
        new Archetype("scout","Следопыт","Развитие скорости, ловкости и исследования.","minecraft:feather","scout")
    );
    private static final Map<Integer,List<String>> STAGE_TITLES=Map.of(
        2,List.of("Закалённый разрушитель","Непоколебимый страж","Быстрый следопыт"),
        3,List.of("Мастер натиска","Хранитель бастиона","Теневой странник"),
        4,List.of("Легендарный чемпион","Несокрушимый оплот","Призрачный первопроходец")
    );
    public record Stats(double health,double attack,double armor,double speed,double luck) {}
    public record Branch(String id,String name,String description,String icon,String style,List<String> patrons,Stats stats) {
        public boolean isPatronCompatible(String patron) {
            return patron!=null && patrons.contains(patron.toLowerCase(Locale.ROOT));
        }
    }
    public record Race(String id,String name,String description,String icon,String effect,Stats stats,List<Branch> branches) {
        public Branch branch(String id) {
            if(id==null)return null;
            return branches.stream().filter(b->b.id().equalsIgnoreCase(id)).findFirst().orElse(null);
        }
    }
    private record Archetype(String id,String name,String description,String icon,String style) {}
    private RaceCatalog() {}
    private static String str(JsonObject o,String k){return o.get(k).getAsString();}
    private static double num(JsonObject o,String k){return o.has(k)?o.get(k).getAsDouble():0D;}
    private static Stats stats(JsonObject o){return new Stats(num(o,"health"),num(o,"attack"),num(o,"armor"),num(o,"speed"),num(o,"luck"));}
    private static Stats profile(String style){
        return switch(style){
            case "assault" -> new Stats(0,.18,0,0,0);
            case "warden" -> new Stats(.12,0,.15,0,0);
            case "scout" -> new Stats(0,0,0,.007,0);
            default -> new Stats(.08,.07,.07,.002,.025);
        };
    }
    private static Map<String,Race> load(){
        try(InputStream in=RaceCatalog.class.getResourceAsStream(RESOURCE)){
            if(in==null)throw new IllegalStateException("Missing "+RESOURCE);
            JsonObject root=JsonParser.parseReader(new InputStreamReader(in,StandardCharsets.UTF_8)).getAsJsonObject();
            if(root.get("max_evolution_stage").getAsInt()!=4)throw new IllegalStateException("Race tree must have exactly four evolution levels.");
            Map<String,Race> result=new LinkedHashMap<>();
            for(JsonElement e:root.getAsJsonArray("races")){
                JsonObject o=e.getAsJsonObject(); List<Branch> branches=new ArrayList<>();
                for(JsonElement be:o.getAsJsonArray("branches")){
                    JsonObject b=be.getAsJsonObject(); List<String> patrons=new ArrayList<>();
                    for(JsonElement p:b.getAsJsonArray("patrons"))patrons.add(p.getAsString());
                    String style=str(b,"style");
                    branches.add(new Branch(str(b,"id"),str(b,"name"),str(b,"description"),str(b,"icon"),
                        style,List.copyOf(patrons),profile(style)));
                }
                Race race=new Race(str(o,"id"),str(o,"name"),str(o,"description"),str(o,"icon"),
                    str(o,"effect"),stats(o.getAsJsonObject("stats")),List.copyOf(branches));
                if(result.putIfAbsent(race.id(),race)!=null)throw new IllegalStateException("Duplicate race "+race.id());
            }
            if(result.size()!=14)throw new IllegalStateException("Expected 14 races, got "+result.size());
            for(Race race:result.values()){
                if(race.branches().size()!=4 || race.branches().stream().filter(b->b.patrons().isEmpty()).count()!=3
                    || race.branches().stream().filter(b->!b.patrons().isEmpty()).count()!=1)
                    throw new IllegalStateException("Race "+race.id()+" must define three standard and one patron root branch.");
            }
            return Collections.unmodifiableMap(result);
        }catch(Exception ex){throw new ExceptionInInitializerError(ex);}
    }
    public static List<Race> all(){return List.copyOf(RACES.values());}
    public static Race byId(String id){return id==null?null:RACES.get(id.trim().toLowerCase(Locale.ROOT));}
    public static int stageForFloor(int floor){return Math.max(0,Math.min(4,Math.max(0,floor)/15));}
    public static int floorForStage(int stage){return stage<=0?0:Math.min(60,stage*15);}
    public static int stageOfPath(String path){return path==null||path.isBlank()?0:1+(int)path.chars().filter(ch->ch=='-').count();}
    public static String evolutionOriginPath(String race,int stage,String branchPath){return race+"_t"+floorForStage(stage)+"_"+branchPath;}
    public static List<Branch> options(Race race,String parentPath){
        if(race==null)return List.of();
        if(parentPath==null||parentPath.isBlank())return race.branches();
        Branch parent=branchForPath(race,parentPath);
        int nextStage=stageOfPath(parentPath)+1;
        if(parent==null||nextStage>4)return List.of();
        List<Branch> result=new ArrayList<>(4);
        List<String> titles=STAGE_TITLES.getOrDefault(nextStage,List.of("Натиск","Страж","Следопыт"));
        for(int i=0;i<ARCHETYPES.size();i++){
            Archetype a=ARCHETYPES.get(i);
            String name=parent.name()+" — "+titles.get(i);
            result.add(new Branch(parentPath+"-"+a.id(),name,
                parent.description()+" "+a.description(),a.icon(),a.style(),List.of(),profile(a.style())));
        }
        Branch divine=race.branches().stream().filter(b->!b.patrons().isEmpty()).findFirst().orElse(null);
        if(divine!=null){
            result.add(new Branch(parentPath+"-divine",parent.name()+" — "+divine.name(),
                parent.description()+" "+divine.description(),divine.icon(),divine.style(),
                divine.patrons(),profile(divine.style())));
        }
        return List.copyOf(result);
    }
    public static Branch branchForPath(Race race,String path){
        if(race==null||path==null||path.isBlank())return null;
        int split=path.lastIndexOf('-');
        if(split<0)return race.branch(path);
        String parent=path.substring(0,split);
        return options(race,parent).stream()
            .filter(b->b.id().equalsIgnoreCase(path)).findFirst().orElse(null);
    }
    public static String listText(){return RACES.values().stream().map(r->r.id()+" — "+r.name()).reduce((a,b)->a+"; "+b).orElse("");}
}
