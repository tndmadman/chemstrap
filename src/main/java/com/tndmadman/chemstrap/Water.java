package com.tndmadman.chemstrap;

import java.awt.*;
import java.io.*;
import java.util.EnumMap;

/** Fictional training-water profiles. Concentrations are in mg/L. */
final class Water {
    enum Part {
        MAIN("Municipal", "MAIN"), REGULATOR("Pressure regulator","REG"),
        FILTER("Filter","FILTER"), RO("Reverse osmosis","RO"), STILL("Distiller","STILL");
        final String title,tag;
        Part(String title,String tag){this.title=title;this.tag=tag;}
    }
    static final int[] COLORS={0x2277e6,0xe43737,0x18a860,0xff851c};
    static final String[] PIPES={"Cold water","Hot water","Purified water","Steam"};
    record Quality(double temp,int pressure,double hardness,double minerals,double ph,
                   double conductivity,double impurity,double gases,double recovery){
        double purity(){return 100-(minerals+impurity)/10000.;}
        double flow(){return 15*Math.sqrt(pressure/300.);}
    }
    final EnumMap<Part,Integer> cells=new EnumMap<>(Part.class);
    int setting=240;
    boolean supply=true,filter=true,ro=true,still=true;
    double intake,delivered,cost;
    boolean active(Part part){
        return cells.containsKey(part)&&switch(part){
            case FILTER->filter;case RO->ro;case STILL->still;default->true;
        };
    }
    boolean place(Factory.Room room,Part part,int cell){
        if(cell<0||cell>=1024||!room.contains(cell)||cells.containsValue(cell))return false;
        Integer old=cells.put(part,cell);
        if(room.plan(true))return true;
        if(old==null)cells.remove(part);else cells.put(part,old);
        return false;
    }
    static Quality source(Power.Region region){
        return switch(region){
            case VALLEY->new Quality(16,330,210,320,7.6,490,2,9,1);
            case COAST->new Quality(21,380,145,460,7.3,720,3,8,1);
            case HIGHLANDS->new Quality(10,310,60,100,7.1,155,1,11,1);
        };
    }
    static double tariff(Power.Region region){
        return switch(region){case VALLEY->1.50;case COAST->3.25;case HIGHLANDS->2.10;};
    }
    int pressure(Power.Region region){
        if(!supply)return 0;
        int p=source(region).pressure;
        if(active(Part.REGULATOR))p=Math.min(p,setting);
        return Math.max(20,p-(active(Part.FILTER)?10:0)-(active(Part.RO)?40:0)-(active(Part.STILL)?20:0));
    }
    Quality output(Power.Region region){
        Quality q=source(region);
        boolean f=active(Part.FILTER),r=active(Part.RO),d=active(Part.STILL);
        double fraction=(r?.05:1)*(d?.01:1);
        return new Quality(d?30:q.temp,pressure(region),q.hardness*fraction,q.minerals*fraction,
            7+(q.ph-7)*fraction,q.conductivity*fraction,q.impurity*(f?.1:1)*(r?.05:1)*(d?.01:1),
            q.gases*(r?.9:1)*(d?.15:1),(f?.98:1)*(r?.75:1)*(d?.85:1));
    }
    int treatmentWatts(){
        return (active(Part.FILTER)?35:0)+(active(Part.RO)?180:0)+(active(Part.STILL)?1200:0);
    }
    int speed(Power.Region region){
        return (int)Math.round(100*Math.min(1,Math.sqrt(pressure(region)/300.)));
    }
    void drawWater(Factory site,double liters){
        double raw=liters/output(site.region).recovery;
        intake+=raw;delivered+=liters;
        double fee=raw*tariff(site.region)/1000;
        cost+=fee;
        if(!site.active.sandbox())site.waterDue+=fee;
    }
    void write(DataOutputStream out)throws IOException{
        out.writeBoolean(supply);out.writeInt(setting);out.writeBoolean(filter);out.writeBoolean(ro);out.writeBoolean(still);
        out.writeDouble(intake);out.writeDouble(delivered);out.writeDouble(cost);
        out.writeInt(cells.size());
        for(var e:cells.entrySet()){out.writeUTF(e.getKey().name());out.writeInt(e.getValue());}
    }
    void read(DataInputStream in)throws IOException{
        supply=in.readBoolean();setting=in.readInt();filter=in.readBoolean();ro=in.readBoolean();still=in.readBoolean();
        intake=in.readDouble();delivered=in.readDouble();cost=in.readDouble();int n=in.readInt();
        if(n<0||n>Part.values().length||setting<50||setting>500||!Double.isFinite(intake+delivered+cost)||
            delivered<0||intake+1e-7<delivered||cost<0)throw new IOException("Invalid water data");
        try{
            for(int i=0;i<n;i++)if(cells.put(Part.valueOf(in.readUTF()),in.readInt())!=null)
                throw new IOException("Duplicate water device");
        }catch(IllegalArgumentException e){throw new IOException("Unknown water device",e);}
    }
    static void pipe(Graphics2D g,int from,int to,int kind,int offset){
        int x=Hardware.x(from)+offset,y=Hardware.y(from)+offset;
        int[] xs={x,Hardware.x(to)+offset,Hardware.x(to)+offset};
        int[] ys={y,y,Hardware.y(to)+offset};
        g.setStroke(new BasicStroke(12,1,1));g.setColor(new Color(0x435058));g.drawPolyline(xs,ys,3);
        g.setStroke(new BasicStroke(8,1,1));g.setColor(new Color(COLORS[kind]));g.drawPolyline(xs,ys,3);
        g.setStroke(new BasicStroke(2,1,1));g.setColor(new Color(255,255,255,120));g.drawPolyline(xs,ys,3);
    }
    void draw(App app,Factory.Room room){
        if(cells.isEmpty())return;
        Graphics2D g=(Graphics2D)app.g.create();
        int prev=-1,color=0;
        for(var e:cells.entrySet()){
            Part p=e.getKey();if(!active(p))continue;
            int cell=e.getValue();
            if(prev>=0){
                pipe(g,prev,cell,color,0);
                if(p==Part.STILL){pipe(g,prev,cell,1,-15);pipe(g,cell,prev,3,15);}
            }
            prev=cell;
            if(p==Part.RO||p==Part.STILL||p==Part.FILTER)color=2;
        }
        if(prev>=0)for(Lab line:room.lines)if(line.pos[0]>=0)pipe(g,prev,line.pos[0],color,0);
        for(var e:cells.entrySet()){
            int x=Hardware.x(e.getValue()),y=Hardware.y(e.getValue());
            Part part=e.getKey();
            g.setPaint(new GradientPaint(x-34,y,new Color(0x87969d),x,y,Color.WHITE,true));
            g.fillRoundRect(x-34,y-34,68,68,12,12);
            g.setColor(new Color(0x20333e));g.fillRoundRect(x-30,y+10,60,20,6,6);
            g.setColor(new Color(active(part)?part==Part.STILL?COLORS[3]:part==Part.MAIN?COLORS[0]:COLORS[2]:0x828b90));
            if(part==Part.RO||part==Part.FILTER){
                for(int j=-1;j<=1;j++)g.fillRoundRect(x+j*17-6,y-28,12,34,9,9);
            }else{
                g.fillOval(x-18,y-29,36,36);g.setColor(Color.WHITE);
                g.setStroke(new BasicStroke(3));g.drawLine(x,y-11,x+9,y-20);
                g.drawArc(x-14,y-25,28,28,15,150);
            }
            g.setColor(Color.WHITE);g.setFont(new Font("SansSerif",Font.BOLD,11));
            String label=part==Part.MAIN&&!supply?"SHUT":active(part)?part.tag:"OFF";
            g.drawString(label,x-g.getFontMetrics().stringWidth(label)/2,y+24);
        }
        g.dispose();
    }
}
