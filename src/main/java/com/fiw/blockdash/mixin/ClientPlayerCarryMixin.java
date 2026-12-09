package com.fiw.blockdash.mixin;
import com.fiw.blockdash.WallCollision;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.decoration.DisplayEntity;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Only the controlling client adds the translation of its previous support.
 * The server sees that displacement in the normal movement packet; do not
 * apply a second displacement server-side or inject extra knockback.
 */
@Mixin(ClientPlayerEntity.class)
public abstract class ClientPlayerCarryMixin {
    @Unique private DisplayEntity.BlockDisplayEntity fiw$support;
    @Unique private Vec3d fiw$supportPos;
    @Unique private int fiw$lastTick=Integer.MIN_VALUE;

    @ModifyVariable(method="move(Lnet/minecraft/entity/MovementType;Lnet/minecraft/util/math/Vec3d;)V",at=@At("HEAD"),argsOnly=true,ordinal=0)
    private Vec3d fiw$carry(Vec3d movement){
        ClientPlayerEntity p=(ClientPlayerEntity)(Object)this;
        if(p.age==fiw$lastTick)return movement;
        fiw$lastTick=p.age;
        if(p.isSpectator()||p.getAbilities().flying||p.hasVehicle()||movement.y>0.08){
            fiw$support=null;fiw$supportPos=null;return movement;
        }
        Vec3d carry=Vec3d.ZERO;
        if(fiw$support!=null&&fiw$supportPos!=null&&!fiw$support.isRemoved()
            &&fiw$support.getWorld()==p.getWorld()
            &&WallCollision.supports(p.getBoundingBox(),WallCollision.cube(fiw$supportPos))){
            Vec3d d=fiw$support.getPos().subtract(fiw$supportPos);
            if(Math.abs(d.y)<0.01&&d.horizontalLengthSquared()<=0.85*0.85)
                carry=new Vec3d(d.x,0,d.z);
        }
        // Keep the previous tile when its movement is about to be applied,
        // otherwise select the top face that is currently under the feet.
        DisplayEntity.BlockDisplayEntity next=carry.lengthSquared()>1e-10?fiw$support:WallCollision.support(p);
        fiw$support=next;fiw$supportPos=next==null?null:next.getPos();
        return movement.add(carry);
    }
}
