package com.tndmadman.chemstrap;

import java.awt.*;
import java.awt.event.*;
import java.net.URI;
import java.util.*;
import javax.swing.*;
import javax.swing.event.*;
import javax.swing.table.DefaultTableModel;

final class Reference extends JPanel {
    static final String[] WEIGHT="1.0080 4.0026 6.94 9.0122 10.81 12.011 14.007 15.999 18.998 20.180 22.990 24.305 26.982 28.085 30.974 32.06 35.45 39.95 39.098 40.078 44.956 47.867 50.942 51.996 54.938 55.845 58.933 58.693 63.546 65.38 69.723 72.630 74.922 78.971 79.904 83.798 85.468 87.62 88.906 91.222 92.906 95.95 — 101.07 102.91 106.42 107.87 112.41 114.82 118.71 121.76 127.60 126.90 131.29 132.91 137.33 138.91 140.12 140.91 144.24 — 150.36 151.96 157.25 158.93 162.50 164.93 167.26 168.93 173.05 174.97 178.49 180.95 183.84 186.21 190.23 192.22 195.08 196.97 200.59 204.38 207.2 208.98 — — — — — — 232.04 231.04 238.03 — — — — — — — — — — — — — — — — — — — — — — — — — —".split(" ");
    static final String[] FAMILY={"Alkali metals","Alkaline earths","Transition metals","Other metals","Metalloids","Other nonmetals","Halogens","Noble gases","Lanthanides","Actinides"};
    static final int[] COLORS={0xff9290,0xffcf94,0xffb9c5,0xb6ccd9,0x9ad7be,0xbce78b,0xffed84,0x96def5,0xe0b6f3,0xbdb4ef};
    static final String[] LESSON={
        "The first column includes hydrogen, but the alkali metals start with lithium. They often form +1 ions.",
        "These group 2 metals commonly form +2 ions. Calcium and magnesium are examples.",
        "The central block includes many metals with multiple oxidation states. This chart groups the whole d block together.",
        "These metals occupy the right-hand block. Their properties vary widely across the group.",
        "Metalloids share traits with metals and nonmetals. Classification near the boundary varies by textbook.",
        "These elements form many covalent compounds. Their appearance depends on how their atoms are arranged.",
        "The group 17 elements include chlorine and iodine. A halogen atom and its halide ion have different properties.",
        "The final column contains the noble gases. A filled outer shell helps explain the low reactivity of the lighter members.",
        "This period 6 series is drawn below the main table to keep the chart compact.",
        "All actinides are radioactive. This period 7 series fits between radium and rutherfordium."};
    static int period(int z){return z<=2?1:z<=10?2:z<=18?3:z<=36?4:z<=54?5:z<=86?6:7;}
    static boolean detached(int z){return z>=57&&z<=71||z>=89&&z<=103;}
    static int column(int z){
        if(detached(z))return z-(z<89?54:86);
        int c=z-new int[]{0,0,2,10,18,36,54,86}[period(z)];
        if(z==2)return 18;
        if(period(z)<=3&&c>2)return c+10;
        return c>17&&period(z)>5?c-14:c;
    }
    static int row(int z){return detached(z)?period(z)+2:period(z);}
    static int family(int z){
        if(detached(z))return z<89?8:9;
        int c=column(z);
        if(z==1)return 5;
        if(c<3)return c-1;
        if(c<=12)return 2;
        if(c>=17)return c-11;
        return switch(z){case 5,14,32,33,51,52->4;case 6,7,8,15,16,34->5;default->3;};
    }
    final Catalog book;
    final JButton[] tiles=new JButton[118];
    final JTextField query=new JTextField(15);
    final JComboBox<String> filter=new JComboBox<>();
    final JTabbedPane left=new JTabbedPane();
    final JPanel details=new JPanel(new BorderLayout(0,6));
    final JLabel count=new JLabel();
    final DefaultTableModel rows=new DefaultTableModel(new String[]{"Material","Formula","Category"},0){
        public boolean isCellEditable(int r,int c){return false;}
    };
    final JTable list=new JTable(rows);
    final ArrayList<Integer> indices=new ArrayList<>();
    int selected=-1;
    static String norm(String s){return java.text.Normalizer.normalize(s,java.text.Normalizer.Form.NFKC).toLowerCase(Locale.ROOT).trim();}
    Reference(Catalog b){
        super(new BorderLayout(12,10));book=b;
        setBackground(new Color(App.BG));setBorder(BorderFactory.createEmptyBorder(12,12,12,12));
        JPanel bar=new JPanel(new FlowLayout(FlowLayout.LEFT,9,3));bar.setOpaque(false);
        bar.add(new JLabel("Search"));bar.add(query);filter.addItem("All families");
        for(String name:FAMILY)filter.addItem(name);
        bar.add(filter);JButton clear=new JButton("Reset");bar.add(clear);bar.add(count);add(bar,BorderLayout.NORTH);
        JPanel grid=new JPanel(new GridLayout(10,19,3,3));grid.setBackground(new Color(App.BG));
        for(int r=0;r<10;r++)for(int c=0;c<19;c++){
            String label=r==0&&c>0?""+c:c==0&&r>0&&r<8?""+r:c==3&&r==6?"La–Lu":c==3&&r==7?"Ac–Lr":r>=8&&c==2?(r==8?"6":"7"):"";
            grid.add(new JLabel(label,JLabel.CENTER));
        }
        for(int i=0;i<118;i++){
            int id=i,z=i+1;String[] e=b.rows.get(i);
            JButton tile=new JButton("<html><center><small>"+z+"</small><br><b>"+e[1]+"</b></center></html>");
            tile.setMargin(new Insets(0,0,0,0));tile.setFocusPainted(true);tile.setOpaque(true);
            tile.setFont(new Font("SansSerif",Font.PLAIN,14));tile.setContentAreaFilled(false);tile.setOpaque(true);
            tile.setBackground(new Color(COLORS[family(z)]));tile.setForeground(new Color(App.INK));
            tile.setToolTipText(e[0]+" • "+FAMILY[family(z)]);tile.getAccessibleContext().setAccessibleName(z+" "+e[0]);
            tile.addActionListener(ev->select(id));tiles[i]=tile;
            int cell=row(z)*19+column(z);grid.remove(cell);grid.add(tile,cell);
        }
        JPanel legend=new JPanel(new GridLayout(2,5,4,4));
        for(int i=0;i<FAMILY.length;i++){
            JLabel key=new JLabel(FAMILY[i],JLabel.CENTER);key.setOpaque(true);key.setBackground(new Color(COLORS[i]));
            key.setFont(new Font("SansSerif",Font.PLAIN,12));legend.add(key);
        }
        legend.setPreferredSize(new Dimension(720,54));
        JPanel chart=new JPanel(new BorderLayout(0,8));chart.add(grid);chart.add(legend,BorderLayout.SOUTH);
        chart.setPreferredSize(new Dimension(754,505));
        left.addTab("Periodic table",new JScrollPane(chart));
        list.setRowHeight(27);list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);list.setAutoCreateRowSorter(true);
        left.addTab("All materials",new JScrollPane(list));add(left);
        details.setPreferredSize(new Dimension(342,530));add(details,BorderLayout.EAST);
        list.getSelectionModel().addListSelectionListener(e->{int index=list.getSelectedRow();if(index>=0&&!e.getValueIsAdjusting())select(indices.get(list.convertRowIndexToModel(index)));});
        query.getDocument().addDocumentListener(new DocumentListener(){
            public void changedUpdate(DocumentEvent e){refresh();}
            public void insertUpdate(DocumentEvent e){refresh();}
            public void removeUpdate(DocumentEvent e){refresh();}
        });
        filter.addActionListener(e->refresh());
        left.addChangeListener(e->{filter.setEnabled(left.getSelectedIndex()==0);refresh();});
        clear.addActionListener(e->{query.setText("");filter.setSelectedIndex(0);});
        selected=7;refresh();
    }
    void refresh(){
        String q=norm(query.getText());int f=left.getSelectedIndex()==0?filter.getSelectedIndex()-1:-1;
        list.clearSelection();rows.setRowCount(0);indices.clear();
        for(int i=0;i<book.rows.size();i++){
            String[] e=book.rows.get(i);boolean element=i<118;
            boolean ok=(element||left.getSelectedIndex()==1)&&(f<0||family(i+1)==f)
                &&(q.matches("[0-9]+")?element&&q.equals(""+(i+1)):norm(e[0]+" "+e[1]+" "+e[2]).contains(q));
            if(element){tiles[i].setEnabled(ok);tiles[i].setBackground(new Color(ok?COLORS[family(i+1)]:0xe5e9ea));}
            if(ok){indices.add(i);rows.addRow(new Object[]{e[0],e[1],e[2]});}
        }
        int pick=indices.contains(selected)?selected:indices.isEmpty()?-1:indices.get(0);
        for(int id:indices)if(norm(book.rows.get(id)[1]).equals(q)){pick=id;break;}
        count.setText(indices.size()+" matches");select(pick);
    }
    void select(int id){
        selected=id;
        for(int i=0;i<118;i++)tiles[i].setBorder(BorderFactory.createLineBorder(new Color(i==id?0x104834:0xc2cdd0),i==id?3:1));
        details.removeAll();
        if(id<0)details.add(new JLabel("No match. Try All materials for compounds."));
        else detail(id);
        details.revalidate();details.repaint();
    }
    static JScrollPane prose(String s){
        JTextArea t=new JTextArea(s);t.setEditable(false);t.setFont(new Font("SansSerif",Font.PLAIN,14));t.setLineWrap(true);t.setWrapStyleWord(true);
        t.setBorder(BorderFactory.createEmptyBorder(12,12,12,12));t.setCaretPosition(0);return new JScrollPane(t,JScrollPane.VERTICAL_SCROLLBAR_ALWAYS,JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
    }
    void detail(int id){
        String[] e=book.rows.get(id);int z=id+1;
        JLabel title=new JLabel("  "+e[1]+"    "+e[0]);title.setFont(new Font("SansSerif",Font.BOLD,18));
        title.setOpaque(true);title.setPreferredSize(new Dimension(300,44));title.setBackground(new Color(z<=118?COLORS[family(z)]:App.GREEN));
        details.add(title,BorderLayout.NORTH);
        JTabbedPane tabs=new JTabbedPane();details.add(tabs);
        String info=e[3];String link=null;
        if(z<=118){
            int f=family(z);
            String state=switch(z){case 1,2,7,8,9,10,17,18,36,54,86->"Gas";case 35,80->"Liquid";default->z>94||z==85||z==87?"Not listed":"Solid";};
            info=LESSON[f]+"\n\nTile colors identify families, not physical appearance.\n\nWeights: CIAAW 2024, abridged.";
            JPanel properties=new JPanel(new BorderLayout());
            String[][] data={{"Family",FAMILY[f]},{"Period",String.valueOf(period(z))},
                {"Group",detached(z)?"Detached series":String.valueOf(column(z))},
                {"Atomic number",String.valueOf(z)},{"Protons",String.valueOf(z)},
                {"Neutral electrons",String.valueOf(z)},{"Standard weight",WEIGHT[id].equals("—")?"None assigned":WEIGHT[id]},
                {"20 °C, 1 atm",state}};
            JTable facts=new JTable(data,new String[]{"Property","Value"});
            facts.setRowHeight(24);facts.setEnabled(false);facts.setForeground(new Color(App.INK));
            facts.setFont(new Font("SansSerif",Font.PLAIN,13));facts.setGridColor(new Color(0xdde5e8));
            properties.add(facts,BorderLayout.NORTH);
            properties.add(prose(info+MaterialView.extra(e[0])));
            tabs.addTab("Properties",properties);
            link="https://periodic-table.rsc.org/element/"+z+"/"+e[0].toLowerCase(Locale.ROOT);
        }else info=e[2]+"\n\n"+info+"\n\nFormula or type     "+e[1];
        info+=MaterialView.extra(e[0]);
        if(z>118)tabs.addTab("Properties",prose(info));
        MaterialView.addTabs(tabs,e[0],e[1],z);
        if(link!=null){
            final String url=link;
            JButton more=new JButton("Discovery & properties  •  RSC online");
            more.addActionListener(ev->{try{Desktop.getDesktop().browse(URI.create(url));}catch(Exception ex){JOptionPane.showMessageDialog(this,new JTextField(url));}});
            details.add(more,BorderLayout.SOUTH);
        }
    }
    static void open(App app){
        JDialog d=new JDialog(SwingUtilities.getWindowAncestor(app),"ChemStrap   /   Chemical encyclopedia",Dialog.ModalityType.APPLICATION_MODAL);
        d.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        d.setContentPane(new Reference(app.book));Rectangle screen=GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        d.setSize(Math.min(1190,screen.width),Math.min(700,screen.height));d.setLocationRelativeTo(app);
        d.getRootPane().registerKeyboardAction(e->d.dispose(),KeyStroke.getKeyStroke("ESCAPE"),WHEN_IN_FOCUSED_WINDOW);d.setVisible(true);
    }
}
