package com.fiw.miniworld;
import java.util.*;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.*;
import net.minecraft.client.render.block.entity.*;
import net.minecraft.client.render.model.BakedQuad;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.resource.*;
import net.minecraft.util.Identifier;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.*;
import net.minecraft.util.math.*;
import net.minecraft.util.math.random.Random;
public final class MiniWorldClient implements ClientModInitializer {

    @Override public void onInitializeClient(){
        // Use the ordinary chunk mesh pipeline, including Sodium's FRAPI
        // implementation. The terrain mesh is uploaded only on rebuild.
        net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin.register(ctx->
            ctx.modifyModelAfterBake().register((model,context)->
                context.topLevelId()!=null&&context.topLevelId().id().equals(MiniWorld.id("micro_container"))&&model!=null
                    ?new MicroChunkModel(model):model));
        ColorProviderRegistry.ITEM.register((stack,tint)->tint==0?0xFF62E4DA:0xFFFFFFFF,MiniWorld.SHRINK);
        ColorProviderRegistry.ITEM.register((stack,tint)->tint==0?0xFFF9B74C:0xFFFFFFFF,MiniWorld.GROW);
        // Do not outline every cell in the container each frame.
        WorldRenderEvents.BLOCK_OUTLINE.register((ctx,outline)->{
            MinecraftClient client=MinecraftClient.getInstance();
            if(client.player==null||client.world==null||!(client.crosshairTarget instanceof BlockHitResult hit)
                ||!client.world.getBlockState(hit.getBlockPos()).isOf(MiniWorld.MICRO))return true;
            if(ctx.matrixStack()==null||ctx.consumers()==null)return false;
            MiniWorld.Cell c=MiniWorld.Cell.from(hit.getPos(),hit.getSide(),false);
            if(c.state(client.world)==null)return false;
            Vec3d cam=ctx.camera().getPos();
            WorldRenderer.drawBox(ctx.matrixStack(),ctx.consumers().getBuffer(RenderLayer.getLines()),
                c.box().offset(-cam.x,-cam.y,-cam.z).expand(.00005),0f,0f,0f,.65f);
            return false;
        });
    }
    public static boolean attack(MinecraftClient client){
        if(client.player==null||client.world==null||!MiniWorld.tiny(client.player)||client.player.isSpectator())return false;
        if(!(client.crosshairTarget instanceof BlockHitResult hit)||hit.getType()!=HitResult.Type.BLOCK)return false;
        if(client.world.getBlockState(hit.getBlockPos()).isOf(MiniWorld.MICRO)&&client.player.isCreative()){
            MiniWorld.Cell c=MiniWorld.Cell.from(hit.getPos(),hit.getSide(),false);
            if(c.host().equals(hit.getBlockPos())&&c.state(client.world)!=null&&ClientPlayNetworking.canSend(MicroBreak.ID)){
                ClientPlayNetworking.send(new MicroBreak(c.host(),c.index()));
                client.player.swingHand(Hand.MAIN_HAND);
            }
        }
        return true;
    }
}
