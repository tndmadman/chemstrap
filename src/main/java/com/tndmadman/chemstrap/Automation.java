package com.tndmadman.chemstrap;

import java.io.*;
import java.util.*;

final class Automation {
    enum Sensor {
        IDLE("Idle (1=yes)"), VOLUME("Receiver (L)"), DYE("Dye (g/L)"), TARGET("Order (g/L)"),
        MATCH("Order matched (1=yes)"), CASH("Site cash ($)"), GRIT("Grit (g)"), SALES("Delivered"), SPACE("Free slots");
        final String label;
        Sensor(String label){this.label=label;}
        public String toString(){return label;}
        int read(Lab l){
            Factory site=l.build.room.site;
            return switch(this){
                case IDLE -> !l.build.locked()&&!l.complete()?1:0;
                case VOLUME -> l.ready?l.volume():0;
                case DYE -> l.ready?6/l.volume():0;
                case TARGET -> l.target()==0?3:2;
                case MATCH -> l.ready&&l.extra==l.target()?1:0;
                case CASH -> l.sandbox()?Integer.MAX_VALUE:site.active.cash;
                case GRIT -> l.grit;
                case SALES -> l.sold;
                case SPACE -> site.research.capacity()-site.research.stored;
            };
        }
    }
    enum Action { HOLD, START, DILUTE, DELIVER, STORE }
    enum Op { EQ, AT_LEAST, AT_MOST;
        public String toString(){return switch(this){case EQ->"=";case AT_LEAST->"≥";case AT_MOST->"≤";};}
    }
    record Rule(Sensor sensor,Op op,int value,Action action){
        boolean matches(Lab l){
            int v=sensor.read(l);
            return switch(op){case EQ->v==value;case AT_LEAST->v>=value;case AT_MOST->v<=value;};
        }
        public String toString(){return sensor+"  "+op+"  "+value+"    →    "+action;}
    }
    static final List<Rule> CYCLE=List.of(new Rule(Sensor.IDLE,Op.EQ,1,Action.START),
        new Rule(Sensor.MATCH,Op.EQ,1,Action.DELIVER),new Rule(Sensor.VOLUME,Op.EQ,2,Action.DILUTE));
    final List<Rule> rules=new ArrayList<>(CYCLE);
    boolean enabled;
    String status="Off",lastIssue="";
    void scan(Lab l){
        if(!enabled||l.assigned||l.running||l.complete()){
            status=!enabled?"Off":l.assigned?"Assigned to research":l.complete()?"Campaign complete":"Filtering";
            lastIssue="";return;
        }
        Factory.Room room=l.build.room;
        Factory site=room.site;
        String issue="";
        status="Waiting for a match";
        for(Rule rule:rules)if(rule.matches(l)){
            status=rule.action.toString();
            l.cash=site.active.cash;
            switch(rule.action){
                case HOLD -> status="Held by rule";
                case START -> {
                    if(l.ready)issue="Warning: receiver occupied";
                    else if(!l.connected())issue="Fault: incomplete line";
                    else if(!l.start())issue="Warning: insufficient cash";
                }
                case DILUTE -> {
                    if(!l.ready||l.target()!=1||!l.dilute())issue="Warning: dilution requires a 2 L batch and 2 g/L order";
                }
                case DELIVER -> {
                    if(!l.ship())issue="Warning: batch does not match order";
                }
                case STORE -> {
                    if(!site.research.store(l))issue="Warning: need 2 L batch and free storage";
                }
            }
            site.active.cash=l.cash;
            break;
        }
        if(!issue.isEmpty()){
            status=issue;
            if(!issue.equals(lastIssue))site.research.log(issue+"   •   F"+room.floor+" R"+room.number+" Line "+(room.lines.indexOf(l)+1));
        }
        lastIssue=issue;
    }
    void write(DataOutputStream out)throws IOException{
        out.writeBoolean(enabled);out.writeInt(rules.size());
        for(Rule rule:rules){
            out.writeUTF(rule.sensor.name());out.writeUTF(rule.op.name());out.writeInt(rule.value);out.writeUTF(rule.action.name());
        }
    }
    void read(DataInputStream in)throws IOException{
        enabled=in.readBoolean();rules.clear();int n=in.readInt();
        if(n<0||n>64)throw new IOException("Invalid rule count");
        try{
            for(int i=0;i<n;i++){
                Rule rule=new Rule(Sensor.valueOf(in.readUTF()),Op.valueOf(in.readUTF()),in.readInt(),Action.valueOf(in.readUTF()));
                if(rule.value<0)throw new IOException("Invalid threshold");
                rules.add(rule);
            }
        }catch(IllegalArgumentException ex){throw new IOException("Invalid automation rule",ex);}
        status=enabled?"Awaiting scan":"Off";
    }
}
