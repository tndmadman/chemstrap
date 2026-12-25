package com.tndmadman.chemstrap;

import java.io.*;
import java.util.*;

final class Research {
    static final class Tech {
        static final String[] FIELDS={"General chemistry","Organic chemistry","Inorganic chemistry","Physical chemistry","Electrochemistry","Materials science","Industrial engineering","Automation and robotics","Environmental chemistry"};
        static final String[] KEYS={"General","Organic","Inorganic","Physical","Electrochemistry","Materials","Industrial","Automation","Environmental"};
        static final int[] COLORS={0x438aca,0x55ab74,0xaa79c7,0x4dbac8,0xe2b63f,0xcf7399,0xea9350,0x788bc3,0x94bd55};
        static final Map<String,Tech> ALL=new LinkedHashMap<>();
        static final String[] BONUS={"speed","storage","yield","study"};
        static final String[] BENEFITS={"+1 percentage point of base production speed","+1 shared storage slot","+$1 per delivered batch","+1 RP per 20 simulated seconds per assigned filter"};
        final String id,title,effect,question,explanation;
        final int branch,depth,bonus,points,cost,answer;
        final String[] answers;
        final Tech[] needs;
        Tech(String id,int branch,int depth,int bonus,String title,int points,int cost,String effect,
             String question,String choices,int answer,String explanation,Tech... needs){
            this.id=id;this.branch=branch;this.depth=depth;this.bonus=bonus;this.title=title;this.points=points;this.cost=cost;
            this.effect=effect;this.question=question;this.answers=choices.split("[|]");this.answer=answer;this.explanation=explanation;this.needs=needs;
            if(ALL.putIfAbsent(id,this)!=null)throw new IllegalArgumentException("Duplicate technology "+id);
        }
        static final Tech METER=new Tech("METER",4,0,-1,"Precision metering",8,40,"Save $2 on every batch.",
            "6 g of dye in 2 L gives what concentration?","2 g/L|3 g/L|6 g/L",1,"Divide the dye mass by the solution volume.");
        static final Tech FLOW=new Tech("FLOW",3,1,-1,"Flow control",15,70,"Add 25% of base production speed.",
            "Which component passes through the particle filter?","Dissolved dye|Suspended grit|Neither",0,"The filter catches grit while dissolved dye passes.",METER);
        static final Tech RACK=new Tech("RACK",5,1,-1,"Stackable storage",12,60,"Double base storage capacity.",
            "How many 2 L batches fit in 12 L?","4|5|6",2,"Divide the available volume by the volume of one batch.",METER);
        static final Tech ANALYSIS=new Tech("ANALYSIS",4,2,-1,"Automated analysis",20,100,"Double base research output and save another $2 per batch.",
            "Adding 1 L of water to 2 L containing 6 g of dye gives what concentration?","3 g/L|2 g/L|1 g/L",1,"The same 6 g of dye now occupies 3 L.",FLOW,RACK);
        static {
            try(var stream=Tech.class.getResourceAsStream("/research.txt")){
                if(stream==null)throw new IOException("Missing research.txt. Rebuild using the launcher.");
                try(var reader=new BufferedReader(new InputStreamReader(stream,java.nio.charset.StandardCharsets.UTF_8))){
                    populate(reader.lines().toList());
                }
            }catch(IOException e){throw new ExceptionInInitializerError(e);}
        }
        static void populate(List<String> lines){
            var topics=new ArrayList<List<String[]>>();
            for(String field:FIELDS)topics.add(new ArrayList<>());
            Set<String> names=new HashSet<>();
            for(String line:lines){
                if(line.isBlank()||line.startsWith("#"))continue;
                String[] a=line.split("[|]",-1);
                if(a.length!=5||Arrays.stream(a).anyMatch(String::isBlank)||!a[1].matches("[a-z0-9_-]+")||
                    !names.add(a[2])||!Arrays.asList(KEYS).contains(a[0])||!Arrays.asList(BONUS).contains(a[4]))
                    throw new IllegalArgumentException("Invalid research row: "+line);
                topics.get(Arrays.asList(KEYS).indexOf(a[0])).add(a);
            }
            int max=topics.stream().mapToInt(List::size).max().orElseThrow();
            Tech[] last=new Tech[FIELDS.length];Arrays.fill(last,ANALYSIS);
            for(int k=0;k<max;k++){
                Tech[] prior=last.clone();
                for(int b=0;b<FIELDS.length;b++){
                    var group=topics.get(b);
                    if(group.size()<3)throw new IllegalArgumentException("Need 3 topics for "+FIELDS[b]);
                    if(k>=group.size())continue;
                    String[] a=group.get(k);
                    for(int rank=1;rank<=5;rank++){
                        int index=k*5+rank;
                        int effect=(Arrays.asList(BONUS).indexOf(a[4])+rank-1)%4;
                        String id=a[0]+"."+a[1]+"."+rank;
                        int answer=Math.floorMod(id.hashCode(),3);
                        int n=2+(index+b)%8,m=2+(index*3+b)%9;
                        String question,why;String[] options=new String[3];
                        if(rank==1||rank==4){
                            boolean reverse=rank==4;
                            question=reverse?"Which description fits "+a[2]+"?":"Which topic matches this description?\n"+a[3];
                            for(int i=0;i<3;i++)options[(answer+i)%3]=group.get((k+i)%group.size())[reverse?3:2];
                            why=a[2]+" — "+a[3]+".";
                        }else{
                            int value;
                            if(rank==2){
                                value=n*m;question="A sample contains "+n+" g/L of dissolved dye in "+m+" L. How many grams of dye?";
                                why="Concentration × volume = "+value+" g.";
                            }else if(rank==3){
                                value=n;question="A sample has mass "+n*m+" g and volume "+m+" mL. What is its density in g/mL?";
                                why="Mass divided by volume = "+value+" g/mL.";
                            }else{
                                value=m;question="A process recovers "+(n*m-m)+" g from an initial "+n*m+" g. How many grams remain unaccounted for?";
                                why="Input minus recovered mass = "+value+" g.";
                            }
                            for(int i=0;i<3;i++)options[(answer+i)%3]=""+(i==0?value:i==1?value+1:value-1);
                        }
                        Tech[] deps=rank==1&&k>0?new Tech[]{last[b],prior[(b+1)%last.length]}:new Tech[]{last[b]};
                        last[b]=new Tech(id,b,index+2,effect,a[2]+" "+new String[]{"","I","II","III","IV","V"}[rank],
                            6+index*2,15+index*3,BENEFITS[effect],question,String.join("|",options),answer,why,deps);
                    }
                }
            }
            new Tech("INTEGRATION",4,max*5+3,2,"Integrated laboratory",160,300,"+$1 per delivery and 25% additional base production speed",
                "Combining 2 L at 3 g/L with 1 L of water gives what concentration if volumes add?","1 g/L|2 g/L|3 g/L",1,"6 g in 3 L gives 2 g/L.",last);
            for(Tech t:ALL.values())for(Tech need:t.needs)
                if(need==null||ALL.get(need.id)!=need||need.depth>=t.depth)throw new IllegalArgumentException("Invalid dependency for "+t.id);
        }
        public String toString(){return title;}
    }
    final ArrayList<Tech> queue=new ArrayList<>();
    final Set<Tech> passed=new HashSet<>();
    int activeTicks,breakthroughs;
    long randomState=new Random().nextLong()|1L;
    String notice="";
    static final int LOG_LIMIT=100, ALERT_GOLD=0xffcf4a;
    final Deque<String> incidents=new ArrayDeque<>();
    int revision,alertFrames;
    String alertText(){return "Scientific breakthrough #"+breakthroughs+"    +10 RP";}
    void log(String event){
        if(incidents.size()==LOG_LIMIT)incidents.removeLast();
        boolean machine=event.startsWith("Warning:")||event.startsWith("Fault:");
        incidents.addFirst(machine?event:event+"    •    Balance "+points()+" RP");
        revision++;
    }
    void writeLog(DataOutputStream out)throws IOException{
        out.writeInt(incidents.size());
        for(String event:incidents)out.writeUTF(event);
    }
    void readLog(DataInputStream in)throws IOException{
        int size=in.readInt();
        if(size<0||size>LOG_LIMIT)throw new IOException("Invalid incident count");
        for(int i=0;i<size;i++)incidents.addLast(in.readUTF());
        revision++;
    }
    enum Station {
        NONE("No dedicated equipment",0,0), BASIC("Bench analyzer",1,80),
        PRECISION("Precision analyzer",2,160), ADVANCED("Automated spectrometer",4,320);
        final String label;
        final int efficiency,cost;
        Station(String label,int efficiency,int cost){this.label=label;this.efficiency=efficiency;this.cost=cost;}
        Station next(){return this==ADVANCED?null:values()[ordinal()+1];}
    }
    boolean upgrade(){
        var room=site.room();Station next=room.station.next();
        if(next==null||!site.active.sandbox()&&site.active.cash<next.cost)return false;
        if(!site.active.sandbox())site.active.cash-=next.cost;
        room.station=next;return true;
    }
    int stationRate(Factory.Room room){return room.station.efficiency*rate(room);}
    double totalRate(){
        double result=0;
        for(var room:site.rooms){
            if(!room.power.online)continue;
            result+=stationRate(room);
            for(var l:room.lines)if(l.assigned&&!l.automation.hardware.stopped)result+=rate(room)+bonuses[3]/20.;
        }
        return result;
    }
    static boolean ranked(Tech t){return t.bonus>=0&&!t.id.equals("INTEGRATION");}
    static Set<Tech> ancestors(Tech node){
        Set<Tech> result=new LinkedHashSet<>();
        ArrayDeque<Tech> open=new ArrayDeque<>(Arrays.asList(node.needs));
        while(!open.isEmpty()){
            Tech t=open.pop();
            if(result.add(t))Collections.addAll(open,t.needs);
        }
        return result;
    }
    void enqueue(Tech target){
        if(known.contains(target))return;
        var needed=ancestors(target);needed.add(target);
        Set<Tech> seen=new HashSet<>(queue);
        for(Tech t:Tech.ALL.values())if(needed.contains(t)&&!known.contains(t)&&seen.add(t))queue.add(t);
    }
    void remove(Tech t){
        Set<Tech> removed=new HashSet<>();removed.add(t);
        for(Tech node:queue)for(Tech need:node.needs)if(removed.contains(need))removed.add(node);
        queue.removeAll(removed);passed.removeAll(removed);
    }
    boolean move(int i,int delta){
        int j=i+delta;
        if(i<0||i>=queue.size()||j<0||j>=queue.size()||Math.abs(delta)!=1)return false;
        Tech early=queue.get(Math.min(i,j)),late=queue.get(Math.max(i,j));
        if(Arrays.asList(late.needs).contains(early))return false;
        Collections.swap(queue,i,j);return true;
    }
    boolean qualify(Tech t,int answer){
        return queue.contains(t)&&answer==t.answer&&passed.add(t);
    }
    void advance(int steps,boolean generating){
        if(steps<=0)return;
        if(generating){
            activeTicks+=steps;
            if(activeTicks>=600){
                activeTicks-=600;
                randomState^=randomState<<13;randomState^=randomState>>>7;randomState^=randomState<<17;
                if(Long.remainderUnsigned(randomState,5)==0){
                    breakthroughs++;progress+=200;notice=alertText();alertFrames=100;log(notice);
                }
            }
        }
        if(!queue.isEmpty()){
            Tech head=queue.get(0);
            if(passed.contains(head)&&unlock(head,head.answer))notice="Research complete • "+head.title;
        }
    }
    void writeQueue(DataOutputStream out)throws IOException{
        out.writeInt(activeTicks);out.writeInt(breakthroughs);out.writeLong(randomState);
        out.writeInt(queue.size());
        for(Tech t:queue){out.writeUTF(t.id);out.writeBoolean(passed.contains(t));}
    }
    void readQueue(DataInputStream in)throws IOException{
        activeTicks=in.readInt();breakthroughs=in.readInt();randomState=in.readLong();
        int n=in.readInt();
        if(activeTicks<0||activeTicks>=600||breakthroughs<0||randomState==0||n<0||n>Tech.ALL.size())
            throw new IOException("Invalid research queue");
        Set<Tech> seen=new HashSet<>(known);
        for(int i=0;i<n;i++){
            Tech t=lookup(in.readUTF());
            if(!seen.containsAll(Arrays.asList(t.needs))||!seen.add(t))throw new IOException("Invalid prerequisite order");
            queue.add(t);if(in.readBoolean())passed.add(t);
        }
    }
    final Factory site;
    final Set<Tech> known=new LinkedHashSet<>();
    final int[] bonuses=new int[4];
    void recordTech(Tech t){
        if(!known.add(t))throw new IllegalArgumentException("Duplicate unlock");
        if(t.bonus>=0)bonuses[t.bonus]++;
        if(t.id.equals("INTEGRATION"))bonuses[0]+=25;
    }
    long progress,remainder;
    int stored;
    Research(Factory site){this.site=site;}
    long points(){return progress/20;}
    int rate(Factory.Room room){
        int rate=room.kind==Factory.Kind.RESEARCH?(room.climate?3:2):1;
        return known.contains(Tech.ANALYSIS)?rate*2:rate;
    }
    int capacity(){
        int slots=0;
        for(var r:site.rooms)slots+=r.kind==Factory.Kind.STORAGE?r.width*r.height/8+(r.climate?4:0):1;
        return slots*(known.contains(Tech.RACK)?2:1)+bonuses[1];
    }
    boolean climate(boolean on){
        var room=site.room();
        boolean before=room.climate;room.climate=on;
        if(stored>capacity()){room.climate=before;return false;}
        return true;
    }
    boolean assign(Lab l){
        if(l.running||l.ready||l.pos[1]<0||l.complete())return false;
        l.assigned=!l.assigned;return true;
    }
    long availableBatches(){return stored+Stock.volume(site,Stock.Content.DYE,false)/2000;}
    int freeBatches(){return (int)Math.min(Integer.MAX_VALUE,capacity()-stored+Stock.volume(site,Stock.Content.DYE,true)/2000);}
    boolean store(){
        return store(site.active);
    }
    boolean store(Lab l){
        if(!l.thermal.allLiquid()||l.automation.hardware.stopped||!l.ready||l.extra!=0)return false;
        if(!Stock.transfer(site,Stock.Content.DYE,2000)){
            if(stored>=capacity())return false;
            stored++;
        }
        l.clear();return true;
    }
    boolean retrieve(){
        Lab l=site.active;
        if(l.automation.hardware.stopped||l.build.locked()||l.pos[2]<0||l.complete())return false;
        if(!Stock.transfer(site,Stock.Content.DYE,-2000)){
            if(stored==0)return false;
            stored--;
        }
        l.thermal.h=Thermal.liquid(21);l.ticks=160;l.ready=true;l.extra=0;return true;
    }
    String blocked(Tech t){
        if(known.contains(t))return "Unlocked";
        for(Tech need:t.needs)if(!known.contains(need))return "Requires "+need;
        if(points()<t.points)return "Need "+(t.points-points())+" more RP";
        if(!site.active.sandbox()&&site.active.cash<t.cost)return "Insufficient funds";
        return "";
    }
    boolean unlock(Tech t,int choice){
        if(!blocked(t).isEmpty()||choice!=t.answer)return false;
        progress-=20L*t.points;
        if(!site.active.sandbox())site.active.cash-=t.cost;
        recordTech(t);log("Research complete    •    "+t.title+"    −"+t.points+" RP");queue.remove(t);passed.remove(t);return true;
    }
    void write(DataOutputStream out)throws IOException{
        out.writeLong(progress);out.writeInt(stored);out.writeInt(known.size());
        for(Tech t:known)out.writeUTF(t.id);
    }
    static Tech lookup(String id)throws IOException{
        Tech t=Tech.ALL.get(id);
        if(t==null)throw new IOException("Missing technology "+id);
        return t;
    }
    void read(DataInputStream in)throws IOException{
        progress=in.readLong();stored=in.readInt();int count=in.readInt();
        if(progress<0||stored<0||count<0||count>Tech.ALL.size())throw new IOException("Invalid research data");
        try{for(int i=0;i<count;i++)recordTech(lookup(in.readUTF()));}
        catch(IllegalArgumentException e){throw new IOException("Unknown technology",e);}
    }
}
