package com.fiw.miniworld.mixin;
import com.fiw.miniworld.MiniWorld;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(LivingEntity.class)
abstract class LivingEntityMixin {
    @Inject(method="isClimbing",at=@At("RETURN"),cancellable=true)
    private void fiw$microLadder(CallbackInfoReturnable<Boolean> cir){
        if(!cir.getReturnValue()&&(Object)this instanceof PlayerEntity p&&!p.isSpectator()&&MiniWorld.touchingLadder(p))cir.setReturnValue(true);
    }
}
