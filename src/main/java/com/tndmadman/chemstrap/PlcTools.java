package com.tndmadman.chemstrap;

import java.awt.*;
import javax.swing.*;
import java.util.List;

final class PlcTools extends JPanel {
    record Layout(List<Automation.Rule> rules,String source,int[] colors,boolean nodes){}
    static Layout clipboard;
    final JTextArea text=new JTextArea();
    final JLabel status=new JLabel("Apply changes before closing. Applying or pasting disables automatic actions.");
    Hardware.Unit install;
    boolean remove;
    JButton button(String label,Runnable action){
        JButton b=new JButton(label);b.addActionListener(e->action.run());return b;
    }
    PlcTools(AutomationPanel editor,JDialog dialog){
        super(new BorderLayout(12,10));
        Automation plc=editor.plc;
        Hardware hw=plc.hardware;
        setBackground(AutomationPanel.BG);setBorder(BorderFactory.createEmptyBorder(14,14,14,14));
        JPanel top=new JPanel(new GridLayout(0,1,0,8));
        JPanel devices=new JPanel(new GridLayout(1,6,6,0));
        var type=new JComboBox<>(Hardware.Device.values());
        var sensor=new JComboBox<>(Automation.Sensor.values());
        var command=new JComboBox<>(Hardware.Command.values());
        var rf=new JCheckBox("Wireless");
        devices.add(type);devices.add(sensor);devices.add(command);devices.add(rf);
        devices.add(button("Place on grid",()->{
            var d=(Hardware.Device)type.getSelectedItem();
            if(d==Hardware.Device.SENSOR&&(sensor.getSelectedIndex()>=Automation.Sensor.CH0.ordinal()||
                hw.units.values().stream().filter(u->u.type()==Hardware.Device.SENSOR).count()>=8)){
                status.setText("Choose a non-channel input. Maximum eight probes per line.");return;
            }
            install=new Hardware.Unit(d,(Automation.Sensor)sensor.getSelectedItem(),
                rf.isSelected()&&(d==Hardware.Device.SENSOR||d==Hardware.Device.HMI),(Hardware.Command)command.getSelectedItem());
            dialog.dispose();
        }));
        devices.add(button("Remove device",()->{remove=true;dialog.dispose();}));
        top.add(new JLabel("Hardware    /    Select a device, display input and HMI command. Use Inspect to operate installed devices."));
        top.add(devices);
        JPanel signals=new JPanel(new GridLayout(1,7,6,0));
        for(Hardware.Signal s:Hardware.Signal.values()){
            JButton b=new JButton(s.name());signals.add(b);
            b.addActionListener(e->{
                Color c=JColorChooser.showDialog(this,s+" signal",hw.color(s));
                if(c!=null){hw.colors[s.ordinal()]=c.getRGB()&0xffffff;swatches(signals,hw);editor.repaint();}
            });
        }
        JButton stop=new JButton(hw.stopped?"Reset stop":"E-STOP");
        stop.addActionListener(e->{
            if(hw.stopped)hw.stopped=false;else hw.stop(editor.line);
            stop.setText(hw.stopped?"Reset stop":"E-STOP");editor.refresh();
        });
        signals.add(stop);top.add(signals);add(top,BorderLayout.NORTH);
        text.setFont(new Font("Monospaced",Font.PLAIN,15));text.setText(plc.program.source);
        text.setMargin(new Insets(10,10,10,10));
        add(new JScrollPane(text));
        JTextArea help=new JTextArea("""
            FUNCTION BLOCKS    /    R0 – R7
            SET R0 LEVEL
            ADD R1 R0 10
            SUBTRACT R2 R1 5
            MUL R3 R2 2
            DIV R4 R3 10
            TIMER R5 IDLE 3     seconds
            COUNT R6 MATCH      rising edge
            PID R7 FLOW 180 0.1 0.1 0
            SPEED R7            10–100%

            SUB NAME ... END on separate lines.
            CALL NAME from the main program.
            Use a separate register per timer,
            counter or PID. Registers appear
            in the ladder input list.
            """);
        help.setEditable(false);help.setFont(new Font("Monospaced",Font.PLAIN,13));
        add(new JScrollPane(help),BorderLayout.EAST);
        JPanel footer=new JPanel(new GridLayout(2,1,0,6));
        JPanel controls=new JPanel(new GridLayout(1,5,6,0));
        controls.add(button("Example",()->text.setText(PlcProgram.SAMPLE)));
        controls.add(button("Input names",()->{
            StringBuilder names=new StringBuilder();
            for(var s:Automation.Sensor.values())names.append(s.name()+"    "+s+"\n");
            JTextArea area=new JTextArea(names.toString(),14,34);area.setEditable(false);area.setCaretPosition(0);
            JOptionPane.showMessageDialog(this,new JScrollPane(area),"Input names",JOptionPane.PLAIN_MESSAGE);
        }));
        controls.add(button("Apply program",()->{
            try{
                plc.program.compile(text.getText());editor.stopEditing(0);
                status.setText("Applied. Enable automation in the Automation tab to run.");
            }catch(IllegalArgumentException ex){status.setText(ex.getMessage());}
        }));
        controls.add(button("Copy layout",()->{
            clipboard=copy(editor);status.setText("Copied applied program, ladder rules, view and colors. Select another line to paste.");
        }));
        controls.add(button("Paste layout",()->{
            if(clipboard==null){status.setText("Copy a layout first.");return;}
            paste(editor,clipboard);text.setText(plc.program.source);swatches(signals,hw);status.setText("Layout pasted. Automation is off.");
        }));
        footer.add(controls);footer.add(status);add(footer,BorderLayout.SOUTH);
        AutomationPanel.dark(this);swatches(signals,hw);
        for(var box:new JComboBox<?>[]{type,sensor,command}){
            box.setForeground(Color.BLACK);box.setBackground(Color.WHITE);
        }
        text.setCaretColor(Color.WHITE);stop.setBackground(new Color(0xad2834));
    }
    static void swatches(JPanel panel,Hardware hw){
        for(var s:Hardware.Signal.values()){
            JButton b=(JButton)panel.getComponent(s.ordinal());
            b.setBorder(BorderFactory.createMatteBorder(0,0,6,0,hw.color(s)));
        }
    }
    static Layout copy(AutomationPanel editor){
        var plc=editor.plc;
        return new Layout(List.copyOf(plc.rules),plc.program.source,plc.hardware.colors.clone(),editor.nodes.isSelected());
    }
    static void paste(AutomationPanel editor,Layout layout){
        var plc=editor.plc;
        plc.program.compile(layout.source);
        plc.rules.clear();plc.rules.addAll(layout.rules);
        System.arraycopy(layout.colors,0,plc.hardware.colors,0,layout.colors.length);
        if(editor.nodes.isSelected()!=layout.nodes)editor.nodes.doClick(0);
        editor.stopEditing(0);
    }
}
