package com.tndmadman.chemstrap;

import java.awt.*;
import java.awt.geom.*;
import java.util.Locale;

final class Instruments {
    enum State {
        IDLE(0xffffff), RUNNING(0x148aff), WARNING(0xff8a10), FAULT(0xf42936), CRITICAL(0xf42936);
        final int rgb;
        State(int rgb){this.rgb=rgb;}
    }
    static State state(Lab l,int n){
        if(l==null||l.pos[n]<0)return State.IDLE;
        if((l.build.room!=null&&!l.build.room.power.online)||l.automation.hardware.stopped)return State.FAULT;
        if(l.assigned&&n==1&&l.speed>0)return State.RUNNING;
        if(l.running&&!l.connected())return State.FAULT;
        if((n<2&&!l.linked[n])||(n>0&&!l.linked[n-1]))return State.WARNING;
        if(n==2&&l.ready&&l.extra!=l.target())return State.WARNING;
        return l.running&&l.speed>0?State.RUNNING:State.IDLE;
    }
    static boolean lit(State state,int frame){return state!=State.CRITICAL||frame%20<10;}
    static void lamp(Graphics2D g,int x,int y,int radius,State state,int frame){
        Color c=new Color(state.rgb);
        if(!lit(state,frame))c=new Color(88,19,24);
        g.setColor(new Color(32,44,47));g.fillOval(x-radius-2,y-radius-2,2*radius+4,2*radius+4);
        g.setPaint(new RadialGradientPaint(x-radius*.25f,y-radius*.32f,radius*1.4f,
            new float[]{0,.32f,.68f,1},new Color[]{lit(state,frame)?Color.WHITE:c,c,c.darker(),c.darker().darker()}));
        g.fillOval(x-radius,y-radius,2*radius,2*radius);
    }
    static void glass(App a,int n){
        Graphics2D g=a.g;
        Color rim=n==0?new Color(107,221,170,130):new Color(196,235,255,140);
        g.setPaint(new RadialGradientPaint(0,0,21,new float[]{0,.72f,.92f,1},
            new Color[]{new Color(255,255,255,0),new Color(255,255,255,12),rim,new Color(24,64,67,120)}));
        g.fillOval(-21,-21,42,42);
        g.setColor(new Color(255,255,255,140));g.fillOval(-15,-13,4,15);
        for(int k=-12;k<=12;k+=4)a.box(10,k,k%8==0?8:4,1,0xffffff,0);
    }
    static void dial(App a,int x,int y,boolean running){
        Graphics2D g=a.g;
        for(int r:new int[]{50,46,42}){
            g.setColor(new Color(r==50?0x38464b:r==46?0x9ba7ab:0xfffdf0));g.fillOval(x-r,y-r,r*2,r*2);
        }
        for(int i=0;i<=20;i++){
            double t=Math.toRadians(150+i*12);
            int r=i%5==0?29:34;
            g.setColor(Color.DARK_GRAY);g.draw(new Line2D.Double(x+r*Math.cos(t),y+r*Math.sin(t),x+39*Math.cos(t),y+39*Math.sin(t)));
        }
        double angle=Math.toRadians(150+Automation.Sensor.PRESSURE.read(a.lab)*1.2);
        g.setStroke(new BasicStroke(3));g.setColor(new Color(0xb83b2e));
        g.draw(new Line2D.Double(x,y,x+33*Math.cos(angle),y+33*Math.sin(angle)));g.setStroke(new BasicStroke(1));
        a.box(x-4,y-4,8,8,0x263436,8);a.txt("bar",x-10,y+19,12,App.INK);
    }
    static void panel(App a){
        int n=a.inspect;
        Lab l=a.lab;
        Graphics2D g=a.g;
        boolean run=l.running&&l.speed>0;
        State status=a.testFrames>0?State.values()[(100-a.testFrames)/20]:state(l,n);
        a.plate(38,143,874,572);
        a.txt("CHEMSTRAP   /   "+Lab.TOOLS[n].toUpperCase(Locale.ROOT),72,191,23,App.INK);
        a.button("Close",786,162,92,38,false,a::cancel);
        a.box(71,219,374,362,0x293e45,14);
        a.machine(257,398,n,4.5,a.fill(n),false);
        a.box(75,596,367,70,0x506066,6);
        a.box(78,599,361,64,0xd3d9d9,4);
        a.txt("CHEMSTRAP  •  PROCESS EQUIPMENT",98,623,15,App.INK);
        a.txt("S/N   CS-G01-00"+(n+1),98,649,18,App.INK);
        for(int x:new int[]{86,430})for(int y:new int[]{607,655})a.box(x,y,5,5,0x54616a,5);
        lamp(g,498,242,16,status,a.testFrames);
        a.txt((a.testFrames>0?"LAMP TEST   /   ":"")+status,528,249,19,App.INK);
        a.txt("Pressure",486,298,16,App.MUTED);dial(a,522,363,run);
        a.txt("Temperature",625,298,16,App.MUTED);
        a.box(622,311,247,62,0x17292c,8);
        a.txt(String.format(Locale.ROOT,"%.1f °C",Thermal.loaded(l)?l.thermal.temp():21.),642,352,30,0x96f9c8);
        a.txt(Automation.Sensor.PRESSURE.read(l)+" kPa gauge   /   Simulated",622,398,15,App.MUTED);
        String note=switch(n){
            case 0->"Green-edged glass   /   2 L feed";
            case 1->"Pleated filter   /   "+l.grit+" g grit captured";
            default->"Clear glass   /   "+String.format(Locale.ROOT,"%.2f L collected",3*a.fill(n));
        };
        a.txt(note,480,453,17,App.INK);
        a.box(479,470,394,37,0xffd37b,4);
        a.txt("CAUTION   /   Moving equipment",495,494,16,App.INK);
        a.box(480,528,200,43,0x34454b,6);
        a.box(488,536,54,27,0x101e24,5);
        int toggle=l.speed==0?491:516;
        a.box(toggle,539,23,21,l.speed==0?0xd0d6d8:App.GREEN,3);
        for(int k=6;k<20;k+=5)a.box(toggle+k,542,1,15,0x516966,0);
        a.txt(l.speed==0?"Resume":"Pause",558,555,16,0xffffff);
        a.hits.add(new App.Hit(new Rectangle(480,528,200,43),a::pause));
        a.button(a.testFrames>0?"Stop test":"Lamp test",692,528,177,43,false,()->a.testFrames=a.testFrames>0?0:100);
        // Amber glass for a light-sensitive reference sample.
        a.box(486,601,25,12,0x263536,3);
        g.setPaint(new GradientPaint(481,0,new Color(0x562510),499,0,new Color(0xcf7418),true));
        g.fillRoundRect(481,613,35,47,13,13);
        a.box(487,617,4,33,0xffc872,4);
        a.txt("Amber reference vial",532,628,17,App.INK);
        a.txt("For light-sensitive samples",532,651,15,App.MUTED);
    }
}
