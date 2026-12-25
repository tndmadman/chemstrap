package com.tndmadman.chemstrap;

import java.awt.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

final class ResearchPanel extends JPanel {
    final Factory factory;
    final Research research;
    final Factory.Room room;
    final Lab line;
    final JLabel summary=new JLabel(),stock=new JLabel(),stats=new JLabel(),feedback=new JLabel(" ");
    final JButton assign=new JButton(),store=new JButton("Store 2 L"),take=new JButton("Retrieve 2 L");
    final JButton[] nodes=new JButton[Research.Tech.values().length];
    final JCheckBox climate;
    ResearchPanel(Factory f){
        super(new BorderLayout(12,12));
        factory=f;research=f.research;room=f.room();line=f.active;
        setBackground(new Color(App.BG));setBorder(new EmptyBorder(16,16,16,16));
        JPanel top=new JPanel(new GridLayout(0,1,0,6));top.setBackground(Color.WHITE);
        top.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0,7,0,0,new Color(room.color())),new EmptyBorder(10,14,10,14)));
        JLabel name=new JLabel(room.kind+"   /   "+room.equipment());
        name.setFont(new Font("SansSerif",Font.BOLD,18));top.add(name);top.add(stats);
        climate=new JCheckBox(room.setting(),room.climate);climate.setOpaque(false);
        climate.addActionListener(e->{
            if(!research.climate(climate.isSelected())){climate.setSelected(room.climate);feedback.setText("Empty excess storage before switching off.");}
            refresh();
        });
        top.add(climate);add(top,BorderLayout.NORTH);
        JPanel body=new JPanel(new BorderLayout(10,10));body.setOpaque(false);
        JPanel actions=new JPanel(new GridLayout(0,1,4,6));actions.setOpaque(false);
        summary.setFont(new Font("SansSerif",Font.BOLD,16));actions.add(summary);
        actions.add(new JLabel("A filter assigned to research cannot produce batches. Release it to resume production."));
        JPanel buttons=new JPanel(new GridLayout(1,3,8,0));buttons.setOpaque(false);
        buttons.add(assign);buttons.add(store);buttons.add(take);actions.add(buttons);
        assign.addActionListener(e->{research.assign(line);refresh();});
        store.addActionListener(e->{if(research.store())feedback.setText("Stored one clear batch without selling it.");refresh();});
        take.addActionListener(e->{if(research.retrieve())feedback.setText("Batch moved to the receiver for delivery.");refresh();});
        actions.add(stock);actions.add(new JLabel("Technology tree    •    Select an available upgrade to answer its challenge."));
        body.add(actions,BorderLayout.NORTH);
        JPanel tree=new JPanel(new GridLayout(3,1,0,6));tree.setOpaque(false);
        JPanel middle=new JPanel(new GridLayout(1,2,8,0));middle.setOpaque(false);
        for(Research.Tech t:Research.Tech.values()){
            JButton node=new JButton();node.addActionListener(e->challenge(t));nodes[t.ordinal()]=node;
            if(t==Research.Tech.METER){tree.add(node);tree.add(middle);}
            else if(t==Research.Tech.ANALYSIS)tree.add(node);
            else middle.add(node);
        }
        tree.setPreferredSize(new Dimension(690,225));body.add(tree);
        add(body);add(feedback,BorderLayout.SOUTH);refresh();
    }
    void challenge(Research.Tech t){
        if(!research.blocked(t).isEmpty()){
            feedback.setText(t+"   •   "+research.blocked(t));return;
        }
        int answer=JOptionPane.showOptionDialog(this,t.question,t.title,JOptionPane.DEFAULT_OPTION,
            JOptionPane.QUESTION_MESSAGE,null,t.answers,null);
        if(answer<0)return;
        boolean passed=research.unlock(t,answer);
        feedback.setText((passed?"Unlocked. ":"Try again. No charge. ")+t.explanation);
        refresh();
    }
    void refresh(){
        int rate=0;
        for(var r:factory.rooms)for(var l:r.lines)if(l.assigned)rate+=research.rate(r);
        stats.setText("Batch cost "+(line.sandbox()?"free":"$"+line.batchCost())+"     •     Speed "+room.speedPercent()+"%     •     Research "+research.rate(room)+" RP/s per filter");
        summary.setText(research.points()+" RP     /     "+rate+" RP per sim second     /     "+(line.sandbox()?"Sandbox":"$"+line.cash)+(line.speed==0?"     PAUSED":""));
        assign.setEnabled(line.pos[1]>=0&&!line.ready&&!line.running&&!line.complete());
        assign.setText(line.assigned?"Release filter":line.pos[1]<0?"Place a filter first":"Assign filter");
        store.setEnabled(line.ready&&line.extra==0&&research.stored<research.capacity());
        take.setEnabled(research.stored>0&&!line.build.locked()&&line.pos[2]>=0&&!line.complete());
        stock.setText("Shared storage   "+research.stored+" / "+research.capacity()+" batches     •     Clear, undiluted 2 L batches only");
        for(Research.Tech t:Research.Tech.values()){
            String block=research.blocked(t);
            JButton b=nodes[t.ordinal()];
            b.setForeground(new Color(App.INK));
            b.setToolTipText(block.isEmpty()?t.effect:block);
            b.setBackground(new Color(research.known.contains(t)?0xb6e6c7:block.isEmpty()?0xd4e8ff:0xe5e9eb));
            String label="<html><center><b>"+t.title+"</b>   "+t.points+" RP"+(line.sandbox()?"":" + $"+t.cost)+"<br>"+t.effect+"<br>"+(block.isEmpty()?"Start challenge":block)+"</center></html>";
            if(!label.equals(b.getText()))b.setText(label);
        }
    }
    static void open(App app){
        ResearchPanel p=new ResearchPanel(app.factory);
        Timer refresh=new Timer(500,e->p.refresh());
        refresh.start();
        try{JOptionPane.showMessageDialog(app,p,"Room controls and research",JOptionPane.PLAIN_MESSAGE);}
        finally{refresh.stop();app.cancel();app.message=app.factory.label(app.lab);}
    }
}
