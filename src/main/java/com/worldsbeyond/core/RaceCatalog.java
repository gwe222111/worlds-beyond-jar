package com.worldsbeyond.core;

import com.google.gson.*;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;

public final class RaceCatalog {
    private static final String RESOURCE="/data/worldsbeyond/races/catalog.json";
    private static final Map<String,Race> RACES=load();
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
    private RaceCatalog() {}
    private static String str(JsonObject o,String k){return o.get(k).getAsString();}
    private static double num(JsonObject o,String k){return o.has(k)?o.get(k).getAsDouble():0D;}
    private static Stats stats(JsonObject o){return new Stats(num(o,"health"),num(o,"attack"),num(o,"armor"),num(o,"speed"),num(o,"luck"));}
    private static Map<String,Race> load(){
        try(InputStream in=RaceCatalog.class.getResourceAsStream(RESOURCE)){
            if(in==null)throw new IllegalStateException("Missing "+RESOURCE);
            JsonObject root=JsonParser.parseReader(new InputStreamReader(in,StandardCharsets.UTF_8)).getAsJsonObject();
            Map<String,Race> result=new LinkedHashMap<>();
            for(JsonElement e:root.getAsJsonArray("races")){
                JsonObject o=e.getAsJsonObject(); List<Branch> branches=new ArrayList<>();
                for(JsonElement be:o.getAsJsonArray("branches")){
                    JsonObject b=be.getAsJsonObject(); List<String> patrons=new ArrayList<>();
                    for(JsonElement p:b.getAsJsonArray("patrons"))patrons.add(p.getAsString());
                    String style=str(b,"style");
                    Stats profile=switch(style){
                        case "assault" -> new Stats(0,.18,0,0,0);
                        case "warden" -> new Stats(.12,0,.15,0,0);
                        case "scout" -> new Stats(0,0,0,.007,0);
                        default -> new Stats(.08,.07,.07,.002,.025);
                    };
                    branches.add(new Branch(str(b,"id"),str(b,"name"),str(b,"description"),str(b,"icon"),
                        style,List.copyOf(patrons),profile));
                }
                Race race=new Race(str(o,"id"),str(o,"name"),str(o,"description"),str(o,"icon"),
                    str(o,"effect"),stats(o.getAsJsonObject("stats")),List.copyOf(branches));
                if(result.putIfAbsent(race.id(),race)!=null)throw new IllegalStateException("Duplicate race "+race.id());
            }
            if(result.size()!=14)throw new IllegalStateException("Expected 14 races, got "+result.size());
            for(Race race:result.values()){
                if(race.branches().size()!=4 || race.branches().stream().filter(b->b.patrons().isEmpty()).count()!=3
                    || race.branches().stream().filter(b->!b.patrons().isEmpty()).count()!=1)
                    throw new IllegalStateException("Race "+race.id()+" must define three standard and one patron branch.");
            }
            return Collections.unmodifiableMap(result);
        }catch(Exception ex){throw new ExceptionInInitializerError(ex);}
    }
    public static List<Race> all(){return List.copyOf(RACES.values());}
    public static Race byId(String id){return id==null?null:RACES.get(id.trim().toLowerCase(Locale.ROOT));}
    public static int stageForFloor(int floor){return Math.max(0,Math.min(6,Math.max(0,floor)/15));}
    public static int floorForStage(int stage){return stage<=0?0:Math.min(100,stage*15);}
    public static String evolutionOriginPath(String race,int stage,String branch){return race+"_t"+floorForStage(stage)+"_"+branch;}
    public static String listText(){return RACES.values().stream().map(r->r.id()+" — "+r.name()).reduce((a,b)->a+"; "+b).orElse("");}
}
