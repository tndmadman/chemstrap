package com.tndmadman.chemstrap;

import java.io.*;
import java.util.*;

final class Construction {
    enum Layer {
        SURFACE("Above ground"), SHALLOW("Underground 1"), DEEP("Underground 2");
        final String label;
        Layer(String label){this.label=label;}
        public String toString(){return label;}
    }
    record Unit(int type,int cell,int height) {
        boolean covers(int c){return cell>=0&&(cell==c||height==2&&cell+10==c);}
    }
    record Layout(List<Unit> units,boolean first,boolean second,Layer a,Layer b){}
    final Lab lab;
    final Layer[] layers={Layer.SURFACE,Layer.SURFACE};
    final int[] heights={2,1,2};
    final ArrayList<Unit> copies=new ArrayList<>();
    final ArrayDeque<Layout> undo=new ArrayDeque<>(),redo=new ArrayDeque<>();
    final TreeSet<Integer> selected=new TreeSet<>();
    List<Unit> clipboard=List.of();
    Construction(Lab l){lab=l;}
    boolean locked(){return lab.ready||lab.running;}
    int size(){return 3+copies.size();}
    Unit unit(int i){return i<3?new Unit(i,lab.pos[i],heights[i]):copies.get(i-3);}
    int at(int cell){
        for(int i=0;i<size();i++)if(unit(i).covers(cell))return i;
        return -1;
    }
    Layout snapshot(){
        ArrayList<Unit> all=new ArrayList<>();
        for(int i=0;i<size();i++)all.add(unit(i));
        return new Layout(List.copyOf(all),lab.linked[0],lab.linked[1],layers[0],layers[1]);
    }
    void apply(Layout s){
        for(int i=0;i<3;i++){
            Unit u=s.units.get(i);lab.pos[i]=u.cell;heights[i]=u.height;
        }
        copies.clear();copies.addAll(s.units.subList(3,s.units.size()));
        lab.linked[0]=s.first;lab.linked[1]=s.second;layers[0]=s.a;layers[1]=s.b;
    }
    boolean valid(){
        boolean[] used=new boolean[80];
        for(int i=0;i<size();i++){
            Unit u=unit(i);
            if(u.type<0||u.type>2||u.height<1||u.height>2||u.cell< -1||u.cell>=80)return false;
            if(u.cell<0){if(i>=3)return false;continue;}
            for(int j=0;j<u.height;j++){
                int cell=u.cell+10*j;
                if(cell>=80||used[cell])return false;
                used[cell]=true;
            }
        }
        return routes()!=null;
    }
    // Breadth-first search. Surface pipes avoid equipment. Buried lines may pass below it.
    int[] path(int edge,boolean[] reserved){
        int start=lab.pos[edge],end=lab.pos[edge+1];
        if(start<0||end<0)return null;
        int[] prev=new int[80],queue=new int[80];
        Arrays.fill(prev,-1);prev[start]=start;queue[0]=start;
        int head=0,tail=1;
        while(head<tail){
            int c=queue[head++];
            if(c==end){
                int len=1;
                for(int v=end;v!=start;v=prev[v])len++;
                int[] result=new int[len];
                for(int i=len-1;i>=0;i--){result[i]=c;c=prev[c];}
                return result;
            }
            for(int next:new int[]{c+1,c-1,c+10,c-10}){
                if(next<0||next>=80||prev[next]>=0||Math.abs(c%10-next%10)>1)continue;
                if(next!=end&&(reserved[next]||layers[edge]==Layer.SURFACE&&at(next)>=0))continue;
                prev[next]=c;queue[tail++]=next;
            }
        }
        return null;
    }
    int[][] routes(){
        for(int first=0;first<2;first++){
            boolean[] used=new boolean[80];int[][] result=new int[2][];
            boolean ok=true;
            for(int e:new int[]{first,1-first})if(lab.linked[e]){
                if(layers[0]==layers[1]&&lab.linked[0]&&lab.linked[1])used[e==0?lab.pos[2]:lab.pos[0]]=true;
                int[] route=path(e,used);
                if(route==null){ok=false;break;}
                result[e]=route;
                if(layers[0]==layers[1])for(int c:route)used[c]=true;
            }
            if(ok)return result;
        }
        return null;
    }
    boolean edit(Runnable action,boolean preview){
        if(locked())return false;
        Layout before=snapshot();
        try{
            action.run();
            boolean ok=valid();if(!ok||preview){apply(before);return ok;}
            if(!before.equals(snapshot())){
                undo.push(before);if(undo.size()>100)undo.removeLast();redo.clear();
            }
            return true;
        }catch(RuntimeException ex){apply(before);throw ex;}
    }
    boolean history(boolean back){
        var from=back?undo:redo;var to=back?redo:undo;
        if(locked()||from.isEmpty())return false;
        to.push(snapshot());apply(from.pop());selected.clear();return true;
    }
    List<Unit> selection(){
        ArrayList<Unit> group=new ArrayList<>();
        for(int id:selected)group.add(unit(id));
        return List.copyOf(group);
    }
    boolean transfer(int cell,boolean paste,boolean preview){
        List<Unit> group=paste?clipboard:selection();
        if(group.isEmpty()||cell<0||cell>=80)return false;
        int x=9,y=7;
        for(Unit u:group){x=Math.min(x,u.cell%10);y=Math.min(y,u.cell/10);}
        ArrayList<Unit> shifted=new ArrayList<>();
        for(Unit u:group){
            int col=u.cell%10-x+cell%10,row=u.cell/10-y+cell/10;
            if(col>=10||row>=8)return false;
            shifted.add(new Unit(u.type,row*10+col,u.height));
        }
        return edit(()->{
            if(paste)copies.addAll(shifted);
            else{
                int k=0;
                for(int i:selected){
                    Unit u=shifted.get(k++);
                    if(i<3)lab.pos[i]=u.cell;else copies.set(i-3,u);
                }
            }
        },preview);
    }
    boolean activate(int id){
        return edit(()->{
            Unit next=unit(id);int t=next.type;
            if(lab.pos[t]>=0)copies.set(id-3,unit(t));else copies.remove(id-3);
            lab.pos[t]=next.cell;heights[t]=next.height;
        },false);
    }
    void write(DataOutputStream out)throws IOException{
        for(int h:heights)out.writeByte(h);
        for(Layer layer:layers)out.writeUTF(layer.name());
        out.writeInt(copies.size());
        for(Unit u:copies){out.writeInt(u.type);out.writeInt(u.cell);out.writeInt(u.height);}
    }
    void read(DataInputStream in)throws IOException{
        for(int i=0;i<3;i++)heights[i]=in.readByte();
        try{for(int i=0;i<2;i++)layers[i]=Layer.valueOf(in.readUTF());}
        catch(IllegalArgumentException e){throw new IOException("Invalid elevation",e);}
        int count=in.readInt();if(count<0||count>80)throw new IOException("Invalid equipment count");
        for(int i=0;i<count;i++)copies.add(new Unit(in.readInt(),in.readInt(),in.readInt()));
    }
}
