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
        a.begin("Career",400);a.click(73);check(a.lab.pos[0]==-1);
        a.click(20);a.click(30);check(a.lab.pos[1]==-1);
        a.click(25);a.click(28);check(a.lab.connected());
        Construction b=a.lab.build;
        a.editTool(4);a.click(30);a.click(25);a.editTool(7);a.editTool(6);
        a.click(48);check(b.size()==3);
        a.click(51);check(b.size()==5&&b.at(61)==3);
        a.editTool(4);a.click(51);a.click(56);a.editTool(5);a.click(52);
        check(b.at(52)==3&&b.at(57)==4);
        a.editTool(8);check(b.at(51)==3);a.editTool(9);check(b.at(52)==3);
        a.editTool(4);a.click(57);a.editTool(10);check(a.lab.pos[1]==57);
        a.editTool(8);check(a.lab.pos[1]==25);
        a.editTool(4);a.click(57);a.editTool(5);a.click(22);
        check(b.at(22)==4&&b.routes()[0].length>6);
        check(b.edit(()->b.layers[0]=Construction.Layer.DEEP,false));
        check(b.routes()[0].length==6);
        a.editTool(4);a.click(28);a.click(25);a.editTool(5);
        a.mx=476;a.my=500;render(a,"construction");a.cancel();
        Path file=dir.resolve("construction.dat");a.lab.save(file);
        Lab saved=Lab.load(file);Files.delete(file);
        check(saved.build.size()==5&&saved.build.layers[0]==Construction.Layer.DEEP);
        check(saved.start()&&!saved.build.history(true));
        a.editTool(4);a.click(22);a.click(52);a.editTool(11);check(b.size()==3);
        a.editTool(8);check(b.size()==5);
        var before=b.snapshot();
        check(!b.edit(()->{
            b.layers[0]=Construction.Layer.SURFACE;
            for(int row=0;row<8;row++)b.copies.add(new Construction.Unit(1,row*10+3,1));
        },false));
        check(b.snapshot().equals(before));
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
                construction(a,dir);a.begin("Campaign",500);check(!a.lab.start());a.click(32);a.click(32);check(a.lab.pos[1]==-1);a.click(34);a.click(37);
                check(a.lab.start());a.lab.speed=0;a.tick();check(a.lab.ticks==0);a.lab.speed=1;
                for(int j=0;j<90;j++)a.tick();
                a.lab.pipes[0]=Lab.Pipe.COPPER;
                a.lab.pipes[1]=Lab.Pipe.PVC;
                a.lab.tint[1]=0x46c878;
                for(double z:new double[]{1,1.6,3}){
                    a.zoom=z;
                    for(int i=0;i<80;i++){
                        a.dx=-(i%10*80-360)*(z-1)*.79;a.dy=-(i/10*80-280)*(z-1)*.79;
                        a.mx=(int)Math.round(476+(i%10*80-360)*.79);
                        a.my=(int)Math.round(430+(i/10*80-280)*.79);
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
                a.lab.wall=Lab.Wall.Brick;a.lab.wallColor=0x829473;Path p=dir.resolve("slot.dat");a.lab.save(p);a.lab=Lab.load(p);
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
                System.out.println("PASS: construction, routing, periodic table, search, detail views, catalog, mods, placement, links, pause, 10x, save, backup, campaign, dilution, pipe finishes, walls, zoom, legacy saves, indicators and inspection");
            }catch(Exception e){throw new RuntimeException(e);}
        });
    }
}
