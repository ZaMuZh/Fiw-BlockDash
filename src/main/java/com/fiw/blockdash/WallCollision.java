package com.fiw.blockdash;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.DisplayEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.World;

public final class WallCollision {
    public static final String NAME="fiw_blockdash_collision_310";
    public static final String PLATFORM="fiw_blockdash_platform_320";
    private WallCollision(){}
    public static List<VoxelShape> append(Entity entity,Vec3d movement,Box box,World world,List<VoxelShape> original){
        if(!(entity instanceof LivingEntity)||entity.isSpectator())return original;
        Box search=box.stretch(movement).expand(1.1);
        // Display entities have no vanilla physical bounding box. Query a region
        // padded beyond every cube origin and derive the cube from its real position.
        List<DisplayEntity.BlockDisplayEntity> blocks=world.getEntitiesByClass(
            DisplayEntity.BlockDisplayEntity.class,search,e->e.hasCustomName()&&(NAME.equals(e.getCustomName().getString())||PLATFORM.equals(e.getCustomName().getString())));
        if(blocks.isEmpty())return original;
        List<VoxelShape> out=new ArrayList<>(original);
        for(DisplayEntity.BlockDisplayEntity e:blocks){
            double x=e.getX(),y=e.getY(),z=e.getZ();
            Box cube=new Box(x,y,z,x+1,y+1,z+1);
            if(search.intersects(cube))out.add(VoxelShapes.cuboid(cube));
        }
        return out;
    }
    static boolean horizontalOverlap(Box a,Box b){
        return a.maxX>b.minX+1e-7&&a.minX<b.maxX-1e-7&&a.maxZ>b.minZ+1e-7&&a.minZ<b.maxZ-1e-7;
    }
    static boolean topContact(Box prior,Box current,Box oldTile,Box newTile,Vec3d relative){
        return Landing.top(prior.minY,current.minY,oldTile.maxY,
            prior.minX,prior.maxX,prior.minZ,prior.maxZ,
            oldTile.minX,oldTile.maxX,oldTile.minZ,oldTile.maxZ,
            relative.x,relative.y,relative.z);
    }
    // Continuous AABB collision with relative motion; no false collision from
    // the diagonal union of two player boxes and no tunneling between ticks.
    static boolean swept(Box a,Box b,Vec3d v){
        double[] amin={a.minX,a.minY,a.minZ},amax={a.maxX,a.maxY,a.maxZ};
        double[] bmin={b.minX,b.minY,b.minZ},bmax={b.maxX,b.maxY,b.maxZ};
        double[] velocity={v.x,v.y,v.z};
        return Sweep.intersects(amin,amax,bmin,bmax,velocity);
    }
}
