package com.tndmadman.chemstrap;

import java.io.*;
import java.util.*;

final class Automation {
    final PlcProgram program=new PlcProgram();
    final Hardware hardware=new Hardware();
    int rate(Lab l){return !l.thermal.allLiquid()||hardware.stopped||!l.build.room.power.online||!l.build.room.water.supply?0:Math.max(1,l.build.room.speedPercent()*(enabled?program.speed:100)*l.build.room.water.speed(l.build.room.site.region)/10000);}
    enum Sensor {
        IDLE("Idle (1=yes)"), VOLUME("Receiver (L)"), DYE("Dye (g/L)"), TARGET("Order (g/L)"),
        MATCH("Order matched (1=yes)"), CASH("Site cash ($)"), GRIT("Grit (g)"), SALES("Delivered"), SPACE("Free slots"),
        TEMP("Temperature °C *"), PRESSURE("Gauge kPa *"), PH("pH ×10 *"), CONDUCT("Conductivity µS/cm *"),
        LEVEL("Receiver level %"), FLOW("Flow mL/s"), PURITY("Dye purity % *"), GAS("Gas test"), LEAK("Storage leak / test"),
        WEAR("Wear % *"), VIBRATION("Vibration µm *"), ENERGY("Energy Wh *"), WATER("Water L"), W_TEMP("Water °C"), W_PRESS("Water kPa"), W_HARD("Hardness mg/L"),
        W_TDS("Minerals mg/L"), W_PH("Water pH ×100"), W_EC("Water µS/cm"), W_DIRT("Impurity µg/L"),
        W_GAS("Gas µg/L"), W_YIELD("Recovery %"), G_PRESS("Gas kPa"), G_DENS("Gas mg/L"), G_FLOW("Gas mmol/s"), ICE("Ice %"), VAPOR("Vapor %"), KELVIN("Temperature K ×10"), R0("R0"), R1("R1"), R2("R2"), R3("R3"), R4("R4"), R5("R5"), R6("R6"), R7("R7"), CH0("CH0"), CH1("CH1"), CH2("CH2"), CH3("CH3"), CH4("CH4"), CH5("CH5"), CH6("CH6"), CH7("CH7");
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
                case MATCH -> l.ready&&l.thermal.allLiquid()&&l.extra==l.target()?1:0;
                case CASH -> l.sandbox()?Integer.MAX_VALUE:site.active.cash;
                case GRIT -> l.grit;
                case SALES -> l.sold;
                case TEMP -> (int)Math.round(liquid?l.thermal.temp():21);
                case KELVIN -> (int)Math.round((273.15+(liquid?l.thermal.temp():21))*10);
                case ICE -> liquid?(int)Math.round(100*l.thermal.ice()):0;
                case VAPOR -> liquid?(int)Math.round(100*l.thermal.steam()):0;
                case PRESSURE -> l.running?100+wear:0;
                case PH -> liquid?70:-1;
                case CONDUCT -> liquid?600/l.volume():-1;
                case LEVEL -> l.ticks*l.volume()*100/480;
                case FLOW -> l.running?(int)Math.round(250*l.automation.rate(l)/100.):0;
                case PURITY -> liquid?100:-1;
                case GAS -> l.automation.gas?1:0;
                case LEAK -> l.automation.leak||l.build.room.stock.alert()?1:0;
                case WEAR -> wear;
                case VIBRATION -> l.running?10+wear:0;
                case ENERGY -> (int)Math.min(Integer.MAX_VALUE,l.automation.wattTicks/72000);
                case CH0,CH1,CH2,CH3,CH4,CH5,CH6,CH7 -> l.automation.hardware.channel(l,ordinal()-CH0.ordinal());
                case R0,R1,R2,R3,R4,R5,R6,R7 -> (int)l.automation.program.memory[ordinal()-R0.ordinal()][0];
                case W_TEMP,W_PRESS,W_HARD,W_TDS,W_PH,W_EC,W_DIRT,W_GAS,W_YIELD -> {
                    Water.Quality q=l.build.room.water.output(site.region);
                    yield (int)Math.round(switch(this){
                        case W_TEMP->q.temp();case W_PRESS->q.pressure();case W_HARD->q.hardness();
                        case W_TDS->q.minerals();case W_PH->100*q.ph();case W_EC->q.conductivity();
                        case W_DIRT->1000*q.impurity();case W_GAS->1000*q.gases();default->100*q.recovery();
                    });
                }
                case G_PRESS,G_DENS,G_FLOW -> {
                    Gas gas=l.build.room.gas;
                    if(!gas.has(Gas.Part.CHAMBER))yield -1;
                    if(this==G_FLOW&&!gas.has(Gas.Part.METER))yield -1;
                    yield (int)Math.round(this==G_PRESS?gas.pressure():this==G_DENS?1000*gas.density():1000*gas.flow);
                }
                case WATER -> l.automation.water;
                case SPACE -> site.research.freeBatches();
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
            if(v<0&&sensor!=Sensor.TEMP)return false;
            return switch(op){case EQ->v==value;case AT_LEAST->v>=value;case AT_MOST->v<=value;};
        }
        public String toString(){return sensor+" "+op+" "+value;}
    }
    enum Gate { AND, OR, NOT, XOR }
    record Rule(Sensor sensor,Op op,int value,Action action,Contact second,Gate gate){
        Rule(Sensor s,Op o,int v,Action a,Contact c){this(s,o,v,a,c,Gate.AND);}
        Rule(Sensor s,Op o,int v,Action a){this(s,o,v,a,null);}
        Contact first(){return new Contact(sensor,op,value);}
        boolean matches(Lab l){
            boolean x=first().matches(l);
            if(gate==Gate.NOT)return sensor.read(l)>=0&&!x;
            if(second==null)return x;
            boolean y=second.matches(l);
            return switch(gate){case AND->x&&y;case OR->x||y;case XOR->x^y;case NOT->!x;};
        }
        public String toString(){return first()+(second==null?"":" AND "+second)+" → "+action;}
    }
    static final List<Rule> CYCLE=List.of(new Rule(Sensor.IDLE,Op.EQ,1,Action.START),
        new Rule(Sensor.MATCH,Op.EQ,1,Action.DELIVER),new Rule(Sensor.VOLUME,Op.EQ,2,Action.DILUTE));
    final List<Rule> rules=new ArrayList<>(CYCLE);
    boolean enabled,gas,leak;
    long wattTicks;
    int water;
    String alarm="";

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
        if(l.ready&&!l.thermal.allLiquid()){status="Waiting for liquid";return;}
        String issue="";
        status="Waiting for a match";
        for(Rule rule:rules)if(rule.action!=Action.ALARM&&rule.matches(l)){
            status=rule.action.toString();
            l.cash=site.active.cash;
            switch(rule.action){
                case HOLD -> status="Held by rule";
                case START -> {
                    if(!room.water.supply)issue="Warning: municipal inlet closed";
                    else if(l.ready)issue="Warning: receiver occupied";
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
    void writeControls(DataOutputStream out)throws IOException{
        for(Rule rule:rules)out.writeUTF(rule.gate.name());
        program.write(out);hardware.write(out);
    }
    void readControls(DataInputStream in)throws IOException{
        try{
            for(int i=0;i<rules.size();i++){
                Rule r=rules.get(i);rules.set(i,new Rule(r.sensor,r.op,r.value,r.action,r.second,Gate.valueOf(in.readUTF())));
            }
            program.read(in);hardware.read(in);
        }catch(IllegalArgumentException e){throw new IOException("Invalid PLC settings",e);}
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
