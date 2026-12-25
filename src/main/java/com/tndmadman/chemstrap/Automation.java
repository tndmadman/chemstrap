package com.tndmadman.chemstrap;

import java.io.*;
import java.util.*;

final class Automation {
    enum Sensor {
        IDLE("Idle (1=yes)"), VOLUME("Receiver (L)"), DYE("Dye (g/L)"), TARGET("Order (g/L)"),
        MATCH("Order matched (1=yes)"), CASH("Site cash ($)"), GRIT("Grit (g)"), SALES("Delivered"), SPACE("Free slots"),
        TEMP("Temperature °C *"), PRESSURE("Gauge kPa *"), PH("pH ×10 *"), CONDUCT("Conductivity µS/cm *"),
        LEVEL("Receiver level %"), FLOW("Flow mL/s"), PURITY("Dye purity % *"), GAS("Gas test"), LEAK("Leak test"),
        WEAR("Wear % *"), VIBRATION("Vibration µm *"), ENERGY("Energy Wh *"), WATER("Water L");
        final String label;
        Sensor(String label){this.label=label;}
        public String toString(){return label;}
        int read(Lab l){
            Factory site=l.build.room.site;
            int wear=Math.min(100,l.grit/5);
            boolean liquid=l.ready||l.running;
            return switch(this){
                case IDLE -> !l.build.locked()&&!l.complete()?1:0;
                case VOLUME -> l.ready?l.volume():0;
                case DYE -> l.ready?6/l.volume():0;
                case TARGET -> l.target()==0?3:2;
                case MATCH -> l.ready&&l.extra==l.target()?1:0;
                case CASH -> l.sandbox()?Integer.MAX_VALUE:site.active.cash;
                case GRIT -> l.grit;
                case SALES -> l.sold;
                case TEMP -> 21+(l.running?l.ticks/32:0);
                case PRESSURE -> l.running?100+wear:0;
                case PH -> liquid?70:-1;
                case CONDUCT -> liquid?600/l.volume():-1;
                case LEVEL -> l.ticks*l.volume()*100/480;
                case FLOW -> l.running?(int)Math.round(250*l.build.room.speedPercent()/100.):0;
                case PURITY -> liquid?100:-1;
                case GAS -> l.automation.gas?1:0;
                case LEAK -> l.automation.leak?1:0;
                case WEAR -> wear;
                case VIBRATION -> l.running?10+wear:0;
                case ENERGY -> (int)Math.min(Integer.MAX_VALUE,l.automation.wattTicks/72000);
                case WATER -> l.automation.water;
                case SPACE -> site.research.capacity()-site.research.stored;
            };
        }
    }
    enum Action { HOLD, START, DILUTE, DELIVER, STORE, ALARM }
    enum Op { EQ, AT_LEAST, AT_MOST;
        public String toString(){return switch(this){case EQ->"=";case AT_LEAST->"≥";case AT_MOST->"≤";};}
    }
    record Contact(Sensor sensor,Op op,int value){
        boolean matches(Lab l){
            int v=sensor.read(l);
            if(v<0)return false;
            return switch(op){case EQ->v==value;case AT_LEAST->v>=value;case AT_MOST->v<=value;};
        }
        public String toString(){return sensor+" "+op+" "+value;}
    }
    record Rule(Sensor sensor,Op op,int value,Action action,Contact second){
        Rule(Sensor s,Op o,int v,Action a){this(s,o,v,a,null);}
        Contact first(){return new Contact(sensor,op,value);}
        boolean matches(Lab l){return first().matches(l)&&(second==null||second.matches(l));}
        public String toString(){return first()+(second==null?"":" AND "+second)+" → "+action;}
    }
    static final List<Rule> CYCLE=List.of(new Rule(Sensor.IDLE,Op.EQ,1,Action.START),
        new Rule(Sensor.MATCH,Op.EQ,1,Action.DELIVER),new Rule(Sensor.VOLUME,Op.EQ,2,Action.DILUTE));
    final List<Rule> rules=new ArrayList<>(CYCLE);
    boolean enabled,gas,leak;
    long wattTicks;
    int water;
    String alarm="";
    void meter(int steps){
        wattTicks+=steps*900L;
    }
    String status="Off",lastIssue="";
    void scan(Lab l){
        String next="";
        if(enabled&&!l.assigned&&!l.complete()){
            for(Rule rule:rules)if(rule.action==Action.ALARM&&rule.matches(l)){
                next="Warning: "+rule.first();break;
            }
        }
        if(!next.isEmpty()&&!next.equals(alarm)){
            var bay=l.build.room;
            bay.site.research.log(next+"   •   F"+bay.floor+" R"+bay.number+" Line "+(bay.lines.indexOf(l)+1));
        }
        alarm=next;
        if(!enabled||l.assigned||l.running||l.complete()){
            status=!enabled?"Off":l.assigned?"Assigned to research":l.complete()?"Campaign complete":"Filtering";
            lastIssue="";return;
        }
        Factory.Room room=l.build.room;
        Factory site=room.site;
        String issue="";
        status="Waiting for a match";
        for(Rule rule:rules)if(rule.action!=Action.ALARM&&rule.matches(l)){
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
    void writeExtras(DataOutputStream out)throws IOException{
        out.writeLong(wattTicks);out.writeInt(water);
        for(Rule rule:rules){
            Contact c=rule.second;
            out.writeBoolean(c!=null);
            if(c!=null){out.writeUTF(c.sensor.name());out.writeUTF(c.op.name());out.writeInt(c.value);}
        }
    }
    void readExtras(DataInputStream in)throws IOException{
        wattTicks=in.readLong();water=in.readInt();
        if(wattTicks<0||water<0)throw new IOException("Invalid utility meter");
        try{
            for(int i=0;i<rules.size();i++)if(in.readBoolean()){
                Rule r=rules.get(i);
                Contact c=new Contact(Sensor.valueOf(in.readUTF()),Op.valueOf(in.readUTF()),in.readInt());
                if(c.value<0)throw new IOException("Invalid contact threshold");
                rules.set(i,new Rule(r.sensor,r.op,r.value,r.action,c));
            }
        }catch(IllegalArgumentException ex){throw new IOException("Invalid contact",ex);}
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
