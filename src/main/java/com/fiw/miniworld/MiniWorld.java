package com.fiw.miniworld;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.player.*;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.block.*;
import net.minecraft.block.enums.*;
import net.fabricmc.fabric.api.networking.v1.*;
import java.util.*;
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
    public static boolean tiny(PlayerEntity p){return ScaleTypes.BASE.getScaleData(p).getScale()<0.025f;}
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
                        int stair=Grid.index(12,12,12),slab=Grid.index(14,12,12),door=Grid.index(20,12,12),upper=Grid.index(20,13,12),ladder=Grid.index(24,12,12);
                        if(!m.put(stair,Blocks.OAK_STAIRS.getDefaultState())||!m.put(slab,Blocks.STONE_SLAB.getDefaultState())||
                           !m.put(door,Blocks.OAK_DOOR.getDefaultState().with(DoorBlock.HALF,DoubleBlockHalf.LOWER))||
                           !m.put(upper,Blocks.OAK_DOOR.getDefaultState().with(DoorBlock.HALF,DoubleBlockHalf.UPPER))||
                           !m.put(ladder,Blocks.LADDER.getDefaultState()))throw new IllegalStateException("partial placement");
                        if(MicroShapes.boxes(Blocks.OAK_STAIRS.getDefaultState(),false).size()<2)throw new IllegalStateException("stairs must not be a cube");
                        if(Math.abs(MicroShapes.boxes(Blocks.STONE_SLAB.getDefaultState(),false).get(0).maxY-.5)>1e-7)throw new IllegalStateException("slab height");
                        var closed=m.cells.get(door);
                        Cell low=new Cell(pos,door),high=partner(low,closed);
                        if(high.index()!=upper||!matchingDoor(closed,high.state(w)))throw new IllegalStateException("door pairing");
                        var closedShape=MicroShapes.boxes(closed,false);
                        m.replace(door,closed.with(DoorBlock.OPEN,true));m.replace(upper,m.cells.get(upper).with(DoorBlock.OPEN,true));
                        if(closedShape.equals(MicroShapes.boxes(m.cells.get(door),false)))throw new IllegalStateException("door shape didn't rotate");
                        if(m.shape().isEmpty()||m.outline().isEmpty())throw new IllegalStateException("mixed shape");
                        copy.readNbt(m.createNbt(w.getRegistryManager()),w.getRegistryManager());
                        if(!copy.cells.equals(m.cells))throw new IllegalStateException("partial state persistence");
                        if(!m.erase(stair)||m.cells.containsKey(stair)||!m.cells.containsKey(slab)||!m.cells.containsKey(door))throw new IllegalStateException("one-cell removal");
                        if(new Cell(pos,Grid.index(0,63,0)).offset(Direction.UP).host().getY()!=pos.getY()+1)throw new IllegalStateException("door cross-container");
                        c.getSource().sendFeedback(()->Text.literal("MINIWORLD_SELFTEST_PASS placement collision NBT removal, stairs slabs door rotation and pairing ladder exact single-cell erase"),false);
                        return 1;
                    }finally{w.removeBlock(pos,false);}
                })));
        });
        UseBlockCallback.EVENT.register(MiniWorld::place);
        // Vanilla must never remove the containing 1x1x1 block. One explicit
        // client click sends one exact microcell address.
        AttackBlockCallback.EVENT.register((p,w,h,pos,dir)->(!p.isSpectator()&&(tiny(p)||w.getBlockState(pos).isOf(MICRO)))?ActionResult.FAIL:ActionResult.PASS);
        PayloadTypeRegistry.playC2S().register(MicroBreak.ID,MicroBreak.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(MicroBreak.ID,(payload,context)->breakExact(context.player(),payload));
    }
    static BlockHitResult aimed(PlayerEntity p){
        HitResult hit=p.raycast(REACH,1f,false);
        return hit instanceof BlockHitResult b&&b.getType()==HitResult.Type.BLOCK?b:null;
    }
    record Cell(BlockPos host,int index){
        static Cell from(Vec3d point,Direction side,boolean outside){
            Vec3d p=point.add(Vec3d.of(side.getVector()).multiply(outside?Grid.EPS:-Grid.EPS));
            int x=Grid.global(p.x),y=Grid.global(p.y),z=Grid.global(p.z);
            return new Cell(new BlockPos(Grid.host(x),Grid.host(y),Grid.host(z)),Grid.index(Grid.local(x),Grid.local(y),Grid.local(z)));
        }
        Cell offset(Direction dir){
            int x=host.getX()*Grid.N+Grid.x(index)+dir.getOffsetX();
            int y=host.getY()*Grid.N+Grid.y(index)+dir.getOffsetY();
            int z=host.getZ()*Grid.N+Grid.z(index)+dir.getOffsetZ();
            return new Cell(new BlockPos(Grid.host(x),Grid.host(y),Grid.host(z)),Grid.index(Grid.local(x),Grid.local(y),Grid.local(z)));
        }
        BlockState state(World w){return w.getBlockEntity(host) instanceof MicroEntity m?m.cells.get(index):null;}
        Box box(){double x=host.getX()+Grid.x(index)*Grid.STEP,y=host.getY()+Grid.y(index)*Grid.STEP,z=host.getZ()+Grid.z(index)*Grid.STEP;return new Box(x,y,z,x+Grid.STEP,y+Grid.STEP,z+Grid.STEP);}
    }
    static boolean editable(World w,PlayerEntity p,Cell c){
        return w.isInBuildLimit(c.host)&&w.canPlayerModifyAt(p,c.host);
    }
    static boolean available(World w,PlayerEntity p,Cell c){
        if(!editable(w,p,c))return false;
        BlockState host=w.getBlockState(c.host);
        if(!host.isAir()&&!host.isOf(MICRO))return false;
        if(w.getBlockEntity(c.host) instanceof MicroEntity m&&(m.cells.containsKey(c.index)||m.cells.size()>=Grid.LIMIT))return false;
        return w.getOtherEntities(null,c.box().contract(1e-7),entity->entity instanceof LivingEntity&&!entity.isSpectator()).isEmpty();
    }
    static boolean put(World w,Cell c,BlockState state){
        boolean fresh=w.getBlockState(c.host).isAir();
        if(fresh&&!w.setBlockState(c.host,MICRO.getDefaultState(),Block.NOTIFY_ALL))return false;
        if(w.getBlockEntity(c.host) instanceof MicroEntity m&&m.put(c.index,state))return true;
        if(fresh)w.removeBlock(c.host,false);
        return false;
    }
    static boolean erase(World w,Cell c){
        if(w.getBlockEntity(c.host) instanceof MicroEntity m&&m.erase(c.index)){
            if(m.cells.isEmpty())w.removeBlock(c.host,false);
            return true;
        }
        return false;
    }
    static boolean replace(World w,Cell c,BlockState s){return w.getBlockEntity(c.host) instanceof MicroEntity m&&m.replace(c.index,s);}
    static Cell partner(Cell c,BlockState s){return c.offset(s.get(DoorBlock.HALF)==DoubleBlockHalf.LOWER?Direction.UP:Direction.DOWN);}
    static boolean matchingDoor(BlockState a,BlockState b){return b!=null&&a.getBlock()==b.getBlock()&&a.get(DoorBlock.HALF)!=b.get(DoorBlock.HALF);}
    static ActionResult place(PlayerEntity p,World w,Hand hand,BlockHitResult supplied){
        if(p.isSpectator()||!tiny(p))return ActionResult.PASS;
        boolean micro=w.getBlockState(supplied.getBlockPos()).isOf(MICRO);
        Cell selected=micro?Cell.from(supplied.getPos(),supplied.getSide(),false):null;
        BlockState selectedState=selected==null?null:selected.state(w);
        boolean interact=!p.isSneaking()&&selectedState!=null&&(selectedState.getBlock() instanceof DoorBlock||selectedState.getBlock() instanceof TrapdoorBlock);
        boolean blockItem=p.getStackInHand(hand).getItem() instanceof BlockItem;
        if(!interact&&!blockItem)return ActionResult.PASS;
        if(!interact&&!p.isCreative())return ActionResult.FAIL;
        if(w.isClient)return ActionResult.SUCCESS;
        BlockHitResult hit=aimed(p);
        if(hit==null||!hit.getBlockPos().equals(supplied.getBlockPos()))return ActionResult.FAIL;
        micro=w.getBlockState(hit.getBlockPos()).isOf(MICRO);
        selected=micro?Cell.from(hit.getPos(),hit.getSide(),false):null;
        selectedState=selected==null?null:selected.state(w);
        if(!p.isSneaking()&&selectedState!=null&&editable(w,p,selected)){
            if(selectedState.getBlock() instanceof DoorBlock){
                Cell other=partner(selected,selectedState);BlockState opposite=other.state(w);
                if(!matchingDoor(selectedState,opposite)||!editable(w,p,other))return ActionResult.FAIL;
                boolean open=!selectedState.get(DoorBlock.OPEN);
                replace(w,selected,selectedState.with(DoorBlock.OPEN,open));replace(w,other,opposite.with(DoorBlock.OPEN,open));
                w.playSound(null,selected.host,open?SoundEvents.BLOCK_WOODEN_DOOR_OPEN:SoundEvents.BLOCK_WOODEN_DOOR_CLOSE,net.minecraft.sound.SoundCategory.BLOCKS,.5f,1.3f);
                return ActionResult.SUCCESS;
            }
            if(selectedState.getBlock() instanceof TrapdoorBlock){
                boolean open=!selectedState.get(TrapdoorBlock.OPEN);
                replace(w,selected,selectedState.with(TrapdoorBlock.OPEN,open));return ActionResult.SUCCESS;
            }
        }
        if(!p.isCreative()||!(p.getStackInHand(hand).getItem() instanceof BlockItem item))return ActionResult.FAIL;
        BlockState material=item.getBlock().getDefaultState();
        if(material.isAir()||material.isOf(MICRO)||material.hasBlockEntity())return ActionResult.FAIL;
        Cell cell=selected!=null?selected.offset(hit.getSide()):Cell.from(hit.getPos(),hit.getSide(),true);
        Direction side=hit.getSide();
        double y=hit.getPos().y*Grid.N;
        boolean top=side==Direction.DOWN||(side!=Direction.UP&&y-Math.floor(y)>.5);
        if(material.getBlock() instanceof StairsBlock){
            material=material.with(StairsBlock.FACING,p.getHorizontalFacing()).with(StairsBlock.HALF,top?BlockHalf.TOP:BlockHalf.BOTTOM).with(StairsBlock.SHAPE,StairShape.STRAIGHT);
        }else if(material.getBlock() instanceof SlabBlock){
            material=material.with(SlabBlock.TYPE,top?SlabType.TOP:SlabType.BOTTOM);
        }else if(material.getBlock() instanceof DoorBlock){
            material=material.with(DoorBlock.FACING,p.getHorizontalFacing()).with(DoorBlock.HALF,DoubleBlockHalf.LOWER).with(DoorBlock.OPEN,false);
        }else if(material.getBlock() instanceof LadderBlock){
            if(!side.getAxis().isHorizontal())return ActionResult.FAIL;
            material=material.with(LadderBlock.FACING,side);
        }else if(material.getBlock() instanceof TrapdoorBlock){
            material=material.with(TrapdoorBlock.FACING,side.getAxis().isHorizontal()?side:p.getHorizontalFacing()).with(TrapdoorBlock.HALF,top?BlockHalf.TOP:BlockHalf.BOTTOM).with(TrapdoorBlock.OPEN,false);
        }else if(!MicroShapes.full(material))return ActionResult.FAIL;
        if(!available(w,p,cell))return ActionResult.FAIL;
        if(material.getBlock() instanceof DoorBlock){
            Cell upper=cell.offset(Direction.UP);
            if(!available(w,p,upper))return ActionResult.FAIL;
            if(!put(w,cell,material))return ActionResult.FAIL;
            if(!put(w,upper,material.with(DoorBlock.HALF,DoubleBlockHalf.UPPER))){erase(w,cell);return ActionResult.FAIL;}
        }else if(!put(w,cell,material))return ActionResult.FAIL;
        w.playSound(null,cell.host,material.getSoundGroup().getPlaceSound(),net.minecraft.sound.SoundCategory.BLOCKS,.45f,1.2f);
        return ActionResult.SUCCESS;
    }
    private static final Map<ServerPlayerEntity,Integer> LAST_BREAK=new WeakHashMap<>();
    static void breakExact(ServerPlayerEntity p,MicroBreak payload){
        if(!tiny(p)||!p.isCreative()||p.isSpectator()||payload.index()<0||payload.index()>=Grid.SIZE)return;
        World w=p.getWorld();
        // Recompute on the server, but refuse to retarget a stale packet to
        // the next block behind it. The exact address must match.
        BlockHitResult hit=aimed(p);
        if(hit==null||!hit.getBlockPos().equals(payload.host()))return;
        Cell cell=Cell.from(hit.getPos(),hit.getSide(),false);
        if(!cell.host.equals(payload.host())||cell.index!=payload.index()||!editable(w,p,cell))return;
        BlockState state=cell.state(w);
        if(state==null)return;
        Integer last=LAST_BREAK.get(p);
        if(last!=null&&p.age-last<2)return;
        if(state.getBlock() instanceof DoorBlock){
            Cell other=partner(cell,state);
            if(matchingDoor(state,other.state(w))){
                if(!editable(w,p,other))return;
                erase(w,other);
            }
        }
        if(erase(w,cell)){
            LAST_BREAK.put(p,p.age);
            w.playSound(null,cell.host,state.getSoundGroup().getBreakSound(),net.minecraft.sound.SoundCategory.BLOCKS,.45f,1.25f);
        }
    }
    public static boolean touchingLadder(PlayerEntity p){
        if(!tiny(p))return false;
        Box box=p.getBoundingBox().expand(Grid.STEP*.15);
        for(int x=Grid.global(box.minX);x<=Grid.global(box.maxX);x++)
        for(int y=Grid.global(box.minY);y<=Grid.global(box.maxY);y++)
        for(int z=Grid.global(box.minZ);z<=Grid.global(box.maxZ);z++){
            Cell c=new Cell(new BlockPos(Grid.host(x),Grid.host(y),Grid.host(z)),Grid.index(Grid.local(x),Grid.local(y),Grid.local(z)));
            BlockState s=c.state(p.getWorld());
            if(s!=null&&s.getBlock() instanceof LadderBlock&&c.box().intersects(box))return true;
        }
        return false;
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
