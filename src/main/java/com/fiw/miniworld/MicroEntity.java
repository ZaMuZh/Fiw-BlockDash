package com.fiw.miniworld;
import java.util.*;
import net.minecraft.block.*;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.nbt.*;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.registry.*;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.*;

public final class MicroEntity extends BlockEntity {
    final Map<Integer,BlockState> cells=new HashMap<>();
    private VoxelShape cachedShape,cachedOutline;
    long revision;
    private volatile Map<Integer,BlockState> renderData=Map.of();
    @Override public Object getRenderData(){return renderData;}
    public MicroEntity(BlockPos pos,BlockState state){super(MiniWorld.MICRO_TYPE,pos,state);}
    VoxelShape shape(){if(cachedShape==null)cachedShape=MicroShapes.build(cells,false);return cachedShape;}
    VoxelShape outline(){if(cachedOutline==null)cachedOutline=MicroShapes.build(cells,true);return cachedOutline;}
    void invalidate(){
        cachedShape=null;cachedOutline=null;revision++;
        if(world==null||world.isClient)renderData=Map.copyOf(cells);
    }
    boolean replace(int i,BlockState state){if(!cells.containsKey(i))return false;cells.put(i,state);changed();return true;}
    void changed(){
        invalidate();markDirty();
        if(world instanceof ServerWorld s)s.getChunkManager().markForUpdate(pos);
    }
    boolean put(int i,BlockState state){
        if(i<0||i>=Grid.SIZE||cells.containsKey(i)||cells.size()>=Grid.LIMIT)return false;
        cells.put(i,state);changed();return true;
    }
    boolean erase(int i){if(cells.remove(i)==null)return false;changed();return true;}
    @Override protected void writeNbt(NbtCompound n,RegistryWrapper.WrapperLookup lookup){
        super.writeNbt(n,lookup);
        Map<BlockState,Integer> palette=new LinkedHashMap<>();
        NbtList states=new NbtList();
        int[] data=new int[cells.size()*2];int j=0;
        for(var e:cells.entrySet()){
            Integer id=palette.get(e.getValue());
            if(id==null){id=palette.size();palette.put(e.getValue(),id);states.add(NbtHelper.fromBlockState(e.getValue()));}
            data[j++]=e.getKey();data[j++]=id;
        }
        n.put("palette",states);n.putIntArray("cells",data);
    }
    @Override protected void readNbt(NbtCompound n,RegistryWrapper.WrapperLookup lookup){
        super.readNbt(n,lookup);
        cells.clear();
        NbtList list=n.getList("palette",NbtElement.COMPOUND_TYPE);
        List<BlockState> palette=new ArrayList<>();
        for(int i=0;i<list.size();i++)palette.add(NbtHelper.toBlockState(lookup.getWrapperOrThrow(RegistryKeys.BLOCK),list.getCompound(i)));
        int[] data=n.getIntArray("cells");
        for(int j=0;j+1<data.length&&cells.size()<Grid.LIMIT;j+=2){
            int i=data[j],p=data[j+1];
            if(i>=0&&i<Grid.SIZE&&p>=0&&p<palette.size()){
                BlockState state=palette.get(p);
                if(!state.isAir()&&!state.isOf(MiniWorld.MICRO))cells.put(i,state);
            }
        }
        invalidate();
        if(world!=null&&world.isClient){
            BlockState s=getCachedState();
            world.updateListeners(pos,s,s,Block.NOTIFY_ALL);
        }
    }
    @Override public NbtCompound toInitialChunkDataNbt(RegistryWrapper.WrapperLookup lookup){return createNbt(lookup);}
    @Override public BlockEntityUpdateS2CPacket toUpdatePacket(){return BlockEntityUpdateS2CPacket.create(this);}
}
