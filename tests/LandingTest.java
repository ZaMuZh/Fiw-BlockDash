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
        }
        System.out.println("PASS: top/side classification and moving platform geometry");
    }
}
