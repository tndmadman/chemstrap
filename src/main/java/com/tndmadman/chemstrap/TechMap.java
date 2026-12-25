package com.tndmadman.chemstrap;

import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.util.*;
import javax.swing.*;
import javax.swing.event.*;
import static com.tndmadman.chemstrap.Research.Tech;

final class TechMap extends JPanel {
    final ResearchPanel controls;
    final Research research;
    final Canvas canvas=new Canvas();
    final JTextField search=new JTextField(14);
    final JComboBox<String> branch=new JComboBox<>();
    final JLabel matches=new JLabel(),balance=new JLabel(),status=new JLabel();
    final JTextArea description=new JTextArea();
    final JPanel info=new JPanel(new BorderLayout(0,6));
    final JPanel dependencies=new JPanel(new GridLayout(0,1,0,3));
    final JButton challenge=new JButton("Start challenge");
    final ArrayList<Tech> found=new ArrayList<>();
    Tech selected=Tech.METER;
    int cursor;
    Set<Tech> path=Set.of();
    final JButton queue=new JButton();
    static final int GOLD=0xffcf4a,GREEN=0x67d995,RED=0xf58a86;
    int statusColor(Tech t){return research.known.contains(t)?GOLD:research.blocked(t).isEmpty()?GREEN:RED;}
    TechMap(ResearchPanel controls){
        super(new BorderLayout(8,8));this.controls=controls;research=controls.research;
        setBorder(BorderFactory.createEmptyBorder(10,10,10,10));setBackground(new Color(App.BG));
        JPanel bar=new JPanel(new FlowLayout(FlowLayout.LEFT,5,1));bar.setOpaque(false);
        branch.addItem("All disciplines");for(String name:Tech.FIELDS)branch.addItem(name);
        bar.add(new JLabel("Find"));bar.add(search);bar.add(branch);
        JButton next=new JButton("Next"),reset=new JButton("Reset");
        bar.add(next);bar.add(matches);
        JComboBox<String> layout=new JComboBox<>(new String[]{"Horizontal","Vertical"});
        bar.add(layout);bar.add(reset);add(bar,BorderLayout.NORTH);
        search.getDocument().addDocumentListener(new DocumentListener(){
            public void insertUpdate(DocumentEvent e){filter();}
            public void removeUpdate(DocumentEvent e){filter();}
            public void changedUpdate(DocumentEvent e){filter();}
        });
        search.addActionListener(e->advance());next.addActionListener(e->advance());
        branch.addActionListener(e->filter());
        layout.addActionListener(e->{canvas.vertical=layout.getSelectedIndex()==1;center();});
        reset.addActionListener(e->{branch.setSelectedIndex(0);search.setText("");canvas.scale=1;select(Tech.METER,true);});
        add(canvas);
        JPanel side=new JPanel(new BorderLayout(5,8));side.setPreferredSize(new Dimension(262,480));
        side.setBackground(Color.WHITE);side.setBorder(BorderFactory.createEmptyBorder(12,10,10,10));
        side.add(balance,BorderLayout.NORTH);
        description.setWrapStyleWord(true);description.setLineWrap(true);description.setEditable(false);
        description.setFont(new Font("SansSerif",Font.PLAIN,14));
        info.setBackground(Color.WHITE);
        info.add(description,BorderLayout.NORTH);JPanel links=new JPanel(new BorderLayout());links.setBackground(Color.WHITE);links.add(dependencies,BorderLayout.NORTH);info.add(links);
        JScrollPane scroll=new JScrollPane(info);scroll.setBorder(null);side.add(scroll);
        JPanel actions=new JPanel(new GridLayout(3,1));actions.setOpaque(false);
        actions.add(status);actions.add(challenge);actions.add(queue);
        queue.addActionListener(e->{
            research.enqueue(selected);
            controls.refresh();
            if(controls.desk!=null)controls.tabs.setSelectedComponent(controls.desk);
        });side.add(actions,BorderLayout.SOUTH);
        challenge.addActionListener(e->{controls.challenge(selected);refresh();});
        add(side,BorderLayout.EAST);
        add(new JLabel("Gold: unlocked    •    Green: available    •    Red: locked    •    Cyan: prerequisite path    •    Drag to pan, scroll to zoom"),BorderLayout.SOUTH);
        filter();select(Tech.METER,true);
        canvas.addComponentListener(new ComponentAdapter(){public void componentResized(ComponentEvent e){center();}});
    }
    void filter(){
        found.clear();cursor=0;
        String q=search.getText().strip().toLowerCase(Locale.ROOT);
        for(Tech t:Tech.ALL.values())if((branch.getSelectedIndex()==0||t.bonus>=0&&!t.id.equals("INTEGRATION")&&branch.getSelectedIndex()==t.branch+1)
                &&(t.title+" "+t.id+" "+Tech.FIELDS[t.branch]+" "+t.effect).toLowerCase(Locale.ROOT).contains(q))found.add(t);
        matches.setText(found.size()+" results");
        if(!found.isEmpty())select(found.get(0),true);else refresh();
        canvas.repaint();
    }
    void advance(){if(!found.isEmpty()){cursor=(cursor+1)%found.size();select(found.get(cursor),true);}}
    void center(){
        Rectangle r=canvas.boundsOf(selected);
        canvas.tx=canvas.getWidth()*.5-r.getCenterX()*canvas.scale;
        canvas.ty=canvas.getHeight()*.5-r.getCenterY()*canvas.scale;
        canvas.repaint();
    }
    void select(Tech t,boolean focus){
        path=Research.ancestors(t);selected=t;dependencies.removeAll();
        description.setText((t.bonus<0?"Foundation":t.id.equals("INTEGRATION")?"All disciplines":Tech.FIELDS[t.branch])+"\n\n"+t.title+"\n"+t.points+" RP   •   "+(research.site.active.sandbox()?"Sandbox":"$"+t.cost)+
                "\n\n"+t.effect+"\n\n"+(t.needs.length==0?"Starting technology":"Prerequisites"));
        description.setRows(11);
        for(Tech dep:t.needs){
            JButton button=new JButton(dep.title);button.setToolTipText(Tech.FIELDS[dep.branch]);
            button.addActionListener(e->select(dep,true));dependencies.add(button);
        }
        info.revalidate();info.repaint();refresh();if(focus)center();
    }
    void refresh(){
        balance.setText(research.known.size()+" / "+Tech.ALL.size()+"    •    "+research.points()+" RP    •    "+(research.site.active.sandbox()?"Free":"$"+research.site.active.cash));
        String block=found.isEmpty()?"No matches":research.blocked(selected);
        status.setText(block.isEmpty()?"Available":block);status.setToolTipText(block);
        challenge.setEnabled(block.isEmpty()&&!research.queue.contains(selected));
        queue.setEnabled(!found.isEmpty()&&!research.known.contains(selected));
        queue.setText(research.queue.contains(selected)?"Open queue":"Queue with prerequisites");
        canvas.repaint();
    }
    final class Canvas extends JPanel {
        boolean vertical;
        double scale=1,tx,ty;
        Point last;
        Canvas(){
            setBackground(new Color(0x17272e));
            MouseAdapter mouse=new MouseAdapter(){
                public void mousePressed(MouseEvent e){last=e.getPoint();}
                public void mouseDragged(MouseEvent e){
                    if(last==null)return;
                    tx+=e.getX()-last.x;ty+=e.getY()-last.y;last=e.getPoint();repaint();
                }
                public void mouseWheelMoved(MouseWheelEvent e){
                    double old=scale;scale=Math.max(.15,Math.min(2.2,scale*Math.pow(1.16,-e.getPreciseWheelRotation())));
                    tx=e.getX()-(e.getX()-tx)*scale/old;ty=e.getY()-(e.getY()-ty)*scale/old;repaint();
                }
                public void mouseClicked(MouseEvent e){
                    for(Tech t:Tech.ALL.values())if(boundsOf(t).contains((e.getX()-tx)/scale,(e.getY()-ty)/scale)){
                        select(t,false);break;
                    }
                }
            };
            addMouseListener(mouse);addMouseMotionListener(mouse);addMouseWheelListener(mouse);
        }
        Rectangle boundsOf(Tech t){
            return new Rectangle((vertical?t.branch:t.depth)*223,(vertical?t.depth:t.branch)*102,177,74);
        }
        protected void paintComponent(Graphics graphics){
            super.paintComponent(graphics);
            Graphics2D g=(Graphics2D)graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
            g.translate(tx,ty);g.scale(scale,scale);
            Rectangle visible=g.getClipBounds();
            for(Tech t:Tech.ALL.values()){
                Rectangle r=boundsOf(t);
                for(Tech dep:t.needs){
                    Rectangle p=boundsOf(dep);
                    if(!visible.intersects(p.union(r)))continue;
                    boolean highlight=t==selected||path.contains(t);
                    g.setColor(new Color(highlight?0x75eaff:research.known.contains(dep)?0xffcf4a:0x78909b));
                    g.setStroke(new BasicStroke(highlight?3:1.3f));
                    double x=vertical?p.getCenterX():p.getMaxX(),y=vertical?p.getMaxY():p.getCenterY();
                    double u=vertical?r.getCenterX():r.x,v=vertical?r.y:r.getCenterY();
                    double midX=(x+u)/2,midY=(y+v)/2;
                    g.draw(new CubicCurve2D.Double(x,y,vertical?x:midX,vertical?midY:y,vertical?u:midX,vertical?midY:v,u,v));
                }
            }
            boolean filtered=found.size()!=Tech.ALL.size();
            for(Tech t:Tech.ALL.values()){
                Rectangle r=boundsOf(t);if(!visible.intersects(r))continue;
                int x=r.x,y=r.y;
                g.setComposite(AlphaComposite.SrcOver.derive(filtered&&!found.contains(t)&&!path.contains(t)&&selected!=t?.32f:1f));
                g.setColor(new Color(statusColor(t)));g.fillRoundRect(x,y,177,74,10,10);
                g.setColor(new Color(t.bonus<0||t.id.equals("INTEGRATION")?0x526673:Tech.COLORS[t.branch]));g.fillRoundRect(x+3,y+4,7,66,5,5);
                if(selected==t){g.setStroke(new BasicStroke(3));g.setColor(new Color(0x75eaff));g.drawRoundRect(x-3,y-3,183,80,13,13);}
                if(scale<.34)continue;
                g.setColor(new Color(App.INK));g.setFont(new Font("SansSerif",Font.BOLD,12));
                String title=t.title;int end=title.length();
                while(end>1&&g.getFontMetrics().stringWidth(title.substring(0,end))>154)end--;
                if(end<title.length())end=Math.max(1,title.lastIndexOf(' ',end));
                g.drawString(title.substring(0,end),x+16,y+20);
                if(end<title.length())g.drawString(title.substring(end).trim(),x+16,y+36);
                g.setFont(new Font("SansSerif",Font.PLAIN,12));
                String tag=research.known.contains(t)?"Unlocked":research.blocked(t).isEmpty()?"Available":"Locked";
                g.drawString(tag+"   •   "+t.points+" RP",x+16,y+61);
            }
            g.dispose();
        }
    }
}
