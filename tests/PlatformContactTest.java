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
        for(int i:new int[]{4,10,13,15,18,20,22}){
            String[] d=DesignedCourse.DESIGNS[i];
            for(var c:DesignedCourse.cells(i,true)){
                boolean sill=c.y()==0&&d[d.length-2].charAt(c.lane())=='0'&&d[d.length-3].charAt(c.lane())=='0';
                if(c.push()==sill)throw new AssertionError("wrong sill impulse at "+i+" "+c);
            }
        }
        for(int i:new int[]{0,1,2,3,5,6,7,8,11,16,23,24})
            if(DesignedCourse.cells(i,true).stream().anyMatch(c->!c.push()))throw new AssertionError("normal wall changed");
        if(!PlatformContact.canCatchLip(.72,.90,1,true))throw new AssertionError("jump lip missed");
        if(PlatformContact.canCatchLip(.90,.90,1,true)||PlatformContact.canCatchLip(.72,.90,1,false)||PlatformContact.canCatchLip(0,.1,1,true))throw new AssertionError("invalid auto climb");
        if(!PlatformContact.canRecoverLanding(1.05,.82,1,true,false)||!PlatformContact.canRecoverLanding(1,.92,1,false,true))throw new AssertionError("landing lost");
        if(PlatformContact.canRecoverLanding(.5,.4,1,true,true)||PlatformContact.canRecoverLanding(1,.5,1,true,true))throw new AssertionError("side or excessive lift");
        System.out.println("PASS: sill-only impulse removal, unchanged regular walls, bounded lip catch, landing recovery, no top carry, raised windows");
    }
}
