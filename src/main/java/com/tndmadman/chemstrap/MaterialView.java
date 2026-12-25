package com.tndmadman.chemstrap;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.util.Set;

final class MaterialView extends JPanel {
    final String name,kind;
    double angle=.18,tilt=.1;
    static final Set<String> DIATOMIC=Set.of("Hydrogen","Oxygen","Nitrogen","Chlorine","Fluorine","Iodine","Bromine");
    static String extra(String name){
        String mass=switch(name){
            case "Water"->"18.015";case "Sodium chloride"->"58.44";case "Sucrose"->"342.30";
            case "Carbon dioxide"->"44.01";case "Calcite","Calcium carbonate"->"100.09";
            case "Sodium bicarbonate"->"84.01";case "Quartz"->"60.08";case "Hematite"->"159.69";
            case "Magnetite"->"231.53";case "Gypsum"->"172.17";case "Alumina"->"101.96";
            default->"";
        };
        String text=switch(name){
            case "Water"->"At 1 atm, pure water freezes near 0 °C and boils near 100 °C. Ice is less dense than liquid water.";
            case "Carbon dioxide"->"At ordinary atmospheric pressure, dry ice changes directly to gas. Its triple point is near 216.58 K and 5.18 bar.";
            case "Sodium chloride"->"The formula gives the ion ratio in a crystal, not an isolated molecule.";
            case "Quartz"->"Silicon and oxygen form a continuous lattice. The formula gives their ratio.";
            case "Oxygen"->"Discovery • Scheele and Priestley independently studied oxygen in the 1770s. Lavoisier later explained its role in combustion.";
            case "Helium"->"Discovery • A line in sunlight revealed helium in 1868 before it was identified on Earth.";
            case "Hydrogen"->"Discovery • Henry Cavendish distinguished hydrogen as a gas in 1766.";
            case "Copper","Gold","Silver","Iron","Carbon"->"History • Known since antiquity.";
            case "Steel","Brass","Concrete","Glass","Bauxite"->"Composition varies. There is no single molar mass for this material.";
            default->"";
        };
        return (mass.isEmpty()?"":"\nApprox. molar mass   "+mass+" g/mol")+(text.isEmpty()?"":"\n\n"+text);
    }
    static void addTabs(JTabbedPane tabs,String name,String symbol,int z){
        if(z<=118&&DIATOMIC.contains(name)||z==119||z==122)tabs.addTab("Model",new MaterialView(name,"Model"));
        if(z==119||z==122)tabs.addTab("Phases",new MaterialView(name,"Phases"));
        if(z==8)tabs.addTab("Hazards",new MaterialView(name,"Hazards"));
        if(Set.of(13,26,29,47,79,119,120).contains(z))tabs.addTab("Sample",new MaterialView(name,"Sample"));
    }
    MaterialView(String n,String k){
        name=n;kind=k;setBackground(Color.WHITE);
        if(k.equals("Model")){
            setCursor(Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR));
            MouseAdapter mouse=new MouseAdapter(){
                int x,y;
                public void mousePressed(MouseEvent e){x=e.getX();y=e.getY();}
                public void mouseDragged(MouseEvent e){
                    angle+=(e.getX()-x)*.014;tilt+=(e.getY()-y)*.014;x=e.getX();y=e.getY();repaint();
                }
            };
            addMouseListener(mouse);addMouseMotionListener(mouse);
        }
    }
    static void text(Graphics2D g,String s,int x,int y){g.setColor(new Color(App.INK));g.drawString(s,x,y);}
    static void sphere(Graphics2D g,int x,int y,int r,int rgb){
        Color c=new Color(rgb);
        g.setPaint(new RadialGradientPaint(x-r*.32f,y-r*.38f,r*1.5f,new float[]{0,.35f,.86f,1},
                new Color[]{Color.WHITE,c,c.darker(),c.darker().darker()}));
        g.fillOval(x-r,y-r,2*r,2*r);g.setColor(new Color(0,0,0,68));g.drawOval(x-r,y-r,2*r,2*r);
    }
    void model(Graphics2D g){
        boolean water=name.equals("Water"),co=name.equals("Carbon dioxide");
        int rgb=switch(name){case "Nitrogen"->0x3861ce;case "Chlorine"->0x61bd47;case "Hydrogen","Water"->0xf6f6f6;case "Fluorine"->0x98d868;case "Bromine"->0x933a20;case "Iodine"->0x8049ae;default->0xed4441;};
        int r=water?24:32;
        int offset=water?55:0,span=water?71:co?89:42;
        int[][] points=new int[3][];
        for(int i=-1;i<=1;i++){
            double x=i*span*Math.cos(angle),depth=i*span*Math.sin(angle),y=i==0?0:offset;
            points[i+1]=new int[]{150+(int)x,150+(int)(y*Math.cos(tilt)-depth*Math.sin(tilt)),(int)(depth*Math.cos(tilt)+y*Math.sin(tilt)),i};
        }
        g.setColor(Color.GRAY);g.setStroke(new BasicStroke(13,1,1));
        for(int[] p:points)g.drawLine(150,150,p[0],p[1]);
        g.setStroke(new BasicStroke(1));
        java.util.Arrays.sort(points,java.util.Comparator.comparingInt(p->p[2]));
        for(int[] p:points)if(p[3]!=0||water||co)sphere(g,p[0],p[1],p[3]==0?35:r,p[3]==0?(water?0xed4441:0x53585d):rgb);
        text(g,"Drag to rotate",20,300);
        text(g,water?"H₂O   •   Bent, approximately 104.5°":co?"CO₂   •   Linear, 180°":name+"   •   Diatomic molecule",20,330);
        text(g,"Model colors identify atoms.",20,364);
        text(g,"Sizes and bonds are schematic.",20,385);
    }
    void phases(Graphics2D g){
        boolean water=name.equals("Water");
        text(g,"Pressure ↑",20,40);text(g,"Temperature →",145,303);
        g.setColor(Color.GRAY);g.drawLine(36,56,36,274);g.drawLine(36,274,279,274);
        g.setColor(new Color(0x126347));g.setStroke(new BasicStroke(2));
        g.draw(new QuadCurve2D.Double(39,265,91,250,124,209));
        g.drawLine(124,209,water?105:152,57);
        g.draw(new QuadCurve2D.Double(124,209,225,179,248,88));
        g.fillOval(119,204,10,10);g.fillOval(243,83,10,10);
        text(g,"Solid",50,157);text(g,"Liquid",159,135);text(g,"Gas",184,236);
        text(g,"Triple point",44,201);text(g,"Critical point",180,75);
        text(g,"Schematic • axes not to scale",18,338);
        text(g,water?"Pressure favors liquid over ordinary ice.":"Liquid CO₂ needs pressure above",18,367);
        if(!water)text(g,"the triple-point pressure.",18,388);
    }
    void hazards(Graphics2D g){
        text(g,"Compressed oxygen only",20,42);
        for(int x:new int[]{82,217}){
            g.setColor(new Color(0xd32225));g.setStroke(new BasicStroke(5));
            g.drawPolygon(new int[]{x,x+55,x,x-55},new int[]{58,113,168,113},4);
        }
        g.setColor(Color.BLACK);g.setStroke(new BasicStroke(4));g.drawOval(67,105,30,30);g.drawLine(60,138,104,138);
        g.fillPolygon(new int[]{70,65,77,75,88,93,98,96,88,83,79},new int[]{110,88,98,73,92,83,100,110,105,96,104},11);
        g.rotate(-.38,217,113);g.fillRoundRect(188,104,51,18,9,9);g.fillRect(237,109,9,8);g.rotate(.38,217,113);
        text(g,"Oxidizer",53,193);text(g,"Gas under pressure",151,193);
        text(g,"H270   May intensify fire.",15,246);text(g,"H280   Heating can rupture the vessel.",15,274);
        text(g,"Educational examples only.",15,326);text(g,"Check the product safety data sheet.",15,351);
    }
    void sample(Graphics2D g){
        int c=switch(name){case "Gold"->0xe9b935;case "Copper"->0xc4754b;case "Iron"->0x889096;default->0xcfd6db;};
        g.setColor(new Color(0xe6ebeb));g.fillOval(33,202,234,33);
        if(name.equals("Water")){
            g.setColor(new Color(225,241,245));g.fillRoundRect(84,125,132,95,24,24);
            g.setColor(new Color(112,145,152));g.drawRoundRect(84,68,132,152,22,22);g.drawOval(84,119,132,12);
            g.setColor(Color.WHITE);g.fillRoundRect(100,134,7,71,5,5);
        }else if(name.equals("Sodium chloride")){
            java.util.Random r=new java.util.Random(2);
            for(int i=0;i<120;i++){
                int x=60+r.nextInt(169),y=127+Math.abs(x-145)/2+r.nextInt(53);
                g.setColor(new Color(0xb9c4ca));g.fillRect(x,y,14,14);
                g.setColor(Color.WHITE);g.fillRect(x,y,12,11);
            }
        }else{
            Color b=new Color(c);
            g.setPaint(new GradientPaint(47,168,b,203,139,b.brighter(),true));
            g.fillPolygon(new int[]{39,93,261,209},new int[]{157,90,90,157},4);
            g.setPaint(new GradientPaint(40,157,b.darker(),125,200,b,true));g.fillRect(39,157,170,55);
            g.setColor(b.darker());g.fillPolygon(new int[]{209,261,261,209},new int[]{157,90,145,212},4);
        }
        text(g,name+"   •   Illustration",20,285);
        text(g,"Lighting and surface finish can",20,322);text(g,"change apparent color.",20,345);
    }
    protected void paintComponent(Graphics graphics){
        super.paintComponent(graphics);
        Graphics2D g=(Graphics2D)graphics.create();
        double s=Math.min(getWidth()/300.,getHeight()/415.);
        g.scale(s,s);g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setFont(new Font("SansSerif",Font.PLAIN,14));
        switch(kind){case "Model"->model(g);case "Phases"->phases(g);case "Hazards"->hazards(g);default->sample(g);}
        g.dispose();
    }
}
