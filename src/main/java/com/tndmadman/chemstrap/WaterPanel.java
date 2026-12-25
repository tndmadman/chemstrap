package com.tndmadman.chemstrap;

import java.awt.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import static com.tndmadman.chemstrap.PowerPanel.fmt;

final class WaterPanel extends JPanel {
    final Factory.Room room;
    final Water water;
    Water.Part placing;
    final JLabel[][] values=new JLabel[11][2];
    final JLabel[] totals=new JLabel[7];
    final JCheckBox[] treatment=new JCheckBox[3];
    final JLabel tariff=new JLabel();
    final JProgressBar recovery=new JProgressBar(0,1000);
    static final String[] NAMES={"Temperature","Pressure","Nominal flow / line","Hardness","Dissolved minerals",
        "pH","Conductivity","Water purity","Contaminants","Dissolved gases","Contaminant removal"};
    static JLabel label(String title,Color bg,Color fg){
        JLabel l=new JLabel(title);l.setOpaque(true);l.setBackground(bg);l.setForeground(fg);
        l.setBorder(new EmptyBorder(3,10,3,10));return l;
    }
    WaterPanel(Factory.Room r){
        super(new BorderLayout(14,12));room=r;water=r.water;
        setBorder(new EmptyBorder(16,16,16,16));setBackground(new Color(App.BG));
        Color ink=new Color(App.INK),dark=new Color(0x26363f),mint=new Color(0x9af5c3);
        JPanel top=new JPanel(new GridLayout(2,1,0,6));top.setOpaque(false);
        JLabel name=new JLabel("WATER   /   F"+r.floor+" R"+r.number+"    •    Simulated municipal supply");
        name.setFont(new Font("SansSerif",Font.BOLD,19));name.setForeground(new Color(App.LABEL));top.add(name);
        tariff.setForeground(ink);top.add(tariff);add(top,BorderLayout.NORTH);
        JPanel body=new JPanel(new GridLayout(1,2,14,0));body.setOpaque(false);
        JPanel table=new JPanel(new GridLayout(12,3,1,1));
        for(String s:new String[]{"Property","Incoming","Delivered"})table.add(label(s,dark,Color.WHITE));
        for(int i=0;i<NAMES.length;i++){
            Color bg=i%2==0?Color.WHITE:new Color(0xf2f6f7);
            table.add(label(NAMES[i],bg,ink));
            for(int j=0;j<2;j++){
                values[i][j]=label("",bg,j==0?ink:new Color(App.LABEL));table.add(values[i][j]);
            }
        }
        body.add(table);
        JPanel controls=new JPanel(new GridLayout(0,1,0,5));controls.setOpaque(false);
        JPanel pressure=new JPanel(new GridLayout(1,2,6,0));pressure.setOpaque(false);
        JSpinner setting=new JSpinner(new SpinnerNumberModel(water.setting,50,500,10));
        setting.setEnabled(water.active(Water.Part.REGULATOR));
        setting.addChangeListener(e->{water.setting=(Integer)setting.getValue();refresh();});
        pressure.add(new JLabel("Regulator limit (kPa)"));pressure.add(setting);controls.add(pressure);
        JCheckBox valve=new JCheckBox("Municipal inlet open",water.supply);
        valve.setOpaque(false);valve.setEnabled(water.active(Water.Part.MAIN));
        valve.addActionListener(e->{water.supply=valve.isSelected();refresh();});
        controls.add(valve);
        for(int i=0;i<3;i++){
            Water.Part part=Water.Part.values()[i+2];
            JCheckBox check=new JCheckBox(part.title,water.active(part));check.setOpaque(false);
            check.setEnabled(water.cells.containsKey(part));treatment[i]=check;
            check.addActionListener(e->{
                switch(part){
                    case FILTER->water.filter=check.isSelected();
                    case RO->water.ro=check.isSelected();
                    case STILL->water.still=check.isSelected();
                    default->throw new IllegalStateException();
                }
                refresh();
            });
            controls.add(check);
        }
        recovery.setStringPainted(true);recovery.setForeground(new Color(App.GREEN));controls.add(recovery);
        for(int i=0;i<totals.length;i++){totals[i]=label("",dark,mint);controls.add(totals[i]);}
        body.add(controls);add(body);
        JPanel bottom=new JPanel(new GridLayout(3,1,0,6));bottom.setOpaque(false);
        bottom.add(new JLabel("Select a device, then click a tile to install or relocate it. Toggle installed treatment stages above."));
        JPanel devices=new JPanel(new GridLayout(1,5,6,0));devices.setOpaque(false);
        for(var p:Water.Part.values()){
            JButton b=new JButton((water.cells.containsKey(p)?"✓ ":"+ ")+p.title);b.setMargin(new Insets(4,1,4,1));
            b.addActionListener(e->{placing=p;SwingUtilities.getWindowAncestor(this).dispose();});devices.add(b);
        }
        bottom.add(devices);
        JPanel key=new JPanel(new GridLayout(1,4,6,0));key.setOpaque(false);
        for(int i=0;i<4;i++){
            JLabel l=label(Water.PIPES[i],dark,Color.WHITE);l.setHorizontalAlignment(SwingConstants.CENTER);
            l.setBorder(BorderFactory.createMatteBorder(0,0,5,0,new Color(Water.COLORS[i])));key.add(l);
        }
        bottom.add(key);add(bottom,BorderLayout.SOUTH);refresh();
    }
    void refresh(){
        Power.Region region=room.site.region;
        Water.Quality raw=Water.source(region),out=water.output(region);
        tariff.setText(fmt("%s   •   $%.2f per 1,000 L   •   Change site region in Power [E]   •   %s",region.name,
            Water.tariff(region),room.site.active.sandbox()?"Sandbox estimate":"Billed on intake"));
        for(int j=0;j<2;j++){
            Water.Quality q=j==0?raw:out;
            String[] data={fmt("%.1f °C",q.temp()),q.pressure()+" kPa",fmt("%.2f L/min",q.flow()),
                fmt("%.2f mg/L",q.hardness()),fmt("%.2f mg/L",q.minerals()),fmt("%.2f",q.ph()),
                fmt("%.2f µS/cm",q.conductivity()),fmt("%.6f%%",q.purity()),fmt("%.4f mg/L",q.impurity()),
                fmt("%.2f mg/L",q.gases()),j==0?"—":fmt("%.3f%%",100*(1-q.impurity()/raw.impurity()))};
            for(int i=0;i<data.length;i++)values[i][j].setText(data[i]);
        }
        recovery.setValue((int)Math.round(1000*out.recovery()));recovery.setString(fmt("Water recovery   %.2f%%",100*out.recovery()));
        double flow=0;
        if(room.site.active.speed>0&&room.power.online)for(Lab l:room.lines)if(l.running)flow+=.15*l.automation.rate(l);
        String[] info={fmt("Municipal intake     %.3f L",water.intake),fmt("Delivered     %.3f L",water.delivered),
            fmt("Treatment loss     %.3f L",water.intake-water.delivered),fmt("Live process flow     %.2f L/min",flow),
            fmt("Treatment load per running line     %d W",water.treatmentWatts()),
            fmt("Filtration speed factor     %d%%",water.speed(region)),fmt("Room water cost     $%.5f",water.cost)};
        for(int i=0;i<info.length;i++)totals[i].setText(info[i]);
    }
    static void open(App app){
        WaterPanel panel=new WaterPanel(app.factory.room());
        JDialog dialog=new JDialog(SwingUtilities.getWindowAncestor(app),"ChemStrap   /   Water",Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setContentPane(panel);dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        dialog.getRootPane().registerKeyboardAction(e->dialog.dispose(),KeyStroke.getKeyStroke("ESCAPE"),WHEN_IN_FOCUSED_WINDOW);
        Rectangle screen=GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        dialog.setSize(Math.min(1080,screen.width),Math.min(660,screen.height));dialog.setLocationRelativeTo(app);
        Timer timer=new Timer(350,e->panel.refresh());timer.start();
        try{dialog.setVisible(true);}finally{timer.stop();}
        if(panel.placing!=null){app.cancel();app.tool=15;app.plumbing=panel.placing;app.message="Place "+panel.placing.title+" on a free tile. Right click cancels.";}
    }
}
