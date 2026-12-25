package com.tndmadman.chemstrap;

import java.awt.*;
import static com.tndmadman.chemstrap.PowerPanel.fmt;
import static com.tndmadman.chemstrap.Gas.Part;
import static com.tndmadman.chemstrap.GasPanel.*;
import static com.tndmadman.chemstrap.Hardware.x;
import static com.tndmadman.chemstrap.Hardware.y;

final class GasDrawing {
    static void pipe(Graphics2D g,Gas gas,Part from,Part to,int rgb,String text,int offset){
        if(!gas.has(from)||!gas.has(to))return;
        int a=gas.cells.get(from),b=gas.cells.get(to);
        int ax=x(a)+offset,ay=y(a)+offset,bx=x(b)+offset,by=y(b)+offset;
        int[] xs={ax,bx,bx},ys={ay,ay,by};
        g.setStroke(new BasicStroke(14,1,1));g.setColor(new Color(0x34424b));g.drawPolyline(xs,ys,3);
        g.setStroke(new BasicStroke(10,1,1));g.setColor(new Color(rgb));g.drawPolyline(xs,ys,3);
        g.setStroke(new BasicStroke(2));g.setColor(new Color(255,255,255,110));g.drawPolyline(xs,ys,3);
        boolean horizontal=Math.abs(ax-bx)>=Math.abs(ay-by);
        Graphics2D label=(Graphics2D)g.create();
        label.translate(horizontal?(ax+bx)/2:bx,horizontal?ay:(ay+by)/2);
        if(!horizontal)label.rotate(-Math.PI/2);
        boolean forward=horizontal?bx>ax:by<ay;
        label.setFont(new Font("SansSerif",Font.BOLD,10));
        String s=forward?text+" →":"← "+text;
        if(Math.max(Math.abs(ax-bx),Math.abs(ay-by))<130)s=forward?"→":"←";
        int w=label.getFontMetrics().stringWidth(s);
        label.setColor(new Color(0x17222a));label.fillRoundRect(-w/2-4,-8,w+8,16,5,5);
        label.setColor(Color.WHITE);label.drawString(s,-w/2,4);label.dispose();
    }
    static void draw(App a,Gas gas){
        if(gas.cells.isEmpty())return;
        Graphics2D g=(Graphics2D)a.g.create();
        Part out=gas.has(Part.METER)?Part.METER:Part.CHAMBER;
        Part inlet=gas.has(Part.REGULATOR)?Part.REGULATOR:out;
        pipe(g,gas,Part.COMPRESSOR,Part.TANK,AIR,"AIR",-14);
        pipe(g,gas,Part.TANK,inlet,AIR,"AIR",-14);
        pipe(g,gas,Part.CYLINDER,inlet,GENERAL,gas.species==1?"He":"CO₂",0);
        pipe(g,gas,Part.REGULATOR,out,GENERAL,"GAS",0);
        pipe(g,gas,Part.METER,Part.CHAMBER,GENERAL,"GAS",0);
        pipe(g,gas,Part.CHAMBER,Part.VACUUM,VAC,"VAC",15);
        pipe(g,gas,Part.CHAMBER,Part.VENT,GENERAL,"EXH",0);
        pipe(g,gas,Part.CHAMBER,Part.SCRUBBER,GENERAL,"CO₂", -15);
        for(var e:gas.cells.entrySet()){
            int x=x(e.getValue()),y=y(e.getValue());Part p=e.getKey();
            int rgb=switch(p){case VACUUM->VAC;case COMPRESSOR,TANK->AIR;default->GENERAL;};
            g.setPaint(new GradientPaint(x-35,y,new Color(0x88989f),x,y,Color.WHITE,true));
            g.fillRoundRect(x-35,y-35,70,70,12,12);g.setStroke(new BasicStroke(3));
            g.setColor(new Color(0x1d303a));g.fillRoundRect(x-30,y-30,60,60,8,8);
            g.setColor(new Color(rgb));
            switch(p){
                case CYLINDER,TANK,SCRUBBER -> {
                    for(int i=-1;i<=1;i++){g.fillRoundRect(x+16*i-6,y-23,12,29,9,9);g.fillRect(x+16*i-3,y-27,6,6);}
                }
                case VENT,VACUUM,COMPRESSOR -> {
                    g.drawOval(x-16,y-26,32,32);
                    for(int i=0;i<4;i++)g.fillArc(x-13,y-23,26,26,i*90,50);
                }
                case REGULATOR,CHAMBER -> {
                    g.drawOval(x-16,y-26,32,32);
                    double angle=gas.pressure()/300*4.7-3.9;
                    g.drawLine(x,y-10,x+(int)(12*Math.cos(angle)),y-10+(int)(12*Math.sin(angle)));
                }
                case METER -> {g.setFont(new Font("Monospaced",Font.BOLD,12));g.drawString(fmt("%.3f",gas.flow),x-18,y-6);}
            }
            g.setFont(new Font("SansSerif",Font.BOLD,10));g.setColor(Color.WHITE);
            String tag=p==Part.CYLINDER&&gas.cylinder>0?(gas.species==1?"He":"CO₂"):p.tag;
            g.drawString(tag,x-g.getFontMetrics().stringWidth(tag)/2,y+22);
        }
        g.dispose();
    }
}
