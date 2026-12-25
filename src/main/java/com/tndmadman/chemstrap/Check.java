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
    public static void main(String[] args)throws Exception{
        SwingUtilities.invokeAndWait(()->{
            try{
                App a=new App();a.setSize(1280,800);render(a,"menu");
                var symbols=new HashSet<String>();
                for(var row:a.book.rows)if(row[2].equals("Element"))symbols.add(row[1]);
                check(symbols.size()==118);
                Path dir=Files.createTempDirectory("chemstrap test ");
                Files.writeString(dir.resolve("invalid.properties"),"name=Missing");
                Files.writeString(dir.resolve("good.properties"),"name=Test\nnote=OK");
                Catalog c=new Catalog();c.mods(dir);check(c.rows.size()==137&&c.packs.size()==2);
                a.begin("Campaign",500);check(!a.lab.start());a.click(32);a.click(32);check(a.lab.pos[1]==-1);a.click(34);a.click(37);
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
                System.out.println("PASS: catalog, mods, placement, links, pause, 10x, save, backup, campaign, dilution, pipe finishes, walls, zoom, legacy saves, indicators and inspection");
            }catch(Exception e){throw new RuntimeException(e);}
        });
    }
}
