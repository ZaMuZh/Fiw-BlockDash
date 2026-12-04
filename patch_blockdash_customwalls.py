from pathlib import Path
root=Path(".")
java=list(root.rglob("FiwBlockDash.java")); arenas=list(root.rglob("DashArena.java"))
if len(java)!=1 or len(arenas)!=1: raise SystemExit("Expected one main and arena source")
p=java[0]; s=p.read_text()
needle='                .then(class_2170.method_9247("start")'
cmd='''                .then(class_2170.method_9247("custom")
                    .then(class_2170.method_9244("id", StringArgumentType.word())
                        .then(class_2170.method_9244("pattern", StringArgumentType.greedyString())
                            .executes(ctx -> {
                                DashArena arena = get(StringArgumentType.getString(ctx, "id"));
                                if (!arena.setCustomWallPattern(StringArgumentType.getString(ctx, "pattern"))) {
                                    throw new SimpleCommandExceptionType(class_2561.method_43470("Diseño inválido: filas de 9 bits separadas por /; 1=concreto, 0=hueco; máximo 8 filas.")).create();
                                }
                                ctx.getSource().method_9226(() -> class_2561.method_43470("Pared personalizada guardada."), false);
                                return Command.SINGLE_SUCCESS;
                            }))))
                .then(class_2170.method_9247("customclear")
                    .then(class_2170.method_9244("id", StringArgumentType.word())
                        .executes(ctx -> {
                            get(StringArgumentType.getString(ctx, "id")).customWallPattern = null;
                            ctx.getSource().method_9226(() -> class_2561.method_43470("Paredes aleatorias restauradas."), false);
                            return Command.SINGLE_SUCCESS;
                        })))
'''
if needle not in s: raise SystemExit("Main command insertion point not found")
s=s.replace(needle,cmd+needle,1);p.write_text(s)
p=arenas[0]; s=p.read_text()
field='    double pushStrength = 0.16;'
if "String customWallPattern;" not in s: s=s.replace(field,field+"\n    String customWallPattern;")
start=s.index("    private void spawnWall() {")
end=s.index("    private class_2680 palette(int index)",start)
method='''    private static final String[][] DESIGNS = {
        {"orange", "111000111/111000111/111000111/111000111/111000111"},
        {"light_blue", "000111000/000111000/000111000/000111000/000111000"},
        {"lime", "111111111/100111001/100111001/100111001/100111001"},
        {"magenta", "000000000/000000000/000000000/000000000/111111111"},
        {"orange", "000000000/000000000/000000000/111000000/111111111"},
        {"blue", "111111111/110000011/110000011/110000011/110000011"},
        {"red", "000000000/000000000/000000000/000000000/222222222", "000000000/000000000/000000000/111111111/111111111"},
        {"white", "000000000/000000000/000000000/000000000/002222200", "100110001/100110001/100110001/100110001/111111111"},
        {"blue", "111000111/111000111/111000111/111000111/111111111"},
        {"lime", "000000000/000000000/000000000/000000000/222000222", "000000000/000000000/000000000/111000111/111000111"},
        {"yellow", "000000000/000000000/000000000/000000000/222222222", "000000000/000000000/000000000/111111111/111111111"},
        {"orange", "000000000/000000000/000000000/000000000/111111111"},
        {"red", "111111111/100111001/100111001/100111001/100111001"},
        {"orange", "111111111/111111000/111111000/111111000/111111000"},
        {"lime", "111111111/000111111/000111111/000111111/000111111"},
        {"pink", "000000000/000000000/000000000/000000000/002222200", "100110001/100110001/100110001/100110001/111111111"},
        {"yellow", "000000000/000000000/000000000/000000000/222222222", "000000000/000000000/000000000/111111111/111111111"},
        {"red", "011011011/011011011/011011011/011011011/011011011"},
        {"brown", "000000000/000000000/000000000/000000000/222222222", "000000000/000000000/000000000/111111111/111111111"},
        {"lime", "000000000/000000000/000000000/111000000/111111111"},
        {"orange", "000000000/000000000/000000000/000000000/002222200", "000000000/000000000/000000000/001111100/001111100"},
        {"red", "111111111/110000011/110000011/110000011/110000011"},
        {"magenta", "000000000/000000000/000000000/000000000/002222200", "100110001/100110001/100110001/100110001/111111111"},
        {"lime", "011011011/011011011/011011011/011011011/011011011"},
        {"orange", "000000000/000000000/000000000/000000000/111111111"},
        {"white", "000000000/000000000/000000000/000000000/111111111"},
        {"red", "111111111/111111000/111111000/111111000/111111000"},
        {"cyan", "111000111/111000111/111000111/111000111/111111111"},
        {"light_blue", "111111111/100111001/100111001/100111001/100111001"},
        {"red", "000000000/000000000/000000000/000000000/002222200", "100110001/100110001/100110001/100110001/111111111"},
        {"lime", "000000000/000000000/000000000/111000000/111111111"}
    };
    private int designIndex = 0;
    private int lastColor = -1;
    double obstacleSpacing = 12;
    int jumpSpacing = 2;
    private double distanceSinceSpawn = 0;
    boolean accelerate = true;

    private void spawnWall() {
        class_5819 random = world.method_8409();
        List<class_8115> blocks = new ArrayList<>();
        List<PlatformTile> platforms = new ArrayList<>();
        List<class_8115> hazards = new ArrayList<>();
        class_243 base = end.method_1020(side.method_1021(4));
        int paletteIndex = (lastColor + 1 + random.method_43048(7)) % 8;
        lastColor = paletteIndex;
        class_2680 primary = palette(paletteIndex);
        if (customWallPattern != null) {
            addDesignLayer(blocks, platforms, hazards, base, primary, customWallPattern);
        } else {
            int pattern = selectedWallType >= 0 ? Math.floorMod(selectedWallType, DESIGNS.length) : Math.floorMod(designIndex++, DESIGNS.length);
            String[] design = DESIGNS[pattern];
            primary = net.minecraft.class_7923.field_41175.method_10223(net.minecraft.class_2960.method_60655("minecraft", design[0] + "_concrete")).method_9564();
            for (int layer = 1; layer < design.length; layer++) {
                class_243 layerBase = base.method_1019(travel.method_1021((layer - design.length + 1) * (double)Math.max(2,jumpSpacing)));
                addDesignLayer(blocks, platforms, hazards, layerBase, primary, design[layer]);
            }
        }
        for (class_8115 voxel : blocks) {
            voxel.method_5665(class_2561.method_43470(hazards.contains(voxel) ? "fiw_blockdash_solid_wall" : "fiw_blockdash_solid_pad"));
            voxel.method_5880(false);
        }
        if (!blocks.isEmpty() || !platforms.isEmpty()) walls.add(new Wall(blocks, platforms, hazards, end, world));
    }

    private void addDesignLayer(List<class_8115> blocks, List<PlatformTile> platforms, List<class_8115> hazards, class_243 base, class_2680 state, String pattern) {
        String[] rows = pattern.split("/");
        for (int row = 0; row < rows.length; row++) {
            for (int lane = 0; lane < 9; lane++) {
                char cell = rows[row].charAt(lane);
                if (cell == '0') continue;
                class_243 pos = base.method_1019(side.method_1021(lane)).method_1031(0, rows.length - 1 - row, 0).method_1031(-0.5, 0, -0.5);
                if (cell == '2') {
                    platforms.add(new PlatformTile(pos, state));
                } else {
                    int before = blocks.size();
                    addDisplay(blocks, pos, state);
                    if (blocks.size() > before) hazards.add(blocks.get(blocks.size() - 1));
                }
            }
        }
    }

    boolean setCustomWallPattern(String pattern) {
        String[] rows = pattern.split("/", -1);
        if (rows.length < 1 || rows.length > 8) return false;
        for (String row : rows) {
            if (row.length() != 9 || !row.matches("[012]{9}")) return false;
        }
        if (pattern.chars().noneMatch(ch -> ch == '1' || ch == '2')) return false;
        customWallPattern = String.join("/", rows);
        return true;
    }

    private void addCustomWall(List<class_8115> blocks, List<class_8115> hazards, class_243 base, class_2680 state) {
        String[] rows = customWallPattern.split("/");
        for (int row = 0; row < rows.length; row++) {
            for (int lane = 0; lane < 9; lane++) {
                if (rows[row].charAt(lane) != '1') continue;
                class_243 pos = base.method_1019(side.method_1021(lane)).method_1031(0, rows.length - 1 - row, 0);
                addDisplay(blocks, pos, state);
                hazards.add(blocks.get(blocks.size() - 1));
            }
        }
    }

'''
s=s[:start]+method+s[end:]
s=s.replace("        elapsedTicks = 0;", "        designIndex = 0;\n        lastColor = -1;\n        distanceSinceSpawn = 0;\n        elapsedTicks = 0;")
s=s.replace("if (start.method_1022(end) < 8)", "if (Math.abs(start.field_1351-end.field_1351)>0.01 || (Math.abs(start.field_1352-end.field_1352)>0.01 && Math.abs(start.field_1350-end.field_1350)>0.01)) throw new IllegalStateException(\"Inicio y final deben estar alineados en un eje horizontal.\");\n        if (width != 9) throw new IllegalStateException(\"Los diseños actuales requieren una arena de 9 bloques de ancho.\");\n        if (start.method_1022(end) < 8)")
s=s.replace("double speed = startSpeed + (maxSpeed - startSpeed) * progress;", "double speed = accelerate ? startSpeed + (Math.max(startSpeed, maxSpeed) - startSpeed) * progress : startSpeed;")
s=s.replace("if (++spawnTicks >= spawnInterval) {\n            spawnTicks = 0;\n            spawnWall();\n        }", "distanceSinceSpawn += speed / 20.0;\n        if (distanceSinceSpawn >= Math.max(obstacleSpacing, jumpSpacing + 4.0)) {\n            distanceSinceSpawn = 0;\n            spawnWall();\n        }")
s=s.replace("if (wall.position.method_1020(start).method_1026(travel) <= 0)", "if (wall.position.method_1020(start).method_1026(travel) < -2.0)")


# Smooth exact voxel collision through a shared collision registry on both sides.
# The same interpolated display coordinates drive vanilla movement collisions.
s=s.replace("double startSpeed = 2.0;", "double startSpeed = 1.0;")
s=s.replace("double maxSpeed = 5.0;", "double maxSpeed = 2.5;")
s=s.replace("double pushStrength = 0.16;", "double pushStrength = 0.15;")
s=s.replace("double obstacleSpacing = 12;", "double obstacleSpacing = 16;")
s=s.replace("Math.max(obstacleSpacing, jumpSpacing + 4.0)", "Math.max(obstacleSpacing, jumpSpacing + 5.0)")
s=s.replace("platforms.add(new PlatformTile(pos, state));", """for (int depth = 0; depth < 2; depth++) {
                        class_243 pad = pos.method_1019(travel.method_1021(-depth));
                        platforms.add(new PlatformTile(pad, state));
                        addDisplay(blocks, pad, state);
                    }""")
s=s.replace("display.method_5875(true);", """display.method_5875(true);
        display.method_5780("fiw_blockdash_solid");""")
# Vanilla uses the command-tag set synchronized only through entity NBT, not
# tracked data. Use a tracked custom name as the marker, hidden in-world.
s=s.replace('display.method_5780("fiw_blockdash_solid");', '''display.method_5665(class_2561.method_43470("fiw_blockdash_solid"));
        display.method_5880(false);''')
s=s.replace("display.method_52526(2);", "display.method_52526(1);")
# Full-bright block display NBT.
s=s.replace("display.method_5651(displayData);", """class_2487 light = new class_2487();
        light.method_10569("block", 15);
        light.method_10569("sky", 15);
        displayData.method_10566("brightness", light);
        displayData.method_10548("width", 1.0f);
        displayData.method_10548("height", 1.0f);
        displayData.method_10569("teleport_duration", 1);
        display.method_5651(displayData);""")
# The base source removes obstacles when their back plane passes the start.
# Preserve a tail past the edge so a player can actually be pushed off.
s=s.replace("wall.position.method_1020(start).method_1026(travel) <= 0", "wall.position.method_1020(start).method_1026(travel) < -3.0")
start_wall=s.index("    private static final class Wall {")
s=s[:start_wall]+'''    private static final class Wall {
        private final List<class_8115> blocks;
        private final List<PlatformTile> platforms;
        private final List<class_8115> hazards;
        private final class_243 initialPosition;
        private class_243 position;
        private class_243 lastDelta = class_243.field_1353;
        private final Set<UUID> alreadyPushed = new HashSet<>();

        Wall(List<class_8115> blocks, List<PlatformTile> platforms, List<class_8115> hazards,
             class_243 position, class_3218 world) {
            this.blocks = blocks;
            this.platforms = platforms;
            this.hazards = hazards;
            this.position = position;
            this.initialPosition = position;
        }

        private boolean horizontal(class_238 box, double x, double z) {
            return box.field_1320 > x+0.00001 && box.field_1323 < x+0.99999
                && box.field_1324 > z+0.00001 && box.field_1321 < z+0.99999;
        }

        void move(class_243 delta, Set<UUID> players, class_3218 world) {
            lastDelta = delta;
            double length = Math.sqrt(delta.field_1352*delta.field_1352+delta.field_1350*delta.field_1350);
            if(length<1e-9)return;
            double dx=delta.field_1352/length, dz=delta.field_1350/length;
            for(UUID uuid:players) {
                class_3222 player=world.method_8503().method_3760().method_14602(uuid);
                if(player==null)continue;
                class_238 box=player.method_5829();
                double carry=0;
                for(class_8115 block:blocks) {
                    double x=block.method_23317(),y=block.method_23318(),z=block.method_23321();
                    if(Math.abs(box.field_1322-y-1)<0.035 && horizontal(box,x,z)
                       && player.method_18798().field_1351<=0.01) {
                        carry=Math.max(carry,length);
                    }
                    if(box.field_1325<=y+0.00001 || box.field_1322>=y+0.99999)continue;
                    // Sweep the actual leading face across this tick; only push players in front of it.
                    double gap;
                    if(dx>0.5) {
                        if(box.field_1324<=z || box.field_1321>=z+1)continue;
                        gap=box.field_1323-(x+1);
                    } else if(dx<-0.5) {
                        if(box.field_1324<=z || box.field_1321>=z+1)continue;
                        gap=x-box.field_1320;
                    } else if(dz>0.5) {
                        if(box.field_1320<=x || box.field_1323>=x+1)continue;
                        gap=box.field_1321-(z+1);
                    } else {
                        if(box.field_1320<=x || box.field_1323>=x+1)continue;
                        gap=z-box.field_1324;
                    }
                    if(gap>=-0.25 && gap<length)
                        carry=Math.max(carry,length-gap+0.0001);
                }
                if(carry>0) {
                    // Vanilla piston displacement is additive to walking/jumping.
                    player.method_5784(net.minecraft.class_1313.field_6308,new class_243(dx*carry,0,dz*carry));
                }
            }
            position=position.method_1019(delta);
            for(class_8115 block:blocks) {
                block.method_5814(block.method_23317()+delta.field_1352,
                    block.method_23318(),block.method_23321()+delta.field_1350);
            }
        }

        void collide(Set<UUID> players, class_3218 world, class_243 direction, double push) {
            // Physical sweep occurs before the obstacle moves. Only apply a
            // bounded first-contact impulse; never overwrite movement inputs.
            double dx=lastDelta.field_1352,dz=lastDelta.field_1350;
            double length=Math.sqrt(dx*dx+dz*dz);
            if(length<1e-9)return;
            dx/=length; dz/=length;
            for(UUID uuid:players) {
                class_3222 player=world.method_8503().method_3760().method_14602(uuid);
                if(player==null)continue;
                class_238 box=player.method_5829();
                boolean hit=false;
                for(class_8115 block:hazards) {
                    double x=block.method_23317(),y=block.method_23318(),z=block.method_23321();
                    if(box.field_1325<=y+0.00001 || box.field_1322>=y+0.99999)continue;
                    double gap;
                    if(dx>0.5) {
                        if(box.field_1324<=z || box.field_1321>=z+1)continue;
                        gap=box.field_1323-x-1;
                    } else if(dx<-0.5) {
                        if(box.field_1324<=z || box.field_1321>=z+1)continue;
                        gap=x-box.field_1320;
                    } else if(dz>0.5) {
                        if(box.field_1320<=x || box.field_1323>=x+1)continue;
                        gap=box.field_1321-z-1;
                    } else {
                        if(box.field_1320<=x || box.field_1323>=x+1)continue;
                        gap=z-box.field_1324;
                    }
                    if(gap>=-0.001 && gap<=0.002){hit=true;break;}
                }
                if(hit) {
                    if(alreadyPushed.add(uuid)) {
                        player.method_5762(dx*push,0,dz*push);
                        player.field_6037=true;
                    }
                } else alreadyPushed.remove(uuid);
            }
        }

        void remove() {
            for (class_1297 entity : blocks) entity.method_31472();
        }
    }
}
'''
p.write_text(s)
# Inject actual fractional voxel collision shapes into vanilla entity movement.
# Both client prediction and server authoritative movement use the same code.
mixin_dir=p.parent / "mixin"
mixin_dir.mkdir(exist_ok=True)
(mixin_dir / "EntityCollisionMixin.java").write_text(r"""package com.fiw.blockdash.mixin;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.class_1297;
import net.minecraft.class_1937;
import net.minecraft.class_238;
import net.minecraft.class_243;
import net.minecraft.class_265;
import net.minecraft.class_259;
import net.minecraft.class_1657;
import net.minecraft.class_8113.class_8115;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(class_1297.class)
public abstract class EntityCollisionMixin {
    @Unique
    private static boolean fiw$solid(class_1297 e) {
        return e instanceof class_8115 && e.method_5797()!=null
            && e.method_5797().getString().startsWith("fiw_blockdash_solid");
    }

    @ModifyVariable(method="method_20736", at=@At("HEAD"), argsOnly=true, ordinal=0)
    private static List<class_265> fiw$addMovingVoxels(List<class_265> shapes,
        class_1297 entity, class_243 movement, class_238 box, class_1937 world) {
        if (!(entity instanceof class_1657)) return shapes;
        class_238 area=box.method_18804(movement).method_1014(0.15);
        List<class_265> result=new ArrayList<>(shapes);
        for (class_1297 candidate : world.method_8333(entity,area.method_1014(4.0), e -> e instanceof class_8115 && e.method_5797()!=null && e.method_5797().getString().startsWith("fiw_blockdash_solid"))) {
            double x=candidate.method_23317(),y=candidate.method_23318(),z=candidate.method_23321();
            class_238 cube=new class_238(x,y,z,x+1,y+1,z+1);
            if(area.method_994(cube)) result.add(class_259.method_1078(cube));
        }
        return result;
    }
}
""")
(mixin_dir / "DisplayBoundsMixin.java").write_text(r"""package com.fiw.blockdash.mixin;
import net.minecraft.class_1297;
import net.minecraft.class_238;
import net.minecraft.class_8113.class_8115;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(class_1297.class)
public abstract class DisplayBoundsMixin {
    @Inject(method="method_5829", at=@At("RETURN"), cancellable=true)
    private void fiw$bounds(CallbackInfoReturnable<class_238> cir) {
        class_1297 e=(class_1297)(Object)this;
        if(e instanceof class_8115 && e.method_5797()!=null
            && e.method_5797().getString().startsWith("fiw_blockdash_solid")) {
            double x=e.method_23317(),y=e.method_23318(),z=e.method_23321();
            cir.setReturnValue(new class_238(x,y,z,x+1,y+1,z+1));
        }
    }
}
""")
import json
mf=list(root.rglob("fabric.mod.json"))[0]
meta=json.loads(mf.read_text())
meta["mixins"]=["fiw_blockdash.mixins.json"]
mf.write_text(json.dumps(meta,indent=2))
(mf.parent / "fiw_blockdash.mixins.json").write_text(json.dumps({
    "required":True,"package":"com.fiw.blockdash.mixin","compatibilityLevel":"JAVA_21",
    "mixins":["EntityCollisionMixin","DisplayBoundsMixin"],"injectors":{"defaultRequire":1}
},indent=2))
assert 'voxel.method_5665' in s, "Collision markers missing"
assert 'player.field_13987.method_14363' not in s, "No repeated network teleport corrections"
assert 'gap>=-0.25' in s, "Missing swept movement"
print("Added fractional moving voxel collision engine with tracked markers and server correction.")
