package com.tndmadman.chemstrap;

import java.awt.*;
import java.io.*;
import java.util.EnumMap;

/** Closed training vessel. Specific enthalpy in kJ/kg relative to ice at 0 °C. */
final class Thermal {
    static final double FUSION=334, CP=4.18, BOIL=FUSION+100*CP, VAPOR=BOIL+2257;
    static final int RED=0xe43c38,BLUE=0x246fe5;
    enum Device {
        PLATE("Lab hot plate",1200,1.05,0,105),
        MANTLE("Heating mantle",800,.74,0,105),
        HEATER("Industrial electric heater",9000,8.6,0,120),
        BOILER("Steam boiler",12000,10,0,110),
        EXCHANGER("Heat exchanger",100,0,-30,120),
        BATH("Water bath",1500,1.32,5,95),
        FRIDGE("Refrigeration unit",600,-1.1,-15,100),
        CHILLER("Industrial chiller",4000,-9,-30,100),
        TOWER("Cooling tower",900,-4,21,100);
        final String title;
        final int watts,min,max;
        final double kw;
        Device(String name,int w,double power,int min,int max){title=name;watts=w;kw=power;this.min=min;this.max=max;}
        public String toString(){return title;}
    }
    enum Material {
        GLASS("Glass",1.1), STEEL("Stainless steel",16), COPPER("Copper",390);
        final double k;final String name;
        Material(String name,double k){this.name=name;this.k=k;}
        public String toString(){return name;}
    }
    final EnumMap<Device,Integer> cells=new EnumMap<>(Device.class);
    Device selected=Device.PLATE;
    Material material=Material.STEEL;
    int target=60,insulation=50,partner=-1;
    boolean enabled,overlay=true;
    double h=liquid(21),input,ambient,deviceHeat;
    static double liquid(double t){return FUSION+t*CP;}
    static double at(double t){return t<0?t*2.1:t>100?VAPOR+(t-100)*2:liquid(t);}
    double temp(){
        if(h<0)return h/2.1;
        if(h<FUSION)return 0;
        if(h<BOIL)return (h-FUSION)/CP;
        return h<=VAPOR?100:100+(h-VAPOR)/2;
    }
    double ice(){return Math.min(1,Math.max(0,1-h/FUSION));}
    double steam(){return Math.min(1,Math.max(0,(h-BOIL)/(VAPOR-BOIL)));}
    double fluid(){return 1-ice()-steam();}
    boolean allLiquid(){return h>=FUSION&&h<=BOIL;}
    double condensedLiters(Lab l){
        return l.volume()*(ice()*1.09+fluid()*(1+.00035*(temp()-20)));
    }
    double conductance(){return 1/(.006/(material.k*.25)+.004)/1000;}
    int setpoint(){return Math.min(selected.max,Math.max(selected.min,target));}
    static boolean loaded(Lab l){return l.running||l.ready;}
    static double supply(Lab l){
        var room=l.build.room;
        return room==null||room.site==null?21:room.water.output(room.site.region).temp();
    }
    void fill(Lab l){h=liquid(supply(l));input=ambient=0;}
    void mix(Lab l){h=(2*h+liquid(supply(l)))/3;}
    boolean place(Lab l,Device d,int cell){
        Factory.Room room=l.build.room;
        if(cell<0||cell>=1024||!room.contains(cell)||cells.containsValue(cell))return false;
        Integer old=cells.put(d,cell);
        if(!room.plan(true)){if(old==null)cells.remove(d);else cells.put(d,old);return false;}
        selected=d;enabled=false;return true;
    }
    Lab peer(Lab l){
        var lines=l.build.room.lines;
        if(partner<0||partner>=lines.size())return null;
        Lab p=lines.get(partner);
        return p==l||!loaded(p)||p.automation.hardware.stopped?null:p;
    }
    double request(Lab l){
        if(!enabled||!cells.containsKey(selected)||!loaded(l)||l.automation.hardware.stopped)return 0;
        double delta=at(setpoint())-h;
        if(selected==Device.EXCHANGER){
            Lab p=peer(l);if(p==null)return 0;
            double k=2/(1/conductance()+1/p.thermal.conductance());
            double exchange=k*(p.thermal.temp()-temp());
            return delta*exchange>0?exchange:0;
        }
        if(delta*selected.kw<=0)return 0;
        double surface=selected==Device.TOWER?21:selected.kw>0?selected.max+35:selected.min-15;
        double capacity=conductance()*Math.abs(surface-temp());
        return Math.copySign(Math.min(Math.abs(selected.kw),capacity),delta);
    }
    int watts(Lab l){return request(l)==0?0:selected.watts;}
    static void tick(Factory.Room r,int steps){
        for(Lab l:r.lines){l.thermal.input=0;l.thermal.ambient=0;l.thermal.deviceHeat=0;}
        for(int i=0;i<steps;i++){
            for(Lab l:r.lines){
                Thermal t=l.thermal;
                if(!loaded(l))continue;
                if(r.power.online){
                    double q=t.request(l)/20;
                    if(q!=0){
                        double remaining=(at(t.setpoint())-t.h)*l.volume();
                        double heat=Math.copySign(Math.min(Math.abs(q),Math.abs(remaining)),q);
                        t.h+=heat/l.volume();t.input+=heat;t.deviceHeat+=heat;
                        if(t.selected==Device.EXCHANGER){
                            Lab p=t.peer(l);p.thermal.h-=heat/p.volume();p.thermal.input-=heat;
                        }
                    }
                }
            }
            for(Lab l:r.lines)if(loaded(l)){
                Thermal t=l.thermal;
                double heat=(21-t.temp())*.006*(1-t.insulation/100.)/20;
                t.h+=heat/l.volume();t.ambient+=heat;
            }
        }
        for(Lab l:r.lines){l.thermal.input*=20./steps;l.thermal.ambient*=20./steps;}
    }
    void write(DataOutputStream out)throws IOException{
        out.writeDouble(h);out.writeUTF(selected.name());out.writeUTF(material.name());
        out.writeInt(target);out.writeInt(insulation);out.writeInt(partner);out.writeBoolean(enabled);out.writeBoolean(overlay);
        out.writeInt(cells.size());for(var e:cells.entrySet()){out.writeUTF(e.getKey().name());out.writeInt(e.getValue());}
    }
    void read(DataInputStream in,int lines)throws IOException{
        try{
            h=in.readDouble();selected=Device.valueOf(in.readUTF());material=Material.valueOf(in.readUTF());
            target=in.readInt();insulation=in.readInt();partner=in.readInt();enabled=in.readBoolean();overlay=in.readBoolean();
            int n=in.readInt();
            if(!Double.isFinite(h)||h<at(-40)||h>at(130)||target< -30||target>120||insulation<0||insulation>100||
                partner< -1||partner>=lines||n<0||n>Device.values().length)throw new IOException("Invalid thermal state");
            for(int i=0;i<n;i++)if(cells.put(Device.valueOf(in.readUTF()),in.readInt())!=null)throw new IOException("Duplicate thermal device");
            if(enabled&&!cells.containsKey(selected))throw new IOException("Missing thermal device");
        }catch(IllegalArgumentException ex){throw new IOException("Unknown thermal device",ex);}
    }
    static void trace(Graphics2D g,int x,int y,int receiver,double heat){
        if(receiver<0||heat==0)return;
        int dx=Hardware.x(receiver),dy=Hardware.y(receiver);
        int bend=y+(dy>=y?1:-1)*(heat>0?50:40);
        int lane=dx+(heat>0?51:-51);
        g.setColor(new Color(heat>0?RED:BLUE));
        g.setStroke(new BasicStroke(6,1,1));
        g.drawPolyline(new int[]{x,x,lane,lane,dx},new int[]{y,bend,bend,dy,dy},5);
        g.drawOval(dx-39,dy-39,78,78);
    }
    void draw(App app,Lab l){
        if(cells.isEmpty())return;
        Graphics2D g=(Graphics2D)app.g.create();
        for(var e:cells.entrySet()){
            int x=Hardware.x(e.getValue()),y=Hardware.y(e.getValue());
            Device d=e.getKey();
            boolean live=selected==d&&enabled&&loaded(l)&&!l.automation.hardware.stopped&&l.build.room.power.online;
            Color color=new Color(live&&deviceHeat!=0?(deviceHeat>0?RED:BLUE):0x667783);
            if(overlay&&live&&deviceHeat!=0){
                trace(g,x,y,l.pos[2],deviceHeat);
                if(d==Device.EXCHANGER&&peer(l)!=null)trace(g,x+18,y,peer(l).pos[2],-deviceHeat);
                g.setColor(color);g.setStroke(new BasicStroke(5));g.drawRoundRect(x-37,y-37,74,74,14,14);
            }
            g.setPaint(new GradientPaint(x-35,y,new Color(0x78858c),x,y,Color.WHITE,true));
            g.fillRoundRect(x-35,y-35,70,70,12,12);
            g.setColor(new Color(0x223038));g.fillRoundRect(x-30,y-30,60,60,9,9);
            g.setColor(overlay?color:Color.LIGHT_GRAY);g.setStroke(new BasicStroke(3));
            switch(d){
                case TOWER,FRIDGE,CHILLER -> {
                    g.drawOval(x-17,y-27,34,34);
                    for(int i=0;i<4;i++)g.fillArc(x-14,y-24,28,28,i*90+(live?(int)(l.automation.wattTicks/150%90):0),48);
                }
                case PLATE,MANTLE,BOILER -> {for(int i=6;i<20;i+=6)g.drawOval(x-i,y-10-i,2*i,2*i);}
                default -> {for(int i=-20;i<=20;i+=8)g.drawLine(x+i,y-24,x+i,y+4);}
            }
            g.setColor(Color.WHITE);g.setFont(new Font("SansSerif",Font.BOLD,9));
            String tag=d==Device.EXCHANGER?"EXCH":d.name();
            g.drawString(tag,x-g.getFontMetrics().stringWidth(tag)/2,y+22);
        }
        g.dispose();
    }
}
