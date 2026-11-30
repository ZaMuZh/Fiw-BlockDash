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
                class_243 layerBase = base.method_1019(travel.method_1021((layer - design.length + 1) * (double)jumpSpacing));
                addDesignLayer(blocks, platforms, hazards, layerBase, primary, design[layer]);
            }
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

# All visuals use the same display entities and interpolation. Solid invisible
# block colliders are moved as a group, and never replace arena construction.
s=s.replace("double startSpeed = 2.0;", "double startSpeed = 1.0;")
s=s.replace("double maxSpeed = 5.0;", "double maxSpeed = 2.5;")
s=s.replace("double pushStrength = 0.16;", "double pushStrength = 0.15;")
s=s.replace("double obstacleSpacing = 12;", "double obstacleSpacing = 16;")
s=s.replace("distanceSinceSpawn += speed / 20.0;", "distanceSinceSpawn += speed / 20.0;")
s=s.replace("Math.max(obstacleSpacing, jumpSpacing + 4.0)", "Math.max(obstacleSpacing, jumpSpacing + 5.0)")
s=s.replace("platforms.add(new PlatformTile(pos, state));", """for (int depth = 0; depth < 2; depth++) {
                        class_243 pad = pos.method_1019(travel.method_1021(-depth));
                        platforms.add(new PlatformTile(pad, state));
                        addDisplay(blocks, pad, state);
                    }""")
s=s.replace("display.method_52526(2);", "display.method_52526(3);")
# A wall's logical position starts at its visual origin. Each voxel has a
# physical barrier at the nearest grid coordinate. Move all voxels together.
start_wall = s.index("    private static final class Wall {")
s = s[:start_wall] + '''    private static final class Wall {
        private final List<class_8115> blocks;
        private final List<PlatformTile> platforms;
        private final List<class_8115> hazards;
        private final Map<class_2338, class_2680> originalBlocks = new HashMap<>();
        private final Set<UUID> alreadyPushed = new HashSet<>();
        private final class_3218 world;
        private final class_243 initialPosition;
        private class_243 position;
        private Set<class_2338> activePlatformBlocks = new HashSet<>();
        private final class_2680 barrier = net.minecraft.class_7923.field_41175.method_10223(net.minecraft.class_2960.method_60655("minecraft", "barrier")).method_9564();

        Wall(List<class_8115> blocks, List<PlatformTile> platforms, List<class_8115> hazards,
             class_243 position, class_3218 world) {
            this.blocks = blocks;
            this.platforms = platforms;
            this.hazards = hazards;
            this.position = position;
            this.initialPosition = position;
            this.world = world;
            updatePhysicalPlatforms();
        }

        private class_2338 grid(double x, double y, double z) {
            return class_2338.method_49637(Math.floor(x + 0.5), Math.floor(y + 0.01), Math.floor(z + 0.5));
        }

        void move(class_243 delta, Set<UUID> players, class_3218 world) {
            List<class_3222> riding = new ArrayList<>();
            for (UUID uuid : players) {
                class_3222 player = world.method_8503().method_3760().method_14602(uuid);
                if (player == null || player.method_18798().field_1351 > 0.05) continue;
                class_238 box = player.method_5829();
                for (PlatformTile tile : platforms) {
                    class_243 p = tile.position.method_1019(position.method_1020(initialPosition));
                    double top = p.field_1351 + 1;
                    if (box.field_1320 > p.field_1352 && box.field_1323 < p.field_1352 + 1
                        && box.field_1324 > p.field_1350 && box.field_1321 < p.field_1350 + 1
                        && Math.abs(player.method_23318() - top) < 0.15) {
                        riding.add(player); break;
                    }
                }
            }
            position = position.method_1019(delta);
            for (class_8115 block : blocks) {
                block.method_5814(block.method_23317() + delta.field_1352, block.method_23318() + delta.field_1351, block.method_23321() + delta.field_1350);
            }
            // Carry riders using normal velocity, not unsynchronized position teleports.
            for (class_3222 player : riding) {
                player.method_5762(delta.field_1352, 0, delta.field_1350);
                player.field_6037 = true;
            }
        }

        private void updatePhysicalPlatforms() {
            Set<class_2338> next = new HashSet<>();
            for (class_8115 block : blocks) {
                next.add(grid(block.method_23317(), block.method_23318(), block.method_23321()));
            }
            for (class_2338 old : activePlatformBlocks) {
                if (!next.contains(old)) {
                    class_2680 original = originalBlocks.remove(old);
                    if (original != null && world.method_8320(old).equals(barrier))
                        world.method_8652(old, original, 3);
                }
            }
            Set<class_2338> placed = new HashSet<>();
            for (class_2338 pos : next) {
                if (activePlatformBlocks.contains(pos) && world.method_8320(pos).equals(barrier)) {
                    placed.add(pos);
                    continue;
                }
                class_2680 existing = world.method_8320(pos);
                if (!existing.method_26215()) continue;
                originalBlocks.put(pos.method_10062(), existing);
                world.method_8652(pos, barrier, 3);
                placed.add(pos);
            }
            activePlatformBlocks = placed;
        }

        void collide(Set<UUID> players, class_3218 world, class_243 direction, double push) {
            for (UUID uuid : players) {
                class_3222 player = world.method_8503().method_3760().method_14602(uuid);
                if (player == null) continue;
                class_238 box = player.method_5829();
                double correction = 0;
                for (class_8115 block : hazards) {
                    class_2338 p = grid(block.method_23317(), block.method_23318(), block.method_23321());
                    double x = p.method_10263(), y = p.method_10264(), z = p.method_10260();
                    class_238 obstacle = new class_238(x, y, z, x+1, y+1, z+1);
                    if (!box.method_994(obstacle)) continue;
                    if (direction.field_1352 > 0.5) correction = Math.max(correction, x+1-box.field_1323);
                    else if (direction.field_1352 < -0.5) correction = Math.max(correction, box.field_1320-x);
                    else if (direction.field_1350 > 0.5) correction = Math.max(correction, z+1-box.field_1321);
                    else if (direction.field_1350 < -0.5) correction = Math.max(correction, box.field_1324-z);
                }
                if (correction > 0) {
                    double step = correction + 0.025;
                    player.field_13987.method_14363(player.method_23317()+direction.field_1352*step,
                        player.method_23318(), player.method_23321()+direction.field_1350*step,
                        player.method_36454(), player.method_36455());
                    if (alreadyPushed.add(uuid)) {
                        player.method_5762(direction.field_1352*push, 0, direction.field_1350*push);
                        player.field_6037 = true;
                    }
                } else alreadyPushed.remove(uuid);
            }
            updatePhysicalPlatforms();
        }

        void remove() {
            for (class_1297 entity : blocks) entity.method_31472();
            for (class_2338 pos : activePlatformBlocks) {
                class_2680 original = originalBlocks.get(pos);
                if (original != null && world.method_8320(pos).equals(barrier))
                    world.method_8652(pos, original, 3);
            }
            originalBlocks.clear();
            activePlatformBlocks.clear();
        }
    }
}
'''
# Spawn ahead of the arena rather than directly on the player's feet.
s=s.replace("        spawnWall(); // First obstacle appears immediately.", "        spawnWall(); // First obstacle appears immediately.")
p.write_text(s)
print("Added synchronized display and barrier collision engine.")
