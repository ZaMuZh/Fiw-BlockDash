package com.fiw.miniworld;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.player.*;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.block.*;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.*;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.*;
import net.minecraft.util.hit.*;
import net.minecraft.util.math.*;
import net.minecraft.world.World;
import virtuoel.pehkui.api.ScaleTypes;
import static net.minecraft.server.command.CommandManager.*;

public final class MiniWorld implements ModInitializer {
    public static final float SCALE=1f/64f;
    static final double REACH=10.0/64.0;
    static final String ID="fiw_miniworld";
    static final MicroBlock MICRO=new MicroBlock(AbstractBlock.Settings.create().nonOpaque().dynamicBounds().strength(-1f,3600000f));
    static BlockEntityType<MicroEntity> MICRO_TYPE;
    static final Item SHRINK=new ResizePotion(false), GROW=new ResizePotion(true);
    static Identifier id(String path){return Identifier.of(ID,path);}
    static boolean tiny(PlayerEntity p){return ScaleTypes.BASE.getScaleData(p).getScale()<0.025f;}
    static boolean resize(ServerPlayerEntity p,boolean grow){
        if(grow){
            Box normal=new Box(p.getX()-.3001,p.getY(),p.getZ()-.3001,p.getX()+.3001,p.getY()+1.8001,p.getZ()+.3001);
            if(!p.getWorld().isSpaceEmpty(p,normal)){
                p.sendMessage(Text.literal("Sal a un espacio libre antes de beber la poción de crecimiento."),true);
                return false;
            }
        }
        float target=grow?1f:SCALE;
        ScaleTypes.BASE.getScaleData(p).setScale(target);
        // Base already changes motion, step height, reach and camera. Flight
        // is independently controlled by Pehkui, so explicitly scale it too.
        ScaleTypes.FLIGHT.getScaleData(p).setScale(grow?1f:SCALE);
        ScaleTypes.BLOCK_REACH.getScaleData(p).setScale(grow?1f:1.75f);
        ScaleTypes.BASE.getScaleData(p).setPersistence(false);
        ScaleTypes.FLIGHT.getScaleData(p).setPersistence(false);
        ScaleTypes.BLOCK_REACH.getScaleData(p).setPersistence(false);
        p.calculateDimensions();
        p.getServerWorld().spawnParticles(ParticleTypes.ENCHANT,p.getX(),p.getY()+.05,p.getZ(),30,.1,.1,.1,.05);
        p.sendMessage(Text.literal(grow?"Has recuperado tu tamaño normal.":"¡Te has convertido en un habitante diminuto! Escala 1:64."),true);
        return true;
    }
    @Override public void onInitialize(){
        Registry.register(Registries.BLOCK,id("micro_container"),MICRO);
        MICRO_TYPE=Registry.register(Registries.BLOCK_ENTITY_TYPE,id("micro_container"),FabricBlockEntityTypeBuilder.create(MicroEntity::new,MICRO).build());
        Registry.register(Registries.ITEM,id("miniaturization_potion"),SHRINK);
        Registry.register(Registries.ITEM,id("growth_potion"),GROW);
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.TOOLS).register(entries->{entries.add(SHRINK);entries.add(GROW);});
        CommandRegistrationCallback.EVENT.register((dispatcher,registryAccess,environment)->{
            dispatcher.register(literal("miniworld").requires(s->s.hasPermissionLevel(2))
                .then(literal("shrink").executes(c->resize(c.getSource().getPlayerOrThrow(),false)?1:0)
                    .then(argument("player",EntityArgumentType.player()).executes(c->resize(EntityArgumentType.getPlayer(c,"player"),false)?1:0)))
                .then(literal("grow").executes(c->resize(c.getSource().getPlayerOrThrow(),true)?1:0)
                    .then(argument("player",EntityArgumentType.player()).executes(c->resize(EntityArgumentType.getPlayer(c,"player"),true)?1:0)))
                .then(literal("selftest").executes(c->{
                    ServerWorld w=c.getSource().getWorld();
                    BlockPos pos=BlockPos.ofFloored(c.getSource().getPosition().add(0,20,0));
                    if(!w.getBlockState(pos).isAir())throw new IllegalStateException("MINIWORLD_TEST: occupied location");
                    w.setBlockState(pos,MICRO.getDefaultState(),Block.NOTIFY_ALL);
                    try{
                        if(!(w.getBlockEntity(pos) instanceof MicroEntity m))throw new IllegalStateException("missing block entity");
                        int a=Grid.index(0,0,0),b=Grid.index(63,63,63);
                        if(!m.put(a,Blocks.STONE.getDefaultState())||!m.put(b,Blocks.OAK_PLANKS.getDefaultState())||m.put(a,Blocks.STONE.getDefaultState()))throw new IllegalStateException("placement");
                        var shape=m.shape();
                        if(shape.isEmpty()||Math.abs(shape.getMax(Direction.Axis.X)-1)>1e-9)throw new IllegalStateException("collision");
                        var saved=m.createNbt(w.getRegistryManager());
                        MicroEntity copy=new MicroEntity(pos,MICRO.getDefaultState());
                        copy.readNbt(saved,w.getRegistryManager());
                        if(!copy.cells.equals(m.cells))throw new IllegalStateException("persistence");
                        if(!m.erase(a)||m.erase(a)||m.cells.size()!=1)throw new IllegalStateException("removal");
                        c.getSource().sendFeedback(()->Text.literal("MINIWORLD_SELFTEST_PASS placement collision NBT removal"),false);
                        return 1;
                    }finally{w.removeBlock(pos,false);}
                })));
        });
        UseBlockCallback.EVENT.register(MiniWorld::place);
        AttackBlockCallback.EVENT.register(MiniWorld::breakCell);
    }
    private static BlockHitResult aimed(PlayerEntity p){
        HitResult hit=p.raycast(REACH,1f,false);
        return hit instanceof BlockHitResult b&&b.getType()==HitResult.Type.BLOCK?b:null;
    }
    record Cell(BlockPos host,int index){
        static Cell from(Vec3d point,Direction side,boolean outside){
            Vec3d p=point.add(Vec3d.of(side.getVector()).multiply(outside?Grid.EPS:-Grid.EPS));
            int x=Grid.global(p.x),y=Grid.global(p.y),z=Grid.global(p.z);
            return new Cell(new BlockPos(Grid.host(x),Grid.host(y),Grid.host(z)),Grid.index(Grid.local(x),Grid.local(y),Grid.local(z)));
        }
        Box box(){double x=host.getX()+Grid.x(index)*Grid.STEP,y=host.getY()+Grid.y(index)*Grid.STEP,z=host.getZ()+Grid.z(index)*Grid.STEP;return new Box(x,y,z,x+Grid.STEP,y+Grid.STEP,z+Grid.STEP);}
    }
    static ActionResult place(PlayerEntity p,World w,Hand hand,BlockHitResult supplied){
        if(p.isSpectator()||!tiny(p)||!(p.getStackInHand(hand).getItem() instanceof BlockItem item))return ActionResult.PASS;
        // First version: creative construction only. Never spend a full
        // normal block for a microcell or allow bypass of survival protections.
        if(!p.isCreative())return ActionResult.FAIL;
        if(w.isClient)return ActionResult.SUCCESS;
        BlockHitResult hit=aimed(p);
        if(hit==null||!hit.getBlockPos().equals(supplied.getBlockPos()))return ActionResult.FAIL;
        BlockState material=item.getBlock().getDefaultState();
        if(material.isAir()||material.isOf(MICRO)||material.hasBlockEntity()||!material.isFullCube(w,hit.getBlockPos()))return ActionResult.FAIL;
        Cell cell=Cell.from(hit.getPos(),hit.getSide(),true);
        if(!w.isInBuildLimit(cell.host)||!w.canPlayerModifyAt(p,cell.host))return ActionResult.FAIL;
        if(!w.getOtherEntities(null,cell.box(),e->e instanceof LivingEntity&&!e.isSpectator()).isEmpty())return ActionResult.FAIL;
        BlockState host=w.getBlockState(cell.host);
        boolean fresh=host.isAir();
        if(!fresh&&!host.isOf(MICRO))return ActionResult.FAIL;
        if(fresh&&!w.setBlockState(cell.host,MICRO.getDefaultState(),Block.NOTIFY_ALL))return ActionResult.FAIL;
        if(w.getBlockEntity(cell.host) instanceof MicroEntity m&&m.put(cell.index,material)){
            w.playSound(null,cell.host,material.getSoundGroup().getPlaceSound(),net.minecraft.sound.SoundCategory.BLOCKS,.45f,1.2f);
            return ActionResult.SUCCESS;
        }
        if(fresh)w.removeBlock(cell.host,false);
        return ActionResult.FAIL;
    }
    static ActionResult breakCell(PlayerEntity p,World w,Hand hand,BlockPos pos,Direction direction){
        boolean micro=w.getBlockState(pos).isOf(MICRO);
        if(p.isSpectator())return ActionResult.PASS;
        if(!tiny(p))return micro?ActionResult.FAIL:ActionResult.PASS;
        if(!micro||!p.isCreative())return ActionResult.FAIL;
        if(w.isClient)return ActionResult.SUCCESS;
        BlockHitResult hit=aimed(p);
        if(hit==null||!hit.getBlockPos().equals(pos)||!w.canPlayerModifyAt(p,pos))return ActionResult.FAIL;
        Cell cell=Cell.from(hit.getPos(),hit.getSide(),false);
        if(!cell.host.equals(pos))return ActionResult.FAIL;
        if(w.getBlockEntity(pos) instanceof MicroEntity m&&m.erase(cell.index)){
            if(m.cells.isEmpty())w.removeBlock(pos,false);
            return ActionResult.SUCCESS;
        }
        return ActionResult.FAIL;
    }
    static final class ResizePotion extends Item{
        final boolean grow;
        ResizePotion(boolean grow){super(new Item.Settings().maxCount(1));this.grow=grow;}
        @Override public UseAction getUseAction(ItemStack stack){return UseAction.DRINK;}
        @Override public int getMaxUseTime(ItemStack stack,LivingEntity user){return 32;}
        @Override public TypedActionResult<ItemStack> use(World world,PlayerEntity user,Hand hand){return ItemUsage.consumeHeldItem(world,user,hand);}
        @Override public ItemStack finishUsing(ItemStack stack,World world,LivingEntity user){
            if(user instanceof ServerPlayerEntity p&&!resize(p,grow))return stack;
            if(user instanceof PlayerEntity p&&p.isCreative())return stack;
            return new ItemStack(Items.GLASS_BOTTLE);
        }
    }
}
