package com.fiw.blockdash;
final class Sweep{
    static boolean intersects(double[] amin,double[] amax,double[] bmin,double[] bmax,double[] v){
        double enter=0,exit=1;
        for(int i=0;i<3;i++){
            if(Math.abs(v[i])<1e-10){
                if(amax[i]<=bmin[i]+1e-8||amin[i]>=bmax[i]-1e-8)return false;
                continue;
            }
            double a=(bmin[i]-amax[i])/v[i],b=(bmax[i]-amin[i])/v[i];
            enter=Math.max(enter,Math.min(a,b));exit=Math.min(exit,Math.max(a,b));
            if(exit<=enter+1e-8)return false;
        }
        return exit>0&&enter<1;
    }
}
