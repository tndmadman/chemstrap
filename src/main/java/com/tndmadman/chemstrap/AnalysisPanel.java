package com.tndmadman.chemstrap;

import java.awt.*;
import java.awt.event.*;
import javax.swing.*;
import static com.tndmadman.chemstrap.PowerPanel.fmt;

final class AnalysisPanel extends JPanel {
    static final Color BG=new Color(0x21272b),PLOT=new Color(0x14191c),LIGHT=new Color(0xeceff1),
        MUTED=new Color(0xb4c4cc),WARN=new Color(0xffdb56),RED=new Color(0xff6969);
    final Factory.Room room;
    final JList<Integer> list=new JList<>();
    final JComboBox<Analysis.Source> sample=new JComboBox<>(Analysis.Source.values());
    final JComboBox<Analysis.Tracer> guess=new JComboBox<>(Analysis.Tracer.values());
    final JCheckBox prep=new JCheckBox();
    final JButton scan=new JButton("Run scan"),calibrate=new JButton("Calibrate"),match=new JButton("Check identity");
    final JLabel heading=label(""),reading=label(""),stats=label(""),trace=label(""),note=label(""),reference=label("");
    final Plot plot=new Plot();
    Analysis.Kind placing;
    Analysis.Unit u;
    double cursor=Double.NaN;
    static JLabel label(String text){JLabel l=new JLabel(text);l.setForeground(LIGHT);return l;}
    static JPanel row(Component... controls){
        JPanel p=new JPanel(new GridLayout(1,controls.length,8,0));p.setOpaque(false);
        for(Component c:controls)p.add(c);return p;
    }
    static void draw(App a,Factory.Room r){
        for(var e:r.analysis.units.entrySet()){
            var m=e.getValue();Graphics2D g=(Graphics2D)a.g.create();
            g.translate(Hardware.x(e.getKey()),Hardware.y(e.getKey()));
            g.setPaint(new GradientPaint(-33,0,new Color(0x9daab0),0,0,Color.WHITE,true));
            g.fillRoundRect(-34,-33,68,66,9,9);g.setColor(BG);g.drawRoundRect(-34,-33,68,66,9,9);
            g.fillRoundRect(-28,-27,56,19,4,4);g.setFont(new Font("SansSerif",Font.BOLD,13));
            g.setColor(m.over()?RED:LIGHT);g.drawString(m.kind==Analysis.Kind.PH?"pH":m.kind.name(),-23,-13);
            g.setColor(m.busy()?new Color(0x278ced):m.over()?RED:Color.WHITE);g.fillOval(14,-22,8,8);
            g.setColor(BG);g.setStroke(new BasicStroke(2));
            switch(m.kind){
                case PH->{g.drawOval(-19,-2,28,28);g.fillRoundRect(0,0,22,5,3,3);g.fillRect(-5,0,5,16);}
                case SCALE->{g.fillOval(-16,-4,32,32);g.setColor(LIGHT);g.fillOval(-13,-1,26,26);}
                case VIS->{g.fillRect(-20,-2,40,26);for(int x=0;x<32;x++){g.setColor(spectrum(400+x*9));g.drawLine(x-16,6,x-16,15);}}
                case GC->{for(int i=0;i<3;i++)g.drawOval(-16+i*4,-2+i*4,32-i*8,29-i*8);}
                case LC->{for(int i=-18;i<=18;i+=12)g.fillRoundRect(i-3,0,7,24,4,4);}
                case MS->{for(int i=-20;i<=20;i+=5)g.drawLine(i,24,i,1+Math.abs(i*7)%21);}
            }
            g.dispose();
        }
    }
    static Color spectrum(double nm){
        double red=nm<440?(440-nm)/60:nm<510?0:nm<580?(nm-510)/70:1;
        double green=nm<440?0:nm<490?(nm-440)/50:nm<580?1:nm<645?(645-nm)/65:0;
        double blue=nm<490?1:nm<510?(510-nm)/20:0;
        double v=nm<420?.4+.6*(nm-380)/40:nm>700?1-.6*(nm-700)/50:1;
        return new Color((float)(v*red),(float)(v*green),(float)(v*blue));
    }
    final class Plot extends JPanel {
        Plot(){
            setBackground(PLOT);
            addMouseListener(new MouseAdapter(){public void mousePressed(MouseEvent e){
                if(u==null||!u.kind.trace()||!u.measured())return;
                cursor=u.kind.low+Math.max(0,Math.min(1,(e.getX()-36.)/span()))*(u.kind.high-u.kind.low);
                note.setText(fmt("Cursor   %.2f %s    /    %.3f mg/L equivalent    /    Match a reference below",cursor,u.kind.axis,response(cursor)));repaint();
            }});
        }
        int span(){return Math.max(1,getWidth()-72);}
        int x(double value){return 36+(int)Math.round(span()*(value-u.kind.low)/(u.kind.high-u.kind.low));}
        double peak(double value,double center){
            double width=(u.kind.high-u.kind.low)*switch(u.kind){case VIS->.032;case MS->.002;default->.011;};
            double d=(value-center)/width;return Math.exp(-.5*d*d);
        }
        double response(double v){
            return (u.detected()?u.mean*peak(v,u.position()):0)+(u.contaminated()?u.trace()*peak(v,u.marker()):0);
        }
        protected void paintComponent(Graphics gr){
            super.paintComponent(gr);if(u==null)return;
            Graphics2D g=(Graphics2D)gr.create();g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
            int base=getHeight()-34,h=Math.max(1,base-25);var k=u.kind;
            g.setColor(new Color(0x344044));
            for(int i=0;i<=4;i++)g.drawLine(36,base-i*h/4,36+span(),base-i*h/4);
            for(int j=0;j<=4;j++){
                double val=k.low+(k.high-k.low)*j/4;int x=x(val);
                g.setColor(new Color(0x344044));g.drawLine(x,25,x,base);
                g.setColor(MUTED);g.drawString(fmt("%.1f",val),x-13,base+24);
            }
            g.setColor(LIGHT);g.drawString(k.axis,8,16);
            if(k==Analysis.Kind.VIS)for(int i=0;i<=span();i++){
                g.setColor(spectrum(380+370.*i/span()));g.drawLine(36+i,base+2,36+i,base+8);
            }
            if(k.trace()){
                g.setColor(MUTED);g.setFont(g.getFont().deriveFont(10f));
                for(int j=0;j<=4;j++)g.drawString(fmt("%.2f",2.5*j/4),5,base-j*h/4+4);
                g.setFont(getFont());g.drawString("mg/L",getWidth()-34,16);
                for(var t:Analysis.Tracer.values()){
                    int p=x(t.peak(k));g.setColor(MUTED);g.drawString(t.label,p-14,16);g.drawLine(p,19,p,28);
                }
                g.drawString("Trace",x(u.marker())-15,16);
            }
            if(u.measured()&&k.trace()){
                int prev=base;g.setStroke(new BasicStroke(2));
                for(int i=0;i<=span();i++){
                    double v=k.low+(k.high-k.low)*i/span();
                    double y=response(v);
                    int py=base-(int)(h*Math.min(1,y/2.5));
                    g.setColor(u.over()?RED:LIGHT);g.drawLine(35+i,prev,36+i,py);prev=py;
                }
                if(Double.isFinite(cursor)){g.setColor(WARN);g.drawLine(x(cursor),24,x(cursor),base);}
            }else if(u.measured()){
                int p=Math.min(x(k.high),Math.max(36,x(u.mean)));
                g.setColor(u.over()?RED:LIGHT);g.fillRoundRect(36,base-h/2-6,p-36,12,8,8);
                g.setColor(WARN);g.fillRect(p-2,base-h/2-17,4,34);
            }
            g.dispose();
        }
    }
    AnalysisPanel(Factory f,int cell){
        super(new BorderLayout(14,12));room=f.room();setBackground(BG);
        setBorder(BorderFactory.createEmptyBorder(16,16,16,16));
        heading.setFont(new Font("SansSerif",Font.BOLD,18));add(heading,BorderLayout.NORTH);
        list.setListData(room.analysis.units.keySet().toArray(Integer[]::new));
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);list.setFixedCellHeight(39);
        list.setBackground(PLOT);list.setForeground(LIGHT);list.setSelectionBackground(new Color(App.GREEN));list.setSelectionForeground(PLOT);
        list.setCellRenderer(new DefaultListCellRenderer(){
            public Component getListCellRendererComponent(JList<?> l,Object v,int i,boolean selected,boolean focus){
                return super.getListCellRendererComponent(l,"  "+v+"   "+room.analysis.units.get(v).kind,i,selected,focus);
            }
        });
        JScrollPane rail=new JScrollPane(list);rail.setPreferredSize(new Dimension(242,0));add(rail,BorderLayout.WEST);
        JPanel main=new JPanel(new BorderLayout(0,8));main.setOpaque(false);add(main);
        prep.setOpaque(false);prep.setForeground(LIGHT);stats.setForeground(WARN);
        JPanel top=new JPanel(new GridLayout(3,1,0,5));top.setOpaque(false);
        top.add(row(sample,prep,calibrate,scan));top.add(reading);top.add(stats);
        reading.setFont(new Font("SansSerif",Font.BOLD,16));main.add(top,BorderLayout.NORTH);main.add(plot);
        JPanel lower=new JPanel(new GridLayout(5,1,0,5));lower.setOpaque(false);
        lower.add(trace);lower.add(reference);lower.add(row(guess,match));lower.add(note);
        lower.add(label("Training data    •    Virtual 10 mL sample    •    Five readings per scan    •    Fictional tracer library"));
        main.add(lower,BorderLayout.SOUTH);
        JComboBox<Analysis.Kind> types=new JComboBox<>(Analysis.Kind.values());
        JButton place=new JButton("Place on grid");place.setBackground(new Color(App.GREEN));
        add(row(label("Install analytical instrument"),types,place),BorderLayout.SOUTH);
        place.addActionListener(e->{placing=(Analysis.Kind)types.getSelectedItem();SwingUtilities.getWindowAncestor(this).dispose();});
        list.addListSelectionListener(e->{
            if(list.isSelectionEmpty())return;
            u=room.analysis.units.get(list.getSelectedValue());cursor=Double.NaN;
            sample.setSelectedItem(u.source);prep.setSelected(u.prepared);
            note.setText(u.solved?"Identified "+u.tracer:u.busy()||u.measured()?"Scan started":"Choose a sample and run a scan.");refresh();
        });
        calibrate.addActionListener(e->{u.calibrate();cursor=Double.NaN;note.setText("Reference checked. Run a new scan.");refresh();});
        scan.addActionListener(e->{
            String error=u.start(room,(Analysis.Source)sample.getSelectedItem(),prep.isSelected());
            if(error.isEmpty())cursor=Double.NaN;
            note.setText(error.isEmpty()?"Scan started. Results appear when the cycle finishes.":error);refresh();
        });
        match.addActionListener(e->{note.setText(u.identify(f,(Analysis.Tracer)guess.getSelectedItem(),cursor));refresh();});
        if(room.analysis.units.isEmpty()){
            heading.setText("ANALYTICAL INSTRUMENTS");main.removeAll();main.add(label("Select an instrument below, then click an empty tile in the room."));
        }else list.setSelectedValue(room.analysis.units.containsKey(cell)?cell:room.analysis.units.firstKey(),true);
    }
    void refresh(){
        if(u==null)return;
        var k=u.kind;
        heading.setText("ANALYSIS    /    "+k+"    /    "+(u.calibrated?"Calibrated":"Uncalibrated")+"    /    "+room);
        prep.setText(switch(k){case PH->"Rinse probe";case SCALE->"Tare vessel";default->"Dilute 2×";});
        for(JComponent c:new JComponent[]{sample,prep,scan,calibrate})c.setEnabled(!u.busy());
        boolean quiz=u.detected()&&!u.over()&&!u.solved&&u.source==Analysis.Source.UNKNOWN;
        match.setEnabled(quiz);guess.setEnabled(quiz);
        reading.setForeground(u.over()?RED:LIGHT);
        String units=k.trace()?"mg/L":k.axis;
        String result=k.trace()&&!u.detected()?"Below detection limit":fmt("%.3f %s",u.mean,units);
        reading.setText(u.busy()?(!room.power.online?"Power offline":room.site.active.speed==0?"Paused":fmt("Scanning   %.1f s remaining    /    %d W",u.remaining/20.,u.watts())):
            u.measured()?u.source+"    /    "+(u.over()?"OUT OF RANGE":result)+(k.trace()&&u.prepared?"    /    diluted 2×":""):"Ready for a sample");
        stats.setText(u.measured()?fmt("Uncertainty   ±%.4f %s     •     Repeatability SD   %.4f     •     Bias estimate   %+.3f",u.uncertainty,units,u.sd,u.offset()+(u.prepared?0:k==Analysis.Kind.SCALE?3:k==Analysis.Kind.PH?.22:0)):"Calibration reduces systematic error. Preparation improves repeatability.");
        trace.setForeground(u.over()?RED:LIGHT);
        trace.setText(k.trace()?fmt("Detection limit   %.3f mg/L    /    Range to 2.5 mg/L    /    %s",k.lod,
            !u.measured()?"Trace pending":u.contaminated()?"Contaminant detected":"No detectable contaminant"):
            k==Analysis.Kind.PH?"pH scale   0–14    /    Rinse to avoid carryover":"Range   0–12 g    /    Tare to subtract the vessel");
        reference.setText(k.trace()?fmt("References  (%s)     Amber %.1f     Jade %.1f     Indigo %.1f     Trace %.1f",k.axis,
            Analysis.Tracer.AMBER.peak(k),Analysis.Tracer.JADE.peak(k),Analysis.Tracer.INDIGO.peak(k),u.marker()):
            "Use a spectrophotometer, chromatograph or mass spectrometer to identify an unknown.");
        if(u.measured()&&note.getText().startsWith("Scan started"))note.setText(u.over()?"Adjust sample preparation and rescan.":quiz?"Click the main peak and match its reference for 2 RP.":"Scan complete.");
        plot.repaint();
    }
    static void open(App a,int cell){
        AnalysisPanel p=new AnalysisPanel(a.factory,cell);
        JDialog d=new JDialog(SwingUtilities.getWindowAncestor(a),"ChemStrap   /   Analysis",Dialog.ModalityType.APPLICATION_MODAL);
        d.setContentPane(p);d.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        d.getRootPane().registerKeyboardAction(e->d.dispose(),KeyStroke.getKeyStroke("ESCAPE"),WHEN_IN_FOCUSED_WINDOW);
        Rectangle screen=GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        d.setSize(Math.min(1100,screen.width),Math.min(690,screen.height));d.setLocationRelativeTo(a);
        Timer timer=new Timer(150,e->p.refresh());timer.start();
        try{d.setVisible(true);}finally{timer.stop();}
        if(p.placing!=null){a.cancel();a.tool=21;a.analyzer=p.placing;a.message="Place "+p.placing+" on an empty tile.";}
    }
}
