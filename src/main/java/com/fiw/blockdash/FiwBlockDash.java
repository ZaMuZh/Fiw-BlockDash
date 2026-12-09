package com.fiw.blockdash;

import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.decoration.DisplayEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.PositionFlag;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.nbt.NbtHelper;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.WorldSavePath;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Vec3d;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.nio.file.*;
import java.util.*;

import static net.minecraft.server.command.CommandManager.literal;
import static net.minecraft.server.command.CommandManager.argument;

public final class FiwBlockDash implements ModInitializer {
    static final Logger LOG=LoggerFactory.getLogger("fiw-blockdash");
    static final String TAG="fiw_blockdash_v3";
    static final Map<String,Arena> ARENAS=new LinkedHashMap<>();
    static final Set<UUID> LIVE=new HashSet<>();
    static MinecraftServer server;
    static Path path;
    static int sweepTick;
    static final BlockState[] PALETTE={
        Blocks.CYAN_CONCRETE.getDefaultState(),Blocks.MAGENTA_CONCRETE.getDefaultState(),
        Blocks.ORANGE_CONCRETE.getDefaultState(),Blocks.LIME_CONCRETE.getDefaultState(),
        Blocks.BLUE_CONCRETE.getDefaultState(),Blocks.RED_CONCRETE.getDefaultState(),
        Blocks.PURPLE_CONCRETE.getDefaultState(),Blocks.YELLOW_CONCRETE.getDefaultState()
    };
    static final BlockState PARKOUR=Blocks.YELLOW_CONCRETE.getDefaultState();

    @Override public void onInitialize(){
        CommandRegistrationCallback.EVENT.register((dispatcher,registryAccess,environment)->{
            var root=literal("blockdash").requires(s->s.hasPermissionLevel(2));
            root.executes(c->{say(c,"/blockdash create <id> | setstart <id> | setend <id> | start <id> | stop <id> | info <id> | route <id> <1-4>");return 1;});
            root.then(literal("selftest").executes(c->{selfTest(c);return 1;}));
            root.then(literal("list").executes(c->{say(c,"Arenas: "+String.join(", ",ARENAS.keySet()));return 1;}));
            root.then(literal("create").then(argument("id",StringArgumentType.word()).executes(c->{
                String id=id(c);
                if(!id.matches("[a-z0-9_-]{1,32}")) throw error("Nombre inválido.");
                if(ARENAS.containsKey(id)){say(c,"Arena "+id+" ya existe; conservada.");return 1;}
                Arena a=new Arena(id,c.getSource().getWorld());
                importLegacy(a);
                ARENAS.put(id,a);save();say(c,"Arena "+id+" creada/cargada.");return 1;
            })));
            root.then(cmd("setstart",(c,a)->{
                editable(a);a.start=snap(c.getSource().getPosition());a.world=c.getSource().getWorld();
                a.end=null;save();say(c,"Inicio de aparición guardado. Guarda ahora el final.");
            }));
            root.then(cmd("setend",(c,a)->{
                editable(a);if(a.world!=c.getSource().getWorld())throw error("Misma dimensión que el inicio.");
                a.end=snap(c.getSource().getPosition());save();say(c,"Final guardado.");
            }));
            root.then(cmd("start",(c,a)->{a.begin();say(c,"Cuenta atrás iniciada.");}));
            root.then(cmd("stop",(c,a)->{a.stop(false);say(c,"Arena detenida y limpiada.");}));
            root.then(cmd("delete",(c,a)->{a.stop(false);ARENAS.remove(a.id);save();say(c,"Arena eliminada.");}));
            root.then(cmd("info",(c,a)->say(c,a.info())));
            root.then(intCmd("width",5,32,(a,n)->{a.width=n;a.gap=Math.min(a.gap,n-1);}));
            root.then(intCmd("height",4,8,(a,n)->a.height=n));
            root.then(intCmd("opening",2,31,(a,n)->a.gap=Math.min(n,a.width-1)));
            root.then(intCmd("gap",2,31,(a,n)->a.gap=Math.min(n,a.width-1)));
            root.then(intCmd("duration",10,3600,(a,n)->a.seconds=n));
            root.then(doubleCmd("parkourspacing",6,80,(a,n)->a.parkourSpacing=n));
            root.then(intCmd("interval",10,400,(a,n)->a.interval=n));
            root.then(intCmd("route",1,4,(a,n)->{a.route=n;a.wallType=-1;a.custom=null;a.practice=0;}));
            root.then(intCmd("practice",0,25,(a,n)->{a.practice=n;if(n>0){a.route=1;a.wallType=-1;a.custom=null;}}));
            root.then(intCmd("walltype",0,16,(a,n)->{a.wallType=n;a.custom=null;a.practice=0;}));
            root.then(intCmd("acceleration",0,1,(a,n)->a.accelerate=n==1));
            root.then(intCmd("parkour",0,1,(a,n)->a.parkour=n==1));
            root.then(intCmd("jumpspacing",1,3,(a,n)->a.jumpGap=n));
            root.then(doubleCmd("speed",0.5,8,(a,n)->{a.speed=n;a.maxSpeed=Math.max(a.maxSpeed,n);}));
            root.then(doubleCmd("maxspeed",0.5,8,(a,n)->{a.maxSpeed=n;a.speed=Math.min(a.speed,n);}));
            root.then(doubleCmd("push",0.01,2.0,(a,n)->a.push=n));
            root.then(doubleCmd("spacing",6,80,(a,n)->a.spacing=n));
            root.then(cmd("testcourse",(c,a)->{
                editable(a);a.route=1;a.wallType=-1;a.custom=null;a.parkour=true;a.practice=0;
                a.width=10;a.height=4;a.speed=3.0;a.maxSpeed=4.5;a.accelerate=true;
                a.spacing=9;a.parkourSpacing=12;a.interval=20;a.gap=3;a.jumpGap=1;
                save();say(c,"Recorrido 1: 25 obstáculos en bucle, 5 niveles. Duración, posiciones y empuje conservados.");
            }));
            root.then(cmd("wallrandom",(c,a)->{editable(a);a.wallType=-1;a.custom=null;a.practice=0;save();say(c,"Recorrido fijo "+a.route+" activado.");}));
            root.then(cmd("customclear",(c,a)->{editable(a);a.custom=null;a.wallType=-1;a.practice=0;save();say(c,"Diseño personalizado retirado.");}));
            root.then(literal("custom").then(argument("id",StringArgumentType.word()).then(argument("pattern",StringArgumentType.greedyString()).executes(c->{
                Arena a=arena(c);editable(a);String p=StringArgumentType.getString(c,"pattern");
                if(parseCustom(p,a.width)==null)throw error("Patrón inválido: filas 0/1 de ancho de arena, paso libre de dos bloques o barra de un bloque.");
                a.custom=p;a.wallType=-1;a.practice=0;save();say(c,"Diseño guardado.");return 1;
            }))));
            dispatcher.register(root);
        });
        ServerLifecycleEvents.SERVER_STARTED.register(s->{server=s;path=s.getSavePath(WorldSavePath.ROOT).resolve("fiw-blockdash-v3.properties");ARENAS.clear();LIVE.clear();load();});
        ServerLifecycleEvents.SERVER_STOPPING.register(s->{for(Arena a:ARENAS.values())a.stop(false);save();ARENAS.clear();LIVE.clear();server=null;});
        ServerTickEvents.END_SERVER_TICK.register(s->{
            for(Arena a:new ArrayList<>(ARENAS.values()))try{a.tick();}catch(RuntimeException ex){LOG.error("Arena "+a.id+" detenida por error",ex);a.stop(false);}
            if(++sweepTick%40==0)for(ServerWorld w:s.getWorlds()){
                List<Entity> stale=new ArrayList<>();
                for(Entity e:w.iterateEntities())if(e.getCommandTags().contains(TAG)&&!LIVE.contains(e.getUuid()))stale.add(e);
                stale.forEach(Entity::discard);
            }
        });
    }
    interface Action{void run(CommandContext<ServerCommandSource> c,Arena a)throws CommandSyntaxException;}
    interface ISetting{void set(Arena a,int n);}
    interface DSetting{void set(Arena a,double n);}
    static LiteralArgumentBuilder<ServerCommandSource> cmd(String name,Action action){
        return literal(name).then(argument("id",StringArgumentType.word()).executes(c->{action.run(c,arena(c));return 1;}));
    }
    static LiteralArgumentBuilder<ServerCommandSource> intCmd(String name,int min,int max,ISetting f){
        return literal(name).then(argument("id",StringArgumentType.word()).then(argument("value",IntegerArgumentType.integer(min,max)).executes(c->{
            Arena a=arena(c);editable(a);f.set(a,IntegerArgumentType.getInteger(c,"value"));
            if(a.custom!=null&&parseCustom(a.custom,a.width)==null)a.custom=null;
            save();say(c,name+" actualizado.");return 1;
        })));
    }
    static LiteralArgumentBuilder<ServerCommandSource> doubleCmd(String name,double min,double max,DSetting f){
        return literal(name).then(argument("id",StringArgumentType.word()).then(argument("value",DoubleArgumentType.doubleArg(min,max)).executes(c->{
            Arena a=arena(c);editable(a);f.set(a,DoubleArgumentType.getDouble(c,"value"));save();say(c,name+" actualizado.");return 1;
        })));
    }
    static String id(CommandContext<ServerCommandSource> c){return StringArgumentType.getString(c,"id").toLowerCase(Locale.ROOT);}
    static Arena arena(CommandContext<ServerCommandSource> c)throws CommandSyntaxException{
        Arena a=ARENAS.get(id(c));if(a==null)throw error("Crea la arena primero: /blockdash create "+id(c));return a;
    }
    static void editable(Arena a)throws CommandSyntaxException{if(a.running)throw error("Detén la partida antes de cambiar ajustes.");}
    static CommandSyntaxException error(String s){return new SimpleCommandExceptionType(Text.literal(s)).create();}
    static void say(CommandContext<ServerCommandSource> c,String s){c.getSource().sendFeedback(()->Text.literal(s),false);}
    static Vec3d snap(Vec3d p){return new Vec3d(Math.floor(p.x)+0.5,Math.floor(p.y+0.001),Math.floor(p.z)+0.5);}
    static boolean[][] parseCustom(String s,int width){
        if(s==null)return null;String[] rows=s.trim().split("/");if(rows.length<1||rows.length>8)return null;
        boolean[][] p=new boolean[rows.length][width];boolean solid=false;
        for(int y=0;y<rows.length;y++){
            String row=rows[rows.length-1-y];if(row.length()!=width||!row.matches("[01]+"))return null;
            for(int x=0;x<width;x++){p[y][x]=row.charAt(x)=='1';solid|=p[y][x];}
        }
        return solid&&Course.hasSafePassage(p)?p:null;
    }

    static final class Arena{
        final String id;ServerWorld world;Vec3d start,end;
        int width=9,height=5,gap=3,seconds=120,interval=30,route=1,wallType=-1,jumpGap=2;
        double speed=2.8,maxSpeed=5.5,push=0.9,spacing=15,parkourSpacing=12;
        int practice=0;
        boolean accelerate=true,parkour=true,running=false;
        String custom;
        Vec3d dir,side;double length,sinceSpawn;
        int ticks,countdown,index,sinceTicks,parkourTicks,lastSpan;
        boolean waitingParkour;
        final List<Wave> waves=new ArrayList<>();
        final Set<UUID> alive=new HashSet<>(),parkourDone=new HashSet<>();
        final Map<UUID,Box> previous=new HashMap<>();
        final Set<BlockPos> temporary=new LinkedHashSet<>();
        final Set<BlockPos> finishTiles=new HashSet<>();
        Arena(String id,ServerWorld world){this.id=id;this.world=world;}
        String info(){return id+" | "+(running?"EN CURSO":"parada")+" | inicio "+start+" | final "+end+" | ancho "+width+" | altura "+height+" | hueco "+gap+" | velocidad "+speed+"-"+maxSpeed+" b/s | duración "+seconds+"s | empuje "+push+" | recorrido "+route+" | parkour "+parkour+" | jugadores "+alive.size();}
        void geometry()throws CommandSyntaxException{
            if(start==null||end==null)throw error("Guarda inicio y final.");
            Vec3d d=end.subtract(start);
            if(Math.abs(d.y)>0.01||(Math.abs(d.x)>0.01&&Math.abs(d.z)>0.01))throw error("Inicio y final deben estar a la misma altura, en un eje X o Z.");
            length=d.length();if(length<16||length>128)throw error("Longitud admitida: 16-128 bloques.");
            dir=d.normalize();side=new Vec3d(-dir.z,0,dir.x);
        }
        boolean inside(ServerPlayerEntity p,double tolerance){
            Vec3d v=p.getPos().subtract(start);
            double f=v.dotProduct(dir),s=v.dotProduct(side);
            double low=-width/2-0.5,high=width-1-width/2+0.5;
            return f>=-tolerance&&f<=length+tolerance&&s>=low-tolerance&&s<=high+tolerance&&v.y>=-1.25&&v.y<=10;
        }
        Vec3d pos(double distance,int lane,int y){return start.add(dir.multiply(distance)).add(side.multiply(lane-width/2)).add(-0.5,y,-0.5);}
        boolean loaded(Vec3d p){return world.isChunkLoaded(ChunkPos.toLong(BlockPos.ofFloored(p)));}
        boolean designed(){return route==1&&wallType<0&&custom==null;}
        int designIndex(int step){return practice>0?practice-1:step;}
        double designedSpeed(int step){return DesignedCourse.speed(designIndex(step),speed,maxSpeed,accelerate);}
        void begin()throws CommandSyntaxException{
            if(designed()&&width!=10)throw error("Recorrido 1 requiere ancho 10. Usa /blockdash testcourse "+id);
            if(running)throw error("Ya está en marcha.");
            geometry();
            // Do not run two courses through the same world strip simultaneously.
            for(Arena other:ARENAS.values())if(other!=this&&other.running&&other.world==world){
                Box a=new Box(start,end).expand(width/2.0+6,10,width/2.0+6);
                Box b=new Box(other.start,other.end).expand(other.width/2.0+6,10,other.width/2.0+6);
                if(a.intersects(b))throw error("Hay otra arena activa demasiado cerca.");
            }
            for(int d=0;d<=Math.ceil(length)+4;d+=4)for(int lane=0;lane<width;lane++)
                if(!loaded(pos(d,lane,0)))throw error("La pista tiene chunks sin cargar. Acércate a la pista o aumenta distancia de simulación.");
            alive.clear();previous.clear();waves.clear();parkourDone.clear();finishTiles.clear();
            for(ServerPlayerEntity p:world.getPlayers())if(!p.isSpectator()&&p.isAlive()&&inside(p,0.2))alive.add(p.getUuid());
            if(alive.isEmpty())throw error("Debe haber al menos un jugador dentro de la pista.");
            running=true;ticks=0;countdown=60;index=0;sinceSpawn=1000;sinceTicks=1000;parkourTicks=0;waitingParkour=false;lastSpan=0;
        }
        List<ServerPlayerEntity> participants(){
            List<ServerPlayerEntity> list=new ArrayList<>();
            for(ServerPlayerEntity p:world.getPlayers())if(alive.contains(p.getUuid()))list.add(p);
            return list;
        }
        void tell(String text){for(ServerPlayerEntity p:participants())p.sendMessage(Text.literal(text),true);}
        void tick(){
            if(!running)return;
            if(countdown>0){
                if(countdown%20==0)tell("¡Prepárate! "+countdown/20);
                countdown--;if(countdown==0)tell("¡Esquiva las paredes!");
                return;
            }
            List<ServerPlayerEntity> ps=participants();
            Set<UUID> present=new HashSet<>();
            for(ServerPlayerEntity p:ps){
                if(!p.isAlive()||p.isSpectator()||!inside(p,0.8)){alive.remove(p.getUuid());p.sendMessage(Text.literal("Has salido de la plataforma."),false);}
                else present.add(p.getUuid());
            }
            alive.retainAll(present);ps.removeIf(p->!alive.contains(p.getUuid()));
            if(alive.isEmpty()){stop(false);return;}
            if(++ticks>=seconds*20){stop(true);return;}
            double current=accelerate?speed+(maxSpeed-speed)*Math.min(1,ticks/(seconds*20.0)):speed;
            double delta=current/20.0;
            for(Iterator<Wave> it=waves.iterator();it.hasNext();){
                Wave w=it.next();
                if(!w.advance(this,designed()?w.travelSpeed/20.0:delta,ps)){
                    tell("Obstáculo incompleto. Partida detenida.");stop(false);return;
                }
                if(w.distance-w.span>length+3){w.clear();it.remove();}
            }
            if(parkourTicks>0){
                for(ServerPlayerEntity p:ps)for(BlockPos f:finishTiles)
                    if(p.getY()>=f.getY()+0.85&&p.getY()<=f.getY()+2.1&&Math.abs(p.getX()-f.getX()-0.5)<0.85&&Math.abs(p.getZ()-f.getZ()-0.5)<0.85&&parkourDone.add(p.getUuid()))
                        p.sendMessage(Text.literal("¡Salto completado!"),true);
                if(--parkourTicks==0||(parkourTicks<180&&parkourDone.containsAll(alive))){
                    clearParkour();parkourTicks=0;waitingParkour=false;sinceSpawn=1000;sinceTicks=1000;tell("¡Vuelven las paredes!");
                }else if(parkourTicks%20==0)tell("Parkour: "+parkourTicks/20+" s");
            }else if(waitingParkour){
                if(waves.isEmpty()){
                    if(!makeParkour()){waitingParkour=false;sinceSpawn=1000;sinceTicks=1000;tell("Parkour omitido: espacio ocupado.");}
                    else {parkourTicks=300;parkourDone.clear();tell("¡Parkour! Alcanza la plataforma elevada.");}
                }
            }else{
                sinceSpawn+=delta;sinceTicks++;
                boolean ready=sinceSpawn>=Course.spacing(spacing,current,width)+lastSpan&&sinceTicks>=interval;
                if(designed()){
                    Wave last=waves.isEmpty()?null:waves.get(waves.size()-1);
                    double next=designedSpeed(index);
                    double configured=index>0&&parkour&&DesignedCourse.parkour(designIndex(index-1))?parkourSpacing:spacing;
                    double clearance=Course.spacing(configured,next,width);
                    ready=sinceTicks>=interval&&(last==null||last.distance-last.span>=DesignedCourse.safeGap(clearance,last.travelSpeed,next,length));
                }
                if(ready){
                    if(!spawn()){tell("Pista descargada u obstáculo incompleto. Partida detenida.");stop(false);return;}
                    if(designed()&&practice==0&&(index<25&&index%5==0||index%25==0)){
                        String announcement="VUELTA "+DesignedCourse.lap(index)+" · NIVEL "+DesignedCourse.stage(index)+" / 5"+(index>=25?" · VELOCIDAD MÁXIMA":"");
                        for(ServerPlayerEntity p:ps)p.sendMessage(Text.literal(announcement),false);
                    }
                    sinceSpawn=0;sinceTicks=0;index++;
                    // Mobile parkour is now part of the continuous course; no static pause.
                }
            }
            for(ServerPlayerEntity p:ps)previous.put(p.getUuid(),p.getBoundingBox());
            previous.keySet().retainAll(alive);
            if(ticks%20==0&&parkourTicks==0)tell("Quedan "+Math.max(0,seconds-ticks/20)+" s · "+(designed()&&practice>0?"Práctica "+practice+"/25 · ":designed()?"Vuelta "+DesignedCourse.lap(Math.max(0,index-1))+" · Nivel "+DesignedCourse.stage(Math.max(0,index-1))+" · "+(DesignedCourse.slot(Math.max(0,index-1))+1)+"/25 · ":"")+alive.size()+" jugadores");
        }
        int nextType(){
            int t=wallType>=0?wallType:Course.design(route,index);
            return !parkour&&t>=12&&t<=14?6:t;
        }
        int nextSpan(){return custom==null?Course.span(nextType(),jumpGap):0;}
        boolean spawn(){
            int type=nextType();
            boolean[][] pattern=custom==null?null:parseCustom(custom,width);
            List<Course.Cell> cells=designed()?DesignedCourse.cells(designIndex(index),parkour):pattern!=null?Course.cells(pattern):Course.obstacle(type,width,height,gap,jumpGap);
            int span=cells.stream().mapToInt(Course.Cell::depth).max().orElse(0);
            Wave wave=new Wave(span,PALETTE[Math.floorMod(designed()?DesignedCourse.slot(designIndex(index)):index+route-1,PALETTE.length)]);
            wave.travelSpeed=designedSpeed(index);
            lastSpan=span;
            for(Course.Cell cell:cells)
                wave.tiles.add(new Tile(cell.lane(),cell.y(),cell.depth()-span,cell.push()));
            // The leading row appears at the start; all other rows enter later
            // from exactly the same line. Nothing spawns midway down the arena.
            if(!wave.activate(this)){wave.clear();return false;}
            waves.add(wave);return true;
        }
        boolean makeParkour(){
            clearParkour();
            // Static solid stepping platforms, clear landing space, no artificial push.
            int first=(int)length-4;
            int gapDistance=Math.min(2,jumpGap);
            int[] d={first,first-(3+gapDistance),first-2*(3+gapDistance)};
            int[] lanes={width/2-1,width/2,width/2-1};
            Set<BlockPos> plan=new LinkedHashSet<>();
            for(int i=0;i<3;i++)for(int l=0;l<2;l++)for(int k=0;k<2;k++){
                int level=i==0?0:1;
                BlockPos bp=BlockPos.ofFloored(pos(d[i]-k,lanes[i]+l,level));
                if(!world.isChunkLoaded(ChunkPos.toLong(bp))||!world.getBlockState(bp).isAir()||
                    !world.getBlockState(bp.up()).isAir()||!world.getBlockState(bp.up(2)).isAir())return false;
                for(ServerPlayerEntity p:world.getPlayers())if(p.getBoundingBox().intersects(new Box(bp)))return false;
                plan.add(bp);if(i==2)finishTiles.add(bp);
            }
            temporary.addAll(plan);save(); // recovery journal before modifying air
            for(BlockPos b:temporary)world.setBlockState(b,PARKOUR,Block.NOTIFY_ALL);
            return true;
        }
        void clearParkour(){
            if(!temporary.isEmpty()){
                for(BlockPos p:temporary)if(world.getBlockState(p).equals(PARKOUR))world.setBlockState(p,Blocks.AIR.getDefaultState(),Block.NOTIFY_ALL);
                temporary.clear();save();
            }
            finishTiles.clear();
        }
        void stop(boolean win){
            if(win)for(ServerPlayerEntity p:participants()){
                p.sendMessage(Text.literal("¡Felicidades, has superado el desafío!"),false);
                world.spawnParticles(ParticleTypes.HAPPY_VILLAGER,p.getX(),p.getY()+1,p.getZ(),40,0.8,1,0.8,0.05);
            }
            for(Wave w:waves)w.clear();waves.clear();clearParkour();alive.clear();previous.clear();running=false;parkourTicks=0;waitingParkour=false;
        }
    }
    static final class Tile {
        final int lane,y,depth;final boolean push;
        DisplayEntity.BlockDisplayEntity display;
        Tile(int lane,int y,int depth,boolean push){this.lane=lane;this.y=y;this.depth=depth;this.push=push;}
    }
    static final class Wave{
        final List<Tile> tiles=new ArrayList<>();
        final Map<UUID,Integer> nextImpulse=new HashMap<>();
        final int span;final BlockState color;
        double distance,travelSpeed;
        Wave(int span,BlockState color){this.span=span;this.color=color;}
        boolean activate(Arena a){
            for(Tile t:tiles){
                if(t.display!=null||distance+t.depth<0)continue;
                Vec3d v=a.pos(distance+t.depth,t.lane,t.y);
                if(!a.loaded(v))return false;
                DisplayEntity.BlockDisplayEntity e=EntityType.BLOCK_DISPLAY.create(a.world);
                if(e==null)return false;
                e.setPosition(v.x,v.y,v.z);e.setNoGravity(true);e.setInvulnerable(true);
                NbtCompound n=e.writeNbt(new NbtCompound());
                n.put("block_state",NbtHelper.fromBlockState(color));n.putInt("teleport_duration",1);
                n.putFloat("width",1.0f);n.putFloat("height",1.0f);n.putFloat("view_range",2.0f);
                e.readNbt(n);e.addCommandTag(TAG);e.setCustomName(Text.literal(t.push?WallCollision.NAME:WallCollision.PLATFORM));e.setCustomNameVisible(false);
                LIVE.add(e.getUuid());
                if(!a.world.spawnEntity(e)){LIVE.remove(e.getUuid());e.discard();return false;}
                t.display=e;
            }
            return true;
        }
        boolean advance(Arena a,double delta,List<ServerPlayerEntity> players){
            double old=distance;distance+=delta;
            // The same exact 1x1x1 boxes are used by rendering, native movement and server contact.
            if(!activate(a))return false;
            List<Tile> active=new ArrayList<>(tiles.size());
            List<Box> before=new ArrayList<>(tiles.size());
            List<Box> after=new ArrayList<>(tiles.size());
            Vec3d wallMotion=a.dir.multiply(delta);
            for(Tile t:tiles){
                if(t.display==null)continue;
                if(distance+t.depth>a.length+3){
                    if(!t.display.isRemoved()){LIVE.remove(t.display.getUuid());t.display.discard();}
                    continue;
                }
                Vec3d p=a.pos(distance+t.depth,t.lane,t.y),q=a.pos(Math.max(0,old+t.depth),t.lane,t.y);
                if(t.display.isRemoved()||!a.loaded(p))return false;
                active.add(t);
                before.add(new Box(q.x,q.y,q.z,q.x+1,q.y+1,q.z+1));
                after.add(new Box(p.x,p.y,p.z,p.x+1,p.y+1,p.z+1));
                t.display.setPosition(p.x,p.y,p.z);
            }
            boolean hasPlatforms=active.stream().anyMatch(t->!t.push);
            boolean platformOnly=active.stream().noneMatch(t->t.push);
            for(ServerPlayerEntity player:players){
                UUID id=player.getUuid();
                Box current=player.getBoundingBox();
                Box prior=a.previous.getOrDefault(id,current);
                Vec3d motion=current.getCenter().subtract(prior.getCenter());
                if(motion.lengthSquared()>16){prior=current;motion=Vec3d.ZERO;}
                if(hasPlatforms){
                    resolvePlatform(a,player,prior,current,active,before,after,wallMotion,delta);
                    if(platformOnly)continue;
                    current=player.getBoundingBox();
                    motion=current.getCenter().subtract(prior.getCenter());
                }
                double priorAlong=prior.getCenter().subtract(a.start).dotProduct(a.dir);
                double correction=0, landingY=current.minY;boolean contact=false, pushContact=false;
                double centerAlong=current.getCenter().subtract(a.start).dotProduct(a.dir);
                double half=(Math.abs(a.dir.x)*current.getLengthX()+Math.abs(a.dir.z)*current.getLengthZ())/2;
                Vec3d relative=motion.subtract(wallMotion);
                for(int i=0;i<after.size();i++){
                    Tile tile=active.get(i);
                    if(!tile.push)continue;
                    Box b=after.get(i),oldBox=before.get(i);
                    // Top landings and jumps are not lateral impacts. The vanilla
                    // movement resolver supports the feet; recover shallow penetration
                    // only if the player actually came down onto the top face.
                    if(WallCollision.topContact(prior,current,oldBox,b,relative)){
                        if(WallCollision.horizontalOverlap(current,b)&&current.minY<b.maxY&&current.minY>=b.maxY-0.20)
                            landingY=Math.max(landingY,b.maxY);
                        continue;
                    }
                    if(!b.intersects(current)&&!WallCollision.swept(prior,oldBox,relative))continue;
                    boolean front=priorAlong>=old+tile.depth;
                    // Preserve the working v3.1 push for normal wall sides.
                    if(tile.push&&front)pushContact=true;
                    contact=true;
                    double desired=front?distance+tile.depth+0.5+half+0.015:distance+tile.depth-0.5-half-0.015;
                    double diff=desired-centerAlong;
                    double candidate=front?Math.max(0,diff):Math.min(0,diff);
                    if(Math.abs(candidate)>Math.abs(correction))correction=candidate;
                }
                if(!contact && landingY<=current.minY+0.005)continue;
                double lift=landingY-current.minY;
                if(Math.abs(correction)>0.001||lift>0.005){
                    Vec3d displacement=a.dir.multiply(correction).add(0,lift,0);
                    Vec3d dest=player.getPos().add(displacement);
                    Box destBox=current.offset(displacement);
                    boolean blocked=false;
                    for(var shape:a.world.getBlockCollisions(player,destBox)){
                        if(!shape.isEmpty()){blocked=true;break;}
                    }
                    if(!blocked){
                        player.networkHandler.requestTeleport(dest.x,dest.y,dest.z,player.getYaw(),player.getPitch());
                        if(lift>0.005&&!contact){player.setOnGround(true);player.fallDistance=0;}
                    }
                }
                if(pushContact && a.ticks>=nextImpulse.getOrDefault(id,0)){
                    nextImpulse.put(id,a.ticks+5);
                    Vec3d vel=player.getVelocity();
                    double forward=Math.max(a.push,delta+0.08);
                    double lateral=vel.dotProduct(a.side);
                    Vec3d pushed=a.dir.multiply(forward).add(a.side.multiply(lateral)).add(0,vel.y,0);
                    player.setVelocity(pushed);
                    player.velocityModified=true;
                    // Explicit packet also reaches the controlling client on a dedicated server.
                    player.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(player));
                }
            }
            return true;
        }
        private void resolvePlatform(Arena a,ServerPlayerEntity player,Box prior,Box current,List<Tile> active,List<Box> before,List<Box> after,Vec3d wallMotion,double delta){
            Vec3d relative=current.getCenter().subtract(prior.getCenter()).subtract(wallMotion);
            // Recover a real downward crossing of the upper face, including a
            // deeper landing caused by tick/network lag. Never lift a player
            // whose feet approached the vertical side from below.
            double landingY=current.minY;
            boolean rising=current.minY>prior.minY+0.001;
            for(int i=0;i<after.size();i++){
                if(active.get(i).push)continue;
                Box b=after.get(i),old=before.get(i);
                if(current.minY>=b.maxY||!WallCollision.horizontalOverlap(current,b))continue;
                boolean supportedBefore=Math.abs(prior.minY-old.maxY)<0.035&&WallCollision.horizontalOverlap(prior,old);
                boolean crossed=WallCollision.topContact(prior,current,old,b,relative);
                if(PlatformContact.canRecoverLanding(prior.minY,current.minY,b.maxY,crossed,supportedBefore)
                    ||PlatformContact.canCatchLip(prior.minY,current.minY,b.maxY,rising&&!player.isOnGround()))
                    landingY=Math.max(landingY,b.maxY);
            }
            double lift=landingY-current.minY;
            Box feet=current.offset(0,lift,0);
            double center=feet.getCenter().subtract(a.start).dotProduct(a.dir);
            double previous=prior.getCenter().subtract(a.start).dotProduct(a.dir);
            double half=(Math.abs(a.dir.x)*feet.getLengthX()+Math.abs(a.dir.z)*feet.getLengthZ())/2;
            boolean alongX=Math.abs(a.dir.x)>.5;
            List<PlatformContact.Interval> solid=new ArrayList<>();
            boolean intersects=false;
            for(int i=0;i<after.size();i++){
                if(active.get(i).push)continue;
                Box b=after.get(i);
                // Only tiles at body height and in this lane are relevant.
                // Exact contact at the top face has zero side overlap.
                if(!PlatformContact.overlaps(feet.minY,feet.maxY,b.minY,b.maxY))continue;
                if(alongX?!PlatformContact.overlaps(feet.minZ,feet.maxZ,b.minZ,b.maxZ):
                    !PlatformContact.overlaps(feet.minX,feet.maxX,b.minX,b.maxX))continue;
                double tile=distance+active.get(i).depth;
                solid.add(new PlatformContact.Interval(tile-.5-half-.002,tile+.5+half+.002));
                intersects|=b.intersects(feet);
            }
            double correction=intersects?PlatformContact.separate(center,previous,delta,solid):0;
            if(Math.abs(correction)<=0.001&&lift<=0.005)return;
            Vec3d displacement=a.dir.multiply(correction).add(0,lift,0);
            Box destination=current.offset(displacement);
            for(var shape:a.world.getBlockCollisions(player,destination))if(!shape.isEmpty())return;
            for(Box b:after)if(b.intersects(destination.expand(-1e-7)))return;
            Vec3d dest=player.getPos().add(displacement);
            player.networkHandler.requestTeleport(dest.x,dest.y,dest.z,player.getYaw(),player.getPitch(),
                EnumSet.of(PositionFlag.X,PositionFlag.Y,PositionFlag.Z,PositionFlag.Y_ROT,PositionFlag.X_ROT));
            if(lift>0.005&&Math.abs(correction)<=0.001&&!rising){
                player.setOnGround(true);player.fallDistance=0;
            }
            // No velocity packet, acceleration, or automatic carry here.
            // Horizontal separation occurs only when a solid side overlaps the body.
        }
        void clear(){for(Tile t:tiles){if(t.display!=null){LIVE.remove(t.display.getUuid());t.display.discard();}}tiles.clear();nextImpulse.clear();}
    }
    static void selfTest(CommandContext<ServerCommandSource> c)throws CommandSyntaxException{
        ServerWorld world=c.getSource().getWorld();
        Vec3d pos=c.getSource().getPosition().add(0,24,0);
        // Temporary display in open air. Check Minecraft's actual movement resolver.
        DisplayEntity.BlockDisplayEntity display=EntityType.BLOCK_DISPLAY.create(world);
        LivingEntity probe=EntityType.ARMOR_STAND.create(world);
        if(display==null||probe==null)throw error("SELFTEST: entity creation failed");
        display.setPosition(pos.x,pos.y,pos.z);
        display.setCustomName(Text.literal(WallCollision.NAME));
        display.setNoGravity(true);
        if(!world.spawnEntity(display))throw error("SELFTEST: wall spawn failed");
        try{
            probe.setPosition(pos.x-1,pos.y,pos.z+0.5);
            Box approach=new Box(pos.x-1.3,pos.y+0.05,pos.z+0.2,pos.x-0.7,pos.y+1.85,pos.z+0.8);
            Vec3d result=Entity.adjustMovementForCollisions(probe,new Vec3d(2,0,0),approach,world,List.of());
            if(Math.abs(result.x-0.7)>0.025)throw error("SELFTEST: solid collision failed: "+result);
            Box above=approach.offset(0,1.1,0);
            Vec3d jump=Entity.adjustMovementForCollisions(probe,new Vec3d(2,0,0),above,world,List.of());
            if(Math.abs(jump.x-2)>0.025)throw error("SELFTEST: jump incorrectly blocked: "+jump);
            Box side=approach.offset(0,0,2);
            Vec3d gap=Entity.adjustMovementForCollisions(probe,new Vec3d(2,0,0),side,world,List.of());
            if(Math.abs(gap.x-2)>0.025)throw error("SELFTEST: gap incorrectly blocked: "+gap);
            // Actual Minecraft collision resolution for a falling entity, walking
            // along the top surface, and jumping upward without obstruction.
            Box feetAbove=new Box(pos.x+0.2,pos.y+1.6,pos.z+0.2,pos.x+0.8,pos.y+3.4,pos.z+0.8);
            Vec3d fall=Entity.adjustMovementForCollisions(probe,new Vec3d(0,-1,0),feetAbove,world,List.of());
            if(Math.abs(fall.y+0.6)>0.025)throw error("SELFTEST: landing failed: "+fall);
            Box standing=feetAbove.offset(0,-0.6,0);
            Vec3d walk=Entity.adjustMovementForCollisions(probe,new Vec3d(0.1,-0.08,0),standing,world,List.of());
            if(Math.abs(walk.x-0.1)>0.025||Math.abs(walk.y)>0.025)throw error("SELFTEST: top walking failed: "+walk);
            Vec3d takeoff=Entity.adjustMovementForCollisions(probe,new Vec3d(0.1,0.42,0),standing,world,List.of());
            if(Math.abs(takeoff.y-0.42)>0.025)throw error("SELFTEST: takeoff blocked: "+takeoff);
            Box cube=new Box(pos.x,pos.y,pos.z,pos.x+1,pos.y+1,pos.z+1);
            if(!WallCollision.topContact(feetAbove,standing,cube,cube,new Vec3d(0,-0.6,0)))throw error("SELFTEST: top classified as side");
            if(WallCollision.topContact(approach,approach.offset(0.8,0,0),cube,cube,new Vec3d(0.8,0,0)))throw error("SELFTEST: side classified as top");
            display.setCustomName(Text.literal(WallCollision.PLATFORM));
            Vec3d platform=Entity.adjustMovementForCollisions(probe,new Vec3d(0,-1,0),feetAbove,world,List.of());
            if(Math.abs(platform.y+0.6)>0.025)throw error("SELFTEST: platform is not solid");
            Vec3d still=Entity.adjustMovementForCollisions(probe,new Vec3d(0,-0.08,0),standing,world,List.of());
            if(Math.abs(still.x)>0.001||Math.abs(still.z)>0.001||Math.abs(still.y)>0.025)throw error("SELFTEST: platform applies lateral motion");
            Vec3d sidePlatform=Entity.adjustMovementForCollisions(probe,new Vec3d(2,0,0),approach,world,List.of());
            if(Math.abs(sidePlatform.x-0.7)>0.025)throw error("SELFTEST: platform side is not solid");
            display.setPosition(pos.x+0.2,pos.y,pos.z);
            Vec3d moved=Entity.adjustMovementForCollisions(probe,new Vec3d(0,-0.08,0),standing,world,List.of());
            if(Math.abs(moved.x)>0.001||Math.abs(moved.z)>0.001||Math.abs(moved.y)>0.025)throw error("SELFTEST: moving support dragged player");
            Vec3d movedSide=Entity.adjustMovementForCollisions(probe,new Vec3d(2,0,0),approach,world,List.of());
            if(Math.abs(movedSide.x-0.9)>0.025)throw error("SELFTEST: translated platform side is not solid");
            // A jump reaches ~1.25 above the floor; a standing player is 1.8 tall.
            // A roof starting at y=4 gives clearance throughout the jump.
            display.setPosition(pos.x,pos.y+4,pos.z);
            Vec3d underRoof=Entity.adjustMovementForCollisions(probe,new Vec3d(2,0,0),approach.offset(0,1.25,0),world,List.of());
            if(Math.abs(underRoof.x-2)>0.025)throw error("SELFTEST: raised window roof blocks jump");
            say(c,"BLOCKDASH_SELFTEST_PASS solid walls, jumping, landing, walking, takeoff, non-dragging moving parkour, solid platform sides, raised window clearance");
        }finally{display.discard();probe.discard();}
    }
    static void importLegacy(Arena a){
        Path old=FabricLoader.getInstance().getConfigDir().resolve("fiw-blockdash.properties");
        if(!Files.exists(old))return;
        Properties p=new Properties();try(var in=Files.newInputStream(old)){p.load(in);restore(a,p);}catch(Exception ex){LOG.warn("Legacy arena configuration could not be read",ex);}
    }
    static String key(Arena a,String s){return "arena."+a.id+"."+s;}
    static String val(Arena a,Properties p,String key,String fallback){return p.getProperty(key(a,key),fallback);}
    static int number(Arena a,Properties p,String key,int fallback,int min,int max){
        try{return Math.max(min,Math.min(max,Integer.parseInt(val(a,p,key,""+fallback))));}catch(Exception e){return fallback;}
    }
    static double decimal(Arena a,Properties p,String key,double fallback,double min,double max){
        try{double v=Double.parseDouble(val(a,p,key,""+fallback));return Double.isFinite(v)?Math.max(min,Math.min(max,v)):fallback;}catch(Exception e){return fallback;}
    }
    static Vec3d readPos(Arena a,Properties p,String s){
        try{double x=Double.parseDouble(val(a,p,s+".x","")),y=Double.parseDouble(val(a,p,s+".y","")),z=Double.parseDouble(val(a,p,s+".z",""));
            if(!Double.isFinite(x)||!Double.isFinite(y)||!Double.isFinite(z))return null;return snap(new Vec3d(x,y,z));}
        catch(Exception ex){return null;}
    }
    static void restore(Arena a,Properties p){
        a.width=number(a,p,"width",a.width,5,32);a.height=number(a,p,"wallHeight",a.height,4,8);a.gap=number(a,p,"openingWidth",a.gap,2,a.width-1);
        a.seconds=number(a,p,"duration",a.seconds,10,3600);a.interval=number(a,p,"interval",a.interval,10,400);
        a.speed=decimal(a,p,"speed",a.speed,0.5,8);a.maxSpeed=decimal(a,p,"maxSpeed",a.maxSpeed,a.speed,8);
        a.push=decimal(a,p,"push",a.push,0.01,2);a.spacing=decimal(a,p,"obstacleSpacing",a.spacing,6,80);
        a.parkourSpacing=decimal(a,p,"parkourSpacing",12,6,80);
        a.practice=number(a,p,"practice",0,0,25);
        a.route=number(a,p,"route",a.route,1,4);a.wallType=number(a,p,"wallType",-1,-1,16);a.jumpGap=number(a,p,"jumpSpacing",2,1,3);
        a.accelerate=Boolean.parseBoolean(val(a,p,"accelerate","true"));a.parkour=Boolean.parseBoolean(val(a,p,"parkour","true"));
        a.custom=val(a,p,"customWall",null);if(parseCustom(a.custom,a.width)==null)a.custom=null;
        a.start=readPos(a,p,"start");a.end=readPos(a,p,"end");
    }
    static void load(){
        if(path==null||!Files.exists(path))return;
        Properties p=new Properties();
        try(var in=Files.newInputStream(path)){
            p.load(in);
            for(String id:p.getProperty("arenas","").split(",")){
                if(!id.matches("[a-z0-9_-]{1,32}"))continue;
                String dim=p.getProperty("arena."+id+".dimension","minecraft:overworld");
                ServerWorld w=null;for(ServerWorld candidate:server.getWorlds())if(candidate.getRegistryKey().getValue().toString().equals(dim)){w=candidate;break;}
                if(w==null){LOG.warn("Dimension not found for "+id);continue;}
                Arena a=new Arena(id,w);restore(a,p);ARENAS.put(id,a);
                for(String s:val(a,p,"temporary","").split(";")){
                    String[] v=s.split(",");if(v.length!=3)continue;
                    try{a.temporary.add(new BlockPos(Integer.parseInt(v[0]),Integer.parseInt(v[1]),Integer.parseInt(v[2])));}catch(NumberFormatException ignored){}
                }
            }
            for(Arena a:ARENAS.values())a.clearParkour();
            save();
        }catch(Exception e){LOG.error("Failed to load arenas",e);}
    }
    static void put(Properties p,Arena a,String key,Object value){p.setProperty(key(a,key),String.valueOf(value));}
    static void savePos(Properties p,Arena a,String s,Vec3d v){if(v!=null){put(p,a,s+".x",v.x);put(p,a,s+".y",v.y);put(p,a,s+".z",v.z);}}
    static void save(){
        if(path==null)return;Properties p=new Properties();p.setProperty("arenas",String.join(",",ARENAS.keySet()));
        for(Arena a:ARENAS.values()){
            put(p,a,"dimension",a.world.getRegistryKey().getValue());put(p,a,"width",a.width);put(p,a,"wallHeight",a.height);put(p,a,"openingWidth",a.gap);
            put(p,a,"duration",a.seconds);put(p,a,"interval",a.interval);put(p,a,"speed",a.speed);put(p,a,"maxSpeed",a.maxSpeed);put(p,a,"push",a.push);put(p,a,"obstacleSpacing",a.spacing);
            put(p,a,"practice",a.practice);put(p,a,"parkourSpacing",a.parkourSpacing);put(p,a,"route",a.route);put(p,a,"wallType",a.wallType);put(p,a,"jumpSpacing",a.jumpGap);put(p,a,"accelerate",a.accelerate);put(p,a,"parkour",a.parkour);
            if(a.custom!=null)put(p,a,"customWall",a.custom);
            savePos(p,a,"start",a.start);savePos(p,a,"end",a.end);
            StringJoiner j=new StringJoiner(";");for(BlockPos b:a.temporary)j.add(b.getX()+","+b.getY()+","+b.getZ());put(p,a,"temporary",j.toString());
        }
        try{Path tmp=path.resolveSibling(path.getFileName()+".tmp");try(var out=Files.newOutputStream(tmp)){p.store(out,"Fiw BlockDash v3");}
            try{Files.move(tmp,path,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);}catch(AtomicMoveNotSupportedException e){Files.move(tmp,path,StandardCopyOption.REPLACE_EXISTING);}
        }catch(Exception ex){LOG.error("Failed to save arena settings",ex);}
    }
}
