package com.tndmadman.chemstrap;
import java.nio.file.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;
import java.util.HashSet;
public final class Check {
    static void check(boolean ok){if(!ok)throw new AssertionError();}
    static void render(App a,String name)throws Exception{
        BufferedImage image=new BufferedImage(1280,800,BufferedImage.TYPE_INT_RGB);
        var g=image.createGraphics();a.paint(g);g.dispose();
        Files.createDirectories(Path.of("build"));
        ImageIO.write(image,"png",Path.of("build",name+".png").toFile());
    }
    static void layout(java.awt.Container parent){
        parent.doLayout();
        for(var c:parent.getComponents())if(c instanceof java.awt.Container child)layout(child);
    }
    static void reference(App a)throws Exception{
        Reference ref=new Reference(a.book);
        check(ref.indices.size()==118&&Reference.WEIGHT.length==118);
        var occupied=new HashSet<Integer>();
        for(int z=1;z<=118;z++){
            check(occupied.add(Reference.row(z)*19+Reference.column(z)));
            ref.tiles[z-1].doClick(0);check(ref.selected==z-1);
        }
        ref.query.setText("Au");check(ref.selected==78);
        ref.query.setText("118");check(ref.selected==117);
        ref.query.setText("");ref.filter.setSelectedIndex(8);check(ref.indices.size()==7);
        ref.filter.setSelectedIndex(0);ref.select(7);
        ref.setSize(1170,650);layout(ref);
        var out=new BufferedImage(1170,650,BufferedImage.TYPE_INT_RGB);
        var g=out.createGraphics();ref.printAll(g);g.dispose();
        ImageIO.write(out,"png",Path.of("build/reference.png").toFile());
        ref.left.setSelectedIndex(1);ref.query.setText("h2o");check(ref.selected==118);
        ref.query.setText("no such entry");check(ref.indices.isEmpty());
        for(String kind:new String[]{"Sample","Model","Phases","Hazards"}){
            var panel=new MaterialView(kind.equals("Hazards")?"Oxygen":"Water",kind);
            panel.setSize(300,415);var image=new BufferedImage(300,415,BufferedImage.TYPE_INT_RGB);
            var ink=image.createGraphics();panel.paint(ink);ink.dispose();
            ImageIO.write(image,"png",Path.of("build/"+kind+".png").toFile());
        }
    }
    static void construction(App a,Path dir)throws Exception{
        a.begin("Career",400);a.click(1023);check(a.lab.pos[0]==-1);
        a.click(20);a.click(52);check(a.lab.pos[1]==-1);
        a.click(25);a.click(28);check(a.lab.connected());
        Construction b=a.lab.build;
        a.editTool(4);a.click(52);a.click(25);a.editTool(7);a.editTool(6);
        a.click(62);check(b.size()==3);
        a.click(51);check(b.size()==5&&b.at(83)==3);
        a.editTool(4);a.click(51);a.click(56);a.editTool(5);a.click(52);
        check(b.at(52)==0&&b.at(51)==3);a.click(84);
        check(b.at(84)==3&&b.at(89)==4);
        a.editTool(8);check(b.at(51)==3);a.editTool(9);check(b.at(84)==3);
        a.editTool(4);a.click(89);a.editTool(10);check(a.lab.pos[1]==89);
        a.editTool(8);check(a.lab.pos[1]==25);
        a.editTool(4);a.click(89);a.editTool(5);a.click(22);
        check(b.at(22)==4&&b.routes()[0].length>6);
        check(b.edit(()->b.layers[0]=Construction.Layer.DEEP,false));
        check(b.routes()[0].length==6);
        a.editTool(4);a.click(28);a.click(25);a.editTool(5);
        a.mx=476;a.my=500;render(a,"construction");a.cancel();
        Path file=dir.resolve("construction.dat");a.lab.save(file);
        Lab saved=Lab.load(file);Files.delete(file);
        check(saved.build.size()==5&&saved.build.layers[0]==Construction.Layer.DEEP);
        check(saved.start()&&!saved.build.history(true));
        a.editTool(4);a.click(22);a.click(84);a.editTool(11);check(b.size()==3);
        a.editTool(8);check(b.size()==5);
        var before=b.snapshot();
        check(!b.edit(()->{
            b.layers[0]=Construction.Layer.SURFACE;
            for(int row=0;row<32;row++)b.copies.add(new Construction.Unit(1,row*32+23,1));
        },false));
        check(b.snapshot().equals(before));
    }
    static void analysis(Path dir)throws Exception{
        App app=new App();app.setSize(1280,800);app.begin("Career",1000);
        Factory f=app.factory;var room=f.room();var bank=room.analysis;
        for(var k:Analysis.Kind.values()){
            int cell=425+2*k.ordinal();app.tool=21;app.analyzer=k;app.click(cell);
            var u=bank.units.get(cell);check(u!=null&&!room.stock.place(room,cell,Stock.Kind.GLASS));
            u.impurity=.22;u.tracer=Analysis.Tracer.JADE;
            check(u.start(room,Analysis.Source.UNKNOWN,false).isEmpty());
            check(!u.start(room,Analysis.Source.UNKNOWN,false).isEmpty());
        }
        var vis=bank.units.get(429);check(bank.watts()>0);
        app.lab.speed=0;f.tick();check(vis.remaining==80);
        app.lab.speed=1;room.power.grid=false;f.tick();check(vis.remaining==80);
        room.power.grid=true;f.tick();check(vis.remaining==79);
        Path file=dir.resolve("analysis.dat");f.save(file);var copy=Factory.load(file);Files.delete(file);
        for(int i=0;i<79;i++){f.tick();copy.tick();}
        for(var e:bank.units.entrySet()){
            var u=e.getValue();var v=copy.room().analysis.units.get(e.getKey());
            check(u.measured()&&u.mean==v.mean&&u.sd>0&&u.tracer==v.tracer&&u.uncertainty>0);
            if(u.kind.trace())check(u.detected()&&u.contaminated()&&!u.over());
        }
        check(bank.watts()==0&&bank.units.get(427).over());
        double prior=vis.uncertainty;vis.calibrate();check(!vis.measured()&&vis.offset()==0);
        check(vis.start(room,Analysis.Source.UNKNOWN,true).isEmpty());bank.tick(room,80);
        check(vis.uncertainty<prior&&!vis.contaminated()&&vis.detected());
        var panel=new AnalysisPanel(f,429);panel.setSize(1080,640);layout(panel);
        long rp=f.research.points();panel.match.doClick(0);check(!vis.solved);
        panel.plot.dispatchEvent(new java.awt.event.MouseEvent(panel.plot,java.awt.event.MouseEvent.MOUSE_PRESSED,0,0,panel.plot.x(vis.position()),45,1,false));
        panel.match.doClick(0);check(!vis.solved);
        panel.guess.setSelectedItem(Analysis.Tracer.JADE);panel.match.doClick(0);panel.match.doClick(0);
        check(vis.solved&&f.research.points()==rp+2);
        var img=new BufferedImage(1080,640,BufferedImage.TYPE_INT_RGB);var g=img.createGraphics();panel.printAll(g);g.dispose();
        ImageIO.write(img,"png",Path.of("build/analysis.png").toFile());
        check(!vis.start(room,Analysis.Source.DYE,false).isEmpty());
        check(room.stock.place(room,460,Stock.Kind.GLASS));var bin=room.stock.bins.get(460);bin.move(10);
        check(vis.start(room,Analysis.Source.DYE,false).isEmpty());bank.tick(room,80);check(vis.over());
        check(vis.start(room,Analysis.Source.DYE,true).isEmpty());bank.tick(room,80);check(!vis.over()&&bin.amount==10);
        var ph=bank.units.get(425);ph.calibrate();check(ph.start(room,Analysis.Source.TAP,true).isEmpty());
        bank.tick(room,30);check(Math.abs(ph.mean-room.water.output(f.region).ph())<.15);
        var scale=bank.units.get(427);scale.calibrate();check(scale.start(room,Analysis.Source.WATER,true).length()>0);
        bin.content=Stock.Content.WATER;check(scale.start(room,Analysis.Source.WATER,true).isEmpty());
        bank.tick(room,30);check(!scale.over()&&Math.abs(scale.mean-10)<.03);
        app.zoom=2;render(app,"analyzers");
    }
    static void reactions(Path dir)throws Exception{
        App app=new App();app.setSize(1280,800);app.begin("Career",1000);
        Factory f=app.factory;var room=f.room();
        for(var d:Reactions.Device.values()){
            int cell=425+2*d.ordinal();app.tool=20;app.mixer=d;app.click(cell);
            var unit=room.reactions.units.get(cell);check(unit!=null&&!room.stock.place(room,cell,Stock.Kind.GLASS));
            unit.recipe=Reactions.Recipe.values()[d.ordinal()%3];check(unit.start(app.lab)&&!unit.start(app.lab));
        }
        int demand=room.reactions.watts();check(demand>0);
        var first=room.reactions.units.get(425);app.lab.speed=0;f.tick();check(first.ticks==0);
        app.lab.speed=1;room.power.grid=false;f.tick();check(first.ticks==0);room.power.grid=true;
        for(int i=0;i<80;i++)f.tick();
        check(first.ticks==80&&first.temp<22&&room.reactions.units.get(433).feed()==.4);
        Path file=dir.resolve("rx.dat");f.save(file);Factory fast=Factory.load(file);Files.delete(file);
        fast.active.speed=4;
        for(int i=0;i<500;i++){fast.tick();for(int j=0;j<10;j++)f.tick();}
        for(var e:room.reactions.units.entrySet()){
            var u=e.getValue();var v=fast.room().reactions.units.get(e.getKey());
            check(!u.running()&&u.phase==v.phase&&u.main==v.main&&u.side==v.side&&u.energy==v.energy&&u.ticks==v.ticks);
            check(Math.abs(u.input()-u.accounted())<1e-6);
            if(u.recipe==Reactions.Recipe.SYNTH)check(u.phase==Reactions.Phase.EQUILIBRIUM&&u.side>0);
            else check(u.phase==Reactions.Phase.COMPLETE&&u.main==u.limit());
        }
        check(room.reactions.watts()==0);
        int slow=0;
        for(var mod:new Reactions.Modifier[]{Reactions.Modifier.Inhibitor,Reactions.Modifier.Normal,Reactions.Modifier.Catalyst}){
            var u=new Reactions.Unit(Reactions.Device.STIRRER);u.modifier=mod;u.recipe=Reactions.Recipe.FIZZ;
            check(u.start(app.lab));while(u.running()&&u.ticks<3000)u.step();
            check(!u.running()&&u.remainingA()>6&&u.remainingB()==0&&(slow==0||u.ticks<slow));slow=u.ticks;
        }
        var panel=new ReactionPanel(f,425);panel.setSize(1050,610);layout(panel);
        var img=new BufferedImage(1050,610,BufferedImage.TYPE_INT_RGB);var g=img.createGraphics();panel.printAll(g);g.dispose();
        ImageIO.write(img,"png",Path.of("build/reactions.png").toFile());
        panel.sell.doClick(0);check(first.idle()&&!first.collect(app.lab));
        panel.recipe.setSelectedItem(Reactions.Recipe.SYNTH);panel.a.setValue(30);panel.b.setValue(30);panel.speed.setValue(100);
        panel.run.doClick(0);check(first.running()&&!panel.recipe.isEnabled());
        for(int i=0;i<500;i++)f.tick();
        check(first.phase==Reactions.Phase.UNCONTROLLED&&first.payout()==0&&f.research.incidents.getFirst().startsWith("Fault:"));
        panel.list.setSelectedValue(433,true);panel.sell.doClick(0);panel.repeat.doClick(0);panel.run.doClick(0);
        var flow=room.reactions.units.get(433);check(flow.repeat&&flow.running());
        f.save(file);var saved=Factory.load(file);Files.delete(file);
        check(saved.room().reactions.units.get(433).repeat);
        for(int i=0;i<1200;i++)f.tick();
        check(flow.cycles>0&&flow.running());panel.repeat.doClick(0);
        for(int i=0;i<1200;i++)f.tick();
        check(!flow.running()&&!flow.repeat&&flow.phase==Reactions.Phase.COMPLETE);
        app.zoom=2;render(app,"mixers");
    }
    static void separation(Path dir)throws Exception{
        App app=new App();app.setSize(1280,800);app.begin("Career",500);
        Factory f=app.factory;var r=f.room();var sep=r.separation;
        for(var k:Separation.Kind.values()){
            int cell=425+2*k.ordinal();
            app.tool=19;app.separator=k;app.click(cell);
            var u=sep.units.get(cell);check(u!=null&&!r.stock.place(r,cell,Stock.Kind.GLASS));
            for(int i=k.min;i<=k.max;i++){
                u.setting=i;var s=u.split();
                check(s.target()>=0&&s.target()<=k.grams&&s.impurity()>=0&&s.impurity()+s.condensate()<=1000-k.grams);
                check(s.product()+s.residue()+s.condensate()==1000&&u.duration()>0);
            }
            u.setting=k.initial;check(u.start(app.lab)&&!u.start(app.lab));
        }
        app.lab.speed=0;f.tick();check(sep.units.get(425).elapsed==0);
        app.lab.speed=1;r.power.grid=false;f.tick();check(sep.units.get(425).elapsed==0);
        r.power.grid=true;f.tick();check(sep.units.get(425).elapsed==1&&r.power.gridWh>0);
        var path=dir.resolve("separation.dat");f.save(path);f=Factory.load(path);
        r=f.room();sep=r.separation;check(sep.units.size()==8&&sep.units.get(425).elapsed==1);
        for(int i=0;i<600;i++)f.tick();
        for(var u:sep.units.values()){
            check(u.productPending&&u.residuePending&&(u.wattTicks>0||u.kind==Separation.Kind.FUNNEL));
            check(u.collect(f,false,false)&&!u.collect(f,false,false)&&!u.start(f.active));
            if(u.kind!=Separation.Kind.STILL)check(u.collect(f,true,false)&&!u.collect(f,true,false));
        }
        f.save(path);f=Factory.load(path);Files.delete(path);Files.delete(dir.resolve("separation.dat.bak"));r=f.room();sep=r.separation;
        var still=sep.units.get(429);check(!still.collect(f,true,true)&&still.productPending&&!still.residuePending);
        check(r.stock.place(r,460,Stock.Kind.GLASS));r.stock.bins.get(460).content=Stock.Content.WATER;
        check(still.collect(f,true,true)&&r.stock.bins.get(460).amount==still.split().target());
        var filter=sep.units.get(425);int clogged=filter.duration();
        filter.pressure=90;check(filter.duration()<clogged);
        for(int i=0;i<4&&filter.clog<100;i++){
            check(filter.start(f.active));filter.tick(filter.duration());
            check(filter.collect(f,true,false)&&filter.collect(f,false,false));
        }
        check(filter.clog==100&&!filter.start(f.active)&&filter.replace(f.active)&&filter.clog==0);
        var panel=new SeparationPanel(f,425);panel.setting.setValue(15);check(filter.setting==15&&filter.split().impurity()==0);
        panel.start.doClick(0);check(filter.running&&!panel.setting.isEnabled());
        panel.setSize(1050,610);layout(panel);
        var img=new BufferedImage(1050,610,BufferedImage.TYPE_INT_RGB);var g=img.createGraphics();panel.printAll(g);g.dispose();
        ImageIO.write(img,"png",Path.of("build/separation.png").toFile());
        app.zoom=2;render(app,"separators");
    }
    static void storage(Path dir)throws Exception{
        App app=new App();app.setSize(1280,800);app.begin("Career",500);
        app.click(493);app.click(497);app.click(500);app.cancel();
        Factory f=app.factory;var room=f.room();Stock s=room.stock;
        check(!s.place(room,493,Stock.Kind.GLASS));
        for(int i=0;i<4;i++)check(s.place(room,425+2*i,Stock.Kind.BOTTLE));
        check(f.research.freeBatches()==2);s.auto=true;check(app.lab.start());
        for(int i=0;i<160;i++)f.tick();
        check(!app.lab.ready&&f.research.availableBatches()==1&&f.research.stored==0);
        for(var b:s.bins.values())check(b.amount==500&&b.move(1)==0);
        check(f.research.retrieve()&&!f.research.retrieve()&&f.research.store());
        s.bins.get(425).sealTicks=143999;app.lab.speed=0;f.tick();check(s.bins.get(425).spill==0);
        app.lab.speed=1;f.tick();
        check(Automation.Sensor.LEAK.read(app.lab)==1&&!f.research.retrieve());
        check(s.bins.get(425).amount==495&&s.bins.get(425).spill==5);
        for(var b:s.bins.values())if(!b.leaking)b.move(-100);
        for(var kind:Stock.Kind.values())if(kind!=Stock.Kind.BOTTLE)check(s.place(room,431+kind.ordinal()*2,kind));
        Stock.Bin water=s.bins.get(433);water.content=Stock.Content.WATER;water.move(1500);
        double before=room.water.intake;check(app.lab.start());check(room.water.intake==before+.5&&water.amount==0);
        check(room.gas.place(room,Gas.Part.CYLINDER,456));room.gas.refill(2);
        var pressure=s.bins.get(443);check(pressure.gasTransfer(room.gas,true)&&pressure.amount==4000);
        check(room.gas.accounted()==room.gas.imported);
        app.zoom=2;render(app,"containers");
        InventoryPanel panel=new InventoryPanel(f,443);panel.setSize(1050,610);layout(panel);
        var img=new BufferedImage(1050,610,BufferedImage.TYPE_INT_RGB);var g=img.createGraphics();panel.printAll(g);g.dispose();
        ImageIO.write(img,"png",Path.of("build/inventory.png").toFile());
        Path file=dir.resolve("inventory.dat");f.save(file);var loaded=Factory.load(file);Files.delete(file);
        var restored=loaded.room().stock;
        check(restored.auto&&restored.bins.get(425).spill==5&&restored.bins.get(425).leaking);
        check(restored.bins.get(443).gasTransfer(loaded.room().gas,false)&&loaded.room().gas.cylinder==4);
        InventoryPanel cleanup=new InventoryPanel(loaded,425);cleanup.repair.doClick(0);cleanup.clean.doClick(0);
        check(!restored.alert()&&restored.cleaned==5);
    }
    static void gases(Path dir)throws Exception{
        App a=new App();a.setSize(1280,800);a.begin("Career",500);
        Factory f=a.factory;var room=f.room();Gas g=room.gas;
        int[] cells={426,490,487,493,496,499,502,595,403};int i=0;
        for(var p:Gas.Part.values())check(g.place(room,p,cells[i++]));
        check(!room.power.place(room,Power.Part.PANEL,426));
        g.real=false;check(g.pressure()==g.ideal());
        g.real=true;check(g.pressure()!=g.ideal()&&g.amount()==2);
        g.refill(2);g.fillSample(room);g.fillSample(room);check(room.water.delivered==2);
        g.on.add(Gas.Part.COMPRESSOR);g.on.add(Gas.Part.CYLINDER);
        a.lab.speed=0;f.tick();check(g.tank==0&&g.cylinder==4);
        a.lab.speed=1;for(i=0;i<80;i++)f.tick();
        check(g.tankTemp>Gas.AMBIENT&&g.temperature<Gas.AMBIENT&&g.water[2]>0&&g.flow>0);
        check(g.bottom[2]>g.top[2]&&Math.abs(g.accounted()-g.imported)<1e-8);
        check(Automation.Sensor.G_PRESS.read(a.lab)>100&&Automation.Sensor.G_FLOW.read(a.lab)>0);
        a.zoom=2;render(a,"gas-floor");
        GasPanel panel=new GasPanel(room);panel.setSize(1000,610);layout(panel);
        var img=new BufferedImage(1000,610,BufferedImage.TYPE_INT_RGB);
        var pen=img.createGraphics();panel.printAll(pen);pen.dispose();
        ImageIO.write(img,"png",Path.of("build/gas-panel.png").toFile());
        double remaining=g.cylinder;g.exchange(1);
        check(g.returned==remaining&&g.species==1&&!g.runs(Gas.Part.CYLINDER)&&Math.abs(g.accounted()-g.imported)<1e-8);
        g.on.clear();g.on.add(Gas.Part.SCRUBBER);g.on.add(Gas.Part.VACUUM);
        room.power.grid=false;f.tick();check(g.scrubbed==0&&Gas.sum(g.exhaust)==0);
        room.power.grid=true;f.tick();check(g.scrubbed>0&&Gas.sum(g.exhaust)>0);
        Path file=dir.resolve("gas.dat");f.save(file);Factory loaded=Factory.load(file);Files.delete(file);
        Gas restored=loaded.room().gas;check(restored.cells.equals(g.cells)&&restored.on.equals(g.on));
        check(restored.pressure()==g.pressure()&&restored.water[2]==g.water[2]);
        restored.on.add(Gas.Part.VENT);restored.on.add(Gas.Part.TANK);loaded.active.speed=4;
        for(i=0;i<800;i++)loaded.tick();
        check(Math.abs(restored.accounted()-restored.imported)<1e-7);
        Gas test=new Gas();test.bottom[1]=1;test.bottom[2]=1;
        for(i=0;i<500;i++)test.mix();
        check(test.top[1]>test.bottom[1]&&test.bottom[2]>test.top[2]&&Math.abs(test.amount()-2)<1e-9);
    }
    static void thermal(Path dir)throws Exception{
        App app=new App();app.setSize(1280,800);app.begin("Career",500);
        app.click(493);app.click(497);app.click(500);app.cancel();
        Factory f=app.factory;Lab a=app.lab;Thermal t=a.thermal;
        int n=0;
        for(var d:Thermal.Device.values()){
            check(!t.place(a,d,493));
            check(t.place(a,d,422+2*n++));
        }
        check(a.start());check(Math.abs(t.temp()-16)<1e-8);
        t.selected=Thermal.Device.HEATER;t.enabled=true;t.insulation=100;
        double old=t.h;a.speed=0;f.tick();check(t.h==old);
        a.speed=1;f.tick();check(t.h>old&&t.input>0&&Power.load(a)==9900);
        app.zoom=2;render(app,"thermal-floor");
        ThermalPanel panel=new ThermalPanel(a);panel.setSize(990,570);layout(panel);
        var img=new BufferedImage(990,570,BufferedImage.TYPE_INT_RGB);
        var g=img.createGraphics();panel.printAll(g);g.dispose();
        ImageIO.write(img,"png",Path.of("build/thermal.png").toFile());
        t.h=Thermal.BOIL;t.target=115;f.tick();check(t.temp()==100&&t.steam()>0&&a.ticks==1);
        t.selected=Thermal.Device.CHILLER;t.target=-10;
        t.h=Thermal.BOIL+10;old=t.steam();f.tick();check(t.steam()<old);
        t.h=Thermal.FUSION/2;old=t.ice();f.tick();check(t.ice()>old&&t.temp()==0&&t.condensedLiters(a)>2);
        Path p=dir.resolve("thermal.dat");f.save(p);var loaded=Factory.load(p);Files.delete(p);
        var saved=loaded.active.thermal;
        check(saved.h==t.h&&saved.cells.equals(t.cells)&&saved.enabled&&saved.target==-10);
        t.selected=Thermal.Device.BOILER;t.target=105;old=t.ice();f.tick();check(t.ice()<old);
        t.h=Thermal.liquid(75);t.enabled=false;t.insulation=0;f.tick();check(t.temp()<75);
        t.insulation=100;old=t.h;f.tick();check(t.h==old);
        Lab b=f.addLine();app.showLine(f);app.click(589);app.click(593);app.click(596);check(b.start());
        b.thermal.insulation=100;t.selected=Thermal.Device.EXCHANGER;t.enabled=true;t.partner=1;t.target=30;
        double total=t.h*a.volume()+b.thermal.h*b.volume();
        f.tick();check(t.input<0&&b.thermal.input>0);app.zoom=2;render(app,"exchange");
        check(Math.abs(t.h*a.volume()+b.thermal.h*b.volume()-total)<1e-8);
        t.enabled=false;for(int i=0;i<160;i++)f.tick();
        check(a.ready);t.h=Thermal.FUSION/2;check(!a.ship()&&!a.dilute()&&!f.research.store(a));
        t.h=Thermal.liquid(40);check(a.dilute()&&Math.abs(t.temp()-32)<1e-8);
    }
    static void water(Path dir)throws Exception{
        App a=new App();a.setSize(1280,800);a.begin("Career",500);
        a.click(493);a.click(497);a.click(500);
        Factory f=a.factory;Factory.Room room=f.room();Water w=room.water;
        check(w.output(f.region).equals(Water.source(f.region)));
        int i=0;
        for(Water.Part p:Water.Part.values()){
            check(!w.place(room,p,493));check(w.place(room,p,427+2*i++));
        }
        check(!room.power.place(room,Power.Part.METER,427));
        check(!w.place(room,Water.Part.MAIN,429)&&w.cells.get(Water.Part.MAIN)==427);
        var raw=Water.source(f.region);var treated=w.output(f.region);
        check(treated.impurity()<raw.impurity()&&treated.minerals()<raw.minerals()&&treated.purity()>raw.purity());
        check(treated.pressure()==170&&treated.recovery()<1&&treated.gases()<raw.gases());
        check(Automation.Sensor.W_PRESS.read(a.lab)==170&&Automation.Sensor.W_YIELD.read(a.lab)==62);
        check(a.lab.start()&&!a.lab.start());f.tick();
        check(w.delivered==2&&Math.abs(w.intake*treated.recovery()-2)<1e-8&&room.power.demand(room)==2315);
        check(a.lab.ticks==0&&a.lab.fraction==75);
        w.supply=false;f.tick();check(a.lab.fraction==75&&room.power.demand(room)==0&&w.pressure(f.region)==0);
        w.supply=true;
        double cost=w.cost;int fraction=a.lab.fraction;
        a.lab.speed=0;f.tick();check(w.cost==cost&&a.lab.fraction==fraction);
        a.lab.speed=1;a.zoom=3;a.cancel();render(a,"plumbing");
        WaterPanel panel=new WaterPanel(room);panel.setSize(1050,600);layout(panel);
        var img=new BufferedImage(1050,600,BufferedImage.TYPE_INT_RGB);var g=img.createGraphics();
        panel.printAll(g);g.dispose();ImageIO.write(img,"png",Path.of("build/water.png").toFile());
        for(var box:panel.treatment)box.doClick(0);
        check(w.output(f.region).recovery()==1&&w.treatmentWatts()==0);
        double prev=w.intake;
        for(int j=0;j<200;j++)f.tick();
        check(a.lab.ready&&a.lab.dilute()&&!a.lab.dilute());
        check(w.intake==prev+1&&w.delivered==3&&a.lab.automation.water==3);
        f.region=Power.Region.COAST;double old=w.cost;w.drawWater(f,1000);f.tick();
        check(Math.abs(w.cost-old-3.25)<1e-8&&f.active.cash==477);
        Path file=dir.resolve("water.dat");f.save(file);Factory loaded=Factory.load(file);Files.delete(file);
        var saved=loaded.room().water;
        check(saved.cells.equals(w.cells)&&!saved.still&&!saved.ro&&!saved.filter&&saved.cost==w.cost&&loaded.waterDue==f.waterDue);
        a.begin("Sandbox",0);a.factory.room().water.drawWater(a.factory,1000);a.tick();
        check(a.lab.cash==0&&a.factory.waterDue==0);
    }
    static void power(Path dir)throws Exception{
        App app=new App();app.setSize(1280,800);app.begin("Career",500);
        app.click(493);app.click(497);app.click(500);
        Factory f=app.factory;Factory.Room room=f.room();Power p=room.power;
        int n=0;
        for(Power.Part part:Power.Part.values()){
            check(!p.place(room,part,493));
            check(p.place(room,part,427+2*n++));
        }
        check(!p.place(room,Power.Part.PANEL,429)&&p.cells.get(Power.Part.PANEL)==427);
        p.supply=Power.Supply.DC;check(p.volts()==48&&p.amps(480)==10&&p.resistance(480)==4.8);
        p.supply=Power.Supply.THREE;
        check(p.volts()==800&&Math.abs(p.amps(900)-900/(800*.92*Math.sqrt(3)))<.00001);
        p.supply=Power.Supply.SINGLE;p.breaker=2;check(app.lab.start());f.tick();
        check(p.tripped&&!p.online&&app.lab.ticks==0);
        p.tripped=false;p.breaker=15;p.fuse=2;f.tick();
        check(p.blown&&!p.online&&app.lab.ticks==0);
        p.blown=false;p.fuse=20;for(int i=0;i<60;i++)f.tick();
        check(p.gridWatts>1400&&p.charge>0&&app.lab.ticks==60);
        double amount=p.charge,energy=p.gridWh;
        app.lab.speed=0;f.tick();check(p.charge==amount);app.lab.speed=1;
        app.zoom=3;app.cancel();render(app,"circuit");
        var panel=new PowerPanel(room);panel.setSize(990,610);layout(panel);
        var img=new BufferedImage(990,610,BufferedImage.TYPE_INT_RGB);
        var g=img.createGraphics();panel.printAll(g);g.dispose();
        ImageIO.write(img,"png",Path.of("build/power.png").toFile());
        p.grid=false;f.tick();check(p.charge<amount&&p.gridWh==energy&&app.lab.ticks==61);
        f.region=Power.Region.COAST;
        Path path=dir.resolve("power.dat");f.save(path);Factory restored=Factory.load(path);Files.delete(path);
        Power saved=restored.room().power;
        check(!saved.grid&&saved.charge==p.charge&&saved.cells.equals(p.cells)&&restored.region==f.region&&restored.unbilled==f.unbilled);
        for(int i=0;i<60;i++)restored.tick();
        check(!saved.online&&restored.active.ticks<100);
        saved.grid=true;restored.tick();check(saved.online);
        double oldCost=saved.cost,oldWh=saved.gridWh;double before=restored.unbilled;int cash=restored.active.cash;
        saved.tick(restored.room(),720000);
        check(Math.abs(saved.cost-oldCost-(saved.gridWh-oldWh)*.24/1000)<1e-8);
        check(restored.active.cash==cash-(int)(before+saved.gridWatts*10/1000*.24));
        check(Power.WIRES.length==6);
    }
    static void controls(Path dir)throws Exception{
        App app=new App();app.setSize(1280,800);app.begin("Career",500);
        app.click(493);app.click(497);app.click(500);
        Lab l=app.lab;Factory site=app.factory;Automation plc=l.automation;
        Hardware hw=plc.hardware;
        var c=new Automation.Contact(Automation.Sensor.IDLE,Automation.Op.EQ,1);
        for(var gate:Automation.Gate.values()){
            var r=new Automation.Rule(c.sensor(),c.op(),1,Automation.Action.HOLD,c,gate);
            check(r.matches(l)==(gate==Automation.Gate.AND||gate==Automation.Gate.OR));
        }
        plc.program.compile("SUB TEST\nCOUNT R0 IDLE\nEND\nCALL TEST\nTIMER R1 IDLE 1\nADD R2 R0 9\nPID R3 FLOW 100 0.5 0 0\nSPEED R3");
        plc.enabled=true;plc.rules.clear();
        for(int i=0;i<19;i++)site.tick();
        check(Automation.Sensor.R1.read(l)==0);site.tick();
        check(Automation.Sensor.R1.read(l)==1&&Automation.Sensor.R0.read(l)==1&&Automation.Sensor.R2.read(l)==10);
        check(plc.program.speed==50);
        try{plc.program.compile("CALL LOOP");throw new AssertionError();}catch(IllegalArgumentException expected){}
        check(plc.program.speed==50);
        var editor=new AutomationPanel(l);
        var panel=new PlcTools(editor,null);panel.setSize(1080,540);layout(panel);
        var image=new BufferedImage(1080,540,BufferedImage.TYPE_INT_RGB);
        var g=image.createGraphics();panel.printAll(g);g.dispose();
        ImageIO.write(image,"png",Path.of("build/tools.png").toFile());
        int n=0;
        for(var type:Hardware.Device.values()){
            var u=new Hardware.Unit(type,Automation.Sensor.LEVEL,false,Hardware.Command.START);
            check(!hw.place(l,493,u));check(hw.place(l,427+n*2,u));n++;
        }
        check(hw.place(l,441,new Hardware.Unit(Hardware.Device.SENSOR,Automation.Sensor.CASH,true,Hardware.Command.START)));
        check(Automation.Sensor.CH0.read(l)==0&&Automation.Sensor.CH1.read(l)==500);
        var cabinet=hw.units.remove(427);
        check(Automation.Sensor.CH0.read(l)==-1&&Automation.Sensor.CH1.read(l)==500);
        hw.units.put(427,cabinet);
        hw.colors[0]=0x11aa22;
        app.zoom=3;render(app,"hardware");
        app.cancel();app.click(431);check(l.running);site.tick();check(l.fraction==10);
        app.click(433);check(hw.stopped);
        long before=plc.wattTicks;
        Lab other=site.addLine();
        var target=new AutomationPanel(other);
        PlcTools.paste(target,PlcTools.copy(editor));
        check(other.automation.hardware.units.isEmpty()&&other.automation.hardware.colors[0]==0x11aa22);
        check(!other.automation.enabled&&other.automation.program.memory[0][0]==0);
        site.tick();check(before==plc.wattTicks);
        Path path=dir.resolve("controls.dat");site.save(path);site=Factory.load(path);Files.delete(path);
        l=site.room().lines.get(0);plc=l.automation;hw=plc.hardware;
        check(Automation.Sensor.CH0.read(l)==0&&Automation.Sensor.CH1.read(l)==480);
        check(hw.units.size()==8&&hw.stopped&&hw.colors[0]==0x11aa22&&plc.program.memory[0][0]==1);
        site.tick();check(before==plc.wattTicks);
        hw.stopped=false;site.tick();check(before<plc.wattTicks);
    }
    static void automation(Path dir)throws Exception{
        App app=new App();app.setSize(1280,800);app.begin("Career",20);
        Path legacy=dir.resolve("version6.dat");
        for(int version:new int[]{6,7,8,9,10,11,12,13,14,15,16}){
            try(var out=new java.io.DataOutputStream(Files.newOutputStream(legacy))){
                var r=app.factory.research;r.stored=version==13?1:0;
                out.writeUTF("ChemStrap-Factory-"+version);if(version>=11)out.writeDouble(0);if(version>=10){out.writeUTF("VALLEY");out.writeDouble(0);}out.writeLong(0);r.write(out);r.writeQueue(out);r.writeLog(out);
                out.writeInt(1);out.writeInt(1);out.writeInt(1);out.writeUTF("GARAGE");
                out.writeInt(32);out.writeInt(32);out.writeBoolean(false);out.writeUTF("NONE");if(version>=10)new Power().write(out);if(version>=11)new Water().write(out);if(version>=14)new Stock().write(out);if(version>=13)new Gas().write(out);if(version>=15)new Separation().write(out);if(version>=16)new Reactions().write(out);out.writeInt(1);
                out.writeBoolean(true);out.writeBoolean(false);out.writeInt(0);app.lab.write(out);
                if(version>=7){
                    Automation previous=new Automation();previous.enabled=true;if(version==10)previous.water=17;previous.write(out);if(version>=8)previous.writeExtras(out);if(version>=9)previous.writeControls(out);if(version>=12)new Thermal().write(out);
                }
            }
            Factory old=Factory.load(legacy);Files.delete(legacy);
            app.factory.research.stored=0;
            check(old.research.availableBatches()==(version==13?1:0));
            check(old.active.automation.enabled==(version>=7)&&old.active.cash==20);
            check(old.active.automation.rules.equals(Automation.CYCLE)&&old.active.automation.water==(version==10?17:0)&&old.room().water.delivered==old.active.automation.water&&old.waterDue==0);
        }

        Factory f=app.factory;Lab first=f.active;
        AutomationPanel editor=new AutomationPanel(first);
        check(!first.automation.enabled);
        editor.enabled.doClick(0);f.tick();f.tick();
        check(f.research.incidents.size()==1&&first.automation.status.startsWith("Fault"));
        app.click(32);app.click(34);app.click(37);
        Lab second=f.addLine();app.showLine(f);
        app.click(96);app.click(98);app.click(101);
        second.automation.enabled=true;second.speed=0;f.tick();
        check(!first.running&&!second.running);
        second.speed=1;f.tick();f.tick();
        check(first.running&&!second.running&&second.cash==0&&f.research.incidents.size()==2);
        check(second.automation.status.startsWith("Warning"));
        second.automation.enabled=false;
        for(int i=0;i<158;i++)f.tick();
        check(first.ready&&first.sold==0);f.tick();check(first.sold==1&&second.cash==120);
        for(int i=0;i<3;i++)first.automation.rules.add(Automation.CYCLE.get(i));
        Path p=dir.resolve("automation.dat");f.save(p);f=Factory.load(p);Files.delete(p);
        first=f.room().lines.get(0);second=f.active;
        check(first.automation.enabled&&first.automation.rules.size()==6&&!second.automation.enabled);
        for(int i=0;i<484;i++)f.tick();
        check(first.sold==4&&second.cash==450);
        editor=new AutomationPanel(first);editor.edit("Reset cycle");
        check(!first.automation.enabled&&first.automation.rules.size()==3);
        editor.action.setSelectedItem(Automation.Action.HOLD);editor.edit("Replace");
        editor.enabled.doClick(0);f.tick();check(!first.running);
        editor.refresh();editor.setSize(1020,510);layout(editor);
        var image=new BufferedImage(1020,510,BufferedImage.TYPE_INT_RGB);
        var g=image.createGraphics();editor.printAll(g);g.dispose();
        ImageIO.write(image,"png",Path.of("build/automation.png").toFile());
        editor.nodes.doClick(0);
        editor.both.setSelected(true);editor.sensor2.setSelectedItem(Automation.Sensor.CASH);
        editor.op2.setSelectedItem(Automation.Op.AT_LEAST);editor.value2.setValue(100);
        editor.edit("Replace");check(first.automation.rules.get(0).matches(first));
        editor.drop(0,1,true);check(first.automation.rules.get(0).action()==Automation.Action.DELIVER);
        editor.drop(0,1,true);editor.drop(0,2,false);editor.drop(2,0,false);
        var ink=image.createGraphics();editor.printAll(ink);ink.dispose();
        ImageIO.write(image,"png",Path.of("build/nodes.png").toFile());
        check(Automation.Sensor.WATER.read(first)==9&&Automation.Sensor.ENERGY.read(first)==8);
        check(Automation.Sensor.WEAR.read(first)==4&&Automation.Sensor.PH.read(first)==-1);
        f.save(p);f=Factory.load(p);Files.delete(p);
        first=f.room().lines.get(0);
        Automation plc=first.automation;
        check(plc.rules.get(0).second().value()==100&&plc.water==9&&plc.wattTicks==576000);
        plc.rules.clear();plc.rules.add(new Automation.Rule(Automation.Sensor.GAS,Automation.Op.EQ,1,Automation.Action.ALARM));
        plc.rules.addAll(Automation.CYCLE);plc.enabled=true;
        f.tick();plc.gas=true;int log=f.research.incidents.size();f.tick();f.tick();
        check(first.running&&f.research.incidents.size()==log+1);
        check(Automation.Sensor.FLOW.read(first)==250&&Automation.Sensor.PRESSURE.read(first)==104);
        plc.gas=false;f.tick();check(plc.alarm.isEmpty());
        check(ResearchPanel.eventColor("Fault")==0xff7373&&ResearchPanel.eventColor("Warning")==0xffad35);
    }
    static void incidents(Path dir)throws Exception{
        App app=new App();app.setSize(1280,800);app.begin("Career",1000);
        Research r=app.factory.research;
        check(r.upgrade());
        var meter=Research.Tech.METER;
        r.enqueue(meter);check(r.qualify(meter,meter.answer));
        r.activeTicks=599;r.randomState=5;
        app.lab.speed=4;app.tick();
        check(r.known.contains(meter)&&r.incidents.size()==2&&r.alertFrames==100);
        check(r.incidents.getLast().contains("+10 RP")&&r.incidents.getFirst().contains(meter.title));
        render(app,"breakthrough");
        var panel=new ResearchPanel(app.factory);var window=panel.researchWindow();
        check(panel.history.getModel().getSize()==2&&panel.banner.getBackground().equals(new java.awt.Color(Research.ALERT_GOLD)));
        window.setSize(900,460);layout(window);
        var image=new BufferedImage(900,460,BufferedImage.TYPE_INT_RGB);
        var g=image.createGraphics();window.printAll(g);g.dispose();
        ImageIO.write(image,"png",Path.of("build/incidents.png").toFile());
        var path=dir.resolve("log.dat");app.factory.save(path);
        Research restored=Factory.load(path).research;Files.delete(path);
        check(restored.alertFrames==0&&java.util.Arrays.equals(restored.incidents.toArray(),r.incidents.toArray()));
        app.lab.speed=0;for(int i=0;i<100;i++)app.tick();
        check(r.alertFrames==0&&r.incidents.size()==2);
        for(int i=0;i<110;i++)r.log("Test "+i);
        panel.refreshLog();check(panel.history.getModel().getSize()==100&&r.incidents.getLast().startsWith("Test 10 "));
    }
    static void projects(Path dir)throws Exception{
        var sample=new BufferedImage(840,465,BufferedImage.TYPE_INT_RGB);
        var graphics=sample.createGraphics();
        graphics.setColor(java.awt.Color.WHITE);graphics.fillRect(0,0,840,465);
        for(var kind:Factory.Kind.values()){
            Factory trial=new Factory(new Lab("Career",2000));
            if(kind!=Factory.Kind.GARAGE)check(trial.buy(false,kind,8,32));
            var room=trial.room();
            for(int base:new int[]{1,2,4}){
                check(trial.research.upgrade());
                check(trial.research.stationRate(room)==base*(kind==Factory.Kind.RESEARCH?2:1));
                room.climate=true;
                check(trial.research.stationRate(room)==base*(kind==Factory.Kind.RESEARCH?3:1));
                room.climate=false;
                if(kind==Factory.Kind.GARAGE){
                    var tile=(java.awt.Graphics2D)graphics.create();
                    tile.translate(10+(room.station.ordinal()-1)*280,6);
                    ResearchBench.paint(tile,room.station,23);tile.dispose();
                }
            }
        }
        graphics.dispose();
        ImageIO.write(sample,"png",Path.of("build/instruments.png").toFile());
        Factory f=new Factory(new Lab("Career",1000));Research r=f.research;
        var meter=Research.Tech.METER;var flow=Research.Tech.FLOW;var rack=Research.Tech.RACK;
        var analysis=Research.Tech.ANALYSIS;
        r.enqueue(analysis);r.enqueue(flow);
        check(r.queue.equals(java.util.List.of(meter,flow,rack,analysis)));
        check(!r.move(0,1)&&r.move(1,1)&&!r.move(3,-1));
        r.remove(flow);check(r.queue.equals(java.util.List.of(meter,rack)));r.enqueue(analysis);
        check(!r.qualify(meter,0)&&r.qualify(meter,1)&&r.qualify(rack,2));
        check(r.upgrade()&&r.totalRate()==1&&r.upgrade()&&r.totalRate()==2);
        f.active.speed=0;f.tick();check(r.activeTicks==0&&r.progress==0);
        f.active.speed=1;for(int i=0;i<79;i++)f.tick();check(r.known.isEmpty());
        Path p=dir.resolve("projects.dat");f.save(p);f=Factory.load(p);Files.delete(p);r=f.research;
        check(r.queue.size()==4&&r.passed.size()==2&&r.activeTicks==79&&r.totalRate()==2);
        check(f.active.cash==760);f.tick();check(f.active.cash==720&&r.known.contains(meter));
        f.active.cash=0;for(int i=0;i<120;i++)f.tick();
        check(!r.known.contains(rack)&&r.points()==12);
        f.active.cash=600;f.tick();check(r.known.contains(rack)&&f.active.cash==540);
        check(r.upgrade()&&r.totalRate()==4&&!r.upgrade());
        r.randomState=5;r.activeTicks=599;
        long before=r.progress;f.tick();check(r.breakthroughs==1&&r.progress==before+204);
        var panel=new ResearchPanel(f);panel.map=new TechMap(panel);var map=panel.map;
        check(map.statusColor(meter)==TechMap.GOLD&&map.statusColor(analysis)==TechMap.RED);
        r.progress=400;check(map.statusColor(flow)==TechMap.GREEN);
        map.select(analysis,true);check(map.path.size()==3&&map.path.contains(meter));
        var desk=new ResearchDesk(panel);
        desk.setSize(1100,610);layout(desk);
        for(int i=0;i<35;i++)desk.refresh();
        check(desk.active.getValue()==1000);
        var image=new BufferedImage(1100,610,BufferedImage.TYPE_INT_RGB);
        var g=image.createGraphics();desk.printAll(g);g.dispose();
        ImageIO.write(image,"png",Path.of("build/queue.png").toFile());
        r.enqueue(Research.Tech.ALL.get("INTEGRATION"));
        check(r.queue.size()==Research.Tech.ALL.size()-r.known.size());
        r.remove(flow);check(r.queue.isEmpty());
    }
    static void network(App a,Path dir)throws Exception{
        Factory f=new Factory(new Lab("Career",1000000));Research r=f.research;
        check(Research.Tech.ALL.size()>=500);
        ResearchPanel controls=new ResearchPanel(f);
        TechMap map=new TechMap(controls);controls.map=map;map.setSize(1120,635);layout(map);
        for(int i=0;i<2;i++){
            map.canvas.vertical=i==1;
            var cells=new HashSet<java.awt.Rectangle>();
            for(var t:Research.Tech.ALL.values())check(cells.add(map.canvas.boundsOf(t)));
            map.select(Research.Tech.ANALYSIS,true);layout(map);check(map.dependencies.getComponent(0).getHeight()>0);
            var image=new BufferedImage(1120,635,BufferedImage.TYPE_INT_RGB);
            var g=image.createGraphics();map.printAll(g);g.dispose();
            ImageIO.write(image,"png",Path.of("build/tech"+i+".png").toFile());
        }
        map.search.setText("Viscosity mapping");check(map.found.size()==5);
        map.advance();check(map.selected.title.equals("Viscosity mapping II"));
        map.search.setText("");map.branch.setSelectedIndex(9);check(map.found.size()>=55);
        r.progress=10000000;
        check(!r.unlock(Research.Tech.ALL.get("INTEGRATION"),1));
        var seen=new HashSet<String>();
        for(var t:Research.Tech.ALL.values()){
            check(seen.add(t.title)&&t.answers.length==3&&new HashSet<>(java.util.Arrays.asList(t.answers)).size()==3);
            int cash=f.active.cash;long before=r.progress;
            check(!r.unlock(t,(t.answer+1)%3)&&cash==f.active.cash&&before==r.progress);
            check(r.unlock(t,t.answer)&&!r.unlock(t,t.answer));
            check(f.active.cash==cash-t.cost&&r.progress==before-t.points*20L);
        }
        check(r.known.size()==Research.Tech.ALL.size()&&f.active.price()>120&&f.room().speedPercent()>125&&r.capacity()>2);
        Path file=dir.resolve("network.dat");
        try(var out=new java.io.DataOutputStream(Files.newOutputStream(file))){
            out.writeUTF("ChemStrap-Factory-3");out.writeLong(19);out.writeInt(0);out.writeInt(1);out.writeUTF("METER");
            out.writeInt(1);out.writeInt(1);out.writeInt(1);out.writeUTF("GARAGE");
            out.writeInt(32);out.writeInt(32);out.writeBoolean(false);out.writeInt(1);
            out.writeBoolean(true);out.writeBoolean(false);out.writeInt(0);f.active.write(out);
        }
        Factory old=Factory.load(file);Files.delete(file);
        check(old.research.known.contains(Research.Tech.METER)&&old.research.progress==19);
        f.save(file);Factory next=Factory.load(file);Files.delete(file);
        check(next.research.known.equals(r.known)&&java.util.Arrays.equals(next.research.bonuses,r.bonuses));
    }
    static void specialization(App a,Path dir)throws Exception{
        a.begin("Career",1500);
        Factory f=a.factory;Research r=f.research;
        check(f.buy(false,Factory.Kind.RESEARCH,12,12));a.showLine(f);
        a.click(460);a.click(464);a.click(467);
        check(r.assign(a.lab)&&!a.lab.start());
        check(r.climate(true));a.pause();a.tick();check(r.points()==0);a.pause();
        for(int i=0;i<60;i++)a.tick();
        check(r.points()==9);
        int balance=a.lab.cash;
        check(!r.unlock(Research.Tech.FLOW,0)&&!r.unlock(Research.Tech.METER,0));
        check(a.lab.cash==balance&&r.points()==9);
        check(r.unlock(Research.Tech.METER,1)&&!r.unlock(Research.Tech.METER,1));
        check(a.lab.cash==balance-40&&r.points()==1);
        check(f.buy(true,Factory.Kind.INDUSTRIAL,12,12));a.showLine(f);
        a.click(460);a.click(464);a.click(467);
        check(a.lab.batchCost()==18&&a.lab.start()&&!r.assign(a.lab));
        a.tick();check(a.lab.fraction==50&&a.lab.ticks==1);
        Path p=dir.resolve("research.dat");f.save(p);
        f=Factory.load(p);Files.delete(p);a.showLine(f);r=f.research;
        check(f.rooms.get(1).climate&&f.rooms.get(1).lines.get(0).assigned);
        check(r.progress==23&&a.lab.fraction==50&&r.known.contains(Research.Tech.METER));
        for(int i=0;i<106;i++)a.tick();
        check(a.lab.ready&&r.store()&&!r.store());
        check(f.buy(false,Factory.Kind.STORAGE,8,8));a.showLine(f);
        check(r.capacity()==11);r.climate(true);check(r.capacity()==15);
        a.click(460);a.click(464);a.click(467);
        check(r.retrieve()&&!r.retrieve()&&a.lab.ship());
        check(f.buy(false,Factory.Kind.GENERAL,8,8));a.showLine(f);
        check(a.lab.batchCost()==14);r.climate(true);check(a.lab.batchCost()==12);
        for(int i=0;i<250;i++)a.tick();
        check(r.unlock(Research.Tech.FLOW,0)&&!r.unlock(Research.Tech.ANALYSIS,1));
        ResearchPanel panel=new ResearchPanel(f);panel.setSize(750,565);layout(panel);
        var image=new BufferedImage(750,565,BufferedImage.TYPE_INT_RGB);
        var g=image.createGraphics();panel.printAll(g);g.dispose();
        ImageIO.write(image,"png",Path.of("build/research.png").toFile());
        check(r.unlock(Research.Tech.RACK,2)&&r.unlock(Research.Tech.ANALYSIS,1));
        check(r.capacity()==32&&r.rate(f.rooms.get(1))==6);
    }
    static void parallel(App a,Path dir)throws Exception{
        a.begin("Career",1000);
        Factory f=a.factory;
        a.click(460);a.click(464);a.click(467);Lab first=a.lab;
        check(first.start());
        f.addLine();a.showLine(f);
        a.click(460);check(a.lab.pos[0]<0);
        a.click(556);a.click(560);a.click(563);check(a.lab.start());
        a.zoom=3;
        for(int i=0;i<40;i++)a.tick();
        check(first.ticks==40&&a.lab.ticks==40&&a.lab.cash==960);
        render(a,"parallel");
        check(f.buy(false,Factory.Kind.GENERAL,16,16));a.showLine(f);check(a.lab.cash==704&&f.room().number==2);
        check(f.buy(true,Factory.Kind.RESEARCH,20,24));a.showLine(f);check(a.lab.cash==224&&f.room().floor==2);
        check(!f.buy(false,Factory.Kind.GENERAL,16,16)&&f.rooms.size()==3&&a.lab.cash==224);
        check(f.room().kind==Factory.Kind.RESEARCH);
        a.floorStep(-1);check(f.room().floor==1);
        a.dx=-1800*App.SCALE;a.clamp();check(f.room().number==2&&Math.abs(a.dx-(f.room().center-1800)*App.SCALE)<.001);
        render(a,"rooms");
        a.click(0);check(a.lab.pos[0]==-1);
        a.click(23*32+8);check(a.lab.pos[0]==-1);
        a.click(8*32+8);a.click(8*32+23);a.click(10*32+23);check(a.lab.connected());
        for(int[] route:a.lab.build.routed)for(int tile:route)check(f.room().contains(tile));
        a.dx=1800*App.SCALE;a.clamp();check(f.room().number==1);
        a.floorStep(1);check(f.room().floor==2);
        a.pause();a.tick();check(first.ticks==40);a.pause();
        Path p=dir.resolve("site.dat");f.save(p);
        a.showLine(Factory.load(p));Files.delete(p);check(a.factory.rooms.size()==3&&a.factory.room().floor==2);
        check(a.factory.room().kind==Factory.Kind.RESEARCH&&a.factory.room().width==20&&a.factory.room().height==24);
        check(a.factory.rooms.get(1).lines.get(0).connected());
        for(int i=0;i<120;i++)a.tick();
        check(a.factory.ready()==2);
        for(Lab l:a.factory.rooms.get(0).lines){a.factory.focus(l);check(l.ship());}
        check(a.factory.active.cash==464&&a.factory.ready()==0);
        Factory free=new Factory(new Lab("Sandbox",0));
        check(free.buy(true,Factory.Kind.STORAGE,32,32)&&free.buy(false,Factory.Kind.INDUSTRIAL,28,20)&&free.active.cash==0);
        try(var out=new java.io.DataOutputStream(Files.newOutputStream(p))){
            out.writeUTF("ChemStrap-Factory-1");out.writeInt(1);out.writeInt(1);out.writeInt(1);out.writeInt(1);
            out.writeBoolean(true);first.write(out);
        }
        Factory oldWorld=Factory.load(p);Files.delete(p);
        check(oldWorld.room().width==32&&oldWorld.room().kind==Factory.Kind.GARAGE);
        Factory stress=new Factory(new Lab("Sandbox",0));
        for(int k=0;k<120;k++){
            Lab line=k==0?stress.active:stress.addLine();
            int cell=(k/10)*64+(k%10)*3;
            for(int i=0;i<3;i++)check(line.place(i,cell+i));
            line.auto();check(line.start());
        }
        check(stress.room().plan(true));
        stress.active.speed=4;
        for(int k=0;k<16;k++)stress.tick();
        check(stress.ready()==120);
        stress.save(p);check(Factory.load(p).ready()==120);Files.delete(p);
        Lab legacy=new Lab("Career",650);
        legacy.place(0,32);legacy.place(1,34);legacy.place(2,37);legacy.auto();
        legacy.build.copies.add(new Construction.Unit(1,79,1));
        legacy.save(p);
        byte[] old=Files.readAllBytes(p);old[12]='4';Files.write(p,old);
        Lab upgraded=Factory.load(p).active;
        check(upgraded.pos[0]==493&&upgraded.at(525)==0&&upgraded.at(19*32+20)==3);
        Files.delete(p);
    }
    public static void main(String[] args)throws Exception{
        SwingUtilities.invokeAndWait(()->{
            try{
                App a=new App();a.setSize(1280,800);render(a,"menu");reference(a);
                var symbols=new HashSet<String>();
                for(var row:a.book.rows)if(row[2].equals("Element"))symbols.add(row[1]);
                check(symbols.size()==118);
                Path dir=Files.createTempDirectory("chemstrap test ");
                Files.writeString(dir.resolve("invalid.properties"),"name=Missing");
                Files.writeString(dir.resolve("good.properties"),"name=Test\nnote=OK");
                Catalog c=new Catalog();c.mods(dir);check(c.rows.size()==137&&c.packs.size()==2);
                analysis(dir);reactions(dir);separation(dir);storage(dir);gases(dir);thermal(dir);water(dir);power(dir);controls(dir);automation(dir);incidents(dir);projects(dir);network(a,dir);specialization(a,dir);parallel(a,dir);construction(a,dir);a.begin("Campaign",500);check(!a.lab.start());a.click(32);a.click(32);check(a.lab.pos[1]==-1);a.click(34);a.click(37);
                check(a.lab.start());a.lab.speed=0;a.tick();check(a.lab.ticks==0);a.lab.speed=1;
                for(int j=0;j<90;j++)a.tick();
                a.lab.pipes[0]=Lab.Pipe.COPPER;
                a.lab.pipes[1]=Lab.Pipe.PVC;
                a.lab.tint[1]=0x46c878;
                for(double z:new double[]{1,1.6,3}){
                    a.zoom=z;
                    for(int i=0;i<1024;i++){
                        a.dx=-(i%32*80-1240)*(z-1)*App.SCALE;a.dy=-(i/32*80-1240)*(z-1)*App.SCALE;
                        a.mx=(int)Math.round(476+(i%32*80-1240)*App.SCALE);
                        a.my=(int)Math.round(430+(i/32*80-1240)*App.SCALE);
                        check(a.cell()==i);
                    }
                }
                a.reset();a.mx=a.my=-1;
                render(a,"garage");
                check(Instruments.state(a.lab,1)==Instruments.State.RUNNING);
                a.cancel();a.click(34);check(a.inspect==1);render(a,"inspector");
                a.pause();check(Instruments.state(a.lab,1)==Instruments.State.IDLE);
                a.testFrames=100;
                for(int i=0;i<100;i++){a.tick();check(a.lab.ticks==90);}
                check(a.testFrames==0);
                check(!Instruments.lit(Instruments.State.CRITICAL,15)&&Instruments.lit(Instruments.State.CRITICAL,5));
                check(Instruments.lit(Instruments.State.FAULT,15));
                a.lab.linked[0]=false;check(Instruments.state(a.lab,1)==Instruments.State.FAULT);
                a.lab.linked[0]=true;a.pause();a.cancel();
                a.lab.wall=Lab.Wall.Brick;a.lab.wallColor=0x829473;Path p=dir.resolve("slot.dat");a.lab.save(p);a.showLine(new Factory(Lab.load(p)));
                check(a.lab.wall==Lab.Wall.Brick&&a.lab.wallColor==0x829473);
                check(a.lab.pipes[0]==Lab.Pipe.COPPER&&a.lab.tint[0]==-1);
                check(a.lab.pipes[1]==Lab.Pipe.PVC&&a.lab.tint[1]==0x46c878);
                Path legacy=dir.resolve("legacy.dat");
                try(var out=new java.io.DataOutputStream(Files.newOutputStream(legacy))){
                    out.writeUTF("ChemStrap-1");out.writeUTF("Career");
                    for(int k:new int[]{1,2,3})out.writeInt(k);
                    out.writeBoolean(true);out.writeBoolean(true);
                    for(int k:new int[]{400,0,0,75,1,0})out.writeInt(k);
                    out.writeBoolean(true);out.writeBoolean(false);
                }
                Lab old=Lab.load(legacy);
                check(old.ticks==75&&old.pipes[0]==Lab.Pipe.STEEL&&old.tint[1]==-1);
                check(old.wall==Lab.Wall.Painted);
                byte[] v2=Files.readAllBytes(p);
                v2[12]='2';
                Files.write(legacy,java.util.Arrays.copyOf(v2,v2.length-11));
                Lab second=Lab.load(legacy);
                check(second.wall==Lab.Wall.Painted&&second.tint[1]==0x46c878);
                Files.delete(legacy);
                check(a.lab.ticks==90&&a.lab.cash==480);
                for(int j=0;j<70;j++)a.tick();
                check(a.lab.ship()&&!a.lab.ship());
                for(int i=0;i<2;i++){check(a.lab.start());a.lab.speed=4;for(int j=0;j<16;j++)a.tick();check(a.lab.ship());}
                check(a.lab.complete()&&a.lab.cash==800&&a.lab.grit==15&&!a.lab.start());
                a.lab.save(p);check(Lab.load(Path.of(p+".bak")).ticks==90);
                a.auto=false;a.begin("Career",20);a.click(0);a.click(1);a.click(2);
                check(!a.lab.connected());check(Instruments.state(a.lab,0)==Instruments.State.WARNING);a.click(0);a.click(1);a.click(1);a.click(2);check(a.lab.connected());
                for(int i=0;i<4;i++){
                    check(a.lab.start());for(int j=0;j<160;j++)a.tick();
                    if(i==3)check(!a.lab.ship()&&a.lab.dilute());
                    check(a.lab.ship());
                }
                a.begin("Sandbox",0);a.lab.auto();check(!a.lab.connected());
                for(Path file:new Path[]{p,Path.of(p+".bak"),dir.resolve("good.properties"),dir.resolve("invalid.properties")})Files.delete(file);
                Files.delete(dir);
                System.out.println("PASS: analysis, reactions, separation, containers, gases, thermal, water, power, PLC, hardware, automation, queue, equipment, breakthroughs, status, 500 unlocks, research, storage, room bonuses, room bounds, dimensions, floor navigation, 120 simultaneous lines, save migration, parallel lines, expansion, 32x32, construction, routing, periodic table, search, detail views, catalog, mods, placement, links, pause, 10x, save, backup, campaign, dilution, pipe finishes, walls, zoom, legacy saves, indicators and inspection");
            }catch(Exception e){throw new RuntimeException(e);}
        });
    }
}
