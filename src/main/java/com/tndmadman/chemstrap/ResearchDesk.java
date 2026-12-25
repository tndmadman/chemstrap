package com.tndmadman.chemstrap;

import java.awt.*;
import java.util.*;
import javax.swing.*;
import static com.tndmadman.chemstrap.Research.Tech;

final class ResearchDesk extends JPanel {
    final ResearchPanel controls;
    final Research r;
    final JLabel head=new JLabel(),event=new JLabel(),station=new JLabel();
    final JButton upgrade=new JButton(),answer=new JButton("Answer challenge");
    final DefaultListModel<Tech> model=new DefaultListModel<>();
    final JList<Tech> list=new JList<>(model);
    final JProgressBar active=bar(App.GREEN);
    final JProgressBar[] progress=new JProgressBar[Tech.FIELDS.length];
    final int[] totals=new int[Tech.FIELDS.length];
    final JLabel[] captions=new JLabel[Tech.FIELDS.length];
    static JProgressBar bar(int color){
        JProgressBar b=new JProgressBar(0,1000);
        b.setForeground(new Color(color));b.setBackground(new Color(0xe0e6e9));
        b.setBorderPainted(false);b.setPreferredSize(new Dimension(100,12));return b;
    }
    static void animate(JProgressBar b,int goal){
        int diff=goal-b.getValue();
        if(diff!=0)b.setValue(b.getValue()+Integer.signum(diff)*Math.max(1,(Math.abs(diff)+4)/5));
    }
    ResearchDesk(ResearchPanel panel){
        super(new BorderLayout(18,14));controls=panel;r=panel.research;
        setBorder(BorderFactory.createEmptyBorder(16,16,16,16));setBackground(Color.WHITE);
        JPanel top=new JPanel(new GridLayout(0,1,0,6));top.setOpaque(false);
        head.setFont(new Font("SansSerif",Font.BOLD,17));top.add(head);top.add(active);
        top.add(new JLabel("Only the first project runs. A passed challenge authorizes automatic spending when its RP and cash are available."));
        add(top,BorderLayout.NORTH);
        JPanel left=new JPanel(new BorderLayout(8,8));left.setOpaque(false);
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);list.setFixedCellHeight(32);
        list.setCellRenderer(new DefaultListCellRenderer(){
            public Component getListCellRendererComponent(JList<?> l,Object v,int i,boolean sel,boolean focus){
                Tech t=(Tech)v;
                String text="  "+(i+1)+".   "+t.title+"    •    "+t.points+" RP"+(r.site.active.sandbox()?"":"   $"+t.cost)
                    +"    •    "+(r.passed.contains(t)?"Passed":"Challenge needed");
                return super.getListCellRendererComponent(l,text,i,sel,focus);
            }
        });
        left.add(new JScrollPane(list));
        JPanel actions=new JPanel(new GridLayout(1,4,5,0));actions.setOpaque(false);
        for(String label:new String[]{"Up","Down","Remove","Show on map"}){
            JButton b=new JButton(label);actions.add(b);
            b.addActionListener(e->{
                Tech t=list.getSelectedValue();if(t==null)return;
                int i=r.queue.indexOf(t);
                if(label.equals("Show on map")){
                    controls.map.search.setText("");controls.map.branch.setSelectedIndex(0);
                    controls.tabs.setSelectedComponent(controls.map);controls.map.select(t,true);return;
                }
                if(label.equals("Remove")){
                    if(JOptionPane.showConfirmDialog(this,"Remove "+t+" and all queued projects that depend on it?","Queue",JOptionPane.YES_NO_OPTION)==0)r.remove(t);
                }else if(!r.move(i,label.equals("Up")?-1:1)){
                    Toolkit.getDefaultToolkit().beep();
                }
                refresh();list.setSelectedValue(t,true);
            });
        }
        JPanel footer=new JPanel(new GridLayout(2,1,6,6));footer.add(actions);footer.add(answer);
        answer.addActionListener(e->{
            Tech t=list.getSelectedValue();if(t==null||r.passed.contains(t))return;
            int choice=controls.ask(t);
            if(choice<0)return;
            boolean ok=r.qualify(t,choice);refresh();
            JOptionPane.showMessageDialog(this,(ok?"Passed. ":"Try again. ")+t.explanation);
        });
        left.add(footer,BorderLayout.SOUTH);add(left);
        JPanel right=new JPanel(new GridLayout(Tech.FIELDS.length,1,0,6));right.setOpaque(false);
        right.setPreferredSize(new Dimension(345,350));
        for(Tech t:Tech.ALL.values())if(Research.ranked(t))totals[t.branch]++;
        for(int i=0;i<totals.length;i++){
            JPanel row=new JPanel(new BorderLayout());row.setOpaque(false);
            captions[i]=new JLabel();row.add(captions[i]);
            progress[i]=bar(Tech.COLORS[i]);row.add(progress[i],BorderLayout.SOUTH);right.add(row);
        }
        add(right,BorderLayout.EAST);
        JPanel bottom=new JPanel(new GridLayout(0,1,0,5));bottom.setOpaque(false);
        JPanel tools=new JPanel(new BorderLayout());tools.setOpaque(false);tools.add(station);tools.add(upgrade,BorderLayout.EAST);
        upgrade.addActionListener(e->{r.upgrade();controls.refresh();});
        bottom.add(tools);bottom.add(event);add(bottom,BorderLayout.SOUTH);
        refresh();
    }
    void refresh(){
        Tech chosen=list.getSelectedValue();
        boolean changed=model.size()!=r.queue.size();
        for(int i=0;!changed&&i<model.size();i++)changed=model.get(i)!=r.queue.get(i);
        if(changed){
            model.clear();for(Tech t:r.queue)model.addElement(t);
            if(chosen!=null&&r.queue.contains(chosen))list.setSelectedValue(chosen,true);
            else if(!model.isEmpty())list.setSelectedIndex(0);
        }
        list.repaint();
        answer.setEnabled(list.getSelectedValue()!=null&&!r.passed.contains(list.getSelectedValue()));
        Tech first=r.queue.isEmpty()?null:r.queue.get(0);
        String state=first==null?"Add a technology from the network":!r.passed.contains(first)?"Answer challenge":r.blocked(first);
        head.setText((first==null?"Queue empty":first.title+"   •   "+r.points()+" / "+first.points+" RP")+"   •   "+(r.site.active.speed==0?"Paused":state.isEmpty()?"Ready":state));
        animate(active,first==null?0:(int)Math.min(1000,r.progress*50/first.points));
        int[] done=new int[totals.length];for(Tech t:r.known)if(Research.ranked(t))done[t.branch]++;
        for(int i=0;i<done.length;i++){
            int goal=1000*done[i]/totals[i];
            captions[i].setText(Tech.FIELDS[i]+"     "+done[i]+"/"+totals[i]+"    "+String.format(Locale.ROOT,"%.1f%%",100.*done[i]/totals[i]));
            animate(progress[i],goal);
        }
        Factory.Room room=r.site.room();Research.Station next=room.station.next();
        station.setText(ResearchBench.model(room.station)+" "+room.station.label+"   •   "+r.stationRate(room)+" RP/s here   •   "+String.format(Locale.ROOT,"%.2f",r.totalRate())+" RP/s site-wide   •   "+(r.site.active.sandbox()?"Sandbox":"$"+r.site.active.cash));
        upgrade.setEnabled(next!=null&&(r.site.active.sandbox()||r.site.active.cash>=next.cost));
        upgrade.setText(next==null?"Maximum quality":"Install "+next.label+"  +"+(next.efficiency*r.rate(room)-r.stationRate(room))+" RP/s"+(r.site.active.sandbox()?"":"   $"+next.cost));
        event.setText("Breakthroughs: "+r.breakthroughs+"   •   20% chance of +10 RP every 30 active simulation seconds.   "+r.notice);
    }
}
