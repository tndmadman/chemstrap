package com.tndmadman.chemstrap;

import java.io.*;
import java.util.TreeMap;

/** Finite training charges. Extents in mmol, mass in mg. Game rates and heat are illustrative. */
final class Reactions {
    enum Device {
        STIRRER("Magnetic stirrer",45,.75), OVERHEAD("Overhead mixer",180,1.1),
        TANK("Industrial mixing tank",650,1.3), BATCH("Batch reactor",400,1),
        FLOW("Continuous-flow reactor",520,1.25), JACKET("Jacketed reactor",700,1),
        SONIC("Ultrasonic mixer",320,1.6), INLINE("Static inline mixer",110,.85);
        final String name; final int power; final double efficiency;
        Device(String name,int power,double efficiency){this.name=name;this.power=power;this.efficiency=efficiency;}
        boolean metered(){return this==FLOW||this==INLINE;}
        public String toString(){return name;}
    }
    enum Recipe {
        CHALK("Chalk precipitation","CaCl₂","Na₂CO₃","CaCl₂ + Na₂CO₃ → CaCO₃↓ + 2 NaCl",1,110.98,105.99,100.09,116.88,-.25),
        FIZZ("Citrate and bubbles","C₆H₈O₇","NaHCO₃","C₆H₈O₇ + 3 NaHCO₃ → Na₃C₆H₅O₇ + 3 CO₂↑ + 3 H₂O",3,192.12,84.01,258.06,186.09,-1),
        SYNTH("Fictional reversible blend","A","B","A + B ⇌ AB     /     A + B ⇌ BA  (competing product)",1,40,60,100,0,4);
        final String label,a,b,equation;
        final int ratio;
        final double ma,mb,product,other,heat;
        Recipe(String label,String a,String b,String equation,int ratio,double ma,double mb,double product,double other,double heat){
            this.label=label;this.a=a;this.b=b;this.equation=equation;this.ratio=ratio;
            this.ma=ma;this.mb=mb;this.product=product;this.other=other;this.heat=heat;
        }
        public String toString(){return label;}
    }
    enum Phase { IDLE, RUNNING, COMPLETE, EQUILIBRIUM, UNCONTROLLED }
    enum Modifier { Normal, Catalyst, Inhibitor }
    static final class Unit {
        final Device device;
        Recipe recipe=Recipe.CHALK;
        Phase phase=Phase.IDLE;
        Modifier modifier=Modifier.Normal;
        int a=10,b=10,speed=60,ticks;
        boolean repeat;
        long cycles;
        double main,side,temp=22;
        long energy;
        Unit(Device d){device=d;}
        boolean idle(){return phase==Phase.IDLE;}
        boolean running(){return phase==Phase.RUNNING;}
        double limit(){return Math.min(a,b/(double)recipe.ratio);}
        double feed(){return !device.metered()||idle()?1:Math.min(1,ticks/200.);}
        double remainingA(){return Math.max(0,a-main-side);}
        double remainingB(){return Math.max(0,b-recipe.ratio*(main+side));}
        double input(){return a*recipe.ma+b*recipe.mb;}
        double accounted(){return remainingA()*recipe.ma+remainingB()*recipe.mb+main*(recipe.product+recipe.other)+side*recipe.product;}
        double percent(){return 100*main/limit();}
        int cost(){return 8+a+b+(modifier==Modifier.Normal?0:4);}
        int payout(){return phase==Phase.UNCONTROLLED?0:(int)Math.round(main*7*recipe.ratio);}
        int watts(){return running()?device.power*(25+speed)/125:0;}
        boolean start(Lab lab){
            if(!idle()||!lab.sandbox()&&lab.cash<cost())return false;
            if(!lab.sandbox())lab.cash-=cost();
            phase=Phase.RUNNING;return true;
        }
        boolean collect(Lab lab){
            if(idle()||running())return false;
            if(!lab.sandbox())lab.cash+=payout();
            phase=Phase.IDLE;ticks=0;main=side=0;temp=22;energy=0;return true;
        }
        // Integrate one simulation tick at a time so speed changes never change yield.
        void step(){
            ticks++;energy+=watts();
            double available=Math.max(0,limit()*feed()-main-side);
            double mixing=device.efficiency*speed/100.;
            double factor=switch(modifier){case Normal->1;case Catalyst->2;case Inhibitor->.45;};
            double k=.035*mixing*factor*Math.exp((temp-22)/65);
            double forward=available*k,reverse=0,competing=0;
            if(recipe==Recipe.SYNTH){
                // Competing reversible channels, with a shared kinetic multiplier.
                double x=Math.max(0,a*feed()-main-side),y=Math.max(0,b*feed()-main-side);
                forward=k*x*y/10;reverse=k*main*.12;
                competing=k*(x*y/60-side*.22);
            }
            double total=forward+Math.max(0,competing);
            double scale=total>available?available/total:1;
            double change=forward*scale-reverse;
            double byproduct=competing>0?competing*scale:competing;
            main+=change;side+=byproduct;
            temp+=recipe.heat*(change+byproduct)-(temp-22)*(device==Device.JACKET?.085:.003);
            if(temp>=70)phase=Phase.UNCONTROLLED;
            else if(feed()==1){
                if(recipe==Recipe.SYNTH){
                    if(Math.abs(change)+Math.abs(byproduct)<k*.001)phase=Phase.EQUILIBRIUM;
                }else if(limit()-main<.001){
                    main=limit();phase=Phase.COMPLETE;
                }
            }
        }
    }
    final TreeMap<Integer,Unit> units=new TreeMap<>();
    boolean place(Factory.Room room,int cell,Device d){
        if(units.putIfAbsent(cell,new Unit(d))!=null)return false;
        if(room.plan(true))return true;
        units.remove(cell);return false;
    }
    int watts(){int sum=0;for(Unit u:units.values())sum+=u.watts();return sum;}
    void tick(Factory.Room r,int steps){
        if(!r.power.online)return;
        for(var e:units.entrySet()){
            Unit u=e.getValue();if(!u.running())continue;
            int remaining=steps;
            while(remaining>0&&u.running()){
                u.step();remaining--;
                if(u.running())continue;
                if(u.repeat){
                    if(u.phase==Phase.UNCONTROLLED)u.repeat=false;
                    else{
                        u.collect(r.site.active);u.cycles++;
                        if(u.start(r.site.active))continue;
                        u.repeat=false;
                        r.site.research.log("Warning: flow stopped • insufficient funds • tile "+e.getKey());
                        continue;
                    }
                }
                r.site.research.log((u.phase==Phase.UNCONTROLLED?"Fault: uncontrolled reaction":u.phase==Phase.EQUILIBRIUM?"Equilibrium":"Reaction complete")+" • "+u.recipe+" • F"+r.floor+" R"+r.number+" tile "+e.getKey());
            }
        }
    }
    void write(DataOutputStream out)throws IOException{
        out.writeInt(units.size());
        for(var e:units.entrySet()){
            Unit u=e.getValue();out.writeInt(e.getKey());out.writeUTF(u.device.name());out.writeUTF(u.recipe.name());
            out.writeUTF(u.phase.name());out.writeUTF(u.modifier.name());
            out.writeInt(u.a);out.writeInt(u.b);out.writeInt(u.speed);out.writeInt(u.ticks);
            out.writeDouble(u.main);out.writeDouble(u.side);out.writeDouble(u.temp);out.writeLong(u.energy);out.writeBoolean(u.repeat);out.writeLong(u.cycles);
        }
    }
    void read(DataInputStream in)throws IOException{
        int n=in.readInt();if(n<0||n>1024)throw new IOException("Invalid mixer count");
        try{
            for(int i=0;i<n;i++){
                int cell=in.readInt();Unit u=new Unit(Device.valueOf(in.readUTF()));u.recipe=Recipe.valueOf(in.readUTF());
                u.phase=Phase.valueOf(in.readUTF());u.modifier=Modifier.valueOf(in.readUTF());
                u.a=in.readInt();u.b=in.readInt();u.speed=in.readInt();u.ticks=in.readInt();
                u.main=in.readDouble();u.side=in.readDouble();u.temp=in.readDouble();u.energy=in.readLong();u.repeat=in.readBoolean();u.cycles=in.readLong();
                if(u.cycles<0||u.repeat&&!u.device.metered()||cell<0||cell>=1024||units.put(cell,u)!=null||u.a<1||u.a>30||u.b<1||u.b>90||
                   u.speed<10||u.speed>100||u.ticks<0||u.energy<0||!Double.isFinite(u.main+u.side+u.temp)||
                   u.main<0||u.side<0||u.main+u.side>u.limit()+1e-7||u.temp< -20||u.temp>150||
                   u.idle()&&(u.ticks!=0||u.main+u.side>0))throw new IOException("Invalid mixer state");
            }
        }catch(IllegalArgumentException ex){throw new IOException("Invalid reaction",ex);}
    }
}
