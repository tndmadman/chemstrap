package com.tndmadman.chemstrap;

import java.awt.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import static com.tndmadman.chemstrap.PowerPanel.fmt;

final class ThermalPanel extends JPanel {
    final Lab line;
    final Thermal t;
    final Factory.Room room;
    Thermal.Device placing;
    final JLabel state=new JLabel(),reading=new JLabel(),transfer=new JLabel(),properties=new JLabel();
    final JCheckBox run=new JCheckBox("Enable device");
    final JComboBox<Thermal.Device> devices=new JComboBox<>();
    final JProgressBar[] phase=new JProgressBar[3];
    final JSpinner setpoint;
    ThermalPanel(Lab l){
        super(new BorderLayout(12,14));
        line=l;t=l.thermal;room=l.build.room;
        setBackground(new Color(App.BG));setBorder(new EmptyBorder(16,16,16,16));
        JPanel header=new JPanel(new GridLayout(2,1,0,6));header.setOpaque(false);
        JLabel title=new JLabel("THERMAL CONTROL    /    F"+room.floor+" R"+room.number+"    •    Line "+(room.lines.indexOf(l)+1));
        title.setFont(new Font("SansSerif",Font.BOLD,19));title.setForeground(new Color(App.LABEL));header.add(title);
        header.add(state);add(header,BorderLayout.NORTH);
        JPanel body=new JPanel(new GridLayout(1,2,12,0));body.setOpaque(false);
        JPanel controls=new JPanel(new GridLayout(0,2,6,10));controls.setOpaque(false);
        for(var d:t.cells.keySet())devices.addItem(d);
        devices.setSelectedItem(t.selected);
        controls.add(new JLabel("Installed device"));controls.add(devices);
        setpoint=new JSpinner(new SpinnerNumberModel(t.target,-30,120,1));
        setpoint.addChangeListener(e->{t.target=(Integer)setpoint.getValue();refresh();});
        controls.add(new JLabel("Requested °C"));controls.add(setpoint);
        JComboBox<Thermal.Material> vessel=new JComboBox<>(Thermal.Material.values());
        vessel.setSelectedItem(t.material);vessel.addActionListener(e->{t.material=(Thermal.Material)vessel.getSelectedItem();refresh();});
        controls.add(new JLabel("Vessel material"));controls.add(vessel);
        JSpinner insulation=new JSpinner(new SpinnerNumberModel(t.insulation,0,100,5));
        insulation.addChangeListener(e->{t.insulation=(Integer)insulation.getValue();refresh();});
        controls.add(new JLabel("Insulation (%)"));controls.add(insulation);
        JComboBox<String> peer=new JComboBox<>();peer.addItem("No partner");
        for(int i=0;i<room.lines.size();i++)peer.addItem("Line "+(i+1)+(room.lines.get(i)==l?" (this line)":""));
        peer.setSelectedIndex(t.partner+1);
        peer.addActionListener(e->{t.partner=peer.getSelectedIndex()-1;refresh();});
        controls.add(new JLabel("Exchanger partner"));controls.add(peer);
        JCheckBox overlay=new JCheckBox("Thermal overlay",t.overlay);
        overlay.addActionListener(e->t.overlay=overlay.isSelected());
        run.setEnabled(!t.cells.isEmpty());run.setSelected(t.enabled);
        run.addActionListener(e->{t.enabled=run.isSelected();refresh();});
        devices.addActionListener(e->{t.selected=(Thermal.Device)devices.getSelectedItem();t.enabled=false;run.setSelected(false);refresh();});
        controls.add(run);controls.add(overlay);body.add(controls);
        JPanel meters=new JPanel(new GridLayout(0,1,0,7));meters.setBackground(new Color(0x24303a));meters.setBorder(new EmptyBorder(12,12,12,12));
        reading.setFont(new Font("SansSerif",Font.BOLD,18));
        for(var label:new JLabel[]{reading,transfer,properties}){label.setForeground(Color.WHITE);meters.add(label);}
        for(int i=0;i<3;i++){phase[i]=new JProgressBar(0,1000);phase[i].setStringPainted(true);phase[i].setForeground(Color.GRAY);meters.add(phase[i]);}
        body.add(meters);add(body);
        JPanel foot=new JPanel(new BorderLayout(6,8));foot.setOpaque(false);
        foot.add(new JLabel("Select a device below to place or move it. Enable it here after placement. One active device per line."),BorderLayout.NORTH);
        JPanel buttons=new JPanel(new GridLayout(3,3,6,6));buttons.setOpaque(false);
        for(var d:Thermal.Device.values()){
            JButton b=new JButton((t.cells.containsKey(d)?"✓ ":"+ ")+d.title+"   "+d.watts+" W");
            b.addActionListener(e->{placing=d;SwingUtilities.getWindowAncestor(this).dispose();});buttons.add(b);
        }
        foot.add(buttons);foot.add(new JLabel("Closed water model   •   Ambient 21 °C   •   Ice and vapor hold processing until the batch returns to liquid."),BorderLayout.SOUTH);
        add(foot,BorderLayout.SOUTH);refresh();
    }
    void refresh(){
        boolean loaded=Thermal.loaded(line);
        boolean live=room.power.online&&!line.automation.hardware.stopped&&room.site.active.speed>0;
        String mode=t.cells.isEmpty()?"No device installed":!t.enabled?"Off":!loaded?"Awaiting batch":!live?"Suspended":
            t.selected==Thermal.Device.EXCHANGER&&t.peer(line)==null?"Needs a second loaded line":
            t.request(line)>0?"Heating":t.request(line)<0?"Cooling":"Standby";
        state.setText(mode+"    •    Effective target "+t.setpoint()+" °C    •    "+(live?t.watts(line):0)+" W    •    Captured grit "+line.grit+" g");
        reading.setText(loaded?fmt("%.2f °C    /    %.3f L condensed",t.temp(),t.condensedLiters(line)):"No batch");
        double kw=loaded&&live?t.input:0;
        transfer.setForeground(kw==0?Color.WHITE:new Color(kw>0?0xff8888:0x77bdff));
        transfer.setText(fmt("Net transfer %+.3f kW    •    Ambient %+.3f kW",kw,loaded&&room.site.active.speed>0?t.ambient:0));
        properties.setText(fmt("Wall k %.1f W/(m·K)    •    Liquid cp %.2f kJ/(kg·K)",t.material.k,Thermal.CP));
        double[] amounts={t.ice(),t.fluid(),t.steam()};String[] names={"Ice","Liquid","Vapor"};
        for(int i=0;i<3;i++){
            double share=loaded?amounts[i]:0;
            phase[i].setValue((int)Math.round(1000*share));
            phase[i].setString(fmt("%s    %.2f%%    %.3f kg",names[i],100*share,line.volume()*share));
        }
    }
    static void open(App app){
        ThermalPanel panel=new ThermalPanel(app.lab);
        JDialog dialog=new JDialog(SwingUtilities.getWindowAncestor(app),"ChemStrap   /   Thermal control",Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setContentPane(panel);dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        dialog.getRootPane().registerKeyboardAction(e->dialog.dispose(),KeyStroke.getKeyStroke("ESCAPE"),WHEN_IN_FOCUSED_WINDOW);
        Rectangle screen=GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        dialog.setSize(Math.min(1020,screen.width),Math.min(620,screen.height));dialog.setLocationRelativeTo(app);
        Timer timer=new Timer(200,e->panel.refresh());timer.start();
        try{dialog.setVisible(true);}finally{timer.stop();}
        if(panel.placing!=null){app.cancel();app.tool=16;app.heating=panel.placing;app.message="Place "+panel.placing.title+" on a free tile. Right click cancels.";}
    }
}
