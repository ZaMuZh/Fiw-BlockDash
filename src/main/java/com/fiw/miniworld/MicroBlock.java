package com.fiw.miniworld;
import com.mojang.serialization.MapCodec;
import net.minecraft.block.*;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.*;
import net.minecraft.world.BlockView;
public final class MicroBlock extends BlockWithEntity {
    public static final MapCodec<MicroBlock> CODEC=createCodec(MicroBlock::new);
    public MicroBlock(Settings settings){super(settings);}
    @Override protected MapCodec<? extends BlockWithEntity> getCodec(){return CODEC;}
    @Override public BlockEntity createBlockEntity(BlockPos pos,BlockState state){return new MicroEntity(pos,state);}
    @Override protected BlockRenderType getRenderType(BlockState state){return BlockRenderType.INVISIBLE;}
    private VoxelShape cells(BlockView world,BlockPos pos){
        return world.getBlockEntity(pos) instanceof MicroEntity m?m.shape():VoxelShapes.empty();
    }
    @Override protected VoxelShape getOutlineShape(BlockState state,BlockView world,BlockPos pos,ShapeContext context){return world.getBlockEntity(pos) instanceof MicroEntity m?m.outline():VoxelShapes.empty();}
    @Override protected VoxelShape getCollisionShape(BlockState state,BlockView world,BlockPos pos,ShapeContext context){return cells(world,pos);}
}
