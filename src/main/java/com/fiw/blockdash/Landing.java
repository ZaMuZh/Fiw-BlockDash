package com.fiw.blockdash;
final class Landing{
    static boolean top(double priorFeet,double feet,double top,
        double px0,double px1,double pz0,double pz1,double bx0,double bx1,double bz0,double bz1,
        double dx,double dy,double dz){
        // A clear jump stays clear even if a past swept box touched a side.
        if(feet>=top-0.025)return true;
        if(priorFeet<top-0.025||dy>=-1e-8)return false;
        double t=Math.max(0,Math.min(1,(top-priorFeet)/dy));
        return px1+dx*t>bx0+1e-7&&px0+dx*t<bx1-1e-7
            &&pz1+dz*t>bz0+1e-7&&pz0+dz*t<bz1-1e-7;
    }
}
