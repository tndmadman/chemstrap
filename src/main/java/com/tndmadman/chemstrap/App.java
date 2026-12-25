package com.tndmadman.chemstrap;

import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.*;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;

public class App extends JPanel {
    static final int W=1280,H=800;
    static final int BG=0xECEFF1,PANEL=0xF8FAFB,INK=0x142728,MUTED=0x465B60,GREEN=0x46C878,LABEL=0x11623B,GOLD=0x805010,BLUE=0x63ceff;
    static final Path HOME=Path.of(System.getProperty("user.home"),".chemstrap");
    record Hit(Rectangle area,Runnable run){}
    final ArrayList<Hit> hits=new ArrayList<>();
    final Catalog book=new Catalog();
    Lab lab;
    Factory factory;
    static final int SIDE=Construction.SIDE, HALF=SIDE*40;
    static final double SCALE=.1975;
    void showLine(Factory world){
        boolean sameRoom=lab!=null&&lab.build.room==world.room();
        factory=world;lab=world.active;menu=false;if(!sameRoom)reset();cancel();
        message=world.label(lab);
        for(int i=0;i<3;i++)if(lab.pos[i]<0){choose(i);break;}
    }
    Graphics2D g;
    boolean menu=true,grid=true,auto=true;
    int[] route;
    int inspect=-1,testFrames;
    int tool=0,port=-1,mx=-1,my=-1,slot=1,previous=1;
    double zoom=1,dx,dy;
    String message="Select a tile for the feed tank.";
    Point drag;
    App(){
        try{book.mods(Path.of("mods"));}catch(Exception e){book.packs.add(e.toString());}
        setPreferredSize(new Dimension(W,H)); setBackground(Color.BLACK);
        MouseAdapter mouse=new MouseAdapter(){
            public void mouseMoved(MouseEvent e){mx=(int)((e.getX()-ox())/scale());my=(int)((e.getY()-oy())/scale());}
            public void mousePressed(MouseEvent e){
                mouseMoved(e);
                if(SwingUtilities.isMiddleMouseButton(e)&&!menu&&inspect<0&&inside()){drag=e.getPoint();return;}
                if(SwingUtilities.isRightMouseButton(e)){cancel();return;}
                for(Hit h:new ArrayList<>(hits))if(h.area.contains(mx,my)){h.run.run();repaint();return;}
                if(!menu&&inside()){
                    if(inspect<0&&adjacentClick())return;
                    if(e.isShiftDown()&&inspect<0){if(lab.build.locked())return;editTool(4);}
                    click(cell());
                }
            }
            public void mouseDragged(MouseEvent e){
                if(drag!=null){dx+=(e.getX()-drag.x)/scale();dy+=(e.getY()-drag.y)/scale();drag=e.getPoint();clamp();}
                mouseMoved(e);
            }
            public void mouseReleased(MouseEvent e){drag=null;}
            public void mouseWheelMoved(MouseWheelEvent e){
                mouseMoved(e);if(menu||inspect>=0||!inside())return;
                double old=zoom;zoom=Math.max(1,Math.min(12,zoom*Math.pow(1.12,-e.getPreciseWheelRotation())));
                dx=mx-476-(mx-476-dx)*zoom/old;dy=my-430-(my-430-dy)*zoom/old;clamp();
            }
        };
        addMouseListener(mouse);addMouseMotionListener(mouse);addMouseWheelListener(mouse);
        bind("ESCAPE",()->{if(!menu){if(inspect>=0||tool!=-1)cancel();else menu=true;}});
        String[] shortcuts={"S","M","control V","control C","control Z","control Y","A"};
        for(int k=0;k<shortcuts.length;k++){int action=k+4;bind(shortcuts[k],()->editTool(action));}
        bind("DELETE",()->editTool(11));
        bind("SPACE",()->{if(!menu){pause();}});
        bind("R",()->{if(!menu)ResearchPanel.open(this);});
        bind("I",()->{if(!menu)InventoryPanel.open(this,-1);});
        bind("F",()->{if(!menu)SeparationPanel.open(this,-1);});
        bind("B",()->{if(!menu)ReactionPanel.open(this,-1);});
        bind("N",()->{if(!menu)AnalysisPanel.open(this,-1);});
        bind("G",()->{if(!menu)GasPanel.open(this);});
        bind("T",()->{if(!menu)ThermalPanel.open(this);});
        bind("W",()->{if(!menu)WaterPanel.open(this);});
        bind("E",()->{if(!menu)PowerPanel.open(this);});
        bind("P",()->{if(!menu)ResearchPanel.open(this,true);});
        bind("L",()->{if(!menu)factory.manage(this);});
        bind("F5",()->{if(!menu)save();});bind("F9",()->load(slot));
        for(int k=0;k<3;k++){int n=k;bind(""+(k+1),()->{if(!menu)choose(n);});}
    }
    void bind(String key,Runnable r){
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(key),key);
        getActionMap().put(key,new AbstractAction(){public void actionPerformed(ActionEvent e){r.run();}});
    }
    double scale(){return Math.min(getWidth()/(double)W,getHeight()/(double)H);}
    double ox(){return (getWidth()-W*scale())/2;} double oy(){return (getHeight()-H*scale())/2;}
    void floorStep(int step){
        int floor=factory.room().floor+step;
        for(var r:factory.rooms)if(r.floor==floor){
            factory.focus(r.lines.get(0));showLine(factory);return;
        }
        message=step>0?"Top floor. Press L to buy a new floor.":"Already on the ground floor.";
    }
    void panTo(Factory.Room r){
        Factory.Room old=factory.room();
        if(r==old)return;
        double offset=(r.center-old.center)*zoom*SCALE;
        factory.focus(r.lines.get(0));lab=factory.active;
        dx+=offset;cancel();message=r.toString();
        for(int i=0;i<3;i++)if(lab.pos[i]<0){choose(i);break;}
    }
    void clamp(){
        if(factory==null||menu||inspect>=0)return;
        var current=factory.room();
        double world=current.center-dx/(zoom*SCALE);
        int right=0;
        Factory.Room target=current;
        for(var r:factory.rooms)if(r.floor==current.floor){
            right=Math.max(right,r.center);
            if(world>=r.center-r.radius()&&world<r.center+r.radius())target=r;
        }
        double extra=Math.max(0,current.radius()*zoom*SCALE-440);
        dx=Math.max((current.center-right)*zoom*SCALE-extra,Math.min(current.center*zoom*SCALE+extra,dx));
        dy=Math.max(-292*(zoom-1),Math.min(292*(zoom-1),dy));
        panTo(target);
    }
    boolean adjacentClick(){
        var current=factory.room();
        double wx=current.center+(mx-476-dx)/(zoom*SCALE),wy=(my-430-dy)/(zoom*SCALE);
        for(var r:factory.rooms)if(r!=current&&r.floor==current.floor&&Math.abs(wx-r.center)<r.radius()&&Math.abs(wy)<r.height*46.25){
            panTo(r);return true;
        }
        return false;
    }
    boolean inside(){return mx>=24&&mx<928&&my>=134&&my<728;}
    int cell(){
        int x=(int)Math.floor(((mx-476-dx)/(zoom*SCALE)+HALF)/80),y=(int)Math.floor(((my-430-dy)/(zoom*SCALE)+HALF)/80);
        return x<0||y<0||x>=SIDE||y>=SIDE||!factory.room().contains(y*SIDE+x)?-1:y*SIDE+x;
    }
    Stock.Kind vessel;
    Separation.Kind separator;
    Reactions.Device mixer;
    Analysis.Kind analyzer;
    Gas.Part gasDevice;
    Thermal.Device heating;
    Water.Part plumbing;
    Power.Part electrical;
    Hardware.Unit installing;
    void cancel(){analyzer=null;mixer=null;separator=null;vessel=null;gasDevice=null;heating=null;plumbing=null;electrical=null;installing=null;if(lab!=null)lab.build.selected.clear();inspect=-1;testFrames=0;tool=-1;port=-1;message="Select a machine to inspect it. Wheel zooms; middle drag pans.";}
    void choose(int n){installing=null;lab.build.selected.clear();inspect=-1;testFrames=0;tool=n;port=-1;message=n==3?"Select two adjacent process stages to connect.":"Place or move the "+Lab.TOOLS[n].toLowerCase()+" on an empty tile."; }
    void editTool(int action){
        if(menu||inspect>=0)return;
        Construction b=lab.build;
        if(b.locked()){message="Finish the batch before editing.";return;}
        switch(action){
            case 4->{tool=4;port=-1;message="Click machines to select. M moves, Ctrl+C copies, Ctrl+V pastes. A activates a spare.";}
            case 5->{if(b.selected.isEmpty()){message="Select equipment first.";return;}tool=5;message="Click the new top-left tile for the selected group.";}
            case 6->{if(b.clipboard.isEmpty()){message="Copy equipment first.";return;}tool=6;message="Click the top-left tile to paste spare equipment.";}
            case 7->{if(!b.selected.isEmpty()){b.clipboard=b.selection();message="Copied "+b.clipboard.size()+". Press Ctrl+V to paste.";}}
            case 8,9->{boolean ok=b.history(action==8);cancel();message=ok?"Layout restored.":"No more edits in that direction.";}
            case 11->{
                if(b.selected.isEmpty()||b.selected.first()<3){message="Select only spare machines to delete.";return;}
                if(b.edit(()->{for(int id:b.selected.descendingSet())b.copies.remove(id-3);},false)){
                    cancel();message="Spare equipment removed. Ctrl+Z to restore.";
                }
            }
            case 10->{
                if(b.selected.size()!=1||b.selected.first()<3){message="Select one spare (S) to put it in service.";return;}
                if(b.activate(b.selected.first())){cancel();message="Spare switched into service.";}else message="No clear pipe route.";
            }
        }
    }
    boolean place(int c,boolean preview){
        if(c<0||lab.at(c)>=0)return false;
        return lab.build.edit(()->{lab.place(tool,c);if(auto)lab.auto();},preview);
    }
    void connect(){
        if(lab.build.edit(lab::auto,false)){
            if(lab.connected())cancel();else message="Place all three machines first.";
        }else message="Route blocked or batch active. Try a different pipe level.";
    }
    void click(int c){
        if(c<0||inspect>=0)return;
        var analysis=factory.room().analysis;
        if(tool==21&&analyzer!=null){
            if(analysis.place(factory.room(),c,analyzer)){cancel();message="Instrument installed. Press N for analysis.";}
            else message="Choose a free tile inside the room.";
            return;
        }
        if(analysis.units.containsKey(c)){
            if(tool==-1)AnalysisPanel.open(this,c);
            return;
        }
        var reactions=factory.room().reactions;
        if(tool==20&&mixer!=null){
            if(reactions.place(factory.room(),c,mixer)){cancel();message="Mixer installed. Press B for reactions.";}
            else message="Choose a free tile inside the room.";
            return;
        }
        if(reactions.units.containsKey(c)){
            if(tool==-1)ReactionPanel.open(this,c);
            return;
        }
        var separation=factory.room().separation;
        if(tool==19&&separator!=null){
            if(separation.place(factory.room(),c,separator)){cancel();message="Separator installed. Press F for controls.";}
            else message="Choose a free tile inside the room.";
            return;
        }
        if(separation.units.containsKey(c)){
            if(tool==-1)SeparationPanel.open(this,c);
            return;
        }
        var stock=factory.room().stock;
        if(tool==18&&vessel!=null){
            if(stock.place(factory.room(),c,vessel)){cancel();message="Container installed. Press I to manage inventory.";}
            else message="Choose a free tile inside the room.";
            return;
        }
        if(stock.bins.containsKey(c)){
            if(tool==-1)InventoryPanel.open(this,c);
            return;
        }
        Gas gas=factory.room().gas;
        if(tool==17&&gasDevice!=null){
            if(gas.place(factory.room(),gasDevice,c)){cancel();message="Gas device installed. Press G for controls.";}
            else message="Choose a free tile inside the room.";
            return;
        }
        if(gas.cells.containsValue(c)){
            if(tool==-1)GasPanel.open(this);
            return;
        }
        if(tool==16&&heating!=null){
            if(lab.thermal.place(lab,heating,c)){cancel();message="Device placed. Press T to enable it.";}
            else message="Choose a free tile in this room.";
            return;
        }
        for(Lab owner:factory.room().lines)if(owner.thermal.cells.containsValue(c)){
            if(tool==-1){factory.focus(owner);showLine(factory);ThermalPanel.open(this);}
            return;
        }
        Water water=factory.room().water;
        if(tool==15&&plumbing!=null){
            if(water.place(factory.room(),plumbing,c)){cancel();message="Water device installed.";}
            else message="Select a free tile inside this room.";
            return;
        }
        if(water.cells.containsValue(c)){
            if(tool==-1)WaterPanel.open(this);
            return;
        }
        var panel=factory.room().power;
        if(tool==14&&electrical!=null){
            if(panel.place(factory.room(),electrical,c)){cancel();message="Electrical device installed.";}
            else message="Select a free tile inside this room.";
            return;
        }
        if(panel.cells.containsValue(c)){
            if(tool==-1)PowerPanel.open(this);
            return;
        }
        if(tool==12&&installing!=null){
            if(lab.automation.hardware.place(lab,c,installing)){cancel();message="Control device installed.";}
            else message="Choose a free tile inside this room.";
            return;
        }
        for(Lab owner:factory.room().lines){
            var device=owner.automation.hardware.units.get(c);
            if(device==null)continue;
            if(tool==13){
                owner.automation.hardware.units.remove(c);factory.room().plan(true);cancel();message="Device removed.";return;
            }
            if(tool==-1||device.type()==Hardware.Device.STOP){
                if(owner!=lab){factory.focus(owner);showLine(factory);cancel();}
                owner.automation.hardware.operate(this,device);
            }
            return;
        }
        if(tool==13)return;
        if(lab.assigned&&tool!=-1){message="Release the research filter to edit this line.";return;}
        int n=lab.at(c);
        if(n<0&&tool==-1)for(Lab other:factory.room().lines)if(other!=lab&&other.at(c)>=0){
            factory.focus(other);showLine(factory);return;
        }
        Construction b=lab.build;
        if(tool>=4){
            if(b.locked()){message="Finish the batch before editing.";return;}
            if(tool==4){
                if(n>=0&&!b.selected.add(n))b.selected.remove(n);
                message=b.selected.size()+" selected   /   M move   /   Ctrl+C copy   /   Ctrl+V paste   /   A activate spare";
            }else if(b.transfer(c,tool==6,false)){cancel();message="Layout updated. Ctrl+Z to undo.";}
            else message="No space or blocked pipe route. Try another tile.";
            return;
        }
        if(n>=3){message="Spare "+Lab.TOOLS[b.unit(n).type()]+". Select it and press A to activate.";return;}
        if(tool==-1){
            inspect=n;
            if(n>=0)message=switch(n){case 0->"Feed: 2 L solution with 6 g training dye and 5 g suspended grit.";case 1->"Filter: "+lab.grit+" g grit captured. Dissolved dye passes through.";default->"Receiver: "+(lab.ready?lab.volume()+" L ready for inspection.":"Waiting for a finished batch.");};
            return;
        }
        if(lab.running||lab.ready){message="Finish the batch before changing the line.";return;}
        if(tool==3){
            if(n<0)return;
            if(port<0){port=n;message="Selected "+Lab.TOOLS[n]+". Click a neighboring stage.";return;}
            if(Math.abs(port-n)==1){message=b.edit(()->lab.linked[Math.min(port,n)]=true,false)?"Pipe connected.":"No clear route. Change pipe level.";if(lab.connected())tool=-1;}
            else message="Connect feed to filter, then filter to receiver.";
            port=-1;return;
        }
        if(!place(c,false)){message="Footprint or pipe route blocked. Try another tile.";return;}
        for(int i=0;i<3;i++)if(lab.pos[i]<0){choose(i);return;}
        if(!lab.connected())choose(3);else{tool=-1;message="Line connected. Start filtration in the order panel.";}
    }
    void reset(){zoom=1;dx=dy=0;}
    void begin(String mode,int balance){
        showLine(new Factory(new Lab(mode,balance)));
    }
    void career(){
        JSpinner amount=new JSpinner(new SpinnerNumberModel(500,20,1000000,10));
        if(JOptionPane.showConfirmDialog(this,new Object[]{"Starting balance ($)",amount},"New career",JOptionPane.OK_CANCEL_OPTION)==0)begin("Career",(int)amount.getValue());
    }
    Path path(int s){return HOME.resolve("slot"+s+".dat");}
    void save(){
        try{factory.save(path(slot));message="Saved to slot "+slot+".";}catch(Exception e){info(e.toString());}
    }
    void load(int s){
        try{showLine(Factory.load(path(s)));slot=s;
        }catch(Exception e){info("Could not load slot "+s+". "+e.getMessage());}
    }
    void slots(boolean saving){
        String[] options=new String[3];
        for(int i=0;i<3;i++)options[i]="Slot "+(i+1)+(Files.exists(path(i+1))?"  •  In use":"  •  Empty");
        int n=JOptionPane.showOptionDialog(this,"Select a save slot",saving?"Save game":"Load game",0,-1,null,options,options[slot-1]);
        if(n<0)return;
        if(saving){if(Files.exists(path(n+1))&&JOptionPane.showConfirmDialog(this,"Replace this save?","Save",0)!=0)return;slot=n+1;save();}
        else load(n+1);
    }
    void resume(){
        if(lab!=null){menu=false;return;}
        int latest=0;long time=0;
        for(int i=1;i<=3;i++)if(path(i).toFile().lastModified()>time){time=path(i).toFile().lastModified();latest=i;}
        if(latest>0)load(latest);else info("No saved games yet. Choose New career, Campaign or Sandbox.");
    }
    void info(String s){JOptionPane.showMessageDialog(this,s,"ChemStrap",1);}
    void settings(){
        JCheckBox a=new JCheckBox("Show floor grid",grid),b=new JCheckBox("Automatically connect machines on placement",auto);
        if(JOptionPane.showConfirmDialog(this,new Object[]{a,b,"Wheel: zoom    Middle drag: pan    Space: pause","1–3: place    Right click: cancel    F5 / F9: quick save / load"},"Settings",2)==0){grid=a.isSelected();auto=b.isSelected();}
    }
    void catalog(){Reference.open(this);}
    static Color color(int n){return new Color(n);}
    void box(int x,int y,int w,int h,int c,int round){g.setColor(color(c));g.fillRoundRect(x,y,w,h,round,round);}
    void txt(String s,int x,int y,int size,int c){
        g.setFont(new Font("SansSerif",size>=18?1:0,size));g.setColor(color(c));g.drawString(s,x,y);
    }
    void plate(int x,int y,int w,int h){
        box(x,y+2,w,h,0xa3afb3,12);
        box(x,y,w,h,0x859598,12);
        box(x+1,y+1,w-2,h-2,PANEL,11);
        g.setPaint(new GradientPaint(x,y,Color.WHITE,x,y+h,color(0xdce3e6)));
        g.fillRoundRect(x+3,y+3,w-6,h-6,9,9);
        for(int a:new int[]{x+13,x+w-13})for(int b:new int[]{y+13,y+h-13}){
            box(a-5,b-5,10,10,0x829194,10);
            box(a-4,b-4,8,8,0xd5dddf,8);
            g.setColor(color(MUTED));g.drawLine(a-2,b+2,a+2,b-2);
        }
    }
    void button(String s,int x,int y,int w,int h,boolean on,Runnable r){
        Rectangle area=new Rectangle(x,y,w,h);boolean hover=area.contains(mx,my);
        box(x,y+2,w,h,0x9daaad,8);
        box(x,y,w,h,on||hover?LABEL:0x7c8e92,8);
        box(x+1,y+1,w-2,h-3,on?GREEN:hover?0xd1f5df:0xcbd4d7,7);
        g.setPaint(new GradientPaint(x,y,color(on?0x8be4ac:0xffffff),x,y+h-6,
                color(on?GREEN:hover?0xd1f5df:0xe2e7e9)));
        g.fillRoundRect(x+2,y+2,w-4,h-6,6,6);
        if(on||hover)box(x+4,y+6,4,h-13,on?LABEL:GREEN,3);
        txt(s,x+14,y+h/2+5,16,INK);hits.add(new Hit(area,r));
    }
    void menuScreen(){
        box(0,0,W,H,BG,0);
        plate(486,32,762,736);
        box(60,54,8,48,GREEN,2);
        for(int i=0;i<18;i++)for(int j=0;j<17;j++)box(512+41*i,62+j*41,2,2,0xc8d1d3,0);
        txt("CHEMSTRAP",79,99,48,INK);txt("PROCESS LAB    /    FOUNDATION   0.1",63,134,16,LABEL);
        String[] labels={"Continue","New career","Campaign","Sandbox","Load game","Mod manager","Settings","Developer tools","Credits"};
        Runnable[] actions={this::resume,this::career,()->begin("Campaign",500),()->begin("Sandbox",0),()->slots(false),
            ()->info("Catalog packs in ./mods  •  Restart to reload\n"+String.join("\n",book.packs)),
            this::settings,()->info("Simulation: 20 ticks per second at 1×\nCatalog entries: "+book.rows.size()+"\nSaves: "+HOME+"\n"+(lab==null?"No active lab":lab.mode+" / tick "+lab.ticks+" / shipped "+lab.sold)),
            ()->info("ChemStrap   •   tndmadman\nJava2D edition\nElement reference: IUPAC periodic table")};
        for(int i=0;i<labels.length;i++)button(labels[i],62,172+59*i,354,48,i==(lab==null&&!hasSave()?1:0),actions[i]);
        txt("FIRST CONTRACT",550,108,15,LABEL);txt("The cloudy shipment",548,157,36,INK);
        txt("Separate the grit. Keep the dissolved dye.",550,193,20,MUTED);
        pipe(646,380,1082,380,true,-1);
        for(int i=0;i<3;i++)machine(646+i*218,380,i,2.38,i==0?.94:.65,false);
        txt("Feed tank",597,512,18,INK);txt("Filter",835,512,18,INK);txt("Receiver",1035,512,18,INK);
        txt("Build a production line in your garage.",550,609,20,INK);
        txt("Choose Campaign for a guided three-batch order.",550,643,17,MUTED);
        button("Browse encyclopedia",550,678,230,45,false,this::catalog);
    }
    boolean hasSave(){return Files.exists(path(1))||Files.exists(path(2))||Files.exists(path(3));}
    void pipeSettings(){
        JPanel rows=new JPanel(new GridLayout(0,5,8,8));
        ArrayList<JComboBox<Construction.Layer>> levels=new ArrayList<>();
        int[] tint=lab.tint.clone();
        ArrayList<JComboBox<Lab.Pipe>> materials=new ArrayList<>();
        for(int i=0;i<2;i++){
            int n=i;
            rows.add(new JLabel(Lab.TOOLS[i]+" → "+Lab.TOOLS[i+1]));
            JComboBox<Lab.Pipe> choices=new JComboBox<>(Lab.Pipe.values());
            choices.setSelectedItem(lab.pipes[i]);materials.add(choices);rows.add(choices);
            var level=new JComboBox<>(Construction.Layer.values());
            level.setSelectedItem(lab.build.layers[i]);level.setEnabled(!lab.build.locked());levels.add(level);rows.add(level);
            JButton paint=new JButton(),reset=new JButton("Natural finish");
            Runnable refresh=()->{
                Lab.Pipe m=(Lab.Pipe)choices.getSelectedItem();
                int rgb=tint[n]<0?m.rgb:tint[n];
                Color c=color(rgb);
                paint.setBackground(c);paint.setOpaque(true);
                paint.setForeground(c.getRed()*3+c.getGreen()*6+c.getBlue()>1450?Color.BLACK:Color.WHITE);
                paint.setText(String.format("Color #%06X",rgb));
            };
            choices.addActionListener(e->refresh.run());
            paint.addActionListener(e->{
                Color picked=JColorChooser.showDialog(this,"Pipe color",paint.getBackground());
                if(picked!=null){tint[n]=picked.getRGB()&0xffffff;refresh.run();}
            });
            reset.addActionListener(e->{tint[n]=-1;refresh.run();});
            refresh.run();rows.add(paint);rows.add(reset);
        }
        if(JOptionPane.showConfirmDialog(this,rows,"Pipe finishes",JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE)==JOptionPane.OK_OPTION){
            if(!lab.build.locked()&&!lab.build.edit(()->{
                for(int i=0;i<2;i++)lab.build.layers[i]=(Construction.Layer)levels.get(i).getSelectedItem();
            },false)){info("No route at that level. Previous layout retained.");return;}
            for(int i=0;i<2;i++){
                lab.pipes[i]=(Lab.Pipe)materials.get(i).getSelectedItem();
                lab.tint[i]=tint[i];
            }
        }
    }
    void pipe(int x,int y,int u,int v,boolean flow,int index){
        Lab.Pipe m=index<0?Lab.Pipe.STEEL:lab.pipes[index];
        Color base=color(index<0||lab.tint[index]<0?m.rgb:lab.tint[index]);
        GeneralPath p=new GeneralPath();p.moveTo(x,y);
        if(route==null){p.lineTo(u,y);p.lineTo(u,v);}
        else for(int cell:route)p.lineTo(cell%SIDE*80-HALF+40,cell/SIDE*80-HALF+40);
        Color face=m==Lab.Pipe.GLASS?new Color(base.getRed(),base.getGreen(),base.getBlue(),135):base;
        g.setStroke(new BasicStroke(16,1,1));
        g.setColor(m==Lab.Pipe.GLASS?new Color(45,77,84,110):base.darker().darker());g.draw(p);
        g.setStroke(new BasicStroke(12,1,1));g.setColor(face);g.draw(p);
        g.translate(-3,-3);
        g.setStroke(new BasicStroke(m==Lab.Pipe.PVC?4:2,1,1));
        g.setColor(new Color(255,255,255,switch(m){case GLASS->220;case PVC->55;case STEEL->175;case COPPER->120;}));
        g.draw(p);g.translate(3,3);
        if(flow){
            g.setStroke(new BasicStroke(4,1,1,10,new float[]{9,14},23-(lab==null?0:lab.ticks*3%23)));
            g.setColor(color(BLUE));g.draw(p);
        }
        g.setStroke(new BasicStroke(1));
    }
    void pause(){
        if(lab.speed==0)lab.speed=previous;
        else{previous=lab.speed;lab.speed=0;}
    }
    double fill(int n){
        return n==0?1-lab.ticks/160.0:lab.ticks/160.0*lab.volume()/3;
    }
    void machine(int x,int y,int n,double z,double fill,boolean selected){
        AffineTransform t=g.getTransform();g.translate(x,y);g.scale(z,z);
        g.setColor(new Color(22,40,45,60));g.fillRoundRect(-31,-29,70,69,14,14);
        box(-34,-34,68,68,selected?GREEN:0x50636a,14);
        Shape surface=new RoundRectangle2D.Double(-31,-31,62,62,n==1?5:14,n==1?5:14);
        g.setPaint(new LinearGradientPaint(-31,-12,31,12,new float[]{0,.18f,.48f,.75f,1},
            new Color[]{color(0x89979c),color(0xf4f7f7),color(0x9daeb5),color(0xe0e6e9),color(0x71848e)}));
        g.fill(surface);
        Shape old=g.getClip();g.clip(surface);
        g.setStroke(new BasicStroke(.35f));
        for(int k=-30;k<31;k++){
            g.setColor(new Color(38,55,62,20+Math.floorMod(k*41,62)));
            g.drawLine(-31,k,31,k);
        }
        g.setStroke(new BasicStroke(1));g.setClip(old);
        for(int a:new int[]{-26,26})for(int b:new int[]{-26,26})box(a-2,b-2,4,4,0x45565d,4);
        g.setPaint(new GradientPaint(-24,-26,color(0xf0f3e9),17,23,color(0x657780),true));g.fillOval(-29,-29,58,58);
        g.setColor(color(n==2?0x9ad6e2:n==1?0x886b41:0x465862));g.drawOval(-27,-27,54,54);
        g.setColor(color(0x263a43));g.fillOval(-24,-24,48,48);
        Shape clip=g.getClip();g.clip(new Ellipse2D.Double(-21,-21,42,42));
        if(n==1){
            for(int i=-24;i<=24;i+=5){box(i,-24,3,48,0xe2c99d,0);box(i+2,-24,1,48,0x987450,0);}
            AffineTransform rotor=g.getTransform();
            if(!menu)g.rotate(lab.ticks*.08);
            box(-22,-3,44,6,0xc6d4ce,2);box(-3,-22,6,44,0xc6d4ce,2);
            box(-5,-5,10,10,0x35464d,10);g.setTransform(rotor);
        }else{
            int height=(int)(42*fill);
            g.setPaint(new GradientPaint(0,-21,color(0x69d5fe),0,21,color(0x1466a6)));
            g.fillRect(-21,21-height,42,height);
            if(n==0)for(int i=0;i<18;i++)box((i*13%36)-18,22-height+i*7%34,2,2,0xe9ce89,2);
            if(height>0){
                int level=21-height;
                g.setColor(new Color(139,218,249,145));
                g.fillOval(-21,level-2,42,4);
                g.setColor(color(0xc9efff));g.drawArc(-21,level-3,42,5,180,180);
            }
        }
        if(n!=1)Instruments.glass(this,n);
        g.setClip(clip);g.setColor(new Color(255,255,255,125));g.drawArc(-19,-19,38,38,72,76);
        box(-12,17,24,13,0x172a31,5);txt(new String[]{"IN","F","OUT"}[n],n==2?-10:-6,27,10,0xf3f7ee);
        for(int side:new int[]{-1,1}){
            box(side*31-4,-6,8,12,0x45565e,2);
            box(side*31-3,-5,6,10,0xc5cfd0,1);
            box(side*31-3,-3,6,2,0xf8ffff,0);
        }
        g.setStroke(new BasicStroke(.7f,1,1,10,new float[]{1,1},0));
        g.setColor(color(0x465960));g.drawOval(-28,-28,56,56);g.setStroke(new BasicStroke(1));
        Instruments.lamp(g,25,-25,5,menu?Instruments.State.IDLE:Instruments.state(lab,n),0);
        g.setTransform(t);
    }
    int x(int i){return lab.pos[i]%SIDE*80-HALF+40;}
    int y(int i){return lab.pos[i]/SIDE*80-HALF+40;}
    void outline(int cell,int h,int rgb){
        int x=cell%SIDE*80-HALF+2,y=cell/SIDE*80-HALF+2;
        g.setColor(new Color(rgb|0x37000000,true));g.fillRoundRect(x,y,76,h*80-4,10,10);
        g.setColor(color(rgb));g.setStroke(new BasicStroke(4));g.drawRoundRect(x,y,76,h*80-4,10,10);
        g.setStroke(new BasicStroke(1));
    }
    void floor(){
        Graphics2D orig=g;g=(Graphics2D)g.create();g.clipRect(24,132,904,596);
        box(24,76,904,652,0x263942,0);
        g.translate(476+dx,430+dy);g.scale(zoom*SCALE,zoom*SCALE);
        var current=factory.room();
        AffineTransform origin=g.getTransform();
        Lab active=lab;
        try{
            for(var r:factory.rooms)if(r.floor==current.floor){
                int offset=r.center-current.center;
                if(!g.getClipBounds().intersects(offset-r.radius(),-1480,2*r.radius(),2960))continue;
                g.translate(offset,0);
                lab=r==current?active:r.lines.get(0);
                drawRoom(r,r==current);
                g.setTransform(origin);
            }
        }finally{lab=active;}
        g.dispose();g=orig;
    }
    void drawRoom(Factory.Room room,boolean focused){
        AffineTransform camera=g.getTransform();
        double sx=room.width/10.,sy=room.height/8.;
        g.scale(sx,sy);Garage.draw(this);g.setTransform(camera);
        Rectangle visible=g.getClipBounds();
        for(int i=0;i<Construction.CELLS;i++){
            if(!room.contains(i))continue;
            int x=i%SIDE*80-HALF,y=i/SIDE*80-HALF;
            if(!visible.intersects(x,y,81,81))continue;
            box(x,y,81,81,grid?0xadb9bc:0xf5f6f4,0);
            int inset=grid?1:0;
            g.setPaint(new GradientPaint(x,y,Color.WHITE,x+46,y+80,color(0xe6eaeb+(i*7%5)*0x010101)));
            g.fillRoundRect(x+inset,y+inset,80-2*inset,80-2*inset,inset*4,inset*4);
            if(grid){box(x+3,y+2,74,2,0xffffff,2);box(x+3,y+77,74,1,0xd3dadc,1);}
        }
        g.scale(sx,sy);Garage.light(g);g.setTransform(camera);
        int h=room.height*40,w=room.width*40;
        if(room.number>1)passage(-room.radius(),-w);
        for(var next:factory.rooms)if(next.floor==room.floor&&next.number==room.number+1)passage(w,room.radius());
        if(room.kind!=Factory.Kind.GARAGE)roomFittings(room,w,h);
        ResearchBench.draw(g,room,factory.research.activeTicks);
        if(room.kind!=Factory.Kind.GARAGE||focused){
            g.setStroke(new BasicStroke(focused?16:10));g.setColor(color(room.color()));g.drawRect(-w,-h,2*w,2*h);g.setStroke(new BasicStroke(1));
        }
        room.power.draw(this,room);
        room.water.draw(this,room);
        GasDrawing.draw(this,room.gas);
        InventoryPanel.draw(this,room);
        SeparationPanel.draw(this,room);
        ReactionPanel.draw(this,room);
        AnalysisPanel.draw(this,room);
        Lab current=lab;
        try{
            for(Lab other:room.lines)if(other!=current){
                lab=other;drawLine(false);
            }
        }finally{lab=current;}
        drawLine(focused);
        for(Lab owner:room.lines)owner.automation.hardware.draw(this,owner);
        for(Lab owner:room.lines)owner.thermal.draw(this,owner);
    }
    void roomFittings(Factory.Room room,int w,int h){
        Graphics2D base=g;g=(Graphics2D)g.create();
        g.translate(-w*1.19,-h*.56);g.scale(w/1280.,h/1280.);
        switch(room.kind){
            case INDUSTRIAL -> {
                for(int i=0;i<3;i++){
                    box(-111,-248+i*164,218,148,0x415661,12);
                    for(int j=0;j<6;j++)box(-95,-230+i*164+j*20,187,12,0xa7b6ba,6);
                }
            }
            case STORAGE -> {
                box(-120,-255,235,500,0x394a4f,8);
                for(int y=-233;y<230;y+=118)for(int x=-105;x<100;x+=105){
                    box(x,y,90,99,0xb08d60,6);box(x+6,y+6,78,87,0xd0b185,6);
                    box(x+37,y+1,16,97,0xe7c99c,1);box(x+9,y+17,35,21,0xfff6e2,1);
                }
            }
            case RESEARCH -> {
                box(-120,-255,235,500,0xe1ebef,12);
                box(-105,-230,200,155,0x26383e,6);box(-89,-214,168,123,0x578491,4);
                box(-70,-55,135,43,0x879a9e,5);
                for(int y=37;y<215;y+=65)for(int x=-88;x<80;x+=60){
                    box(x,y,47,47,0x547481,46);box(x+5,y+5,37,37,0xadd9da,36);
                }
            }
            case GENERAL -> {
                box(-120,-255,235,500,0xb2c0c3,8);
                for(int y=-230;y<210;y+=115){
                    box(-108,y,210,103,0xe4ebed,8);box(-39,y+38,70,13,0x57686b,6);
                }
            }
            default -> {}
        }
        g.dispose();g=base;
    }
    void passage(int start,int end){
        box(start,-61,end-start+1,122,0x44585d,0);
        box(start,-53,end-start+1,106,0xe0dacc,0);
        for(int x=start+16;x<end-10;x+=32)box(x,-4,16,8,0x839790,1);
    }
    void drawLine(boolean active){
        Construction b=lab.build;
        int[][] routes=b.routed;
        if(routes!=null)for(int level=2;level>=0;level--)for(int i=0;i<2;i++){
            if(routes[i]==null||b.layers[i].ordinal()!=level)continue;
            if(level>0)g.setComposite(AlphaComposite.SrcOver.derive(level==1?.65f:.42f));
            route=routes[i];pipe(x(i),y(i),x(i+1),y(i+1),lab.running,i);route=null;
            g.setComposite(AlphaComposite.SrcOver);
        }
        for(int i=0;i<b.size();i++){
            Construction.Unit u=b.unit(i);
            if(u.cell()<0)continue;
            int x=u.cell()%SIDE*80-HALF+40,y=u.cell()/SIDE*80-HALF+40;
            if(!g.getClipBounds().intersects(x-40,y-40,80,160))continue;
            if(u.height()==2){
                box(x-34,y,68,112,0x45565d,12);
                g.setPaint(new GradientPaint(x-32,y,color(0x778990),x+5,y,color(0xe6eeef),true));
                g.fillRoundRect(x-31,y+10,62,98,10,10);
                box(x-26,y+48,52,5,0x52656a,2);box(x-26,y+91,52,5,0x52656a,2);
                box(x-8,y+59,16,27,0x263a43,5);
                int gauge=(int)(i<3?fill(u.type())*23:0);
                box(x-6,y+84-gauge,12,gauge,BLUE,2);
            }
            machine(x,y,u.type(),1,i<3?fill(u.type()):0,false);
            if(i>=3){
                box(x+12,y-35,22,22,0x354853,6);txt("S",x+18,y-19,14,0xffffff);
            }
            if(!active){box(x-34,y-34,21,20,0x21394c,5);txt(""+(lab.build.room.lines.indexOf(lab)+1),x-30,y-19,13,0xffffff);}
            if(active&&(b.selected.contains(i)||port==i))outline(u.cell(),u.height(),0x1976ef);
        }
        if(!active)return;
        int c=cell();
        if(c>=0&&tool>=0&&!b.locked()){
            if(tool<3)outline(c,b.heights[tool],place(c,true)?GREEN:0xe73838);
            else if(tool==5||tool==6){
                var group=tool==6?b.clipboard:b.selection();
                boolean ok=b.transfer(c,tool==6,true);
                int left=SIDE-1,top=SIDE-1;
                for(var u:group){left=Math.min(left,u.cell()%SIDE);top=Math.min(top,u.cell()/SIDE);}
                for(var u:group){
                    int col=c%SIDE+u.cell()%SIDE-left,row=c/SIDE+u.cell()/SIDE-top;
                    if(col<SIDE&&row<SIDE)outline(row*SIDE+col,u.height(),ok?GREEN:0xe73838);
                }
                if(!ok)outline(c,1,0xe73838);
            }
        }
    }
    void play(){
        box(0,0,W,H,BG,0);floor();
        txt("CHEMSTRAP",24,44,23,LABEL);Factory.Room room=factory.room();
        button("Lines ("+room.lines.size()+")",193,16,94,42,false,()->factory.manage(this));
        button("Separate [F]",291,16,127,42,false,()->SeparationPanel.open(this,-1));
        txt(lab.sandbox()?"Unlimited":"$"+lab.cash,428,44,20,GOLD);
        for(int i=0;i<5;i++){int n=i;button(i==0?"II":Lab.SPEED[i]+"×",570+i*61,16,56,42,i==lab.speed,()->lab.speed=n);}
        button("Reference",886,16,105,42,false,this::catalog);
        button("Stock [I]",996,16,93,42,room.stock.alert(),()->InventoryPanel.open(this,-1));
        button("Save",1094,16,75,42,false,()->slots(true));
        button("Menu",1174,16,82,42,false,()->menu=true);
        plate(944,76,312,652);
        box(964,281,270,1,0x9fafb1,0);
        box(964,418,270,1,0x9fafb1,0);
        txt(lab.sandbox()?"PRACTICE ORDER":"CUSTOMER ORDER",964,112,14,LABEL);
        txt(lab.target()==0?"Cloudy shipment":"Lighter shade",964,150,24,INK);
        txt("Clear blue solution   /   "+(lab.target()==0?"3":"2")+" g/L",964,182,16,INK);
        txt(lab.complete()?"3 of 3 delivered":(lab.sold%3)+" of 3 delivered",964,213,16,MUTED);
        for(int i=0;i<3;i++)box(964+92*i,228,85,6,i<lab.sold%3||lab.complete()?GREEN:0xb2bfc2,4);
        txt(lab.sandbox()?"No costs or payouts":"Cost $"+lab.batchCost()+"    /    Payout $"+lab.price(),964,264,16,GOLD);
        box(964,289,8,16,room.color(),2);
        txt(room.kind+"   "+room.width+" × "+room.height,980,302,13,LABEL);
        txt("Line "+(room.lines.indexOf(lab)+1)+"    /    "+factory.ready()+" ready across site",964,320,13,MUTED);
        for(int i=0;i<3;i++){
            if(lab.pos[i]>=0)Instruments.lamp(g,1152,336+i*31,7,Instruments.state(lab,i),0);
            txt(Lab.TOOLS[i],964,342+i*31,17,INK);
            txt(lab.pos[i]<0?"Place":lab.assigned&&i==1?"Study":i>0&&!lab.linked[i-1]?"Link":lab.running?(lab.speed==0?"Paused":"Running"):"Ready",1172,342+i*31,15,lab.pos[i]<0?GOLD:LABEL);
        }
        button("Thermal [T]",958,424,106,38,false,()->ThermalPanel.open(this));
        button("Gas [G]",1169,424,78,38,false,()->GasPanel.open(this));
        button("Water [W]",1069,424,95,38,false,()->WaterPanel.open(this));
        String status=lab.assigned?"Research in progress":lab.complete()?"Order complete":lab.running?"Filtering   "+(lab.ticks*100/160)+"%":lab.ready?lab.volume()+" L   /   "+(6/lab.volume())+" g/L   /   Clear":"Feed   2 L   /   6 g dye";
        if(Thermal.loaded(lab))status=lab.thermal.allLiquid()?status+"   "+Math.round(lab.thermal.temp())+" °C":lab.thermal.ice()>0?"Ice present":"Vapor present";
        txt(status,964,483,16,INK);box(964,499,270,7,0xb2bfc2,6);box(964,499,270*lab.ticks/160,7,GREEN,6);
        if(!room.power.online)button(room.power.status()+"   /   E",964,533,270,48,false,()->PowerPanel.open(this));
        else if(lab.automation.hardware.stopped)button("STOPPED   /   Reset",964,533,270,48,false,()->lab.automation.hardware.stopped=false);
        else if(!room.water.supply&&!lab.assigned&&!lab.complete()&&(!lab.ready||lab.extra!=lab.target()))button("Inlet closed   /   W",964,533,270,48,false,()->WaterPanel.open(this));
        else if(Thermal.loaded(lab)&&!lab.thermal.allLiquid())button("Phase hold   /   T",964,533,270,48,false,()->ThermalPanel.open(this));
        else if(lab.assigned)button("Release research filter",964,533,270,48,true,()->factory.research.assign(lab));
        else if(lab.complete())button("Return to menu",964,533,270,48,true,()->menu=true);
        else if(lab.ready){
            if(lab.extra==lab.target())button("Deliver batch",964,533,270,48,true,()->{lab.ship();message=lab.complete()?"Campaign complete. Three batches delivered.":"Delivered! Total shipments: "+lab.sold;});
            else button("Add 1 L water",964,533,270,48,true,lab::dilute);
        }else if(!lab.connected())button("Connect automatically",964,533,270,48,true,this::connect);
        else button(lab.running?(lab.speed==0?"Resume":"Pause"):"Start filtration",964,533,270,48,true,()->{
            if(lab.running){pause();}
            else if(lab.start()){cancel();message="The filter traps grit while dissolved dye passes through."; }
            else message="Insufficient funds for a batch.";
        });
        button(auto?"Auto-link  •  On":"Auto-link  •  Off",964,597,146,42,auto,()->{auto=!auto;if(auto&&!lab.build.locked())connect();});
        button("PLC  [P]",1116,597,118,42,lab.automation.enabled,()->ResearchPanel.open(this,true));
        button("Research",960,656,104,43,lab.assigned,()->ResearchPanel.open(this));
        button("Reset",1070,656,76,43,false,this::reset);
        button("Settings",1153,656,86,43,false,this::settings);
        for(int i=0;i<4;i++){int n=i;button(i==3?"Link ports":(i+1)+"  "+Lab.TOOLS[i],24+i*154,742,146,43,tool==i,()->choose(n));}
        button("Inspect",642,742,108,43,tool==-1,this::cancel);
        button("Pipes / levels",761,742,144,43,false,this::pipeSettings);
        button("Select",916,742,86,43,tool==4,()->editTool(4));
        button("Move",1010,742,76,43,tool==5,()->editTool(5));
        button("Undo",1094,742,76,43,false,()->editTool(8));
        button("Redo",1178,742,78,43,false,()->editTool(9));
        box(132,82,439,40,0xced8da,6);box(132,82,6,40,GREEN,2);
        int font=16;
        while(font>11&&g.getFontMetrics(new Font("SansSerif",Font.PLAIN,font)).stringWidth(message)>410)font--;
        if(factory.research.alertFrames>0){
            box(132,82,439,40,Research.ALERT_GOLD,6);
            txt(factory.research.alertText()+"    /    R → Log",146,108,15,INK);
        }else txt(message,146,108,font,INK);
        button("▼",24,82,46,40,false,()->floorStep(-1));
        button("▲",78,82,46,40,false,()->floorStep(1));
        button("Mix [B]",577,82,82,40,false,()->ReactionPanel.open(this,-1));
        button("Power [E]",664,82,98,40,!room.power.online,()->PowerPanel.open(this));
        button("Test [N]",767,82,89,40,false,()->AnalysisPanel.open(this,-1));
        button("Walls",861,82,67,40,false,()->Garage.edit(this));
        if(inspect>=0)Instruments.panel(this);
    }
    protected void paintComponent(Graphics gr){
        super.paintComponent(gr);g=(Graphics2D)gr.create();g.translate(ox(),oy());g.scale(scale(),scale());
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        hits.clear();if(menu)menuScreen();else play();g.dispose();
    }
    void tick(){
        if(!menu&&lab!=null){
            if(testFrames>0)testFrames--;
            boolean before=lab.running;
            if(factory.research.alertFrames>0)factory.research.alertFrames--;
            factory.tick();
            if(before&&lab.ready)message=lab.target()==0?"Clear solution ready. Deliver the batch to collect payment.":"Dilute to 2 g/L. Adding water changes volume while dye mass stays constant.";
        }
        repaint();
    }
    public static void main(String[] args){
        SwingUtilities.invokeLater(()->{
            JFrame f=new JFrame("ChemStrap  /  Garage Lab");App a=new App();f.setContentPane(a);
            f.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);f.pack();
            Dimension screen=Toolkit.getDefaultToolkit().getScreenSize();
            f.setSize(Math.min(screen.width-30,1296),Math.min(screen.height-70,840));
            f.setLocationRelativeTo(null);f.setVisible(true);new javax.swing.Timer(50,e->a.tick()).start();
        });
    }
}
