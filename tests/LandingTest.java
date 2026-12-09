package com.fiw.blockdash;
public final class LandingTest{
    static void expect(boolean expected,double oldY,double newY,double x,double dx){
        boolean got=Landing.top(oldY,newY,1,x,x+.6,.2,.8,0,1,0,1,dx,newY-oldY,0);
        if(expected!=got)throw new AssertionError("landing "+oldY+" "+newY+" "+x+" "+dx);
    }
    public static void main(String[] args){
        expect(true,1.3,1.02,-.5,.9); // jump clear
        expect(true,1.0,1.0,.2,-.25); // standing while wall moves
        expect(true,1.2,.98,.2,-.25); // landing tolerance
        expect(true,1.2,.9,.2,-.25); // top entry and penetration
        expect(false,.1,.1,-.5,.6); // actual side contact
        expect(false,1.1,.8,-1.2,.8); // enters horizontally after descending
        expect(false,.8,.8,.2,-.1); // side below top
        for(int w=5;w<=32;w++)for(int gap=1;gap<=3;gap++)for(int t=12;t<=14;t++){
            var cells=Course.obstacle(t,w,5,3,gap);
            if(cells.isEmpty())throw new AssertionError("empty parkour");
            for(var c:cells)if(c.push()||c.lane()<1||c.lane()>=w-1||c.depth()>Course.span(t,gap))throw new AssertionError("parkour geometry");
            int max=cells.stream().mapToInt(Course.Cell::y).max().orElseThrow();
            if(max>1)throw new AssertionError("too tall");
            int step=Course.padStep(gap);
            for(int pad=0;pad<3;pad++){
                int depth=pad*step;
                int count=0;
                for(var c:cells)if(c.depth()==depth&&c.y()==0)count++;
                if(count<3)throw new AssertionError("landing narrower than 3");
                for(int d=depth;d<depth+3;d++){
                    int n=0;for(var c:cells)if(c.depth()==d&&c.y()==0)n++;
                    if(n!=count)throw new AssertionError("landing not continuous");
                }
            }
        }
        for(int w=5;w<=32;w++)for(int h=4;h<=8;h++)for(int g=2;g<w;g++){
            var cells=Course.obstacle(15,w,h,g,2);
            if(cells.isEmpty())throw new AssertionError("empty raised opening");
            int run=0;boolean free=false;
            for(int x=0;x<w;x++){
                boolean occupied=false;
                for(var c:cells)if(c.lane()==x)occupied=true;
                run=occupied?0:run+1;free|=run>=2;
            }
            if(!free)throw new AssertionError("no ground bypass");
        }
        int[] expected={0,6,12,2,13,15,14,16};
        for(int i=0;i<expected.length;i++)if(Course.design(4,i)!=expected[i])throw new AssertionError("test course order");
        for(int w=5;w<=32;w++){
            var bars=Course.obstacle(16,w,5,3,1);
            if(bars.size()!=w*2||bars.stream().anyMatch(c->c.y()!=0||!c.push()||(c.depth()!=0&&c.depth()!=6)))throw new AssertionError("double hurdle");
        }
        System.out.println("PASS: top/side classification, wider moving parkour, jump openings, fixed test course, double hurdles");
    }
}
