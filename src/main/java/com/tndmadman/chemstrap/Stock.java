package com.tndmadman.chemstrap;

import java.io.*;
import java.util.*;
import static com.tndmadman.chemstrap.PowerPanel.fmt;

/** Placed liquid vessels use mL. Compressed gas is stored in mmol equivalents. */
final class Stock {
    enum Kind {
        BOTTLE("Reagent bottle",500), GLASS("Glass container",2000), DRUM("Plastic drum",200000),
        TANK("Stainless steel tank",2000000), IBC("Intermediate bulk container",1000000),
        COLD("Refrigerated storage",50000), PRESSURE("Pressurized storage",8000);
        final String label;final int capacity;
        Kind(String label,int capacity){this.label=label;this.capacity=capacity;}
    }
    enum Content {
        DYE("Training dye solution","H₂O + dye",0x2081ce),
        WATER("Process water","H₂O",0x21a58f),
        HE("Compressed helium","He",0xd99128),
        CO2("Compressed carbon dioxide","CO₂",0x865abd);
        final String label,formula;final int band;
        Content(String label,String formula,int band){this.label=label;this.formula=formula;this.band=band;}
    }
    static final class Bin {
        final Kind kind;
        Content content;
        int amount,spill;
        boolean leaking; int sealTicks;
        Bin(Kind kind){this.kind=kind;content=gas()?Content.HE:Content.DYE;}
        boolean gas(){return kind==Kind.PRESSURE;}
        boolean usable(){return !leaking&&spill==0;}
        String units(){return gas()?"mol":"L";}
        double fraction(){return amount/(double)kind.capacity;}
        String reading(){return fmt("%.3f / %.3f %s",amount/1000.,kind.capacity/1000.,units());}
        int move(int delta){
            int change=Math.max(-amount,Math.min(delta,kind.capacity-amount));
            amount+=change;return change;
        }
        boolean gasTransfer(Gas g,boolean deposit){
            if(!gas()||!usable()||!g.has(Gas.Part.CYLINDER))return false;
            int id=content==Content.HE?1:2;
            if(deposit){
                if(amount>0&&id!=g.species)return false;
                int qty=move((int)Math.floor(g.cylinder*1000));
                if(qty==0)return false;
                content=g.species==1?Content.HE:Content.CO2;
                g.cylinder-=qty/1000.;g.reserve+=qty/1000.;
            }else{
                if(amount==0||g.cylinder>0&&id!=g.species)return false;
                int qty=-move(-(int)Math.floor((4-g.cylinder)*1000));
                if(qty<=0)return false;
                g.species=id;g.cylinder+=qty/1000.;g.reserve-=qty/1000.;
            }
            return true;
        }
    }
    final TreeMap<Integer,Bin> bins=new TreeMap<>();
    boolean auto;
    long cleaned;
    boolean place(Factory.Room r,int cell,Kind kind){
        if(cell<0||cell>=1024||!r.contains(cell)||bins.containsKey(cell))return false;
        bins.put(cell,new Bin(kind));
        if(r.plan(true))return true;
        bins.remove(cell);return false;
    }
    boolean alert(){
        for(Bin b:bins.values())if(!b.usable())return true;
        return false;
    }
    int watts(){
        int w=0;for(Bin b:bins.values())if(b.kind==Kind.COLD&&b.amount>0)w+=140;
        return w;
    }
    void leak(Factory.Room r,int cell){
        Bin b=bins.get(cell);
        if(b==null||b.amount==0||b.leaking)return;
        b.leaking=true;b.sealTicks=0;
        r.site.research.log("Fault: "+b.content.label+" leak   •   F"+r.floor+" R"+r.number+" tile "+cell);
    }
    void tick(Factory.Room r,int steps){
        for(var entry:bins.entrySet()){
            Bin b=entry.getValue();
            if(b.fraction()<=.9)b.sealTicks=0;
            if(b.amount==0)continue;
            // Rare seal failure at high fill. Time advances in simulation ticks.
            if(!b.leaking&&b.fraction()>.9&&(b.sealTicks+=steps)>=144000)leak(r,entry.getKey());
            if(!b.leaking)continue;
            int lost=-b.move(-steps*5);
            if(b.gas()){
                r.gas.reserve-=lost/1000.;
                r.gas.exhaust[b.content==Content.HE?1:2]+=lost/1000.;
            }else b.spill+=lost;
        }
    }
    static long volume(Factory f,Content type,boolean free){
        long total=0;
        for(var r:f.rooms)for(Bin b:r.stock.bins.values())if(b.content==type&&b.usable())
            total+=free?b.kind.capacity-b.amount:b.amount;
        return total;
    }
    static boolean transfer(Factory f,Content type,int delta){
        if(volume(f,type,delta>0)<Math.abs(delta))return false;
        for(var r:f.rooms)for(Bin b:r.stock.bins.values())if(b.content==type&&b.usable()){
            delta-=b.move(delta);if(delta==0)return true;
        }
        return false;
    }
    void write(DataOutputStream out)throws IOException{
        out.writeBoolean(auto);out.writeLong(cleaned);out.writeInt(bins.size());
        for(var e:bins.entrySet()){
            Bin b=e.getValue();out.writeInt(e.getKey());out.writeUTF(b.kind.name());out.writeUTF(b.content.name());
            out.writeInt(b.amount);out.writeInt(b.spill);out.writeBoolean(b.leaking);out.writeInt(b.sealTicks);
        }
    }
    void read(DataInputStream in,Gas gas)throws IOException{
        auto=in.readBoolean();cleaned=in.readLong();int n=in.readInt();
        if(n<0||n>1024||cleaned<0)throw new IOException("Invalid inventory");
        try{
            for(int i=0;i<n;i++){
                int cell=in.readInt();Bin b=new Bin(Kind.valueOf(in.readUTF()));b.content=Content.valueOf(in.readUTF());
                b.amount=in.readInt();b.spill=in.readInt();b.leaking=in.readBoolean();b.sealTicks=in.readInt();
                if(b.sealTicks<0||b.sealTicks>=144000)throw new IOException("Invalid seal wear");
                if(b.gas()!=(b.content==Content.HE||b.content==Content.CO2)||b.amount<0||b.amount>b.kind.capacity||
                    b.spill<0||b.spill>b.kind.capacity-b.amount||b.gas()&&b.spill!=0||bins.put(cell,b)!=null)
                    throw new IOException("Invalid container");
                if(b.gas())gas.reserve+=b.amount/1000.;
            }
        }catch(IllegalArgumentException e){throw new IOException("Invalid storage type",e);}
    }
}
