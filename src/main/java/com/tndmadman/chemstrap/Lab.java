package com.tndmadman.chemstrap;

import java.io.*;
import java.nio.file.*;
import java.util.*;

final class Lab {
    static final String[] TOOLS={"Feed tank","Filter","Receiver"};
    static final int[] SPEED={0,1,2,5,10};
    final Thermal thermal=new Thermal();
    final Automation automation=new Automation();
    final Construction build=new Construction(this);
    final int[] pos={-1,-1,-1};
    final boolean[] linked=new boolean[2];
    enum Pipe {
        STEEL("Stainless steel",0xaab9bf), COPPER("Copper",0xc47748),
        PVC("White PVC",0xf3f4ef), GLASS("Glass",0xbbe3ea);
        final String title;
        final int rgb;
        Pipe(String title,int rgb){this.title=title;this.rgb=rgb;}
        public String toString(){return title;}
    }
    final Pipe[] pipes={Pipe.STEEL,Pipe.STEEL};
    final int[] tint={-1,-1};
    enum Wall { Painted, Ceramic, Steel, Concrete, Brick }
    Wall wall=Wall.Painted;
    int wallColor=0xeceff1;
    final String mode;
    int cash, sold, grit, ticks, speed=1, extra;
    boolean running, ready, assigned;
    int fraction;
    int batchCost(){return build.room==null?20:build.room.cost();}
    Lab(String mode,int cash){this.mode=mode;this.cash=cash;}
    boolean sandbox(){return mode.equals("Sandbox");}
    boolean complete(){return mode.equals("Campaign") && sold>=3;}
    int target(){return (sold/3)%2==0?0:1;}
    int volume(){return 2+extra;}
    int price(){return 120+target()*30+(build.room==null||build.room.site==null?0:build.room.site.research.bonuses[2]);}
    boolean connected(){return linked[0] && linked[1];}
    void auto(){for(int i=0;i<2;i++) linked[i]=pos[i]>=0 && pos[i+1]>=0;}
    int at(int cell){return build.at(cell);}
    boolean place(int tool,int cell){
        if(assigned||running||ready||cell<0||cell>=Construction.CELLS||at(cell)>=0)return false;
        pos[tool]=cell;
        if(tool!=2)linked[0]=false;
        if(tool!=0)linked[1]=false;
        return true;
    }
    private void useWater(int liters){
        automation.water+=liters;
        if(build.room!=null&&build.room.site!=null){
            Factory site=build.room.site;
            int used=(int)Math.min(liters*1000,Stock.volume(site,Stock.Content.WATER,false));
            if(used>0)Stock.transfer(site,Stock.Content.WATER,-used);
            build.room.water.drawWater(site,liters-used/1000.);
        }
    }
    boolean start(){
        if((build.room!=null&&(!build.room.water.supply||!build.room.power.available()))||automation.hardware.stopped||assigned||!connected()||ready||running||complete()||(!sandbox()&&cash<batchCost()))return false;
        if(!sandbox())cash-=batchCost();
        useWater(2);thermal.fill(this);ticks=0;extra=0;running=true;return true;
    }
    void step(){
        if(running && ++ticks==160){running=false;ready=true;grit+=5;}
    }
    boolean dilute(){
        if((build.room!=null&&(!build.room.water.supply||!build.room.power.available()))||automation.hardware.stopped||!thermal.allLiquid()||!ready||extra!=0)return false;
        useWater(1);thermal.mix(this);extra=1;return true;
    }
    boolean ship(){
        if(automation.hardware.stopped||!thermal.allLiquid()||!ready||extra!=target())return false;
        if(!sandbox())cash+=price();
        sold++;clear();return true;
    }
    void clear(){ready=false;ticks=0;extra=0;}
    void save(Path p)throws IOException{
        Files.createDirectories(p.getParent());
        Path temp=Files.createTempFile(p.getParent(),"lab",".tmp");
        try(DataOutputStream d=new DataOutputStream(Files.newOutputStream(temp))){
            write(d);
        }
        backup(p,temp);
    }
    static void backup(Path p,Path temp)throws IOException{
        if(Files.exists(p))Files.copy(p,Path.of(p+".bak"),StandardCopyOption.REPLACE_EXISTING);
        Files.move(temp,p,StandardCopyOption.REPLACE_EXISTING);
    }
    void write(DataOutputStream d)throws IOException{
            d.writeUTF("ChemStrap-5");d.writeUTF(mode);
            for(int n:pos)d.writeInt(n);
            for(boolean b:linked)d.writeBoolean(b);
            for(int n:new int[]{cash,sold,grit,ticks,speed,extra})d.writeInt(n);
            d.writeBoolean(running);d.writeBoolean(ready);
            for(int i=0;i<2;i++){d.writeUTF(pipes[i].name());d.writeInt(tint[i]);}
            d.writeUTF(wall.name());d.writeInt(wallColor);build.write(d);
    }
    static Lab load(Path p)throws IOException{
        try(DataInputStream d=new DataInputStream(Files.newInputStream(p))){
            return read(d,d.readUTF());
        }
    }
    static Lab read(DataInputStream d,String version)throws IOException{

            if(!"ChemStrap-1".equals(version)&&!"ChemStrap-2".equals(version)&&!"ChemStrap-3".equals(version)&&!"ChemStrap-4".equals(version)&&!"ChemStrap-5".equals(version))throw new IOException("Unknown save version");
            Lab l=new Lab(d.readUTF(),0);
            for(int i=0;i<3;i++)l.pos[i]=d.readInt();
            for(int i=0;i<2;i++)l.linked[i]=d.readBoolean();
            l.cash=d.readInt();l.sold=d.readInt();l.grit=d.readInt();
            l.ticks=d.readInt();l.speed=d.readInt();l.extra=d.readInt();
            l.running=d.readBoolean();l.ready=d.readBoolean();
            if(!version.equals("ChemStrap-1"))for(int i=0;i<2;i++){
                try{l.pipes[i]=Pipe.valueOf(d.readUTF());}
                catch(IllegalArgumentException ex){throw new IOException("Invalid pipe material",ex);}
                l.tint[i]=d.readInt();
                if(l.tint[i]<-1||l.tint[i]>0xffffff)throw new IOException("Invalid pipe color");
            }
            if(version.equals("ChemStrap-3")||version.equals("ChemStrap-4")||version.equals("ChemStrap-5")){
                try{l.wall=Wall.valueOf(d.readUTF());}
                catch(IllegalArgumentException ex){throw new IOException("Invalid wall finish",ex);}
                l.wallColor=d.readInt();
                if(l.wallColor<0||l.wallColor>0xffffff)throw new IOException("Invalid wall color");
            }
            if(l.speed<0||l.speed>=5||l.ticks<0||l.ticks>160||l.sold<0||l.extra<0||l.extra>1)
                throw new IOException("Invalid save data");
            for(int n:l.pos)if(n< -1||n>=Construction.CELLS)throw new IOException("Invalid placement");
            if(version.equals("ChemStrap-4")||version.equals("ChemStrap-5"))l.build.read(d);
            else{
                for(int i=0;i<3;i++)if(l.pos[i]>=0)l.build.heights[i]=1;
                if(!l.build.valid())l.build.layers[1]=Construction.Layer.SHALLOW;
                if(!l.build.valid())l.build.layers[0]=Construction.Layer.DEEP;
            }
            if(!version.equals("ChemStrap-5"))l.build.migrate();
            if(!l.build.valid())throw new IOException("Invalid layout or blocked route");
            return l;
    }
}
