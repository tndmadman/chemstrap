package com.tndmadman.chemstrap;

import java.io.*;
import java.util.*;
import java.awt.*;

/** Balanced room circuit. Values are game parameters, not installation ratings. */
final class Power {
    enum Supply {
        DC("DC",48,1), SINGLE("Single-phase AC",120,.90), THREE("Three-phase AC",400,.92);
        final int volts;
        final double pf;
        final String label;
        Supply(String label,int volts,double pf){this.label=label;this.volts=volts;this.pf=pf;}
        public String toString(){return label;}
    }
    enum Region {
        VALLEY("Valley",12), COAST("Coast",24), HIGHLANDS("Highlands",18);
        final int cents;
        final String name;
        Region(String name,int cents){this.name=name;this.cents=cents;}
        public String toString(){return name+"   "+cents+" ¢/kWh";}
    }
    enum Part { PANEL, BREAKER, FUSE, TRANSFORMER, BATTERY, METER }
    static final int[] WIRES={0xe33434,0x111417,0x21ab56,0xffffff,0xff811c,0x287af0};
    static final String[] ROLES={"DC +","DC −","Ground","Neutral","High voltage","Control"};
    final EnumMap<Part,Integer> cells=new EnumMap<>(Part.class);
    Supply supply=Supply.SINGLE;
    boolean grid=true,tripped,blown,online=true;
    int breaker=15,fuse=20;
    double charge,gridWh,cost,gridWatts;
    static final double CAPACITY=250;
    boolean has(Part part){return cells.containsKey(part);}
    boolean place(Factory.Room room,Part part,int cell){
        if(cell<0||cell>=1024||!room.contains(cell)||cells.containsValue(cell))return false;
        Integer old=cells.put(part,cell);
        if(room.plan(true))return true;
        if(old==null)cells.remove(part);else cells.put(part,old);
        return false;
    }
    static int load(Lab l){
        if(l.automation.hardware.stopped)return 0;
        int watts=(l.assigned?150:0)+l.thermal.watts(l);
        if(l.running&&l.build.room.water.supply)watts+=120+700+80+l.build.room.water.treatmentWatts();
        for(var unit:l.automation.hardware.units.values())watts+=switch(unit.type()){
            case CABINET->30;case HMI->12;case SENSOR->3;case STOP->0;default->5;
        };
        return watts;
    }
    int demand(Factory.Room r){
        int watts=r.station.efficiency*125+r.gas.watts()+r.stock.watts()+r.separation.watts()+r.reactions.watts()+r.analysis.watts();
        for(Lab line:r.lines)watts+=load(line);
        return watts;
    }
    double volts(){return supply.volts*(supply!=Supply.DC&&has(Part.TRANSFORMER)?2:1);}
    double efficiency(){return has(Part.TRANSFORMER)&&supply!=Supply.DC?.95:1;}
    double amps(double watts){return watts/(volts()*supply.pf*(supply==Supply.THREE?Math.sqrt(3):1));}
    double resistance(double watts){
        double i=amps(watts);
        return i==0?Double.POSITIVE_INFINITY:watts/((supply==Supply.THREE?3:1)*i*i);
    }
    String status(){
        if(blown)return "Fuse blown";
        if(tripped)return "Breaker tripped";
        if(!online)return "No supply";
        return grid?"Grid online":"Battery backup";
    }
    boolean available(){return !tripped&&!blown&&(grid||(has(Part.BATTERY)&&charge>0));}
    void tick(Factory.Room r,int steps){
        gridWatts=0;online=false;
        if(!available())return;
        double hours=steps/72000.;
        int watts=demand(r);
        double current=amps(watts);
        if(has(Part.BREAKER)&&current>breaker)tripped=true;
        else if(has(Part.FUSE)&&current>fuse)blown=true;
        if(tripped||blown){
            r.site.research.log("Fault: "+status()+"   •   F"+r.floor+" R"+r.number);
            return;
        }
        if(!grid){
            double use=hours*watts/.9;
            if(charge<use){charge=0;r.site.research.log("Warning: battery depleted   •   F"+r.floor+" R"+r.number);return;}
            charge-=use;
        }else{
            double charging=has(Part.BATTERY)?Math.min(500,(CAPACITY-charge)/(.9*hours)):0;
            charge=Math.min(CAPACITY,charge+charging*.9*hours);
            gridWatts=watts/efficiency()+charging;
            double energy=gridWatts*hours;
            gridWh+=energy;
            double fee=energy*r.site.region.cents/100000.;
            cost+=fee;
            if(!r.site.active.sandbox()){
                r.site.unbilled+=fee;
                int bill=(int)r.site.unbilled;
                r.site.active.cash-=bill;r.site.unbilled-=bill;
            }
        }
        online=true;
    }
    void write(DataOutputStream out)throws IOException{
        out.writeUTF(supply.name());out.writeBoolean(grid);out.writeBoolean(tripped);out.writeBoolean(blown);
        out.writeInt(breaker);out.writeInt(fuse);out.writeDouble(charge);out.writeDouble(gridWh);out.writeDouble(cost);
        out.writeInt(cells.size());
        for(var e:cells.entrySet()){out.writeUTF(e.getKey().name());out.writeInt(e.getValue());}
    }
    void read(DataInputStream in)throws IOException{
        try{
            supply=Supply.valueOf(in.readUTF());grid=in.readBoolean();tripped=in.readBoolean();blown=in.readBoolean();
            breaker=in.readInt();fuse=in.readInt();charge=in.readDouble();gridWh=in.readDouble();cost=in.readDouble();
            int n=in.readInt();
            if(n<0||n>Part.values().length||breaker<1||breaker>1000||fuse<1||fuse>1000||
                !Double.isFinite(charge+gridWh+cost)||charge<0||charge>CAPACITY||gridWh<0||cost<0)
                throw new IOException("Invalid circuit data");
            for(int i=0;i<n;i++)if(cells.put(Part.valueOf(in.readUTF()),in.readInt())!=null)throw new IOException("Duplicate electrical device");
            online=available();
        }catch(IllegalArgumentException ex){throw new IOException("Unknown circuit device",ex);}
    }
    void draw(App app,Factory.Room room){
        if(cells.isEmpty())return;
        Graphics2D g=(Graphics2D)app.g.create();
        int hub=cells.getOrDefault(Part.PANEL,-1);
        if(hub>=0){
            for(var e:cells.entrySet())if(e.getValue()!=hub)
                cable(g,hub,e.getValue(),e.getKey()==Part.BATTERY?0:e.getKey()==Part.METER?5:supply==Supply.DC?0:4);
            for(Lab l:room.lines)for(int c:l.pos)if(c>=0)cable(g,hub,c,supply==Supply.DC?0:4);
        }
        for(var e:cells.entrySet()){
            int x=Hardware.x(e.getValue()),y=Hardware.y(e.getValue());
            g.setPaint(new GradientPaint(x-34,y,Color.WHITE,x+34,y,new Color(0x859397)));
            g.fillRoundRect(x-35,y-34,70,68,9,9);
            g.setColor(new Color(0x23313a));g.fillRoundRect(x-30,y-27,60,54,5,5);
            g.setColor(Color.WHITE);g.setFont(new Font("SansSerif",Font.BOLD,10));
            String name=e.getKey()==Part.TRANSFORMER?"XFMR":e.getKey().name();
            g.drawString(name,x-g.getFontMetrics().stringWidth(name)/2,y-12);
            String label=switch(e.getKey()){
                case PANEL->(int)volts()+" V";
                case BREAKER->tripped?"TRIP":breaker+" A";
                case FUSE->blown?"BLOWN":fuse+" A";
                case TRANSFORMER->supply==Supply.DC?"BYPASS":"2×";
                case BATTERY->(int)(100*charge/CAPACITY)+"%";
                case METER->(int)gridWatts+" W";
            };
            g.setColor(online?new Color(0x88f7cc):new Color(0xff8686));
            g.drawString(label,x-g.getFontMetrics().stringWidth(label)/2,y+6);
            for(int k=-20;k<=20;k+=10)g.fillRect(x+k,y+15,5,4);
        }
        g.dispose();
    }
    void cable(Graphics2D g,int a,int b,int role){
        int[] roles=role==5?new int[]{5}:role==0?new int[]{0,1,2}:new int[]{4,3,2};
        for(int i=0;i<roles.length;i++){
            int d=(i-1)*5+(role==0?17:role==5?-14:0),x=Hardware.x(a)+d,y=Hardware.y(a)+d,v=Hardware.x(b)+d,w=Hardware.y(b)+d;
            int[] xs={x,v,v},ys={y,y,w};
            g.setStroke(new BasicStroke(5));g.setColor(new Color(0x677074));g.drawPolyline(xs,ys,3);
            g.setStroke(new BasicStroke(3));g.setColor(new Color(WIRES[roles[i]]));g.drawPolyline(xs,ys,3);
        }
    }
}
