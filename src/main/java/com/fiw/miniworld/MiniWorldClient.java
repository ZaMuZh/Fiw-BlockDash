package com.fiw.miniworld;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.*;
import net.minecraft.client.util.math.MatrixStack;
public final class MiniWorldClient implements ClientModInitializer {
    @Override public void onInitializeClient(){
        BlockEntityRendererFactories.register(MiniWorld.MICRO_TYPE,Renderer::new);
        ColorProviderRegistry.ITEM.register((stack,tint)->tint==0?0xFF62E4DA:0xFFFFFFFF,MiniWorld.SHRINK);
        ColorProviderRegistry.ITEM.register((stack,tint)->tint==0?0xFFF9B74C:0xFFFFFFFF,MiniWorld.GROW);
    }
    static final class Renderer implements BlockEntityRenderer<MicroEntity>{
        Renderer(BlockEntityRendererFactory.Context context){}
        @Override public void render(MicroEntity e,float tickDelta,MatrixStack matrices,VertexConsumerProvider vertices,int light,int overlay){
            var renderer=MinecraftClient.getInstance().getBlockRenderManager();
            for(var cell:e.visibleCells()){
                int i=cell.getKey();
                matrices.push();
                matrices.translate(Grid.x(i)*Grid.STEP,Grid.y(i)*Grid.STEP,Grid.z(i)*Grid.STEP);
                matrices.scale((float)Grid.STEP,(float)Grid.STEP,(float)Grid.STEP);
                renderer.renderBlockAsEntity(cell.getValue(),matrices,vertices,light,overlay);
                matrices.pop();
            }
        }
    }
}
