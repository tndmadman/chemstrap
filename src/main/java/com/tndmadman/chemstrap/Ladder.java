package com.tndmadman.chemstrap;

import java.awt.*;
import java.awt.event.*;
import javax.swing.*;
import static com.tndmadman.chemstrap.Automation.*;

final class Ladder extends JComponent implements ListCellRenderer<Rule> {
    final AutomationPanel editor;
    boolean nodes,selected;
    int row;
    Rule rule;
    Color STEEL,ON;
    Ladder(AutomationPanel panel){
        editor=panel;
        JList<Rule> list=editor.list;
        list.setFixedCellHeight(92);list.setFixedCellWidth(620);
        list.setCellRenderer(this);
        MouseAdapter drag=new MouseAdapter(){
            int from=-1;
            boolean output;
            public void mousePressed(MouseEvent e){
                from=list.locationToIndex(e.getPoint());
                if(from<0||!list.getCellBounds(from,from).contains(e.getPoint())){from=-1;return;}
                output=nodes&&e.getX()>=480;
            }
            public void mouseDragged(MouseEvent e){
                if(from>=0)editor.state.setText(output?"Drop on a different rung to swap output connections":"Drop to change rung priority");
            }
            public void mouseReleased(MouseEvent e){
                int to=list.locationToIndex(e.getPoint());
                if(from>=0&&to>=0&&from!=to&&list.getCellBounds(to,to).contains(e.getPoint()))
                    editor.drop(from,to,output);
                from=-1;
            }
        };
        list.addMouseListener(drag);list.addMouseMotionListener(drag);
    }
    public Component getListCellRendererComponent(JList<? extends Rule> list,Rule value,int index,boolean active,boolean focus){
        row=index;rule=value;selected=active;return this;
    }
    void center(Graphics2D g,String text,int x,int y){
        g.drawString(text,x-g.getFontMetrics().stringWidth(text)/2,y);
    }
    void contact(Graphics2D g,Contact c,int x){
        boolean yes=c.matches(editor.line);
        g.setColor(yes?ON:STEEL);
        if(nodes){
            g.setColor(new Color(0x303d45));g.fillRoundRect(x-95,13,190,66,14,14);
            g.setColor(yes?ON:STEEL);g.drawRoundRect(x-95,13,190,66,14,14);
            for(int px:new int[]{x-95,x+95})g.fillOval(px-4,42,8,8);
        }else{
            g.drawLine(x-7,34,x-7,58);g.drawLine(x+7,34,x+7,58);
            if(yes)g.drawLine(x-7,46,x+7,46);
        }
        int value=c.sensor().read(editor.line);
        String live=value<0&&c.sensor()!=Automation.Sensor.TEMP?"—":value==Integer.MAX_VALUE?"∞":""+value;
        g.setColor(Color.WHITE);center(g,c.sensor().label,x,nodes?34:23);
        g.setColor(yes?ON:Color.LIGHT_GRAY);center(g,live+"  "+c.op()+"  "+c.value(),x,nodes?60:76);
    }
    protected void paintComponent(Graphics graphics){
        Graphics2D g=(Graphics2D)graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setFont(new Font("SansSerif",Font.BOLD,12));
        g.setColor(new Color(selected?0x33434e:row%2==0?0x20272d:0x252e34));g.fillRect(0,0,getWidth(),getHeight());
        g.setStroke(new BasicStroke(2));
        Hardware hw=editor.plc.hardware;
        STEEL=hw.color(Hardware.Signal.INACTIVE);ON=hw.color(Hardware.Signal.ACTIVE);
        g.setColor(selected?ON:STEEL);center(g,""+(row+1),17,50);
        boolean yes=rule.matches(editor.line);
        g.setColor(hw.color(Hardware.digital(rule.sensor())?Hardware.Signal.DIGITAL:Hardware.Signal.ANALOG));g.drawLine(37,0,37,92);g.drawLine(602,0,602,92);
        int gap=nodes?95:7;
        g.drawLine(37,46,150-gap,46);
        g.setColor(rule.first().matches(editor.line)?ON:STEEL);
        g.drawLine(150+gap,46,rule.second()==null?484:369-gap,46);
        if(rule.second()!=null){
            g.setColor(yes?ON:STEEL);g.drawLine(369+gap,46,484,46);
            contact(g,rule.second(),369);
        }
        if(rule.second()!=null||rule.gate()==Gate.NOT){
            g.setColor(Color.WHITE);center(g,rule.gate().name(),260,29);
        }
        contact(g,rule.first(),150);
        g.setColor(hw.wire(editor.plc,rule.sensor(),yes));
        if(nodes){
            g.drawRoundRect(484,23,103,46,12,12);g.fillOval(480,42,8,8);g.drawLine(587,46,602,46);
        }else{
            g.drawArc(484,25,36,42,110,140);g.drawArc(553,25,36,42,-70,140);g.drawLine(589,46,602,46);
        }
        center(g,rule.action().name(),536,50);g.dispose();
    }
}
