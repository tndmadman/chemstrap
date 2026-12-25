package com.tndmadman.chemstrap;

import java.io.*;
import java.util.*;

/** Two-zone training chamber. Quantities in mol, L, K and kPa. */
final class Gas {
    enum Part {
        CYLINDER("Gas cylinder","CYL"), TANK("Storage tank","TANK"), COMPRESSOR("Air compressor","AIR"),
        REGULATOR("Regulator","REG"), METER("Flow meter","FLOW"), CHAMBER("Collection chamber","MIX"),
        VACUUM("Vacuum pump","VAC"), VENT("Ventilation","EXH"), SCRUBBER("Gas scrubber","SCRUB");
        final String label,tag;
        Part(String label,String tag){this.label=label;this.tag=tag;}
    }
    static final String[] NAMES={"Air","Helium","Carbon dioxide"};
    static final double[] MASS={28.97,4,44},SOL={.00075,.00038,.034},B={-.006,.012,-.12};
    static final double R=8.314,AMBIENT=294.15,VOLUME=50;
    final EnumMap<Part,Integer> cells=new EnumMap<>(Part.class);
    final EnumSet<Part> on=EnumSet.noneOf(Part.class);
    final double[] top=new double[3],bottom=new double[3],water=new double[3],exhaust=new double[3];
    int species=1,limit=150;
    boolean real=true,sample;
    double reserve;
    double returned,tank,cylinder,temperature=AMBIENT,tankTemp=AMBIENT,scrubbed,imported,flow;
    boolean has(Part p){return cells.containsKey(p);}
    boolean runs(Part p){return has(p)&&on.contains(p);}
    boolean place(Factory.Room r,Part p,int cell){
        if(cell<0||cell>=1024||!r.contains(cell)||cells.containsValue(cell))return false;
        Integer old=cells.put(p,cell);
        if(!r.plan(true)){if(old==null)cells.remove(p);else cells.put(p,old);return false;}
        if(old==null&&p==Part.CHAMBER){top[0]=bottom[0]=1;imported+=2;}
        return true;
    }
    void exchange(int gas){
        if(!has(Part.CYLINDER)||gas<1||gas>2||species==gas&&cylinder>0)return;
        returned+=cylinder;cylinder=0;on.remove(Part.CYLINDER);refill(gas);
    }
    void refill(int gas){
        if(!has(Part.CYLINDER)||cylinder>0||gas<1||gas>2)return;
        species=gas;cylinder=4;imported+=4;
    }
    void fillSample(Factory.Room room){
        if(sample||!has(Part.CHAMBER)||!room.water.supply)return;
        room.water.drawWater(room.site,2);sample=true;
    }
    static double sum(double[] a){return a[0]+a[1]+a[2];}
    double amount(){return sum(top)+sum(bottom);}
    double accounted(){return reserve+returned+amount()+sum(water)+sum(exhaust)+tank+cylinder+scrubbed;}
    double ideal(){return amount()*R*temperature/VOLUME;}
    double z(){
        double b=0;
        for(int i=0;i<3;i++)b+=B[i]*(top[i]+bottom[i])/VOLUME;
        return real?Math.max(.8,1+b):1;
    }
    double pressure(){return ideal()*z();}
    double tankPressure(){return tank*R*tankTemp/25*(real?1+B[0]*tank/25:1);}
    double density(){
        double grams=0;
        for(int i=0;i<3;i++)grams+=(top[i]+bottom[i])*MASS[i];
        return grams/VOLUME;
    }
    int watts(){
        return (runs(Part.COMPRESSOR)&&has(Part.TANK)&&tankPressure()<650?650:0)
            +(runs(Part.VACUUM)?350:0)+(runs(Part.VENT)?120:0)+(runs(Part.SCRUBBER)?80:0);
    }
    void mix(){
        for(int i=0;i<3;i++){
            // Diffusion opposes concentration gradients. Buoyancy biases vertical transport.
            double diff=.012*(bottom[i]-top[i]);
            double lift=.008*(29-MASS[i])/29*(MASS[i]<29?bottom[i]:top[i]);
            double transfer=diff+lift;
            bottom[i]-=transfer;top[i]+=transfer;
        }
    }
    void dissolve(){
        if(!sample)return;
        for(int i=0;i<3;i++){
            double equilibrium=2*SOL[i]*(top[i]+bottom[i])*R*temperature/(VOLUME*101.325)
                *Math.exp((AMBIENT-temperature)*.015);
            double delta=Math.min(bottom[i],(equilibrium-water[i])*.008);
            bottom[i]-=delta;water[i]+=delta;
        }
    }
    void tick(Factory.Room room,int steps){
        flow=0;if(cells.isEmpty())return;
        for(int k=0;k<steps;k++){
            boolean powered=room.power.online;
            if(powered&&runs(Part.COMPRESSOR)&&has(Part.TANK)&&tankPressure()<650){
                tank+=.012;imported+=.012;tankTemp+=.11;
            }
            tankTemp+=(AMBIENT-tankTemp)*.002;
            if(!has(Part.CHAMBER))continue;
            double cap=has(Part.REGULATOR)?limit:300;
            double roomLeft=Math.max(0,(cap-pressure())*VOLUME/(R*temperature));
            if(runs(Part.TANK)&&tankPressure()>pressure()){
                double m=Math.min(Math.min(.009,tank),roomLeft);
                bottom[0]+=m;tank-=m;flow+=m;roomLeft-=m;
                tankTemp=Math.max(225,tankTemp-9*m);
                temperature+=m*(tankTemp-temperature)/Math.max(amount(),.1);
            }
            if(runs(Part.CYLINDER)&&cylinder>0){
                double m=Math.min(Math.min(.008,cylinder),roomLeft);
                bottom[species]+=m;cylinder-=m;flow+=m;temperature-=4*m;
            }
            if(powered&&runs(Part.VENT)){
                for(int i=0;i<3;i++){double m=top[i]*.006;top[i]-=m;exhaust[i]+=m;}
                double fresh=Math.max(0,(101.325-pressure())*VOLUME/(R*temperature));
                fresh=Math.min(.012,fresh);bottom[0]+=fresh;imported+=fresh;
            }
            if(powered&&runs(Part.VACUUM)){
                for(int i=0;i<3;i++){double m=top[i]*.012;top[i]-=m;exhaust[i]+=m;temperature-=4*m;}
            }
            if(powered&&runs(Part.SCRUBBER)){
                double m=bottom[2]*.012;bottom[2]-=m;scrubbed+=m;
            }
            temperature=Math.max(220,temperature+(AMBIENT-temperature)*.003);
            mix();dissolve();
        }
        flow*=20./steps;
    }
    void write(DataOutputStream out)throws IOException{
        out.writeInt(species);out.writeInt(limit);out.writeBoolean(real);out.writeBoolean(sample);
        for(double v:new double[]{tank,cylinder,temperature,tankTemp,scrubbed,imported,returned})out.writeDouble(v);
        for(double[] a:new double[][]{top,bottom,water,exhaust})for(double v:a)out.writeDouble(v);
        out.writeInt(cells.size());
        for(var e:cells.entrySet()){out.writeUTF(e.getKey().name());out.writeInt(e.getValue());out.writeBoolean(on.contains(e.getKey()));}
    }
    static double number(DataInputStream in)throws IOException{
        double x=in.readDouble();if(!Double.isFinite(x)||x<0)throw new IOException("Invalid gas reading");return x;
    }
    void read(DataInputStream in)throws IOException{
        species=in.readInt();limit=in.readInt();real=in.readBoolean();sample=in.readBoolean();
        tank=number(in);cylinder=number(in);temperature=number(in);tankTemp=number(in);scrubbed=number(in);imported=number(in);returned=number(in);
        for(double[] a:new double[][]{top,bottom,water,exhaust})for(int i=0;i<3;i++)a[i]=number(in);
        int n=in.readInt();
        if(species<1||species>2||limit<30||limit>300||n<0||n>Part.values().length||
            temperature<200||temperature>500||tankTemp<200||tankTemp>500||
            Math.abs(imported-accounted())>1e-6*Math.max(1,imported))throw new IOException("Invalid gas state");
        try{
            for(int i=0;i<n;i++){
                Part p=Part.valueOf(in.readUTF());
                if(cells.put(p,in.readInt())!=null)throw new IOException("Duplicate gas device");
                if(in.readBoolean())on.add(p);
            }
        }catch(IllegalArgumentException e){throw new IOException("Invalid gas device",e);}
    }
}
