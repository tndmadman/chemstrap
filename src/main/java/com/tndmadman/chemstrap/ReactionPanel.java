package com.tndmadman.chemstrap;

import java.awt.*;
import javax.swing.*;
import static com.tndmadman.chemstrap.PowerPanel.fmt;

final class ReactionPanel extends JPanel {
    static final Color INK=new Color(0x243841);
    final Factory site;
    final Factory.Room room;
    final JList<Integer> list=new JList<>();
    final JComboBox<Reactions.Recipe> recipe=new JComboBox<>(Reactions.Recipe.values());
    final JComboBox<Reactions.Modifier> modifier=new JComboBox<>(Reactions.Modifier.values());
    final JSlider a=new JSlider(1,30),b=new JSlider(1,90),speed=new JSlider(10,100);
    final JLabel equation=new JLabel(),amountA=new JLabel(),amountB=new JLabel(),mix=new JLabel(),limit=new JLabel(),
        output=new JLabel(),balance=new JLabel(),state=new JLabel("",SwingConstants.CENTER),heat=new JLabel("",SwingConstants.CENTER),power=new JLabel();
    final JCheckBox repeat=new JCheckBox("Auto-sell and repeat");
    final JButton run=new JButton(),sell=new JButton();
    final JProgressBar progress=new JProgressBar(0,1000);
    Reactions.Device placing;
    Reactions.Unit u;
    static Color status(Reactions.Phase p){
        return new Color(switch(p){
            case IDLE->0xd8e1e5;case RUNNING->0xffda42;case COMPLETE->0x46c878;
            case UNCONTROLLED->0xc52d37;case EQUILIBRIUM->0x7845ad;
        });
    }
    static Color thermal(Reactions.Unit u){return new Color(u.recipe.heat>0?0xff9b42:0x2575bd);}
    static void machine(Graphics2D g,Reactions.Unit m){
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setPaint(new GradientPaint(-34,0,new Color(0x81939a),0,0,new Color(0xf6f8fa),true));
        g.fillRoundRect(-34,-34,68,68,10,10);g.setColor(INK);g.drawRoundRect(-34,-34,68,68,10,10);
        for(int x:new int[]{-29,29})for(int y:new int[]{-29,29})g.fillOval(x-2,y-2,4,4);
        if(m.device.metered()){g.fillRect(-40,-5,80,10);g.setColor(new Color(0xb9ced5));g.fillRect(-40,-3,80,6);}
        g.setColor(thermal(m));g.fillOval(-26,-28,52,52);
        g.setColor(INK);g.fillOval(-23,-25,46,46);
        g.setColor(m.recipe==Reactions.Recipe.SYNTH?new Color(0x75c5ae):new Color(0xdcebee));g.fillOval(-21,-23,42,42);
        Shape old=g.getClip();g.clip(new java.awt.geom.Ellipse2D.Double(-21,-23,42,42));
        g.setColor(Color.WHITE);
        if(m.recipe==Reactions.Recipe.CHALK)g.fillRect(-22,19-(int)(m.percent()*.32),44,36);
        if(m.recipe==Reactions.Recipe.FIZZ&&m.running())
            for(int i=0;i<12;i++)g.drawOval((i*13)%34-18,17-(i*7+m.ticks/2)%40,3,3);
        g.setClip(old);
        g.setColor(INK);g.setStroke(new BasicStroke(2));
        Graphics2D blade=(Graphics2D)g.create();blade.translate(0,-2);blade.rotate(m.ticks*m.speed*.002);
        switch(m.device){
            case STIRRER->blade.fillRoundRect(-11,-3,22,6,6,6);
            case OVERHEAD->{g.fillRect(-3,-31,6,30);blade.fillRect(-15,-2,30,4);}
            case TANK,BATCH->{for(int i=0;i<(m.device==Reactions.Device.TANK?4:3);i++){
                blade.fillRoundRect(0,-3,17,6,3,3);blade.rotate(Math.PI*2/(m.device==Reactions.Device.TANK?4:3));}}
            case JACKET->{g.drawOval(-19,-21,38,38);blade.drawLine(-12,0,12,0);}
            case SONIC->{for(int i=5;i<=18;i+=6)g.drawOval(-i,-i-2,i*2,i*2);}
            case FLOW->g.drawArc(-14,-16,28,28,30,280);
            case INLINE->{for(int i=-12;i<14;i+=8)g.drawLine(i,-11,i+5,7);}
        }
        blade.dispose();g.setColor(status(m.phase));g.fillRoundRect(-21,25,42,6,5,5);
    }
    static void draw(App app,Factory.Room room){
        for(var e:room.reactions.units.entrySet()){
            Graphics2D g=(Graphics2D)app.g.create();g.translate(Hardware.x(e.getKey()),Hardware.y(e.getKey()));
            machine(g,e.getValue());g.dispose();
        }
    }
    final JPanel preview=new JPanel(){
        protected void paintComponent(Graphics gr){
            super.paintComponent(gr);if(u==null)return;
            Graphics2D g=(Graphics2D)gr.create();g.translate(getWidth()/2,getHeight()/2);
            double scale=Math.min(getWidth(),getHeight())/82.;g.scale(scale,scale);machine(g,u);g.dispose();
        }
    };
    static JPanel row(Component... items){
        JPanel panel=new JPanel(new GridLayout(1,items.length,8,0));panel.setOpaque(false);
        for(Component item:items)panel.add(item);return panel;
    }
    ReactionPanel(Factory f,int cell){
        super(new BorderLayout(12,12));site=f;room=f.room();
        setBorder(BorderFactory.createEmptyBorder(16,16,16,16));setBackground(new Color(App.BG));
        JLabel title=new JLabel("MIXING & REACTIONS    /    "+room);title.setFont(new Font("SansSerif",Font.BOLD,18));
        title.setForeground(new Color(App.LABEL));add(title,BorderLayout.NORTH);
        list.setListData(room.reactions.units.keySet().toArray(Integer[]::new));
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);list.setFixedCellHeight(32);
        list.setSelectionBackground(new Color(0xc2e9d1));
        list.setCellRenderer(new DefaultListCellRenderer(){
            public Component getListCellRendererComponent(JList<?> l,Object v,int i,boolean sel,boolean focus){
                return super.getListCellRendererComponent(l,"  "+v+"    "+room.reactions.units.get(v).device,i,sel,focus);
            }
        });
        JPanel left=new JPanel(new GridLayout(2,1,0,8));left.setOpaque(false);left.add(new JScrollPane(list));left.add(preview);
        preview.setBackground(new Color(0xdae3e6));left.setPreferredSize(new Dimension(270,0));add(left,BorderLayout.WEST);
        JPanel body=new JPanel(new GridLayout(0,1,0,5));body.setBackground(Color.WHITE);
        body.setBorder(BorderFactory.createEmptyBorder(12,14,12,14));add(body);
        body.add(row(recipe,modifier));equation.setFont(new Font("SansSerif",Font.BOLD,16));body.add(equation);
        body.add(row(amountA,a));body.add(row(amountB,b));body.add(row(mix,speed));body.add(limit);
        state.setOpaque(true);heat.setOpaque(true);body.add(row(state,heat));progress.setStringPainted(true);progress.setForeground(new Color(0x197348));body.add(progress);
        body.add(output);body.add(balance);body.add(power);body.add(row(run,sell,repeat));
        repeat.addActionListener(e->{if(u!=null)u.repeat=repeat.isSelected();});
        JLabel note=new JLabel("Training samples   •   Rates, modifiers and heat are game values. Mass excludes solvent.");
        note.setForeground(new Color(0x51636b));body.add(note);
        JComboBox<Reactions.Device> types=new JComboBox<>(Reactions.Device.values());
        JButton place=new JButton("Place on grid");place.setBackground(new Color(App.GREEN));
        add(row(new JLabel("Install equipment"),types,place),BorderLayout.SOUTH);
        place.addActionListener(e->{placing=(Reactions.Device)types.getSelectedItem();SwingUtilities.getWindowAncestor(this).dispose();});
        list.addListSelectionListener(e->{
            if(list.isSelectionEmpty())return;
            var next=room.reactions.units.get(list.getSelectedValue());u=null;
            recipe.setSelectedItem(next.recipe);modifier.setSelectedItem(next.modifier);
            a.setValue(next.a);b.setValue(next.b);speed.setValue(next.speed);u=next;refresh();
        });
        recipe.addActionListener(e->{
            if(u==null||!u.idle())return;
            u.recipe=(Reactions.Recipe)recipe.getSelectedItem();b.setValue(u.a*u.recipe.ratio);refresh();
        });
        modifier.addActionListener(e->{if(u!=null&&u.idle()){u.modifier=(Reactions.Modifier)modifier.getSelectedItem();refresh();}});
        a.addChangeListener(e->{if(u!=null&&u.idle()){u.a=a.getValue();refresh();}});
        b.addChangeListener(e->{if(u!=null&&u.idle()){u.b=b.getValue();refresh();}});
        speed.addChangeListener(e->{if(u!=null&&(u.idle()||u.running())){u.speed=speed.getValue();refresh();}});
        run.addActionListener(e->{u.start(site.active);refresh();});
        sell.addActionListener(e->{u.collect(site.active);refresh();});
        if(room.reactions.units.isEmpty()){
            body.removeAll();body.add(new JLabel("Choose a mixer or reactor below, then click an empty tile.",SwingConstants.CENTER));
        }else list.setSelectedValue(room.reactions.units.containsKey(cell)?cell:room.reactions.units.firstKey(),true);
    }
    void refresh(){
        if(u==null)return;
        var r=u.recipe;var lab=site.active;boolean free=lab.sandbox();
        for(JComponent c:new JComponent[]{recipe,modifier,a,b})c.setEnabled(u.idle());
        repeat.setEnabled(u.device.metered()&&(u.idle()||u.running()));repeat.setSelected(u.repeat);
        repeat.setText(u.device.metered()?"Auto-sell + repeat ("+u.cycles+")":"Flow devices only");
        speed.setEnabled(u.idle()||u.running());equation.setText(r.equation);
        amountA.setText(fmt("%s    %d mmol    /    %.2f left",r.a,u.a,u.remainingA()));
        amountB.setText(fmt("%s    %d mmol    /    %.2f left",r.b,u.b,u.remainingB()));
        mix.setText(fmt("%s   %d%%    /    %.2f× efficiency",u.device.metered()?"Flow mixing":"Mixing",u.speed,u.device.efficiency));
        int delta=u.a*r.ratio-u.b;
        limit.setText((delta==0?"Balanced charge":(delta>0?r.b:r.a)+" limits product")+"    •    Theoretical maximum "+fmt("%.2f mmol",u.limit())+
            (u.device.metered()&&!u.idle()?fmt("    •    %.0f%% fed",100*u.feed()):""));
        state.setBackground(status(u.phase));state.setForeground(u.phase==Reactions.Phase.UNCONTROLLED||u.phase==Reactions.Phase.EQUILIBRIUM?Color.WHITE:INK);
        state.setText(u.running()&&lab.speed==0?"PAUSED":u.running()&&!room.power.online?"POWER OFFLINE":u.phase.name());
        heat.setBackground(thermal(u));heat.setForeground(r.heat>0?INK:Color.WHITE);
        heat.setText(fmt("%s    /    %.1f °C",r.heat>0?"Exothermic":"Endothermic",u.temp));
        progress.setValue((int)(u.percent()*10));progress.setString(fmt("Target yield    %.2f%%",u.percent()));
        output.setText(switch(r){
            case CHALK->fmt("White CaCO₃ precipitate   %.2f mg     •     NaCl   %.2f mmol",u.main*r.product,2*u.main);
            case FIZZ->fmt("Citrate   %.2f mmol     •     CO₂ released   %.2f mmol     •     Water   %.2f mmol",u.main,3*u.main,3*u.main);
            case SYNTH->fmt("AB   %.3f mmol     •     Competing BA   %.3f mmol",u.main,u.side);
        });
        balance.setText(fmt("Input   %.2f mg    /    Products   %.2f mg    /    Unreacted   %.2f mg",u.input(),u.main*(r.product+r.other)+u.side*r.product,u.remainingA()*r.ma+u.remainingB()*r.mb));
        power.setText(fmt("%.1f s    •    %d W demand    •    %.3f Wh used    •    %s",u.ticks/20.,u.watts(),u.energy/72000.,free?"Sandbox":"$"+lab.cash));
        run.setEnabled(u.idle()&&(free||lab.cash>=u.cost()));run.setText(free?"Start sample":"Start sample   $"+u.cost());
        sell.setEnabled(!u.running()&&!u.idle());sell.setText(u.phase==Reactions.Phase.UNCONTROLLED?"Discard failed charge":free?"Collect":"Sell products   $"+u.payout());
        preview.repaint();
    }
    static void open(App a,int cell){
        ReactionPanel p=new ReactionPanel(a.factory,cell);
        JDialog d=new JDialog(SwingUtilities.getWindowAncestor(a),"ChemStrap   /   Reactions",Dialog.ModalityType.APPLICATION_MODAL);
        d.setContentPane(p);d.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        d.getRootPane().registerKeyboardAction(e->d.dispose(),KeyStroke.getKeyStroke("ESCAPE"),WHEN_IN_FOCUSED_WINDOW);
        Rectangle screen=GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        d.setSize(Math.min(1080,screen.width),Math.min(680,screen.height));d.setLocationRelativeTo(a);
        Timer timer=new Timer(100,e->p.refresh());timer.start();
        try{d.setVisible(true);}finally{timer.stop();}
        if(p.placing!=null){a.cancel();a.tool=20;a.mixer=p.placing;a.message="Place "+p.placing+" on an empty tile.";}
    }
}
