package com.tndmadman.chemstrap;

import java.awt.*;
import java.awt.geom.*;
import javax.swing.*;
import java.util.Random;

final class Garage {
    static void edit(App app){
        Lab lab=app.lab;
        JComboBox<Lab.Wall> finish=new JComboBox<>(Lab.Wall.values());
        finish.setSelectedItem(lab.wall);
        JColorChooser chooser=new JColorChooser(new Color(lab.wallColor));
        JPanel preview=new JPanel(){
            protected void paintComponent(Graphics g){
                super.paintComponent(g);
                Graphics2D copy=(Graphics2D)g.create();
                surface(copy,(Lab.Wall)finish.getSelectedItem(),chooser.getColor(),0,0,getWidth(),getHeight());
                copy.dispose();
            }
        };
        preview.setPreferredSize(new Dimension(400,65));
        chooser.setPreviewPanel(preview);
        finish.addActionListener(e->preview.repaint());
        chooser.getSelectionModel().addChangeListener(e->preview.repaint());
        if(JOptionPane.showConfirmDialog(app,new Object[]{"Garage wall material",finish,chooser},
                "Wall finishes",JOptionPane.OK_CANCEL_OPTION,JOptionPane.PLAIN_MESSAGE)==JOptionPane.OK_OPTION){
            lab.wall=(Lab.Wall)finish.getSelectedItem();
            lab.wallColor=chooser.getColor().getRGB()&0xffffff;
        }
    }
    static void surface(Graphics2D g,Lab.Wall finish,Color base,int x,int y,int w,int h){
        Graphics2D p=(Graphics2D)g.create(x,y,w,h);
        p.setColor(base);p.fillRect(0,0,w,h);
        switch(finish){
            case Brick, Ceramic -> {
                boolean brick=finish==Lab.Wall.Brick;
                int width=brick?48:32,height=brick?16:32;
                p.setColor(new Color(50,58,56,86));
                for(int j=0;j<h;j+=height){
                    p.drawLine(0,j,w,j);
                    for(int i=brick&&j%32!=0?24:0;i<w;i+=width)p.drawLine(i,j,i,j+height);
                }
            }
            case Steel -> {
                p.setPaint(new GradientPaint(0,0,new Color(255,255,255,95),38,0,new Color(25,40,50,85),true));
                p.fillRect(0,0,w,h);
                p.setColor(new Color(40,50,60,36));
                for(int i=0;i<h;i+=3)p.drawLine(0,i,w,i);
            }
            case Concrete -> {
                Random random=new Random(42);
                p.setColor(new Color(25,25,24,36));
                for(int i=0;i<w*h/70;i++)p.fillRect(random.nextInt(w),random.nextInt(h),2,2);
            }
            case Painted -> {}
        }
        p.dispose();
    }
    static void draw(App a){
        Graphics2D g=a.g;
        surface(g,a.lab.wall,new Color(a.lab.wallColor),-560,-370,1120,740);
        // The utility strips flank the full 10 by 8 build area.
        for(int x:new int[]{-498,400}){
            a.box(x,-320,98,640,0xbcc5c4,0);
            for(int y=-320;y<320;y+=40)a.box(x,y,98,1,0x939e9e,0);
            for(int y:new int[]{-180,178}){
                a.box(x+32,y,34,34,0x69797c,4);
                a.box(x+34,y+2,30,30,0xb3babb,3);
                for(int k=6;k<31;k+=5)a.box(x+37,y+k,24,2,0x455354,0);
            }
        }
        // Upper wall: windows, lights and extraction grille.
        for(int x:new int[]{-377,189}){
            a.box(x,-366,188,40,0x607278,4);
            for(int i=0;i<4;i++){
                g.setPaint(new GradientPaint(0,-363,new Color(136,187,208),0,-330,new Color(227,245,246)));
                g.fillRect(x+5+i*45,-362,43,32);
            }
        }
        a.box(-130,-366,260,40,0x84949a,6);
        for(int i=-126;i<130;i+=13)a.box(i,-362,6,32,0xc4ced0,2);
        a.box(-55,-366,110,40,0x4b5d65,4);
        for(int y=-361;y<-328;y+=5)a.box(-50,y,100,2,0xc8d3d3,0);
        for(int x:new int[]{-480,390})for(int y:new int[]{-354,333}){
            a.box(x-4,y-4,98,26,0x536064,6);
            a.box(x,y,90,18,0xffcf82,4);
            a.box(x+3,y+3,84,12,0xfffae6,3);
        }
        // Left bench, cabinet drawers and sink.
        a.box(-553,-120,121,246,0x637273,6);
        a.box(-550,-118,113,238,0xd2d9d9,4);
        for(int y=-115;y<115;y+=58){
            a.box(-549,y,40,55,0x92a3a6,3);a.box(-518,y+10,4,35,0x41565b,2);
        }
        a.box(-500,-102,56,72,0x809094,10);a.box(-496,-98,48,64,0x44565e,12);
        a.box(-500,-71,24,6,0xd8dfdc,3);
        for(int k=0;k<3;k++){a.box(-490,16+28*k,21,21,0x81999b,20);a.box(-487,19+28*k,15,15,0xf9fcff,16);}
        // Right wall power, conduit, indicators and safety signs.
        a.box(523,-296,5,586,0x596467,2);
        for(int y:new int[]{-255,209}){
            a.box(509,y,32,43,0x626e71,4);a.box(512,y+3,26,37,0xf6f4ee,4);
            for(int i:new int[]{519,529})for(int j:new int[]{9,25})a.box(i,y+j,3,8,0x273739,1);
        }
        g.setColor(new Color(54,67,66));g.setStroke(new BasicStroke(4));
        g.draw(new CubicCurve2D.Double(526,231,475,227,476,135,525,107));g.setStroke(new BasicStroke(1));
        a.box(502,-107,52,222,0x334952,5);
        for(int y:new int[]{-72,0,72}){
            a.box(507,y-21,42,42,0xe1e6df,42);
            g.setColor(Color.DARK_GRAY);g.drawArc(510,y-18,36,36,20,140);g.drawLine(528,y,538,y-13);
            a.box(525,y-3,6,6,0xb34027,6);
        }
        for(int y:new int[]{-260,223}){
            a.box(-550,y,44,40,0xffcb48,3);
            g.setColor(Color.BLACK);g.fillPolygon(new int[]{-528,-546,-510},new int[]{y+3,y+36,y+36},3);
            a.txt("!",-532,y+32,19,0xffcb48);
        }
        a.box(-115,323,230,46,0x34474e,3);
        for(int x:new int[]{-110,2}){
            a.box(x,326,108,41,0x7f9398,2);
            for(int k=5;k<41;k+=8)a.box(x+2,326+k,104,2,0xadc0c3,1);
        }
        a.box(-16,341,32,6,0x354248,3);
    }
    static void light(Graphics2D g){
        // Artistic approximation of 3000 K. Keep the actual sample and control colors independent.
        g.setColor(new Color(255,186,102,35));g.fillRect(-560,-370,1120,740);
        for(int x:new int[]{-435,435})for(int y:new int[]{-345,345}){
            g.setPaint(new RadialGradientPaint(x,y,370,new float[]{0,.4f,1},
                new Color[]{new Color(255,231,168,146),new Color(255,212,139,65),new Color(255,203,115,0)}));
            g.fillRect(-560,-370,1120,740);
        }
    }
}
