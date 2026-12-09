package com.fiw.blockdash;

/** Pure geometry, independent of Minecraft, exercised in CI. */
final class Course {
    static final int[][] ROUTES = {
        {0,1,2,6,3,4,5,7,8,2,9,10,1,11,6,0},
        {2,8,1,9,6,4,7,3,10,0,11,5,6,2,8,1},
        {0,10,1,6,2,7,8,5,9,4,11,6,3,2,1,0}
    };
    static int design(int route, int step) {
        int[] seq=ROUTES[Math.max(0,Math.min(2,route-1))];
        return seq[Math.floorMod(step,seq.length)];
    }
    static boolean[][] pattern(int type,int width,int height,int requestedGap) {
        if(width<5 || height<4) throw new IllegalArgumentException("Invalid dimensions");
        int gap=Math.max(2,Math.min(width-1,requestedGap));
        type=Math.floorMod(type,12);
        // Only one-block full-width jump hurdles, never two blocks tall.
        if(type==6 || type==7) {
            boolean[][] p=new boolean[1][width];
            for(int x=0;x<width;x++) p[0][x]=type==6 || (x%5!=4);
            return p;
        }
        int start=switch(type) {
            case 1,8 -> 0;
            case 2,9 -> width-gap;
            case 3 -> (width-gap)/3;
            case 4 -> (width-gap)*2/3;
            default -> (width-gap)/2;
        };
        boolean[][] p=new boolean[height][width];
        for(int y=0;y<height;y++) for(int x=0;x<width;x++) {
            boolean free=x>=start && x<start+gap;
            if(type==5 && width>=2*gap+1) free=x<gap || x>=width-gap;
            // Cutouts shape the crown only. A complete passage always exists.
            boolean crown=(type==8 && y==height-1 && x>=width-2)
                    || (type==9 && y==height-1 && x<2)
                    || (type==10 && y>=height-2 && (x==0||x==width-1))
                    || (type==11 && y==height-1 && (x%3==0));
            p[y][x]=!free&&!crown;
        }
        return p;
    }
    static boolean hasSafePassage(boolean[][] p) {
        if(p.length==1) return true;
        int run=0;
        for(int x=0;x<p[0].length;x++){
            boolean open=true;
            for(boolean[] row:p) open &= !row[x];
            run=open?run+1:0;
            if(run>=2) return true;
        }
        return false;
    }
    static double spacing(double configured,double speed,int width) {
        // Time to traverse full arena at conservative 4 blocks/sec + jump margin.
        return Math.max(configured,speed*(width/4.0+1.25));
    }
}
