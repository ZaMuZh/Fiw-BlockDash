package com.fiw.blockdash;
public class CourseTest {
    public static void main(String[] args) {
        int count=0;
        for(int w=5;w<=32;w++) for(int h=4;h<=8;h++) for(int g=2;g<w;g++) for(int t=0;t<12;t++){
            boolean[][] p=Course.pattern(t,w,h,g);
            if(!Course.hasSafePassage(p)) throw new AssertionError("Blocked pattern "+t+" "+w+" "+h+" "+g);
            if(p.length==1 && t!=6 && t!=7) throw new AssertionError("Unexpected hurdle");
            boolean solid=false;
            for(boolean[] row:p) for(boolean cell:row) solid|=cell;
            if(!solid) throw new AssertionError("Empty wall");
            count++;
        }
        for(int r=1;r<=3;r++) for(int i=0;i<100;i++)
            if(Course.design(r,i)!=Course.design(r,i+16)) throw new AssertionError("Not deterministic");
        if(Course.spacing(6,8,32)<74) throw new AssertionError("Spacing too small");
        System.out.println("PASS: "+count+" wall geometries, 3 deterministic courses and spacing.");
    }
}
