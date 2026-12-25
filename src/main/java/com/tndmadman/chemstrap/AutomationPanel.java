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
    final Ladder ladder=new Ladder(this);
    final JCheckBox both=new JCheckBox("2nd");
    final JComboBox<Gate> gate=new JComboBox<>(Gate.values());
    final JComboBox<Sensor> sensor2=new JComboBox<>(Sensor.values());
    final JComboBox<Op> op2=new JComboBox<>(Op.values());
    final JSpinner value2=new JSpinner(new SpinnerNumberModel(1,0,Integer.MAX_VALUE,1));
    final JToggleButton nodes=new JToggleButton("Node view");
    static final Color BG=new Color(0x20262b),FACE=new Color(0x34414a);
    static void dark(Container parent){
        for(Component c:parent.getComponents()){
            c.setForeground(Color.WHITE);
            c.setBackground(c instanceof JPanel||c instanceof JViewport||c instanceof JList?BG:FACE);
            if(c instanceof AbstractButton b&&!(c instanceof JCheckBox)){
                b.setContentAreaFilled(false);b.setOpaque(true);
                b.setBorder(BorderFactory.createLineBorder(new Color(0x637580)));
            }
            if(c instanceof Container child)dark(child);
        }
    }
    AutomationPanel(Lab l){
        super(new BorderLayout(12,12));
        line=l;plc=l.automation;
        setBorder(BorderFactory.createEmptyBorder(16,16,16,16));
        setBackground(BG);
        JPanel top=new JPanel(new GridLayout(0,1,0,5));top.setOpaque(false);
        Factory.Room room=l.build.room;
        JLabel title=new JLabel("LINE CONTROLLER     /     F"+room.floor+"   R"+room.number+"   Line "+(room.lines.indexOf(l)+1));
        title.setFont(new Font("SansSerif",Font.BOLD,18));top.add(title);
        enabled.setOpaque(false);enabled.setSelected(plc.enabled);
        enabled.addActionListener(e->{plc.enabled=enabled.isSelected();plc.alarm="";plc.lastIssue="";plc.status=plc.enabled?"Awaiting scan":"Off";refresh();});
        JPanel switches=new JPanel(new FlowLayout(FlowLayout.LEFT,8,0));
        switches.add(enabled);switches.add(nodes);
        nodes.setPreferredSize(new Dimension(130,25));
        nodes.addActionListener(e->{
            ladder.nodes=nodes.isSelected();
            nodes.setText(ladder.nodes?"Ladder view":"Node view");list.repaint();
        });
        JCheckBox gas=new JCheckBox("Test gas"),leak=new JCheckBox("Test leak");
        switches.add(gas);switches.add(leak);
        gas.addActionListener(e->{plc.gas=gas.isSelected();refresh();});
        leak.addActionListener(e->{plc.leak=leak.isSelected();refresh();});
        top.add(switches);top.add(state);
        top.add(new JLabel("* Game estimate    •    Active color = true    •    Drag rows to reorder or output nodes to swap connections. Edits disable automation."));
        add(top,BorderLayout.NORTH);
        JPanel live=new JPanel(new GridLayout(0,1,0,4));live.setOpaque(false);
        for(Sensor s:Sensor.values()){
            JLabel label=new JLabel();readings[s.ordinal()]=label;
            label.setOpaque(true);label.setBackground(new Color(0x24323b));label.setForeground(Color.WHITE);
            label.setBorder(BorderFactory.createEmptyBorder(4,12,4,12));live.add(label);
        }
        JScrollPane readingsPane=new JScrollPane(live);
        readingsPane.setPreferredSize(new Dimension(262,245));
        readingsPane.getVerticalScrollBar().setUnitIncrement(26);add(readingsPane,BorderLayout.WEST);
        list.setFont(new Font("SansSerif",Font.BOLD,15));
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.addListSelectionListener(e->{
            Rule selected=list.getSelectedValue();if(selected==null)return;
            sensor.setSelectedItem(selected.sensor());op.setSelectedItem(selected.op());
            threshold.setValue(selected.value());action.setSelectedItem(selected.action());
            Contact second=selected.second();both.setSelected(second!=null);gate.setSelectedItem(selected.gate());
            if(second!=null){sensor2.setSelectedItem(second.sensor());op2.setSelectedItem(second.op());value2.setValue(second.value());}
        });
        add(new JScrollPane(list));
        JPanel bottom=new JPanel(new GridLayout(3,1,0,7));bottom.setOpaque(false);
        JPanel edit=new JPanel(new GridLayout(1,4,7,0));edit.setOpaque(false);
        edit.add(sensor);edit.add(op);edit.add(threshold);edit.add(action);bottom.add(edit);
        JPanel extra=new JPanel(new GridLayout(1,4,7,0));extra.add(sensor2);extra.add(op2);extra.add(value2);JPanel logic=new JPanel(new GridLayout(1,2));logic.add(both);logic.add(gate);extra.add(logic);
        bottom.add(extra);bottom.setPreferredSize(new Dimension(800,112));
        JPanel buttons=new JPanel(new GridLayout(1,6,7,0));buttons.setOpaque(false);
        for(String name:new String[]{"Add","Replace","Up","Down","Remove","Reset cycle"}){
            JButton b=new JButton(name);buttons.add(b);b.addActionListener(e->edit(name));
        }
        bottom.add(buttons);add(bottom,BorderLayout.SOUTH);
        dark(this);
        for(JLabel reading:readings)reading.setBackground(new Color(0x2d373e));
        for(JComboBox<?> box:new JComboBox<?>[]{sensor,sensor2,op,op2,action,gate}){
            box.setUI(new javax.swing.plaf.basic.BasicComboBoxUI(){
                public void paintCurrentValueBackground(Graphics g,Rectangle bounds,boolean focus){
                    g.setColor(focus?new Color(App.LABEL):FACE);g.fillRect(bounds.x,bounds.y,bounds.width,bounds.height);
                }
            });
            box.setBackground(FACE);box.setForeground(Color.WHITE);
            box.setRenderer(new DefaultListCellRenderer(){
                public Component getListCellRendererComponent(JList<?> l,Object v,int i,boolean selected,boolean focus){
                    super.getListCellRendererComponent(l,v,i,selected,focus);
                    setBackground(selected?new Color(App.LABEL):FACE);setForeground(Color.WHITE);return this;
                }
            });
        }
        populate(0);refresh();
    }
    void populate(int i){
        list.setListData(plc.rules.toArray(Rule[]::new));
        if(!plc.rules.isEmpty()){list.setSelectedIndex(Math.min(i,plc.rules.size()-1));list.ensureIndexIsVisible(list.getSelectedIndex());}
    }
    void drop(int from,int to,boolean output){
        if(output){
            Rule a=plc.rules.get(from),b=plc.rules.get(to);
            plc.rules.set(from,new Rule(a.sensor(),a.op(),a.value(),b.action(),a.second(),a.gate()));
            plc.rules.set(to,new Rule(b.sensor(),b.op(),b.value(),a.action(),b.second(),b.gate()));
        }else plc.rules.add(to,plc.rules.remove(from));
        stopEditing(to);
    }
    void edit(String name){
        int i=list.getSelectedIndex();
        if(i<0&&!name.equals("Add")&&!name.equals("Reset cycle"))return;
        try{threshold.commitEdit();if(both.isSelected())value2.commitEdit();}catch(java.text.ParseException ex){state.setText("Enter a nonnegative whole number.");return;}
        Gate logic=(Gate)gate.getSelectedItem();
        if((name.equals("Add")||name.equals("Replace"))&&!both.isSelected()&&(logic==Gate.OR||logic==Gate.XOR)){
            JOptionPane.showMessageDialog(this,"Select 2nd to use two inputs.");return;
        }
        Rule rule=new Rule((Sensor)sensor.getSelectedItem(),(Op)op.getSelectedItem(),(Integer)threshold.getValue(),(Action)action.getSelectedItem(),
            both.isSelected()&&logic!=Gate.NOT?new Contact((Sensor)sensor2.getSelectedItem(),(Op)op2.getSelectedItem(),(Integer)value2.getValue()):null,logic);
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
        stopEditing(i);
    }
    void stopEditing(int i){
        enabled.setSelected(false);plc.enabled=false;plc.alarm="";plc.lastIssue="";plc.status="Off";
        populate(i);refresh();
    }
    void refresh(){
        list.repaint();
        state.setText(plc.hardware.stopped?"EMERGENCY STOP   /   Reset in PLC tools":(!plc.enabled||plc.alarm.isEmpty()?"":plc.alarm+"    /    ")+"Controller   /   "+(line.build.room.site.active.speed==0?"Paused":plc.status));
        for(Sensor s:Sensor.values()){
            int v=s.read(line);
            readings[s.ordinal()].setText(s+"    "+(v<0&&s!=Sensor.TEMP?"—":s==Sensor.CASH&&line.sandbox()?"Unlimited":v));
        }
    }
}
