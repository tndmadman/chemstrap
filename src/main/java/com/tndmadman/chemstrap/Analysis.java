package com.tndmadman.chemstrap;

import java.io.*;
import java.util.*;

/** Non-destructive virtual aliquots. Tracer signatures and detector response are game data. */
final class Analysis {
    enum Kind {
        PH("Digital pH meter","pH",0,14,0,.04,8),
        SCALE("Precision balance","g",0,12,0,.006,15),
        VIS("Spectrophotometer","nm",380,750,.12,.025,80),
        GC("Gas chromatograph","min",0,12,.06,.018,450),
        LC("Liquid chromatograph","min",0,20,.04,.012,300),
        MS("Mass spectrometer","m/z",0,200,.015,.005,650);
        final String label,axis;
        final double low,high,lod,sigma;
        final int watts;
        Kind(String label,String axis,double low,double high,double lod,double sigma,int watts){
            this.label=label;this.axis=axis;this.low=low;this.high=high;this.lod=lod;this.sigma=sigma;this.watts=watts;
        }
        boolean trace(){return ordinal()>=2;}
        public String toString(){return label;}
    }
    enum Tracer {
        AMBER("Amber",435,2.2,15.4,57),JADE("Jade",530,8.4,4.8,109),INDIGO("Indigo",625,5.6,10.2,161);
        final String label;
        final double[] peaks;
        Tracer(String label,double...peaks){this.label=label;this.peaks=peaks;}
        double peak(Kind k){return peaks[k.ordinal()-2];}
        public String toString(){return label;}
    }
    enum Source {
        UNKNOWN("Blind sample"),TAP("Room water"),WATER("Stored process water"),DYE("Stored training dye");
        final String label;
        Source(String label){this.label=label;}
        public String toString(){return label;}
    }
    static final class Unit {
        final Kind kind;
        Source source=Source.UNKNOWN;
        Tracer tracer=Tracer.AMBER;
        boolean calibrated,prepared,solved;
        int remaining,serial;
        double concentration,impurity,ph=7,mass=10,mean,sd,uncertainty;
        Unit(Kind kind){this.kind=kind;newBlind();}
        void newBlind(){
            Random rng=new Random();
            tracer=Tracer.values()[rng.nextInt(3)];
            concentration=1.2+rng.nextInt(8)*.1;impurity=rng.nextBoolean()?.22:0;
            ph=5.4+tracer.ordinal()*1.6;mass=10+.07*tracer.ordinal();solved=false;
        }
        boolean busy(){return remaining>0;}
        boolean measured(){return !busy()&&uncertainty>0;}
        void reset(){mean=sd=uncertainty=0;}
        void calibrate(){if(!busy()){calibrated=true;reset();}}
        int watts(){return busy()?kind.watts:0;}
        String start(Factory.Room room,Source sample,boolean prep){
            if(busy())return "Scan in progress";
            if(!room.power.available())return "Restore room power first";
            if(sample==Source.TAP&&!room.water.supply)return "Open the water inlet first";
            if(sample==Source.DYE||sample==Source.WATER){
                var content=sample==Source.DYE?Stock.Content.DYE:Stock.Content.WATER;
                if(Stock.volume(room.site,content,false)<10)return "Need 10 mL in accessible placed storage";
            }
            if(sample==Source.UNKNOWN){
                if(source!=Source.UNKNOWN||solved)newBlind();
            }else{
                var q=room.water.output(room.site.region);
                ph=sample==Source.TAP?q.ph():7;
                mass=sample==Source.TAP?10+q.minerals()*.00001:sample==Source.DYE?10.03:10;
                tracer=Tracer.INDIGO;concentration=sample==Source.DYE?3:0;
                impurity=sample==Source.TAP?q.impurity():0;
                solved=false;
            }
            source=sample;prepared=prep;remaining=kind.trace()?80:30;serial++;reset();
            return "";
        }
        double dilution(){return kind.trace()&&prepared?2:1;}
        double signal(){return concentration/dilution();}
        double trace(){return impurity/dilution();}
        double marker(){return switch(kind){case VIS->697;case GC->10.6;case LC->18;case MS->185;default->0;};}
        double offset(){return calibrated?0:kind.sigma*4;}
        double position(){return tracer.peak(kind)+(calibrated?0:(kind.high-kind.low)*.018);}
        boolean detected(){return measured()&&kind.trace()&&signal()>=kind.lod&&mean>=kind.lod;}
        boolean contaminated(){return measured()&&kind.trace()&&trace()>=kind.lod;}
        boolean over(){return measured()&&(kind.trace()?Math.max(mean,trace())>2.5:mean<kind.low||mean>kind.high);}
        void finish(){
            double exact=switch(kind){
                case PH->ph+(prepared?0:.22);
                case SCALE->mass+(prepared?0:3);
                default->signal();
            };
            Random rng=new Random(31L*serial+kind.ordinal());
            double sum=0,squares=0;
            for(int i=0;i<5;i++){
                double x=exact+offset()+rng.nextGaussian()*kind.sigma*(prepared?1:1.6);
                sum+=x;squares+=x*x;
            }
            mean=sum/5;sd=Math.sqrt(Math.max(0,(squares-sum*mean)/4));
            uncertainty=Math.hypot(sd/Math.sqrt(5),kind.sigma*(calibrated?.25:4));
        }
        String identify(Factory site,Tracer choice,double cursor){
            if(!detected()||over()||source!=Source.UNKNOWN||solved)return "Scan an in-range blind sample first";
            if(!Double.isFinite(cursor)||Math.abs(cursor-position())>(kind.high-kind.low)*.025)return "Click the main peak before matching";
            if(choice!=tracer)return "No match. Compare the peak with the reference marks.";
            solved=true;site.research.progress+=40;site.research.log("Identified "+tracer+" • +2 RP");
            return "Identified "+tracer+"   •   +2 RP";
        }
    }
    final TreeMap<Integer,Unit> units=new TreeMap<>();
    boolean place(Factory.Room room,int cell,Kind kind){
        if(units.putIfAbsent(cell,new Unit(kind))!=null)return false;
        if(room.plan(true))return true;
        units.remove(cell);return false;
    }
    int watts(){int sum=0;for(Unit u:units.values())sum+=u.watts();return sum;}
    void tick(Factory.Room r,int steps){
        if(!r.power.online)return;
        for(Unit u:units.values())if(u.busy()){
            u.remaining=Math.max(0,u.remaining-steps);
            if(!u.busy()){
                u.finish();
                if(u.over()||u.contaminated())r.site.research.log("Warning: "+u.kind+" • "+(u.over()?"out of range":"contaminant detected")+" • F"+r.floor+" R"+r.number);
            }
        }
    }
    void write(DataOutputStream out)throws IOException{
        out.writeInt(units.size());
        for(var e:units.entrySet()){
            Unit u=e.getValue();out.writeInt(e.getKey());out.writeUTF(u.kind.name());out.writeUTF(u.source.name());out.writeUTF(u.tracer.name());
            out.writeBoolean(u.calibrated);out.writeBoolean(u.prepared);out.writeBoolean(u.solved);
            out.writeInt(u.remaining);out.writeInt(u.serial);
            for(double d:new double[]{u.concentration,u.impurity,u.ph,u.mass,u.mean,u.sd,u.uncertainty})out.writeDouble(d);
        }
    }
    void read(DataInputStream in)throws IOException{
        int n=in.readInt();if(n<0||n>1024)throw new IOException("Invalid analyzer count");
        try{
            for(int i=0;i<n;i++){
                int cell=in.readInt();var u=new Unit(Kind.valueOf(in.readUTF()));u.source=Source.valueOf(in.readUTF());u.tracer=Tracer.valueOf(in.readUTF());
                u.calibrated=in.readBoolean();u.prepared=in.readBoolean();u.solved=in.readBoolean();
                u.remaining=in.readInt();u.serial=in.readInt();
                u.concentration=in.readDouble();u.impurity=in.readDouble();u.ph=in.readDouble();u.mass=in.readDouble();
                u.mean=in.readDouble();u.sd=in.readDouble();u.uncertainty=in.readDouble();
                if(cell<0||cell>=1024||units.put(cell,u)!=null||u.remaining<0||u.remaining>80||u.serial<0||
                   !Double.isFinite(u.concentration+u.impurity+u.ph+u.mass+u.mean+u.sd+u.uncertainty)||
                   u.concentration<0||u.concentration>3||u.impurity<0||u.impurity>3||u.ph<0||u.ph>14||
                   u.mass<0||u.mass>20||u.sd<0||u.uncertainty<0)throw new IOException("Invalid analyzer");
            }
        }catch(IllegalArgumentException ex){throw new IOException("Invalid analytical sample",ex);}
    }
}
