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
    static final Map<MicroEntity,Mesh> CACHE=new WeakHashMap<>();
    @Override public void onInitializeClient(){
        BlockEntityRendererFactories.register(MiniWorld.MICRO_TYPE,Renderer::new);
        ColorProviderRegistry.ITEM.register((stack,tint)->tint==0?0xFF62E4DA:0xFFFFFFFF,MiniWorld.SHRINK);
        ColorProviderRegistry.ITEM.register((stack,tint)->tint==0?0xFFF9B74C:0xFFFFFFFF,MiniWorld.GROW);
        ResourceManagerHelper.get(ResourceType.CLIENT_RESOURCES).registerReloadListener(new SimpleSynchronousResourceReloadListener(){
            @Override public Identifier getFabricId(){return MiniWorld.id("mesh_cache");}
            @Override public void reload(ResourceManager manager){CACHE.clear();}
        });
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
    record Quad(BakedQuad quad,float red,float green,float blue){}
    record Mesh(long revision,Map<RenderLayer,List<Quad>> layers){}
    static Mesh bake(MicroEntity entity){
        MinecraftClient client=MinecraftClient.getInstance();
        var renderer=client.getBlockRenderManager();
        Map<RenderLayer,List<Quad>> groups=new LinkedHashMap<>();
        Random random=Random.create(42L);
        for(var cell:entity.cells.entrySet()){
            int i=cell.getKey();BlockState state=cell.getValue();
            var model=renderer.getModel(state);
            RenderLayer layer=RenderLayers.getEntityBlockLayer(state,false);
            List<Quad> output=groups.computeIfAbsent(layer,k->new ArrayList<>());
            for(Direction dir:Direction.values()){
                BlockState neighbor=entity.cells.get(Grid.adjacent(i,dir.getOffsetX(),dir.getOffsetY(),dir.getOffsetZ()));
                if(neighbor!=null&&MicroShapes.full(neighbor)&&(neighbor.isOpaque()||state.isSideInvisible(neighbor,dir)))continue;
                random.setSeed(42L);
                for(BakedQuad q:model.getQuads(state,dir,random))output.add(transform(entity,state,i,q));
            }
            random.setSeed(42L);
            for(BakedQuad q:model.getQuads(state,null,random))output.add(transform(entity,state,i,q));
        }
        return new Mesh(entity.revision,groups);
    }
    static Quad transform(MicroEntity entity,BlockState state,int i,BakedQuad q){
        int[] data=q.getVertexData().clone();int stride=data.length/4;
        for(int v=0;v<4;v++){
            int o=v*stride;
            data[o]=Float.floatToRawIntBits((Grid.x(i)+Float.intBitsToFloat(data[o]))*(float)Grid.STEP);
            data[o+1]=Float.floatToRawIntBits((Grid.y(i)+Float.intBitsToFloat(data[o+1]))*(float)Grid.STEP);
            data[o+2]=Float.floatToRawIntBits((Grid.z(i)+Float.intBitsToFloat(data[o+2]))*(float)Grid.STEP);
        }
        int tint=q.hasColor()?MinecraftClient.getInstance().getBlockColors().getColor(state,entity.getWorld(),entity.getPos(),q.getColorIndex()):0xffffff;
        float shade=q.hasShade()?switch(q.getFace()){case DOWN->.5f;case NORTH,SOUTH->.8f;case WEST,EAST->.6f;default->1f;}:1f;
        return new Quad(new BakedQuad(data,q.getColorIndex(),q.getFace(),q.getSprite(),q.hasShade()),
            ((tint>>16)&255)/255f*shade,((tint>>8)&255)/255f*shade,(tint&255)/255f*shade);
    }
    static final class Renderer implements BlockEntityRenderer<MicroEntity>{
        Renderer(BlockEntityRendererFactory.Context context){}
        @Override public void render(MicroEntity e,float tickDelta,MatrixStack matrices,VertexConsumerProvider vertices,int light,int overlay){
            Mesh mesh=CACHE.get(e);
            if(mesh==null||mesh.revision()!=e.revision){mesh=bake(e);CACHE.put(e,mesh);}
            MatrixStack.Entry entry=matrices.peek();
            for(var layer:mesh.layers().entrySet()){
                VertexConsumer consumer=vertices.getBuffer(layer.getKey());
                for(Quad q:layer.getValue())consumer.quad(entry,q.quad,q.red,q.green,q.blue,1f,light,overlay);
            }
        }
    }
}
