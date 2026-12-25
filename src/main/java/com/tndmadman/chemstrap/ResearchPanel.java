package com.tndmadman.chemstrap;

import java.awt.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

final class ResearchPanel extends JPanel {
    final Factory factory;
    final Research research;
    final Factory.Room room;
    final Lab line;
    final JLabel summary=new JLabel(),stock=new JLabel(),stats=new JLabel(),feedback=new JLabel(" ");
    final JButton assign=new JButton(),store=new JButton("Store 2 L"),take=new JButton("Retrieve 2 L");
    TechMap map;
    ResearchDesk desk;
    AutomationPanel controller;
    static int eventColor(String event){
        if(event.startsWith("Scientific breakthrough"))return Research.ALERT_GOLD;
        if(event.startsWith("Research complete"))return 0x62b5ff;
        if(event.startsWith("Warning"))return 0xffad35;
        if(event.startsWith("Fault"))return 0xff7373;
        return 0xeceff1;
    }
    final JTabbedPane tabs=new JTabbedPane();
    final JCheckBox climate;
    final JLabel banner=new JLabel("",SwingConstants.CENTER);
    final JList<String> history=new JList<>();
    int displayed=-1;
    JPanel researchWindow(){
        JPanel window=new JPanel(new BorderLayout());
        JPanel log=new JPanel(new BorderLayout(8,10));
        log.setBorder(new EmptyBorder(14,14,14,14));
        Color graphite=new Color(0x22272c);
        log.setBackground(graphite);
        JLabel title=new JLabel("Latest 100 incidents    /    Newest first");
        title.setForeground(Color.WHITE);log.add(title,BorderLayout.NORTH);
        history.setBackground(graphite);
        history.setCellRenderer(new DefaultListCellRenderer(){
            public Component getListCellRendererComponent(JList<?> list,Object value,int i,boolean selected,boolean focus){
                super.getListCellRendererComponent(list,value,i,selected,focus);
                setText(value.toString());
                setBackground(new Color(selected?0x41505c:i%2==0?0x30373e:0x272d33));
                setForeground(new Color(0xeceff1));
                setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0,7,0,0,new Color(eventColor(value.toString()))),new EmptyBorder(0,12,0,8)));
                return this;
            }
        });
        history.setFixedCellHeight(32);
        history.setFont(new Font("SansSerif",Font.PLAIN,15));
        JScrollPane scroll=new JScrollPane(history);
        scroll.getViewport().setBackground(graphite);scroll.setBorder(null);log.add(scroll);
        tabs.addTab("Incident log",log);
        banner.setOpaque(true);
        banner.setFont(new Font("SansSerif",Font.BOLD,15));
        banner.setBorder(new EmptyBorder(6,8,6,8));
        window.add(banner,BorderLayout.NORTH);
        window.add(tabs);
        refreshLog();
        return window;
    }
    void refreshLog(){
        if(displayed!=research.revision){
            displayed=research.revision;
            history.setListData(research.incidents.isEmpty()?new String[]{"No research events yet."}:research.incidents.toArray(String[]::new));
        }
        boolean alert=research.alertFrames>0;
        banner.setBackground(new Color(alert?Research.ALERT_GOLD:App.BG));
        banner.setText(alert?research.alertText():"Research   /   "+research.points()+" RP     •     "+research.breakthroughs+" breakthroughs");
    }
    ResearchPanel(Factory f){
        super(new BorderLayout(12,12));
        factory=f;research=f.research;room=f.room();line=f.active;
        setBackground(new Color(App.BG));setBorder(new EmptyBorder(16,16,16,16));
        JPanel top=new JPanel(new GridLayout(0,1,0,6));top.setBackground(Color.WHITE);
        top.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0,7,0,0,new Color(room.color())),new EmptyBorder(10,14,10,14)));
        JLabel name=new JLabel(room.kind+"   /   "+room.equipment());
        name.setFont(new Font("SansSerif",Font.BOLD,18));top.add(name);top.add(stats);
        climate=new JCheckBox(room.setting(),room.climate);climate.setOpaque(false);
        climate.addActionListener(e->{
            if(!research.climate(climate.isSelected())){climate.setSelected(room.climate);feedback.setText("Empty excess storage before switching off.");}
            refresh();
        });
        top.add(climate);add(top,BorderLayout.NORTH);
        JPanel body=new JPanel(new BorderLayout(10,10));body.setOpaque(false);
        JPanel actions=new JPanel(new GridLayout(0,1,4,6));actions.setOpaque(false);
        summary.setFont(new Font("SansSerif",Font.BOLD,16));actions.add(summary);
        actions.add(new JLabel("A filter assigned to research cannot produce batches. Release it to resume production."));
        JPanel buttons=new JPanel(new GridLayout(1,3,8,0));buttons.setOpaque(false);
        buttons.add(assign);buttons.add(store);buttons.add(take);actions.add(buttons);
        assign.addActionListener(e->{research.assign(line);refresh();});
        store.addActionListener(e->{if(research.store())feedback.setText("Stored one clear batch without selling it.");refresh();});
        take.addActionListener(e->{if(research.retrieve())feedback.setText("Batch moved to the receiver for delivery.");refresh();});
        actions.add(stock);
        body.add(actions,BorderLayout.NORTH);
        JTextArea tips=new JTextArea("Open the Technology network tab to unlock upgrades. Start with Precision metering, then unlock Flow control and Stackable storage. Automated analysis opens the nine disciplines.\n\nOpen Queue & equipment to install a dedicated analyzer, review discipline progress or prepare queued challenges. Passed projects spend funds and RP in queue order.");
        tips.setLineWrap(true);tips.setWrapStyleWord(true);tips.setEditable(false);tips.setBorder(new EmptyBorder(18,18,18,18));
        body.add(tips);
        add(body);add(feedback,BorderLayout.SOUTH);refresh();
    }
    int ask(Research.Tech t){
        JComboBox<String> choices=new JComboBox<>(t.answers);
        choices.setSelectedIndex(-1);
        if(JOptionPane.showConfirmDialog(this,new Object[]{t.question,choices},t.title,JOptionPane.OK_CANCEL_OPTION,JOptionPane.QUESTION_MESSAGE)!=0)return -1;
        return choices.getSelectedIndex();
    }
    void challenge(Research.Tech t){
        if(!research.blocked(t).isEmpty()){
            feedback.setText(t+"   •   "+research.blocked(t));return;
        }
        int answer=ask(t);
        if(answer<0)return;
        boolean passed=research.unlock(t,answer);
        feedback.setText((passed?"Unlocked. ":"Try again. No charge. ")+t.explanation);
        refresh();
        JOptionPane.showMessageDialog(this,feedback.getText(),t.title,JOptionPane.INFORMATION_MESSAGE);
    }
    void refresh(){
        refreshLog();
        double rate=research.totalRate();
        stats.setText("Batch cost "+(line.sandbox()?"free":"$"+line.batchCost())+"     •     Speed "+room.speedPercent()+"%     •     Research "+(research.rate(room)+research.bonuses[3]/20.)+" RP/s per filter");
        summary.setText(research.points()+" RP     /     "+String.format(java.util.Locale.ROOT,"%.2f",rate)+" RP per sim second     /     "+(line.sandbox()?"Sandbox":"$"+line.cash)+(line.speed==0?"     PAUSED":""));
        assign.setEnabled(line.pos[1]>=0&&!line.ready&&!line.running&&!line.complete());
        assign.setText(line.assigned?"Release filter":line.pos[1]<0?"Place a filter first":"Assign filter");
        store.setEnabled(line.ready&&line.thermal.allLiquid()&&line.extra==0&&research.freeBatches()>0);
        take.setEnabled(research.availableBatches()>0&&!line.build.locked()&&line.pos[2]>=0&&!line.complete());
        stock.setText("Shared storage   "+research.availableBatches()+" available   /   "+research.freeBatches()+" free batches     •     Clear, undiluted 2 L batches only");
        if(controller!=null)controller.refresh();
        if(map!=null)map.refresh();
        if(desk!=null)desk.refresh();
    }
    static void open(App app){open(app,false);}
    static void open(App app,boolean plc){
        ResearchPanel p=new ResearchPanel(app.factory);
        Timer refresh=new Timer(60,e->{if(p.desk!=null&&p.tabs.getSelectedComponent()==p.desk)p.desk.refresh();});
        Timer labels=new Timer(400,e->p.refresh());labels.start();
        refresh.start();
        JTabbedPane tabs=p.tabs;tabs.addTab("Room controls",p);
        p.map=new TechMap(p);tabs.addTab("Technology network",p.map);
        JDialog d=new JDialog(SwingUtilities.getWindowAncestor(app),"ChemStrap   /   Research",Dialog.ModalityType.APPLICATION_MODAL);
        p.desk=new ResearchDesk(p);tabs.addTab("Queue & equipment",p.desk);
        p.controller=new AutomationPanel(p.line);tabs.addTab("Automation",p.controller);
        PlcTools tools=new PlcTools(p.controller,d);tabs.addTab("PLC tools",tools);
        if(plc)tabs.setSelectedComponent(p.controller);
        d.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);d.setContentPane(p.researchWindow());
        Rectangle screen=GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        d.setSize(Math.min(1140,screen.width),Math.min(690,screen.height));d.setLocationRelativeTo(app);
        d.getRootPane().registerKeyboardAction(e->d.dispose(),KeyStroke.getKeyStroke("ESCAPE"),WHEN_IN_FOCUSED_WINDOW);
        try{d.setVisible(true);}
        finally{labels.stop();refresh.stop();p.line.automation.gas=false;p.line.automation.leak=false;app.cancel();app.message=app.factory.label(app.lab);}
        if(tools.install!=null||tools.remove){
            app.tool=tools.remove?13:12;app.installing=tools.install;
            app.message=tools.remove?"Click a control device to remove it.":"Place "+tools.install.type()+" on a free tile. Right click cancels.";
        }
    }
}
