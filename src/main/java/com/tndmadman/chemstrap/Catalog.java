package com.tndmadman.chemstrap;

import java.util.*;
import java.nio.file.*;
import java.io.*;
import java.awt.Color;

final class Catalog {
    static final String ELEMENTS="""
H Hydrogen He Helium Li Lithium Be Beryllium B Boron C Carbon N Nitrogen O Oxygen F Fluorine Ne Neon
Na Sodium Mg Magnesium Al Aluminium Si Silicon P Phosphorus S Sulfur Cl Chlorine Ar Argon
K Potassium Ca Calcium Sc Scandium Ti Titanium V Vanadium Cr Chromium Mn Manganese Fe Iron Co Cobalt Ni Nickel Cu Copper Zn Zinc Ga Gallium Ge Germanium As Arsenic Se Selenium Br Bromine Kr Krypton
Rb Rubidium Sr Strontium Y Yttrium Zr Zirconium Nb Niobium Mo Molybdenum Tc Technetium Ru Ruthenium Rh Rhodium Pd Palladium Ag Silver Cd Cadmium In Indium Sn Tin Sb Antimony Te Tellurium I Iodine Xe Xenon
Cs Caesium Ba Barium La Lanthanum Ce Cerium Pr Praseodymium Nd Neodymium Pm Promethium Sm Samarium Eu Europium Gd Gadolinium Tb Terbium Dy Dysprosium Ho Holmium Er Erbium Tm Thulium Yb Ytterbium Lu Lutetium Hf Hafnium Ta Tantalum W Tungsten Re Rhenium Os Osmium Ir Iridium Pt Platinum Au Gold Hg Mercury Tl Thallium Pb Lead Bi Bismuth Po Polonium At Astatine Rn Radon
Fr Francium Ra Radium Ac Actinium Th Thorium Pa Protactinium U Uranium Np Neptunium Pu Plutonium Am Americium Cm Curium Bk Berkelium Cf Californium Es Einsteinium Fm Fermium Md Mendelevium No Nobelium Lr Lawrencium Rf Rutherfordium Db Dubnium Sg Seaborgium Bh Bohrium Hs Hassium Mt Meitnerium Ds Darmstadtium Rg Roentgenium Cn Copernicium Nh Nihonium Fl Flerovium Mc Moscovium Lv Livermorium Ts Tennessine Og Oganesson
""";
    final ArrayList<String[]> rows=new ArrayList<>();
    final ArrayList<String> packs=new ArrayList<>();
    Catalog(){
        String[] e=ELEMENTS.trim().split("\\s+");
        for(int i=0;i<e.length;i+=2)rows.add(new String[]{e[i+1],e[i],"Element","Atomic number "+(i/2+1)});
        add("Compound","Water:H₂O:Solvent in the garage order","Sodium chloride:NaCl:Table salt","Sucrose:C₁₂H₂₂O₁₁:Table sugar","Carbon dioxide:CO₂:Gas at room conditions","Calcium carbonate:CaCO₃:Main constituent of limestone","Sodium bicarbonate:NaHCO₃:Baking soda");
        add("Mineral / ore","Quartz:SiO₂:Silica mineral","Hematite:Fe₂O₃:Iron ore mineral","Magnetite:Fe₃O₄:Magnetic iron ore mineral","Calcite:CaCO₃:Carbonate mineral","Bauxite:Mixture:Aluminium ore","Gypsum:CaSO₄·2H₂O:Hydrated mineral");
        add("Industrial","Steel:Alloy:Iron and carbon","Brass:Alloy:Copper and zinc","Concrete:Composite:Binder and aggregate","Glass:Variable:Commonly silica based","Polyethylene:(C₂H₄)ₙ:Packaging polymer","Alumina:Al₂O₃:Ceramic material");
    }
    void add(String category,String...items){
        for(String s:items){String[] a=s.split(":");rows.add(new String[]{a[0],a[1],category,a[2]});}
    }
    void mods(Path dir) throws IOException{
        if(!Files.isDirectory(dir))return;
        try(var files=Files.list(dir)){
            for(Path f:files.filter(x->x.toString().endsWith(".properties")).sorted().toList()){
                Properties p=new Properties();
                try(var in=Files.newBufferedReader(f)){
                    p.load(in);
                    String name=p.getProperty("name","").trim();
                    String note=p.getProperty("note","").trim();
                    if(name.isBlank()||note.isBlank()||rows.stream().anyMatch(r->r[0].equalsIgnoreCase(name)))
                        throw new IllegalArgumentException("missing name/note or duplicate name");
                    rows.add(new String[]{name,p.getProperty("formula","—"),"Community",note});
                    packs.add(f.getFileName()+"  /  "+name);
                }catch(Exception ex){packs.add(f.getFileName()+" skipped: "+ex.getMessage());}
            }
        }
    }
}
