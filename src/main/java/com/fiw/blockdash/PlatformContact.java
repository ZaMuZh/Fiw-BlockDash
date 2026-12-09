package com.fiw.blockdash;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Resolve only actual side penetration. Standing on the top never carries the player. */
final class PlatformContact {
    record Interval(double low,double high){}
    static double separate(double center,double previous,double movement,List<Interval> forbidden){
        if(forbidden.isEmpty())return 0;
        List<Interval> intervals=new ArrayList<>(forbidden);
        intervals.sort(Comparator.comparingDouble(Interval::low));
        double lo=intervals.get(0).low(),hi=intervals.get(0).high();
        for(int i=1;i<=intervals.size();i++){
            if(i<intervals.size()&&intervals.get(i).low()<=hi+1e-8){
                hi=Math.max(hi,intervals.get(i).high());
                continue;
            }
            if(center>lo+1e-8&&center<hi-1e-8){
                // If the player was outside the moving solid on the previous tick,
                // preserve that side. Otherwise choose the shortest exit.
                if(previous>=hi-movement-1e-7)return hi-center;
                if(previous<=lo-movement+1e-7)return lo-center;
                return hi-center<=center-lo?hi-center:lo-center;
            }
            if(i<intervals.size()){lo=intervals.get(i).low();hi=intervals.get(i).high();}
        }
        return 0;
    }
    static boolean canCatchLip(double priorFeet,double feet,double top,boolean wasAirborne){
        double missing=top-feet;
        return wasAirborne&&feet>priorFeet+0.001&&missing>0&&missing<=0.14&&priorFeet>=top-0.40;
    }
    static boolean canRecoverLanding(double priorFeet,double feet,double top,boolean crossesTop,boolean supportedBefore){
        double missing=top-feet;
        return missing>0&&missing<=0.42&&priorFeet>=top-0.025&&(crossesTop||supportedBefore);
    }
    static boolean overlaps(double amin,double amax,double bmin,double bmax){
        return amin<bmax-1e-7&&amax>bmin+1e-7;
    }
}
