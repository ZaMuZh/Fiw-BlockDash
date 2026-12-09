package com.fiw.blockdash;
import java.util.*;
/** User-approved ten-wide course. W rows top to bottom; K rows in arrival order. */
final class DesignedCourse {
    static final String[][] DESIGNS={
        {"W","1110000111","1110000111","1110000111","1110000111"},
        {"W","1111110000","1111110000","1111110000","1111110000"},
        {"W","0000000000","0000000000","0000000000","1111111111"},
        {"W","0000111111","0000111111","0000111111","0000111111"},
        {"W","1111111111","1100000011","1100000011","1100000011","1111111111"},
        {"W","0000000000","0000000000","0000000000","1111111111"},
        {"W","1100111111","1100111111","1100111111","1100111111"},
        {"W","1111110011","1111110011","1111110011","1111110011"},
        {"W","1110000111","1110000111","1110000111","1110000111"},
        {"K","0001110000","0001110000","0000000000","0000000000","0000222000","0000222000","0000000000","2222222222","0000000000","0000000000"},
        {"W","1110000111","1110000111","1110000111","1111111111"},
        {"W","0001111000","0001111000","0001111000","0001111000"},
        {"K","0011100000","0011100000","0000000000","0002220000","0002220000","0000000000","0000022200","0000022200","0000000000","2222222222"},
        {"W","1111001100","1111001100","1111001100","1111111111"},
        {"K","1111111111","0000000000","0002222000","0002222000","0000000000","0002222000","0002222000","0000000000","3333333333","0000000000"},
        {"W","1111001111","1111001111","1111001111","1111111111"},
        {"W","1100110011","1100110011","1100110011","1100110011"},
        {"K","1111111111","0000000000","0222000000","0222000000","0000000000","0003330000","0003330000","0000000000","0000022200","0000022200","0000000000","1111111111"},
        {"W","1111111111","1000110001","1000110001","1000110001","1111111111"},
        {"K","1111111111","0000000000","0000222000","0000222000","0000000000","0033300000","0033300000","0000000000","0002220000","0002220000","0000000000","1111111111"},
        {"W","1111110011","1111110011","1111110011","1111111111"},
        {"K","1111111111","0000000000","0222000000","0222000000","0000000000","0002220000","0002220000","0000000000","0000033300","0000033300","0000000000","2222222222"},
        {"W","1111111111","1000110011","1000110011","1000110011","1111111111"},
        {"W","1100111111","1100111111","1100111111","1100111111"},
        {"W","1110011100","1110011100","1110011100","1110011100"}
    };
    static int slot(int index){return Math.floorMod(index,DESIGNS.length);}
    static int stage(int index){return Math.min(5,Math.max(0,index)/5+1);}
    static int lap(int index){return index/DESIGNS.length+1;}
    static boolean parkour(int index){return DESIGNS[slot(index)][0].equals("K");}
    static double speed(int index,double low,double high,boolean accelerate){
        double[] fractions={0,0.2,7.0/15.0,2.0/3.0,1};
        return accelerate?low+(high-low)*fractions[stage(index)-1]:low;
    }
    static List<Course.Cell> cells(int index,boolean enabled){
        String[] d=DESIGNS[slot(index)];
        if(parkour(index)&&!enabled)return Course.cells(Course.pattern(6,10,4,3));
        List<Course.Cell> result=new ArrayList<>();
        boolean k=parkour(index);
        for(int r=1;r<d.length;r++)for(int x=0;x<10;x++){
            int h=d[r].charAt(x)-'0';
            if(k){for(int y=0;y<h;y++)result.add(new Course.Cell(x,y,d.length-1-r,false));}
            else if(h==1){
                int y=d.length-1-r;
                boolean sill=y==0&&d.length>=5&&d[d.length-2].charAt(x)=='0'&&d[d.length-3].charAt(x)=='0'
                    &&Arrays.stream(d,1,d.length-1).anyMatch(row->row.indexOf('1')>=0);
                result.add(new Course.Cell(x,y,0,!sill));
            }
        }
        return result;
    }
    // Reserve distance so a faster following wave cannot catch up to the
    // preceding wave's trailing edge anywhere in the arena.
    static double safeGap(double clearance,double previousSpeed,double nextSpeed,double length){
        if(nextSpeed<=previousSpeed)return clearance;
        return Math.max(clearance,(length+3)*(1-previousSpeed/nextSpeed)+clearance*previousSpeed/nextSpeed);
    }
}
