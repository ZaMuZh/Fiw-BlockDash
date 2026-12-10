package com.fiw.miniworld;
import java.util.*;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.renderer.v1.RendererAccess;
import net.fabricmc.fabric.api.renderer.v1.material.*;
import net.fabricmc.fabric.api.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.renderer.v1.model.ForwardingBakedModel;
import net.fabricmc.fabric.api.renderer.v1.render.RenderContext;
import net.fabricmc.fabric.api.blockview.v2.FabricBlockView;
import net.fabricmc.fabric.api.util.TriState;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.model.*;
import net.minecraft.util.math.*;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.BlockRenderView;

final class MicroChunkModel extends ForwardingBakedModel {
    MicroChunkModel(BakedModel wrapped){super(wrapped);}
    @Override public boolean isVanillaAdapter(){return false;}
    @Override public boolean useAmbientOcclusion(){return false;}
    @SuppressWarnings("unchecked")
    private static Map<Integer,BlockState> data(BlockRenderView world,BlockPos pos){
        Object obj=((FabricBlockView)world).getBlockEntityRenderData(pos);
        return obj instanceof Map<?,?> m?(Map<Integer,BlockState>)m:Map.of();
    }
    @Override public void emitBlockQuads(BlockRenderView world,BlockState container,BlockPos pos,Supplier<Random> randomSupplier,RenderContext context){
        Map<Integer,BlockState> cells=data(world,pos);
        if(cells.isEmpty())return;
        var renderer=RendererAccess.INSTANCE.getRenderer();
        if(renderer==null)return;
        var client=MinecraftClient.getInstance();
        var models=client.getBlockRenderManager();
        QuadEmitter emitter=context.getEmitter();
        Random random=Random.create(42L);
        Map<BlockState,RenderMaterial> materials=new HashMap<>();
        Map<BlockState,BakedModel> modelCache=new HashMap<>();
        // Neighbours are immutable chunk render attachments. Culling across
        // host boundaries keeps broad walls and floors free of hidden faces.
        EnumMap<Direction,Map<Integer,BlockState>> adjacent=new EnumMap<>(Direction.class);
        EnumMap<Direction,Boolean> opaque=new EnumMap<>(Direction.class);
        for(Direction d:Direction.values()){
            BlockPos neighbor=pos.offset(d);
            BlockState s=world.getBlockState(neighbor);
            adjacent.put(d,s.isOf(MiniWorld.MICRO)?data(world,neighbor):Map.of());
            opaque.put(d,!s.isOf(MiniWorld.MICRO)&&s.isOpaqueFullCube(world,neighbor));
        }
        for(var cell:cells.entrySet()){
            int i=cell.getKey();BlockState state=cell.getValue();
            BakedModel model=modelCache.computeIfAbsent(state,models::getModel);
            RenderMaterial material=materials.computeIfAbsent(state,s->renderer.materialFinder()
                .blendMode(BlendMode.fromRenderLayer(RenderLayers.getBlockLayer(s)))
                .ambientOcclusion(TriState.FALSE).disableColorIndex(true)
                .emissive(s.getLuminance()>0).find());
            for(Direction dir:Direction.values()){
                int n=Grid.adjacent(i,dir.getOffsetX(),dir.getOffsetY(),dir.getOffsetZ());
                BlockState neighbor;
                if(n>=0)neighbor=cells.get(n);
                else{
                    if(opaque.get(dir))continue;
                    n=Grid.index(Math.floorMod(Grid.x(i)+dir.getOffsetX(),64),
                        Math.floorMod(Grid.y(i)+dir.getOffsetY(),64),Math.floorMod(Grid.z(i)+dir.getOffsetZ(),64));
                    neighbor=adjacent.get(dir).get(n);
                }
                if(neighbor!=null&&MicroShapes.full(neighbor)&&(neighbor.isOpaque()||state.isSideInvisible(neighbor,dir)))continue;
                random.setSeed(42L);
                for(BakedQuad quad:model.getQuads(state,dir,random))emit(emitter,quad,material,state,i,world,pos);
            }
            random.setSeed(42L);
            for(BakedQuad quad:model.getQuads(state,null,random))emit(emitter,quad,material,state,i,world,pos);
        }
    }
    private static void emit(QuadEmitter e,BakedQuad quad,RenderMaterial material,BlockState state,int i,BlockRenderView world,BlockPos pos){
        e.fromVanilla(quad,material,null);
        int tint=quad.hasColor()?MinecraftClient.getInstance().getBlockColors().getColor(state,world,pos,quad.getColorIndex()):0xffffff;
        tint=0xff000000|(tint&0xffffff);
        for(int v=0;v<4;v++){
            e.pos(v,(Grid.x(i)+e.x(v))/64f,(Grid.y(i)+e.y(v))/64f,(Grid.z(i)+e.z(v))/64f);
            e.color(v,tint);
        }
        e.colorIndex(-1);
        e.emit();
    }
}
