package com.tndmadman.chemstrap;

import java.awt.*;
import java.awt.geom.Path2D;

/** Right-hand service bay, outside the construction grid. */
final class ResearchBench {
    static String model(Research.Station station){
        return switch(station){
            case NONE -> "";
            case BASIC -> "Aster B10";
            case PRECISION -> "Caldera P20";
            case ADVANCED -> "Veyra S40";
        };
    }

    static void draw(Graphics2D source, Factory.Room room, int ticks){
        if(room.station==Research.Station.NONE)return;
        double scale=Math.min(room.width/32.,room.height/32.);
        Graphics2D g=(Graphics2D)source.create();
        g.translate(room.width*44.7-130*scale,-room.height*23.-220*scale);
        g.scale(scale,scale);
        if(g.hitClip(-5,-5,280,465))paint(g,room.station,ticks);
        g.dispose();
    }

    static void panel(Graphics2D g,int x,int y,int w,int h,int rgb){
        g.setColor(new Color(rgb));g.fillRoundRect(x,y,w,h,8,8);
    }

    static void paint(Graphics2D g, Research.Station station,int ticks){
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        boolean basic=station==Research.Station.BASIC, industrial=station==Research.Station.ADVANCED;
        int trim=basic?0x246c77:industrial?0xc47c2b:0x294b86;
        int shell=basic?0xece6d6:industrial?0x46535c:0xe2e9ee;
        g.setColor(new Color(0,0,0,65));g.fillRoundRect(7,10,260,440,16,16);
        panel(g,0,0,260,440,0x44535b);
        g.setPaint(new GradientPaint(0,0,new Color(0xa2aeaf),65,8,new Color(0xe2e7e4),true));
        g.fillRoundRect(4,4,252,430,13,13);
        int rim=basic?27:industrial?9:17;
        panel(g,rim,16,260-2*rim,303,0x324148);
        panel(g,rim+3,19,254-2*rim,293,shell);
        panel(g,rim+3,19,254-2*rim,13,trim);
        panel(g,51,40,158,26,0xf5f6f3);
        g.setColor(new Color(0x25323b));g.setFont(new Font("SansSerif",Font.BOLD,17));
        g.drawString(model(station),63,59);
        if(industrial){
            for(int y=80;y<225;y+=12)
                for(int x:new int[]{19,215})panel(g,x,y,26,6,0x202d32);
        }
        int radius=basic?52:industrial?79:68;
        g.setPaint(new GradientPaint(70,90,Color.WHITE,180,210,new Color(0x707e84)));
        g.fillOval(130-radius,151-radius,2*radius,2*radius);
        g.setColor(new Color(0x23353d));g.fillOval(136-radius,157-radius,2*radius-12,2*radius-12);
        int count=station.efficiency*3+3;
        for(int i=0;i<count;i++){
            double angle=2*Math.PI*(i/(double)count+ticks/100.);
            vial(g,130+(int)((radius-22)*Math.cos(angle)),151+(int)((radius-22)*Math.sin(angle)));
        }
        g.setColor(new Color(0xb3c0c4));g.fillOval(116,137,28,28);
        panel(g,120,148,20,6,trim);
        panel(g,37,239,186,62,0x19292e);
        panel(g,44,245,130,50,0x0a3b46);
        Path2D trace=new Path2D.Double();
        for(int x=0;x<120;x++){
            double y=285-28*Math.exp(-Math.pow((x-47)/7.,2))-16*Math.exp(-Math.pow((x-91)/10.,2));
            if(x==0)trace.moveTo(49+x,y);else trace.lineTo(49+x,y);
        }
        g.setColor(new Color(0x79e1db));g.setStroke(new BasicStroke(2));g.draw(trace);
        g.drawLine(49+ticks%120,248,49+ticks%120,291);
        g.setColor(new Color(0x46aeff));g.fillOval(188,248,18,18);
        panel(g,182,274,30,18,0x85949c);
        panel(g,14,332,139,89,0x495e65);
        for(int x=33;x<150;x+=33)for(int y=349;y<420;y+=27)vial(g,x,y);
        for(int i=0;i<2;i++){
            int x=165+i*39,y=industrial?339:355;
            g.setColor(new Color(0x719099));g.fillOval(x,y,35,35);
            g.setColor(new Color(0xe6f6fa));g.fillOval(x+2,y+2,31,31);
            g.setColor(new Color(0xb5ced4));g.fillOval(x+6,y+6,23,23);
            g.setColor(Color.WHITE);g.drawArc(x+4,y+4,27,27,60,98);
        }
        if(industrial)for(int y=386;y<420;y+=10)panel(g,162,y,82,5,0x455459);
    }

    static void vial(Graphics2D g,int x,int y){
        g.setColor(new Color(0x99aeb4));g.fillOval(x-10,y-10,20,20);
        g.setColor(new Color(0xe3f3f5));g.fillOval(x-8,y-8,16,16);
        g.setColor(new Color(0x8fafb7));g.fillOval(x-6,y-6,12,12);
        g.setColor(Color.WHITE);g.fillOval(x-5,y-5,5,5);
    }
}
