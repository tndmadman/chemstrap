package com.tndmadman.chemstrap;

import java.io.*;
import java.util.*;

/** Bounded function blocks. No host scripting or unbounded loops. */
final class PlcProgram {
    static final String SAMPLE="""
        SUB BATCH
        COUNT R0 MATCH
        END
        CALL BATCH
        TIMER R1 IDLE 3
        ADD R2 R0 10
        PID R3 FLOW 180 0.1 0.1 0
        SPEED R3
        """;
    String source="";
    final double[][] memory=new double[8][4];
    final List<String[]> code=new ArrayList<>();
    int speed=100;
    static int index(String name){
        if(!name.matches("R[0-7]"))throw new IllegalArgumentException("Expected register R0 to R7");
        return name.charAt(1)-'0';
    }
    static double value(String token,Lab line){
        try{
            double v=Double.parseDouble(token);
            if(!Double.isFinite(v)||Math.abs(v)>1e9)throw new IllegalArgumentException("Invalid constant");
            return v;
        }catch(NumberFormatException ignored){}
        var input=Automation.Sensor.valueOf(token);
        return line==null?0:Math.max(0,input.read(line));
    }
    void compile(String text){
        if(text.length()>10000)throw new IllegalArgumentException("Maximum 10000 characters");
        Map<String,List<String[]>> subs=new HashMap<>();
        List<String[]> body=null,main=new ArrayList<>();
        for(String raw:text.split("\\R")){
            String clean=raw.split("#",2)[0].trim().toUpperCase(Locale.ROOT);
            if(clean.isEmpty())continue;
            String[] a=clean.split("\\s+");
            String op=a[0];
            int size=switch(op){
                case "SUB","CALL","SPEED"->2;
                case "END"->1;
                case "COUNT","SET"->3;
                case "ADD","SUBTRACT","MUL","DIV","TIMER"->4;
                case "PID"->7;
                default->throw new IllegalArgumentException("Unknown block "+op);
            };
            if(a.length!=size)throw new IllegalArgumentException("Check arguments for "+clean);
            if(op.equals("SUB")){
                if(body!=null||subs.containsKey(a[1]))throw new IllegalArgumentException("Nested or duplicate SUB");
                body=new ArrayList<>();subs.put(a[1],body);continue;
            }
            if(op.equals("END")){
                if(body==null)throw new IllegalArgumentException("Unexpected END");
                body=null;continue;
            }
            if(op.equals("CALL")){
                if(body!=null||!subs.containsKey(a[1]))throw new IllegalArgumentException("CALL a previously defined SUB from main");
                main.addAll(subs.get(a[1]));
            }else{
                index(a[1]);for(int i=2;i<size;i++)value(a[i],null);
                (body==null?main:body).add(a);
            }
            if(main.size()>128)throw new IllegalArgumentException("Maximum 128 expanded instructions");
        }
        if(body!=null)throw new IllegalArgumentException("Missing END");
        source=text;code.clear();code.addAll(main);speed=100;
        for(double[] m:memory)Arrays.fill(m,0);
    }
    void run(Lab l,int steps){
        double dt=steps/20.;
        for(String[] a:code){
            double[] m=memory[a[1].charAt(1)-'0'];
            double x=a.length>2?value(a[2],l):0,y=a.length>3?value(a[3],l):0;
            double result=switch(a[0]){
                case "SET" -> x;
                case "ADD" -> x+y;
                case "SUBTRACT" -> x-y;
                case "MUL" -> x*y;
                case "DIV" -> y==0?0:x/y;
                case "COUNT" -> {
                    boolean edge=x>0&&m[1]==0;m[1]=x>0?1:0;yield m[0]+(edge?1:0);
                }
                case "TIMER" -> {
                    m[1]=x>0?Math.min(1e9,m[1]+dt):0;
                    yield x>0&&m[1]+1e-9>=y?1:0;
                }
                case "PID" -> {
                    double e=y-x;
                    m[1]=Math.max(-1000,Math.min(1000,m[1]+e*dt));
                    double derivative=m[3]==0?0:(e-m[2])/dt;m[2]=e;m[3]=1;
                    yield Math.max(0,Math.min(100,e*value(a[4],l)+m[1]*value(a[5],l)+derivative*value(a[6],l)));
                }
                case "SPEED" -> {speed=(int)Math.max(10,Math.min(100,m[0]));yield m[0];}
                default -> throw new IllegalStateException();
            };
            m[0]=Math.max(0,Math.min(1e9,result));
        }
    }
    void write(DataOutputStream out)throws IOException{
        out.writeUTF(source);out.writeInt(speed);
        for(var row:memory)for(double d:row)out.writeDouble(d);
    }
    void read(DataInputStream in)throws IOException{
        compile(in.readUTF());speed=in.readInt();
        if(speed<10||speed>100)throw new IOException("Invalid speed");
        for(var row:memory)for(int i=0;i<row.length;i++){
            row[i]=in.readDouble();
            if(!Double.isFinite(row[i])||Math.abs(row[i])>1e9)throw new IOException("Invalid PLC state");
        }
    }
}
