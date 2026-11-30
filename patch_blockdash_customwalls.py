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
# Correct direction: travel points from start to end; delta is negative travel.

# Fix repeated wall penetration, not just one push per encounter.
s=s.replace("if (hit && alreadyPushed.add(uuid)) {", "if (hit) {")
s=s.replace("player.method_5762(direction.field_1352 * push, 0.08, direction.field_1350 * push);", """double distance = 0.0;
                    for (class_8115 block : hazards) {
                        class_238 obstacle = new class_238(block.method_23317(), block.method_23318(), block.method_23321(), block.method_23317()+1, block.method_23318()+1, block.method_23321()+1);
                        if (!box.method_994(obstacle)) continue;
                        if (direction.field_1352 > 0.5) distance=Math.max(distance, obstacle.field_1320-box.field_1323);
                        else if (direction.field_1352 < -0.5) distance=Math.max(distance, box.field_1320-obstacle.field_1323);
                        else if (direction.field_1350 > 0.5) distance=Math.max(distance, obstacle.field_1324-box.field_1321);
                        else if (direction.field_1350 < -0.5) distance=Math.max(distance, box.field_1324-obstacle.field_1321);
                    }
                    double correction=distance+0.02;
                    player.method_5814(player.method_23317()+direction.field_1352*correction, player.method_23318(), player.method_23321()+direction.field_1350*correction);
                    if (alreadyPushed.add(uuid)) player.method_5762(direction.field_1352*push, 0, direction.field_1350*push);""")
s=s.replace("if (hit) {", "if (!hit) alreadyPushed.remove(uuid);\n                if (hit) {")
# Prevent cleanup from replacing blocks that are no longer occupied by a pad.
s=s.replace("for (class_2338 pos : originalBlocks.keySet()) {", "for (class_2338 pos : activePlatformBlocks) {")

p.write_text(s)
print("Added custom wall command and validated 9x8 patterns.")
