package com.tndmadman.chemstrap;

import java.io.*;
import java.util.*;

final class Research {
    enum Tech {
        METER("Precision metering",8,40,"Save $2 on every batch.",
            "6 g of dye in 2 L gives what concentration?","2 g/L|3 g/L|6 g/L",1,"Divide the dye mass by the solution volume."),
        FLOW("Flow control",15,70,"Add 25% of base production speed.",
            "Which component passes through the particle filter?","Dissolved dye|Suspended grit|Neither",0,"The filter catches grit, but the dissolved dye stays in solution.",METER),
        RACK("Stackable storage",12,60,"Double shared batch storage.",
            "How many 2 L batches fit in 12 L?","4|5|6",2,"Divide the available volume by the volume of one batch.",METER),
        ANALYSIS("Automated analysis",20,100,"Double research output and save another $2 per batch.",
            "Adding 1 L of water to 2 L containing 6 g of dye gives what concentration?","3 g/L|2 g/L|1 g/L",1,"The same 6 g of dye now occupies 3 L.",FLOW,RACK);
        final String title,effect,question,explanation;
        final String[] answers;
        final int points,cost,answer;
        final Tech[] needs;
        Tech(String t,int p,int cash,String effect,String q,String choices,int answer,String why,Tech... needs){
            title=t;points=p;cost=cash;this.effect=effect;question=q;answers=choices.split("[|]");
            this.answer=answer;explanation=why;this.needs=needs;
        }
        public String toString(){return title;}
    }
    final Factory site;
    final EnumSet<Tech> known=EnumSet.noneOf(Tech.class);
    long progress;
    int stored;
    Research(Factory site){this.site=site;}
    long points(){return progress/20;}
    int rate(Factory.Room room){
        int rate=room.kind==Factory.Kind.RESEARCH?(room.climate?3:2):1;
        return known.contains(Tech.ANALYSIS)?rate*2:rate;
    }
    int capacity(){
        int slots=0;
        for(var r:site.rooms)slots+=r.kind==Factory.Kind.STORAGE?r.width*r.height/8+(r.climate?4:0):1;
        return slots*(known.contains(Tech.RACK)?2:1);
    }
    boolean climate(boolean on){
        var room=site.room();
        boolean before=room.climate;room.climate=on;
        if(stored>capacity()){room.climate=before;return false;}
        return true;
    }
    boolean assign(Lab l){
        if(l.running||l.ready||l.pos[1]<0||l.complete())return false;
        l.assigned=!l.assigned;return true;
    }
    boolean store(){
        Lab l=site.active;
        if(!l.ready||l.extra!=0||stored>=capacity())return false;
        stored++;l.clear();return true;
    }
    boolean retrieve(){
        Lab l=site.active;
        if(stored==0||l.build.locked()||l.pos[2]<0||l.complete())return false;
        stored--;l.ticks=160;l.ready=true;l.extra=0;return true;
    }
    String blocked(Tech t){
        if(known.contains(t))return "Unlocked";
        for(Tech need:t.needs)if(!known.contains(need))return "Requires "+need;
        if(points()<t.points)return "Need "+(t.points-points())+" more RP";
        if(!site.active.sandbox()&&site.active.cash<t.cost)return "Insufficient funds";
        return "";
    }
    boolean unlock(Tech t,int choice){
        if(!blocked(t).isEmpty()||choice!=t.answer)return false;
        progress-=20L*t.points;
        if(!site.active.sandbox())site.active.cash-=t.cost;
        known.add(t);return true;
    }
    void write(DataOutputStream out)throws IOException{
        out.writeLong(progress);out.writeInt(stored);out.writeInt(known.size());
        for(Tech t:known)out.writeUTF(t.name());
    }
    void read(DataInputStream in)throws IOException{
        progress=in.readLong();stored=in.readInt();int count=in.readInt();
        if(progress<0||stored<0||count<0||count>Tech.values().length)throw new IOException("Invalid research data");
        try{for(int i=0;i<count;i++)known.add(Tech.valueOf(in.readUTF()));}
        catch(IllegalArgumentException e){throw new IOException("Unknown technology",e);}
    }
}
