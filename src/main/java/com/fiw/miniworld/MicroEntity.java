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
    private VoxelShape cachedShape;
    private List<Map.Entry<Integer,BlockState>> visible;
    private static final double[] POINTS=new double[Grid.N+1];
    static{for(int i=0;i<POINTS.length;i++)POINTS[i]=i*Grid.STEP;}
    static final class GridShape extends ArrayVoxelShape{
        GridShape(VoxelSet set){super(set,POINTS,POINTS,POINTS);}
    }
    public MicroEntity(BlockPos pos,BlockState state){super(MiniWorld.MICRO_TYPE,pos,state);}
    VoxelShape shape(){
        if(cachedShape==null){
            if(cells.isEmpty())return VoxelShapes.empty();
            BitSetVoxelSet set=new BitSetVoxelSet(Grid.N,Grid.N,Grid.N);
            for(int i:cells.keySet())set.set(Grid.x(i),Grid.y(i),Grid.z(i));
            cachedShape=new GridShape(set);
        }
        return cachedShape;
    }
    List<Map.Entry<Integer,BlockState>> visibleCells(){
        if(visible==null){
            var v=new ArrayList<Map.Entry<Integer,BlockState>>();
            for(var e:cells.entrySet()){
                int i=e.getKey();boolean surrounded=true;
                for(int[] d:NEIGHBORS){
                    BlockState neighbor=cells.get(Grid.adjacent(i,d[0],d[1],d[2]));
                    if(neighbor==null||!neighbor.equals(e.getValue())||!neighbor.isOpaque()){surrounded=false;break;}
                }
                if(!surrounded)v.add(Map.entry(i,e.getValue()));
            }
            visible=List.copyOf(v);
        }
        return visible;
    }
    private static final int[][] NEIGHBORS={{1,0,0},{-1,0,0},{0,1,0},{0,-1,0},{0,0,1},{0,0,-1}};
    void invalidate(){cachedShape=null;visible=null;}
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
    }
    @Override public NbtCompound toInitialChunkDataNbt(RegistryWrapper.WrapperLookup lookup){return createNbt(lookup);}
    @Override public BlockEntityUpdateS2CPacket toUpdatePacket(){return BlockEntityUpdateS2CPacket.create(this);}
}
