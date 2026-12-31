package com.worldsbeyond.core;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.ai.attributes.*;
import java.util.UUID;

public final class RaceProgress {
    private static final String ROOT="WorldsBeyondRace", RACE="RaceId", STAGE="EvolutionStage", NOTIFIED="NotifiedStage", APPLIED="AppliedSignature";
    private static final UUID HEALTH=UUID.fromString("6d3e6ee3-1d3d-4c79-8f76-51e6f0900001");
    private static final UUID ATTACK=UUID.fromString("6d3e6ee3-1d3d-4c79-8f76-51e6f0900002");
    private static final UUID ARMOR=UUID.fromString("6d3e6ee3-1d3d-4c79-8f76-51e6f0900003");
    private static final UUID SPEED=UUID.fromString("6d3e6ee3-1d3d-4c79-8f76-51e6f0900004");
    private static final UUID LUCK=UUID.fromString("6d3e6ee3-1d3d-4c79-8f76-51e6f0900005");
    public record Result(boolean success,String message) {}
    private RaceProgress(){}
    private static CompoundTag data(ServerPlayer p){
        CompoundTag root=p.getPersistentData();
        if(!root.contains(ROOT,CompoundTag.TAG_COMPOUND))root.put(ROOT,new CompoundTag());
        return root.getCompound(ROOT);
    }
    public static void invalidateModifiers(ServerPlayer p){data(p).putString(APPLIED,"");}
    public static String raceId(ServerPlayer p){return data(p).getString(RACE);}
    public static int stage(ServerPlayer p){return Math.max(0,Math.min(4,data(p).getInt(STAGE)));}

    public static void tick(ServerPlayer p){
        if(p==null||p.level().isClientSide()||!p.isAlive())return;
        syncOriginChoice(p);
        RaceCatalog.Race race=RaceCatalog.byId(raceId(p)); if(race==null)return;
        int tier=stage(p); String signature=signature(p,race,tier);
        if(!signature.equals(data(p).getString(APPLIED))){applyAttributes(p,race,tier);data(p).putString(APPLIED,signature);}
        applyEffect(p,race,tier);
        int reached=RaceCatalog.stageForFloor(FloorProgress.getHighestUnlocked(p));
        if(reached>tier&&data(p).getInt(NOTIFIED)<tier+1){
            data(p).putInt(NOTIFIED,tier+1);
            p.sendSystemMessage(Component.literal("Расовая эволюция доступна! Посмотри /worldsbeyond race choices и выбери /worldsbeyond race evolve <ветвь>."));
        }
    }
    private static int originsCommand(ServerPlayer p,String command){
        try{return p.getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(4),command);}
        catch(RuntimeException ex){WorldsBeyond.LOGGER.warn("Origins command failed: {}",ex.getMessage());return 0;}
    }
    private static void syncOriginChoice(ServerPlayer p){
        if(!raceId(p).isBlank())return;
        for(RaceCatalog.Race race:RaceCatalog.all()){
            if(originsCommand(p,"origin has origin @s origins:origin worldsbeyond:"+race.id())>0){
                data(p).putString(RACE,race.id());data(p).putInt(STAGE,0);invalidateModifiers(p);
                p.sendSystemMessage(Component.literal("Происхождение выбрано: "+race.name()+". Первая эволюция откроется на этаже 15."));
                return;
            }
        }
    }
    public static Result chooseRace(ServerPlayer p,String id){
        if(!raceId(p).isBlank())return new Result(false,"Начальная раса уже выбрана.");
        RaceCatalog.Race race=RaceCatalog.byId(id);
        if(race==null)return new Result(false,"Неизвестная раса. Список: /worldsbeyond race list");
        if(originsCommand(p,"origin set @s origins:origin worldsbeyond:"+race.id())<=0)
            return new Result(false,"Origins не подтвердил выбор. Проверь Origins Forge и выполни /reload.");
        data(p).putString(RACE,race.id());data(p).putInt(STAGE,0);invalidateModifiers(p);
        return new Result(true,"Выбрано происхождение «"+race.name()+"». Первая эволюция откроется на 15-м этаже.");
    }
    public static Result evolve(ServerPlayer p,String branchId){
        RaceCatalog.Race race=RaceCatalog.byId(raceId(p));
        if(race==null)return new Result(false,"Сначала выбери расу на экране Origins или /worldsbeyond race choose <id>.");
        int old=stage(p), reached=RaceCatalog.stageForFloor(FloorProgress.getHighestUnlocked(p));
        if(old>=4||old>=reached)return new Result(false,"Эволюция ещё не открыта. Следующий рубеж: этаж "+RaceCatalog.floorForStage(old+1)+".");
        String parentPath=old==0?"":data(p).getString("Choice"+old);
        RaceCatalog.Branch branch=RaceCatalog.options(race,parentPath).stream()
            .filter(b->b.id().equalsIgnoreCase(branchId)).findFirst().orElse(null);
        if(branch==null)return new Result(false,"Эта ветвь не открыта из текущего пути. Доступные варианты: /worldsbeyond race choices.");
        String patron=DivineProgress.getPatron(p);
        if(!branch.patrons().isEmpty()&&!branch.isPatronCompatible(patron))
            return new Result(false,"Эта особая ветвь требует совместимого покровителя. Текущий: "+(DivineProgress.hasPatron(p)?patron:"не выбран")+".");
        int next=old+1; String form=RaceCatalog.evolutionOriginPath(race.id(),next,branch.id());
        if(originsCommand(p,"origin set @s origins:origin worldsbeyond:"+form)<=0)
            return new Result(false,"Origins не смог обновить форму. Проверь сгенерированные данные после /reload.");
        data(p).putInt(STAGE,next);data(p).putString("Choice"+next,branch.id());data(p).putInt(NOTIFIED,next);
        invalidateModifiers(p);applyAttributes(p,race,next);data(p).putString(APPLIED,signature(p,race,next));
        String completion=next>=4?" Ты достиг предельной расовой формы.":" Следующий рубеж — этаж "+RaceCatalog.floorForStage(next+1)+".";
        return new Result(true,"Эволюция "+next+"/4: «"+branch.name()+"»."+completion);
    }
    private static String signature(ServerPlayer p,RaceCatalog.Race r,int stage){
        StringBuilder s=new StringBuilder(r.id()).append(':').append(stage);
        for(int i=1;i<=stage;i++)s.append(':').append(data(p).getString("Choice"+i));
        return s.toString();
    }
    private static void applyAttributes(ServerPlayer p,RaceCatalog.Race r,int stage){
        double hp=r.stats().health(),attack=r.stats().attack(),armor=r.stats().armor(),speed=r.stats().speed(),luck=r.stats().luck();
        for(int i=1;i<=stage;i++){
            RaceCatalog.Branch b=RaceCatalog.branchForPath(r,data(p).getString("Choice"+i));if(b==null)continue;
            double growth=.80D+i*.05D;
            hp+=b.stats().health()*growth;attack+=b.stats().attack()*growth;armor+=b.stats().armor()*growth;
            speed+=b.stats().speed()*growth;luck+=b.stats().luck()*growth;
        }
        set(p,Attributes.MAX_HEALTH,HEALTH,"WB race health",hp);
        set(p,Attributes.ATTACK_DAMAGE,ATTACK,"WB race attack",attack);
        set(p,Attributes.ARMOR,ARMOR,"WB race armor",armor);
        set(p,Attributes.MOVEMENT_SPEED,SPEED,"WB race speed",speed);
        set(p,Attributes.LUCK,LUCK,"WB race luck",luck);
        p.setHealth(Math.min(p.getHealth(),p.getMaxHealth()));
    }
    private static void set(ServerPlayer p,Attribute a,UUID id,String name,double value){
        AttributeInstance inst=p.getAttribute(a);if(inst==null)return;inst.removeModifier(id);
        if(Math.abs(value)>.00001D)inst.addTransientModifier(new AttributeModifier(id,name,value,AttributeModifier.Operation.ADDITION));
    }
    private static void grant(ServerPlayer p,MobEffect e,int amp){p.addEffect(new MobEffectInstance(e,140,Math.min(2,Math.max(0,amp)),true,false,true));}
    private static void applyEffect(ServerPlayer p,RaceCatalog.Race r,int stage){
        int amp=stage>=4?1:0;
        switch(r.effect()){
            case "night"->grant(p,MobEffects.NIGHT_VISION,0);
            case "fire_guard"->{if(p.isOnFire())grant(p,MobEffects.FIRE_RESISTANCE,0);}
            case "berserker"->{if(p.getHealth()<=p.getMaxHealth()*.5F)grant(p,MobEffects.DAMAGE_BOOST,amp);}
            case "beast"->grant(p,MobEffects.JUMP,amp);
            case "slow_fall"->{if(p.getDeltaMovement().y<-.08D)grant(p,MobEffects.SLOW_FALLING,0);}
            case "haste"->grant(p,MobEffects.DIG_SPEED,amp);
            case "water"->{if(p.isInWater()||p.isUnderWater()){grant(p,MobEffects.WATER_BREATHING,0);grant(p,MobEffects.DOLPHINS_GRACE,amp);}}
            case "giant"->{if(p.getHealth()<=p.getMaxHealth()*.5F)grant(p,MobEffects.DAMAGE_RESISTANCE,amp);}
            case "demon"->{if(p.isOnFire())grant(p,MobEffects.FIRE_RESISTANCE,0);if(p.getHealth()<=p.getMaxHealth()*.5F)grant(p,MobEffects.DAMAGE_BOOST,amp);}
            default->{}
        }
    }
    public static String listText(){return RaceCatalog.listText();}
    public static String status(ServerPlayer p){
        RaceCatalog.Race r=RaceCatalog.byId(raceId(p));if(r==null)return "Раса не выбрана. Открой экран Origins.";
        int s=stage(p),reached=RaceCatalog.stageForFloor(FloorProgress.getHighestUnlocked(p));
        return r.name()+" ("+r.id()+"). Эволюция "+s+"/4; открыто рубежей: "+reached+"/4. "+
            (s>=4?"Максимальная форма достигнута.":"Следующий этаж эволюции: "+RaceCatalog.floorForStage(s+1)+".");
    }
    public static String choices(ServerPlayer p){
        RaceCatalog.Race r=RaceCatalog.byId(raceId(p));if(r==null)return "Сначала выбери расу через Origins.";
        int next=stage(p)+1;
        if(next>RaceCatalog.stageForFloor(FloorProgress.getHighestUnlocked(p))||next>4)
            return "Пока нет доступной эволюции. "+(next>4?"Максимальная форма уже достигнута.":"Следующий рубеж: этаж "+RaceCatalog.floorForStage(next)+".");
        String parentPath=next==1?"":data(p).getString("Choice"+(next-1));
        String patron=DivineProgress.getPatron(p);java.util.List<String> values=new java.util.ArrayList<>();
        for(RaceCatalog.Branch b:RaceCatalog.options(r,parentPath)){
            if(b.patrons().isEmpty()||b.isPatronCompatible(patron))
                values.add(b.id()+" — "+b.name()+(b.patrons().isEmpty()?"":" [божественная ветвь]"));
        }
        return "Выбор на рубеже "+RaceCatalog.floorForStage(next)+": "+String.join("; ",values)+
            ". Эти варианты открывают собственные ветви на следующем рубеже. Принять: /worldsbeyond race evolve <id ветви>.";
    }
}
