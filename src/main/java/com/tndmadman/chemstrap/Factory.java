package com.tndmadman.chemstrap;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import javax.swing.*;

final class Factory {
    static final int ROOM=250,FLOOR=500;
    static final class Room {
        final int floor,number;
        final ArrayList<Lab> lines=new ArrayList<>();
        Room(int floor,int number){this.floor=floor;this.number=number;}
        void add(Lab l){lines.add(l);l.build.room=this;}
        // Plan all links together. Only publish new routes if every line fits.
        boolean plan(boolean publish){
            boolean[] occupied=new boolean[Construction.CELLS];
            boolean[][] taken=new boolean[3][Construction.CELLS];
            ArrayList<int[][]> results=new ArrayList<>();
            for(Lab l:lines){
                Construction b=l.build;
                for(int i=0;i<b.size();i++){
                    var u=b.unit(i);
                    if(u.cell()<0)continue;
                    for(int j=0;j<u.height();j++){
                        int c=u.cell()+j*Construction.SIDE;
                        if(c>=occupied.length||occupied[c])return false;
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
        public String toString(){return "Floor "+floor+"   /   Room "+number;}
    }
    final ArrayList<Room> rooms=new ArrayList<>();
    Lab active;
    Factory(){}
    Factory(Lab l){
        Room r=new Room(1,1);rooms.add(r);r.add(l);active=l;r.plan(true);
    }
    Room room(){return active.build.room;}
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
    boolean buy(boolean newFloor){
        int price=active.sandbox()?0:newFloor?FLOOR:ROOM;
        if(active.cash<price)return false;
        int floor=room().floor,n=1;
        for(Room r:rooms){
            if(newFloor)floor=Math.max(floor,r.floor);
            else if(r.floor==floor)n++;
        }
        Room next=new Room(newFloor?floor+1:floor,n);
        active.cash-=price;
        rooms.add(next);next.add(new Lab(active.mode,active.cash));next.plan(true);
        focus(next.lines.get(0));return true;
    }
    int ready(){
        int n=0;for(Room r:rooms)for(Lab l:r.lines)if(l.ready)n++;
        return n;
    }
    void tick(){
        int steps=Lab.SPEED[active.speed];
        if(steps==0)return;
        for(Room r:rooms)for(Lab l:r.lines)if(l.running)
            for(int i=0;i<steps&&l.running;i++)l.step();
    }
    String label(Lab l){
        Room r=l.build.room;
        return r+"   /   Line "+(r.lines.indexOf(l)+1)+"    •    "+
            (l.complete()?"Completed":l.ready?"Ready to deliver":l.running?(active.speed==0?"Paused":"Running"):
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
        String[] options={"Open","Add line","Buy room"+(active.sandbox()?"":" $"+ROOM),
            "New floor"+(active.sandbox()?"":" $"+FLOOR),"Cancel"};
        int action=JOptionPane.showOptionDialog(app,new Object[]{"Select a line or expand its floor. Each room has 32 × 32 tiles.",
            "A new floor includes its first room. All lines share funds and speed.",scroll},
            "Production manager",JOptionPane.DEFAULT_OPTION,JOptionPane.PLAIN_MESSAGE,null,options,options[0]);
        if(action<0||action>3||list.getSelectedIndex()<0)return;
        Lab before=active;focus(all.get(list.getSelectedIndex()));
        if(action==1)addLine();
        if(action>=2&&!buy(action==3)){focus(before);app.info("Insufficient funds. No purchase made.");return;}
        app.showLine(this);
    }
    void save(Path p)throws IOException{
        sync();Files.createDirectories(p.getParent());
        Path tmp=Files.createTempFile(p.getParent(),"factory",".tmp");
        try{
            try(var out=new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(tmp)))){
                out.writeUTF("ChemStrap-Factory-1");out.writeInt(rooms.size());
                for(Room r:rooms){
                    out.writeInt(r.floor);out.writeInt(r.number);out.writeInt(r.lines.size());
                    for(Lab l:r.lines){out.writeBoolean(l==active);l.write(out);}
                }
            }
            Lab.backup(p,tmp);
        }finally{Files.deleteIfExists(tmp);}
    }
    static Factory load(Path p)throws IOException{
        try(var in=new DataInputStream(new BufferedInputStream(Files.newInputStream(p)))){
            String header=in.readUTF();
            if(!header.equals("ChemStrap-Factory-1"))return new Factory(Lab.read(in,header));
            Factory f=new Factory();
            int count=in.readInt();
            for(int i=0;i<count;i++){
                Room r=new Room(in.readInt(),in.readInt());f.rooms.add(r);
                int lines=in.readInt();
                if(lines<1||r.floor<1||r.number<1)throw new IOException("Invalid room");
                for(int k=0;k<lines;k++){
                    boolean selected=in.readBoolean();
                    Lab l=Lab.read(in,in.readUTF());r.add(l);
                    if(selected)f.active=l;
                }
                if(!r.plan(true))throw new IOException("Overlapping equipment or blocked routes");
            }
            if(f.active==null)throw new IOException("Missing active line");
            return f;
        }
    }
}
