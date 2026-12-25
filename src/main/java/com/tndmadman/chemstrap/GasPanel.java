package com.tndmadman.chemstrap;

import java.awt.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import static com.tndmadman.chemstrap.PowerPanel.fmt;
import static com.tndmadman.chemstrap.Gas.Part;

final class GasPanel extends JPanel {
    final Factory.Room room;
    final Gas gas;
    Part placing;
    final JLabel[] meters=new JLabel[6];
    final JLabel[][] table=new JLabel[3][4];
    final JLabel balance=new JLabel(),inventory=new JLabel(),hint=new JLabel();
    final JCheckBox feed=new JCheckBox("Feed");
    final JButton sample=new JButton("Add 2 L water"),fill=new JButton("Load cylinder");
    final JComboBox<String> contents=new JComboBox<>(new String[]{"Helium","Carbon dioxide"});
    static final int GENERAL=0xffcf32,AIR=0x2781e7,VAC=0x994ed2;
    static JLabel label(String text,int bg,int fg){
        JLabel l=new JLabel(text);l.setOpaque(true);l.setForeground(new Color(fg));l.setBackground(new Color(bg));
        l.setBorder(new EmptyBorder(4,8,4,8));return l;
    }
    GasPanel(Factory.Room r){
        super(new BorderLayout(12,10));room=r;gas=r.gas;
        setBackground(new Color(App.BG));setBorder(new EmptyBorder(14,16,14,16));
        JPanel header=new JPanel(new BorderLayout());header.setOpaque(false);
        JLabel title=new JLabel("GAS HANDLING    /    F"+r.floor+" R"+r.number+"    •    50 L chamber");
        title.setFont(new Font("SansSerif",Font.BOLD,18));title.setForeground(new Color(App.LABEL));
        header.add(title);header.add(hint,BorderLayout.SOUTH);
        JCheckBox real=new JCheckBox("Real gas estimate",gas.real);
        real.addActionListener(e->{gas.real=real.isSelected();refresh();});header.add(real,BorderLayout.EAST);add(header,BorderLayout.NORTH);
        JPanel center=new JPanel(new GridLayout(0,1,0,6));center.setOpaque(false);
        JPanel metrics=new JPanel(new GridLayout(1,6,5,0));
        for(int i=0;i<6;i++){meters[i]=label("",0x26343b,0x96f4c3);metrics.add(meters[i]);}
        center.add(metrics);
        JPanel headings=new JPanel(new GridLayout(1,5,1,0));
        for(String s:new String[]{"Mixture","Upper zone","Lower zone","Dissolved","Exhausted"})headings.add(label(s,0x394950,0xffffff));
        center.add(headings);
        for(int i=0;i<3;i++){
            JPanel row=new JPanel(new GridLayout(1,5,1,0));
            row.add(label(Gas.NAMES[i],0xffffff,App.INK));
            for(int j=0;j<4;j++){table[i][j]=label("",0xffffff,App.INK);row.add(table[i][j]);}
            center.add(row);
        }
        center.add(balance);center.add(inventory);
        JPanel controls=new JPanel(new GridLayout(1,5,6,0));
        JSpinner limit=new JSpinner(new SpinnerNumberModel(gas.limit,30,300,5));
        limit.setEnabled(gas.has(Part.REGULATOR));limit.addChangeListener(e->gas.limit=(Integer)limit.getValue());
        controls.add(new JLabel("Regulator (kPa)"));controls.add(limit);
        contents.setSelectedIndex(gas.species-1);controls.add(contents);
        contents.addActionListener(e->refresh());
        fill.addActionListener(e->{gas.exchange(contents.getSelectedIndex()+1);feed.setSelected(false);refresh();});controls.add(fill);
        sample.addActionListener(e->{gas.fillSample(room);refresh();});controls.add(sample);
        center.add(controls);add(center);
        JPanel bottom=new JPanel(new GridLayout(0,3,8,5));bottom.setOpaque(false);
        for(Part p:Part.values()){
            JPanel item=new JPanel(new BorderLayout());item.setOpaque(false);
            JButton place=new JButton((gas.has(p)?"Move ":"+ ")+p.label);
            place.addActionListener(e->{placing=p;SwingUtilities.getWindowAncestor(this).dispose();});item.add(place);
            if(p!=Part.CHAMBER&&p!=Part.REGULATOR&&p!=Part.METER){
                JCheckBox active=p==Part.CYLINDER?feed:new JCheckBox(p==Part.TANK?"Feed":"Run");active.setSelected(gas.runs(p));
                active.setEnabled(gas.has(p));active.addActionListener(e->{
                    if(active.isSelected())gas.on.add(p);else gas.on.remove(p);refresh();
                });item.add(active,BorderLayout.EAST);
            }
            bottom.add(item);
        }
        for(int i=0;i<3;i++){
            JLabel key=label(new String[]{"General gas","Compressed air","Vacuum"}[i],0x303b42,0xffffff);
            key.setBorder(BorderFactory.createMatteBorder(0,8,0,0,new Color(new int[]{GENERAL,AIR,VAC}[i])));
            key.setHorizontalAlignment(SwingConstants.CENTER);bottom.add(key);
        }
        add(bottom,BorderLayout.SOUTH);refresh();
    }
    void refresh(){
        boolean chamber=gas.has(Part.CHAMBER);
        hint.setText(!chamber?"Place a collection chamber first. Add a cylinder or a compressor and storage tank.":
            !room.power.online?"No power. Passive flow and mixing continue.":room.site.active.speed==0?"Paused":
            "Feed opens the source. Run powers a device. Zone percentages show composition by amount.");
        String[] metrics={fmt("%.2f kPa",gas.pressure()),fmt("Ideal %.2f",gas.ideal()),fmt("Z %.5f",gas.z()),
            fmt("%.2f °C",gas.temperature-273.15),fmt("%.3f g/L",gas.density()),
            gas.has(Part.METER)?fmt("%.3f mol/s",room.site.active.speed==0?0:gas.flow):"Fit flow meter"};
        for(int i=0;i<6;i++)meters[i].setText(chamber?metrics[i]:"—");
        for(int i=0;i<3;i++){
            for(int j=0;j<2;j++){
                double[] zone=j==0?gas.top:gas.bottom;
                table[i][j].setText(Gas.sum(zone)<1e-9?"—":fmt("%.2f%%",100*zone[i]/Gas.sum(zone)));
            }
            table[i][2].setText(gas.sample?fmt("%.3f mmol",1000*gas.water[i]):"No sample");
            table[i][3].setText(fmt("%.4f mol",gas.exhaust[i]));
        }
        balance.setText(fmt("Chamber %.4f mol    •    Scrubbed CO₂ %.4f mol    •    Returned %.3f mol    •    Total supplied %.4f mol    •    Accounted %.4f mol",
            gas.amount(),gas.scrubbed,gas.returned,gas.imported,gas.accounted()));
        inventory.setText(fmt("Cylinder %s %.3f mol    •    Tank %.2f kPa / %.1f °C    •    %d W    •    %s",
            Gas.NAMES[gas.species],gas.cylinder,gas.tankPressure(),gas.tankTemp-273.15,room.power.online?gas.watts():0,
            gas.has(Part.REGULATOR)?"Regulated":"Default inlet cap 300 kPa"));
        fill.setText(gas.cylinder>0?"Exchange cylinder":"Load cylinder");
        contents.setEnabled(gas.has(Part.CYLINDER));
        fill.setEnabled(contents.isEnabled()&&(gas.cylinder==0||contents.getSelectedIndex()+1!=gas.species));
        sample.setEnabled(chamber&&room.water.supply&&!gas.sample);sample.setText(gas.sample?"2 L sample loaded":"Add 2 L water");
    }
    static void open(App app){
        GasPanel p=new GasPanel(app.factory.room());
        JDialog d=new JDialog(SwingUtilities.getWindowAncestor(app),"ChemStrap   /   Gas handling",Dialog.ModalityType.APPLICATION_MODAL);
        d.setContentPane(p);d.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        d.getRootPane().registerKeyboardAction(e->d.dispose(),KeyStroke.getKeyStroke("ESCAPE"),WHEN_IN_FOCUSED_WINDOW);
        Rectangle screen=GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        d.setSize(Math.min(1050,screen.width),Math.min(655,screen.height));d.setLocationRelativeTo(app);
        Timer timer=new Timer(200,e->p.refresh());timer.start();
        try{d.setVisible(true);}finally{timer.stop();}
        if(p.placing!=null){app.cancel();app.gasDevice=p.placing;app.tool=17;app.message="Place "+p.placing.label+" on a free tile.";}
    }
}
