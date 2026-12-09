package com.fiw.blockdash;
public final class SweepTest{
    static void expect(boolean wanted,double[] min,double[] max,double[] vel){
        boolean got=Sweep.intersects(min,max,new double[]{0,0,0},new double[]{1,1,1},vel);
        if(got!=wanted)throw new AssertionError("sweep expected "+wanted+" got "+got);
    }
    public static void main(String[] args){
        expect(true,new double[]{1.1,0,0.2},new double[]{1.7,1.8,0.8},new double[]{-.3,0,0});
        expect(true,new double[]{-3,0,.2},new double[]{-2.4,1.8,.8},new double[]{5,0,0});
        expect(false,new double[]{-3,1,.2},new double[]{-2.4,2.8,.8},new double[]{5,0,0});
        expect(false,new double[]{-3,0,1.2},new double[]{-2.4,1.8,1.8},new double[]{5,0,0});
        expect(false,new double[]{1,0,.2},new double[]{1.6,1.8,.8},new double[]{.3,0,0});
        expect(true,new double[]{1,0,.2},new double[]{1.6,1.8,.8},new double[]{-.3,0,0});
        System.out.println("PASS: sweep, tunneling, jump, openings, contact direction");
    }
}
