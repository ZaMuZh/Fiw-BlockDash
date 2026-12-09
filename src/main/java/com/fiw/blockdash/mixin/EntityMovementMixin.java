package com.fiw.blockdash.mixin;

import java.util.List;
import com.fiw.blockdash.WallCollision;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class EntityMovementMixin {
    @Unique private static final ThreadLocal<Boolean> fiw$guard=ThreadLocal.withInitial(()->false);
    @Inject(method="adjustMovementForCollisions(Lnet/minecraft/entity/Entity;Lnet/minecraft/util/math/Vec3d;Lnet/minecraft/util/math/Box;Lnet/minecraft/world/World;Ljava/util/List;)Lnet/minecraft/util/math/Vec3d;",at=@At("HEAD"),cancellable=true)
    private static void fiw$solidWalls(Entity entity,Vec3d movement,Box bounds,World world,List<VoxelShape> collisions,CallbackInfoReturnable<Vec3d> cir){
        if(fiw$guard.get())return;
        List<VoxelShape> combined=WallCollision.append(entity,movement,bounds,world,collisions);
        if(combined==collisions)return;
        fiw$guard.set(true);
        try{
            cir.setReturnValue(Entity.adjustMovementForCollisions(entity,movement,bounds,world,combined));
        }finally{fiw$guard.remove();}
    }
}
