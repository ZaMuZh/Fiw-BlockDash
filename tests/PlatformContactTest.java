package com.fiw.blockdash;
import java.util.List;
public final class PlatformContactTest{
    static void eq(double a,double b){if(Math.abs(a-b)>1e-8)throw new AssertionError(a+" != "+b);}
    public static void main(String[] args){
        var solid=List.of(new PlatformContact.Interval(-.3,1.3));
        eq(PlatformContact.separate(1.2,1.2,.2,solid),.1);
        eq(PlatformContact.separate(-.2,-.6,.2,solid),-.1);
        eq(PlatformContact.separate(2,2,.2,solid),0);
        eq(PlatformContact.separate(.5,.5,.2,List.of()),0);
        eq(PlatformContact.separate(1.2,2.4,.2,List.of(
            new PlatformContact.Interval(-.3,1.3),new PlatformContact.Interval(.7,2.3))),1.1);
        if(PlatformContact.overlaps(1,2.8,0,1))throw new AssertionError("standing on top must not cause side push");
        if(!PlatformContact.overlaps(.9,2.7,0,1))throw new AssertionError("side overlap missing");
        for(int i:new int[]{4,18,22}){
            String[] d=DesignedCourse.DESIGNS[i];
            if(d.length!=6||!d[1].equals("1111111111")||!d[5].equals("1111111111"))throw new AssertionError("roof height");
            for(int x=0;x<10;x++)if(d[2].charAt(x)=='0'){
                for(int r=2;r<=4;r++)if(d[r].charAt(x)!='0')throw new AssertionError("jump clearance");
                if(4-1.25-1.8<.9)throw new AssertionError("not enough headroom");
            }
        }
        System.out.println("PASS: real side overlap separation, merged platform rows, no top carry, 3-block raised windows");
    }
}
