package com.fiw.miniworld;
import java.util.*;
import net.minecraft.block.*;
import net.minecraft.util.math.*;
import net.minecraft.util.shape.*;
import net.minecraft.world.EmptyBlockView;

/** Exact 1/16 subdivisions of microcells. Allocate only coordinates actually in use. */
final class MicroShapes {
    private static final Map<BlockState,List<Box>> COLLISION=new HashMap<>(), OUTLINE=new HashMap<>();
    private static final Map<BlockState,Boolean> FULL=new HashMap<>();
    static synchronized boolean full(BlockState s){
        return FULL.computeIfAbsent(s,k->k.isFullCube(EmptyBlockView.INSTANCE,BlockPos.ORIGIN));
    }
    static synchronized List<Box> boxes(BlockState s,boolean outline){
        return (outline?OUTLINE:COLLISION).computeIfAbsent(s,k->List.copyOf(
            (outline?k.getOutlineShape(EmptyBlockView.INSTANCE,BlockPos.ORIGIN):
                     k.getCollisionShape(EmptyBlockView.INSTANCE,BlockPos.ORIGIN)).getBoundingBoxes()));
    }
    record Part(int x0,int y0,int z0,int x1,int y1,int z1){}
    static VoxelShape build(Map<Integer,BlockState> cells,boolean outline){
        if(cells.isEmpty())return VoxelShapes.empty();
        // Full cubes use 64^3 or smaller; stairs and doors add only needed
        // split coordinates. No full 1024^3 voxel grid.
        List<Part> parts=new ArrayList<>(cells.size());
        BitSet xs=new BitSet(1025),ys=new BitSet(1025),zs=new BitSet(1025);
        for(var entry:cells.entrySet()){
            int i=entry.getKey(),x=Grid.x(i)*16,y=Grid.y(i)*16,z=Grid.z(i)*16;
            for(Box b:boxes(entry.getValue(),outline)){
                int x0=x+q(b.minX),y0=y+q(b.minY),z0=z+q(b.minZ),x1=x+q(b.maxX),y1=y+q(b.maxY),z1=z+q(b.maxZ);
                if(x0>=x1||y0>=y1||z0>=z1)continue;
                parts.add(new Part(x0,y0,z0,x1,y1,z1));
                xs.set(x0);xs.set(x1);ys.set(y0);ys.set(y1);zs.set(z0);zs.set(z1);
            }
        }
        if(parts.isEmpty())return VoxelShapes.empty();
        int[] xi=xs.stream().toArray(),yi=ys.stream().toArray(),zi=zs.stream().toArray();
        int[] xx=indices(xi),yy=indices(yi),zz=indices(zi);
        BitSetVoxelSet set=new BitSetVoxelSet(xi.length-1,yi.length-1,zi.length-1);
        for(Part p:parts)for(int x=xx[p.x0];x<xx[p.x1];x++)for(int y=yy[p.y0];y<yy[p.y1];y++)for(int z=zz[p.z0];z<zz[p.z1];z++)set.set(x,y,z);
        return new CachedShape(set,coords(xi),coords(yi),coords(zi));
    }
    private static int q(double v){return Math.max(0,Math.min(16,(int)Math.round(v*16)));}
    private static int[] indices(int[] a){int[] r=new int[1025];for(int i=0;i<a.length;i++)r[a[i]]=i;return r;}
    private static double[] coords(int[] a){double[] d=new double[a.length];for(int i=0;i<a.length;i++)d[i]=a[i]/1024.0;return d;}
    static final class CachedShape extends ArrayVoxelShape{
        private List<Box> cache;
        CachedShape(VoxelSet set,double[] x,double[] y,double[] z){super(set,x,y,z);}
        @Override public List<Box> getBoundingBoxes(){
            if(cache==null)cache=List.copyOf(super.getBoundingBoxes());
            return cache;
        }
    }
}
