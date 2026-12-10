package com.fiw.miniworld.mixin;
import com.fiw.miniworld.*;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(MinecraftClient.class)
abstract class MinecraftClientMixin {
    @Inject(method="doAttack",at=@At("HEAD"),cancellable=true)
    private void fiw$click(CallbackInfoReturnable<Boolean> cir){
        if(MiniWorldClient.attack((MinecraftClient)(Object)this))cir.setReturnValue(true);
    }
    @Inject(method="handleBlockBreaking",at=@At("HEAD"),cancellable=true)
    private void fiw$held(boolean breaking,CallbackInfo ci){
        MinecraftClient c=(MinecraftClient)(Object)this;
        if(breaking&&c.player!=null&&MiniWorld.tiny(c.player))ci.cancel();
    }
}
