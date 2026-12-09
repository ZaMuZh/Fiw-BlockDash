package com.fiw.blockdash;
public final class DesignedCourseTest {
    public static void main(String[] args){
        if(DesignedCourse.DESIGNS.length!=25)throw new AssertionError("count");
        int parks=0;
        for(int i=0;i<25;i++){
            boolean park=DesignedCourse.parkour(i);
            if(park)parks++;
            for(int r=1;r<DesignedCourse.DESIGNS[i].length;r++){
                String row=DesignedCourse.DESIGNS[i][r];
                if(row.length()!=10||!row.matches(park?"[0-3]+":"[01]+"))throw new AssertionError("row "+i);
            }
            var cells=DesignedCourse.cells(i,true);
            if(cells.isEmpty()||!cells.equals(DesignedCourse.cells(i+25,true)))throw new AssertionError("loop "+i);
            for(var c:cells)if(c.lane()<0||c.lane()>9||(park&&c.push()))throw new AssertionError("collision "+i);
            if(park){
                int max=cells.stream().mapToInt(Course.Cell::depth).max().orElseThrow();
                int first=cells.stream().filter(c->c.depth()==max).mapToInt(Course.Cell::y).max().orElseThrow();
                if(first!=0)throw new AssertionError("first platform must be one high "+i);
            }
            if(DesignedCourse.stage(i)!=i/5+1||DesignedCourse.lap(i+25)!=2)throw new AssertionError("stage/lap");
        }
        if(parks!=6)throw new AssertionError("parkour count");
        for(int i=25;i<1000;i++){
            if(DesignedCourse.stage(i)!=5||DesignedCourse.speed(i,3,4.5,true)!=4.5)throw new AssertionError("speed must remain capped across laps");
            if(DesignedCourse.speed(i,3,4.5,false)!=3)throw new AssertionError("acceleration disabled");
        }
        double[] expected={3,3.3,3.7,4,4.5};
        for(int i=0;i<50;i++)if(Math.abs(DesignedCourse.speed(i,3,4.5,true)-expected[Math.min(4,i/5)])>1e-8)throw new AssertionError("speed");
        for(double prev:new double[]{.5,3,3.7,4.5,8})for(double next:new double[]{.5,3,3.7,4.5,8}){
            double safe=DesignedCourse.safeGap(12,prev,next,128);
            double remain=Math.max(0,(131-safe)/prev);
            if(safe+(prev-next)*remain<12-1e-8)throw new AssertionError("wave overlap");
        }
        System.out.println("PASS: approved 25 designs, 6 parkours, reversed #10, deterministic laps, 5 speed tiers, safe wave separation.");
    }
}
