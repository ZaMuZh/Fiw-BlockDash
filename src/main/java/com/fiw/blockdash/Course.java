package com.fiw.blockdash;

/** Pure geometry, independent of Minecraft, exercised in CI. */
final class Course {
    static final int[][] ROUTES = {
        {0,1,6,12,2,15,5,13,9,16,4,14,8,11,6,0},
        {2,6,13,8,15,1,12,5,16,3,14,7,10,4,15,0},
        {0,6,15,12,2,16,13,8,5,14,11,1,6,15,4,16},
        // Teaching/test course: one easy wall, then jumps and real parkour
        // early enough to exercise all mechanics in a single short session.
        {0,6,12,2,13,15,14,16,5,1,6,15,13,14,16,0}
    };
    static int design(int route, int step) {
        int[] seq=ROUTES[Math.max(0,Math.min(ROUTES.length-1,route-1))];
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
    record Cell(int lane,int y,int depth,boolean push){}
    static java.util.List<Cell> cells(boolean[][] p){
        java.util.List<Cell> out=new java.util.ArrayList<>();
        for(int y=0;y<p.length;y++)for(int x=0;x<p[y].length;x++)if(p[y][x])out.add(new Cell(x,y,0,true));
        return out;
    }
    static int padStep(int gap){return 3+Math.min(2,Math.max(1,gap));}
    static int span(int type,int gap){
        if(type>=12&&type<=14)return 2*padStep(gap)+2;
        if(type==16)return 6;
        return 0;
    }
    static double extraSpacing(int lastSpan,int nextSpan){return Math.max(lastSpan,nextSpan);}
    static java.util.List<Cell> obstacle(int type,int width,int height,int gap,int jumpGap){
        if(type<12)return cells(pattern(type,width,height,gap));
        java.util.List<Cell> out=new java.util.ArrayList<>();
        if(type==16){
            // Two timed one-block hurdles. Six blocks between leading edges
            // leaves time for two separate jumps even at the speed cap.
            for(int d:new int[]{0,6})for(int x=0;x<width;x++)out.add(new Cell(x,0,d,true));
            return out;
        }
        if(type==15){
            // A broad wall with a ground doorway AND a raised opening.
            // A one-block sill can be jumped through; no crouching.
            int ground=Math.max(2,Math.min(width-3,gap));
            int panel=width-ground;
            for(int x=0;x<panel;x++)for(int y=0;y<height;y++){
                boolean pillar=x==0||(panel>=4&&x==panel-1);
                boolean sill=y==0,roof=y>=4;
                if(pillar||sill||roof)out.add(new Cell(x,y,0,pillar||roof));
            }
            return out;
        }
        int step=padStep(jumpGap);
        // Platforms approach in order of descending depth. Each landing is
        // three blocks deep, with broad usable tops and one clear side lane.
        // Narrow arenas retain 3-wide platforms. Wide arenas allow zigzags.
        int padWidth=Math.max(3,Math.min(5,width-2));
        int center=(width-padWidth)/2;
        int shift=width>=9?1:0;
        for(int pad=0;pad<3;pad++){
            int lane=center;
            if(type==13)lane+=pad==1?shift:-shift;
            if(type==14)lane+=pad==1?0:shift;
            lane=Math.max(1,Math.min(width-padWidth-1,lane));
            int h=type==14&&pad==1?2:1;
            for(int z=0;z<3;z++)for(int x=0;x<padWidth;x++)for(int y=0;y<h;y++)
                out.add(new Cell(lane+x,y,(2-pad)*step+z,false));
        }
        return out;
    }
    static double spacing(double configured,double speed,int width) {
        // Time to traverse full arena at conservative 4 blocks/sec + jump margin.
        return Math.max(configured,speed*(width/4.0+1.25));
    }
}
