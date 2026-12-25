package com.tndmadman.chemstrap;

import java.awt.*;
import java.util.Locale;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

final class PowerPanel extends JPanel {
    final Factory.Room room;
    final Power power;
    final JLabel status=new JLabel();
    final JLabel[] values=new JLabel[8];
    final JButton[] parts=new JButton[Power.Part.values().length];
    final JButton reset=new JButton("Reset breaker"),replace=new JButton("Replace fuse");
    final JProgressBar battery=new JProgressBar(0,1000);
    final JTextArea detail=new JTextArea();
    Power.Part placing;
    static String fmt(String pattern,Object... args){return String.format(Locale.ROOT,pattern,args);}
    PowerPanel(Factory.Room r){
        super(new BorderLayout(10,12));room=r;power=r.power;
        setBorder(new EmptyBorder(16,16,16,16));setBackground(new Color(App.BG));
        JPanel header=new JPanel(new GridLayout(0,1,0,6));header.setOpaque(false);
        status.setFont(new Font("SansSerif",Font.BOLD,18));header.add(status);
        JPanel controls=new JPanel(new GridLayout(1,3,8,0));controls.setOpaque(false);
        JComboBox<Power.Supply> supply=new JComboBox<>(Power.Supply.values());supply.setSelectedItem(power.supply);
        supply.addActionListener(e->{power.supply=(Power.Supply)supply.getSelectedItem();refresh();});
        JComboBox<Power.Region> region=new JComboBox<>(Power.Region.values());region.setSelectedItem(r.site.region);
        region.addActionListener(e->{r.site.region=(Power.Region)region.getSelectedItem();refresh();});
        JCheckBox grid=new JCheckBox("Grid supply",power.grid);grid.setOpaque(false);
        grid.addActionListener(e->{power.grid=grid.isSelected();power.online=power.available();power.gridWatts=0;refresh();});
        controls.add(supply);controls.add(region);controls.add(grid);header.add(controls);
        header.add(new JLabel("Supply applies to this room. The regional tariff applies to all rooms. Switch off grid supply to test backup."));
        add(header,BorderLayout.NORTH);
        JPanel center=new JPanel(new BorderLayout(8,8));center.setOpaque(false);
        JPanel metrics=new JPanel(new GridLayout(2,4,6,6));metrics.setOpaque(false);
        String[] labels={"Load voltage","Line current","Effective resistance","Power factor","Demand","Grid draw","Grid energy","Room cost"};
        for(int i=0;i<labels.length;i++){
            JPanel tile=new JPanel(new GridLayout(2,1));tile.setBackground(new Color(0x253239));
            tile.setBorder(new EmptyBorder(7,12,7,12));JLabel title=new JLabel(labels[i]);title.setForeground(Color.WHITE);tile.add(title);
            JLabel value=values[i]=new JLabel();value.setForeground(new Color(0x88edba));value.setFont(new Font("Monospaced",Font.BOLD,18));
            tile.add(value);metrics.add(tile);
        }
        center.add(metrics,BorderLayout.NORTH);
        detail.setEditable(false);detail.setFont(new Font("Monospaced",Font.PLAIN,14));detail.setMargin(new Insets(9,10,9,10));
        center.add(new JScrollPane(detail));battery.setStringPainted(true);battery.setForeground(new Color(App.GREEN));
        battery.setPreferredSize(new Dimension(0,26));center.add(battery,BorderLayout.SOUTH);add(center);
        JPanel footer=new JPanel(new GridLayout(0,1,0,6));footer.setOpaque(false);
        JPanel limits=new JPanel(new GridLayout(1,6,6,0));limits.setOpaque(false);
        JSpinner breaker=new JSpinner(new SpinnerNumberModel(power.breaker,1,1000,1));
        JSpinner fuse=new JSpinner(new SpinnerNumberModel(power.fuse,1,1000,1));
        breaker.addChangeListener(e->power.breaker=(Integer)breaker.getValue());
        fuse.addChangeListener(e->power.fuse=(Integer)fuse.getValue());
        reset.addActionListener(e->{power.tripped=false;power.online=power.available();refresh();});
        replace.addActionListener(e->{power.blown=false;power.online=power.available();refresh();});
        limits.add(new JLabel("Breaker limit (A)"));limits.add(breaker);limits.add(reset);
        limits.add(new JLabel("Fuse limit (A)"));limits.add(fuse);limits.add(replace);footer.add(limits);
        footer.add(new JLabel("Select a device, then click a tile to install or relocate it. One of each per room. A panel displays wiring."));
        JPanel devices=new JPanel(new GridLayout(1,6,5,0));devices.setOpaque(false);
        for(var part:Power.Part.values()){
            JButton b=parts[part.ordinal()]=new JButton();b.setMargin(new Insets(3,2,3,2));devices.add(b);
            b.addActionListener(e->{placing=part;SwingUtilities.getWindowAncestor(this).dispose();});
        }
        footer.add(devices);
        JPanel key=new JPanel(new GridLayout(1,6,5,0));key.setOpaque(false);
        for(int i=0;i<6;i++){
            JLabel label=new JLabel(Power.ROLES[i],SwingConstants.CENTER);label.setOpaque(true);label.setBackground(new Color(0x46545d));
            label.setForeground(Color.WHITE);label.setBorder(BorderFactory.createMatteBorder(0,0,5,0,new Color(Power.WIRES[i])));key.add(label);
        }
        footer.add(key);add(footer,BorderLayout.SOUTH);refresh();
    }
    void refresh(){
        int watts=power.demand(room);
        status.setText("POWER   /   F"+room.floor+" R"+room.number+"    •    "+power.status()+(room.site.active.speed==0?"    /    Paused":""));
        status.setForeground(new Color(power.online?App.LABEL:0xb83229));
        String[] data={fmt("%.0f V",power.online?power.volts():0),fmt("%.2f A",power.online?power.amps(watts):0),
            watts==0?"Open":fmt("%.2f Ω",power.resistance(watts)),fmt("%.2f",power.supply.pf),
            watts+" W",fmt("%.1f W",power.gridWatts),fmt("%.4f kWh",power.gridWh/1000),fmt("$%.5f",power.cost)};
        for(int i=0;i<data.length;i++)values[i].setText(data[i]);
        StringBuilder lines=new StringBuilder(fmt("Supply efficiency %.0f%%    Requested %.2f A    Station %d W    %s%n",
            100*power.efficiency(),power.amps(watts),room.station.efficiency*125,room.site.active.sandbox()?"Sandbox estimate":"Billed in whole dollars"));
        lines.append("Running equipment    Feed 120 W    Filter 700 W    Receiver 80 W    Research filter 150 W\n");
        int i=0;
        for(Lab l:room.lines)lines.append(fmt("Line %d    %d W    %s%n",++i,Power.load(l),l.automation.hardware.stopped?"Stopped":l.running?"Filtering":l.assigned?"Research":"Standby"));
        if(!detail.getText().contentEquals(lines))detail.setText(lines.toString());
        battery.setValue((int)(1000*power.charge/Power.CAPACITY));
        battery.setString(power.has(Power.Part.BATTERY)?fmt("Battery   %.2f / %.0f Wh",power.charge,Power.CAPACITY):"No battery installed");
        reset.setEnabled(power.tripped);replace.setEnabled(power.blown);
        for(var p:Power.Part.values())parts[p.ordinal()].setText((power.has(p)?"✓ ":"+ ")+p);
    }
    static void open(App app){
        var panel=new PowerPanel(app.factory.room());
        JDialog dialog=new JDialog(SwingUtilities.getWindowAncestor(app),"ChemStrap   /   Electrical distribution",Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setContentPane(panel);dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        dialog.getRootPane().registerKeyboardAction(e->dialog.dispose(),KeyStroke.getKeyStroke("ESCAPE"),WHEN_IN_FOCUSED_WINDOW);
        Rectangle screen=GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        dialog.setSize(Math.min(1010,screen.width),Math.min(650,screen.height));dialog.setLocationRelativeTo(app);
        Timer timer=new Timer(200,e->panel.refresh());timer.start();
        try{dialog.setVisible(true);}finally{timer.stop();}
        if(panel.placing!=null){app.cancel();app.tool=14;app.electrical=panel.placing;app.message="Place "+panel.placing+" on a free tile. Right click cancels.";}
    }
}
