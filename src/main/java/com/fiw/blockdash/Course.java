package com.fiw.blockdash;

/** Pure geometry, independent of Minecraft, exercised in CI. */
final class Course {
    static final int[][] ROUTES = {
        {0,1,2,6,3,12,5,7,8,2,13,10,1,11,14,15},
        {2,8,1,9,6,13,7,3,10,0,12,5,6,2,14,15},
        {0,10,1,6,2,12,8,5,9,4,13,6,3,2,15,14}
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
    record Cell(int lane,int y,int depth,boolean push){}
    static java.util.List<Cell> cells(boolean[][] p){
        java.util.List<Cell> out=new java.util.ArrayList<>();
        for(int y=0;y<p.length;y++)for(int x=0;x<p[y].length;x++)if(p[y][x])out.add(new Cell(x,y,0,true));
        return out;
    }
    static int span(int type,int gap){return type>=12&&type<=14?2*(2+Math.min(2,Math.max(1,gap)))+1:0;}
    static double extraSpacing(int lastSpan,int nextSpan){return Math.max(lastSpan,nextSpan);}
    static java.util.List<Cell> obstacle(int type,int width,int height,int gap,int jumpGap){
        if(type<12)return cells(pattern(type,width,height,gap));
        if(type==15){
            // A jump-through window: one block sill, three clear blocks above,
            // plus a normal ground-level passage to the side.
            int opening=Math.max(2,Math.min(width-3,gap));
            int left=width-opening;
            boolean[][] p=new boolean[Math.max(4,height)][width];
            for(int y=0;y<p.length;y++)for(int x=0;x<width;x++)
                p[y][x]=x<left && (x==0||x==left-1||y==0||y>=4);
            return cells(p);
        }
        java.util.List<Cell> out=new java.util.ArrayList<>();
        int step=2+Math.min(2,Math.max(1,jumpGap));
        // Three two-block-deep landing pads. The foremost is one block tall;
        // the next can be one block higher, never an impossible two-block rise.
        // Leave at least one unobstructed floor lane on either side.
        int center=(width-2)/2;
        for(int pad=0;pad<3;pad++){
            int lane=Math.max(1,Math.min(width-3,center+(type==13?(pad%2):type==14?-(pad%2):0)));
            int h=(type==14&&pad==1)?2:1;
            for(int z=0;z<2;z++)for(int x=0;x<2;x++)for(int y=0;y<h;y++)
                out.add(new Cell(lane+x,y,(2-pad)*step+z,false));
        }
        return out;
    }
    static double spacing(double configured,double speed,int width) {
        // Time to traverse full arena at conservative 4 blocks/sec + jump margin.
        return Math.max(configured,speed*(width/4.0+1.25));
    }
}
