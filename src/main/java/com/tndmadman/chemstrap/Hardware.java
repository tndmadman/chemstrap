package com.tndmadman.chemstrap;

import java.awt.*;
import java.io.*;
import java.util.*;
import javax.swing.*;

final class Hardware {
    enum Signal { ACTIVE, FAULT, PENDING, ANALOG, DIGITAL, INACTIVE }
    enum Device { CABINET, SENSOR, HMI, STOP, FEED, FILTER, RECEIVER }
    enum Command { ENABLE, START, DILUTE, DELIVER, STOP }
    record Unit(Device type,Automation.Sensor sensor,boolean wireless,Command command,int port){
        Unit(Device t,Automation.Sensor s,boolean rf,Command c){this(t,s,rf,c,-1);}
    }
    boolean cabinet(){return units.values().stream().anyMatch(u->u.type==Device.CABINET);}
    int channel(Lab l,int port){
        for(Unit u:units.values())if(u.type==Device.SENSOR&&u.port==port)
            return u.wireless||cabinet()?u.sensor.read(l):-1;
        return -1;
    }
    final Map<Integer,Unit> units=new TreeMap<>();
    final int[] colors={0x46c878,0xff4141,0xffda43,0x349aff,0xb577ff,0x939da7};
    boolean stopped;
    Color color(Signal signal){return new Color(colors[signal.ordinal()]);}
    static boolean digital(Automation.Sensor s){
        return switch(s){case MATCH,IDLE,GAS,LEAK->true;default->false;};
    }
    Color wire(Automation plc,Automation.Sensor s,boolean active){
        if(stopped||plc.lastIssue.startsWith("Fault"))return color(Signal.FAULT);
        if(!plc.enabled)return color(Signal.INACTIVE);
        if(!plc.alarm.isEmpty()||!plc.lastIssue.isEmpty()||plc.status.startsWith("Waiting"))return color(Signal.PENDING);
        return color(active?Signal.ACTIVE:digital(s)?Signal.DIGITAL:Signal.ANALOG);
    }
    boolean place(Lab l,int cell,Unit u){
        Factory.Room r=l.build.room;
        if(cell<0||cell>=1024||!r.contains(cell)||units.containsKey(cell))return false;
        if(u.type==Device.SENSOR){
            if(u.sensor.ordinal()>=Automation.Sensor.CH0.ordinal())return false;
            boolean[] used=new boolean[8];
            for(Unit p:units.values())if(p.type==Device.SENSOR)used[p.port]=true;
            int i=0;while(i<8&&used[i])i++;
            if(i==8)return false;
            u=new Unit(u.type,u.sensor,u.wireless,u.command,i);
        }
        units.put(cell,u);
        if(!r.plan(true)){units.remove(cell);return false;}
        return true;
    }
    void stop(Lab l){
        if(stopped)return;
        stopped=true;
        var r=l.build.room;
        r.site.research.log("Fault: emergency stop   •   F"+r.floor+" R"+r.number+" Line "+(r.lines.indexOf(l)+1));
    }
    void operate(App a,Unit u){
        Lab l=a.lab;
        if(u.type==Device.STOP){stop(l);a.message="Emergency stop latched. Reset in PLC tools.";return;}
        if(u.type==Device.CABINET){ResearchPanel.open(a,true);return;}
        if(u.type==Device.SENSOR){a.message="CH"+u.port+"   "+u.sensor+"   "+reading(l,u.sensor)+(u.wireless?"   Wireless":cabinet()?"   Wired":"   No cabinet");return;}
        Command cmd=switch(u.type){
            case FEED->Command.START;case FILTER->Command.ENABLE;case RECEIVER->Command.DELIVER;default->u.command;
        };
        if(cmd==Command.STOP){stop(l);a.message="Emergency stop latched.";return;}
        if(stopped){a.message="Reset the stop in PLC tools.";return;}
        boolean ok=switch(cmd){
            case ENABLE->{l.automation.enabled=!l.automation.enabled;yield true;}
            case START->l.start();
            case DILUTE->l.target()==1&&l.dilute();
            case DELIVER->l.ship();
            default->false;
        };
        a.message=ok?cmd==Command.ENABLE?"PLC "+(l.automation.enabled?"on":"off"):cmd+" complete":"Cannot "+cmd+" in the current state.";
    }
    static String reading(Lab l,Automation.Sensor s){
        int v=s.read(l);return v<0&&s!=Automation.Sensor.TEMP?"—":v==Integer.MAX_VALUE?"∞":Integer.toString(v);
    }
    static int x(int c){return c%32*80-1240;}
    static int y(int c){return c/32*80-1240;}
    void draw(App a,Lab l){
        if(units.isEmpty())return;
        Graphics2D g=(Graphics2D)a.g.create();
        int cabinet=-1;
        for(var e:units.entrySet())if(e.getValue().type==Device.CABINET){cabinet=e.getKey();break;}
        for(var e:units.entrySet()){
            int c=e.getKey();Unit u=e.getValue();
            int target=switch(u.type){case FEED->l.pos[0];case FILTER->l.pos[1];case RECEIVER->l.pos[2];default->cabinet;};
            if(target<0||target==c||u.wireless)continue;
            int[] xs={x(c),x(target),x(target)},ys={y(c),y(c),y(target)};
            g.setColor(new Color(0x1c2730));g.setStroke(new BasicStroke(7));g.drawPolyline(xs,ys,3);
            g.setColor(wire(l.automation,u.sensor,digital(u.sensor)&&u.sensor.read(l)>0));
            g.setStroke(new BasicStroke(4));g.drawPolyline(xs,ys,3);
        }
        for(var e:units.entrySet()){
            int x=x(e.getKey()),y=y(e.getKey());Unit u=e.getValue();
            g.setPaint(new GradientPaint(x-35,y,Color.WHITE,x+35,y,new Color(0x81919a)));
            g.fillRoundRect(x-35,y-34,70,68,9,9);
            g.setColor(new Color(0x19292e));g.fillRoundRect(x-31,y-29,62,56,7,7);
            g.setFont(new Font("SansSerif",Font.BOLD,10));g.setColor(Color.WHITE);
            String name=u.type==Device.HMI||u.type==Device.SENSOR?u.sensor.name():u.type.name();
            g.drawString(name,x-g.getFontMetrics().stringWidth(name)/2,y-13);
            if(u.type==Device.STOP){
                g.setColor(Color.YELLOW);g.fillOval(x-17,y-10,34,34);
                g.setColor(Color.RED);g.fillOval(x-13,y-7,26,26);
            }else{
                String data=switch(u.type){
                    case SENSOR,HMI->reading(l,u.sensor);
                    case CABINET->stopped?"STOP":l.automation.enabled?"RUN":"OFF";
                    case FILTER->"PLC";case FEED->"START";default->"SHIP";
                };
                g.setColor(wire(l.automation,u.sensor,true));
                g.drawString(data,x-g.getFontMetrics().stringWidth(data)/2,y+4);
                g.setColor(Color.WHITE);
                if(u.type==Device.HMI)g.drawString(u.command.name(),x-23,y+19);
                else if(u.type==Device.SENSOR)g.drawString("CH"+u.port+(u.wireless?" RF":cabinet()?"":" OFF"),x-22,y+19);
                else for(int i=-20;i<=20;i+=10)g.fillRect(x+i,y+13,6,4);
            }
        }
        g.dispose();
    }
    void write(DataOutputStream out)throws IOException{
        out.writeBoolean(stopped);for(int rgb:colors)out.writeInt(rgb);
        out.writeInt(units.size());
        for(var e:units.entrySet()){
            Unit u=e.getValue();out.writeInt(e.getKey());out.writeUTF(u.type.name());
            out.writeUTF(u.sensor.name());out.writeBoolean(u.wireless);out.writeUTF(u.command.name());out.writeInt(u.port);
        }
    }
    void read(DataInputStream in)throws IOException{
        stopped=in.readBoolean();for(int i=0;i<colors.length;i++)colors[i]=in.readInt()&0xffffff;
        int n=in.readInt();if(n<0||n>1024)throw new IOException("Invalid device count");
        for(int i=0;i<n;i++){
            int c=in.readInt();Unit u=new Unit(Device.valueOf(in.readUTF()),Automation.Sensor.valueOf(in.readUTF()),in.readBoolean(),Command.valueOf(in.readUTF()),in.readInt());
            if(u.type==Device.SENSOR&&(u.port<0||u.port>=8||u.sensor.ordinal()>=Automation.Sensor.CH0.ordinal()||
                    units.values().stream().anyMatch(p->p.type==Device.SENSOR&&p.port==u.port)))
                throw new IOException("Invalid probe input");
            if(units.put(c,u)!=null)throw new IOException("Duplicate device");
        }
    }
}
