package com.tndmadman.chemstrap;

import java.io.*;
import java.util.TreeMap;

/** Two-component training samples. Each paid charge weighs exactly 1,000 g.
 * Coefficients and operating ranges are game balance values. */
final class Separation {
    enum Kind {
        VACUUM("Vacuum filter","Water","Chalk",900,320,"Pore size (µm)",10,100,25,"Chalk particles span 20–80 µm. Smaller pores retain more chalk."),
        CENTRIFUGE("Centrifuge","Clay","Water",200,600,"Rotor speed (%)",10,100,75,"Dense clay settles faster as rotor speed increases."),
        STILL("Distillation unit","Water","Salt",800,1200,"Heat setting (°C)",90,120,104,"Water boils at 100 °C in this model. Excess heat carries droplets over."),
        COLUMN("Fractional column","Light fraction","Heavy fraction",600,1500,"Stages",1,12,6,"Training liquids boil at 80 and 105 °C. More stages improve purity."),
        FUNNEL("Separatory funnel","Oil","Water",350,0,"Settling time (s)",2,30,15,"Oil floats above denser water. Longer settling reduces entrainment."),
        CRYSTAL("Evaporator / crystallizer","Salt","Water",250,1100,"Water removed (%)",20,98,80,"Salt solubility is 36 g per 100 g of remaining water. Condensate is collected."),
        MEMBRANE("Membrane filter","Water","Fine solids",920,480,"Pore size (µm)",1,10,3,"Particles span 2–10 µm. Higher pressure increases flow."),
        MAGNET("Magnetic separator","Iron","Sand",400,380,"Field strength (%)",10,100,75,"A stronger field captures more iron but can trap sand.");
        final String label,target,other,control,hint;
        final int grams,power,min,max,initial;
        Kind(String label,String target,String other,int grams,int power,String control,int min,int max,int initial,String hint){
            this.label=label;this.target=target;this.other=other;this.grams=grams;this.power=power;
            this.control=control;this.min=min;this.max=max;this.initial=initial;this.hint=hint;
        }
        boolean filter(){return this==VACUUM||this==MEMBRANE;}
        public String toString(){return label;}
    }
    record Split(int target,int impurity,int condensate){
        int product(){return target+impurity;}
        int residue(){return 1000-product()-condensate;}
        double purity(){return product()==0?0:100.*target/product();}
    }
    static final class Unit {
        final Kind kind;
        int setting,pressure=60,clog,elapsed;
        boolean running,productPending,residuePending;
        long wattTicks;
        Unit(Kind kind){this.kind=kind;setting=kind.initial;}
        boolean idle(){return !running&&!productPending&&!residuePending;}
        double resistance(){return kind.initial/(double)setting*(1+clog/40.);}
        double flow(){return pressure/60./resistance();}
        int duration(){
            return switch(kind){
                case FUNNEL -> setting*20;
                case VACUUM,MEMBRANE -> (int)Math.ceil(160/flow());
                case COLUMN -> 120+setting*24;
                case CRYSTAL -> 100+setting*3;
                default -> 200;
            };
        }
        int watts(){
            if(!running)return 0;
            return kind.filter()?kind.power*pressure/60:kind.power*setting/kind.max;
        }
        Split split(){
            int a=kind.grams,b=1000-a;
            double recovered,carry;
            switch(kind){
                case VACUUM,MEMBRANE -> {
                    double low=kind==Kind.VACUUM?20:2,high=kind==Kind.VACUUM?80:10;
                    carry=Math.min(1,Math.max(0,(setting-low)/(high-low)));
                    recovered=.96;
                }
                case CENTRIFUGE -> {
                    double contrast=(2.6-1)/2.6;
                    recovered=1-Math.exp(-contrast*setting*setting/1100);
                    carry=.12*(1-recovered)+.002;
                }
                case STILL -> {
                    recovered=Math.min(.98,Math.max(0,(setting-98)/6.));
                    carry=Math.max(0,setting-105)*.008;
                }
                case COLUMN -> {
                    double gap=105-80;
                    recovered=.98-.012*setting;carry=.65*Math.exp(-setting*gap/50);
                }
                case FUNNEL -> {
                    double contrast=1-.85;
                    recovered=1-Math.exp(-contrast*setting*1.4);carry=.25*(1-recovered);
                }
                case CRYSTAL -> {
                    int vapor=b*setting/100;
                    int solid=Math.max(0,a-(int)Math.round((b-vapor)*.36));
                    return new Split(solid,(b-vapor)/50,vapor);
                }
                case MAGNET -> {recovered=1-Math.exp(-setting/27.);carry=Math.pow(setting/100.,4)*.025;}
                default -> throw new AssertionError();
            }
            return new Split((int)Math.round(a*recovered),(int)Math.round(b*carry),0);
        }
        double recovery(){return 100.*split().target()/kind.grams;}
        String grade(){return split().purity()<95?"Contaminated":recovery()<85?"Partial":"Successful";}
        boolean start(Lab lab){
            if(!idle()||clog>=100||split().target()==0||(!lab.sandbox()&&lab.cash<20))return false;
            if(!lab.sandbox())lab.cash-=20;
            running=true;elapsed=0;wattTicks=0;return true;
        }
        boolean replace(Lab lab){
            if(running||clog==0||(!lab.sandbox()&&lab.cash<5))return false;
            if(!lab.sandbox())lab.cash-=5;
            clog=0;return true;
        }
        void tick(int steps){
            if(!running)return;
            wattTicks+=(long)watts()*steps;
            elapsed+=steps;
            if(elapsed<duration())return;
            running=false;productPending=residuePending=true;elapsed=0;
            if(kind.filter())clog=Math.min(100,clog+10+(1000-kind.grams-split().impurity())/4);
        }
        int value(boolean product){
            Split s=split();
            return product?(int)Math.round(55*recovery()/100*Math.pow(s.purity()/100,6)):1+s.residue()/100+s.condensate()/100;
        }
        boolean collect(Factory site,boolean product,boolean store){
            if(product?!productPending:!residuePending)return false;
            Split s=split();
            if(store){
                if(!product||!kind.target.equals("Water")||s.impurity()!=0||
                    !Stock.transfer(site,Stock.Content.WATER,s.target()))return false;
            }else if(!site.active.sandbox())site.active.cash+=value(product);
            if(product)productPending=false;else residuePending=false;
            return true;
        }
    }
    final TreeMap<Integer,Unit> units=new TreeMap<>();
    boolean place(Factory.Room room,int cell,Kind kind){
        if(units.putIfAbsent(cell,new Unit(kind))!=null)return false;
        if(room.plan(true))return true;
        units.remove(cell);return false;
    }
    int watts(){int total=0;for(Unit u:units.values())total+=u.watts();return total;}
    void tick(Factory.Room room,int steps){
        for(var e:units.entrySet()){
            Unit u=e.getValue();
            if(!u.running||(!room.power.online&&u.watts()>0))continue;
            u.tick(steps);
            if(!u.running)room.site.research.log((u.clog>=100?"Warning: filter clogged • ":"Completed: ")+u.kind+" • F"+room.floor+" R"+room.number+" tile "+e.getKey());
        }
    }
    void write(DataOutputStream out)throws IOException{
        out.writeInt(units.size());
        for(var e:units.entrySet()){
            Unit u=e.getValue();out.writeInt(e.getKey());out.writeUTF(u.kind.name());
            out.writeInt(u.setting);out.writeInt(u.pressure);out.writeInt(u.clog);out.writeInt(u.elapsed);
            out.writeBoolean(u.running);out.writeBoolean(u.productPending);out.writeBoolean(u.residuePending);out.writeLong(u.wattTicks);
        }
    }
    void read(DataInputStream in)throws IOException{
        int n=in.readInt();if(n<0||n>1024)throw new IOException("Invalid separator count");
        try{
            for(int i=0;i<n;i++){
                int cell=in.readInt();Unit u=new Unit(Kind.valueOf(in.readUTF()));
                u.setting=in.readInt();u.pressure=in.readInt();u.clog=in.readInt();u.elapsed=in.readInt();
                u.running=in.readBoolean();u.productPending=in.readBoolean();u.residuePending=in.readBoolean();u.wattTicks=in.readLong();
                if(cell<0||cell>=1024||units.put(cell,u)!=null||u.setting<u.kind.min||u.setting>u.kind.max||
                   u.pressure<10||u.pressure>100||u.clog<0||u.clog>100||u.elapsed<0||u.elapsed>=u.duration()||
                   u.wattTicks<0||u.running&&(u.productPending||u.residuePending||u.clog==100))
                    throw new IOException("Invalid separator state");
            }
        }catch(IllegalArgumentException e){throw new IOException("Unknown separator",e);}
    }
}
