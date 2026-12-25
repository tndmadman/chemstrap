package com.tndmadman.chemstrap;

import java.awt.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import static com.tndmadman.chemstrap.PowerPanel.fmt;

final class InventoryPanel extends JPanel {
    record Entry(Factory.Room room,int cell,Stock.Bin bin){
        public String toString(){
            return "F"+room.floor+" R"+room.number+"   •   "+cell+"    "+bin.kind.label+"    "+fmt("%.1f%%",100*bin.fraction())+
                (bin.leaking?"    LEAK":bin.spill>0?"    SPILL":"");
        }
    }
    final Factory site;
    final JList<Entry> list=new JList<>();
    final JLabel summary=new JLabel(),note=new JLabel("Stored water supplies new batches automatically.");
    final JLabel title=new JLabel(),formula=new JLabel(),status=new JLabel();
    final JProgressBar level=new JProgressBar(0,1000);
    final JButton change=new JButton(),fill=new JButton(),repair=new JButton("Seal leak"),clean=new JButton("Clean spill");
    final JButton store=new JButton("Store batch"),take=new JButton("Retrieve batch");
    Stock.Kind placing;
    final JPanel view=new JPanel(){
        protected void paintComponent(Graphics gr){
            super.paintComponent(gr);Entry e=list.getSelectedValue();if(e==null)return;
            Graphics2D g=(Graphics2D)gr.create();g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
            double z=Math.min(getWidth(),getHeight())/95.;
            g.translate(getWidth()/2.,getHeight()/2.);g.scale(z,z);container(g,e.bin);g.dispose();
        }
    };
    InventoryPanel(Factory f,int cell){
        super(new BorderLayout(12,12));site=f;
        setBorder(new EmptyBorder(15,15,15,15));setBackground(new Color(App.BG));
        JPanel header=new JPanel(new GridLayout(0,1,0,5));header.setOpaque(false);
        JLabel h=new JLabel("SHARED INVENTORY     /     "+site.room());h.setFont(new Font("SansSerif",Font.BOLD,18));
        h.setForeground(new Color(App.LABEL));header.add(h);header.add(summary);
        JCheckBox auto=new JCheckBox("Automatically store finished batches in this room (PLC lines follow their own rules)",site.room().stock.auto);
        auto.setOpaque(false);auto.addActionListener(e->site.room().stock.auto=auto.isSelected());header.add(auto);
        add(header,BorderLayout.NORTH);
        DefaultListModel<Entry> model=new DefaultListModel<>();int selected=0;
        for(var r:f.rooms)for(var item:r.stock.bins.entrySet()){
            if(r==site.room()&&item.getKey()==cell)selected=model.size();
            model.addElement(new Entry(r,item.getKey(),item.getValue()));
        }
        list.setModel(model);list.setFixedCellHeight(33);list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setSelectionBackground(new Color(0xc2e9d1));list.addListSelectionListener(e->refresh());
        if(!model.isEmpty()){list.setSelectedIndex(selected);list.ensureIndexIsVisible(selected);}
        JPanel center=new JPanel(new GridLayout(1,2,12,0));center.setOpaque(false);
        center.add(new JScrollPane(list));
        JPanel label=new JPanel(new BorderLayout(6,6));label.setBackground(Color.WHITE);label.setBorder(new EmptyBorder(10,12,10,12));
        JPanel names=new JPanel(new GridLayout(0,1,0,5));names.setOpaque(false);
        title.setFont(new Font("SansSerif",Font.BOLD,17));names.add(title);names.add(formula);label.add(names,BorderLayout.NORTH);
        view.setBackground(new Color(0xeff2f3));label.add(view);
        JPanel details=new JPanel(new GridLayout(4,1,0,4));details.setOpaque(false);level.setStringPainted(true);
        details.add(level);details.add(status);
        JPanel manage=new JPanel(new GridLayout(1,2,5,0));manage.add(change);manage.add(fill);details.add(manage);
        JPanel spills=new JPanel(new GridLayout(1,2,5,0));spills.add(repair);spills.add(clean);details.add(spills);
        label.add(details,BorderLayout.SOUTH);center.add(label);add(center);
        JPanel footer=new JPanel(new GridLayout(0,1,0,6));footer.setOpaque(false);footer.add(note);
        JPanel actions=new JPanel(new GridLayout(1,4,6,0));actions.add(store);actions.add(take);
        JComboBox<Stock.Kind> kinds=new JComboBox<>(Stock.Kind.values());
        kinds.setRenderer(new DefaultListCellRenderer(){
            public Component getListCellRendererComponent(JList<?> l,Object obj,int i,boolean sel,boolean focus){
                return super.getListCellRendererComponent(l,obj instanceof Stock.Kind k?k.label:"",i,sel,focus);
            }
        });
        actions.add(kinds);JButton place=new JButton("Place container");actions.add(place);footer.add(actions);add(footer,BorderLayout.SOUTH);
        place.addActionListener(e->{placing=(Stock.Kind)kinds.getSelectedItem();SwingUtilities.getWindowAncestor(this).dispose();});
        store.addActionListener(e->{note.setText(site.research.store()?"Stored 2 L in shared inventory.":"Need 2 L clear liquid and free space.");refresh();});
        take.addActionListener(e->{note.setText(site.research.retrieve()?"Moved 2 L to the active receiver.":"Need an idle receiver and 2 L in stock.");refresh();});
        change.addActionListener(e->{
            Entry row=list.getSelectedValue();Stock.Bin b=row.bin;
            if(b.gas())note.setText(b.gasTransfer(row.room.gas,false)?"Gas returned to cylinder.":"Need matching cylinder space in this room.");
            else if(b.amount==0&&b.usable())b.content=b.content==Stock.Content.DYE?Stock.Content.WATER:Stock.Content.DYE;
            refresh();
        });
        fill.addActionListener(e->{
            Entry row=list.getSelectedValue();Stock.Bin b=row.bin;
            if(b.gas())note.setText(b.gasTransfer(row.room.gas,true)?"Gas stored.":"Need a loaded matching cylinder in this room.");
            else if(b.content==Stock.Content.WATER&&b.usable()&&row.room.water.supply){
                int ml=b.move(2000);row.room.water.drawWater(site,ml/1000.);
                note.setText("Added "+ml+" mL of process water.");
            }
            refresh();
        });
        repair.addActionListener(e->{list.getSelectedValue().bin.leaking=false;refresh();});
        clean.addActionListener(e->{
            Entry row=list.getSelectedValue();Stock.Bin b=row.bin;
            if(!b.leaking&&b.spill>0){row.room.stock.cleaned+=b.spill;b.spill=0;}
            refresh();
        });
        refresh();
    }
    void refresh(){
        var r=site.research;list.repaint();view.repaint();
        summary.setText(fmt("%d available 2 L batches    •    %d free batch slots    •    %.3f L process water    •    %d built-in slots used",
            r.availableBatches(),r.freeBatches(),Stock.volume(site,Stock.Content.WATER,false)/1000.,r.stored));
        Entry row=list.getSelectedValue();
        if(row==null){
            title.setText("Place your first container below");formula.setText("Built-in storage is available now.");
            for(var b:new JButton[]{change,fill,repair,clean})b.setEnabled(false);
            change.setText("Contents");fill.setText("Fill");return;
        }
        Stock.Bin b=row.bin;
        title.setText(b.content.label+"    /    "+b.content.formula);
        formula.setText(b.kind.label+"    •    "+(b.gas()?"GHS04   Gas under pressure":b.content==Stock.Content.DYE?"3 g/L   •   Training mixture":"Process water"));
        level.setValue((int)Math.round(1000*b.fraction()));level.setString(b.reading());level.setForeground(new Color(b.content.band));
        status.setText(b.leaking?"LEAK   •   Seal before cleanup":b.spill>0?"Spill   "+b.spill+" mL":b.kind==Stock.Kind.COLD?
            (row.room.power.online?"Refrigeration available":"Refrigeration offline"):"Sealed");
        change.setText(b.gas()?"Return to cylinder":b.content==Stock.Content.DYE?"Assign water":"Assign dye solution");
        change.setEnabled(b.usable()&&(b.gas()?b.amount>0:b.amount==0));
        fill.setText(b.gas()?"Store cylinder gas":b.content==Stock.Content.DYE?"Auto-filled from batches":"Add up to 2 L");
        fill.setEnabled(b.usable()&&b.amount<b.kind.capacity&&(b.gas()||b.content==Stock.Content.WATER&&row.room.water.supply));
        repair.setEnabled(b.leaking);clean.setEnabled(b.spill>0&&!b.leaking);
    }
    static void container(Graphics2D g,Stock.Bin b){
        boolean bottle=b.kind==Stock.Kind.BOTTLE||b.kind==Stock.Kind.GLASS;
        int w=bottle?40:b.gas()?44:64;
        int arc=b.kind==Stock.Kind.IBC||b.kind==Stock.Kind.COLD?6:22;
        if(b.spill>0){g.setColor(new Color(30,138,206,140));g.fillOval(-46,12,90,28);g.fillOval(-37,28,23,12);}
        g.setPaint(new GradientPaint(-w/2,0,new Color(0x707f89),0,0,new Color(0xf5f9fa),true));
        g.fillRoundRect(-w/2,-29,w,60,arc,arc);
        g.setColor(new Color(0x354653));g.setStroke(new BasicStroke(1));g.drawRoundRect(-w/2,-29,w,60,arc,arc);
        if(bottle||b.gas()){g.fillRect(-9,-36,18,9);g.fillRoundRect(-11,-38,22,5,2,2);}
        if(b.kind==Stock.Kind.DRUM||b.kind==Stock.Kind.IBC)for(int y:new int[]{-24,22})g.fillRect(-w/2,y,w,3);
        if(b.kind==Stock.Kind.COLD){g.setColor(new Color(0x357ea8));for(int x=-24;x<26;x+=6)g.fillRect(x,22,3,5);}
        g.setColor(new Color(b.content.band));g.fillRect(-w/2+2,-19,w-4,6);
        g.setColor(new Color(0x202e38));g.fillRect(w/2-10,-10,7,31);
        int height=(int)Math.ceil(29*b.fraction());
        g.setColor(new Color(b.content==Stock.Content.WATER?0xc4ebf6:b.content.band));g.fillRect(w/2-9,20-height,5,height);
        g.setColor(Color.WHITE);g.fillRect(-w/2+3,-9,w-15,27);
        g.setColor(Color.BLACK);g.setFont(new Font("SansSerif",Font.BOLD,7));
        String text=b.gas()?b.content.formula:b.content==Stock.Content.WATER?"H₂O":"DYE";
        g.drawString(text,-4-g.getFontMetrics().stringWidth(text)/2,0);
        if(b.gas()){
            g.setColor(Color.RED);g.setStroke(new BasicStroke(1.3f));g.drawPolygon(new int[]{-4,4,-4,-12},new int[]{1,9,17,9},4);
            g.rotate(-.35,-4,9);g.setColor(Color.BLACK);g.fillRoundRect(-9,7,9,4,3,3);g.fillRect(0,8,2,2);g.rotate(.35,-4,9);
        }else{
            g.setFont(new Font("SansSerif",Font.PLAIN,6));g.drawString(b.content==Stock.Content.WATER?"AQUA":"3 g/L",-12,11);
        }
        if(!b.usable()){g.setColor(Color.RED);g.fillOval(-w/2,-28,10,10);}
    }
    static void draw(App a,Factory.Room room){
        for(var e:room.stock.bins.entrySet()){
            Graphics2D g=(Graphics2D)a.g.create();g.translate(Hardware.x(e.getKey()),Hardware.y(e.getKey()));
            container(g,e.getValue());g.dispose();
        }
    }
    static void open(App a,int cell){
        InventoryPanel p=new InventoryPanel(a.factory,cell);
        JDialog d=new JDialog(SwingUtilities.getWindowAncestor(a),"ChemStrap   /   Inventory",Dialog.ModalityType.APPLICATION_MODAL);
        d.setContentPane(p);d.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        d.getRootPane().registerKeyboardAction(e->d.dispose(),KeyStroke.getKeyStroke("ESCAPE"),WHEN_IN_FOCUSED_WINDOW);
        Rectangle screen=GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        d.setSize(Math.min(1080,screen.width),Math.min(680,screen.height));d.setLocationRelativeTo(a);
        Timer timer=new Timer(200,e->p.refresh());timer.start();
        try{d.setVisible(true);}finally{timer.stop();}
        if(p.placing!=null){a.cancel();a.tool=18;a.vessel=p.placing;a.message="Place "+p.placing.label+" on an empty tile.";}
    }
}
