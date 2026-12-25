package com.tndmadman.chemstrap;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import javax.swing.*;

final class Factory {
    enum Kind {
        GARAGE("Garage"), GENERAL("General laboratory"), INDUSTRIAL("Industrial production hall"),
        STORAGE("Chemical storage warehouse"), RESEARCH("Research laboratory");
        final String name;
        Kind(String name){this.name=name;}
        public String toString(){return name;}
    }
    final Research research=new Research(this);
    static final int TILE_COST=1;
    static boolean dimension(int n){return n>=8&&n<=32&&n%4==0;}
    static int quote(int width,int height){
        if(!dimension(width)||!dimension(height))throw new IllegalArgumentException("Invalid dimensions");
        return width*height*TILE_COST;
    }
    static final class Room {
        final int floor,number,width,height;
        final Kind kind;
        Factory site;
        final Power power=new Power();
        final Water water=new Water();
        final Gas gas=new Gas();
        final Analysis analysis=new Analysis();
        final Reactions reactions=new Reactions();
        final Separation separation=new Separation();
        final Stock stock=new Stock();
        boolean climate;
        Research.Station station=Research.Station.NONE;
        int color(){return switch(kind){
            case GARAGE -> App.LABEL;
            case GENERAL -> 0x2878dd;
            case INDUSTRIAL -> 0xf47b20;
            case STORAGE -> 0xffce21;
            case RESEARCH -> 0x8c47cb;
        };}
        String equipment(){return switch(kind){
            case GARAGE -> "Utility bench";
            case GENERAL -> "Precision dispenser";
            case INDUSTRIAL -> "Booster pump";
            case STORAGE -> "High-density racks";
            case RESEARCH -> "Analysis station";
        };}
        String setting(){return switch(kind){
            case GARAGE -> "Economy lighting   (save $1 per batch)";
            case GENERAL -> "Temperature control   (save $2 per batch)";
            case INDUSTRIAL -> "Process cooling   (+25% base speed)";
            case STORAGE -> "Humidity control   (+4 storage slots before upgrades)";
            case RESEARCH -> "Stable temperature   (3× base research output)";
        };}
        int cost(){
            int base=kind==Kind.GENERAL?(climate?14:16):kind==Kind.GARAGE&&climate?19:20;
            if(site!=null){
                if(site.research.known.contains(Research.Tech.METER))base-=2;
                if(site.research.known.contains(Research.Tech.ANALYSIS))base-=2;
            }
            return base;
        }
        int speedPercent(){
            int bonus=kind==Kind.INDUSTRIAL?(climate?75:50):0;
            if(site!=null&&site.research.known.contains(Research.Tech.FLOW))bonus+=25;
            return 100+bonus+(site==null?0:site.research.bonuses[0]);
        }
        int center;
        boolean contains(int c){
            int x=c%Construction.SIDE,y=c/Construction.SIDE;
            return x>=(32-width)/2&&x<(32+width)/2&&y>=(32-height)/2&&y<(32+height)/2;
        }
        int radius(){return 56*width;}
        final ArrayList<Lab> lines=new ArrayList<>();
        Room(int floor,int number){this(floor,number,floor==1&&number==1?Kind.GARAGE:Kind.GENERAL,32,32);}
        Room(int floor,int number,Kind kind,int width,int height){
            this.floor=floor;this.number=number;this.kind=kind;this.width=width;this.height=height;
        }
        void add(Lab l){lines.add(l);l.build.room=this;}
        // Plan all links together. Only publish new routes if every line fits.
        boolean plan(boolean publish){
            boolean[] occupied=new boolean[Construction.CELLS];
            for(int c:analysis.units.keySet()){
                if(c<0||c>=occupied.length||!contains(c)||occupied[c])return false;
                occupied[c]=true;
            }
            for(int c:reactions.units.keySet()){
                if(c<0||c>=occupied.length||!contains(c)||occupied[c])return false;
                occupied[c]=true;
            }
            for(int c:separation.units.keySet()){
                if(c<0||c>=occupied.length||!contains(c)||occupied[c])return false;
                occupied[c]=true;
            }
            for(int c:stock.bins.keySet()){
                if(c<0||c>=occupied.length||!contains(c)||occupied[c])return false;
                occupied[c]=true;
            }
            for(int c:gas.cells.values()){
                if(c<0||c>=occupied.length||!contains(c)||occupied[c])return false;
                occupied[c]=true;
            }
            for(int c:water.cells.values()){
                if(c<0||c>=occupied.length||!contains(c)||occupied[c])return false;
                occupied[c]=true;
            }
            for(int c:power.cells.values()){
                if(c<0||c>=occupied.length||!contains(c)||occupied[c])return false;
                occupied[c]=true;
            }
            boolean[][] taken=new boolean[3][Construction.CELLS];
            ArrayList<int[][]> results=new ArrayList<>();
            for(Lab l:lines){
                for(int c:l.thermal.cells.values()){
                    if(c<0||c>=occupied.length||!contains(c)||occupied[c])return false;
                    occupied[c]=true;
                }
                for(int c:l.automation.hardware.units.keySet()){
                    if(c<0||c>=occupied.length||!contains(c)||occupied[c])return false;
                    occupied[c]=true;
                }
                Construction b=l.build;
                for(int i=0;i<b.size();i++){
                    var u=b.unit(i);
                    if(u.cell()<0)continue;
                    for(int j=0;j<u.height();j++){
                        int c=u.cell()+j*Construction.SIDE;
                        if(!contains(c)||c>=occupied.length||occupied[c])return false;
                        occupied[c]=true;
                    }
                }
            }
            for(Lab l:lines){
                Construction b=l.build;
                b.occupied=occupied;b.taken=taken;
                int[][] paths;
                try{paths=b.routes();}finally{b.occupied=null;b.taken=null;}
                if(paths==null)return false;
                for(int e=0;e<2;e++)if(paths[e]!=null){
                    boolean[] layer=taken[b.layers[e].ordinal()];
                    for(int c:paths[e])if(layer[c])return false;
                }
                for(int e=0;e<2;e++)if(paths[e]!=null)
                    for(int c:paths[e])taken[b.layers[e].ordinal()][c]=true;
                results.add(paths);
            }
            if(publish)for(int i=0;i<lines.size();i++)lines.get(i).build.routed=results.get(i);
            return true;
        }
        public String toString(){return "F"+floor+" • R"+number+"   "+kind+"   "+width+"×"+height;}
    }
    final ArrayList<Room> rooms=new ArrayList<>();
    Power.Region region=Power.Region.VALLEY;
    double unbilled,waterDue;
    Lab active;
    Factory(){}
    Factory(Lab l){
        Room r=new Room(1,1);append(r);r.add(l);active=l;r.plan(true);
    }
    Room room(){return active.build.room;}
    void append(Room next){
        for(Room r:rooms)if(r.floor==next.floor)next.center=r.center+r.radius()+next.radius();
        next.site=this;rooms.add(next);
    }
    void sync(){
        for(Room r:rooms)for(Lab l:r.lines){
            l.cash=active.cash;l.speed=active.speed;
            if(r==room()){l.wall=active.wall;l.wallColor=active.wallColor;}
        }
    }
    void focus(Lab next){sync();active=next;}
    Lab addLine(){
        Room r=room();
        Lab next=new Lab(active.mode,active.cash);r.add(next);next.build.routed=new int[2][];
        focus(next);return next;
    }
    boolean buy(boolean newFloor,Kind kind,int width,int height){
        if(kind==null||kind==Kind.GARAGE||!dimension(width)||!dimension(height))return false;
        int price=active.sandbox()?0:quote(width,height);
        if(active.cash<price)return false;
        int floor=room().floor,n=1;
        for(Room r:rooms){
            if(newFloor)floor=Math.max(floor,r.floor);
            else if(r.floor==floor)n++;
        }
        Room next=new Room(newFloor?floor+1:floor,n,kind,width,height);
        active.cash-=price;
        append(next);next.add(new Lab(active.mode,active.cash));next.plan(true);
        focus(next.lines.get(0));return true;
    }
    int ready(){
        int n=0;for(Room r:rooms)for(Lab l:r.lines)if(l.ready)n++;
        return n;
    }
    void tick(){
        int steps=Lab.SPEED[active.speed];
        if(steps==0)return;
        boolean generating=false;
        for(Room r:rooms){
            if(r.power.available())for(Lab l:r.lines){
                if(l.automation.hardware.stopped||!l.automation.enabled)continue;
                if(!l.assigned&&!l.complete())l.automation.program.run(l,steps);
                l.automation.scan(l);
            }
            r.power.tick(r,steps);
            r.gas.tick(r,steps);
            r.stock.tick(r,steps);
            r.separation.tick(r,steps);
            r.reactions.tick(r,steps);
            r.analysis.tick(r,steps);
            if(r.power.online)for(Lab l:r.lines)l.automation.wattTicks+=(long)steps*Power.load(l);
            Thermal.tick(r,steps);
            if(r.power.online&&r.station!=Research.Station.NONE){
                research.progress+=(long)steps*research.stationRate(r);generating=true;
            }
        }
        for(Room r:rooms)if(r.power.online)for(Lab l:r.lines){
            if(l.automation.hardware.stopped)continue;
            if(l.assigned){
                generating=true;
                research.progress+=(long)steps*research.rate(r);
                research.remainder+=(long)steps*research.bonuses[3];
                research.progress+=research.remainder/20;
                research.remainder%=20;
            }
            if(l.running){
                l.fraction+=steps*l.automation.rate(l);
                while(l.fraction>=100&&l.running){l.fraction-=100;l.step();}
                if(!l.running){
                    l.fraction=0;
                    if(r.stock.auto&&!l.automation.enabled&&!research.store(l))
                        research.log("Warning: automatic storage blocked   •   F"+r.floor+" R"+r.number);
                }
            }
        }
        int waterBill=(int)waterDue;
        active.cash-=waterBill;waterDue-=waterBill;
        research.advance(steps,generating);
    }
    String label(Lab l){
        Room r=l.build.room;
        return r+"   /   Line "+(r.lines.indexOf(l)+1)+"    •    "+
            (!r.power.online?r.power.status():l.automation.hardware.stopped?"STOPPED":l.assigned?"Research":l.complete()?"Completed":l.ready?"Ready to deliver":l.running?(active.speed==0?"Paused":"Running"):
             l.connected()?"Idle":"Building");
    }
    void manage(App app){
        ArrayList<Lab> all=new ArrayList<>();
        DefaultListModel<String> model=new DefaultListModel<>();
        for(Room r:rooms)for(Lab l:r.lines){all.add(l);model.addElement(label(l));}
        JList<String> list=new JList<>(model);
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setSelectedIndex(all.indexOf(active));list.setVisibleRowCount(9);
        list.setFixedCellWidth(490);list.setFixedCellHeight(30);
        JScrollPane scroll=new JScrollPane(list);SwingUtilities.invokeLater(()->list.ensureIndexIsVisible(list.getSelectedIndex()));
        String[] options={"Open","Add line","Buy room…","New floor…","Cancel"};
        int action=JOptionPane.showOptionDialog(app,new Object[]{"Select a line to open or a floor to expand.",scroll},
            "Production manager",JOptionPane.DEFAULT_OPTION,JOptionPane.PLAIN_MESSAGE,null,options,options[0]);
        if(action<0||action>3||list.getSelectedIndex()<0)return;
        Lab target=all.get(list.getSelectedIndex());
        if(action>=2){
            JComboBox<Kind> type=new JComboBox<>(new Kind[]{Kind.GENERAL,Kind.INDUSTRIAL,Kind.STORAGE,Kind.RESEARCH});
            Integer[] sizes={8,12,16,20,24,28,32};
            JComboBox<Integer> w=new JComboBox<>(sizes),h=new JComboBox<>(sizes);
            w.setSelectedItem(16);h.setSelectedItem(16);
            JLabel total=new JLabel();
            Runnable refresh=()->{
                int cost=quote((int)w.getSelectedItem(),(int)h.getSelectedItem());
                total.setText(active.sandbox()?"Sandbox • free":cost/TILE_COST+" tiles × $"+TILE_COST+" = $"+cost+"    •    Balance $"+active.cash);
            };
            w.addActionListener(e->refresh.run());h.addActionListener(e->refresh.run());refresh.run();
            Object[] fields={action==3?"First room on a new floor":"Add to floor "+target.build.room.floor,
                type,"Width (tiles)",w,"Depth (tiles)",h,total};
            if(JOptionPane.showConfirmDialog(app,fields,"Purchase room",JOptionPane.OK_CANCEL_OPTION,JOptionPane.PLAIN_MESSAGE)!=0)return;
            Lab before=active;focus(target);
            if(!buy(action==3,(Kind)type.getSelectedItem(),(int)w.getSelectedItem(),(int)h.getSelectedItem())){
                focus(before);app.info("Insufficient funds. No purchase made.");return;
            }
        }else{
            focus(target);
            if(action==1)addLine();
        }
        app.showLine(this);
    }
    void save(Path p)throws IOException{
        sync();Files.createDirectories(p.getParent());
        Path tmp=Files.createTempFile(p.getParent(),"factory",".tmp");
        try{
            try(var out=new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(tmp)))){
                out.writeUTF("ChemStrap-Factory-17");out.writeDouble(waterDue);out.writeUTF(region.name());out.writeDouble(unbilled);out.writeLong(research.remainder);research.write(out);research.writeQueue(out);research.writeLog(out);out.writeInt(rooms.size());
                for(Room r:rooms){
                    out.writeInt(r.floor);out.writeInt(r.number);
                    out.writeUTF(r.kind.name());out.writeInt(r.width);out.writeInt(r.height);
                    out.writeBoolean(r.climate);out.writeUTF(r.station.name());r.power.write(out);r.water.write(out);r.stock.write(out);r.gas.write(out);r.separation.write(out);r.reactions.write(out);r.analysis.write(out);out.writeInt(r.lines.size());
                    for(Lab l:r.lines){out.writeBoolean(l==active);out.writeBoolean(l.assigned);out.writeInt(l.fraction);l.write(out);l.automation.write(out);l.automation.writeExtras(out);l.automation.writeControls(out);l.thermal.write(out);}
                }
            }
            Lab.backup(p,tmp);
        }finally{Files.deleteIfExists(tmp);}
    }
    static Factory load(Path p)throws IOException{
        try(var in=new DataInputStream(new BufferedInputStream(Files.newInputStream(p)))){
            String header=in.readUTF();
            boolean analytical=header.equals("ChemStrap-Factory-17");
            boolean reacting=analytical||header.equals("ChemStrap-Factory-16");
            boolean separated=reacting||header.equals("ChemStrap-Factory-15");
            boolean stocked=separated||header.equals("ChemStrap-Factory-14");
            boolean gases=stocked||header.equals("ChemStrap-Factory-13");
            boolean thermal=gases||header.equals("ChemStrap-Factory-12");
            boolean plumbing=thermal||header.equals("ChemStrap-Factory-11");
            boolean electricity=plumbing||header.equals("ChemStrap-Factory-10");
            boolean physical=electricity||header.equals("ChemStrap-Factory-9");
            boolean metered=physical||header.equals("ChemStrap-Factory-8");
            boolean controlled=metered||header.equals("ChemStrap-Factory-7");
            boolean logged=controlled||header.equals("ChemStrap-Factory-6");
            boolean queued=logged||header.equals("ChemStrap-Factory-5");
            boolean extended=queued||header.equals("ChemStrap-Factory-4");
            boolean specialized=extended||header.equals("ChemStrap-Factory-3");
            boolean modern=specialized||header.equals("ChemStrap-Factory-2");
            if(!modern&&!header.equals("ChemStrap-Factory-1"))return new Factory(Lab.read(in,header));
            Factory f=new Factory();
            if(plumbing){
                f.waterDue=in.readDouble();
                if(!Double.isFinite(f.waterDue)||f.waterDue<0)throw new IOException("Invalid water bill");
            }
            if(electricity){
                try{f.region=Power.Region.valueOf(in.readUTF());}
                catch(IllegalArgumentException e){throw new IOException("Invalid power region",e);}
                f.unbilled=in.readDouble();
                if(!Double.isFinite(f.unbilled)||f.unbilled<0||f.unbilled>=1)throw new IOException("Invalid power bill");
            }
            if(extended)f.research.remainder=in.readLong();
            if(specialized)f.research.read(in);
            if(queued)f.research.readQueue(in);
            if(logged)f.research.readLog(in);
            int count=in.readInt();
            for(int i=0;i<count;i++){
                int floor=in.readInt(),number=in.readInt();
                Room r;
                if(modern){
                    Kind kind;
                    try{kind=Kind.valueOf(in.readUTF());}catch(IllegalArgumentException ex){throw new IOException("Invalid room type",ex);}
                    int w=in.readInt(),h=in.readInt();
                    if(!dimension(w)||!dimension(h))throw new IOException("Invalid room dimensions");
                    r=new Room(floor,number,kind,w,h);
                }else r=new Room(floor,number);
                f.append(r);if(specialized)r.climate=in.readBoolean();
                if(queued)try{r.station=Research.Station.valueOf(in.readUTF());}
                catch(IllegalArgumentException ex){throw new IOException("Unknown research equipment",ex);}
                if(electricity)r.power.read(in);
                if(plumbing)r.water.read(in);
                if(stocked)r.stock.read(in,r.gas);
                if(gases)r.gas.read(in);
                if(separated)r.separation.read(in);
                if(reacting)r.reactions.read(in);
                if(analytical)r.analysis.read(in);
                int lines=in.readInt();
                if(lines<1||r.floor<1||r.number<1)throw new IOException("Invalid room");
                for(int k=0;k<lines;k++){
                    boolean selected=in.readBoolean();
                    boolean assigned=specialized&&in.readBoolean();
                    int fraction=specialized?in.readInt():0;
                    Lab l=Lab.read(in,in.readUTF());r.add(l);
                    if(controlled)l.automation.read(in);
                    if(metered)l.automation.readExtras(in);
                    if(physical)l.automation.readControls(in);
                    if(thermal)l.thermal.read(in,lines);else if(Thermal.loaded(l))l.thermal.fill(l);
                    if(!plumbing){r.water.delivered+=l.automation.water;r.water.intake+=l.automation.water;}
                    if(fraction<0||fraction>=100||assigned&&(l.running||l.ready||l.pos[1]<0))throw new IOException("Invalid line state");
                    l.assigned=assigned;l.fraction=fraction;
                    if(selected)f.active=l;
                }
                if(!r.plan(true))throw new IOException("Overlapping equipment or blocked routes");
            }
            if(f.research.stored>f.research.capacity())throw new IOException("Storage overflow");
            if(f.active==null)throw new IOException("Missing active line");
            return f;
        }
    }
}
