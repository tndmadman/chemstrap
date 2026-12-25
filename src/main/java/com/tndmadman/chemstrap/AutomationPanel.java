package com.tndmadman.chemstrap;

import java.awt.*;
import javax.swing.*;
import com.tndmadman.chemstrap.Automation.Action;
import static com.tndmadman.chemstrap.Automation.*;

final class AutomationPanel extends JPanel {
    final Lab line;
    final Automation plc;
    final JLabel state=new JLabel();
    final JLabel[] readings=new JLabel[Sensor.values().length];
    final JList<Rule> list=new JList<>();
    final JComboBox<Sensor> sensor=new JComboBox<>(Sensor.values());
    final JComboBox<Op> op=new JComboBox<>(Op.values());
    final JComboBox<Action> action=new JComboBox<>(Action.values());
    final JSpinner threshold=new JSpinner(new SpinnerNumberModel(1,0,Integer.MAX_VALUE,1));
    final JCheckBox enabled=new JCheckBox("Enable automatic actions and spending");
    AutomationPanel(Lab l){
        super(new BorderLayout(12,12));
        line=l;plc=l.automation;
        setBorder(BorderFactory.createEmptyBorder(16,16,16,16));
        setBackground(new Color(App.BG));
        JPanel top=new JPanel(new GridLayout(0,1,0,5));top.setOpaque(false);
        Factory.Room room=l.build.room;
        JLabel title=new JLabel("LINE CONTROLLER     /     F"+room.floor+"   R"+room.number+"   Line "+(room.lines.indexOf(l)+1));
        title.setFont(new Font("SansSerif",Font.BOLD,18));top.add(title);
        enabled.setOpaque(false);enabled.setSelected(plc.enabled);
        enabled.addActionListener(e->{plc.enabled=enabled.isSelected();plc.lastIssue="";plc.status=plc.enabled?"Awaiting scan":"Off";refresh();});
        top.add(enabled);top.add(state);
        top.add(new JLabel("First matching rule wins. Editing stops automation. Enable again to run the new rules."));
        add(top,BorderLayout.NORTH);
        JPanel live=new JPanel(new GridLayout(0,1,0,4));live.setOpaque(false);
        for(Sensor s:Sensor.values()){
            JLabel label=new JLabel();readings[s.ordinal()]=label;
            label.setOpaque(true);label.setBackground(new Color(0x24323b));label.setForeground(Color.WHITE);
            label.setBorder(BorderFactory.createEmptyBorder(4,12,4,12));live.add(label);
        }
        live.setPreferredSize(new Dimension(257,270));add(live,BorderLayout.WEST);
        list.setFixedCellHeight(35);list.setFont(new Font("SansSerif",Font.BOLD,15));
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.addListSelectionListener(e->{
            Rule selected=list.getSelectedValue();if(selected==null)return;
            sensor.setSelectedItem(selected.sensor());op.setSelectedItem(selected.op());
            threshold.setValue(selected.value());action.setSelectedItem(selected.action());
        });
        add(new JScrollPane(list));
        JPanel bottom=new JPanel(new GridLayout(2,1,0,7));bottom.setOpaque(false);
        JPanel edit=new JPanel(new GridLayout(1,4,7,0));edit.setOpaque(false);
        edit.add(sensor);edit.add(op);edit.add(threshold);edit.add(action);bottom.add(edit);
        JPanel buttons=new JPanel(new GridLayout(1,6,7,0));buttons.setOpaque(false);
        for(String name:new String[]{"Add","Replace","Up","Down","Remove","Reset cycle"}){
            JButton b=new JButton(name);buttons.add(b);b.addActionListener(e->edit(name));
        }
        bottom.add(buttons);add(bottom,BorderLayout.SOUTH);
        populate(0);refresh();
    }
    void populate(int i){
        list.setListData(plc.rules.toArray(Rule[]::new));
        if(!plc.rules.isEmpty()){list.setSelectedIndex(Math.min(i,plc.rules.size()-1));list.ensureIndexIsVisible(list.getSelectedIndex());}
    }
    void edit(String name){
        int i=list.getSelectedIndex();
        if(i<0&&!name.equals("Add")&&!name.equals("Reset cycle"))return;
        try{threshold.commitEdit();}catch(java.text.ParseException ex){state.setText("Enter a nonnegative whole number.");return;}
        Rule rule=new Rule((Sensor)sensor.getSelectedItem(),(Op)op.getSelectedItem(),(Integer)threshold.getValue(),(Action)action.getSelectedItem());
        switch(name){
            case "Add" -> {
                if(plc.rules.size()>=64){state.setText("64 rules maximum");return;}
                i=plc.rules.size();plc.rules.add(rule);
            }
            case "Replace" -> plc.rules.set(i,rule);
            case "Remove" -> plc.rules.remove(i);
            case "Reset cycle" -> {plc.rules.clear();plc.rules.addAll(CYCLE);i=0;}
            default -> {
                int dest=i+(name.equals("Up")?-1:1);
                if(dest<0||dest>=plc.rules.size())return;
                java.util.Collections.swap(plc.rules,i,dest);i=dest;
            }
        }
        enabled.setSelected(false);plc.enabled=false;plc.lastIssue="";plc.status="Off";
        populate(i);refresh();
    }
    void refresh(){
        state.setText("Controller   /   "+(line.build.room.site.active.speed==0?"Paused":plc.status));
        for(Sensor s:Sensor.values())readings[s.ordinal()].setText(s+"    "+(s==Sensor.CASH&&line.sandbox()?"Unlimited":s.read(line)));
    }
}
