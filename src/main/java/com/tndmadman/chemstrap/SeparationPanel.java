package com.tndmadman.chemstrap;

import javax.swing.*;
import java.awt.*;
import static com.tndmadman.chemstrap.PowerPanel.fmt;

final class SeparationPanel extends JPanel {
    static final Color BLUE=new Color(0x186bb9),BROWN=new Color(0x865634),INK=new Color(0x253942);
    final Factory site;
    final Factory.Room room;
    final JList<Integer> list=new JList<>();
    final JLabel caption=new JLabel(),description=new JLabel(),state=new JLabel(),control=new JLabel(),pressureLabel=new JLabel();
    final JLabel performance=new JLabel(),product=new JLabel(),residue=new JLabel(),balance=new JLabel();
    final JSlider setting=new JSlider(),pressure=new JSlider(10,100);
    final JButton start=new JButton(),sell=new JButton(),recover=new JButton(),replace=new JButton(),store=new JButton("Store pure water");
    final JProgressBar progress=new JProgressBar(0,100);
    Separation.Kind placing;
    Separation.Unit u;
    static Color grade(Separation.Unit u){
        return switch(u.grade()){
            case "Successful" -> new Color(0x128047);
            case "Partial" -> new Color(0xc05500);
            default -> new Color(0xbc2536);
        };
    }
    static void icon(Graphics2D g,Separation.Unit u){
        g.setPaint(new GradientPaint(-32,0,new Color(0x86979f),0,0,new Color(0xf4f7f8),true));
        g.fillRoundRect(-34,-34,68,68,10,10);g.setColor(INK);g.drawRoundRect(-34,-34,68,68,10,10);
        for(int x:new int[]{-29,29})for(int y:new int[]{-29,29})g.fillOval(x-2,y-2,4,4);
        g.setStroke(new BasicStroke(3));
        switch(u.kind){
            case CENTRIFUGE -> {
                g.fillOval(-23,-26,46,46);g.setColor(Color.LIGHT_GRAY);
                Graphics2D rotor=(Graphics2D)g.create();rotor.rotate(u.elapsed*.17,0,-3);
                for(int i=0;i<6;i++){rotor.fillOval(-4,-22,8,9);rotor.rotate(Math.PI/3,0,-3);}rotor.dispose();
            }
            case MAGNET -> {
                g.setStroke(new BasicStroke(10));g.drawArc(-17,-14,34,30,180,180);
                g.setColor(Color.RED);g.drawLine(-17,-18,-17,0);g.setColor(BLUE);g.drawLine(17,-18,17,0);
            }
            case VACUUM,MEMBRANE -> {
                g.drawRoundRect(-20,-24,40,40,6,6);
                int spacing=u.kind==Separation.Kind.VACUUM?9:5;
                for(int x=-14;x<=14;x+=spacing)g.drawLine(x,-19,x,11);
                g.setColor(BROWN);g.fillRect(-19,14-u.clog/3,38,u.clog/3);
            }
            case FUNNEL -> {
                Polygon p=new Polygon(new int[]{-18,-18,0,18,18},new int[]{-22,-5,18,-5,-22},5);
                g.setColor(new Color(0xe2b649));g.fillPolygon(p);
                g.setColor(new Color(0xd4ebef));g.fillPolygon(new int[]{-18,0,18},new int[]{-5,18,-5},3);
                g.setColor(INK);g.drawPolygon(p);g.drawLine(-6,18,6,18);
            }
            case COLUMN,STILL -> {
                g.drawOval(-22,-6,23,23);g.drawRect(-14,-24,8,18);g.drawLine(-6,-20,17,-12);
                g.drawLine(17,-12,17,12);g.setColor(BLUE);g.drawLine(7,-12,7,4);
                if(u.kind==Separation.Kind.COLUMN)for(int y=-20;y<-5;y+=5)g.drawLine(-16,y,-4,y);
            }
            case CRYSTAL -> {
                g.setColor(new Color(0xbad4d6));g.fillOval(-23,-26,46,46);g.setColor(INK);g.drawOval(-23,-26,46,46);
                g.setColor(Color.WHITE);for(int i=-1;i<=1;i++)g.fillRect(i*12-4,i*i*10-11,9,9);
            }
        }
        g.setColor(BLUE);g.fillRect(-22,23,20,6);g.setColor(BROWN);g.fillRect(2,23,20,6);
        g.setColor(u.running?BLUE:!u.idle()?grade(u):u.clog>=100?Color.RED:Color.WHITE);g.fillOval(21,-32,11,11);
    }
    static void draw(App a,Factory.Room r){
        for(var e:r.separation.units.entrySet()){
            Graphics2D g=(Graphics2D)a.g.create();g.translate(Hardware.x(e.getKey()),Hardware.y(e.getKey()));
            icon(g,e.getValue());g.dispose();
        }
    }
    // Glass sample windows show material appearance separately from stream status.
    static Color sample(String material){
        return switch(material){
            case "Clay" -> new Color(0xa87653);
            case "Oil" -> new Color(0xe8bd49);
            case "Sand" -> new Color(0xd1b689);
            case "Iron" -> new Color(0x60686e);
            case "Chalk","Salt" -> Color.WHITE;
            case "Fine solids" -> new Color(0xbcc3c2);
            default -> new Color(0xe9f4f7);
        };
    }
    static void vial(Graphics2D g,int y,String first,int a,String second,int b){
        g.setStroke(new BasicStroke(1));g.setColor(INK);g.drawRoundRect(96,y-14,17,28,5,5);
        if(a+b==0)return;
        int height=(int)Math.round(23.*a/(a+b));
        g.setColor(sample(first));g.fillRect(97,y+13-height,16,height);
        g.setColor(sample(second));g.fillRect(97,y-10,16,23-height);
        g.setColor(new Color(255,255,255,160));g.fillRect(99,y-11,2,21);
    }
    final JPanel diagram=new JPanel(){
        protected void paintComponent(Graphics gr){
            super.paintComponent(gr);if(u==null)return;
            Graphics2D g=(Graphics2D)gr.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
            g.translate(62,getHeight()/2);icon(g,u);
            g.setStroke(new BasicStroke(4));
            for(int i:new int[]{-1,1}){
                g.setColor(i<0?BLUE:BROWN);g.drawLine(35,0,67,20*i);g.drawLine(67,20*i,91,20*i);
            }
            var s=u.split();var k=u.kind;
            vial(g,-20,k.target,s.target(),k.other,s.impurity());
            vial(g,20,k.target,k.grams-s.target(),k.other,1000-k.grams-s.impurity()-s.condensate());
            g.dispose();
        }
    };
    SeparationPanel(Factory f,int cell){
        super(new BorderLayout(12,12));site=f;room=f.room();
        setBorder(BorderFactory.createEmptyBorder(16,16,16,16));setBackground(new Color(App.BG));
        JLabel title=new JLabel("SEPARATION     /     "+room);title.setFont(new Font("SansSerif",Font.BOLD,18));
        title.setForeground(new Color(App.LABEL));add(title,BorderLayout.NORTH);
        list.setListData(room.separation.units.keySet().toArray(Integer[]::new));
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);list.setFixedCellHeight(38);
        list.setSelectionBackground(new Color(0xc2e9d1));
        list.setCellRenderer(new DefaultListCellRenderer(){
            public Component getListCellRendererComponent(JList<?> l,Object v,int i,boolean selected,boolean focus){
                var m=room.separation.units.get(v);
                return super.getListCellRendererComponent(l,"  "+v+"   "+m.kind,i,selected,focus);
            }
        });
        JScrollPane rail=new JScrollPane(list);rail.setPreferredSize(new Dimension(265,0));add(rail,BorderLayout.WEST);
        JPanel body=new JPanel(new BorderLayout(6,6));body.setBackground(Color.WHITE);
        body.setBorder(BorderFactory.createEmptyBorder(10,12,10,12));add(body);
        JPanel rows=new JPanel(new GridLayout(0,1,0,3));rows.setOpaque(false);
        caption.setFont(new Font("SansSerif",Font.BOLD,17));rows.add(caption);rows.add(description);
        rows.add(control);rows.add(setting);rows.add(pressureLabel);rows.add(pressure);rows.add(performance);
        progress.setStringPainted(true);progress.setForeground(new Color(App.GREEN));rows.add(progress);
        rows.add(state);body.add(rows);
        JPanel bottom=new JPanel(new GridLayout(0,1,0,6));bottom.setOpaque(false);
        diagram.setLayout(new GridLayout(2,1));diagram.setBorder(BorderFactory.createEmptyBorder(0,185,0,0));
        diagram.setBackground(new Color(0xeff4f6));product.setForeground(BLUE);residue.setForeground(BROWN);
        diagram.add(product);diagram.add(residue);bottom.add(diagram);
        JPanel actions=new JPanel(new GridLayout(2,3,6,5));actions.setOpaque(false);
        for(JComponent c:new JComponent[]{start,replace,balance,sell,recover,store})actions.add(c);
        bottom.add(actions);bottom.setPreferredSize(new Dimension(600,170));body.add(bottom,BorderLayout.SOUTH);
        JPanel foot=new JPanel(new BorderLayout(12,0));foot.setOpaque(false);
        JComboBox<Separation.Kind> kinds=new JComboBox<>(Separation.Kind.values());
        JButton place=new JButton("Place on grid");place.setBackground(new Color(App.GREEN));
        foot.add(new JLabel("Install equipment"),BorderLayout.WEST);foot.add(kinds);foot.add(place,BorderLayout.EAST);
        add(foot,BorderLayout.SOUTH);
        place.addActionListener(e->{placing=(Separation.Kind)kinds.getSelectedItem();SwingUtilities.getWindowAncestor(this).dispose();});
        list.addListSelectionListener(e->{
            if(list.isSelectionEmpty())return;
            var next=room.separation.units.get(list.getSelectedValue());u=null;
            setting.setMinimum(next.kind.min);setting.setMaximum(next.kind.max);setting.setValue(next.setting);
            pressure.setValue(next.pressure);u=next;refresh();
        });
        setting.addChangeListener(e->{if(u!=null&&u.idle()){u.setting=setting.getValue();refresh();}});
        pressure.addChangeListener(e->{if(u!=null&&u.idle()){u.pressure=pressure.getValue();refresh();}});
        start.addActionListener(e->{u.start(site.active);refresh();});
        replace.addActionListener(e->{u.replace(site.active);refresh();});
        sell.addActionListener(e->{u.collect(site,true,false);refresh();});
        recover.addActionListener(e->{u.collect(site,false,false);refresh();});
        store.addActionListener(e->{u.collect(site,true,true);refresh();});
        store.setToolTipText("Requires pure water and enough space in containers assigned to process water.");
        if(room.separation.units.isEmpty()){
            body.removeAll();body.add(new JLabel("Choose a separator below, then click an empty tile in the room.",SwingConstants.CENTER));
        }else list.setSelectedValue(room.separation.units.containsKey(cell)?cell:room.separation.units.firstKey(),true);
    }
    void refresh(){
        if(u==null)return;
        var k=u.kind;var s=u.split();Lab lab=site.active;boolean free=lab.sandbox();
        caption.setText(k+"   /   "+k.grams+" g "+k.target+" + "+(1000-k.grams)+" g "+k.other);
        description.setText(k.hint);control.setText(k.control+"    "+u.setting);
        setting.setEnabled(u.idle());pressure.setEnabled(u.idle()&&k.filter());
        pressureLabel.setText(k.filter()?fmt("Pressure   %d kPa     •     Resistance %.2f×     •     Flow %.2f×     •     Clogged %d%%",u.pressure,u.resistance(),u.flow(),u.clog):
            "No pressure control on this device");
        performance.setText(fmt("%.1f s per charge    •    %d W demand    •    %.3f Wh used    •    %s",u.duration()/20.,u.watts(),u.wattTicks/72000.,free?"Sandbox":"$"+lab.cash));
        progress.setValue(u.running?100*u.elapsed/u.duration():u.idle()?0:100);
        progress.setString(u.running?(lab.speed==0?"Paused":!room.power.online&&u.watts()>0?"Power offline":"Running   "+progress.getValue()+"%"):
            !u.idle()?"Collect both streams":u.clog>=100?"Replace filter":s.product()==0?"Increase heat to boil water":"Preview");
        state.setForeground(grade(u));state.setText(fmt((u.running||u.idle()?"Forecast   •   ":"")+"%s    /    %.2f%% purity    •    %.2f%% target recovery",u.grade(),s.purity(),u.recovery()));
        product.setText(fmt("Product   %d g   /   %d g %s + %d g %s",s.product(),s.target(),k.target,s.impurity(),k.other));
        residue.setText(fmt("Residue   %d g   /   %d g %s + %d g %s",s.residue(),k.grams-s.target(),k.target,1000-k.grams-s.impurity()-s.condensate(),k.other));
        balance.setText(s.condensate()>0?"Condensate "+s.condensate()+" g":"Total 1,000 g");
        start.setText(free?"Run sample":"Run sample   $20");start.setEnabled(u.idle()&&u.clog<100&&s.target()>0&&(free||lab.cash>=20));
        replace.setText(free?"Replace filter":"Replace filter   $5");replace.setEnabled(!u.running&&u.clog>0&&(free||lab.cash>=5));
        sell.setText(free?"Collect product":"Sell product   $"+u.value(true));sell.setEnabled(u.productPending);
        recover.setText(free?"Collect byproducts":"Sell byproducts   $"+u.value(false));recover.setEnabled(u.residuePending);
        store.setEnabled(u.productPending&&k.target.equals("Water")&&s.impurity()==0&&Stock.volume(site,Stock.Content.WATER,true)>=s.target());
        diagram.repaint();
    }
    static void open(App a,int cell){
        SeparationPanel p=new SeparationPanel(a.factory,cell);
        JDialog d=new JDialog(SwingUtilities.getWindowAncestor(a),"ChemStrap   /   Separation",Dialog.ModalityType.APPLICATION_MODAL);
        d.setContentPane(p);d.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        d.getRootPane().registerKeyboardAction(e->d.dispose(),KeyStroke.getKeyStroke("ESCAPE"),WHEN_IN_FOCUSED_WINDOW);
        Rectangle screen=GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        d.setSize(Math.min(1080,screen.width),Math.min(680,screen.height));d.setLocationRelativeTo(a);
        Timer timer=new Timer(200,e->p.refresh());timer.start();
        try{d.setVisible(true);}finally{timer.stop();}
        if(p.placing!=null){a.cancel();a.tool=19;a.separator=p.placing;a.message="Place "+p.placing+" on an empty tile.";}
    }
}
